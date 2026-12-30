package dev.dungeonprofit.core.log;

import dev.dungeonprofit.core.run.Records;
import dev.dungeonprofit.core.run.Stats;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Drop-Wand: jeder seltene Drop mit der Nummer seines Runs, dazu Anzahl, Runs seit dem letzten und Runs je Stück. */
public final class Wall {
	/**
	 * @param run    null = kein Run dazu im Protokoll
	 * @param number der wievielte Run auf diesem Floor, 0 = unbekannt
	 * @param exact  false = ihr Run steht nicht im Protokoll oder nicht fest, genommen ist der letzte davor
	 * @param ago    vor wie vielen Runs: geschaffte Runs, in denen es den Drop gibt, ab diesem gezählt (1 = der letzte Run),
	 *               auch die, die hier fehlen: auf einem Floor also immer Gesamtzahl minus Nummer plus 1
	 */
	public record Entry(RngItem item, ChestEntry.Drop drop, ChestEntry chest, RunEntry run, int number, boolean exact, int ago) {
		public boolean shiny() {
			return RngItem.shiny(drop);
		}

		private long at() {
			return run == null ? mark(chest) : run.at;
		}
	}

	/**
	 * @param item  null = mehrere zusammen, siehe {@link #sum}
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

	/** Drops im Zeitraum, neuester Run zuerst */
	public final List<Entry> entries;
	/** Bekannte Drops in fester Reihenfolge, soweit schon einer kam oder es sie auf einem der meistgespielten Floors gibt, dann die übrigen */
	public final List<Count> counts = new ArrayList<>();
	/** Geschaffte Runs im Zeitraum */
	public final int runs;
	/** Der wievielte Run war der neueste auf diesem Floor? Nur Floors, auf denen dieses Profil schon gespielt hat, der zuletzt gespielte zuerst */
	public final Map<String, Integer> latest = new LinkedHashMap<>();
	/** Floors ohne Gesamtzahl von Hypixel (mit Drops und der zuletzt gespielte): die Nummer zählt dort erst ab dem ersten mitgeschriebenen Run dieses Profils */
	public final Set<String> uncounted = new TreeSet<>(Comparator.reverseOrder());

	/** So viele fehlende Runs erklärt ein Absturz. Sind es mehr, lief die Mod nicht. */
	private static final int CRASHES = 5;
	/** Auf so viel seltener gespielten Floors zeigt niemand gern, was dort noch fehlt */
	private static final int RARELY = 10;

	private final long since;
	/** auch von vor dem Zeitraum, neuester Run zuerst */
	private final List<Entry> all = new ArrayList<>();
	/** Geschaffte Runs je gezeigtem Floor, neueste zuerst */
	private final Map<String, List<RunEntry>> byFloor;
	private final Map<RunEntry, Integer> numbers = new IdentityHashMap<>();
	/** So viele Runs fehlen hier nach diesem auf seinem Floor */
	private final Map<RunEntry, Integer> unseen = new IdentityHashMap<>();
	private final Set<String> guessed = new LinkedHashSet<>();

	/**
	 * @param rec    Gesamtzahlen von Hypixel, soweit bekannt, auf dem Profil {@code profile}
	 * @param floor  null = alle
	 * @param since  frühester Zeitpunkt für Drops, Anzahl und Schnitt
	 */
	public Wall(Collection<Stats> from, Records rec, String profile, String floor, long since) {
		this.since = since;
		List<RunEntry> done = from.stream().flatMap(s -> s.runLog.stream()).filter(r -> r.ok && r.floor != null && (floor == null || floor.equals(r.floor)))
				.sorted(Comparator.comparingLong((RunEntry r) -> r.at).reversed()).toList();
		runs = newer(done, since - 1);
		byFloor = done.stream().collect(Collectors.groupingBy(r -> r.floor, LinkedHashMap::new, Collectors.toList()));
		byFloor.forEach((f, all) -> {
			// jedes SkyBlock-Profil hat seine eigene Zählung
			all.stream().collect(Collectors.groupingBy(r -> r.on(profile) ? profile : r.profile)).forEach((p, own) -> number(f, own, p.equals(profile), rec));
			int sum = 0;
			for (RunEntry r : all) unseen.put(r, sum += unseen.getOrDefault(r, 0));
		});

		for (Stats s : from)
			for (ChestEntry e : s.chestLog) {
				if (floor != null && !floor.equals(e.floor)) continue;
				for (ChestEntry.Drop d : e.drops) {
					RngItem i = RngItem.of(d);
					if (i != null) all.add(entry(i, d, e));
				}
			}
		all.sort(Comparator.comparingLong(Entry::at).reversed());
		entries = all.stream().filter(e -> e.chest().at >= since).toList();

		int most = byFloor.values().stream().mapToInt(List::size).max().orElse(0);
		List<String> usual = byFloor.keySet().stream().filter(f -> byFloor.get(f).size() * RARELY >= most).toList();
		Set<RngItem> items = new LinkedHashSet<>(RngItem.KNOWN);
		for (Entry e : entries) items.add(e.item());
		for (RngItem i : items)
			if (usual.stream().anyMatch(i::on) || entries.stream().anyMatch(e -> e.item().equals(i))) counts.add(count(List.of(i)));

		if (!done.isEmpty()) uncounted.add(done.getFirst().floor);
		for (Entry e : entries) if (e.run() != null) uncounted.add(e.run().floor);
		uncounted.retainAll(guessed);
	}

	/** Die Drops mit diesen Namen zusammen. Leer = alle, dann zählt jeder Run, auch auf Floors ohne seltene Drops. */
	public Count sum(Set<String> names) {
		Count c = count(counts.stream().map(Count::item).filter(i -> names.isEmpty() || names.contains(i.name())).toList());
		return names.isEmpty() ? new Count(null, c.count(), c.shiny(), runs, c.ago(), c.coins(), c.priced()) : c;
	}

	private Count count(List<RngItem> of) {
		List<Entry> mine = entries.stream().filter(e -> of.contains(e.item())).toList();
		return new Count(of.size() == 1 ? of.getFirst() : null, mine.stream().mapToLong(e -> e.drop().amount).sum(), mine.stream().filter(Entry::shiny).mapToLong(e -> e.drop().amount).sum(),
				byFloor.keySet().stream().filter(f -> of.stream().anyMatch(i -> i.on(f))).mapToInt(f -> newer(byFloor.get(f), since - 1)).sum(),
				all.stream().filter(e -> of.contains(e.item())).mapToInt(Entry::ago).findFirst().orElse(-1),
				mine.stream().mapToDouble(e -> e.drop().coins).sum(), mine.stream().noneMatch(e -> e.drop().unpriced));
	}

	/**
	 * Vom neuesten Run rückwärts zählen. Seit 0.5.0 kennt ein Run seine Nummer selbst: sie zieht die älteren mit, falls
	 * zwischendurch Runs ohne Mod liegen.
	 *
	 * @param own Runs eines Profils, @param current ist es das aktuelle? Nur dafür gilt {@code rec}
	 */
	private void number(String floor, List<RunEntry> own, boolean current, Records rec) {
		List<Records.Reading> looks = current ? looks(floor, own, rec) : List.of();
		int[] missed = missed(own, looks);
		Integer total = rec.completions.get(floor);
		int next = own.size();
		if (current && total != null) next = total;
		else {
			int i = 0;
			while (i < own.size() && own.get(i).no == 0) i++;
			if (i < own.size()) next = own.get(i).no + missed[i] + i;
			else if (current) guessed.add(floor);
			else return;
		}
		if (current) latest.put(floor, next);
		int counted = next + 1, before = looks.isEmpty() ? -1 : newer(own, looks.getFirst().at);
		for (int i = 0; i < own.size(); i++) {
			// vor dem ersten Blick gab es keine Nummern, er zeigte die des neuesten Runs
			counted = own.get(i).no > 0 ? own.get(i).no : i == before ? looks.getFirst().before() : counted - 1;
			int n = Math.min(counted + missed[i], next);
			numbers.put(own.get(i), Math.max(0, n));
			unseen.put(own.get(i), next - n); // die Lücke bis zum nächsten, zusammengezählt wird danach
			next = n - 1;
		}
	}

	/**
	 * Zeigte Hypixel mehr Runs als hier gezählt, fehlen welche. Wann sie waren, steht nirgends: angenommen wird die längste
	 * Pause seit dem Blick davor. Runs nach der Pause rücken auf, die älteren behalten ihre Nummer.
	 *
	 * @param own neueste zuerst
	 * @return um wie viel jeder Run aufrückt
	 */
	private static int[] missed(List<RunEntry> own, List<Records.Reading> looks) {
		int[] out = new int[own.size()];
		int from = own.size();
		while (from > 0 && own.get(from - 1).no == 0) from--; // zählen rückwärts vom ersten mit Nummer
		long since = -1;
		for (Records.Reading r : looks) {
			int to = newer(own, r.at), cut = from;
			if (r.missed() > 0 && to < from) {
				long longest = since < 0 ? -1 : pause(own.get(from - 1), since);
				for (int i = from - 1; i > to; i--) {
					long p = pause(own.get(i - 1), own.get(i).at);
					if (p <= longest) continue;
					longest = p;
					cut = i;
				}
				if (r.missed() > CRASHES && r.at - own.get(to).at > longest) cut = to;
				Arrays.fill(out, to, cut, r.missed());
			}
			from = Math.min(from, to);
			since = r.at;
		}
		return out;
	}

	/**
	 * Alle Blicke auf Hypixels Zahl, älteste zuerst. 0.5.0 übernahm sie, ohne sich den Blick zu merken: Davon bleibt nur ein
	 * Sprung in den Nummern. Nach dem ersten bekannten Blick ist jeder Sprung erklärt oder eine gelöschte Session.
	 */
	private static List<Records.Reading> looks(String floor, List<RunEntry> own, Records rec) {
		List<Records.Reading> out = new ArrayList<>(rec.readings.stream().filter(r -> floor.equals(r.floor)).toList());
		Integer total = rec.completions.get(floor);
		if (total == null) return out;
		Records.Reading first = out.isEmpty() ? null : out.getFirst();
		int next = 1 + (first == null ? total : first.before());
		long until = first == null ? Long.MAX_VALUE : first.at;
		for (RunEntry r : own.subList(newer(own, until), own.size())) {
			if (r.no == 0) break;
			if (next - r.no > 1) {
				Records.Reading jump = new Records.Reading();
				jump.at = Math.max(until, r.at);
				jump.total = next - 1;
				jump.counted = r.no;
				out.addFirst(jump);
			}
			next = r.no;
			until = r.at - r.ms;
		}
		return out;
	}

	/** Zeit zwischen {@code end} und dem Beginn des Runs */
	private static long pause(RunEntry next, long end) {
		return next.at - next.ms - end;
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

	/** Ende des Runs, aus dem die Truhe stammt; unbekannt (Truhen von vor 0.5.0): der Kauf */
	private static long mark(ChestEntry e) {
		return e.run > 0 ? e.run : e.at;
	}

	private Entry entry(RngItem i, ChestEntry.Drop d, ChestEntry e) {
		long mark = mark(e);
		List<RunEntry> own = byFloor.getOrDefault(e.floor, List.of());
		int before = newer(own, mark);
		RunEntry run = before < own.size() ? own.get(before) : null;
		int ago = 1;
		for (String f : byFloor.keySet()) {
			if (!i.on(f)) continue;
			List<RunEntry> on = byFloor.get(f);
			int newer = newer(on, run == null ? mark : run.at), last = newer < on.size() && on.get(newer) == run ? newer : newer - 1;
			ago += newer + (last < 0 ? 0 : unseen.get(on.get(last)));
		}
		return new Entry(i, d, e, run, numbers.getOrDefault(run, 0), run != null && run.at == e.run, ago);
	}
}
