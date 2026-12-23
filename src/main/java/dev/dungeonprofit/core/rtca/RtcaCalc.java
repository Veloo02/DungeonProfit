package dev.dungeonprofit.core.rtca;

import java.util.EnumMap;
import java.util.Map;

/**
 * Runs bis Class Average 50 (docs/RTCA.md): kleinstes N, bei dem jede Klasse mit x[c] eigenen Runs und N − x[c] Team-Bonus-Runs
 * auf Level 50 kommt und Σ x[c] ≤ N gilt. Exakt per Binärsuche. Annahme: Party mit allen fünf Klassen.
 */
public final class RtcaCalc {
	/** @param runs insgesamt nötige Runs, @param plays davon je Klasse selbst gespielt, @param next Klasse mit den meisten nötigen Runs (null = fertig) */
	public record Result(long runs, Map<DungeonClass, Long> plays, DungeonClass next) {
	}

	/** XP pro Run: selbst gespielt / als Team Bonus. */
	public record Rate(double main, double off) {
	}

	private RtcaCalc() {
	}

	/** @return null, wenn eine Klasse ohne XP-Stand oder brauchbare Rate ist */
	public static Result calc(Map<DungeonClass, Double> xp, Map<DungeonClass, Rate> rates, DungeonClass tieBreak) {
		Map<DungeonClass, Double> need = new EnumMap<>(DungeonClass.class);
		boolean done = true;
		for (DungeonClass c : DungeonClass.values()) {
			Double have = xp.get(c);
			if (have == null) return null;
			double n = Math.max(0, ClassXp.LEVEL_50 - have);
			need.put(c, n);
			if (n <= 0) continue;
			done = false;
			Rate r = rates.get(c);
			if (r == null || !(r.main() > r.off()) || r.off() < 0) return null;
		}
		if (done) {
			Map<DungeonClass, Long> zero = new EnumMap<>(DungeonClass.class);
			for (DungeonClass c : DungeonClass.values()) zero.put(c, 0L);
			return new Result(0, zero, null);
		}
		long lo = 0, hi = 1;
		while (total(plays(hi, need, rates)) > hi) hi *= 2;
		while (lo < hi) {
			long mid = (lo + hi) >>> 1;
			if (total(plays(mid, need, rates)) <= mid) hi = mid;
			else lo = mid + 1;
		}
		Map<DungeonClass, Long> plays = plays(lo, need, rates);
		DungeonClass next = null;
		for (DungeonClass c : DungeonClass.values()) {
			if (need.get(c) <= 0) continue;
			if (next == null || plays.get(c) > plays.get(next) || plays.get(c).equals(plays.get(next)) && c == tieBreak) next = c;
		}
		return new Result(lo, plays, next);
	}

	private static Map<DungeonClass, Long> plays(long n, Map<DungeonClass, Double> need, Map<DungeonClass, Rate> rates) {
		Map<DungeonClass, Long> out = new EnumMap<>(DungeonClass.class);
		for (DungeonClass c : DungeonClass.values()) {
			double left = need.get(c);
			if (left <= 0) {
				out.put(c, 0L);
				continue;
			}
			Rate r = rates.get(c);
			double miss = left - n * r.off();
			out.put(c, miss <= 0 ? 0L : (long) Math.ceil(miss / (r.main() - r.off()) - 1e-9));
		}
		return out;
	}

	private static long total(Map<DungeonClass, Long> plays) {
		long s = 0;
		for (long v : plays.values()) s += v;
		return s;
	}
}
