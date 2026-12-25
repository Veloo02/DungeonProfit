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

	/** So rechnet Hypixel: Tabellenwert (M7) × Score/300 × (1 + Boni) × Tagesbonus × Event. Der Essence-Perk steckt nur in der eigenen Zeile. */
	static Run m7(int score, double boosts, double perk, double bonus) {
		double xp = 1000.0 * score * bonus;
		Run r = block("M7", HEALER, xp * (1 + boosts + perk), xp * (1 + boosts) / 4);
		r.score = score;
		r.rank = score >= 300 ? "S+" : "S";
		return r;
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
		team.rank = "S+";
		team.xp.put(ARCHER, new RunLines.Xp(ARCHER, 95_000.5, true));
		r.addRun(team, 1, 0);
		assertEquals(380_002, r.main("M7", ARCHER), 0.01);
		assertEquals(95_000.5, r.off("M7"), 0.01);
		assertEquals(380_002, r.main("M7", HEALER), 0.01);
		assertFalse(r.measured("M6"));
		assertEquals(380_002 / 3.0, r.main("M6", HEALER), 0.01); // Tabellenwert × eigene Boni aus M7
		// der Perk wirkt nur auf die selbst gespielte Klasse
		r.addRun(block("M7", ARCHER, 390_000, 95_000.5), 1, 1);
		assertEquals(390_000, r.main("M7", ARCHER), 0.01);
		assertEquals(380_002, r.main("M7", HEALER), 0.01);
		assertEquals(95_000.5, r.off("M7"), 0.01);
		assertEquals(390_000 / 3.0, r.main("M6", ARCHER), 0.01);
		// allein gespielt: ohne Team Bonus zählt die eigene Zeile, der Perk wird herausgerechnet
		Run solo = new Run();
		solo.floor = "M6";
		solo.rank = "S+";
		solo.xp.put(ARCHER, new RunLines.Xp(ARCHER, 130_000, false));
		r.addRun(solo, 1, DAY - 1);
		assertEquals(130_000, r.main("M6", ARCHER), 0.01);
		assertEquals(380_002 / 3.0, r.main("M6", MAGE), 0.01);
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

	/** Echter Endblock, 26.11.2024: 8 % Essence-Perk stecken nur in der eigenen Zeile, der Tagesbonus in beiden. */
	@Test
	void perkRealBlock() {
		XpRates r = new XpRates();
		r.addRun(block("F7", ARCHER, 45_472, 10_584), 1, 0);
		assertEquals(28_000 * 1.16, r.main("F7", ARCHER), 1);
		assertEquals(28_000 * 1.08, r.main("F7", MAGE), 1);
		assertEquals(7_000 * 1.08, r.off("F7"), 1);
	}

	/** Angesagtes Event und Tagesbonus zugleich, über Mitternacht hinweg: der Normalwert bleibt immer gleich. */
	@Test
	void dailyBonusDuringEvents() {
		XpRates r = new XpRates();
		for (int i = 0; i < 24; i++) {
			long now = i / 6 * DAY + i;
			double known = i < 12 ? 1.3 : i < 18 ? 1 : 1.5; // Ansage, nichts, Derpy
			r.addRun(m7(300 + i % 8, 0.31, 0.06, known * (i % 6 < 5 ? 1.4 : 1)), known, now);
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
		double[] bonus = {1.4, 1.4, 1.82, 1.82, 1.82, 1.3, 1.3}, next = {1.82, 1.82, 1.4, 1.4, 1.4, 1, 1};
		for (int i = 0; i < 7; i++) {
			run(r, 393_000 * bonus[i], 1, i);
			check(r, 393_000, i < 2 ? 1 : 1.3, Math.max(0, 4 - i), i);
		}
		for (int i = 0; i < 7; i++) {
			run(r, 393_000 * next[i], 1, DAY + i);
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
		for (int i = 0; i < score.length; i++) r.addRun(m7(score[i], 0.3, 0.1, 1.4), 1, i);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(280_200 * 1.4, r.main("M7", HEALER), 1);
		for (int i = 0; i < 20; i++) r.addRun(m7(i % 2 == 0 ? 300 : 317, 0.3, 0.1, 1), 1, 5 + i);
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

	/** Event läuft schon beim allerersten Run und ist nicht angesagt (Nutzer, 23.12.2026): mehr als 300k × 1,36 gibt es ohne nicht. */
	@Test
	void eventAlreadyRunningAtFirstRun() {
		XpRates r = new XpRates();
		for (int i = 0; i < 30; i++) {
			run(r, 393_000 * (i < 5 ? 1.82 : 1.3), 1, i);
			check(r, 393_000, 1.3, Math.max(0, 4 - i), i); // sofort, nicht erst beim zweiten
			assertTrue(r.rough("M7"));
		}
		r.addRun(block("F5", HEALER, 3_900, 975), 1, 29); // auch auf anderen Floors ist der Anteil des Events nur geschätzt
		assertEquals(3_000, r.main("F5", HEALER), 1);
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
			r.addRun(m7(300, 0.3, 0.1, i < 5 ? 1.4 : 1), 1, i);
			check(r, 420_000, 1, Math.max(0, 4 - i), i);
		}
		assertFalse(r.rough("M7"));
	}

	/** Datei bis 0.4.0: je Klasse eine Liste. @param runs {XP der eigenen Klasse ohne Perk, damals gespeicherter Faktor} */
	static XpRates old(double perk, double[]... runs) {
		XpRates r = new XpRates();
		r.sPlusFloors.add("M7");
		for (DungeonClass c : DungeonClass.values()) {
			List<XpRates.Sample> l = new ArrayList<>();
			for (int i = 0; i < runs.length; i++) {
				XpRates.Sample s = new XpRates.Sample();
				s.xp = c == HEALER ? runs[i][0] * perk : runs[i][0] / 4;
				s.factor = runs[i][1];
				s.event = s.factor != 1;
				s.at = i;
				l.add(s);
			}
			r.samples.put("M7/" + c.name() + (c == HEALER ? "" : "/T"), l);
		}
		return r;
	}

	/** Bis 0.3.7 stand ein Event vom ersten Run als Normalwert in xprates.json, bis 0.4.0 galt der Tagesbonus als Event. */
	@Test
	void filesOfOldVersions() {
		XpRates r037 = old(1, new double[]{727_181, 1}, new double[]{727_181, 1}, new double[]{519_415, 1}, new double[]{519_415, 1}).repair();
		assertEquals(399_550, r037.main("M7", HEALER), 399_550 * 0.03);
		XpRates r040 = old(1.05, new double[]{727_181, 1.82}, new double[]{727_181, 1.82}, new double[]{519_415, 1.3}, new double[]{399_550, 1});
		r040.ratios.addAll(List.of(1.82, 1.82));
		r040.since = 1;
		r040.confirmed = r040.guessed = true;
		r040.repair();
		assertEquals(399_550 * 1.05, r040.main("M7", HEALER), 1);
		assertEquals(399_550, r040.main("M7", MAGE), 1);
		assertEquals(99_887.5, r040.off("M7"), 1);
		for (XpRates r : List.of(r037, r040)) {
			assertEquals(Set.of("M7"), r.samples.keySet());
			assertEquals(4, r.samples.get("M7").size());
			assertTrue(r.rough("M7"));
			assertEquals(1, r.factor(1), 1e-9);
			run(r, 401_000 * 1.4, 1, 20); // ab dem ersten neuen Run zählt nur noch der
			check(r, 401_000, 1, 4, 20);
			assertFalse(r.rough("M7"));
		}
	}

	/** Datei des Nutzers nach vier Runs mit 0.4.0 („XP +82%“, „~683 (1934)“), gekürzt auf einen Run. Unbekannte Klassen und Felder stören nicht. */
	@Test
	void fileOf040() {
		String lines = "{\"xp\":%s,\"factor\":1.8199999999999998,\"event\":true,\"rough\":true,\"at\":1798200000000}";
		var gson = new com.google.gson.Gson();
		XpRates r = Defaults.fill(gson.fromJson("{\"samples\":{\"M7/BERSERK\":[" + lines.formatted("727181.0") + "],\"M7/MAGE/T\":[" + lines.formatted("181795.3")
				+ "],\"M7/BARD/T\":[" + lines.formatted("1.0") + "]},\"sPlusFloors\":[\"M7\"],\"ratios\":[1.8199999999999998],\"lastKnown\":1.3,\"since\":-1,"
				+ "\"confirmed\":false,\"guessed\":true,\"most\":1.45}", XpRates.class)).repair();
		assertEquals(399_550, r.main("M7", BERSERK), 1);
		assertEquals(1.3, r.factor(1.3), 1e-9);
		// neue Dateien ändert repair() nicht mehr
		run(r, 393_000 * 1.82, 1.3, 1_798_200_600_000L);
		String saved = gson.toJson(r);
		assertEquals(saved, gson.toJson(Defaults.fill(gson.fromJson(saved, XpRates.class)).repair()));
		check(gson.fromJson(saved, XpRates.class), 393_000, 1, 4, 1_798_200_600_000L);
	}

	/** Bonus angesagt: der Normalwert ist genau, auch ohne einen Run ohne Event. */
	@Test
	void announcedFactorIsExact() {
		for (double main : new double[]{300_000, 330_000, 405_000}) { // ohne die Ansage läge die Schätzung oft daneben
			XpRates r = new XpRates();
			for (int i = 0; i < 7; i++) {
				run(r, main * (i < 5 ? 2.1 : 1.5), 1.5, i);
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
		run(r, 490_000, 1.5, 6);
		assertEquals(1.5, r.factor(1.5), 1e-9); // ein Run reicht nicht
		run(r, 490_000, 1.5, 7);
		assertEquals(1.4, r.factor(1.5), 1e-6); // gemessen schlägt Annahme
		assertEquals(350_000, r.main("M7", HEALER), 1);
		assertEquals(1, r.factor(1), 1e-9); // Amtszeit vorbei
		run(r, 350_000, 1, 8);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(350_000, r.main("M7", HEALER), 1);
	}

	/** 2 % mehr als angesagt ist neue Ausrüstung: die Marke bleibt bei der runden Zahl. */
	@Test
	void smallDifferenceKeepsAnnouncedFactor() {
		XpRates r = new XpRates();
		for (int i = 0; i < 6; i++) run(r, 330_000, 1, i - DAY);
		for (int i = 0; i < 8; i++) {
			run(r, 330_000 * 1.02 * (i < 5 ? 1.82 : 1.3), 1.3, i);
			assertEquals(1.3, r.factor(1.3), 1e-9);
			assertEquals(330_000, r.main("M7", HEALER), 1);
		}
	}

	/** Eine Amtszeit Derpy hat mehr Runs, als gespeichert werden. Der Normalwert von davor bleibt, sonst fiele das nächste Event nicht auf. */
	@Test
	void longEventKeepsNormalValue() {
		XpRates r = new XpRates();
		for (int i = 0; i < 6; i++) run(r, 330_000, 1, i);
		for (int i = 0; i < 60; i++) run(r, 330_000 * 1.5 * (i % 12 < 5 ? 1.4 : 1), 1.5, (1 + i / 12) * DAY + i % 12);
		for (int i = 0; i < 2; i++) run(r, 330_000 * 1.2 * 1.4, 1, 6 * DAY + i);
		check(r, 330_000, 1.2, 3, 6 * DAY);
	}

	@Test
	void startedDuringDerpy() {
		XpRates r = new XpRates();
		run(r, 525_000, 1.5, 0);
		run(r, 525_000, 1.5, 1);
		assertEquals(350_000, r.main("M7", HEALER), 1);
		assertEquals(1.5, r.factor(1.5), 1e-9);
		// dazu ein Event ohne Ansage, das wieder endet
		run(r, 350_000 * 1.95, 1.5, 2);
		run(r, 350_000 * 1.95, 1.5, 3);
		assertEquals(1.5 * 1.2, r.factor(1.5), 1e-9); // geschätzt
		assertEquals(350_000, r.main("M7", HEALER), 1);
		run(r, 525_000, 1.5, 4);
		assertEquals(1.5, r.factor(1.5), 1e-9);
		assertEquals(350_000, r.main("M7", HEALER), 1);
	}

	/** Ist ein angesagtes Event in einem Run noch drin? Mit und ohne Tagesbonus, mit und ohne Vergleichswert, auch unter Derpy. */
	@Test
	void announcedEventStillRunning() {
		for (double mayor : new double[]{1, 1.5}) for (boolean compare : new boolean[]{true, false}) for (int runs : new int[]{1, 5}) {
			XpRates r = new XpRates();
			for (int i = 0; i < runs; i++) run(r, 393_000 * mayor * 1.82, mayor * 1.3, compare ? i : -DAY);
			if (!compare) r.samples.clear();
			String state = mayor + " " + compare + " " + runs;
			for (double daily : runs < 5 ? new double[]{1.4, 1} : new double[]{1}) {
				assertFalse(r.without(block("M7", HEALER, 393_000 * mayor * 1.3 * daily, 98_250 * mayor * 1.3 * daily), mayor * 1.3, mayor, 9), state);
				// ohne Vergleichswert nur sicher, wenn es weniger ist als der Tabellenwert
				assertEquals(compare, r.without(block("M7", HEALER, 393_000 * mayor * daily, 98_250 * mayor * daily), mayor * 1.3, mayor, 9), state);
			}
			assertTrue(r.without(block("M7", HEALER, 330_000 * mayor, 82_500 * mayor), mayor * 1.3, mayor, 9), state);
			assertFalse(r.without(block("F5", HEALER, 10, 2.5), mayor * 1.3, mayor, 9)); // dort nie sicher
			assertFalse(r.without(new Run(), mayor * 1.3, mayor, 9));
		}
	}

	@Test
	void unknownEventDetectedAndEnds() {
		XpRates r = new XpRates();
		for (int i = 0; i < 6; i++) run(r, 330_000, 1, i);
		run(r, 396_000, 1, 7);
		assertEquals(1, r.factor(1), 1e-9); // ein Ausreißer reicht nicht, so viel ginge auch ohne Event
		run(r, 396_000, 1, 8);
		assertEquals(1.2, r.factor(1), 1e-6);
		assertEquals(330_000, r.main("M7", HEALER), 1);
		for (int i = 0; i < 60; i++) run(r, 396_000, 1, 9 + i); // langes Event verdrängt den Normalwert nicht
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
				run(r, 330_000 * bonus * (i < 5 ? 1.4 : 1), 1, DAY + i);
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
		run(r, 341_000 * 1.07, 1, 3);
		run(r, 341_000 * 1.07, 1, 4);
		check(r, (341_000 * 3 + 341_000 * 2.14) / 5, 1, 0, 4);
	}

	/** Event vorbei, während eine andere Klasse gespielt wird: alte Klassen dürfen nicht erhöht bleiben. */
	@Test
	void eventEndIsGlobal() {
		XpRates r = new XpRates();
		for (int i = 0; i < 4; i++) run(r, 350_000, 1, i);
		for (int i = 4; i < 8; i++) run(r, 525_000, 1, i);
		assertEquals(1.5, r.factor(1), 1e-9);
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
		assertEquals(300_000 * 1.28 * 305 / 300, r.main("M7", MAGE), 1); // noch gar nichts gemessen: übliche Boni
		assertEquals(0, r.main("E", MAGE));
		for (int i = 0; i < 3; i++) r.addRun(block("M5", HEALER, 84_000, 21_000), 1, i);
		assertEquals(360_000, r.main("M7", MAGE), 1);
		assertEquals(90_000, r.off("M7"), 1);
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
		for (int i = 0; i < 6; i++) run(r, 350_000, 1, i);
		for (int i = 6; i < 9; i++) run(r, 525_000, 1, i);
		r.addRun(block("M6", HEALER, 150_000, 37_500), 1, 9);
		assertEquals(1.5, r.factor(1), 1e-6);
		assertEquals(100_000, r.main("M6", HEALER), 1); // ohne den Bonus gespeichert
		r.addRun(block("F5", HEALER, 4_500, 1_125), 1, 10); // dort ist nie ein Vergleich möglich
		assertEquals(1.5, r.factor(1), 1e-6);
		assertEquals(3_000, r.main("F5", HEALER), 1);
		// auf M6 gibt es nur Event-Werte: auch dort wird das Ende erkannt
		r.addRun(block("M6", HEALER, 150_000, 37_500), 1, 11);
		assertEquals(1.5, r.factor(1), 1e-6);
		r.addRun(block("M6", HEALER, 100_000, 25_000), 1, 12);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(100_000, r.main("M6", HEALER), 1);
		assertEquals(350_000, r.main("M7", HEALER), 1);
	}
}
