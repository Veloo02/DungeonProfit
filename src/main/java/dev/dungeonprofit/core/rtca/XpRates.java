package dev.dungeonprofit.core.rtca;

import dev.dungeonprofit.core.run.RunLines;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gemessene Klassen-XP pro Run aus dem Endblock, je Floor und Klasse, getrennt nach „selbst gespielt“ und „Team Bonus“
 * (eigene Essence-Perks könnten nur auf eines wirken). Normalwerte sind immer ohne Event; das Event ist ein Faktor für alles.
 * <p>Unbekannte Events: zwei Runs in Folge ≥ 4 % über normal = Bonus, der erste normale Run beendet ihn.
 * Runs ohne Vergleichswert (erster auf einem Floor) ändern daran nichts.
 */
public final class XpRates {
	static final int KEEP = 40, WINDOW = 10;
	static final double JUMP = 1.04;
	/** Länger als jedes bekannte Event (7 Tage) → dauerhafte Verbesserung, wird zum Normalwert. */
	static final long PERMANENT_MS = 8L * 24 * 3_600_000;

	/** Ein Messwert. {@code event}: während eines Events, zählt nicht zum Normalwert, solange es normale gibt. */
	public static final class Sample {
		public double xp;
		public double factor = 1;
		public boolean event;
		public long at;
	}

	/** „M7/HEALER“ und „M7/HEALER/T“ (Team Bonus) */
	public Map<String, List<Sample>> samples = new HashMap<>();
	/** Floors mit mindestens einem S+-Run; dort zählen nur noch S+-Runs */
	public Set<String> sPlusFloors = new HashSet<>();
	/** gemessene Faktoren des laufenden Events */
	public List<Double> ratios = new ArrayList<>();
	/** Faktor, der beim letzten Run bekannt war (Bürgermeister) */
	public double lastKnown = 1;
	/** Beginn des unbekannten Events oder -1; {@code confirmed} ab dem zweiten Run */
	public long since = -1;
	public boolean confirmed;

	private static final Map<String, Double> BASE = Map.ofEntries(Map.entry("F1", 110d), Map.entry("F2", 220d), Map.entry("F3", 560d),
			Map.entry("F4", 1420d), Map.entry("F5", 2400d), Map.entry("F6", 4880d), Map.entry("F7", 28_000d), Map.entry("M1", 15_000d),
			Map.entry("M2", 20_000d), Map.entry("M3", 35_000d), Map.entry("M4", 55_000d), Map.entry("M5", 70_000d),
			Map.entry("M6", 100_000d), Map.entry("M7", 300_000d));

	private static String key(String floor, DungeonClass c, boolean team) {
		return floor + "/" + c.name() + (team ? "/T" : "");
	}

	public void addRun(String floor, Collection<RunLines.Xp> xp, boolean sPlus, double known, long now) {
		if (floor == null || xp.isEmpty()) return;
		if (!sPlus && sPlusFloors.contains(floor)) return;
		if (sPlus && sPlusFloors.add(floor)) samples.keySet().removeIf(k -> k.startsWith(floor + "/"));

		double ratio = ratio(floor, xp);
		if (Math.abs(known - lastKnown) > 1e-6) {
			ratios.clear();
			if (since >= 0 && !confirmed) unmark(since);
			since = -1;
			confirmed = false;
			lastKnown = known;
		}
		boolean event = known != 1;
		if (event) {
			if (ratio > 0) push(ratio);
		} else if (ratio >= JUMP) {
			event = true;
			if (since < 0) since = now;
			else confirmed = true;
			push(ratio);
		} else if (ratio < 0 && since >= 0) {
			// nichts zum Vergleichen (neuer Floor): das Event läuft weiter, sein Anteil wird herausgerechnet
			event = confirmed;
			if (confirmed) ratio = factor(known);
		} else {
			if (since >= 0 && !confirmed) unmark(since); // einzelner Ausreißer war doch normal
			since = -1;
			confirmed = false;
			ratios.clear();
		}
		double factor = known != 1 ? known : event ? ratio : 1;
		for (RunLines.Xp x : xp) {
			if (!(x.amount() > 0)) continue;
			Sample s = new Sample();
			s.xp = x.amount();
			s.factor = factor;
			s.event = event;
			s.at = now;
			List<Sample> l = samples.computeIfAbsent(key(floor, x.clazz(), x.teamBonus()), k -> new ArrayList<>());
			l.add(s);
			while (l.size() > KEEP) removeOldest(l, event);
		}
		if (confirmed && now - since > PERMANENT_MS) {
			long start = since;
			samples.values().forEach(l -> {
				if (l.stream().anyMatch(s -> s.at >= start)) l.removeIf(s -> s.at < start);
				l.forEach(s -> {
					if (s.at >= start) {
						s.event = false;
						s.factor = 1;
					}
				});
			});
			since = -1;
			confirmed = false;
			ratios.clear();
		}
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
		samples.values().forEach(l -> l.forEach(s -> {
			if (s.at == at) {
				s.event = false;
				s.factor = 1;
			}
		}));
	}

	/** Mittleres Verhältnis dieses Runs zum Normalwert, -1 = kein Vergleich möglich. */
	private double ratio(String floor, Collection<RunLines.Xp> xp) {
		double sum = 0;
		int n = 0;
		for (RunLines.Xp x : xp) {
			List<Sample> l = samples.get(key(floor, x.clazz(), x.teamBonus()));
			// nur Event-Werte: mit herausgerechnetem Bonus vergleichen, sonst bliebe das Ende auf diesem Floor unbemerkt
			if (l == null || l.isEmpty() || !confirmed && l.stream().allMatch(s -> s.event)) continue;
			sum += x.amount() / mean(l);
			n++;
		}
		return n == 0 ? -1 : sum / n;
	}

	/** Normalwert: Mittel der letzten 10 Runs ohne Event; gibt es keine, herausgerechnet. -1 = keine Daten. */
	private static double mean(List<Sample> l) {
		if (l == null || l.isEmpty()) return -1;
		boolean plain = l.stream().anyMatch(s -> !s.event);
		double sum = 0;
		int n = 0;
		for (int i = l.size() - 1; i >= 0 && n < WINDOW; i--) {
			Sample s = l.get(i);
			if (plain && s.event) continue;
			sum += s.xp / s.factor;
			n++;
		}
		return sum / n;
	}

	/** Aktueller Event-Faktor. {@code known}: laut Bürgermeister; ab zwei Runs gilt der gemessene Wert. */
	public double factor(double known) {
		boolean usable = Math.abs(known - lastKnown) < 1e-6 && ratios.size() >= 2;
		double measured = usable ? ratios.stream().mapToDouble(d -> d).average().orElse(1) : 1;
		if (known != 1) return usable ? measured : known;
		return confirmed && usable ? measured : 1;
	}

	public boolean measured(String floor) {
		return samples.entrySet().stream().anyMatch(e -> e.getKey().startsWith(floor + "/") && !e.getValue().isEmpty());
	}

	/** XP pro Run ohne Event, wenn die Klasse selbst gespielt wird. */
	public double main(String floor, DungeonClass c) {
		return value(floor, c, false);
	}

	/** XP pro Run ohne Event als Team Bonus. */
	public double off(String floor, DungeonClass c) {
		return value(floor, c, true);
	}

	private double value(String floor, DungeonClass c, boolean team) {
		double own = own(floor, c, team);
		if (own > 0) return own;
		double avg = average(floor, team);
		return avg > 0 ? avg : BASE.getOrDefault(floor, 0d) * boost(team) / (team ? 4 : 1);
	}

	/** Mittel über die gemessenen Klassen eines Floors, -1 = nichts gemessen. */
	private double average(String floor, boolean team) {
		double sum = 0;
		int n = 0;
		for (DungeonClass o : DungeonClass.values()) {
			double v = own(floor, o, team);
			if (v <= 0) continue;
			sum += v;
			n++;
		}
		return n > 0 ? sum / n : -1;
	}

	/** Eigene Boni (Hecatomb, Scarf, Essence-Perks), abgelesen am schwersten gemessenen Floor; für noch nicht gespielte Floors. */
	private double boost(boolean team) {
		double best = 0, boost = 1;
		for (var e : BASE.entrySet()) {
			double v = e.getValue() > best ? average(e.getKey(), team) : -1;
			if (v <= 0) continue;
			best = e.getValue();
			boost = v / (best / (team ? 4 : 1));
		}
		return Math.max(0.8, Math.min(2.5, boost));
	}

	/** Direkt gemessen, sonst aus der anderen Art umgerechnet (25 %), sonst -1. */
	private double own(String floor, DungeonClass c, boolean team) {
		double direct = mean(samples.get(key(floor, c, team)));
		if (direct > 0) return direct;
		double other = mean(samples.get(key(floor, c, !team)));
		return other > 0 ? (team ? other / 4 : other * 4) : -1;
	}

	public Map<DungeonClass, RtcaCalc.Rate> rates(String floor, double factor) {
		Map<DungeonClass, RtcaCalc.Rate> out = new EnumMap<>(DungeonClass.class);
		for (DungeonClass c : DungeonClass.values()) out.put(c, new RtcaCalc.Rate(main(floor, c) * factor, off(floor, c) * factor));
		return out;
	}
}
