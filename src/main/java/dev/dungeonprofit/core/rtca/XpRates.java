package dev.dungeonprofit.core.rtca;

import dev.dungeonprofit.core.run.Run;
import dev.dungeonprofit.core.run.RunLines;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Gemessene Klassen-XP pro Run aus dem Endblock. So rechnet Hypixel, geprüft an echten Endblöcken (docs/RTCA.md):
 * <pre>XP = Tabellenwert × Score/300 × (1 + Boni) × Tagesbonus × Event</pre>
 * Jede andere Klasse der Party bekommt ein Viertel davon als Team Bonus, nur der Essence-Perk der gespielten Klasse fehlt dort.
 * Deshalb reichen ein Wert je Run (Team Bonus × 4) und ein Faktor je Klasse ({@link #perks}).
 * <p>Der Normalwert ist immer ohne Event und ohne Tagesbonus. Ein Event ist bekannt vom Bürgermeister oder aus der Ansage im
 * Chat. Sonst ist es eins, wenn ein Run mehr gibt, als es ohne geben kann, oder wenn zwei Runs in Folge ≥ 8 % über normal
 * liegen. Der erste normale Run beendet es. Runs ohne Vergleichswert (erster auf einem Floor) ändern daran nichts.
 */
public final class XpRates {
	static final int KEEP = 40, WINDOW = 10;
	/** Kleinere Sprünge sind neue Ausrüstung. */
	static final double JUMP = 1.08;
	private static final long DAY_MS = 24L * 3_600_000;
	/** Länger als jedes bekannte Event (7 Tage) → dauerhafte Verbesserung, wird zum Normalwert. */
	static final long PERMANENT_MS = 8 * DAY_MS;
	/** Die ersten fünf geschafften Runs eines Tages (UTC, alle Floors zusammen) geben 40 % mehr. */
	public static final double DAILY = 1.4;
	static final int DAILY_RUNS = 5;
	/** Übliche Boni, nur zum Schätzen. Höchstens 1,30: Hecatomb 4 %, Scarf-Accessory 6 %, Shard 20 %; dazu der Perk der Klasse, 10 %. */
	static final double USUAL = 1.28;

	/** Ein Run. {@code event}: während eines Events, {@code rough}: dessen Faktor ist nur geschätzt. */
	public static final class Sample {
		/** XP der gespielten Klasse ohne ihren Perk */
		public double xp;
		/** Anteil des Events und des Tagesbonus daran */
		public double factor = 1, daily = 1;
		/** 0 = unbekannt */
		public int score;
		public boolean event, rough;
		public long at;
	}

	/** Güte eines Messwerts. Der Normalwert kommt immer nur aus der besten vorhandenen. */
	private static final int PLAIN = 0, KNOWN = 1, ROUGH = 2, NONE = 3;

	/** je Floor, neueste zuletzt */
	public Map<String, List<Sample>> samples = new HashMap<>();
	/** Essence-Perk je Klasse als Faktor (selbst gespielt ÷ Team Bonus × 4), sobald sie einmal gespielt wurde */
	public Map<DungeonClass, Double> perks = new HashMap<>();
	/** Floors mit mindestens einem S+-Run; dort zählen nur noch S+-Runs */
	public Set<String> sPlusFloors = new HashSet<>();
	/** gemessene Faktoren des laufenden Events */
	public List<Double> ratios = new ArrayList<>();
	/** Faktor, der beim letzten Run bekannt war (Bürgermeister, Ansage) */
	public double lastKnown = 1;
	/** Beginn des unbekannten Events oder -1; {@code confirmed}: sicher eins, {@code guessed}: sein Faktor ist nur geschätzt */
	public long since = -1;
	public boolean confirmed, guessed;
	/** Mehr als Tabellenwert × so viel gibt es ohne Event und Tagesbonus nicht (1,30 und etwas Luft) */
	public double limit = 1.36;
	/** letzter Tag mit einem geschafften Run (UTC) und wie viele es an ihm waren */
	public long day;
	public int dayRuns;

	private static final Map<String, Double> BASE = Map.ofEntries(Map.entry("F1", 110d), Map.entry("F2", 220d), Map.entry("F3", 560d),
			Map.entry("F4", 1420d), Map.entry("F5", 2400d), Map.entry("F6", 4880d), Map.entry("F7", 28_000d), Map.entry("M1", 15_000d),
			Map.entry("M2", 20_000d), Map.entry("M3", 35_000d), Map.entry("M4", 55_000d), Map.entry("M5", 70_000d),
			Map.entry("M6", 100_000d), Map.entry("M7", 300_000d));

	/** Auf F1–F6 geben auch die Secrets Bonus-XP: dort schwankt der Wert, und nur der Zähler sagt, ob der Tagesbonus drin ist. */
	private static boolean steady(String floor) {
		return BASE.containsKey(floor) && (floor.startsWith("M") || floor.equals("F7"));
	}

	/** Team Bonus × 4, 0 = allein gespielt */
	private static double team(Run r) {
		return 4 * r.xp.values().stream().filter(RunLines.Xp::teamBonus).mapToDouble(RunLines.Xp::amount).max().orElse(0);
	}

	private double xp(Run r) {
		double team = team(r);
		if (team > 0) return team;
		return r.xp.values().stream().mapToDouble(x -> x.amount() / perks.getOrDefault(x.clazz(), 1d)).max().orElse(0);
	}

	/** XP wachsen genau mit dem Score; ohne Angabe ein üblicher S+-Run. */
	private static double scale(int score) {
		return (score > 0 ? score : 305) / 300.0;
	}

	/** Verhältnis zum Tabellenwert bei gleichem Score. */
	private static double relative(String floor, Sample s) {
		return s.xp / s.daily / s.factor / scale(s.score) / BASE.get(floor);
	}

	/** Verhältnis zum Normalwert bei gleichem Score, -1 = kein Vergleichswert, der mindestens so gut ist. */
	private static double ratio(List<Sample> l, Sample s, int worst) {
		return quality(l) > worst ? -1 : s.xp / s.daily / scale(s.score) / mean(l, true);
	}

	/** Wie weit zwei Faktoren auseinanderliegen. */
	private static double off(double a, double b) {
		return Math.abs(Math.log(a / b));
	}

	/** Faktor eines Events, wenn es nichts zum Vergleichen gibt: Hypixel nimmt runde Zahlen. */
	private static double guess(double relative) {
		return Math.max(1.1, Math.round(relative / USUAL * 10) / 10.0);
	}

	/** Wie viele Runs heute noch den Tagesbonus bekommen, soweit die Mod sie gesehen hat. */
	public int dailyLeft(long now) {
		return day == now / DAY_MS ? Math.max(0, DAILY_RUNS - dayRuns) : DAILY_RUNS;
	}

	/**
	 * Steckt der Tagesbonus in diesem Run? Es zählt, womit sich die XP am besten erklären lassen. Der Zähler sagt nur, ob er noch
	 * möglich ist, denn heute schon ohne die Mod gespielte Runs kennt er nicht.
	 */
	private double daily(double relative, double ratio, double known, boolean left) {
		if (ratio < 0) return left && relative / known > limit ? DAILY : 1;
		double without = Math.min(off(ratio, known), off(ratio, factor(known)));
		double with = Math.min(off(ratio / DAILY, known), off(ratio / DAILY, factor(known)));
		return with < without && (left || with < 0.03) ? DAILY : 1;
	}

	/**
	 * Steckt der angesagte Bonus in diesem Run nicht mehr drin, das Event ist also vorbei? Im Zweifel nein.
	 * @param known Faktor mit der Ansage, @param rest ohne sie
	 */
	public boolean without(Run r, double known, double rest, long now) {
		if (r.floor == null || !steady(r.floor) || team(r) <= 0) return false;
		Sample s = new Sample();
		s.xp = xp(r);
		s.score = r.score;
		double ratio = ratio(samples.getOrDefault(r.floor, List.of()), s, KNOWN);
		if (ratio < 0) return relative(r.floor, s) / known < 0.97;
		double over = off(ratio, rest), on = off(ratio, known);
		if (dailyLeft(now) > 0) {
			over = Math.min(over, off(ratio / DAILY, rest));
			on = Math.min(on, off(ratio / DAILY, known));
		}
		return over < on - 1e-9;
	}

	/** Geschaffter Run. @param known Faktor laut Bürgermeister und Ansage */
	public void addRun(Run r, double known, long now) {
		if (r.floor == null) return;
		boolean left = dailyLeft(now) > 0;
		if (day != now / DAY_MS) dayRuns = 0;
		day = now / DAY_MS;
		dayRuns++;
		if (team(r) > 0) for (RunLines.Xp x : r.xp.values()) if (!x.teamBonus() && x.amount() > 0) perks.put(x.clazz(), x.amount() / team(r));
		if (!(xp(r) > 0) || !r.sPlus() && sPlusFloors.contains(r.floor)) return;
		if (r.sPlus() && sPlusFloors.add(r.floor)) samples.remove(r.floor);
		if (Math.abs(known - lastKnown) > 1e-6) {
			endEvent();
			lastKnown = known;
		}
		List<Sample> l = samples.computeIfAbsent(r.floor, k -> new ArrayList<>());
		Sample s = new Sample();
		s.xp = xp(r);
		s.score = r.score;
		s.at = now;
		double relative = 0, ratio = -1;
		if (steady(r.floor) && team(r) > 0) {
			s.daily = daily(relative(r.floor, s), ratio(l, s, ROUGH), known, left);
			if (left && s.daily == 1) dayRuns = DAILY_RUNS; // heute schon ohne die Mod gespielt
			relative = relative(r.floor, s);
			ratio = ratio(l, s, confirmed ? KNOWN : PLAIN);
		} else if (left) s.daily = DAILY;
		s.factor = known;
		s.event = known != 1;
		if (ratio < 0 && relative / known > limit && (guessed || !confirmed)) { // mehr, als es ohne (weiteres) Event gibt
			s.factor = known * guess(relative / known);
			s.event = s.rough = guessed = true;
			push(s.factor);
			if (known == 1) {
				if (since < 0) since = now;
				confirmed = true;
			}
		} else if (known != 1) {
			if (guessed && relative > 0) endEvent(); // der Bonus obendrauf ist vorbei
			if (ratio > 0) push(ratio);
		} else if (ratio >= JUMP) {
			s.factor = ratio;
			s.event = true;
			push(ratio);
			guessed = false;
			confirmed = since >= 0 || relative > limit;
			if (since < 0) since = now;
		} else if (ratio < 0 && since >= 0 && !(guessed && relative > 0)) {
			// nichts zum Vergleichen (neuer Floor): das Event läuft weiter, sein Anteil wird herausgerechnet
			if (confirmed) {
				s.factor = factor(known);
				s.event = true;
				s.rough = guessed;
			}
		} else {
			if (since >= 0 && !confirmed) unmark(since); // einzelner Ausreißer war doch normal
			endEvent();
		}
		l.add(s);
		if (l.size() > KEEP) removeOldest(l, s.event);
		if (confirmed && now - since > PERMANENT_MS) {
			long start = since;
			samples.values().forEach(o -> {
				if (o.stream().anyMatch(x -> x.at >= start)) o.removeIf(x -> x.at < start);
				o.stream().filter(x -> x.at >= start).forEach(XpRates::unmark);
			});
			limit = Math.max(limit, relative * 1.05);
			endEvent();
		}
	}

	private void endEvent() {
		since = -1;
		confirmed = guessed = false;
		ratios.clear();
	}

	/** Bei langen Events zuerst alte Event-Werte verwerfen, damit der Normalwert erhalten bleibt. */
	private static void removeOldest(List<Sample> l, boolean event) {
		if (event) for (int i = 0; i < l.size(); i++) if (l.get(i).event) {
			l.remove(i);
			return;
		}
		l.removeFirst();
	}

	private void push(double r) {
		ratios.add(r);
		if (ratios.size() > WINDOW) ratios.removeFirst();
	}

	private void unmark(long at) {
		samples.values().forEach(l -> l.stream().filter(s -> s.at == at).forEach(XpRates::unmark));
	}

	private static void unmark(Sample s) {
		s.event = s.rough = false;
		s.factor = 1;
	}

	private static int quality(Sample s) {
		return s.rough ? ROUGH : s.event ? KNOWN : PLAIN;
	}

	private static int quality(List<Sample> l) {
		return l == null ? NONE : l.stream().mapToInt(XpRates::quality).min().orElse(NONE);
	}

	/** Normalwert: Mittel der letzten 10 Runs der besten vorhandenen Güte. @param per300 auf Score 300 umgerechnet */
	private static double mean(List<Sample> l, boolean per300) {
		int best = quality(l), n = 0;
		double sum = 0;
		for (int i = l.size() - 1; i >= 0 && n < WINDOW; i--) {
			Sample s = l.get(i);
			if (quality(s) != best) continue;
			sum += s.xp / s.factor / s.daily / (per300 ? scale(s.score) : 1);
			n++;
		}
		return sum / n;
	}

	/**
	 * Bis 0.4.0 gab es je Klasse eine Liste („M7/HEALER“ selbst gespielt, „M7/HEALER/T“ Team Bonus), und der Tagesbonus galt als Event.
	 * Daraus wird ein Wert je Run, der als geschätzt gilt, bis der erste neue Run auf dem Floor kommt.
	 */
	public XpRates repair() {
		if (samples.keySet().stream().noneMatch(k -> k.contains("/"))) return this;
		Map<String, TreeMap<Long, Sample>> runs = new HashMap<>();
		for (boolean team : new boolean[]{true, false}) samples.forEach((key, l) -> {
			String[] k = key.split("/");
			DungeonClass c = k.length < 2 ? null : DungeonClass.of(k[1]);
			if (c == null || k.length > 2 != team) return;
			for (Sample s : l) {
				if (team) s.xp *= 4;
				Sample same = runs.computeIfAbsent(k[0], f -> new TreeMap<>()).putIfAbsent(s.at, s);
				if (!team && same != null) perks.put(c, s.xp / same.xp);
			}
		});
		samples.clear();
		runs.forEach((floor, m) -> {
			for (Sample s : m.values()) {
				double relative = steady(floor) ? relative(floor, s) : 0;
				if (relative > limit) s.factor *= guess(relative);
				s.event = s.rough = true;
			}
			List<Sample> l = new ArrayList<>(m.values());
			samples.put(floor, new ArrayList<>(l.subList(Math.max(0, l.size() - KEEP), l.size())));
		});
		endEvent();
		return this;
	}

	/** Aktueller Event-Faktor. {@code known}: laut Bürgermeister und Ansage; ab zwei Runs gilt der gemessene Wert, wenn er abweicht. */
	public double factor(double known) {
		boolean current = Math.abs(known - lastKnown) < 1e-6 && (known != 1 ? ratios.size() >= 2 : confirmed);
		double f = current ? ratios.stream().mapToDouble(d -> d).average().orElse(known) : known;
		return off(f, known) < 0.03 ? known : f;
	}

	/** Normalwert nur geschätzt? Dann gab es auf dem Floor bisher nur Runs in einem Event mit unbekanntem Faktor. */
	public boolean rough(String floor) {
		return quality(samples.get(floor)) == ROUGH;
	}

	public boolean measured(String floor) {
		return quality(samples.get(floor)) != NONE;
	}

	/** XP pro Run ohne Event und Tagesbonus, wenn die Klasse selbst gespielt wird. */
	public double main(String floor, DungeonClass c) {
		return normal(floor) * perks.getOrDefault(c, 1d);
	}

	/** Dasselbe als Team Bonus, für jede Klasse gleich. */
	public double off(String floor) {
		return normal(floor) / 4;
	}

	private double normal(String floor) {
		return measured(floor) ? mean(samples.get(floor), false) : BASE.getOrDefault(floor, 0d) * boost();
	}

	/** Eigene Boni, abgelesen am schwersten gemessenen Floor; für noch nicht gespielte Floors. */
	private double boost() {
		double best = 0, boost = USUAL * scale(0);
		for (var e : BASE.entrySet()) {
			if (e.getValue() <= best || !measured(e.getKey())) continue;
			best = e.getValue();
			boost = mean(samples.get(e.getKey()), false) / best;
		}
		return Math.max(0.8, Math.min(2.5, boost));
	}

	/** Alle Boni und Perks voll, Score 300 (M7: 420k). Dazu passen die Zahlen von NoammAddons, egal welcher Spieler. 0 = unbekannter Floor. */
	public static double maxed(String floor) {
		return BASE.getOrDefault(floor, 0d) * 1.4;
	}

	/** @param factor laufendes Event, 1 = Normalwert */
	public Map<DungeonClass, RtcaCalc.Rate> rates(String floor, double factor) {
		Map<DungeonClass, RtcaCalc.Rate> out = new HashMap<>();
		for (DungeonClass c : DungeonClass.values()) out.put(c, new RtcaCalc.Rate(main(floor, c) * factor, off(floor) * factor));
		return out;
	}
}
