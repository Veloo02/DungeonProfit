package dev.dungeonprofit.core.run;

import dev.dungeonprofit.core.log.ChestEntry;
import dev.dungeonprofit.core.log.RunEntry;
import dev.dungeonprofit.core.rtca.DungeonClass;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Kassenbuch für Session oder Gesamt (wird mit Gson gespeichert). */
public final class Stats {
	public static final class Floor {
		public int runs, sPlus, failed;
		public long sumMs, bestMs;
	}

	public static final class Item {
		public long amount;
		public double coins;
	}

	/** so viele Einträge behält das Protokoll einer Session höchstens */
	static final int MAX_LOG = 3_000;

	/** erste und letzte Dungeon-Aktivität */
	public long startedMs, lastActivityMs;
	public long runMs, downtimeMs;
	/** Einzelne Runs und Truhen mitschreiben? Nur Sessions, nicht das Gesamt. */
	public boolean log;
	public List<RunEntry> runLog = new ArrayList<>();
	public List<ChestEntry> chestLog = new ArrayList<>();
	public double cata;
	public Map<DungeonClass, Double> xp = new HashMap<>();
	public Map<String, Floor> floors = new LinkedHashMap<>();
	public String lastFloor;
	/** Anzeigename → Menge + Wert zum Kaufzeitpunkt */
	public Map<String, Item> drops = new HashMap<>();
	public int chests, keys, kismets;
	public double chestCoins, keyCoins, kismetCoins;
	/** ohne Preis gebucht (offline), wird nachgetragen */
	public int keysUnpriced, kismetsUnpriced;
	/** Drops ohne Preis: Name → Anzahl, wird nachgetragen */
	public Map<String, Long> unpriced = new HashMap<>();

	/** Unabhängige Kopie zum Speichern im Hintergrund. Vollständigkeit prüft {@code SaveTest}. */
	public Stats copy() {
		Stats s = new Stats();
		s.startedMs = startedMs;
		s.lastActivityMs = lastActivityMs;
		s.runMs = runMs;
		s.downtimeMs = downtimeMs;
		s.log = log;
		s.runLog = new ArrayList<>(runLog); // ein RunEntry ändert sich nie mehr
		s.chestLog = new ArrayList<>(chestLog.size());
		for (ChestEntry e : chestLog) s.chestLog.add(e.copy());
		s.cata = cata;
		s.xp = new HashMap<>(xp);
		floors.forEach((name, f) -> {
			Floor c = new Floor();
			c.runs = f.runs;
			c.sPlus = f.sPlus;
			c.failed = f.failed;
			c.sumMs = f.sumMs;
			c.bestMs = f.bestMs;
			s.floors.put(name, c);
		});
		s.lastFloor = lastFloor;
		drops.forEach((name, i) -> {
			Item c = new Item();
			c.amount = i.amount;
			c.coins = i.coins;
			s.drops.put(name, c);
		});
		s.chests = chests;
		s.keys = keys;
		s.kismets = kismets;
		s.chestCoins = chestCoins;
		s.keyCoins = keyCoins;
		s.kismetCoins = kismetCoins;
		s.keysUnpriced = keysUnpriced;
		s.kismetsUnpriced = kismetsUnpriced;
		s.unpriced = new HashMap<>(unpriced);
		return s;
	}

	public void add(Run r) {
		if (r.floor == null || r.floor.equals("E")) return;
		cata += r.cata;
		r.xp.values().forEach(x -> xp.merge(x.clazz(), x.amount(), Double::sum));
		if (log) addLog(runLog, entry(r));
		Floor f = floors.computeIfAbsent(r.floor, k -> new Floor());
		// gescheiterter Run auf anderem Floor schaltet Panel und RTCA nicht um
		if (r.completed || lastFloor == null) lastFloor = r.floor;
		if (!r.completed) {
			f.failed++;
			return;
		}
		f.runs++;
		if (r.sPlus()) f.sPlus++;
		f.sumMs += r.millis;
		if (f.bestMs == 0 || r.millis < f.bestMs) f.bestMs = r.millis;
	}

	private static RunEntry entry(Run r) {
		RunEntry e = new RunEntry();
		e.at = r.endedAt;
		e.floor = r.floor;
		e.no = r.number;
		e.profile = r.profile;
		e.ms = r.millis;
		e.score = r.score;
		e.rank = r.rank;
		e.ok = r.completed;
		e.pb = r.record;
		e.played = r.played;
		e.secrets = r.secrets;
		e.crypts = r.crypts;
		e.deaths = r.deaths;
		e.party = new LinkedHashMap<>(r.party);
		e.splits = new LinkedHashMap<>(r.splits);
		return e;
	}

	private static <T> void addLog(List<T> l, T entry) {
		l.add(entry);
		if (l.size() > MAX_LOG) l.removeFirst();
	}

	/** Gekaufte Truhe. Der Eintrag wird geteilt: spätere Änderungen (Jackpot, Preis nachgetragen) macht {@code ChestTracker}. */
	public void addChest(ChestEntry e) {
		if (log) addLog(chestLog, e);
		if (!e.opened) return;
		chests++;
		chestCoins += e.coins;
		if (e.key) addKey(e.keyCost);
		for (ChestEntry.Drop d : e.drops) {
			addDrop(d.name, d.amount, d.coins);
			if (d.unpriced) addUnpriced(d.name, d.amount);
		}
	}

	/** @param cost 0 = noch kein Preis */
	public void addKey(double cost) {
		keys++;
		keyCoins += cost;
		if (cost == 0) keysUnpriced++;
	}

	public void addKismet(double cost) {
		kismets++;
		kismetCoins += cost;
		if (cost == 0) kismetsUnpriced++;
	}

	public void addDrop(String name, long amount, double coins) {
		Item i = drops.computeIfAbsent(name, k -> new Item());
		i.amount += amount;
		i.coins += coins;
		if (i.amount == 0) drops.remove(name);
	}

	/** Menge ohne Preis ändern (Kauf, Jackpot, WOMP WOMP). */
	public void addUnpriced(String name, long amount) {
		if (unpriced.merge(name, amount, Long::sum) <= 0) unpriced.remove(name);
	}

	public int runs() {
		return floors.values().stream().mapToInt(f -> f.runs).sum();
	}

	public int sPlus() {
		return floors.values().stream().mapToInt(f -> f.sPlus).sum();
	}

	public int failed() {
		return floors.values().stream().mapToInt(f -> f.failed).sum();
	}

	public long totalMs() {
		return runMs + downtimeMs;
	}

	/** Durchschnitt des Floors oder -1. */
	public long average(String floor) {
		Floor f = floors.get(floor);
		return f == null || f.runs == 0 ? -1 : f.sumMs / f.runs;
	}

	/** Schnellster Run auf dem Floor oder -1. */
	public long best(String floor) {
		Floor f = floors.get(floor);
		return f == null || f.runs == 0 ? -1 : f.bestMs;
	}

	public double revenue() {
		return drops.values().stream().mapToDouble(i -> i.coins).sum();
	}

	public double costs() {
		return chestCoins + keyCoins + kismetCoins;
	}

	public double profit() {
		return revenue() - costs();
	}

	/** Wert pro Stunde, NaN unter 5 min. */
	public double perHour(double value, boolean withDowntime) {
		long ms = withDowntime ? totalMs() : runMs;
		return ms < 5 * 60_000 ? Double.NaN : value * 3_600_000 / ms;
	}

	public boolean isEmpty() {
		return floors.isEmpty() && chests == 0 && kismets == 0;
	}
}
