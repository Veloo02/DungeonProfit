package dev.dungeonprofit;

import dev.dungeonprofit.core.ScoreAlert;
import dev.dungeonprofit.core.Tracker;
import dev.dungeonprofit.core.chest.Valuer;
import dev.dungeonprofit.core.event.Mayor;
import dev.dungeonprofit.core.price.Quote;
import dev.dungeonprofit.core.run.DungeonMap;
import dev.dungeonprofit.core.run.RunLines;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.dungeonprofit.MapCanvas.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Meldung kurz vor S+, wie der Nutzer sie am 30.12.2026 bestellt hat: 285, wenn ein Puzzle fehlt, 290, wenn Trap oder Gelb fehlt, 295, wenn
 * nur noch Secrets fehlen. Hypixel ist hier nachgebaut: Die Tab-Liste kommt jede Sekunde neu, die Zahl in der Sidebar alle zehn.
 */
class ScoreAlertTest {
	static final String WATCHER = "[BOSS] The Watcher: You have proven yourself. You may pass.";

	Tracker t;
	long now = 1_797_943_200_000L;
	int ticks, server;

	/** Stand des Runs. {@code rooms} = geschaffte Felder ohne Blood, {@code bonus} = Mimic, Prince, Bats */
	String floor;
	int total, rooms, crypts, deaths, bonus;
	/** gefundene und für volle Punkte nötige Secrets in Prozent */
	double secrets, needed = 100;
	boolean blood;
	List<String> puzzles;
	MapCanvas map;
	/** was die Tab-Liste und die Sidebar gerade zeigen */
	List<String> tab;
	int number;
	final List<String> shown = new ArrayList<>();

	@BeforeEach
	void setUp() {
		t = new Tracker(null, null, null, null, null, new Valuer(k -> Quote.NONE));
		run("M7", 36);
	}

	/** Neuer Run auf {@code f}, noch nichts geschafft. */
	void run(String f, int fields) {
		floor = f;
		total = fields;
		rooms = crypts = deaths = bonus = number = ticks = 0;
		secrets = 0;
		blood = false;
		puzzles = new ArrayList<>(List.of("???: [✦]", "???: [✦]", "???: [✦]"));
		map = big().room(2, 0, ENTRANCE);
		tab = List.of();
		shown.clear();
		server++;
		t.onWorldChange(now);
		pass(1);
		chat(RunLines.START);
	}

	void chat(String l) {
		t.onChat(l, l, now);
	}

	int completed() {
		return rooms + (blood ? 1 : 0);
	}

	/** Zahl hinter „Cleared“, so wie Hypixel sie vor dem Boss rechnet (docs/SCORE.md) */
	int sidebar() {
		int c = completed(), open = (int) puzzles.stream().filter(p -> !p.contains("✔")).count();
		return (int) Math.round(100.0 * c / total) + 60 * c / total + Math.max(0, 80 * c / total - 10 * open - Math.max(0, 2 * deaths - 1))
				+ (int) (40 * Math.min(1, secrets / needed) + 1e-9) + Math.min(5, crypts) + bonus;
	}

	/** So reicht es der MenuReader zweimal pro Sekunde herein. */
	void read(List<String> tab, String cleared, DungeonMap map) {
		List<String> sidebar = List.of("12/30/26 m" + server + "AB", "⏣ The Catacombs (" + floor + ")", "Time Elapsed: 01m 02s", cleared);
		t.onSidebar(sidebar, true, now);
		t.score.update(sidebar, tab, map, t.mayor(now).bonusScore(), now);
	}

	/** {@code seconds} Sekunden vergehen, gelesen wird zweimal pro Sekunde. */
	void pass(double seconds) {
		for (int i = 0; i < seconds * 20; i++, ticks++) {
			now += 50;
			if (ticks % 20 == 0) {
				tab = new ArrayList<>(List.of("Team Deaths: " + deaths, "Secrets Found: 41", "Crypts: " + crypts, "Opened Rooms: 34", "Completed Rooms: " + completed(),
						String.format(Locale.ROOT, "Secrets Found: %.1f%%", secrets), "Time: 01m 02s", "Puzzles: (" + puzzles.size() + ")"));
				tab.addAll(puzzles);
			}
			if (ticks % 200 == 199) number = sidebar();
			t.tick(now);
			if (ticks % 10 != 5) continue;
			read(tab, "Cleared: " + Math.round(100.0 * completed() / total) + "% (" + number + ")", map == null ? null : DungeonMap.read(map.colors));
			ScoreAlert.Alert a = t.score.shown(now);
			String s = a == null ? null : a.score() + ": " + a.text();
			if (s != null && (shown.isEmpty() || !shown.getLast().equals(s))) shown.add(s);
		}
	}

	/** Alle Puzzles gelöst bis auf {@code open} */
	void solved(String... open) {
		puzzles = new ArrayList<>(List.of("Quiz: [✔]", "Water Board: [✔] (Anna)", "Three Weirdos: [✔] (Ben)"));
		for (int i = 0; i < open.length; i++) puzzles.set(i, open[i]);
	}

	/** Fast fertiger Run mit 5 Krypten: was noch fehlt, stellen die Tests ein. */
	void almost(int fields, double percent) {
		rooms = fields;
		secrets = percent;
		crypts = 5;
		solved();
		map = big().room(2, 0, ENTRANCE).room(0, 0, BLOOD).room(4, 4, TRAP).mark(4, 4, WHITE).room(5, 1, YELLOW).mark(5, 1, GREEN);
	}

	/** „295 wenn nur noch secrets fehlen“ */
	@Test
	void onlySecretsLeft() {
		almost(34, 72.5);
		pass(30);
		assertEquals(294, t.score.score());
		assertEquals(List.of(), shown);
		secrets = 75;
		pass(2);
		assertEquals(295, t.score.score());
		assertEquals(List.of("295: Only secrets left"), shown);
	}

	/** „290 wenn trap/yellow fehlt“ */
	@Test
	void trapOrYellowLeft() {
		almost(33, 74);
		map.room(4, 4, TRAP);
		pass(30);
		assertEquals(289, t.score.score());
		assertEquals(List.of(), shown);
		secrets = 75;
		pass(2);
		assertEquals(List.of("290: Trap left"), shown);

		run("M7", 36);
		almost(33, 75);
		map.room(5, 1, YELLOW);
		pass(30);
		assertEquals(List.of("290: Yellow left"), shown);

		run("M7", 36);
		almost(32, 90);
		map.room(5, 1, YELLOW).room(4, 4, TRAP);
		pass(30);
		assertEquals(List.of("290: Trap + Yellow left"), shown);
	}

	/** „285 wenn ein puzzle fehlt“ */
	@Test
	void puzzleLeft() {
		almost(33, 87);
		solved("Ice Fill: [✦]");
		pass(30);
		assertEquals(284, t.score.score());
		assertEquals(List.of(), shown);
		secrets = 87.5;
		pass(2);
		assertEquals(List.of("285: Ice Fill left"), shown);
	}

	/** Fehlt danach etwas anderes, kommt die nächste Meldung; jede höchstens einmal je Run. */
	@Test
	void oneAfterTheOther() {
		almost(32, 90);
		bonus = 3;
		solved("Quiz: [✦]");
		map.room(4, 4, TRAP);
		pass(30);
		assertEquals(285, t.score.score());
		assertEquals(List.of("285: Quiz + Trap left"), shown);
		assertNull(t.score.shown(now));
		solved();
		rooms++;
		pass(30);
		assertEquals(299, t.score.score());
		assertEquals(List.of("285: Quiz + Trap left", "290: Trap left"), shown);

		run("M7", 36);
		almost(33, 75);
		map.room(4, 4, TRAP);
		pass(30);
		map.mark(4, 4, GREEN);
		rooms++;
		pass(30);
		assertEquals(295, t.score.score());
		assertEquals(List.of("290: Trap left", "295: Only secrets left"), shown);
		secrets = 85;
		pass(60);
		assertEquals(2, shown.size());
	}

	@Test
	void shownForThreeSeconds() {
		almost(34, 75);
		for (int i = 0; i < 10 && t.score.shown(now) == null; i++) pass(0.5);
		long at = t.score.shown(now).at();
		assertNotNull(t.score.shown(at + 2_999));
		assertNull(t.score.shown(at + 3_000));
		// im Boss oder draußen ist die Meldung sofort weg
		chat("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
		assertNull(t.score.shown(at));

		run("M7", 36);
		almost(34, 75);
		for (int i = 0; i < 10 && t.score.shown(now) == null; i++) pass(0.5);
		assertNotNull(t.score.shown(now));
		t.onWorldChange(now);
		assertNull(t.score.shown(now));
	}

	/** Ein Tod gleich nach einer neuen Zahl in der Sidebar sieht kurz aus wie zwei Punkte Bonus. */
	@Test
	void deathRightAfterTheSidebar() {
		for (int offset = 0; offset < 40; offset++) {
			run("M7", 36);
			almost(34, 60);
			deaths = 1;
			pass(25);
			assertEquals(288, t.score.score());
			while (ticks % 200 != 0) pass(0.05); // gerade kam eine neue Zahl
			pass(offset / 20.0);
			deaths = 2;
			pass(4);
			assertEquals(286, t.score.score(), "Tick " + offset);
		}
	}

	/** Ab 300 ist es S+: NoammAddons meldet das selbst, bestellt waren nur die drei. */
	@Test
	void nothingAtThreeHundred() {
		almost(33, 85);
		solved("Quiz: [✦]");
		pass(20);
		assertEquals(List.of(), shown);
		solved();
		rooms++;
		secrets = 100;
		pass(20);
		assertEquals(305, t.score.score());
		assertEquals(List.of(), shown);
	}

	/** Im Boss, vor dem Start und nach dem Run bleibt es still. */
	@Test
	void onlyWhileTheRoomsAreRunning() {
		almost(34, 60);
		pass(20);
		chat("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
		secrets = 80;
		pass(20);
		assertEquals(List.of(), shown);
		chat("Team Score: 297 (S)");
		chat("☠ Defeated Maxor, Storm, Goldor, Necron, and Wither King in 04m 40s");
		pass(20);
		assertEquals(List.of(), shown);

		t.onWorldChange(now);
		almost(34, 80); // neuer Dungeon, aber Mort hat die Karte noch nicht gegeben
		pass(20);
		assertEquals(List.of(), shown);
	}

	/** Nach dem ersten Run meldet auch der zweite wieder. */
	@Test
	void everyRunAgain() {
		almost(34, 75);
		pass(20);
		assertEquals(1, shown.size());
		run("M7", 36);
		pass(20);
		assertEquals(List.of(), shown);
		almost(34, 75);
		pass(20);
		assertEquals(List.of("295: Only secrets left"), shown);
	}

	/** Verbindung kurz weg, derselbe Run: nichts kommt doppelt, nichts geht verloren. */
	@Test
	void reconnect() {
		almost(34, 75);
		bonus = 2;
		pass(20);
		assertEquals(List.of("295: Only secrets left"), shown);
		t.onWorldChange(now);
		pass(20);
		assertEquals(297, t.score.score());
		assertEquals(1, shown.size());
	}

	/** Noch nicht betretene Puzzles stehen als „???“ da, gescheiterte mit ✖. */
	@Test
	void namesOfPuzzles() {
		almost(33, 90);
		solved("???: [✦]");
		pass(30);
		assertEquals(List.of("285: Puzzle left"), shown);

		run("M7", 36);
		almost(33, 90);
		solved("Higher Or Lower: [✖] (Cem)");
		pass(30);
		assertEquals(List.of("285: Higher Or Lower failed"), shown);

		run("M7", 36);
		t.setMayor(new Mayor("Paul", List.of(new Mayor.Perk("EZPZ", ""))), Long.MAX_VALUE);
		almost(30, 100);
		solved("Boulder: [✖]", "???: [✦]", "Quiz: [✦]");
		bonus = 5;
		map.room(4, 4, TRAP);
		pass(30);
		assertEquals(274, t.score.score());
		assertEquals(List.of(), shown);
		puzzles.set(0, "Boulder: [✔]");
		rooms++;
		pass(5);
		assertEquals(List.of("285: Quiz + Puzzle + Trap left"), shown);
	}

	/** Steht noch ein normaler Raum aus, ist es weder Puzzle noch Trap noch Gelb: 295, aber ehrlich beschriftet. */
	@Test
	void otherRoomsLeft() {
		almost(33, 90);
		pass(30);
		assertEquals(List.of("295: 1 room left"), shown);
		run("M7", 36);
		almost(31, 100);
		bonus = 5;
		pass(30);
		assertEquals(List.of("295: Rooms left"), shown);
	}

	/** Trap noch gar nicht entdeckt: er fehlt trotzdem. Sind alle Felder zu sehen und keins ist Trap, gibt es keinen. */
	@Test
	void hiddenTrap() {
		almost(33, 80);
		map = big().room(2, 0, ENTRANCE).room(5, 1, YELLOW).mark(5, 1, GREEN).closed(4, 4);
		pass(30);
		assertEquals(List.of("290: Trap left"), shown);

		run("M7", 36);
		almost(33, 88);
		map = big();
		for (int i = 0; i < 36; i++) map.room(i % 6, i / 6, i == 2 ? ENTRANCE : i == 9 ? YELLOW : NORMAL);
		map.mark(3, 1, WHITE);
		pass(30);
		assertEquals(List.of("295: 1 room left"), shown);
	}

	/** Trap gibt es erst ab Floor 3. */
	@Test
	void smallFloors() {
		run("F2", 25);
		needed = 40;
		almost(22, 40);
		map = new MapCanvas(18, 11, 11).room(2, 0, ENTRANCE).room(1, 1, YELLOW).mark(1, 1, WHITE);
		pass(30);
		// 40 % der Secrets reichen in F2, 24 von 25 Feldern: 100 + 57 + 96 + 40 + 5
		assertEquals(298, t.score.score());
		assertEquals(List.of("295: 1 room left"), shown);

		run("F4", 30);
		needed = 60;
		almost(27, 55);
		map = new MapCanvas(16, 5, 16).room(2, 0, ENTRANCE).room(1, 1, YELLOW).mark(1, 1, WHITE).room(4, 4, TRAP);
		pass(30);
		assertEquals(List.of("290: Trap left"), shown);
	}

	/** Ohne lesbare Karte bleibt die Tab-Liste: Puzzles stimmen, sonst heißt es nur, wie viel noch fehlt. */
	@Test
	void withoutTheMap() {
		almost(33, 90);
		map = null;
		solved("Tic Tac Toe: [✦]");
		pass(30);
		assertEquals(List.of("285: Tic Tac Toe left"), shown);
		run("M7", 36);
		almost(33, 90);
		map = null;
		pass(30);
		assertEquals(List.of("295: 1 room left"), shown);
		run("M7", 36);
		almost(34, 80);
		map = null;
		pass(30);
		assertEquals(List.of("295: Only secrets left"), shown);
	}

	/** Die Karte ist bis zu einer Sekunde schneller als die Tab-Liste: dazwischen darf nichts Falsches stehen. */
	@Test
	void mapAheadOfTheTabList() {
		for (int offset = 0; offset < 20; offset++) {
			run("M7", 36);
			almost(33, 90);
			map.room(4, 4, TRAP);
			pass(20);
			assertEquals(List.of("290: Trap left"), shown);
			pass(offset / 20.0);
			map.mark(4, 4, GREEN);
			rooms++;
			pass(10);
			assertEquals(List.of("290: Trap left"), shown, "Tick " + offset);
			assertEquals(301, t.score.score());
		}
	}

	/** Umgekehrt steht Blood manchmal zuerst in der Tab-Liste: bis die Karte nachkommt, ist der Score zu hoch. */
	@Test
	void tabListAheadOfTheMap() {
		for (int lag = 1; lag <= 10; lag++) {
			run("M7", 36);
			almost(33, 80);
			solved("Quiz: [✦]");
			pass(20);
			assertEquals(282, t.score.score());
			blood = true;
			while (ticks % 20 != 0) pass(0.05);
			pass(lag / 20.0);
			map.mark(0, 0, GREEN);
			pass(10);
			assertEquals(282, t.score.score());
			assertEquals(List.of(), shown, lag + " Ticks");
		}
	}

	/** Blood zählt wie bei den Karten der anderen Mods schon vorher mit; am Ende darf er nicht doppelt zählen. */
	@Test
	void bloodCountsBeforeItIsDone() {
		almost(34, 74);
		pass(20);
		assertEquals(294, t.score.score());
		chat(WATCHER);
		pass(5.5);
		assertEquals(294, t.score.score());
		blood = true;
		map.mark(0, 0, GREEN);
		pass(20);
		assertEquals(294, t.score.score());

		// ohne Karte weiß man es nur vom Watcher
		run("M7", 36);
		almost(33, 80);
		map = null;
		pass(5);
		chat(WATCHER);
		pass(5.5);
		assertEquals(292, t.score.score());
		blood = true;
		pass(20);
		assertEquals(292, t.score.score());
		assertEquals(List.of(), shown);
	}

	/** Mimic, Prince und Bats der anderen stehen nirgends, stecken aber in der Zahl der Sidebar. */
	@Test
	void bonusFromTheSidebar() {
		almost(34, 60);
		pass(15);
		assertEquals(289, t.score.score());
		bonus = 2; // Mimic
		pass(15);
		assertEquals(291, t.score.score());
		bonus = 5;
		pass(15);
		assertEquals(294, t.score.score());
		// ein Tod dazwischen ändert daran nichts
		deaths = 1;
		pass(15);
		assertEquals(293, t.score.score());
		deaths = 2;
		pass(15);
		assertEquals(291, t.score.score());
	}

	/** Was man selbst holt, steht sofort im Chat und zählt dann nicht noch einmal. */
	@Test
	void ownBonusFromTheChat() {
		almost(34, 60);
		pass(15);
		chat("A Bat has been slain. +1 Bonus Score");
		chat("A Prince falls. +1 Bonus Score");
		bonus = 2;
		pass(1);
		assertEquals(291, t.score.score());
		pass(20);
		assertEquals(291, t.score.score());
	}

	/** Paul gibt 10 dazu, ob Hypixel sie schon in der Sidebar zeigt oder nicht. */
	@Test
	void paul() {
		t.setMayor(new Mayor("Paul", List.of(new Mayor.Perk("EZPZ", ""))), Long.MAX_VALUE);
		almost(34, 40);
		pass(25);
		assertEquals(291, t.score.score());
		run("M7", 36);
		almost(34, 40);
		bonus = 10;
		pass(25);
		assertEquals(291, t.score.score());

		// in den zwei Sekunden bis zum Auswerten kommt immer etwas dazu: gelernt werden nur 8 von 10, doppelt zählen dürfen sie trotzdem nicht
		run("M7", 36);
		almost(34, 40);
		bonus = 10;
		for (int i = 0; i < 20; i++, secrets += 2.5) pass(1);
		assertEquals(307, t.score.score());
	}

	/** Über dem Zeitlimit sinkt der Score; in M7 sind es 14 Minuten. */
	@Test
	void timeLimit() {
		almost(34, 60);
		pass(14 * 60 - 5);
		assertEquals(289, t.score.score());
		pass(5 + 14 * 60 / 10); // 10 % darüber
		assertEquals(284, t.score.score());
	}

	/** Fehlt etwas in der Tab-Liste, wird nichts geraten. */
	@Test
	void incompleteTabList() {
		List<String> all = List.of("Crypts: 5", "Completed Rooms: 34", "Secrets Found: 80.0%", "Puzzles: (2)", "Quiz: [✔]", "Water Board: [✔]");
		for (int skip = 0; skip < all.size(); skip++) {
			run("M7", 36);
			List<String> part = new ArrayList<>(all);
			part.remove(skip);
			boolean seen = false;
			for (int i = 0; i < 60; i++) {
				t.tick(now += 500);
				read(part, "Cleared: 94% (262)", null);
				seen |= t.score.shown(now) != null;
			}
			assertEquals(skip == 0, seen, "ohne " + all.get(skip)); // die Krypten stecken auch in der Zahl der Sidebar
		}
	}
}
