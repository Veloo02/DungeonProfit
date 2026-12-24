package dev.dungeonprofit.core.log;

import dev.dungeonprofit.core.run.Splits;
import dev.dungeonprofit.core.run.Stats;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Zahlen für das Statistik-Fenster: Runs und Truhen einer oder mehrerer Sessions, gefiltert nach Floor und Zeitraum. */
public final class Report {
	/** @param priced false = kein Teil davon hat einen Preis */
	public record Drop(String name, long amount, double coins, boolean priced, int color) {
	}

	public record Split(String name, long median, long best) {
	}

	/** Einzelner teurer Drop. @param runsAgo seither geschaffte Runs */
	public record Rare(ChestEntry chest, ChestEntry.Drop drop, int runsAgo) {
	}

	/** Geschaffte Runs mit einer Gemeinsamkeit (Mitspieler, Floor, eigene Klasse), neueste zuerst, nie leer. @param average in ms */
	public record Group(String name, List<RunEntry> runs, long average, double sPlusRate) {
		Group(String name, List<RunEntry> runs) {
			this(name, runs, runs.stream().mapToLong(e -> e.ms).sum() / runs.size(), Report.sPlusRate(runs));
		}
	}

	/** Gekaufte Truhen einer Sorte */
	public record Kind(String name, int count, double profit) {
	}

	/** Sessions mit mindestens einem passenden Eintrag, in der übergebenen Reihenfolge */
	public final List<Stats> sessions = new ArrayList<>();
	/** neueste zuerst, {@code done} nur geschaffte */
	public final List<RunEntry> runs = new ArrayList<>(), done;
	/** neueste zuerst, auch Kismets ohne Kauf */
	public final List<ChestEntry> chests = new ArrayList<>();
	/** Zeit in Runs und dieselbe mit Downtime; trifft der Filter nur einen Teil einer Session, zählt dort nur die Run-Zeit */
	public long playedMs, totalMs;
	public double loot, chestCoins, keyCoins, kismetCoins;
	/** Anzahl gekaufter Truhen, dabei benutzter Keys und aller Kismets */
	public int opened, keys, kismets;
	// Aus den geschafften Runs, hier einmal gerechnet: das Fenster fragt in jedem Bild danach
	private final long average, median, best;
	private final double sPlusRate, averageScore;
	private final String splitFloor;

	/** @param floor null = alle, @param since frühester Zeitpunkt */
	public Report(Collection<Stats> from, String floor, long since) {
		for (Stats s : from) {
			List<RunEntry> r = s.runLog.stream().filter(e -> e.at >= since && (floor == null || floor.equals(e.floor))).toList();
			List<ChestEntry> c = s.chestLog.stream().filter(e -> e.at >= since && (floor == null || floor.equals(e.floor))).toList();
			if (r.isEmpty() && c.isEmpty()) continue;
			sessions.add(s);
			runs.addAll(r);
			chests.addAll(c);
			if (r.size() == s.runLog.size()) {
				playedMs += s.runMs;
				totalMs += s.totalMs();
			} else for (RunEntry e : r) {
				playedMs += e.ms;
				totalMs += e.ms;
			}
		}
		runs.sort(Comparator.comparingLong((RunEntry e) -> e.at).reversed());
		chests.sort(Comparator.comparingLong((ChestEntry e) -> e.at).reversed());
		done = runs.stream().filter(e -> e.ok).toList();
		List<Long> ms = done.stream().map(e -> e.ms).toList();
		average = ms.isEmpty() ? -1 : ms.stream().mapToLong(m -> m).sum() / ms.size();
		median = ms.isEmpty() ? -1 : median(ms);
		best = ms.isEmpty() ? -1 : Collections.min(ms);
		sPlusRate = done.isEmpty() ? Double.NaN : sPlusRate(done);
		averageScore = done.stream().filter(e -> e.score > 0).mapToInt(e -> e.score).average().orElse(Double.NaN);
		splitFloor = done.stream().filter(e -> e.floor != null && !e.splits.isEmpty()).map(e -> e.floor).findFirst().orElse(null);
		for (ChestEntry e : chests) {
			loot += e.loot();
			chestCoins += e.coins;
			keyCoins += e.keyCost;
			kismetCoins += e.kismetCost;
			if (e.opened) opened++;
			if (e.key) keys++;
			if (e.kismetCost > 0 || e.kismetUnpriced) kismets++;
		}
	}

	public double cost() {
		return chestCoins + keyCoins + kismetCoins;
	}

	public double profit() {
		return loot - cost();
	}

	/** NaN ohne Truhe */
	public double perChest() {
		return opened == 0 ? Double.NaN : profit() / opened;
	}

	/** NaN unter 5 min, wie im Panel */
	public double perHour(boolean withDowntime) {
		long ms = withDowntime ? totalMs : playedMs;
		return ms < 5 * 60_000 ? Double.NaN : profit() * 3_600_000 / ms;
	}

	/** -1 ohne geschafften Run, ebenso {@link #median} und {@link #best} */
	public long average() {
		return average;
	}

	public long median() {
		return median;
	}

	public long best() {
		return best;
	}

	/** Anteil 0–1 der geschafften Runs, NaN ohne */
	public double sPlusRate() {
		return sPlusRate;
	}

	private static double sPlusRate(List<RunEntry> runs) {
		return runs.stream().filter(RunEntry::sPlus).count() / (double) runs.size();
	}

	public double averageScore() {
		return averageScore;
	}

	/** Durchschnitt je geschafftem Run, NaN = nie gesehen */
	public double averageOf(ToIntFunction<RunEntry> count) {
		return done.stream().mapToInt(count).filter(n -> n >= 0).average().orElse(Double.NaN);
	}

	/** Drops zusammengefasst, wertvollste zuerst, ohne Preis am Ende. */
	public List<Drop> drops() {
		Map<String, Drop> by = new HashMap<>();
		for (ChestEntry e : chests)
			for (ChestEntry.Drop d : e.drops)
				by.merge(d.name, new Drop(d.name, d.amount, d.coins, !d.unpriced, d.color), (a, b) ->
						new Drop(a.name(), a.amount() + b.amount(), a.coins() + b.coins(), a.priced() || b.priced(), a.color() != 0 ? a.color() : b.color()));
		return by.values().stream().sorted(Comparator.comparing((Drop d) -> !d.priced()).thenComparingDouble(d -> -d.coins())
				.thenComparingLong(d -> -d.amount()).thenComparing(Drop::name)).toList();
	}

	/** Drops ab {@code min} Coins je Stück, neueste zuerst. */
	public List<Rare> rare(double min) {
		List<Rare> out = new ArrayList<>();
		int newer = 0; // Runs und Truhen sind beide neueste zuerst sortiert
		for (ChestEntry e : chests) {
			while (newer < done.size() && done.get(newer).at > e.at) newer++;
			for (ChestEntry.Drop d : e.drops) if (d.amount > 0 && d.coins / d.amount >= min) out.add(new Rare(e, d, newer));
		}
		return out;
	}

	/** Nach Mitspielern, Floors oder Klassen gruppiert, größte Gruppe zuerst. Ein Run kann in mehreren Gruppen stehen. */
	private List<Group> group(Function<RunEntry, Collection<String>> names) {
		Map<String, List<RunEntry>> by = new HashMap<>();
		for (RunEntry e : done) for (String name : names.apply(e)) by.computeIfAbsent(name, k -> new ArrayList<>()).add(e);
		return by.entrySet().stream().map(e -> new Group(e.getKey(), e.getValue()))
				.sorted(Comparator.comparingInt((Group g) -> -g.runs().size()).thenComparing(Group::name)).toList();
	}

	public List<Group> mates() {
		return group(e -> e.party.keySet());
	}

	public List<Group> byFloor() {
		return group(e -> e.floor == null ? List.of() : List.of(e.floor));
	}

	/** Nach der selbst gespielten Klasse */
	public List<Group> byClass() {
		return group(e -> e.played == null ? List.of() : List.of(e.played.label));
	}

	/** Truhensorten, nach Gewinn je Truhe, ohne Kismets: die stehen für sich in {@link #kismetCoins}. */
	public List<Kind> kinds() {
		Map<String, Kind> by = new HashMap<>();
		for (ChestEntry e : chests) if (e.opened) by.merge(e.type, new Kind(e.type, 1, e.ownProfit()), (a, b) -> new Kind(a.name(), a.count() + b.count(), a.profit() + b.profit()));
		return by.values().stream().sorted(Comparator.comparingDouble(k -> -k.profit() / k.count())).toList();
	}

	/** Floor, dessen Abschnitte gezeigt werden: der zuletzt geschaffte mit Splits, null = keiner */
	public String splitFloor() {
		return splitFloor;
	}

	public List<Split> splits(String floor) {
		Map<String, List<Long>> by = new HashMap<>();
		for (RunEntry e : done)
			if (floor != null && floor.equals(e.floor)) e.splits.forEach((name, ms) -> by.computeIfAbsent(name, k -> new ArrayList<>()).add(ms));
		return Splits.ORDER.stream().filter(by::containsKey).map(n -> new Split(n, median(by.get(n)), Collections.min(by.get(n)))).toList();
	}

	/** Alle Floors im Protokoll: M7 … M1, F7 … F1 */
	public static List<String> floors(Collection<Stats> from) {
		return from.stream().flatMap(s -> s.runLog.stream()).map(e -> e.floor).filter(Objects::nonNull).distinct().sorted(Comparator.reverseOrder()).toList();
	}

	static long median(List<Long> values) {
		List<Long> v = values.stream().sorted().toList();
		int n = v.size();
		return n % 2 == 1 ? v.get(n / 2) : (v.get(n / 2 - 1) + v.get(n / 2)) / 2;
	}
}
