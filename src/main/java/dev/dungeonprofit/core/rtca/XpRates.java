package dev.dungeonprofit.core.rtca;

import dev.dungeonprofit.core.run.Run;
import dev.dungeonprofit.core.run.RunLines;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Gemessene Klassen-XP pro Run aus dem Endblock. So rechnet Hypixel, geprüft an echten Endblöcken (docs/RTCA.md):
 * <pre>XP = Tabellenwert × Score/300 × (1 + Boni + Event) × Tagesbonus</pre>
 * Jede andere Klasse der Party bekommt ein Viertel als Team Bonus, mit ihrem eigenen Essence-Perk. Ein Endblock misst also alle
 * Klassen auf einmal.
 * <p>Ein Event steht überall als 1 + Anteil am Tabellenwert, die Holidays also als 1,3. Der Normalwert ist immer ohne Event und
 * ohne Tagesbonus. Ein Event ist bekannt vom Bürgermeister oder aus der Ansage im Chat. Sonst ist es eins, wenn ein Run mehr gibt,
 * als es ohne geben kann, oder wenn zwei Runs in Folge mindestens 8 % vom Tabellenwert über normal liegen. Der erste normale Run
 * beendet es. Runs ohne Vergleichswert (erster auf einem Floor) ändern daran nichts.
 */
public final class XpRates {
	static final int KEEP = 40, WINDOW = 10;
	/** Kleinere Sprünge sind neue Ausrüstung. */
	static final double JUMP = 0.08;
	/** Liegt ein gemessenes Event so nah an der Ansage, stimmt die Ansage. */
	private static final double CLOSE = 0.03;
	private static final long DAY_MS = 24L * 3_600_000;
	/** Länger als jedes bekannte Event (7 Tage) → dauerhafte Verbesserung, wird zum Normalwert. */
	static final long PERMANENT_MS = 8 * DAY_MS;
	/** Die ersten fünf geschafften Runs eines Tages (UTC, alle Floors zusammen) geben 40 % mehr. */
	public static final double DAILY = 1.4;
	static final int DAILY_RUNS = 5;
	/** Alle Boni voll: Hecatomb 4 %, Scarf-Accessory 6 %, Shard 20 %, Essence-Perk der Klasse 10 %. */
	static final double FULL = 1.4;
	/** Übliche Boni, nur zum Schätzen. */
	static final double USUAL = 1.36;

	/** Ein Run. {@code event}: in einem Event, dessen Anteil nicht nachgemessen ist, {@code rough}: er ist nur geschätzt. */
	public static final class Sample {
		/** Gespielte Klasse und ihre XP. null = unbekannt (Dateien bis 0.6.1). */
		public DungeonClass played;
		public double xp;
		/** die anderen Klassen als Team Bonus */
		public Map<DungeonClass, Double> team = new EnumMap<>(DungeonClass.class);
		/** Event und Tagesbonus darin */
		public double factor = 1, daily = 1;
		/** 0 = unbekannt */
		public int score;
		public boolean event, rough;
		public long at;

		/** XP der Klasse, als hätte man sie selbst gespielt, 0 = steht nicht da. @param own aus der eigenen Zeile, sonst aus dem Team Bonus */
		double xp(DungeonClass c, boolean own) {
			return !own ? 4 * team.getOrDefault(c, 0d) : c == played ? xp : 0;
		}

		boolean has(DungeonClass c) {
			return xp(c, true) > 0 || xp(c, false) > 0;
		}

		/** Lag er genauso weit über normal? Dann war es dasselbe Event oder dieselbe neue Ausrüstung. */
		boolean above(double factor) {
			return event && Math.abs(this.factor - factor) < CLOSE;
		}
	}

	/** Anteile am Tabellenwert bei gleichem Score, im Mittel der Klassen: dieser Run mit allem und normal. */
	private record Compared(double run, double normal) {
		/** So viel liegt der Run über normal, NaN = kein Vergleichswert. */
		double over(double daily) {
			return run / daily - normal;
		}

		/** Wie weit er neben dem liegt, was mit diesem Event herauskäme. */
		double miss(double daily, double event) {
			return Math.abs(Math.log(run / daily / (normal + event - 1)));
		}
	}

	/** Güte eines Messwerts. Der Normalwert kommt immer nur aus der besten vorhandenen. */
	private static final int PLAIN = 0, KNOWN = 1, ROUGH = 2, NONE = 3;

	/** je Floor, neueste zuletzt */
	public Map<String, List<Sample>> samples = new HashMap<>();
	/** Floors mit mindestens einem S+-Run; dort zählen nur noch S+-Runs */
	public Set<String> sPlusFloors = new HashSet<>();
	/** gemessene Stärke des laufenden Events */
	public List<Double> ratios = new ArrayList<>();
	/** Event, das beim letzten Run bekannt war (Bürgermeister, Ansage) */
	public double lastKnown = 1;
	/** Beginn des unbekannten Events oder -1; {@code confirmed}: sicher eins, {@code guessed}: seine Stärke ist nur geschätzt */
	public long since = -1;
	public boolean confirmed, guessed;
	/** Mehr als Tabellenwert × so viel gibt es ohne Event und Tagesbonus nicht */
	public double limit = FULL + 0.01;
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

	/** @return null, wenn der Endblock keine Klassen-XP hat */
	private static Sample sample(Run r) {
		Sample s = new Sample();
		s.score = r.score;
		for (RunLines.Xp x : r.xp.values()) {
			if (x.amount() <= 0) continue;
			if (x.teamBonus()) s.team.put(x.clazz(), x.amount());
			else {
				s.played = x.clazz();
				s.xp = x.amount();
			}
		}
		return s.played == null && s.team.isEmpty() ? null : s;
	}

	/** XP wachsen genau mit dem Score; ohne Angabe ein üblicher S+-Run. */
	private static double scale(int score) {
		return (score > 0 ? score : 305) / 300.0;
	}

	/** XP bei Score 300 ohne Tagesbonus und Event. Ohne Tabellenwert bleibt nur, das Event herauszuteilen. */
	private static double plain(String floor, Sample s, double xp) {
		double x = xp / s.daily / scale(s.score);
		return Math.max(x / s.factor, BASE.containsKey(floor) ? x - (s.factor - 1) * BASE.get(floor) : 0);
	}

	/** Die neuesten 10 Runs, die passen. */
	private static List<Sample> newest(List<Sample> l, Predicate<Sample> fits) {
		List<Sample> out = l.stream().filter(fits).toList();
		return out.subList(Math.max(0, out.size() - WINDOW), out.size());
	}

	/**
	 * Normalwert der Klasse bei Score 300: Mittel der letzten 10 Runs, in denen sie XP bekam, davon nur die der besten Güte.
	 * 0 = noch keine Zeile. @param own lieber aus selbst gespielten Runs, sonst lieber aus dem Team Bonus
	 */
	private static double normal(String floor, List<Sample> l, DungeonClass c, boolean own) {
		int best = quality(l, c);
		List<Sample> last = newest(l, s -> s.has(c) && quality(s) == best);
		for (boolean line : new boolean[]{own, !own}) {
			double xp = last.stream().filter(s -> s.xp(c, line) > 0).mapToDouble(s -> plain(floor, s, s.xp(c, line))).average().orElse(0);
			if (xp > 0) return xp;
		}
		return 0;
	}

	/** 1 + Boni + Event der Klasse, die am meisten bekam, der Tagesbonus steckt noch darin. */
	private static double share(String floor, Sample s) {
		return Math.max(s.xp, 4 * s.team.values().stream().mapToDouble(x -> x).max().orElse(0)) / scale(s.score) / BASE.get(floor);
	}

	/** @param worst schlechtere Güte zählt nicht als Vergleichswert */
	private static Compared compare(String floor, List<Sample> l, Sample s, int worst) {
		double run = 0, normal = 0;
		int n = 0, best = quality(l);
		if (best <= worst) for (DungeonClass c : DungeonClass.values()) {
			double x = s.xp(c, c == s.played), usual = quality(l, c) > best ? 0 : normal(floor, l, c, c == s.played);
			if (x <= 0 || usual <= 0) continue;
			run += x / scale(s.score) / BASE.get(floor);
			normal += usual / BASE.get(floor);
			n++;
		}
		return new Compared(run / n, normal / n);
	}

	/** Stärke eines Events, wenn es nichts zum Vergleichen gibt: Hypixel nimmt runde Zahlen. */
	private static double guess(double share) {
		return Math.max(0.1, Math.round((share - USUAL) * 10) / 10.0);
	}

	/** Wie viele Runs heute noch den Tagesbonus bekommen, soweit die Mod sie gesehen hat. */
	public int dailyLeft(long now) {
		return day == now / DAY_MS ? Math.max(0, DAILY_RUNS - dayRuns) : DAILY_RUNS;
	}

	/**
	 * Steckt der Tagesbonus in diesem Run? Es zählt, womit sich die XP am besten erklären lassen. Der Zähler sagt nur, ob er noch
	 * möglich ist, denn heute schon ohne die Mod gespielte Runs kennt er nicht.
	 */
	private double daily(String floor, List<Sample> l, Sample s, double known, boolean left) {
		Compared c = compare(floor, l, s, ROUGH);
		double with = Math.min(c.miss(DAILY, known), c.miss(DAILY, factor(known))), without = Math.min(c.miss(1, known), c.miss(1, factor(known)));
		if (Double.isNaN(with)) return left && share(floor, s) - (known - 1) > limit ? DAILY : 1;
		return with < without && (left || with < 0.02) ? DAILY : 1; // 0,02: eine Stufe bessere Ausrüstung
	}

	/**
	 * Steckt der angesagte Bonus in diesem Run nicht mehr drin, das Event ist also vorbei? Im Zweifel nein.
	 * @param known Event mit der Ansage, @param rest ohne sie
	 */
	public boolean without(Run r, double known, double rest, long now) {
		Sample s = r.floor == null || !steady(r.floor) ? null : sample(r);
		if (s == null) return false;
		Compared c = compare(r.floor, samples.getOrDefault(r.floor, List.of()), s, KNOWN);
		double over = c.miss(1, rest), on = c.miss(1, known);
		if (Double.isNaN(over)) return share(r.floor, s) < known - CLOSE;
		if (dailyLeft(now) > 0) {
			over = Math.min(over, c.miss(DAILY, rest));
			on = Math.min(on, c.miss(DAILY, known));
		}
		return over < on - 1e-9;
	}

	/** Geschaffter Run. @param known bekanntes Event (Bürgermeister, Ansage), 1 = keins */
	public void addRun(Run r, double known, long now) {
		if (r.floor == null) return;
		boolean left = dailyLeft(now) > 0;
		if (day != now / DAY_MS) dayRuns = 0;
		day = now / DAY_MS;
		dayRuns++;
		Sample s = sample(r);
		if (s == null || !r.sPlus() && sPlusFloors.contains(r.floor)) return;
		if (r.sPlus() && sPlusFloors.add(r.floor)) samples.remove(r.floor);
		if (Math.abs(known - lastKnown) > 1e-6) {
			endEvent();
			lastKnown = known;
		}
		List<Sample> l = samples.computeIfAbsent(r.floor, k -> new ArrayList<>());
		s.at = now;
		boolean steady = steady(r.floor);
		double share = 0, over = Double.NaN; // 1 + Boni + unbekanntes Event; so viel mehr als normal
		if (steady) {
			s.daily = daily(r.floor, l, s, known, left);
			if (left && s.daily == 1) dayRuns = DAILY_RUNS; // heute schon ohne die Mod gespielt
			share = share(r.floor, s) / s.daily - (known - 1);
			over = compare(r.floor, l, s, confirmed ? KNOWN : PLAIN).over(s.daily);
		} else if (left) s.daily = DAILY;
		boolean unmeasured = Double.isNaN(over);
		s.factor = known;
		s.event = known != 1;
		if (unmeasured && share > limit && (guessed || !confirmed)) { // mehr, als es ohne (weiteres) Event gibt
			s.factor = known + guess(share);
			s.event = s.rough = guessed = true;
			push(s.factor);
			if (known == 1) {
				if (since < 0) since = now;
				confirmed = true;
			}
		} else if (known != 1) {
			if (guessed && steady) endEvent(); // der Bonus obendrauf ist vorbei
			if (!unmeasured) {
				push(1 + over);
				s.event = known - 1 - over >= JUMP || share > limit; // sonst erklären ihn Ansage und Boni: Er zählt wie ein Run ohne Event
			}
		} else if (over >= JUMP) {
			s.factor = 1 + over;
			s.event = true;
			push(s.factor);
			guessed = false;
			if (since < 0) since = began(l, s);
			confirmed = since < now || share > limit;
		} else if (unmeasured && since >= 0 && !(guessed && steady)) {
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
		if (l.size() > KEEP) removeOldest(l);
		if (confirmed && now - since > PERMANENT_MS) {
			long start = since;
			double factor = s.factor;
			samples.values().forEach(o -> {
				if (o.stream().anyMatch(x -> x.at >= start)) o.removeIf(x -> x.at < start);
				o.stream().filter(x -> x.at >= start && x.above(factor)).forEach(XpRates::unmark);
			});
			limit = Math.max(limit, share + 0.05);
			endEvent();
		}
	}

	/** Seit wann der Floor ohne Unterbrechung so viel mehr gibt. Was andere Floors dazwischen sagten, zählt nicht. */
	private static long began(List<Sample> l, Sample s) {
		long at = s.at;
		for (Sample o : l.reversed()) {
			if (!o.above(s.factor)) break;
			at = o.at;
		}
		return at;
	}

	private void endEvent() {
		since = -1;
		confirmed = guessed = false;
		ratios.clear();
	}

	/** Der älteste Run fällt weg. Die letzten 10 ohne Event bleiben auch in einem langen Event, sonst ginge der Normalwert verloren. */
	private static void removeOldest(List<Sample> l) {
		boolean spare = l.stream().filter(s -> quality(s) == PLAIN).count() > WINDOW;
		l.remove(l.stream().filter(s -> spare || quality(s) != PLAIN).findFirst().orElseThrow());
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

	/** Beste Güte, in der es die Klasse gibt. */
	private static int quality(List<Sample> l, DungeonClass c) {
		return quality(l.stream().filter(s -> s.has(c)).toList());
	}

	/**
	 * Dateien älterer Versionen. Bis 0.6.1 stand je Run nur der Team Bonus × 4 da, und ein Event galt als Faktor auf alles: seine
	 * Stärke stimmt, nur die Grenze und die gemessenen Verhältnisse nicht. Die Listen je Klasse von vor 0.4.1 („M7/HEALER“) zählen
	 * nicht mehr, der nächste Run misst neu.
	 */
	public XpRates repair() {
		boolean old = samples.keySet().removeIf(k -> k.contains("/"));
		for (List<Sample> l : samples.values()) for (Sample s : l)
			if (s.played == null && s.team.isEmpty()) for (DungeonClass c : DungeonClass.values()) s.team.put(c, s.xp / 4);
		if (old || limit < FULL) {
			limit = Math.max(limit, FULL + 0.01);
			endEvent();
		}
		return this;
	}

	/** Laufendes Event. {@code known}: laut Bürgermeister und Ansage; ab zwei Runs gilt der gemessene Wert, wenn er abweicht. */
	public double factor(double known) {
		boolean current = Math.abs(known - lastKnown) < 1e-6 && (known != 1 ? ratios.size() >= 2 : confirmed);
		double f = current ? ratios.stream().mapToDouble(d -> d).average().orElse(known) : known;
		return Math.abs(f - known) < CLOSE ? known : f;
	}

	/** Normalwert nur geschätzt? Dann gab es auf dem Floor bisher nur Runs in einem Event unbekannter Stärke. */
	public boolean rough(String floor) {
		return quality(samples.get(floor)) == ROUGH;
	}

	public boolean measured(String floor) {
		return quality(samples.get(floor)) != NONE;
	}

	/** Gab es auf dem Floor schon XP für die Klasse, selbst gespielt oder als Team Bonus? */
	public boolean measured(String floor, DungeonClass c) {
		return measured(floor) && quality(samples.get(floor), c) <= Math.max(KNOWN, quality(samples.get(floor)));
	}

	/** Floor, von dem die Messwerte kommen: er selbst, sonst der schwerste gemessene; null = noch gar nichts gemessen. */
	private String source(String floor) {
		return measured(floor) ? floor : BASE.keySet().stream().filter(this::measured).max(Comparator.comparing(BASE::get)).orElse(null);
	}

	/** Faktor des üblichen Scores: Mittel der letzten 10 Runs, mit und ohne Event. */
	private double score(String from) {
		return from == null ? scale(0) : newest(samples.get(from), s -> true).stream().mapToDouble(s -> scale(s.score)).average().orElseThrow();
	}

	/** XP pro Run ohne Event und Tagesbonus, wenn die Klasse selbst gespielt wird; null = Schnitt aller Klassen. */
	public double main(String floor, DungeonClass c) {
		return value(floor, c, true);
	}

	/** Dasselbe als Team Bonus. */
	public double off(String floor, DungeonClass c) {
		return value(floor, c, false) / 4;
	}

	private double value(String floor, DungeonClass c, boolean own) {
		String from = source(floor);
		double base = BASE.getOrDefault(floor, 0d);
		if (from == null) return base * USUAL * score(null);
		List<Sample> l = samples.get(from);
		double xp = c == null ? 0 : normal(from, l, c, own);
		if (xp == 0) xp = Arrays.stream(DungeonClass.values()).mapToDouble(o -> normal(from, l, o, own)).filter(x -> x > 0).average().orElse(0);
		return score(from) * (from.equals(floor) ? xp : base * Math.clamp(xp / BASE.get(from), 0.8, 2.5));
	}

	/** Alle Boni und Perks voll, Score 300 (M7: 420k). Dazu passen die Zahlen von NoammAddons, egal welcher Spieler. 0 = unbekannter Floor. */
	public static double maxed(String floor) {
		return BASE.getOrDefault(floor, 0d) * FULL;
	}

	/** @param event laufendes Event, 1 = Normalwert */
	public Map<DungeonClass, RtcaCalc.Rate> rates(String floor, double event) {
		double extra = (event - 1) * BASE.getOrDefault(floor, 0d) * score(source(floor));
		Map<DungeonClass, RtcaCalc.Rate> out = new EnumMap<>(DungeonClass.class);
		for (DungeonClass c : DungeonClass.values()) out.put(c, new RtcaCalc.Rate(main(floor, c) + extra, off(floor, c) + extra / 4));
		return out;
	}
}
