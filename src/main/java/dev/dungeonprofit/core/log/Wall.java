package dev.dungeonprofit.core.log;

import dev.dungeonprofit.core.run.Records;
import dev.dungeonprofit.core.run.Stats;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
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
	 * @param ago    vor wie vielen Runs: geschaffte Runs, in denen es den Drop gibt, ab diesem gezählt (1 = der letzte Run),
	 *               auch die, die hier fehlen: auf einem Floor also immer Gesamtzahl minus Nummer plus 1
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

	/** So viele fehlende Runs erklärt ein Absturz. Sind es mehr, lief die Mod nicht. */
	private static final int CRASHES = 5;

	/** Geschaffte Runs je gezeigtem Floor, neueste zuerst */
	private final Map<String, List<RunEntry>> byFloor;
	private final Map<RunEntry, Integer> numbers = new IdentityHashMap<>();
	/** So viele Runs fehlen hier nach diesem auf seinem Floor */
	private final Map<RunEntry, Integer> unseen = new IdentityHashMap<>();
	private final Set<String> guessed = new LinkedHashSet<>();

	/**
	 * @param rec    Gesamtzahlen von Hypixel, soweit bekannt, auf dem Profil {@code profile}
	 * @param floor  null = alle
	 * @param since  frühester Zeitpunkt für Schilder, Anzahl und Schnitt
	 */
	public Wall(Collection<Stats> from, Records rec, String profile, String floor, long since) {
		List<RunEntry> done = from.stream().flatMap(s -> s.runLog.stream()).filter(r -> r.ok && r.floor != null && (floor == null || floor.equals(r.floor)))
				.sorted(Comparator.comparingLong((RunEntry r) -> r.at).reversed()).toList();
		runs = newer(done, since - 1);
		byFloor = done.stream().collect(Collectors.groupingBy(r -> r.floor));
		byFloor.forEach((f, all) -> {
			// jedes SkyBlock-Profil hat seine eigene Zählung
			all.stream().collect(Collectors.groupingBy(r -> r.on(profile) ? profile : r.profile)).forEach((p, own) -> number(f, own, p.equals(profile), rec));
			int sum = 0;
			for (RunEntry r : all) unseen.put(r, sum += unseen.getOrDefault(r, 0));
		});

		List<Sign> all = new ArrayList<>();
		for (Stats s : from)
			for (ChestEntry e : s.chestLog) {
				if (floor != null && !floor.equals(e.floor)) continue;
				for (ChestEntry.Drop d : e.drops) {
					RngItem i = RngItem.of(d);
					if (i != null) all.add(sign(i, d, e));
				}
			}
		all.sort(Comparator.comparingLong(Sign::at).reversed());
		signs = all.stream().filter(s -> s.chest().at >= since).toList();

		Set<RngItem> items = new LinkedHashSet<>(RngItem.KNOWN);
		for (Sign s : signs) items.add(s.item());
		for (RngItem i : items) {
			List<Sign> mine = signs.stream().filter(s -> s.item().equals(i)).toList();
			if (mine.isEmpty() && byFloor.keySet().stream().noneMatch(i::on)) continue;
			counts.add(new Count(i, mine.stream().mapToLong(s -> s.drop().amount).sum(), mine.stream().filter(Sign::shiny).mapToLong(s -> s.drop().amount).sum(),
					byFloor.keySet().stream().filter(i::on).mapToInt(f -> newer(byFloor.get(f), since - 1)).sum(), all.stream().filter(s -> s.item().equals(i)).mapToInt(Sign::ago).findFirst().orElse(-1),
					mine.stream().mapToDouble(s -> s.drop().coins).sum(), mine.stream().noneMatch(s -> s.drop().unpriced)));
		}

		if (!done.isEmpty()) uncounted.add(done.getFirst().floor);
		for (Sign s : signs) if (s.run() != null) uncounted.add(s.run().floor);
		uncounted.retainAll(guessed);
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

	private Sign sign(RngItem i, ChestEntry.Drop d, ChestEntry e) {
		long mark = e.run > 0 ? e.run : e.at;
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
		return new Sign(i, d, e, run, numbers.getOrDefault(run, 0), run != null && run.at == e.run, ago);
	}
}
