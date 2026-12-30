package dev.dungeonprofit;

import dev.dungeonprofit.core.Defaults;
import dev.dungeonprofit.core.rtca.*;
import dev.dungeonprofit.core.run.Run;
import dev.dungeonprofit.core.run.RunLines;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.*;

import static dev.dungeonprofit.core.rtca.DungeonClass.*;
import static org.junit.jupiter.api.Assertions.*;

class RtcaTest {
	static Map<DungeonClass, Double> levels(double... l) {
		Map<DungeonClass, Double> m = new EnumMap<>(DungeonClass.class);
		for (DungeonClass c : DungeonClass.values()) m.put(c, ClassXp.xpAt(l[c.ordinal()]));
		return m;
	}

	static Map<DungeonClass, RtcaCalc.Rate> rates(double... main) {
		Map<DungeonClass, RtcaCalc.Rate> m = new EnumMap<>(DungeonClass.class);
		for (DungeonClass c : DungeonClass.values()) {
			double x = main[main.length == 1 ? 0 : c.ordinal()];
			m.put(c, new RtcaCalc.Rate(x, x / 4));
		}
		return m;
	}

	@Test
	void table() {
		assertEquals(569_809_640L, ClassXp.LEVEL_50);
		for (double l : new double[]{0, 12.5, 43.7, 49.99, 50, 51.5}) assertEquals(l, ClassXp.levelOf(ClassXp.xpAt(l)), 1e-6);
	}

	@Test
	void vectorsR1toR6() {
		var r1 = RtcaCalc.calc(levels(50, 50, 45, 50, 50), rates(350_000));
		assertEquals(1121, r1.runs());
		assertEquals(1121, r1.plays().get(HEALER));
		var r2 = RtcaCalc.calc(levels(42, 45, 38.5, 47, 40), rates(350_000));
		assertEquals(3164, r2.runs());
		assertEquals(List.of(791L, 440L, 984L, 29L, 920L), List.copyOf(r2.plays().values())); // zusammen genau 3164
		assertEquals(4071, RtcaCalc.calc(levels(0, 0, 0, 0, 0), rates(350_000)).runs());
		assertEquals(0, RtcaCalc.calc(levels(50, 51, 50, 55, 50), rates(350_000)).runs());
		assertEquals(2908, RtcaCalc.calc(levels(44, 44, 44, 44, 44), rates(385_000, 385_000, 350_000, 385_000, 350_000)).runs());
		assertEquals(39357, RtcaCalc.calc(levels(30, 30, 30, 30, 30), rates(36_000)).runs());
	}

	/** XP in der Reihenfolge der Spezifikation des Nutzers: Berserk, Mage, Healer, Archer, Tank. */
	private static final DungeonClass[] USER = {BERSERK, MAGE, HEALER, ARCHER, TANK};

	private static void user(long runs, double main, double team, double[] have, long... own) {
		Map<DungeonClass, Double> xp = new EnumMap<>(DungeonClass.class);
		Map<DungeonClass, RtcaCalc.Rate> rates = new EnumMap<>(DungeonClass.class);
		for (int i = 0; i < 5; i++) {
			xp.put(USER[i], have[i]);
			rates.put(USER[i], new RtcaCalc.Rate(main, team));
		}
		var r = RtcaCalc.calc(xp, rates);
		assertEquals(runs, r.runs());
		if (own.length == 0) return;
		long free = runs - Arrays.stream(own).sum(); // steht bei der Klasse, die am meisten braucht
		for (int i = 0; i < 5; i++) assertEquals(own[i] + (USER[i] == r.most() ? free : 0), r.plays().get(USER[i]), USER[i].label);
	}

	/** Testfälle aus seiner RTCA-Datei vom 30.12.2026. */
	@Test
	void vectorsOfTheUser() {
		double full = ClassXp.LEVEL_50, m = 1e6;
		double[] zero = new double[5];
		user(4750, 300_000, 75_000, zero, 950, 950, 950, 950, 950);
		user(3083, 300_000, 75_000, new double[]{300 * m, 250 * m, 200 * m, 150 * m, 100 * m}, 172, 394, 616, 839, 1061);
		user(4343, 300_000, 75_000, new double[]{full, 0, 0, 0, 0}, 0, 1085, 1085, 1085, 1085);
		user(1900, 300_000, 75_000, new double[]{500 * m, 500 * m, 500 * m, 500 * m, 0}, 0, 0, 0, 0, 1900);
		user(0, 300_000, 75_000, new double[]{full, full, full, full, full}, 0, 0, 0, 0, 0);
		user(3959, 360_000, 90_000, zero);
		user(3655, 390_000, 97_500, zero);
		user(2775, 513_400, 128_350, zero, 555, 555, 555, 555, 555); // so viel gab es in seinem Run
		user(5277, 300_000, 60_000, zero); // Gegenprobe: mit einem Fünftel wäre es deutlich mehr
	}

	/** So viele eigene Runs braucht es bei n Runs insgesamt, nur mit ganzen Zahlen. */
	private static long own(long[] left, long[] main, long[] team, long n) {
		long sum = 0;
		for (int i = 0; i < 5; i++) sum += Math.max(0, Math.ceilDiv(left[i] - n * team[i], main[i] - team[i]));
		return sum;
	}

	/** Gegenprobe mit ganzen Zahlen: N Runs reichen, einer weniger nicht, und jede Klasse kommt damit auf 50. */
	@Test
	void exactWithWholeNumbers() {
		Random rnd = new Random(11);
		for (int i = 0; i < 20_000; i++) {
			long[] left = new long[5], main = new long[5], team = new long[5];
			Map<DungeonClass, Double> xp = new EnumMap<>(DungeonClass.class);
			Map<DungeonClass, RtcaCalc.Rate> rates = new EnumMap<>(DungeonClass.class);
			for (DungeonClass c : DungeonClass.values()) {
				int k = c.ordinal();
				left[k] = rnd.nextInt(4) == 0 ? 0 : 1 + rnd.nextLong(i % 2 == 0 ? 2_000_000 : ClassXp.LEVEL_50);
				main[k] = rnd.nextLong(100_000, 600_000);
				team[k] = rnd.nextLong(main[k]);
				xp.put(c, (double) (ClassXp.LEVEL_50 - left[k]));
				rates.put(c, new RtcaCalc.Rate(main[k], team[k]));
			}
			var r = RtcaCalc.calc(xp, rates);
			long n = r.runs();
			assertTrue(own(left, main, team, n) <= n);
			assertTrue(n == 0 || own(left, main, team, n - 1) > n - 1);
			assertEquals(n, r.plays().values().stream().mapToLong(v -> v).sum());
			for (DungeonClass c : DungeonClass.values()) {
				long mine = r.plays().get(c);
				assertTrue(mine * main[c.ordinal()] + (n - mine) * team[c.ordinal()] >= left[c.ordinal()]);
			}
		}
	}

	/** Reicht überall der Team Bonus, bleibt der letzte Run übrig: Er gehört einer Klasse, der noch etwas fehlt, nicht der ersten in der Liste. */
	@Test
	void freeRunsGoToTheClassThatNeedsThem() {
		var xp = levels(50, 50, 50, 50, 50);
		xp.put(HEALER, ClassXp.LEVEL_50 - 40_000d);
		xp.put(TANK, ClassXp.LEVEL_50 - 60_000d);
		var r = RtcaCalc.calc(xp, rates(350_000));
		assertEquals(1, r.runs());
		assertEquals(List.of(0L, 0L, 0L, 0L, 1L), List.copyOf(r.plays().values()));
		assertEquals(TANK, r.most());
	}

	/** Werte aus einer kaputten Datei dürfen das Spiel nicht einfrieren. */
	@Test
	void nonsenseEndsQuickly() {
		assertTimeoutPreemptively(java.time.Duration.ofSeconds(5), () -> {
			for (double v : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1e300, 1e300, 1e17, -5, 0, 0.001, 0.02, 1e-300})
				for (double w : new double[]{Double.NaN, Double.POSITIVE_INFINITY, -1e300, 1e300, 1e17, 9e16, 350_000, 0.03, 0.01, 0})
					for (double x : new double[]{w / 4, 0, w, v}) {
						var xp = levels(48, 50, 45, 10, 0);
						xp.put(MAGE, v);
						var rates = rates(350_000);
						rates.put(TANK, new RtcaCalc.Rate(w, x));
						var r = RtcaCalc.calc(xp, rates);
						if (r != null) assertTrue(r.runs() > 0 && r.plays().values().stream().allMatch(p -> p >= 0), v + " " + w + " " + x + " " + r);
					}
		});
	}

	/** Gegenprobe: Schritt für Schritt immer die Klasse mit der meisten Rest-XP spielen (so rechnen Bot und FishMod). */
	@Test
	void neverWorseThanSimulation() {
		Random rnd = new Random(7);
		for (int i = 0; i < 200; i++) {
			double[] l = rnd.doubles(5, 30, 50).toArray(), m = rnd.doubles(5, 300_000, 450_000).toArray();
			var xp = levels(l);
			double[] left = new double[5];
			for (DungeonClass c : DungeonClass.values()) left[c.ordinal()] = ClassXp.LEVEL_50 - xp.get(c);
			long sim = 0;
			while (true) {
				int b = 0;
				for (int k = 1; k < 5; k++) if (left[k] > left[b]) b = k;
				if (left[b] <= 1e-6) break;
				for (int k = 0; k < 5; k++) left[k] -= k == b ? m[k] : m[k] / 4;
				sim++;
			}
			long n = RtcaCalc.calc(xp, rates(m)).runs();
			assertTrue(n <= sim && sim - n <= 2, n + " vs " + sim);
		}
	}

	@Test
	void missingClassGivesNull() {
		var xp = levels(50, 50, 45, 50, 50);
		xp.remove(TANK);
		assertNull(RtcaCalc.calc(xp, rates(350_000)));
	}

	private static final long DAY = 86_400_000;

	/** Endblock mit Score 300. @param team XP als Team Bonus */
	static Run block(String floor, DungeonClass played, double own, double team) {
		Run r = new Run();
		r.floor = floor;
		r.score = 300;
		r.rank = "S+";
		for (DungeonClass c : DungeonClass.values()) r.xp.put(c, new RunLines.Xp(c, c == played ? own : team, c != played));
		return r;
	}

	/** So rechnet Hypixel: Tabellenwert (M7) × Score/300 × (1 + Boni + Event) × Tagesbonus. Den Essence-Perk hat hier nur der Healer. */
	static Run m7(int score, double boosts, double perk, double event, double daily) {
		double xp = 1000.0 * score * daily;
		Run r = block("M7", HEALER, xp * (1 + boosts + perk + event), xp * (1 + boosts + event) / 4);
		r.score = score;
		r.rank = score >= 300 ? "S+" : "S";
		return r;
	}

	/** M7-XP bei Score 300. @param event Anteil am Tabellenwert, @param daily Tagesbonus, 1 oder 1,4 */
	static double xp(double normal, double event, double daily) {
		return (normal + 300_000 * event) * daily;
	}

	/** M7 als Healer, Score 300, ohne Perk */
	static void run(XpRates r, double main, double known, long at) {
		r.addRun(block("M7", HEALER, main, main / 4), known, at);
	}

	/** Alles muss stimmen: Normalwert, laufender Faktor, übrige Runs mit Tagesbonus. */
	static void check(XpRates r, double main, double factor, int daily, long at) {
		assertEquals(main, r.main("M7", HEALER), 1);
		assertEquals(factor, r.factor(1), 0.001);
		assertEquals(daily, r.dailyLeft(at));
	}

	@Test
	void mainAndTeamBonus() {
		XpRates r = new XpRates();
		Run team = new Run();
		team.floor = "M7";
		team.score = 300;
		team.rank = "S+";
		team.xp.put(ARCHER, new RunLines.Xp(ARCHER, 95_000.5, true));
		r.addRun(team, 1, 0);
		assertEquals(380_002, r.main("M7", ARCHER), 0.01);
		assertEquals(95_000.5, r.off("M7", ARCHER), 0.01);
		assertTrue(r.measured("M7", ARCHER));
		assertFalse(r.measured("M7", HEALER)); // bis dahin der Schnitt der anderen
		assertEquals(380_002, r.main("M7", HEALER), 0.01);
		assertFalse(r.measured("M6"));
		assertEquals(380_002 / 3.0, r.main("M6", HEALER), 0.01); // Tabellenwert × eigene Boni aus M7
		// jede Klasse hat ihren eigenen Perk, und die eigene Zeile geht vor
		Run run = block("M7", ARCHER, 390_000, 95_000.5);
		run.xp.put(MAGE, new RunLines.Xp(MAGE, 101_000, true));
		r.addRun(run, 1, 1);
		assertEquals(390_000, r.main("M7", ARCHER), 0.01);
		assertEquals(95_000.5, r.off("M7", ARCHER), 0.01);
		assertEquals(380_002, r.main("M7", HEALER), 0.01);
		assertEquals(404_000, r.main("M7", MAGE), 0.01);
		assertEquals(101_000, r.off("M7", MAGE), 0.01);
		assertEquals(404_000 / 3.0, r.main("M6", MAGE), 0.01);
		// allein gespielt: es gibt nur die eigene Zeile
		Run solo = new Run();
		solo.floor = "M6";
		solo.score = 300;
		solo.rank = "S+";
		solo.xp.put(ARCHER, new RunLines.Xp(ARCHER, 130_000, false));
		r.addRun(solo, 1, DAY - 1);
		assertEquals(130_000, r.main("M6", ARCHER), 0.01);
		assertEquals(32_500, r.off("M6", ARCHER), 0.01);
		assertEquals(130_000, r.main("M6", MAGE), 0.01);
		assertFalse(r.measured("M6", MAGE));
	}

	/** Echte Endblöcke (F7, Archer) aus einem öffentlichen Chat-Log, 20.11.2024: fünf Runs mit Tagesbonus, der sechste ohne. */
	@Test
	void dailyBonusRealBlocks() {
		XpRates r = new XpRates();
		String[] at = {"02:37:58", "02:48:27", "15:33:44", "15:43:40", "15:53:54", "18:15:41"};
		int[] score = {300, 296, 306, 306, 301, 303};
		double[] own = {41_708.8, 40_750.4, 42_670.9, 42_670.9, 41_973.7, 30_180.4}, team = {10_427.2, 10_187.6, 10_667.7, 10_667.7, 10_493.4, 7_545.1};
		long now = 0;
		for (int i = 0; i < at.length; i++) {
			now = Instant.parse("2024-11-20T" + at[i] + "Z").toEpochMilli();
			assertEquals(5 - i, r.dailyLeft(now));
			Run run = block("F7", ARCHER, own[i], team[i]);
			run.score = score[i];
			run.rank = score[i] < 300 ? "S" : "S+";
			r.addRun(run, 1, now);
			assertEquals(1, r.factor(1), 1e-9);
			double average = r.samples.get("F7").stream().mapToInt(s -> s.score).average().orElseThrow();
			assertEquals(1.0656, r.main("F7", ARCHER) / 28_000 / average * 300, 0.0017); // seine Boni: 6,4 bis 6,72 %
		}
		assertEquals(5, r.samples.get("F7").size()); // der S-Run zählt nur für den Tagesbonus
		assertFalse(r.rough("F7"));
		assertEquals(0, r.dailyLeft(Instant.parse("2024-11-20T23:59:59Z").toEpochMilli()));
		assertEquals(5, r.dailyLeft(Instant.parse("2024-11-21T00:00:00Z").toEpochMilli()));
	}

	/** Echte Endblöcke, 18.11.2024: vier Runs des Tages liefen ohne die Mod, nur der erste gesehene hat noch den Bonus. */
	@Test
	void dailyBonusUsedElsewhere() {
		XpRates r = new XpRates();
		long now = Instant.parse("2024-11-18T03:58:16Z").toEpochMilli();
		double[][] blocks = {{305, 41_447.5, 10_361.9}, {305, 29_605.3, 7_401.3}, {303, 29_411.2, 7_352.8}};
		for (int i = 0; i < blocks.length; i++) {
			Run run = block("F7", ARCHER, blocks[i][1], blocks[i][2]);
			run.score = (int) blocks[i][0];
			r.addRun(run, 1, now + i * 600_000);
			assertEquals(i == 0 ? 4 : 0, r.dailyLeft(now));
			assertEquals(1, r.factor(1), 1e-9);
			assertEquals(28_000 * 1.04 * (i < 2 ? 305 : 304.33) / 300, r.main("F7", ARCHER), 1);
		}
	}

	/** Echter Endblock, 26.11.2024: 8 % Essence-Perk stecken nur in den Zeilen des Archers, der Tagesbonus in allen. */
	@Test
	void perkRealBlock() {
		XpRates r = new XpRates();
		r.addRun(block("F7", ARCHER, 45_472, 10_584), 1, 0);
		assertEquals(28_000 * 1.16, r.main("F7", ARCHER), 1);
		assertEquals(7_000 * 1.16, r.off("F7", ARCHER), 1);
		assertEquals(28_000 * 1.08, r.main("F7", MAGE), 1);
		assertEquals(7_000 * 1.08, r.off("F7", MAGE), 1);
	}

	private static void rate(double main, double off, RtcaCalc.Rate r) {
		assertEquals(main, r.main(), 0.01);
		assertEquals(off, r.off(), 0.01);
	}

	/** Endblock mit Score. */
	private static Run block(int score, DungeonClass played, double own, double team) {
		Run r = block("M7", played, own, team);
		r.score = score;
		return r;
	}

	/**
	 * M7-Endblock des Nutzers vom 30.12.2026, Holidays angesagt: Score 302, 513.400 und viermal 128.350. Das ist genau
	 * 302 × 1000 × 1,70 = 1 + 0,40 (alle Boni voll) + 0,30. Hypixel zählt das Event also zu den Boni dazu, es vervielfacht sie nicht.
	 */
	@Test
	void eventIsAddedToTheBoosts() {
		XpRates r = new XpRates();
		r.addRun(block(302, BERSERK, 513_400, 128_350), 1.3, 0);
		for (DungeonClass c : DungeonClass.values()) {
			rate(422_800, 105_700, r.rates("M7", 1).get(c));
			rate(513_400, 128_350, r.rates("M7", 1.3).get(c)); // hochgerechnet kommt wieder der Block heraus
		}
	}

	/** M7-Endblock aus dem Forum, erster Run des Tages unter Derpy: (1 + 0,0936 + 0,50) × 1,4 bei Score 301. */
	@Test
	void derpyAndDailyBonusRealBlock() {
		XpRates r = new XpRates();
		r.addRun(block(301, BERSERK, 671_543, 167_885.8), 1.5, 0);
		assertEquals(301_000 * 1.0936, r.main("M7", BERSERK), 1);
		assertEquals(4, r.dailyLeft(0));
	}

	/** Die Holidays sind vorbei. Ein normaler Run mit allen Boni (1,40) ist kein unbekanntes Event, auch mit einer Datei von 0.6.1 nicht. */
	@Test
	void fullBoostsAfterAnEventAreNormal() {
		for (double limit : new double[]{1.36, new XpRates().limit}) {
			XpRates r = new XpRates();
			r.limit = limit;
			r.repair();
			for (int i = 0; i < 6; i++) r.addRun(block(302, BERSERK, 513_400 * (i < 5 ? 1.4 : 1), 128_350 * (i < 5 ? 1.4 : 1)), 1.3, i);
			for (int i = 6; i < 9; i++) {
				r.addRun(block(302, BERSERK, 422_800, 105_700), 1, i);
				assertEquals(1, r.factor(1), 1e-9);
				assertFalse(r.rough("M7"));
				assertEquals(422_800, r.main("M7", BERSERK), 0.01);
			}
		}
	}

	/** Angesagtes Event und Tagesbonus zugleich, über Mitternacht hinweg: der Normalwert bleibt immer gleich. */
	@Test
	void dailyBonusDuringEvents() {
		XpRates r = new XpRates();
		for (int i = 0; i < 24; i++) {
			long now = i / 6 * DAY + i;
			double known = i < 12 ? 1.3 : i < 18 ? 1 : 1.5; // Ansage, nichts, Derpy
			r.addRun(m7(300 + i % 8, 0.31, 0.06, known - 1, i % 6 < 5 ? 1.4 : 1), known, now);
			assertEquals(known, r.factor(known), 1e-9);
			assertEquals(Math.max(0, 4 - i % 6), r.dailyLeft(now));
			assertEquals(300_000 * 1.37, r.main("M7", HEALER), 300_000 * 1.37 * 0.025);
			assertEquals(1.37 / 1.31, r.main("M7", HEALER) / r.main("M7", MAGE), 1e-9);
			assertFalse(r.rough("M7"));
		}
	}

	/** Nicht angesagtes Event, beginnt mitten in den Runs mit Tagesbonus und endet am nächsten Tag wieder mitten in ihnen. */
	@Test
	void unknownEventDuringDailyBonus() {
		XpRates r = new XpRates();
		for (int i = 0; i < 7; i++) {
			run(r, xp(393_000, i < 2 ? 0 : 0.3, i < 5 ? 1.4 : 1), 1, i);
			check(r, 393_000, i < 2 ? 1 : 1.3, Math.max(0, 4 - i), i);
		}
		for (int i = 0; i < 7; i++) {
			run(r, xp(393_000, i < 2 ? 0.3 : 0, i < 5 ? 1.4 : 1), 1, DAY + i);
			check(r, 393_000, i < 2 ? 1.3 : 1, Math.max(0, 4 - i), DAY + i);
		}
	}

	/** Der Zähler irrt sich (Uhr des PCs, Mitternacht UTC): sind genau 40 % mehr drin, ist es trotzdem der Tagesbonus. */
	@Test
	void dailyBonusLaterThanCounted() {
		XpRates r = new XpRates();
		for (int i = 0; i < 5; i++) run(r, 393_000 * 1.4, 1, i);
		run(r, 393_000, 1, 5);
		for (int i = 6; i < 9; i++) {
			run(r, 393_000 * 1.4, 1, i);
			check(r, 393_000, 1, 0, i);
		}
	}

	/** XP wachsen mit dem Score. Das ist kein Event, auch nicht vor dem ersten S+. */
	@Test
	void scoreIsNoEvent() {
		XpRates r = new XpRates();
		int[] score = {270, 299, 235, 298, 299};
		for (int i = 0; i < score.length; i++) r.addRun(m7(score[i], 0.3, 0.1, 0, 1.4), 1, i);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(280_200 * 1.4, r.main("M7", HEALER), 1);
		for (int i = 0; i < 20; i++) r.addRun(m7(i % 2 == 0 ? 300 : 317, 0.3, 0.1, 0, 1), 1, 5 + i);
		check(r, 308_500 * 1.4, 1, 0, 25);
	}

	/** Auf F1–F6 geben auch die Secrets Bonus-XP, auf F5 bis zu 25 %. Das ist kein Event. */
	@Test
	void secretsAreNoEvent() {
		XpRates r = new XpRates();
		for (int i = 0; i < 20; i++) {
			double xp = 2_400 * 1.3 * (1 + i % 5 * 0.05) * (i % 10 < 5 ? 1.4 : 1);
			r.addRun(block("F5", HEALER, xp, xp / 4), 1, i / 10 * DAY + i);
			assertEquals(1, r.factor(1), 1e-9);
		}
		assertEquals(2_400 * 1.3 * 1.1, r.main("F5", HEALER), 1);
	}

	/** Event läuft schon beim allerersten Run und ist nicht angesagt (Nutzer, 23.12.2026): mehr als 300k × 1,41 gibt es ohne nicht. */
	@Test
	void eventAlreadyRunningAtFirstRun() {
		XpRates r = new XpRates();
		for (int i = 0; i < 30; i++) {
			run(r, xp(405_000, 0.3, i < 5 ? 1.4 : 1), 1, i);
			check(r, 405_000, 1.3, Math.max(0, 4 - i), i); // sofort, nicht erst beim zweiten
			assertTrue(r.rough("M7"));
		}
		r.addRun(block("F5", HEALER, 3_840, 960), 1, 29); // auch auf anderen Floors ist der Anteil des Events nur geschätzt
		assertEquals(3_120, r.main("F5", HEALER), 1);
		assertTrue(r.rough("F5"));
		run(r, 390_000, 1, 30); // Event vorbei: ab jetzt zählt der echte Wert
		check(r, 390_000, 1, 0, 30);
		assertFalse(r.rough("M7"));
	}

	/** Alle Boni voll (30 %, dazu 10 % Perk) sind noch kein Event. */
	@Test
	void fullBoostsAreNoEvent() {
		XpRates r = new XpRates();
		for (int i = 0; i < 8; i++) {
			r.addRun(m7(300, 0.3, 0.1, 0, i < 5 ? 1.4 : 1), 1, i);
			check(r, 420_000, 1, Math.max(0, 4 - i), i);
		}
		assertFalse(r.rough("M7"));
	}

	/** Datei der Version 0.4.0, gekürzt auf einen Run, da stand je Klasse eine Liste. Sie zählt nicht mehr, der nächste Run misst neu. */
	@Test
	void fileOf040() {
		String run = "{\"xp\":727181.0,\"factor\":1.8199999999999998,\"event\":true,\"rough\":true,\"at\":1798200000000}";
		XpRates r = load("{\"samples\":{\"M7/BERSERK\":[" + run + "],\"M7/MAGE/T\":[" + run + "],\"M7/BARD/T\":[" + run + "]},\"sPlusFloors\":[\"M7\"],"
				+ "\"ratios\":[1.8199999999999998,1.8199999999999998],\"lastKnown\":1.3,\"since\":-1,\"confirmed\":false,\"guessed\":true,\"most\":1.45}");
		assertEquals(Map.of(), r.samples);
		assertFalse(r.measured("M7"));
		assertEquals(1.3, r.factor(1.3), 1e-9);
		run(r, xp(393_000, 0.3, 1.4), 1.3, 1_798_200_600_000L);
		check(r, 393_000, 1, 4, 1_798_200_600_000L);
	}

	private static XpRates load(String json) {
		return Defaults.fill(new com.google.gson.Gson().fromJson(json, XpRates.class)).repair();
	}

	/**
	 * Datei, wie sie 0.6.1 mit den Werten des Nutzers schreibt: Holidays mit Tagesbonus und ohne, dann der erste normale Run. Den hielt
	 * 0.6.1 für ein neues Event von 10 %. Das Event steckt darin als 1,3, und so steht es auch jetzt da: umzurechnen ist nichts.
	 */
	@Test
	void fileOf061() {
		String line = "{\"xp\":%s,\"factor\":%s,\"daily\":%s,\"score\":%s,\"event\":true,\"rough\":%s,\"at\":%s}";
		String holidays = line.formatted("725900.0", "1.3", "1.4", 305, false, 1_798_600_400_000L) + "," + line.formatted("513400.0", "1.3", "1.0", 302, false, 1_798_602_400_000L),
				normal = "," + line.formatted("427000.0", "1.1", "1.0", 305, true, 1_798_603_200_000L);
		String file = "{\"samples\":{\"M7\":[%s]},\"perks\":{\"BERSERK\":1.0,\"HEALER\":1.0},\"sPlusFloors\":[\"M7\"],\"ratios\":[%s],\"lastKnown\":%s,"
				+ "\"since\":%s,\"confirmed\":%s,\"guessed\":%s,\"limit\":1.36,\"day\":20817,\"dayRuns\":8}";
		XpRates during = load(file.formatted(holidays, "", "1.3", -1, false, false)), after = load(file.formatted(holidays + normal, "1.1", "1.0", 1_798_603_200_000L, true, true));
		long at = 1_798_604_000_000L;
		for (XpRates r : List.of(during, after)) {
			for (DungeonClass c : DungeonClass.values()) {
				assertTrue(r.measured("M7", c));
				assertEquals(420_000 * (r == during ? 303.5 : 304) / 300, r.main("M7", c), 1);
				assertEquals(105_000 * (r == during ? 303.5 : 304) / 300, r.off("M7", c), 1);
			}
			assertFalse(r.rough("M7"));
			assertEquals(1, r.factor(1), 1e-9);
			var gson = new com.google.gson.Gson(); // beim zweiten Laden ändert sich nichts mehr
			String saved = gson.toJson(r);
			assertEquals(saved, gson.toJson(load(saved)));
			r.addRun(block(302, BERSERK, 422_800, 105_700), 1, at);
			assertEquals(1, r.factor(1), 1e-9);
			assertEquals(420_000, r.main("M7", BERSERK) / (r == during ? 303 : 303.5) * 300, 1);
		}
	}

	/** Bonus angesagt: der Normalwert ist genau, auch ohne einen Run ohne Event. */
	@Test
	void announcedFactorIsExact() {
		for (double main : new double[]{300_000, 330_000, 405_000}) { // ohne die Ansage läge die Schätzung oft daneben
			XpRates r = new XpRates();
			for (int i = 0; i < 7; i++) {
				run(r, xp(main, 0.5, i < 5 ? 1.4 : 1), 1.5, i);
				assertEquals(main, r.main("M7", HEALER), 1);
				assertEquals(1.5, r.factor(1.5), 1e-9);
				assertFalse(r.rough("M7"));
			}
		}
	}

	@Test
	void derpyKnownFactor() {
		XpRates r = new XpRates();
		for (int i = 0; i < 5; i++) run(r, 350_000, 1, i);
		assertEquals(1.5, r.factor(1.5), 1e-9); // hochgerechnet
		run(r, xp(350_000, 0.4, 1), 1.5, 6);
		assertEquals(1.5, r.factor(1.5), 1e-9); // ein Run reicht nicht
		run(r, xp(350_000, 0.4, 1), 1.5, 7);
		assertEquals(1.4, r.factor(1.5), 1e-6); // gemessen schlägt Annahme
		assertEquals(350_000, r.main("M7", HEALER), 1);
		assertEquals(1, r.factor(1), 1e-9); // Amtszeit vorbei
		run(r, 350_000, 1, 8);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(350_000, r.main("M7", HEALER), 1);
	}

	/** Etwas mehr als angesagt ist neue Ausrüstung: Das Event behält seine runde Zahl, der Normalwert steigt. */
	@Test
	void smallDifferenceKeepsAnnouncedFactor() {
		XpRates r = new XpRates();
		for (int i = 0; i < 6; i++) run(r, 330_000, 1, i - DAY);
		for (int i = 0; i < 10; i++) {
			run(r, xp(336_000, 0.3, i < 5 ? 1.4 : 1), 1.3, i);
			assertEquals(1.3, r.factor(1.3), 1e-9);
		}
		check(r, 336_000, 1, 0, 9);
		// zwei Stufen Shard mitten in den Holidays: 6 % vom Tabellenwert für alle Klassen
		for (int i = 0; i < 20; i++) run(r, xp(354_000, 0.3, 1), 1.3, 10 + i);
		check(r, 354_000, 1, 0, 30);
		assertEquals(1.3, r.factor(1.3), 1e-9);
	}

	/** Eine Amtszeit Derpy hat mehr Runs, als gespeichert werden. Der Normalwert von davor bleibt, sonst fiele das nächste Event nicht auf. */
	@Test
	void longEventKeepsNormalValue() {
		XpRates r = new XpRates();
		for (int i = 0; i < 6; i++) run(r, 330_000, 1, i);
		for (int i = 0; i < 60; i++) run(r, xp(330_000, 0.5, i % 12 < 5 ? 1.4 : 1), 1.5, (1 + i / 12) * DAY + i % 12);
		for (int i = 0; i < 2; i++) run(r, xp(330_000, 0.2, 1.4), 1, 6 * DAY + i);
		check(r, 330_000, 1.2, 3, 6 * DAY);
	}

	/** Auch in einem langen Event zählt der Score der letzten zehn Runs, nicht der von davor. */
	@Test
	void scoreStaysUpToDateDuringAnEvent() {
		XpRates r = new XpRates();
		for (int i = 0; i < 45; i++) run(r, 420_000, 1, i);
		for (int i = 0; i < 12; i++) r.addRun(block(310, HEALER, 527_000, 131_750), 1.3, DAY + i);
		assertEquals(434_000, r.main("M7", HEALER), 1);
	}

	/** Ein neuer Perk zählt auch für Klassen, die man gerade nicht spielt: Es gelten die letzten zehn Runs, egal in welcher Zeile die Klasse stand. */
	@Test
	void oldLinesOfAClassDoNotStay() {
		XpRates r = new XpRates();
		Run before = block("M7", BERSERK, 390_000, 105_000);
		before.xp.put(HEALER, new RunLines.Xp(HEALER, 97_500, true)); // beide noch ohne Perk
		for (int i = 0; i < 3; i++) r.addRun(before, 1, i);
		for (int i = 3; i < 13; i++) r.addRun(block("M7", HEALER, 420_000, 105_000), 1, i);
		for (DungeonClass c : DungeonClass.values()) rate(420_000, 105_000, r.rates("M7", 1).get(c));
	}

	/** Passt ein Run zur Ansage, zählt er wie einer ohne Event: Ein neuer Perk gilt dann gleich, nicht erst nach den Holidays. */
	@Test
	void newPerkCountsDuringAnEvent() {
		XpRates r = new XpRates();
		for (int i = 0; i < 3; i++) r.addRun(block("M7", HEALER, 390_000, 105_000), 1, i);
		for (int i = 0; i < 10; i++) r.addRun(block("M7", HEALER, 510_000, 127_500), 1.3, DAY + i);
		for (DungeonClass c : DungeonClass.values()) rate(420_000, 105_000, r.rates("M7", 1).get(c));
		assertEquals(1.3, r.factor(1.3), 1e-9);
		// auch ein großer Sprung, solange ihn die Boni erklären können
		XpRates shard = new XpRates();
		for (int i = 0; i < 3; i++) run(shard, 360_000, 1, i);
		for (int i = 0; i < 20; i++) run(shard, xp(400_000, 0.3, 1), 1.3, DAY + i);
		check(shard, 400_000, 1, 0, DAY);
		assertEquals(1.3, shard.factor(1.3), 1e-9);
	}

	/** Gibt ein Event weniger, als angesagt ist, oder mehr, als alle Boni zusammen erklären, bleibt der Normalwert von davor. */
	@Test
	void normalValueStaysWhenTheNoticeIsWrong() {
		XpRates r = new XpRates();
		for (int i = 0; i < 3; i++) run(r, 420_000, 1, i);
		for (int i = 0; i < 20; i++) run(r, 420_000, 1.2, DAY + i);
		assertEquals(1, r.factor(1.2), 1e-9);
		for (int i = 0; i < 20; i++) run(r, xp(420_000, 0.4, 1), 1.3, 2 * DAY + i);
		assertEquals(1.4, r.factor(1.3), 1e-9);
		check(r, 420_000, 1, 0, 2 * DAY);
	}

	/** Im ersten normalen Run nach einem Event fehlt eine Klasse: Was in den Holidays gemessen wurde, gilt für sie weiter. */
	@Test
	void classMissingAfterAnEventStaysMeasured() {
		XpRates r = new XpRates();
		Run holidays = block("M7", HEALER, 510_000, 127_500), normal = block("M7", HEALER, 420_000, 105_000);
		holidays.xp.put(MAGE, new RunLines.Xp(MAGE, 120_000, true)); // ohne Perk: 390.000 + 90.000
		for (int i = 0; i < 3; i++) r.addRun(holidays, 1.3, i);
		normal.xp.remove(MAGE);
		r.addRun(normal, 1, DAY);
		assertTrue(r.measured("M7", MAGE));
		rate(390_000, 97_500, r.rates("M7", 1).get(MAGE));
		rate(420_000, 105_000, r.rates("M7", 1).get(HEALER));
	}

	@Test
	void startedDuringDerpy() {
		XpRates r = new XpRates();
		run(r, xp(405_000, 0.5, 1), 1.5, 0);
		run(r, xp(405_000, 0.5, 1), 1.5, 1);
		assertEquals(405_000, r.main("M7", HEALER), 1);
		assertEquals(1.5, r.factor(1.5), 1e-9);
		// dazu ein Event ohne Ansage, das wieder endet
		run(r, xp(405_000, 0.8, 1), 1.5, 2);
		run(r, xp(405_000, 0.8, 1), 1.5, 3);
		assertEquals(1.8, r.factor(1.5), 1e-9); // geschätzt
		assertEquals(405_000, r.main("M7", HEALER), 1);
		run(r, xp(405_000, 0.5, 1), 1.5, 4);
		assertEquals(1.5, r.factor(1.5), 1e-9);
		assertEquals(405_000, r.main("M7", HEALER), 1);
	}

	/** Ist ein angesagtes Event in einem Run noch drin? Mit und ohne Tagesbonus, mit und ohne Vergleichswert, auch unter Derpy. */
	@Test
	void announcedEventStillRunning() {
		for (double normal : new double[]{393_000, 420_000}) for (double mayor : new double[]{1, 1.5}) for (boolean compare : new boolean[]{true, false}) for (int runs : new int[]{1, 5}) {
			XpRates r = new XpRates();
			double known = mayor + 0.3;
			for (int i = 0; i < runs; i++) run(r, xp(normal, known - 1, 1.4), known, compare ? i : -DAY);
			if (!compare) r.samples.clear();
			String state = normal + " " + mayor + " " + compare + " " + runs;
			for (double daily : runs < 5 ? new double[]{1.4, 1} : new double[]{1}) {
				double with = xp(normal, known - 1, daily), without = xp(normal, mayor - 1, daily);
				assertFalse(r.without(block("M7", HEALER, with, with / 4), known, mayor, 9), state);
				// ohne Vergleichswert nur sicher, wenn es weniger ist als der Tabellenwert
				assertEquals(compare, r.without(block("M7", HEALER, without, without / 4), known, mayor, 9), state);
			}
			double little = xp(330_000, mayor - 1, 1);
			assertTrue(r.without(block("M7", HEALER, little, little / 4), known, mayor, 9), state);
			assertFalse(r.without(block("F5", HEALER, 10, 2.5), known, mayor, 9)); // dort nie sicher
			assertFalse(r.without(new Run(), known, mayor, 9));
		}
	}

	@Test
	void unknownEventDetectedAndEnds() {
		XpRates r = new XpRates();
		double event = xp(330_000, 0.2, 1);
		for (int i = 0; i < 6; i++) run(r, 330_000, 1, i);
		run(r, event, 1, 7);
		assertEquals(1, r.factor(1), 1e-9); // ein Ausreißer reicht nicht, so viel ginge auch ohne Event
		run(r, event, 1, 8);
		assertEquals(1.2, r.factor(1), 1e-6);
		assertEquals(330_000, r.main("M7", HEALER), 1);
		for (int i = 0; i < 60; i++) run(r, event, 1, 9 + i); // langes Event verdrängt den Normalwert nicht
		assertEquals(1.2, r.factor(1), 1e-6);
		run(r, 330_000, 1, 100);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(330_000, r.main("M7", HEALER), 1);
	}

	/** Calvin gibt 5 bis 25 % und wird nicht angesagt. Ab 10 % fällt es beim zweiten Run auf. */
	@Test
	void smallEvents() {
		for (double bonus : new double[]{1.1, 1.25}) {
			XpRates r = new XpRates();
			for (int i = 0; i < 6; i++) run(r, 330_000 * (i < 5 ? 1.4 : 1), 1, i);
			for (int i = 0; i < 7; i++) {
				run(r, xp(330_000, bonus - 1, i < 5 ? 1.4 : 1), 1, DAY + i);
				if (i > 0) check(r, 330_000, bonus, Math.max(0, 4 - i), DAY + i);
			}
			run(r, 330_000, 1, DAY + 7);
			check(r, 330_000, 1, 0, DAY + 7);
		}
	}

	/** Ein einzelner Ausreißer nach oben war doch normal und zählt dann mit; 7 % mehr sind neue Ausrüstung. */
	@Test
	void singleOutlierIsNoEvent() {
		XpRates r = new XpRates();
		run(r, 330_000, 1, 0);
		run(r, 363_000, 1, 1);
		run(r, 330_000, 1, 2);
		check(r, 341_000, 1, 0, 2);
		run(r, xp(341_000, 0.07, 1), 1, 3);
		run(r, xp(341_000, 0.07, 1), 1, 4);
		check(r, (341_000 * 3 + 362_000 * 2) / 5.0, 1, 0, 4);
	}

	/** Event vorbei, während eine andere Klasse gespielt wird: alte Klassen dürfen nicht erhöht bleiben. */
	@Test
	void eventEndIsGlobal() {
		XpRates r = new XpRates();
		for (int i = 0; i < 4; i++) run(r, 350_000, 1, i);
		for (int i = 4; i < 8; i++) run(r, xp(350_000, 0.3, 1), 1, i);
		assertEquals(1.3, r.factor(1), 1e-9);
		r.addRun(block("M7", TANK, 350_000, 87_500), 1, 9);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(350_000, r.main("M7", HEALER), 1);
	}

	@Test
	void permanentUpgradeBecomesNormal() {
		XpRates r = new XpRates();
		for (int i = 0; i < 6; i++) run(r, 350_000, 1, i);
		for (int i = 1; i < 12; i++) run(r, 385_000, 1, i * DAY);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(385_000, r.main("M7", HEALER), 1);
		// auch über der Grenze: nach acht Tagen gilt eine neue
		for (int i = 12; i < 24; i++) run(r, 450_000, 1, i * DAY);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(450_000, r.main("M7", HEALER), 1);
		r.addRun(block("M6", HEALER, 150_000, 37_500), 1, 24 * DAY); // auf jedem Floor
		assertEquals(150_000, r.main("M6", HEALER), 1);
		assertEquals(1, r.factor(1), 1e-9);
		// wenige Runs: die Werte von vorher zählen trotzdem nicht mehr mit
		XpRates few = new XpRates();
		for (int i = 0; i < 6; i++) run(few, 350_000, 1, i);
		for (int i = 1; i < 5; i++) run(few, 385_000, 1, i * 4 * DAY);
		check(few, 385_000, 1, 0, 16 * DAY);
	}

	/** Auch wenn ein anderer Floor dazwischen normal aussieht, weil dort erst mit der neuen Ausrüstung gemessen wurde. */
	@Test
	void permanentUpgradeDespiteAnotherFloor() {
		XpRates r = new XpRates();
		for (int i = 0; i < 6; i++) run(r, 350_000, 1, i);
		for (int i = 1; i < 11; i++) {
			r.addRun(block("M6", HEALER, 385_000 / 3.0, 385_000 / 12.0), 1, i * DAY);
			for (int k = 1; k < 3; k++) run(r, 385_000, 1, i * DAY + k);
		}
		check(r, 385_000, 1, 0, 10 * DAY + 2);
		// in den acht Tagen lief kurz ein angesagtes Event, und da nur M6: Dessen Werte bleiben, wie sie gemessen sind
		XpRates known = new XpRates();
		run(known, 350_000, 1, 0);
		for (int i = 0; i < 2; i++) run(known, 385_000, 1, DAY + i);
		known.addRun(block("M6", HEALER, 385_000 / 3.0 + 30_000, 385_000 / 12.0 + 7_500), 1.3, 2 * DAY);
		run(known, 385_000, 1, 3 * DAY);
		run(known, 385_000, 1, 10 * DAY);
		check(known, 385_000, 1, 0, 10 * DAY);
		assertEquals(385_000 / 3.0, known.main("M6", HEALER), 1);
	}

	@Test
	void nonSplusOnlyUntilFirstSplus() {
		XpRates r = new XpRates();
		Run s = block("M7", HEALER, 300_000, 75_000);
		s.score = 270;
		s.rank = "S";
		r.addRun(s, 1, 0);
		assertEquals(300_000, r.main("M7", HEALER), 1);
		run(r, 350_000, 1, 1);
		r.addRun(s, 1, 2);
		assertEquals(350_000, r.main("M7", HEALER), 1);
	}

	/** Ohne XP-Zeilen („No Class Milestone Reached“) oder auf einem unbekannten Floor wird nichts gemessen, der Run zählt aber für den Tag. */
	@Test
	void runsWithoutXpOnlyCount() {
		XpRates r = new XpRates();
		Run none = new Run();
		none.floor = "M7";
		none.rank = "S+";
		r.addRun(none, 1, 0);
		r.addRun(block("M8", HEALER, 700_000, 175_000), 1, 1);
		r.addRun(new Run(), 1, 2);
		assertEquals(3, r.dailyLeft(3));
		assertFalse(r.measured("M7"));
		assertFalse(r.rough("M7"));
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(500_000, r.main("M8", HEALER), 1);
	}

	@Test
	void classMenus() {
		var a = ClassMenuParser.parse("§7[Lvl 43] §aHealer", List.of("§7bla"));
		assertEquals(HEALER, a.clazz());
		assertFalse(a.exact());
		var b = ClassMenuParser.parse("§aHealer XLIII", List.of("§7Progress to Level XLIV: §e50%", "§2----- §e12,000,000§6/§e24M"));
		assertTrue(b.exact());
		assertEquals(ClassXp.xpAt(43) + 12_000_000, b.xp(), 1);
		assertEquals(43.5, ClassXp.levelOf(ClassMenuParser.parse("Tank 43", List.of("Progress to Level 44: 50%")).xp()), 1e-6);
		assertNull(ClassMenuParser.parse("Go Back", List.of()));
	}

	@Test
	void inexactNeverOverwritesExact() {
		ClassBook b = new ClassBook();
		b.set(HEALER, ClassXp.xpAt(43.7), true);
		b.read(ClassMenuParser.parse("[Lvl 43] Healer", List.of()));
		assertEquals(43.7, ClassXp.levelOf(b.xp.get(HEALER)), 1e-6);
		b.read(ClassMenuParser.parse("[Lvl 44] Healer", List.of()));
		assertEquals(44, ClassXp.levelOf(b.xp.get(HEALER)), 1e-6);
	}

	/** Nur M5 gespielt: die Schätzung für M7 übernimmt die dort gemessenen Boni (84k statt 70k = +20 %). */
	@Test
	void unplayedFloorUsesOwnBoosts() {
		XpRates r = new XpRates();
		assertEquals(300_000 * 1.36 * 305 / 300, r.main("M7", MAGE), 1); // noch gar nichts gemessen: übliche Boni
		assertEquals(0, r.main("E", MAGE));
		for (int i = 0; i < 3; i++) r.addRun(block("M5", HEALER, 84_000, 21_000), 1, i);
		assertEquals(360_000, r.main("M7", MAGE), 1);
		assertEquals(90_000, r.off("M7", TANK), 1);
		assertFalse(r.measured("M7"));
		r.addRun(block("M7", HEALER, 350_000, 87_500), 1, 9);
		assertEquals(350_000, r.main("M7", MAGE), 1); // sobald gemessen, zählt nur noch das
	}

	/** Vermutetes Format im Tab-Widget „Dungeons:“ */
	@Test
	void classProgressFromTab() {
		assertNull(dev.dungeonprofit.core.text.TabLines.classProgress("Catacombs 45: 12.3%"));
		assertNull(dev.dungeonprofit.core.text.TabLines.classProgress("Skills: Mage 45: 12.3%"));
		var r = dev.dungeonprofit.core.text.TabLines.classProgress("Healer 43: 12.3%");
		assertTrue(r.exact());
		assertEquals(43.123, ClassXp.levelOf(r.xp()), 1e-6);
		assertFalse(dev.dungeonprofit.core.text.TabLines.classProgress("Tank 50: MAX").exact());
		ClassBook b = new ClassBook();
		b.readRounded(r);
		assertEquals(43.123, ClassXp.levelOf(b.xp.get(DungeonClass.HEALER)), 1e-6);
		b.set(DungeonClass.HEALER, ClassXp.xpAt(43.1234), true); // genauer aus dem Menü
		b.readRounded(r);
		assertEquals(43.1234, ClassXp.levelOf(b.xp.get(DungeonClass.HEALER)), 1e-6);
		b.readRounded(dev.dungeonprofit.core.text.TabLines.classProgress("Healer 43: 14.0%"));
		assertEquals(43.14, ClassXp.levelOf(b.xp.get(DungeonClass.HEALER)), 1e-6);
	}

	/** Unbekanntes Event läuft, dann der erste Run auf einem neuen Floor: kein Vergleich möglich, also läuft das Event weiter. */
	@Test
	void eventSurvivesFirstRunOnNewFloor() {
		XpRates r = new XpRates();
		for (int i = 0; i < 6; i++) run(r, 360_000, 1, i);
		for (int i = 6; i < 9; i++) run(r, xp(360_000, 0.3, 1), 1, i);
		r.addRun(block("M6", HEALER, 150_000, 37_500), 1, 9);
		assertEquals(1.3, r.factor(1), 1e-6);
		assertEquals(120_000, r.main("M6", HEALER), 1); // ohne den Bonus gespeichert
		r.addRun(block("F5", HEALER, 3_600, 900), 1, 10); // dort ist nie ein Vergleich möglich
		assertEquals(1.3, r.factor(1), 1e-6);
		assertEquals(2_880, r.main("F5", HEALER), 1);
		// auf M6 gibt es nur Event-Werte: auch dort wird das Ende erkannt
		r.addRun(block("M6", HEALER, 150_000, 37_500), 1, 11);
		assertEquals(1.3, r.factor(1), 1e-6);
		r.addRun(block("M6", HEALER, 120_000, 30_000), 1, 12);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(120_000, r.main("M6", HEALER), 1);
		assertEquals(360_000, r.main("M7", HEALER), 1);
	}
}
