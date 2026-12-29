package dev.dungeonprofit.core.log;

import dev.dungeonprofit.core.run.Stats;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Drop-Wand: je seltenem Drop ein Schild mit der Nummer seines Runs, dazu Anzahl, Runs seit dem letzten und Runs je Stück. */
public final class Wall {
	/**
	 * @param run    null = kein Run dazu im Protokoll
	 * @param number der wievielte Run auf diesem Floor, 0 = unbekannt
	 * @param exact  false = der Run ist nur vermutet: der letzte vor dem Kauf
	 * @param ago    vor wie vielen Runs: geschaffte Runs, in denen es den Drop gibt, ab diesem gezählt (1 = der letzte Run)
	 */
	public record Sign(RngItem item, ChestEntry.Drop drop, ChestEntry chest, RunEntry run, int number, boolean exact, int ago) {
		public boolean shiny() {
			return RngItem.shiny(drop);
		}

		private long at() {
			return run == null ? chest.at : run.at;
		}
	}

	/**
	 * @param shiny davon „Shiny“
	 * @param runs  geschaffte Runs im Zeitraum, in denen es den Drop gibt
	 * @param ago   vor wie vielen Runs der letzte kam, auch vor dem Zeitraum; -1 = noch keiner
	 * @param priced false = für mindestens einen fehlt noch der Preis
	 */
	public record Count(RngItem item, long count, long shiny, int runs, int ago, double coins, boolean priced) {
		/** Runs je Stück, -1 = noch keins oder keine Runs dazu im Protokoll */
		public long every() {
			return count == 0 || runs == 0 ? -1 : Math.max(1, Math.round((double) runs / count));
		}
	}

	/** Neuester Run zuerst */
	public final List<Sign> signs;
	/** Bekannte Drops in fester Reihenfolge, soweit es sie auf den gespielten Floors gibt, dann die übrigen */
	public final List<Count> counts = new ArrayList<>();
	/** Geschaffte Runs im Zeitraum */
	public final int runs;
	/** Floors ohne Gesamtzahl von Hypixel (Schilder und letzter Run): die Nummer zählt dort erst ab dem ersten mitgeschriebenen Run dieses Profils */
	public final Set<String> uncounted = new TreeSet<>(Comparator.reverseOrder());

	/** alle geschafften Runs je Floor, neueste zuerst */
	private final Map<String, List<RunEntry>> byFloor;
	private final Map<RunEntry, Integer> numbers = new IdentityHashMap<>();
	private final Set<String> guessed = new LinkedHashSet<>();

	/**
	 * @param totals geschaffte Runs je Floor wie bei Hypixel, soweit bekannt, auf dem Profil {@code profile}
	 * @param floor  null = alle
	 * @param since  frühester Zeitpunkt für Schilder, Anzahl und Schnitt
	 */
	public Wall(Collection<Stats> from, Map<String, Integer> totals, String profile, String floor, long since) {
		List<RunEntry> done = from.stream().flatMap(s -> s.runLog.stream()).filter(r -> r.ok && r.floor != null)
				.sorted(Comparator.comparingLong((RunEntry r) -> r.at).reversed()).toList();
		byFloor = done.stream().collect(Collectors.groupingBy(r -> r.floor));
		// jedes SkyBlock-Profil hat seine eigene Zählung
		byFloor.forEach((f, all) -> all.stream().collect(Collectors.groupingBy(r -> r.on(profile) ? profile : r.profile))
				.forEach((p, own) -> number(f, own, p.equals(profile), totals.get(f))));

		List<RunEntry> shown = floor == null ? done : byFloor.getOrDefault(floor, List.of());
		runs = newer(shown, since - 1);
		Map<RngItem, List<RunEntry>> chances = new HashMap<>();
		List<Sign> all = new ArrayList<>();
		for (Stats s : from)
			for (ChestEntry e : s.chestLog) {
				if (floor != null && !floor.equals(e.floor)) continue;
				for (ChestEntry.Drop d : e.drops) {
					RngItem i = RngItem.of(d);
					if (i != null) all.add(sign(i, d, e, chances.computeIfAbsent(i, k -> on(k, shown))));
				}
			}
		all.sort(Comparator.comparingLong(Sign::at).reversed());
		signs = all.stream().filter(s -> s.chest().at >= since).toList();

		Set<RngItem> items = new LinkedHashSet<>(RngItem.KNOWN);
		for (Sign s : signs) items.add(s.item());
		for (RngItem i : items) {
			List<RunEntry> of = chances.computeIfAbsent(i, k -> on(k, shown));
			List<Sign> mine = signs.stream().filter(s -> s.item().equals(i)).toList();
			if (of.isEmpty() && mine.isEmpty()) continue;
			counts.add(new Count(i, mine.stream().mapToLong(s -> s.drop().amount).sum(), mine.stream().filter(Sign::shiny).mapToLong(s -> s.drop().amount).sum(),
					newer(of, since - 1), all.stream().filter(s -> s.item().equals(i)).mapToInt(Sign::ago).findFirst().orElse(-1),
					mine.stream().mapToDouble(s -> s.drop().coins).sum(), mine.stream().noneMatch(s -> s.drop().unpriced)));
		}

		if (!shown.isEmpty()) uncounted.add(shown.getFirst().floor);
		for (Sign s : signs) if (s.run() != null) uncounted.add(s.run().floor);
		uncounted.retainAll(guessed);
	}

	/**
	 * Vom neuesten Run rückwärts zählen. Seit 0.5.0 kennt ein Run seine Nummer selbst: sie zieht die älteren mit, falls
	 * zwischendurch Runs ohne Mod liegen.
	 *
	 * @param own Runs eines Profils, @param current ist es das aktuelle? Nur dafür gilt {@code total}
	 */
	private void number(String floor, List<RunEntry> own, boolean current, Integer total) {
		int next = own.size();
		if (current && total != null) next = total;
		else {
			int i = 0;
			while (i < own.size() && own.get(i).no == 0) i++;
			if (i < own.size()) next = own.get(i).no + i;
			else if (current) guessed.add(floor);
			else return;
		}
		for (RunEntry r : own) {
			int n = r.no > 0 ? Math.min(r.no, next) : next;
			numbers.put(r, Math.max(0, n));
			next = n - 1;
		}
	}

	private static List<RunEntry> on(RngItem i, List<RunEntry> runs) {
		return runs.stream().filter(r -> i.on(r.floor)).toList();
	}

	/** Wie viele Runs endeten nach {@code at}? @param runs neueste zuerst */
	private static int newer(List<RunEntry> runs, long at) {
		int low = 0, high = runs.size();
		while (low < high) {
			int mid = (low + high) / 2;
			if (runs.get(mid).at > at) low = mid + 1;
			else high = mid;
		}
		return low;
	}

	private Sign sign(RngItem i, ChestEntry.Drop d, ChestEntry e, List<RunEntry> chances) {
		long mark = e.run > 0 ? e.run : e.at;
		List<RunEntry> own = byFloor.getOrDefault(e.floor, List.of());
		int before = newer(own, mark);
		RunEntry run = before < own.size() ? own.get(before) : null;
		return new Sign(i, d, e, run, numbers.getOrDefault(run, 0), run != null && run.at == e.run, 1 + newer(chances, run == null ? mark : run.at));
	}
}
