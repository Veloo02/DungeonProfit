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
 * <p>Bekannt ist er vom Bürgermeister oder aus der Ansage im Chat. Sonst ist es ein Bonus, wenn ein Run mehr gibt, als auf M7
 * ohne Event überhaupt möglich ist, oder wenn zwei Runs in Folge ≥ 4 % über normal liegen. Der erste normale Run beendet ihn.
 * Runs ohne Vergleichswert (erster auf einem Floor) ändern daran nichts.
 */
public final class XpRates {
	static final int KEEP = 40, WINDOW = 10;
	static final double JUMP = 1.04;
	/** Länger als jedes bekannte Event (7 Tage) → dauerhafte Verbesserung, wird zum Normalwert. */
	static final long PERMANENT_MS = 8L * 24 * 3_600_000;
	/**
	 * Eigene Boni als Faktor auf den Tabellenwert: Hecatomb 4 %, Scarf-Accessory 6 %, Scarf-Attribut 20 %, Essence-Perk der Klasse
	 * bis 10 %. Zusammen höchstens 1,40; wer auf Class Average 50 spielt, liegt fast immer zwischen 1,30 und 1,40.
	 */
	static final double USUAL = 1.36;

	/** Ein Messwert. {@code event}: während eines Events, {@code rough}: dessen Faktor ist nur geschätzt. */
	public static final class Sample {
		public double xp;
		public double factor = 1;
		public boolean event, rough;
		public long at;
	}

	/** Güte eines Messwerts. Der Normalwert kommt immer nur aus der besten vorhandenen. */
	private static final int PLAIN = 0, KNOWN = 1, ROUGH = 2, NONE = 3;

	/** „M7/HEALER“ und „M7/HEALER/T“ (Team Bonus) */
	public Map<String, List<Sample>> samples = new HashMap<>();
	/** Floors mit mindestens einem S+-Run; dort zählen nur noch S+-Runs */
	public Set<String> sPlusFloors = new HashSet<>();
	/** gemessene Faktoren des laufenden Events */
	public List<Double> ratios = new ArrayList<>();
	/** Faktor, der beim letzten Run bekannt war (Bürgermeister, Ansage) */
	public double lastKnown = 1;
	/** Beginn des unbekannten Events oder -1; {@code confirmed}: sicher eins, {@code guessed}: sein Faktor ist nur geschätzt */
	public long since = -1;
	public boolean confirmed, guessed;
	/** Mehr als Tabellenwert × so viel gibt es ohne Event nicht (1,40 und etwas Luft) */
	public double most = 1.45;

	private static final Map<String, Double> BASE = Map.ofEntries(Map.entry("F1", 110d), Map.entry("F2", 220d), Map.entry("F3", 560d),
			Map.entry("F4", 1420d), Map.entry("F5", 2400d), Map.entry("F6", 4880d), Map.entry("F7", 28_000d), Map.entry("M1", 15_000d),
			Map.entry("M2", 20_000d), Map.entry("M3", 35_000d), Map.entry("M4", 55_000d), Map.entry("M5", 70_000d),
			Map.entry("M6", 100_000d), Map.entry("M7", 300_000d));

	private static String key(String floor, DungeonClass c, boolean team) {
		return floor + "/" + c.name() + (team ? "/T" : "");
	}

	/** XP im Verhältnis zum Tabellenwert; 0 = Floor ohne sicheren Tabellenwert, alle außer M7. */
	private static double relative(String floor, Collection<RunLines.Xp> xp) {
		if (!floor.equals("M7")) return 0;
		return xp.stream().filter(x -> x.amount() > 0).mapToDouble(x -> x.teamBonus() ? x.amount() * 4 : x.amount()).average().orElse(0) / BASE.get(floor);
	}

	/** Geschätzter Faktor eines Events, ohne das {@code relative} nicht möglich wäre (Hypixel nimmt runde Zahlen), sonst 1. */
	private double guess(double relative) {
		return relative > most ? Math.max(1.1, Math.round(relative / USUAL * 10) / 10.0) : 1;
	}

	/** Bis 0.3.7 galt ein Event, das schon beim ersten Run lief, als normal: solche Werte in alten Dateien richtig einordnen. */
	public XpRates repair() {
		samples.forEach((key, l) -> {
			if (!key.startsWith("M7/")) return;
			for (Sample s : l) {
				double guess = guess(s.xp / s.factor * (key.endsWith("/T") ? 4 : 1) / BASE.get("M7"));
				if (guess == 1) continue;
				s.event = s.rough = true;
				s.factor *= guess;
			}
		});
		return this;
	}

	/** Steckt der angesagte Bonus in diesem Run nicht mehr drin, das Event ist also vorbei? Im Zweifel nein. */
	public boolean without(double known, String floor, Collection<RunLines.Xp> xp, boolean sPlus) {
		if (known <= 1 || floor == null || !sPlus) return false;
		double relative = relative(floor, xp), ratio = ratio(floor, xp, true);
		return relative > 0 && relative / known < 0.97 || ratio > 0 && ratio < Math.sqrt(known);
	}

	/** @param known Faktor laut Bürgermeister und Ansage */
	public void addRun(String floor, Collection<RunLines.Xp> xp, boolean sPlus, double known, long now) {
		if (floor == null || xp.isEmpty()) return;
		if (!sPlus && sPlusFloors.contains(floor)) return;
		if (sPlus && sPlusFloors.add(floor)) samples.keySet().removeIf(k -> k.startsWith(floor + "/"));

		double ratio = ratio(floor, xp, confirmed), relative = relative(floor, xp), guess = guess(relative / known);
		if (Math.abs(known - lastKnown) > 1e-6) {
			endEvent();
			lastKnown = known;
		}
		boolean event = known != 1, rough = false;
		double factor = known;
		if (guess > 1) { // mehr, als es ohne (weiteres) Event gibt
			event = true;
			rough = guessed = ratio < 0;
			factor = rough ? known * guess : ratio;
			push(factor);
			if (known == 1) {
				if (since < 0) since = now;
				confirmed = true;
			}
		} else if (event) {
			if (ratio > 0) push(ratio);
		} else if (ratio >= JUMP) {
			event = true;
			factor = ratio;
			push(ratio);
			guessed = false;
			if (since < 0) since = now;
			else confirmed = true;
		} else if (ratio < 0 && since >= 0 && !(guessed && relative > 0)) {
			// nichts zum Vergleichen (neuer Floor): das Event läuft weiter, sein Anteil wird herausgerechnet
			event = confirmed;
			rough = guessed;
			if (confirmed) factor = factor(known);
		} else {
			if (since >= 0 && !confirmed) unmark(since); // einzelner Ausreißer war doch normal
			endEvent();
		}
		for (RunLines.Xp x : xp) {
			if (!(x.amount() > 0)) continue;
			Sample s = new Sample();
			s.xp = x.amount();
			s.factor = factor;
			s.event = event;
			s.rough = rough;
			s.at = now;
			List<Sample> l = samples.computeIfAbsent(key(floor, x.clazz(), x.teamBonus()), k -> new ArrayList<>());
			l.add(s);
			while (l.size() > KEEP) removeOldest(l, event);
		}
		if (confirmed && now - since > PERMANENT_MS) {
			long start = since;
			samples.values().forEach(l -> {
				if (l.stream().anyMatch(s -> s.at >= start)) l.removeIf(s -> s.at < start);
				l.stream().filter(s -> s.at >= start).forEach(XpRates::unmark);
			});
			most = Math.max(most, relative * 1.05);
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

	/**
	 * Mittleres Verhältnis dieses Runs zum Normalwert, -1 = kein verlässlicher Vergleich.
	 * @param known auch mit Werten vergleichen, aus denen der Bonus herausgerechnet ist (sonst bliebe das Ende eines Events auf einem
	 *              Floor ohne andere Werte unbemerkt)
	 */
	private double ratio(String floor, Collection<RunLines.Xp> xp, boolean known) {
		double sum = 0;
		int n = 0;
		for (RunLines.Xp x : xp) {
			List<Sample> l = samples.get(key(floor, x.clazz(), x.teamBonus()));
			if (quality(l) > (known ? KNOWN : PLAIN)) continue;
			sum += x.amount() / mean(l);
			n++;
		}
		return n == 0 ? -1 : sum / n;
	}

	/** Normalwert: Mittel der letzten 10 Runs der besten vorhandenen Güte, Event herausgerechnet. -1 = keine Daten. */
	private static double mean(List<Sample> l) {
		int best = quality(l);
		if (best == NONE) return -1;
		double sum = 0;
		int n = 0;
		for (int i = l.size() - 1; i >= 0 && n < WINDOW; i--) {
			Sample s = l.get(i);
			if (quality(s) != best) continue;
			sum += s.xp / s.factor;
			n++;
		}
		return sum / n;
	}

	/** Aktueller Event-Faktor. {@code known}: laut Bürgermeister und Ansage; ab zwei Runs gilt der gemessene Wert. */
	public double factor(double known) {
		boolean current = Math.abs(known - lastKnown) < 1e-6 && (known != 1 ? ratios.size() >= 2 : confirmed);
		return current ? ratios.stream().mapToDouble(d -> d).average().orElse(known) : known;
	}

	/** Normalwert nur geschätzt? Dann gab es auf dem Floor bisher nur Runs in einem Event mit unbekanntem Faktor. */
	public boolean rough(String floor) {
		return measured(floor) && samples.entrySet().stream().noneMatch(e -> e.getKey().startsWith(floor + "/") && quality(e.getValue()) < ROUGH);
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

	/** Direkt gemessen, sonst (oder wenn nur das verlässlich ist) aus der anderen Art umgerechnet (25 %), sonst -1. */
	private double own(String floor, DungeonClass c, boolean team) {
		List<Sample> direct = samples.get(key(floor, c, team)), other = samples.get(key(floor, c, !team));
		if (quality(direct) < ROUGH || quality(direct) == ROUGH && quality(other) >= ROUGH) return mean(direct);
		double v = mean(other);
		return v > 0 ? (team ? v / 4 : v * 4) : -1;
	}

	public Map<DungeonClass, RtcaCalc.Rate> rates(String floor, double factor) {
		Map<DungeonClass, RtcaCalc.Rate> out = new EnumMap<>(DungeonClass.class);
		for (DungeonClass c : DungeonClass.values()) out.put(c, new RtcaCalc.Rate(main(floor, c) * factor, off(floor, c) * factor));
		return out;
	}
}
