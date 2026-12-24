package dev.dungeonprofit;

import dev.dungeonprofit.core.rtca.*;
import org.junit.jupiter.api.Test;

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

	static void run(XpRates r, double main, double known, long at) {
		List<dev.dungeonprofit.core.run.RunLines.Xp> l = new ArrayList<>();
		for (DungeonClass c : DungeonClass.values()) l.add(new dev.dungeonprofit.core.run.RunLines.Xp(c, c == HEALER ? main : main / 4, c != HEALER));
		r.addRun("M7", l, true, known, at);
	}

	@Test
	void mainAndTeamBonus() {
		XpRates r = new XpRates();
		r.addRun("M7", List.of(new dev.dungeonprofit.core.run.RunLines.Xp(ARCHER, 95_000.5, true)), true, 1, 0);
		assertEquals(380_002, r.main("M7", ARCHER), 0.01);
		assertEquals(95_000.5, r.off("M7", ARCHER), 0.01);
		assertEquals(380_002, r.main("M7", HEALER), 0.01); // unbekannte Klasse → Mittel der bekannten
		assertFalse(r.measured("M6"));
		assertEquals(380_002 / 3.0, r.main("M6", HEALER), 0.01); // Tabellenwert × eigene Boni aus M7
		// eigener Perk wirkt nur auf selbst gespielt: beide Werte bleiben getrennt
		r.addRun("M7", List.of(new dev.dungeonprofit.core.run.RunLines.Xp(ARCHER, 390_000, false)), true, 1, 1);
		assertEquals(390_000, r.main("M7", ARCHER), 0.01);
		assertEquals(95_000.5, r.off("M7", ARCHER), 0.01);
	}

	/** Event läuft schon beim allerersten Run (Nutzer, 23.12.2026: 620k als Healer, 155k Team Bonus): mehr als 300k × 1,40 gibt es ohne Event nicht. */
	@Test
	void eventAlreadyRunningAtFirstRun() {
		XpRates r = new XpRates();
		run(r, 620_000, 1, 0);
		assertEquals(620_000 / 1.5, r.main("M7", HEALER), 1);
		assertEquals(155_000 / 1.5, r.off("M7", MAGE), 1);
		assertEquals(1.5, r.factor(1), 0.01); // sofort, nicht erst beim zweiten
		assertTrue(r.rough("M7"));
		for (int i = 1; i < 30; i++) run(r, 620_000, 1, i);
		assertEquals(620_000 / 1.5, r.main("M7", HEALER), 1);
		run(r, 408_000, 1, 30); // Event vorbei: ab jetzt zählt der echte Wert
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(408_000, r.main("M7", HEALER), 1);
		assertFalse(r.rough("M7"));
	}

	/** Alle Boni voll (+40 %) ist noch kein Event. */
	@Test
	void fullBoostsAreNoEvent() {
		XpRates r = new XpRates();
		for (int i = 0; i < 3; i++) run(r, 420_000, 1, i);
		assertEquals(420_000, r.main("M7", HEALER), 1);
		assertEquals(1, r.factor(1), 1e-9);
		assertFalse(r.rough("M7"));
	}

	/** Bis 0.3.7 stand ein Event vom ersten Run als Normalwert in xprates.json. */
	@Test
	void oldFileWithEventRunsAsNormal() {
		XpRates r = new XpRates();
		r.sPlusFloors.add("M7");
		for (DungeonClass c : DungeonClass.values()) {
			List<XpRates.Sample> l = new ArrayList<>();
			for (int i = 0; i < 10; i++) {
				XpRates.Sample s = new XpRates.Sample();
				s.xp = c == HEALER ? 620_000 : 155_000;
				s.at = i;
				l.add(s);
			}
			r.samples.put("M7/" + c.name() + (c == HEALER ? "" : "/T"), l);
		}
		r.repair();
		assertEquals(620_000 / 1.5, r.main("M7", HEALER), 1);
		assertEquals(155_000 / 1.5, r.off("M7", MAGE), 1);
		run(r, 620_000, 1, 20);
		assertEquals(1.5, r.factor(1), 0.01);
		run(r, 410_000, 1, 21);
		assertEquals(410_000, r.main("M7", HEALER), 1);
	}

	/** Bonus angesagt: der Normalwert ist genau, auch ohne einen Run ohne Event. */
	@Test
	void announcedFactorIsExact() {
		XpRates r = new XpRates();
		for (int i = 0; i < 3; i++) run(r, 408_000 * 1.5, 1.5, i);
		assertEquals(408_000, r.main("M7", HEALER), 1);
		assertEquals(1.5, r.factor(1.5), 1e-9);
		assertFalse(r.rough("M7"));
		// weniger Boni als „voll“: ohne die Ansage läge die Schätzung daneben
		XpRates low = new XpRates();
		run(low, 330_000 * 1.5, 1.5, 0);
		assertEquals(330_000, low.main("M7", HEALER), 1);
	}

	@Test
	void derpyKnownFactor() {
		XpRates r = new XpRates();
		for (int i = 0; i < 5; i++) run(r, 350_000, 1, i);
		assertEquals(1.5, r.factor(1.5), 1e-9); // hochgerechnet
		run(r, 490_000, 1.5, 6);
		run(r, 490_000, 1.5, 7);
		assertEquals(1.4, r.factor(1.5), 1e-6); // gemessen schlägt Annahme
		assertEquals(350_000, r.main("M7", HEALER), 1);
		assertEquals(1, r.factor(1), 1e-9); // Amtszeit vorbei
		run(r, 350_000, 1, 8);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(350_000, r.main("M7", HEALER), 1);
	}

	@Test
	void startedDuringDerpy() {
		XpRates r = new XpRates();
		run(r, 525_000, 1.5, 0);
		run(r, 525_000, 1.5, 1);
		assertEquals(350_000, r.main("M7", HEALER), 1);
		assertEquals(1.5, r.factor(1.5), 1e-9);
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

	/** Event vorbei, während eine andere Klasse gespielt wird: alte Klassen dürfen nicht erhöht bleiben. */
	@Test
	void eventEndIsGlobal() {
		XpRates r = new XpRates();
		for (int i = 0; i < 4; i++) run(r, 350_000, 1, i);
		for (int i = 4; i < 8; i++) run(r, 525_000, 1, i);
		r.addRun("M7", List.of(new dev.dungeonprofit.core.run.RunLines.Xp(TANK, 87_500, true)), true, 1, 9);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(350_000, r.main("M7", HEALER), 1);
	}

	@Test
	void permanentUpgradeBecomesNormal() {
		XpRates r = new XpRates();
		for (int i = 0; i < 6; i++) run(r, 350_000, 1, i);
		for (int i = 1; i < 12; i++) run(r, 385_000, 1, i * 86_400_000L);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(385_000, r.main("M7", HEALER), 1);
	}

	@Test
	void nonSplusOnlyUntilFirstSplus() {
		XpRates r = new XpRates();
		var x = List.of(new dev.dungeonprofit.core.run.RunLines.Xp(HEALER, 200_000, false));
		r.addRun("M7", x, false, 1, 0);
		assertEquals(200_000, r.main("M7", HEALER), 1);
		run(r, 350_000, 1, 1);
		r.addRun("M7", x, false, 1, 2);
		assertEquals(350_000, r.main("M7", HEALER), 1);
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
		assertEquals(300_000, r.main("M7", DungeonClass.MAGE), 1);
		for (int i = 0; i < 3; i++) r.addRun("M5", java.util.List.of(new dev.dungeonprofit.core.run.RunLines.Xp(DungeonClass.HEALER, 84_000, false),
				new dev.dungeonprofit.core.run.RunLines.Xp(DungeonClass.TANK, 21_000, true)), true, 1, i);
		assertEquals(360_000, r.main("M7", DungeonClass.MAGE), 1);
		assertEquals(90_000, r.off("M7", DungeonClass.MAGE), 1);
		assertFalse(r.measured("M7"));
		r.addRun("M7", java.util.List.of(new dev.dungeonprofit.core.run.RunLines.Xp(DungeonClass.HEALER, 350_000, false)), true, 1, 9);
		assertEquals(350_000, r.main("M7", DungeonClass.MAGE), 1); // sobald gemessen, zählt nur noch das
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
		var m6 = List.of(new dev.dungeonprofit.core.run.RunLines.Xp(HEALER, 150_000, false));
		r.addRun("M6", m6, true, 1, 9);
		assertEquals(1.5, r.factor(1), 1e-6);
		assertEquals(100_000, r.main("M6", HEALER), 1); // ohne den Bonus gespeichert
		// auf M6 gibt es nur Event-Werte: auch dort wird das Ende erkannt
		r.addRun("M6", m6, true, 1, 10);
		assertEquals(1.5, r.factor(1), 1e-6);
		r.addRun("M6", List.of(new dev.dungeonprofit.core.run.RunLines.Xp(HEALER, 100_000, false)), true, 1, 11);
		assertEquals(1, r.factor(1), 1e-9);
		assertEquals(100_000, r.main("M6", HEALER), 1);
		assertEquals(350_000, r.main("M7", HEALER), 1);
	}
}
