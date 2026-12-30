package dev.dungeonprofit;

import com.google.gson.Gson;
import dev.dungeonprofit.core.Defaults;
import dev.dungeonprofit.core.log.*;
import dev.dungeonprofit.core.run.Records;
import dev.dungeonprofit.core.run.Run;
import dev.dungeonprofit.core.run.Stats;
import org.junit.jupiter.api.Test;

import java.util.*;

import static dev.dungeonprofit.ReportTest.*;
import static org.junit.jupiter.api.Assertions.*;

/** Drop-Wand: Run-Nummer, Reroll, „vor N Runs“, Schnitt und Zählung. */
class WallTest {
	static final double HANDLE = 409e6;
	static final long HOUR = 60 * MIN;

	/** Geschaffte Runs auf dem Floor, alle fünf Minuten einer, der erste bei {@code first}. */
	static Stats runs(String floor, long first, int n) {
		Stats s = new Stats();
		for (int i = 0; i < n; i++) s.runLog.add(run(first + i * 5 * MIN, floor, 4 * MIN, 305, "S+", true));
		return s;
	}

	/** Truhe eine Minute nach dem Run Nummer {@code i} (ab 0). */
	static ChestEntry after(Stats s, int i, String item, double coins) {
		RunEntry r = s.runLog.get(i);
		ChestEntry e = chest(r.at + MIN, r.floor, 1, item, 1, coins);
		s.chestLog.add(e);
		return e;
	}

	/** Gesamtzahlen wie bei Hypixel, ohne Blick ins Menü */
	static Records totals(Map<String, Integer> totals) {
		Records r = new Records();
		r.completions.putAll(totals);
		return r;
	}

	static Wall wall(Stats s, Map<String, Integer> totals) {
		return new Wall(List.of(s), totals(totals), "", null, 0);
	}

	static Wall.Count count(Wall w, String name) {
		return w.counts.stream().filter(c -> c.item().name().equals(name)).findFirst().orElse(null);
	}

	/** Nummer des Runs laut Hypixel-Gesamtzahl, Drop, Reroll und wie lange es her ist. */
	@Test
	void entryHasRunDropAndReroll() {
		Stats s = runs("M7", 0, 10);
		after(s, 2, "Implosion", 179e6);
		after(s, 7, "Necron's Handle", HANDLE).rerolled = true;
		after(s, 8, "Recombobulator 3000", 10e6);
		Wall w = wall(s, Map.of("M7", 1337));
		assertEquals(List.of("Necron's Handle 1335 true 3", "Implosion 1330 false 8"), w.entries.stream()
				.map(x -> x.drop().name + " " + x.number() + " " + x.chest().rerolled + " " + x.ago()).toList());
		assertEquals(10, w.runs);
		assertTrue(w.uncounted.isEmpty());
	}

	/** Fall des Nutzers (29.12.2026): Drop in Run 1138, danach 1139 bis 1142. Das ist „vor 5 Runs“, der Run des Drops zählt mit wie in der Liste bei Croesus. */
	@Test
	void theRunOfTheDropCounts() {
		Stats s = runs("M7", 0, 10);
		after(s, 5, "Fifth Master Star", 105e6);
		Wall w = wall(s, Map.of("M7", 1142));
		assertEquals(1138, w.entries.getFirst().number());
		assertEquals(5, w.entries.getFirst().ago());
		assertEquals(5, count(w, "Fifth Master Star").ago());
		after(s, 9, "Implosion", 179e6);
		assertEquals(1, count(wall(s, Map.of("M7", 1142)), "Implosion").ago()); // gerade eben
	}

	/** Ohne die Zahl von Hypixel zählt die Nummer ab dem ersten mitgeschriebenen Run, das Fenster sagt es dazu. */
	@Test
	void withoutTotalItCountsLoggedRuns() {
		Stats s = runs("M7", 0, 10);
		after(s, 2, "Implosion", 179e6);
		Wall w = wall(s, Map.of());
		assertEquals(3, w.entries.getFirst().number());
		assertEquals(Set.of("M7"), w.uncounted);
	}

	/** Neue Runs kennen ihre Nummer; Runs ohne Mod dazwischen verschieben ältere Drops nicht. */
	@Test
	void ownNumberBeatsCountingBack() {
		Stats s = runs("M7", 0, 6);
		s.runLog.get(3).no = 1000;
		s.runLog.get(4).no = 1051; // dazwischen 50 Runs ohne Mod
		s.runLog.get(5).no = 1052;
		for (int i : new int[]{1, 3, 5}) after(s, i, "Shadow Warp", 170e6);
		assertEquals(List.of(1052, 1000, 998), wall(s, Map.of("M7", 1052)).entries.stream().map(Wall.Entry::number).toList());
		assertEquals(List.of(1, 53, 55), wall(s, Map.of("M7", 1052)).entries.stream().map(Wall.Entry::ago).toList()); // die 50 liegen dazwischen
		// Gesamtzahl verloren (records.json gelöscht): die bekannten Nummern bleiben
		Wall other = wall(s, Map.of());
		assertEquals(List.of(1052, 1000, 998), other.entries.stream().map(Wall.Entry::number).toList());
		assertTrue(other.uncounted.isEmpty());
		// mit /dgp runs auf eine kleinere Zahl berichtigt
		assertEquals(List.of(500, 498, 496), wall(s, Map.of("M7", 500)).entries.stream().map(Wall.Entry::number).toList());
	}

	/** Jedes SkyBlock-Profil hat seine eigene Zählung, im Protokoll stehen sie durcheinander. */
	@Test
	void eachProfileHasItsOwnNumbers() {
		Stats s = runs("M7", 0, 6); // 0 und 1 von vor 0.5.0
		for (int i = 2; i < 6; i++) {
			s.runLog.get(i).profile = i < 4 ? "Kiwi" : "Lime";
			s.runLog.get(i).no = i < 4 ? 47 + i : 1332 + i;
		}
		for (int i : new int[]{1, 3, 5}) after(s, i, "Shadow Warp", 170e6);
		assertEquals(List.of(1337, 50, 1335), numbers(s, Map.of("M7", 1337), "Lime"));
		assertEquals(List.of(1337, 50, 48), numbers(s, Map.of("M7", 50), "Kiwi")); // alte ohne Angabe zählen zum aktuellen
		// drittes Profil ohne Gesamtzahl: nur seine eigenen sind gezählt
		assertEquals(List.of(1337, 50, 2), numbers(s, Map.of(), "Mango"));
		assertEquals(Set.of("M7"), new Wall(List.of(s), totals(Map.of()), "Mango", null, 0).uncounted);
	}

	/** Auf einem anderen Profil nie bei Mort nachgesehen: keine Nummer, und der Hinweis hülfe hier nicht. */
	@Test
	void otherProfileWithoutTotalHasNoNumber() {
		Stats s = runs("M7", 0, 4);
		s.runLog.get(1).profile = s.runLog.get(2).profile = "Kiwi";
		for (int i : new int[]{0, 2, 3}) after(s, i, "Shadow Warp", 170e6);
		assertEquals(List.of(1337, 0, 1336), numbers(s, Map.of("M7", 1337), "Lime"));
		Wall w = new Wall(List.of(s), totals(Map.of("M7", 1337)), "Lime", null, 0);
		assertTrue(w.uncounted.isEmpty());
		assertEquals(List.of(1, 2, 4), w.entries.stream().map(Wall.Entry::ago).toList()); // „vor N Runs“ zählt alle
		// dort selbst: ab dem ersten mitgeschriebenen gezählt, mit Hinweis
		s.runLog.get(0).profile = s.runLog.get(3).profile = "Lime";
		assertEquals(List.of(0, 2, 0), numbers(s, Map.of(), "Kiwi"));
		assertEquals(Set.of("M7"), new Wall(List.of(s), totals(Map.of()), "Kiwi", null, 0).uncounted);
	}

	static List<Integer> numbers(Stats s, Map<String, Integer> totals, String profile) {
		return numbers(s, totals(totals), profile);
	}

	static List<Integer> numbers(Stats s, Records r, String profile) {
		return new Wall(List.of(s), r, profile, null, 0).entries.stream().map(Wall.Entry::number).toList();
	}

	/** {@code n} Runs mit der Mod, alle fünf Minuten einer: jeder bekommt gleich seine Nummer. @return Ende des letzten */
	static long play(Records rec, Stats s, long first, int n) {
		s.log = true;
		for (int i = 0; i < n; i++) {
			Run r = new Run();
			r.floor = "M7";
			r.completed = true;
			r.millis = 4 * MIN;
			r.endedAt = first + i * 5 * MIN;
			rec.add(r);
			s.add(r);
		}
		return first + (n - 1) * 5 * MIN;
	}

	/** Fall des Nutzers (29.12.2026): angezeigt 1287, laut ihm Run 1289. Zwei Runs hat die Mod nicht enden sehen, bei Mort steht 1291. */
	@Test
	void missedRunsMoveTheNewestDrops() {
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 1133, 0);
		long evening = play(rec, s, 10 * MIN, 9); // 1134 bis 1142
		long last = play(rec, s, evening + 10 * HOUR, 147); // bis 1289
		after(s, 4, "Fifth Master Star", 105e6);
		after(s, 153, "Fifth Master Star", 105e6);
		assertEquals(List.of(1287, 1138), numbers(s, rec, ""));
		// erst am nächsten Tag bei Mort: die neuen rücken auf, die von vor der Nacht bleiben
		assertTrue(rec.read("M7", 1291, last + 15 * HOUR));
		assertEquals(List.of(1289, 1138), numbers(s, rec, ""));
		assertEquals(3, new Wall(List.of(s), rec, "", null, 0).entries.getFirst().ago());
		// der nächste Run zählt von dort weiter, auch nach einem Neustart
		play(rec, s, last + 16 * HOUR, 1);
		after(s, 156, "Implosion", 179e6);
		var gson = new Gson();
		Records loaded = Defaults.fill(gson.fromJson(gson.toJson(rec).replace("\"readings\":[", "\"readings\":[null,{},"), Records.class));
		assertEquals(List.of(1292, 1289, 1138), numbers(s, loaded, ""));
	}

	/** Dateien aus 0.5.0 kennen keinen Blick ins Menü: gesucht wird ab dem ersten Run mit Nummer. */
	@Test
	void missedRunsWithoutEarlierLook() {
		Records rec = new Records();
		Stats s = new Stats();
		play(rec, s, 0, 3);
		rec.completions.put("M7", 1000);
		long last = play(rec, s, 100 * HOUR, 4); // 1001 bis 1004, davor die längste Pause
		for (int i : new int[]{1, 3, 4, 6}) after(s, i, "Shadow Warp", 170e6);
		last = play(rec, s, last + 9 * HOUR, 2); // 1005 und 1006
		after(s, 8, "Implosion", 179e6);
		rec.read("M7", 1007, last + HOUR);
		assertEquals(List.of(1007, 1004, 1002, 1001, 999), numbers(s, rec, ""));
		// nur ein Run mit Nummer
		Stats one = new Stats();
		rec = new Records();
		play(rec, one, 0, 3);
		rec.completions.put("M7", 1000);
		play(rec, one, 100 * HOUR, 1);
		after(one, 3, "Implosion", 179e6);
		after(one, 2, "Implosion", 179e6);
		rec.read("M7", 1003, 200 * HOUR);
		assertEquals(List.of(1003, 1000), numbers(one, rec, "")); // Hypixels 1000 galt für den davor
	}

	/** Runs von vor dem ersten Blick haben keine eigene Nummer, stehen durch ihn aber fest. */
	@Test
	void firstLookSettlesTheRunsBefore() {
		Records rec = new Records();
		Stats s = new Stats();
		long last = play(rec, s, 0, 3);
		for (int i : new int[]{0, 2}) after(s, i, "Implosion", 179e6);
		rec.read("M7", 4, last + MIN); // vertippt
		rec.read("M7", 1000, last + 2 * MIN);
		assertEquals(List.of("1000 1", "998 3"), ages(s, rec));
		rec.read("M7", 1001, last + 3 * HOUR); // einer ohne Mod
		assertEquals(List.of("1000 2", "998 4"), ages(s, rec));
		last = play(rec, s, last + 12 * HOUR, 2); // 1002 und 1003, davor fehlt einer
		after(s, 3, "Shadow Warp", 170e6);
		rec.read("M7", 1004, last + MIN);
		assertEquals(List.of("1003 2", "1000 5", "998 7"), ages(s, rec));
		// solange das Profil unbekannt ist, bekommt ein Run keine Nummer: er ist trotzdem der neueste
		play(new Records(), s, last + HOUR, 1);
		after(s, 5, "Wither Shield", 173e6);
		assertEquals(1004, numbers(s, rec, "").getFirst());
	}

	/** 0.5.0 übernahm Hypixels Zahl, ohne sich den Blick zu merken: Es bleibt nur der Sprung zwischen Nummern und Gesamtzahl. */
	@Test
	void looksIn050LeftOnlyAJump() {
		Records rec = new Records();
		Stats s = new Stats();
		rec.completions.put("M7", 1133);
		long evening = play(rec, s, 10 * MIN, 9); // 1134 bis 1142
		long last = play(rec, s, evening + 10 * HOUR, 147); // bis 1289
		after(s, 4, "Fifth Master Star", 105e6);
		after(s, 153, "Fifth Master Star", 105e6);
		assertEquals(List.of("1287 3", "1138 152"), ages(s, rec));
		rec.completions.put("M7", 1291); // Mort mit 0.5.0
		assertEquals(List.of("1289 3", "1138 154"), ages(s, rec));
		// der erste Blick mit dieser Version bestätigt die Zahl nur
		assertFalse(rec.read("M7", 1291, last + HOUR));
		assertEquals(List.of("1289 3", "1138 154"), ages(s, rec));

		// mit 0.5.0 nach dem Blick noch gespielt
		rec.readings.clear();
		last = play(rec, s, last + 2 * HOUR, 2); // 1292 und 1293
		assertEquals(List.of("1289 5", "1138 156"), ages(s, rec));
		assertTrue(rec.read("M7", 1294, last + HOUR)); // und seitdem fehlt wieder einer
		assertEquals(List.of("1289 6", "1138 157"), ages(s, rec));

		// viele auf einmal liefen ohne Mod: die alten Nummern stimmen
		rec.readings.clear();
		rec.completions.put("M7", 1343);
		assertEquals(List.of("1289 55", "1138 206"), ages(s, rec));
	}

	/** Alte Session im Fenster gelöscht: Die Runs gab es trotzdem, Nummern und Abstand der übrigen bleiben. */
	@Test
	void deletedSessionChangesNoNumber() {
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 100, 0);
		long last = play(rec, s, 10 * MIN, 4); // 101 bis 104
		last = play(rec, s, last + 9 * HOUR, 3); // 105 bis 107
		last = play(rec, s, last + 20 * HOUR, 3); // 108 bis 110
		play(rec, s, last + 2 * HOUR, 2); // 111 und 112
		for (int i : new int[]{2, 5, 9, 10}) after(s, i, "Implosion", 179e6);
		List<String> before = ages(s, rec);
		assertEquals(List.of("111 2", "110 3", "106 7", "103 10"), before);
		s.runLog.subList(7, 9).clear(); // 108 und 109
		assertEquals(before, ages(s, rec));
	}

	/** „Vor N Runs“ passt zur Nummer: Auch Runs, die hier fehlen, liegen dazwischen. */
	@Test
	void missedRunsCountInTheAge() {
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 900, 0);
		long last = play(rec, s, 10 * MIN, 10); // 901 bis 910
		after(s, 7, "Implosion", 179e6);
		after(s, 9, "Shadow Warp", 170e6);
		rec.read("M7", 960, last + 20 * HOUR);
		assertEquals(List.of("910 51", "908 53"), ages(s, rec));
		play(rec, s, last + 21 * HOUR, 3); // 961 bis 963
		assertEquals(List.of("910 54", "908 56"), ages(s, rec));
		Wall w = new Wall(List.of(s), rec, "", null, 0);
		assertEquals(54, count(w, "Shadow Warp").ago());
		assertEquals(13, w.runs); // gezählt und im Schnitt nur, was die Mod gesehen hat
		assertEquals(13, count(w, "Shadow Warp").every());
	}

	/** Handle auf zwei Floors: Fehlende Runs zählen nur, wenn sie sicher nach dem Drop lagen. */
	@Test
	void missedRunsOfTheOtherFloor() {
		Stats m7 = runs("M7", 100 * MIN, 3), before = runs("F7", 0, 1), later = runs("F7", 200 * MIN, 1);
		for (int i = 0; i < 3; i++) m7.runLog.get(i).no = 101 + i;
		before.runLog.getFirst().no = 50;
		later.runLog.getFirst().no = 61; // die zehn dazwischen: vor oder nach dem Handle?
		after(m7, 0, "Necron's Handle", HANDLE);
		Records rec = totals(Map.of("M7", 103, "F7", 61));
		rec.readings.add(new Gson().fromJson("{floor:F7,at:1,total:49}", Records.Reading.class));
		assertEquals(4, new Wall(List.of(m7, before, later), rec, "", null, 0).entries.getFirst().ago());
		rec.completions.put("F7", 71); // zehn nach dem letzten F7
		assertEquals(14, new Wall(List.of(m7, before, later), rec, "", null, 0).entries.getFirst().ago());
		assertEquals(3, new Wall(List.of(m7, before, later), rec, "", "M7", 0).entries.getFirst().ago());
	}

	/** „Nummer vor N Runs“ je Drop */
	static List<String> ages(Stats s, Records r) {
		return new Wall(List.of(s), r, "", null, 0).entries.stream().map(x -> x.number() + " " + x.ago()).toList();
	}

	/** Viele fehlende Runs erklärt kein Absturz: Die liefen ohne Mod, vielleicht auch erst zuletzt. */
	@Test
	void manyMissedRunsWereWithoutTheMod() {
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 900, 0);
		long last = play(rec, s, 10 * MIN, 10); // 901 bis 910
		after(s, 9, "Implosion", 179e6);
		rec.read("M7", 960, last + 20 * HOUR);
		assertEquals(List.of(910), numbers(s, rec, ""));
		last = play(rec, s, last + 21 * HOUR, 10); // 961 bis 970
		last = play(rec, s, last + 30 * HOUR, 10); // 971 bis 980
		after(s, 19, "Implosion", 179e6);
		after(s, 20, "Implosion", 179e6);
		// gleich danach nachgesehen: die 50 liegen in der langen Pause davor
		rec.read("M7", 1030, last + MIN);
		assertEquals(List.of(1021, 970, 910), numbers(s, rec, ""));
	}

	/** Stimmt die Zahl bei Mort, stehen alle Runs davor fest: Was später fehlt, fehlt danach. */
	@Test
	void everyLookSettlesTheRunsBefore() {
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 100, 0);
		long last = play(rec, s, 10 * MIN, 5); // 101 bis 105
		last = play(rec, s, last + 12 * HOUR, 5); // 106 bis 110
		assertFalse(rec.read("M7", 110, last + MIN));
		assertEquals(1, rec.readings.size());
		last = play(rec, s, last + 5 * MIN, 3); // 111 bis 113
		last = play(rec, s, last + 12 * MIN, 2); // 114 und 115, davor abgestürzt
		for (int i : new int[]{0, 9, 12, 13, 14}) after(s, i, "Shadow Warp", 170e6);
		assertTrue(rec.read("M7", 116, last + MIN));
		assertEquals(List.of(116, 115, 113, 110, 101), numbers(s, rec, ""));
		last = play(rec, s, last + 5 * MIN, 2); // 117 und 118
		last = play(rec, s, last + 30 * MIN, 2); // 119 und 120
		for (int i = 15; i < 19; i++) after(s, i, "Implosion", 179e6);
		rec.read("M7", 121, last + MIN);
		assertEquals(List.of(121, 120, 118, 117, 116, 115, 113, 110, 101), numbers(s, rec, ""));
		// passt die Zahl, wird nur der letzte Blick behalten
		for (int i = 122; i < 130; i++) {
			last = play(rec, s, last + 5 * MIN, 1);
			assertFalse(rec.read("M7", i, last + MIN));
			assertEquals(4, rec.readings.size());
		}
	}

	/** Elf Runs mit einer Nacht dazwischen, Drops in 92, 97 und 102, dann nacheinander diese Zahlen bei Mort. */
	static List<String> after(long wait, int... totals) {
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 90, 0);
		long last = play(rec, s, 10 * MIN, 6); // 91 bis 96
		last = play(rec, s, last + 9 * HOUR, 6); // 97 bis 102
		for (int i : new int[]{1, 6, 11}) after(s, i, "Implosion", 179e6);
		for (int n : totals) rec.read("M7", n, last += wait);
		return ages(s, rec);
	}

	/** Ohne Run dazwischen gilt die letzte Zahl: vertippt oder gleich berichtigt. */
	@Test
	void correctedTotalReplacesTheWrongOne() {
		List<String> right = List.of("104 1", "99 6", "92 13");
		assertEquals(right, after(10 * HOUR, 104));
		assertEquals(right, after(10 * HOUR, 104, 104));
		assertEquals(right, after(10 * HOUR, 10_400, 104));
		assertEquals(right, after(10 * HOUR, 4, 104));
		assertEquals(right, after(MIN, 103, 104));
	}

	/** Was Hypixel gezeigt hat, stimmt. Kommt ohne Run hier später einer dazu, lief er danach ohne Mod, und kein Drop rückt auf. */
	@Test
	void runBetweenTwoLooksMovesNoDrop() {
		assertEquals(List.of("102 2", "97 7", "92 12"), after(10 * HOUR, 102, 103));
		assertEquals(List.of("103 2", "98 7", "92 13"), after(10 * HOUR, 103, 104));
	}

	/** Zehn fehlen fünf Minuten nach dem letzten Run: Sie liefen in der Nacht davor. Daran ändert der nächste Blick am Tag darauf nichts. */
	@Test
	void laterLookMovesNoDrop() {
		List<String> night = List.of("112 1", "107 6", "92 21");
		assertEquals(night, after(5 * MIN, 112));
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 90, 0);
		long last = play(rec, s, play(rec, s, 10 * MIN, 6) + 9 * HOUR, 6);
		for (int i : new int[]{1, 6, 11}) after(s, i, "Implosion", 179e6);
		rec.read("M7", 112, last + 5 * MIN);
		for (int day = 1; day < 4; day++) {
			assertFalse(rec.read("M7", 112, last + day * 24 * HOUR));
			assertEquals(night, ages(s, rec));
			assertEquals(3, rec.readings.size());
		}
	}

	/** Eine kleinere Zahl gilt auch: mehr als Hypixel zeigt, können es nicht sein. Zeigt das Menü nur einen alten Stand, heilt es der nächste Blick. */
	@Test
	void lowerTotalPullsDownUntilTheNextLook() {
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 100, 0);
		long last = play(rec, s, 10 * MIN, 5); // 101 bis 105
		for (int i : new int[]{1, 4}) after(s, i, "Implosion", 179e6);
		assertTrue(rec.read("M7", 104, last + MIN));
		assertEquals(List.of(104, 101), numbers(s, rec, ""));
		last = play(rec, s, last + 5 * MIN, 1);
		after(s, 5, "Implosion", 179e6);
		assertEquals(List.of(105, 104, 101), numbers(s, rec, ""));
		rec.read("M7", 106, last + MIN);
		assertEquals(List.of(106, 105, 102), numbers(s, rec, ""));
	}

	/** Die Korrektur gilt nur für diesen Floor und nur für Runs auf dem Profil, dessen Zahl es ist. */
	@Test
	void missedRunsBelongToOneFloorAndProfile() {
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 100, 0);
		play(rec, s, 10 * MIN, 3); // 101 bis 103
		Stats kiwi = runs("M7", 12 * MIN, 1), f7 = runs("F7", 13 * MIN, 1);
		kiwi.runLog.getFirst().profile = "Kiwi";
		kiwi.runLog.getFirst().no = 50;
		f7.runLog.getFirst().no = 700;
		after(kiwi, 0, "Implosion", 179e6);
		after(f7, 0, "Shadow Warp", 170e6);
		after(s, 0, "Wither Shield", 173e6);
		rec.completions.put("F7", 700);
		rec.read("M7", 105, HOUR);
		Wall w = new Wall(List.of(f7, kiwi, s), rec, "Lime", null, 0);
		assertEquals(List.of("Shadow Warp 700", "Implosion 50", "Wither Shield 103"), w.entries.stream().map(x -> x.drop().name + " " + x.number()).toList());
	}

	/** Mehr mitgeschriebene Runs als Gesamtzahl: lieber keine Nummer als eine falsche. */
	@Test
	void numbersNeverGoBelowOne() {
		Stats s = runs("M7", 0, 10);
		after(s, 1, "Implosion", 179e6);
		assertEquals(0, wall(s, Map.of("M7", 4)).entries.getFirst().number());
	}

	/** Bei Croesus angeklickt: der Run steht fest. Weiß die Mod ihn nicht (Truhen von vor 0.5.0), gilt der letzte vor dem Kauf. */
	@Test
	void chestBelongsToItsRun() {
		Stats s = runs("M7", 0, 20);
		ChestEntry old = after(s, 19, "Wither Shield", 173e6), guess = after(s, 19, "Implosion", 179e6);
		old.run = s.runLog.get(4).at;
		Wall w = wall(s, Map.of("M7", 100));
		assertEquals(List.of("Implosion 100 false 1", "Wither Shield 85 true 16"), w.entries.stream()
				.map(x -> x.drop().name + " " + x.number() + " " + x.exact() + " " + x.ago()).toList()); // nach Runs sortiert, nicht nach dem Kauf
		assertSame(s.runLog.get(4), w.entries.getLast().run());
		assertSame(guess, w.entries.getFirst().chest());
		// der Run selbst steht nicht im Protokoll: der letzte davor
		s.runLog.remove(4);
		Wall.Entry x = wall(s, Map.of("M7", 100)).entries.getLast();
		assertFalse(x.exact());
		assertSame(s.runLog.get(3), x.run());
	}

	@Test
	void chestWithoutAnyRun() {
		Stats s = new Stats();
		s.chestLog.add(chest(5, "M7", 1, "Implosion", 1, 179e6));
		s.chestLog.add(chest(6, null, 1, "Shadow Warp", 1, 170e6));
		Wall w = wall(s, Map.of("M7", 100));
		assertEquals(2, w.entries.size());
		for (Wall.Entry x : w.entries) {
			assertNull(x.run());
			assertEquals(0, x.number());
			assertEquals(1, x.ago());
		}
	}

	/** Truhe aus einem Run von vor der Mod, erst jetzt bei Croesus geöffnet: nicht der neueste Drop, sondern der älteste. */
	@Test
	void chestOfARunBeforeTheMod() {
		Stats s = runs("M7", HOUR, 10);
		after(s, 2, "Implosion", 179e6);
		after(s, 9, "Implosion", 179e6).run = MIN;
		Wall w = wall(s, Map.of("M7", 100));
		assertEquals(List.of("93 8", "0 11"), w.entries.stream().map(x -> x.number() + " " + x.ago()).toList());
		assertNull(w.entries.getLast().run());
		assertEquals(8, count(w, "Implosion").ago());
	}

	/** „5 Handle, 3 Implosion …“, „letztes vor N Runs“ und Runs je Stück. */
	@Test
	void counts() {
		Stats s = runs("M7", 0, 40);
		after(s, 5, "Necron's Handle", HANDLE);
		after(s, 17, "Shiny Necron's Handle", 2 * HANDLE);
		after(s, 20, "Wither Shield", 173e6).drops.getFirst().amount = 2; // Archfiend-Helm: verdoppelt
		Wall w = wall(s, Map.of());
		Wall.Count h = count(w, "Necron's Handle"), shield = count(w, "Wither Shield"), implosion = count(w, "Implosion");
		assertEquals(2, h.count());
		assertEquals(1, h.shiny());
		assertEquals(23, h.ago());
		assertEquals(40, h.runs());
		assertEquals(20, h.every());
		assertEquals(3 * HANDLE, h.coins(), 1);
		assertEquals(2, shield.count());
		assertEquals(20, shield.every());
		assertEquals(0, implosion.count());
		assertEquals(-1, implosion.ago());
		assertEquals(-1, implosion.every());
		// Reihenfolge wie gewünscht: Handle, Scrolls, Claymore, Stern, Dye
		assertEquals(List.of("Necron's Handle", "Implosion", "Wither Shield", "Shadow Warp", "Dark Claymore", "Fifth Master Star", "Necron Dye"),
				w.counts.stream().map(c -> c.item().name()).limit(7).toList());
		assertNull(count(w, "Livid Dye")); // gibt es nur auf M5
		assertTrue(w.entries.get(1).shiny());
		assertFalse(w.entries.get(2).shiny());
	}

	/** Gezählt werden nur Runs, in denen es den Drop gibt: Handle auf F7 und M7, Fifth Master Star nur auf M7. */
	@Test
	void onlyFloorsWithTheDropCount() {
		Stats m7 = runs("M7", 0, 10), f7 = runs("F7", 1000 * MIN, 5), m5 = runs("M5", 2000 * MIN, 30);
		after(m7, 8, "Necron's Handle", HANDLE);
		after(m7, 8, "Fifth Master Star", 105e6);
		after(m5, 28, "Livid Dye", 43e6);
		List<Stats> all = List.of(m5, f7, m7);
		Wall w = new Wall(all, totals(Map.of()), "", null, 0);
		assertEquals(7, count(w, "Necron's Handle").ago());
		assertEquals(15, count(w, "Necron's Handle").runs());
		assertEquals(2, count(w, "Fifth Master Star").ago());
		assertEquals(2, count(w, "Livid Dye").ago());
		assertEquals(30, count(w, "Livid Dye").runs());
		assertNull(count(w, "First Master Star")); // nie auf M3 gewesen
		Wall only = new Wall(all, totals(Map.of()), "", "M7", 0);
		assertEquals(2, count(only, "Necron's Handle").ago());
		assertEquals(10, only.runs);
		assertEquals(2, only.entries.size());
		assertEquals(Set.of("M7"), only.uncounted);
	}

	/** Oben angeklickte Drops zusammen (Wunsch des Nutzers, 30.12.2026): Anzahl, Runs, zuletzt und Wert gelten für die Auswahl. */
	@Test
	void sumOfTheChosenDrops() {
		Stats m7 = runs("M7", 0, 10), f7 = runs("F7", 1000 * MIN, 5), f1 = runs("F1", 2000 * MIN, 3);
		after(m7, 2, "Shiny Necron's Handle", 2 * HANDLE);
		after(m7, 6, "Fifth Master Star", 105e6);
		after(m7, 8, "Implosion", 179e6).drops.getFirst().amount = 2;
		after(f7, 1, "Necron's Handle", HANDLE);
		Wall w = new Wall(List.of(f1, f7, m7), totals(Map.of()), "", null, 0);
		// nichts gewählt = alles, dann zählt jeder mitgeschriebene Run, auch auf F1 ohne seltene Drops
		Wall.Count all = w.sum(Set.of());
		assertEquals("null 5 1 18 4 4", line(all));
		assertEquals(3 * HANDLE + 284e6, all.coins(), 1);
		assertEquals("Necron's Handle 2 1 15 4 8", line(w.sum(Set.of("Necron's Handle"))));
		assertEquals(count(w, "Necron's Handle"), w.sum(Set.of("Necron's Handle")));
		// zwei zusammen: der neuere bestimmt „zuletzt“, gezählt wird auf allen Floors mit einem davon
		assertEquals("null 3 1 15 4 5", line(w.sum(Set.of("Necron's Handle", "Fifth Master Star"))));
		assertEquals("null 1 0 10 4 10", line(w.sum(Set.of("Fifth Master Star", "Necron Dye")))); // beide nur auf M7
		assertEquals("Necron Dye 0 0 10 -1 -1", line(w.sum(Set.of("Necron Dye"))));
		assertEquals("null 0 0 15 -1 -1", line(w.sum(Set.of("Necron Dye", "Shadow Warp"))));
		// ein fehlender Preis gilt für die ganze Summe
		assertTrue(all.priced());
		m7.chestLog.getFirst().drops.getFirst().unpriced = true;
		w = new Wall(List.of(f1, f7, m7), totals(Map.of()), "", null, 0);
		assertFalse(w.sum(Set.of()).priced());
		assertTrue(w.sum(Set.of("Implosion", "Fifth Master Star")).priced());
	}

	/** „Zuletzt“ kennt auch bei mehreren Drops den von vor dem Zeitraum. */
	@Test
	void sumKeepsTheAgeFromBeforeTheRange() {
		Stats s = runs("M7", 0, 20);
		after(s, 3, "Necron's Handle", HANDLE);
		after(s, 5, "Implosion", 179e6);
		Wall w = new Wall(List.of(s), totals(Map.of()), "", null, s.runLog.get(10).at);
		assertEquals("null 0 0 10 15 -1", line(w.sum(Set.of("Necron's Handle", "Implosion"))));
		assertEquals("null 0 0 10 15 -1", line(w.sum(Set.of())));
	}

	/** Name, Anzahl, davon Shiny, Runs, zuletzt, Runs je Stück */
	static String line(Wall.Count c) {
		return (c.item() == null ? null : c.item().name()) + " " + c.count() + " " + c.shiny() + " " + c.runs() + " " + c.ago() + " " + c.every();
	}

	/** Nummer des laufenden Stands je Floor: „vor N Runs“ ist immer dieser Stand minus die Nummer des Drops plus eins. */
	@Test
	void newestNumberOfEachFloor() {
		Stats m7 = runs("M7", 0, 10), f7 = runs("F7", 1000 * MIN, 5);
		after(m7, 5, "Fifth Master Star", 105e6);
		Wall w = new Wall(List.of(f7, m7), totals(Map.of("M7", 1142)), "", null, 0);
		assertEquals(Map.of("M7", 1142, "F7", 5), w.latest);
		assertEquals(List.of("F7", "M7"), List.copyOf(w.latest.keySet())); // F7 zuletzt gespielt
		assertEquals(w.latest.get("M7") - w.entries.getFirst().number() + 1, w.entries.getFirst().ago());
		assertEquals(Map.of("M7", 1142), new Wall(List.of(f7, m7), totals(Map.of("M7", 1142)), "", "M7", 0).latest);
		// nach dem letzten mitgeschriebenen Run fehlen welche: Hypixels Zahl gilt
		Records rec = new Records();
		Stats s = new Stats();
		rec.read("M7", 900, 0);
		long last = play(rec, s, 10 * MIN, 10);
		after(s, 9, "Implosion", 179e6);
		rec.read("M7", 960, last + 20 * HOUR);
		w = new Wall(List.of(s), rec, "", null, 0);
		assertEquals(960, w.latest.get("M7"));
		assertEquals("910 51", ages(s, rec).getFirst());
		// es zählt das aktuelle Profil, nicht das des neuesten Runs
		s.runLog.getFirst().profile = "Lime";
		s.runLog.getLast().profile = "Kiwi";
		assertEquals(Map.of("M7", 960), new Wall(List.of(s), rec, "Lime", null, 0).latest);
		for (RunEntry r : s.runLog) r.profile = "Kiwi";
		assertEquals(Map.of(), new Wall(List.of(s), rec, "Lime", null, 0).latest);
	}

	/** Ein paar Runs auf einem anderen Floor füllen die Reihe nicht mit „×0“; was dort gefallen ist, steht trotzdem da. */
	@Test
	void emptyDropsOnlyOfTheUsualFloors() {
		Stats m7 = runs("M7", 0, 40), m5 = runs("M5", 1000 * MIN, 3), f6 = runs("F6", 2000 * MIN, 4);
		after(m5, 1, "Livid Dye", 43e6);
		Wall w = new Wall(List.of(f6, m5, m7), totals(Map.of()), "", null, 0);
		assertNull(count(w, "Third Master Star")); // 3 von 40 Runs
		assertEquals(1, count(w, "Livid Dye").count());
		assertNotNull(count(w, "Giant's Sword")); // 4 von 40, also ein Zehntel
		assertNotNull(count(w, "Necron Dye"));
		// auf dem Floor selbst alles
		assertNotNull(count(new Wall(List.of(f6, m5, m7), totals(Map.of()), "", "M5", 0), "Third Master Star"));
	}

	/** Zeitraum: Drops, Zahl und Schnitt daraus, „vor N Runs“ und die Nummern bleiben wahr. */
	@Test
	void rangeKeepsNumbersAndAge() {
		Stats s = runs("M7", 0, 20);
		after(s, 3, "Necron's Handle", HANDLE);
		after(s, 15, "Implosion", 179e6);
		Wall w = new Wall(List.of(s), totals(Map.of("M7", 1337)), "", null, s.runLog.get(10).at);
		assertEquals(1, w.entries.size());
		assertEquals(1333, w.entries.getFirst().number());
		assertEquals(10, w.runs);
		Wall.Count h = count(w, "Necron's Handle");
		assertEquals(0, h.count());
		assertEquals(10, h.runs());
		assertEquals(17, h.ago());
		// genau auf der Kante gehört dazu; ein unbekannter Drop davor bekommt keine leere Zeile
		after(s, 1, "Wither Relic", 80e6);
		w = new Wall(List.of(s), totals(Map.of()), "", null, s.chestLog.get(1).at);
		assertEquals(1, w.entries.size());
		assertNull(count(w, "Wither Relic"));
	}

	/** Neue, hier unbekannte Drops fehlen nicht, wenn sie teuer genug sind; Essence im Stapel zählt nie. */
	@Test
	void unknownDropsNeedAPrice() {
		Stats s = runs("M7", 0, 3);
		after(s, 0, "Wither Relic", 80e6).drops.getFirst().color = 0xFF55FFFF;
		after(s, 1, "Recombobulator 3000", 10e6);
		after(s, 2, "Wither Essence", 90e6).drops.getFirst().amount = 40_000;
		Wall w = wall(s, Map.of());
		assertEquals(1, w.entries.size());
		assertEquals(0xFF55FFFF, w.entries.getFirst().item().color());
		assertEquals(1, count(w, "Wither Relic").count());
		assertEquals(3, count(w, "Wither Relic").every());
	}

	/** Alle unbekannten haben dasselbe Bild, da hilft nur ein Kürzel. Bücher heißen wie im Inventar. */
	@Test
	void unknownDropsGetATag() {
		Stats s = runs("M7", 0, 3);
		after(s, 0, "Enchanted Book (Fatal Tempo V)", 900e6);
		after(s, 1, "Judgement Core", 250e6);
		Wall w = wall(s, Map.of());
		assertEquals(List.of("Judgement Core", "Fatal Tempo V"), w.entries.stream().map(e -> e.item().label()).toList());
		assertEquals(List.of("JC", "FTV"), w.entries.stream().map(e -> e.item().tag()).toList());
	}

	/** Wunsch des Nutzers (29.12.2026): der Tier-5-Skull gehört nicht auf die Wand, auch wenn er teurer wird. */
	@Test
	void masterSkullStaysOffTheWall() {
		Stats s = runs("M7", 0, 3);
		after(s, 0, "Master Skull - Tier 5", 31e6);
		after(s, 1, "Master Skull - Tier 5", 60e6);
		Wall w = wall(s, Map.of());
		assertTrue(w.entries.isEmpty());
		assertNull(count(w, "Master Skull - Tier 5"));
	}

	/** Handle ohne bekannten Preis ist trotzdem einer; er ist dann nicht „0“ wert. */
	@Test
	void knownDropsNeedNoPrice() {
		Stats s = runs("M7", 0, 3);
		s.chestLog.add(chest(6 * MIN, "M7", 1, "Necron's Handle", 1, null));
		after(s, 2, "Implosion", 179e6);
		Wall w = wall(s, Map.of());
		assertEquals(2, w.entries.size());
		assertFalse(count(w, "Necron's Handle").priced());
		assertTrue(count(w, "Implosion").priced());
		after(s, 2, "Necron's Handle", HANDLE);
		assertFalse(count(wall(s, Map.of()), "Necron's Handle").priced()); // einer von zweien
	}

	/** Gescheiterte Runs zählen bei Hypixel nicht und hier auch nicht. */
	@Test
	void failedRunsDoNotCount() {
		Stats s = runs("M7", 0, 5);
		after(s, 1, "Implosion", 179e6);
		s.runLog.get(3).ok = false;
		Wall w = wall(s, Map.of("M7", 50));
		assertEquals(3, w.entries.getFirst().ago());
		assertEquals(48, w.entries.getFirst().number());
		assertEquals(4, w.runs);
	}

	/** Vom Archfiend-Helm gelöscht (Anzahl 0): steht nicht an der Wand. */
	@Test
	void deletedDropIsNoDrop() {
		Stats s = runs("M7", 0, 3);
		after(s, 1, "Necron's Handle", 0).drops.getFirst().amount = 0;
		Wall w = wall(s, Map.of());
		assertTrue(w.entries.isEmpty());
		assertEquals(-1, count(w, "Necron's Handle").ago());
	}

	/** Truhe von einem Floor, auf dem es noch keinen mitgeschriebenen Run gibt: gezählt, aber ohne „1 in 0“. */
	@Test
	void dropWithoutRunsHasNoAverage() {
		Stats s = runs("M7", 0, 3);
		s.runLog.get(1).floor = null; // Floor nie gesehen: stört nicht
		s.chestLog.add(chest(100 * MIN, "M5", 1, "Livid Dye", 1, 43e6));
		Wall w = wall(s, Map.of());
		assertEquals(2, w.runs);
		assertEquals(1, count(w, "Livid Dye").count());
		assertEquals(0, count(w, "Livid Dye").runs());
		assertEquals(-1, count(w, "Livid Dye").every());
	}

	/** Der Schnitt ist gerundet und nie „1 in 0“. */
	@Test
	void averageIsRounded() {
		Stats s = runs("M7", 0, 11);
		for (int i = 0; i < 4; i++) after(s, i, "Shadow Warp", 170e6);
		for (int i = 0; i < 30; i++) after(s, 5, "Implosion", 179e6);
		Wall w = wall(s, Map.of());
		assertEquals(3, count(w, "Shadow Warp").every());
		assertEquals(1, count(w, "Implosion").every());
	}

	/** Der Hinweis nennt die Floors mit Drops und den zuletzt gespielten, auch ohne Drop. */
	@Test
	void hintNeedsNoDrop() {
		Stats f7 = runs("F7", 0, 3), m7 = runs("M7", 100 * MIN, 3);
		assertEquals(Set.of("M7"), new Wall(List.of(m7, f7), totals(Map.of()), "", null, 0).uncounted);
		after(f7, 1, "Implosion", 179e6);
		assertEquals(List.of("M7", "F7"), List.copyOf(new Wall(List.of(m7, f7), totals(Map.of()), "", null, 0).uncounted));
		assertEquals(Set.of("F7"), new Wall(List.of(m7, f7), totals(Map.of("M7", 9)), "", null, 0).uncounted);
		assertTrue(new Wall(List.of(), totals(Map.of()), "", null, 0).uncounted.isEmpty());
	}

	/** Neueste Runs ohne Nummer (Profil gewechselt): sie zählen von der letzten bekannten weiter. */
	@Test
	void runsAfterTheLastKnownNumber() {
		Stats s = runs("M7", 0, 5);
		s.runLog.get(2).no = 100;
		after(s, 4, "Implosion", 179e6);
		after(s, 1, "Shadow Warp", 170e6);
		assertEquals(List.of(102, 99), wall(s, Map.of()).entries.stream().map(Wall.Entry::number).toList());
	}

	/** Vermuteter Run: „vor N Runs“ zählt ab diesem Run, also auch einen F7 zwischen ihm und dem Kauf. */
	@Test
	void guessedRunCountsFromTheRun() {
		Stats m7 = runs("M7", 0, 3), f7 = runs("F7", 20 * MIN, 1);
		m7.chestLog.add(chest(30 * MIN, "M7", 1, "Necron's Handle", 1, HANDLE));
		Wall.Entry x = new Wall(List.of(f7, m7), totals(Map.of()), "", null, 0).entries.getFirst();
		assertFalse(x.exact());
		assertEquals(2, x.ago());
	}

	/** Jeder Name hat Platz und passt zu dem, was wirklich in den Truhen steht. */
	@Test
	void itemListIsConsistent() throws Exception {
		Set<String> known = new HashSet<>();
		for (RngItem i : RngItem.KNOWN) {
			assertTrue(known.add(i.name()), i.name());
			assertFalse(i.floors().isEmpty(), i.name());
			for (String f : i.floors()) assertTrue(f.matches("[FM][1-7]"), f);
			assertTrue(i.label().length() <= 16, i.label());
			assertTrue(i.tag().length() <= 3, i.tag());
			assertEquals(0xFF, i.color() >>> 24);
			// auf einem Floor hat jeder Drop seine eigene Farbe
			for (RngItem o : RngItem.KNOWN) if (o != i && !Collections.disjoint(o.floors(), i.floors())) assertNotEquals(o.color(), i.color(), i.name());
		}
		assertEquals(Map.of("Implosion", "IM", "Wither Shield", "WS", "Shadow Warp", "SW"), RngItem.KNOWN.stream().filter(i -> i.floors().contains("F7") && !i.tag().isEmpty())
				.collect(java.util.stream.Collectors.toMap(RngItem::name, RngItem::tag))); // Kürzel vom Nutzer
		Set<String> real = new HashSet<>();
		try (var in = Objects.requireNonNull(getClass().getResourceAsStream("/drops.tsv"))) {
			for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) real.add(line.split("\t")[0]);
		}
		for (RngItem i : RngItem.KNOWN) assertTrue(real.contains(i.name()), i.name() + " steht nicht in der Namensliste");
	}
}
