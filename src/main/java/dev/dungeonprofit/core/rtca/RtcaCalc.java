package dev.dungeonprofit.core.rtca;

import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;

/**
 * Runs bis Class Average 50 (docs/RTCA.md): kleinstes N, bei dem jede Klasse mit x[c] eigenen Runs und N − x[c] Team-Bonus-Runs
 * auf Level 50 kommt und Σ x[c] ≤ N gilt. Exakt per Binärsuche. Annahme: Party mit allen fünf Klassen.
 * <p>Gerechnet wird ganzzahlig in Hundertsteln XP: Hypixel nennt eine Nachkommastelle, das Mittel aus zehn Runs hat höchstens zwei.
 */
public final class RtcaCalc {
	/** @param runs insgesamt nötige Runs (0 = fertig), @param plays davon je Klasse selbst gespielt, zusammen {@code runs} */
	public record Result(long runs, Map<DungeonClass, Long> plays) {
		/** Klasse mit den meisten eigenen Runs */
		public DungeonClass most() {
			return Collections.max(plays.entrySet(), Map.Entry.comparingByValue()).getKey();
		}
	}

	/** XP pro Run: selbst gespielt / als Team Bonus. */
	public record Rate(double main, double off) {
	}

	/** Eine Klasse in Hundertsteln XP. @param left fehlt bis 50, @param off kommt mit jedem Run, @param more obendrauf, wenn man sie selbst spielt */
	private record Need(long left, long off, long more) {
		/** So oft muss man sie bei n Runs insgesamt selbst spielen. */
		long own(long n) {
			long miss = off > 0 && n > left / off ? 0 : left - n * off;
			return miss <= 0 ? 0 : (miss - 1) / more + 1; // aufgerundet
		}
	}

	private RtcaCalc() {
	}

	/** Für jede Klasse dasselbe, als Team Bonus ein Viertel. */
	public static Map<DungeonClass, Rate> flat(double main) {
		Map<DungeonClass, Rate> out = new EnumMap<>(DungeonClass.class);
		for (DungeonClass c : DungeonClass.values()) out.put(c, new Rate(main, main / 4));
		return out;
	}

	private static long hundredths(double xp) {
		return Math.round(xp * 100);
	}

	/** @return null, wenn eine Klasse ohne XP-Stand oder brauchbare Rate ist */
	public static Result calc(Map<DungeonClass, Double> xp, Map<DungeonClass, Rate> rates) {
		Map<DungeonClass, Need> need = new EnumMap<>(DungeonClass.class);
		for (DungeonClass c : DungeonClass.values()) {
			Double have = xp.get(c);
			if (have == null) return null;
			long left = hundredths(ClassXp.LEVEL_50 - Math.max(0, have));
			if (left <= 0) {
				need.put(c, new Need(0, 0, 1));
				continue;
			}
			Rate r = rates.get(c);
			long main = r == null ? 0 : hundredths(r.main()), off = r == null ? 0 : hundredths(r.off());
			if (off < 0 || main <= off) return null;
			need.put(c, new Need(left, off, main - off));
		}
		long lo = 0, hi = 1;
		while (total(need, hi) > hi) hi *= 2;
		while (lo < hi) {
			long mid = (lo + hi) >>> 1;
			if (total(need, mid) <= mid) hi = mid;
			else lo = mid + 1;
		}
		Map<DungeonClass, Long> plays = new EnumMap<>(DungeonClass.class);
		for (var e : need.entrySet()) plays.put(e.getKey(), e.getValue().own(lo));
		// durch das Aufrunden bleiben ein paar Runs übrig: die spielt man mit der Klasse, die am meisten braucht
		DungeonClass most = Collections.max(plays.keySet(), Comparator.comparing(plays::get).thenComparing(c -> need.get(c).left()));
		plays.merge(most, lo - total(need, lo), Long::sum);
		return new Result(lo, plays);
	}

	private static long total(Map<DungeonClass, Need> need, long n) {
		long s = 0;
		for (Need c : need.values()) s += c.own(n);
		return s;
	}
}
