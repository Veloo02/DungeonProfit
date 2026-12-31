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
 * nur noch Secrets fehlen. Hypixel ist hier nachgebaut: Die Tab-Liste kommt jede Sekunde neu, „Cleared“ und die Zahl dahinter alle zehn.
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
	int number, cleared;
	/** jede Meldung einmal, so wie sie auftauchte */
	final List<String> shown = new ArrayList<>();
	long last;

	@BeforeEach
	void setUp() {
		t = new Tracker(null, null, null, null, null, new Valuer(k -> Quote.NONE));
		t.score.me = "Dora";
		run("M7", 36);
	}

	/** Neuer Run auf {@code f}, noch nichts geschafft. */
	void run(String f, int fields) {
		floor = f;
		total = fields;
		rooms = crypts = deaths = bonus = number = cleared = ticks = 0;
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

	/** So reicht es der MenuReader fünfmal pro Sekunde herein. */
	void read(List<String> tab, String cleared, DungeonMap map) {
		List<String> sidebar = List.of("12/30/26 m" + server + "AB", "⏣ The Catacombs (" + floor + ")", "Time Elapsed: 01m 02s", cleared);
		t.onSidebar(sidebar, true, now);
		t.score.update(sidebar, tab, map, t.mayor(now).bonusScore(), now);
	}

	/** {@code seconds} Sekunden vergehen, gelesen wird fünfmal pro Sekunde. */
	void pass(double seconds) {
		for (int i = 0; i < seconds * 20; i++, ticks++) {
			now += 50;
			if (ticks % 20 == 0) {
				tab = new ArrayList<>(List.of("Team Deaths: " + deaths, "Secrets Found: 41", "Crypts: " + crypts, "Opened Rooms: 34", "Completed Rooms: " + completed(),
						String.format(Locale.ROOT, "Secrets Found: %.1f%%", secrets), "Time: " + ticks / 20 + "s", "Puzzles: (" + puzzles.size() + ")"));
				tab.addAll(puzzles);
			}
			if (ticks % 200 == 199) {
				number = sidebar();
				cleared = (int) Math.round(100.0 * completed() / total);
			}
			t.tick(now);
			if (ticks % 4 != 1) continue;
			read(tab, "Cleared: " + cleared + "% (" + number + ")", map == null ? null : DungeonMap.read(map.colors));
			ScoreAlert.Alert a = t.score.shown(now);
			if (a == null || a.at() == last) continue;
			last = a.at();
			shown.add(a.score() + ": " + a.text());
		}
	}

	/** Wartet, bis die Tab-Liste im nächsten Tick neu kommt. */
	void beforeTab() {
		while (ticks % 20 != 0) pass(0.05);
	}

	/** Wartet auf die erste Meldung. */
	ScoreAlert.Alert first() {
		while (shown.isEmpty()) pass(0.05);
		return t.score.shown(now);
	}

	/** Wartet, bis gerade eine neue Zahl in der Sidebar steht. */
	void newNumber() {
		do pass(0.05); while (ticks % 200 != 0);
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
		assertEquals(List.of("292: Trap + Yellow left"), shown);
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
		assertEquals(List.of("285: Quiz + Trap left", "299: Trap left"), shown);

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

	/** Solange die Meldung steht, läuft die Zahl mit, und bei 300 ist sie weg: Sonst stünde hier noch 295, wenn die Mod daneben schon 300 zeigt. */
	@Test
	void numberRunsAlong() {
		almost(34, 75);
		long at = first().at();
		secrets = 82.5;
		pass(1.2);
		assertEquals(new ScoreAlert.Alert(298, 295, "Only secrets left", at), t.score.shown(now));
		secrets = 87.5;
		pass(1.2);
		assertEquals(300, t.score.score());
		assertNull(t.score.shown(now));
		deaths = 2;
		pass(0.2);
		assertNull(t.score.shown(now));
		assertEquals(List.of("295: Only secrets left"), shown);
	}

	/** Wird das Fehlende geschafft, während die Meldung steht, ändert sich auch der Text, ohne dass dazwischen etwas Falsches zu lesen ist. */
	@Test
	void textRunsAlong() {
		for (int offset = 0; offset < 20; offset++) {
			run("M7", 36);
			almost(32, 85); // Trap und ein normaler Raum fehlen
			map.room(4, 4, TRAP);
			long at = first().at();
			assertEquals(List.of("290: Trap left"), shown);
			pass(offset / 20.0);
			map.mark(4, 4, WHITE);
			rooms++;
			List<String> read = new ArrayList<>();
			for (int i = 0; i < 25; i++) {
				pass(0.05);
				ScoreAlert.Alert a = t.score.shown(now);
				if (read.isEmpty() || !read.getLast().equals(a.score() + ": " + a.text())) read.add(a.score() + ": " + a.text());
			}
			if (read.size() > 1) assertEquals("290: Trap left", read.removeFirst());
			assertEquals(List.of("294: 1 room left"), read, "Tick " + offset);
			assertEquals(at, t.score.shown(now).at());
			assertEquals(1, shown.size());
		}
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
		assertEquals(List.of("286: Puzzle left"), shown);

		run("M7", 36);
		almost(33, 90);
		solved("Higher Or Lower: [✖] (Cem)");
		pass(30);
		assertEquals(List.of("286: Higher Or Lower failed"), shown);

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
		assertEquals(List.of("288: Quiz + Puzzle + Trap left"), shown);
	}

	/** Steht noch ein normaler Raum aus, fehlen nicht „nur noch Secrets“: Er bringt so viel wie Trap oder Gelb, also auch ab 290. */
	@Test
	void otherRoomsLeft() {
		almost(33, 72.5);
		pass(30);
		assertEquals(289, t.score.score());
		assertEquals(List.of(), shown);
		secrets = 75;
		pass(5);
		assertEquals(List.of("290: 1 room left"), shown);
		rooms++;
		pass(5);
		assertEquals(List.of("290: 1 room left", "295: Only secrets left"), shown);
		run("M7", 36);
		almost(31, 97.5);
		pass(30);
		assertEquals(List.of("292: Rooms left"), shown);
	}

	/** Trap noch gar nicht entdeckt: er fehlt trotzdem. Sind alle Felder zu sehen und keins ist Trap, gibt es keinen. */
	@Test
	void hiddenTrap() {
		almost(33, 80);
		map = big().room(2, 0, ENTRANCE).room(5, 1, YELLOW).mark(5, 1, GREEN).closed(4, 4);
		pass(30);
		assertEquals(List.of("292: Trap left"), shown);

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
		assertEquals(List.of("298: 1 room left"), shown);

		run("F4", 30);
		needed = 60;
		almost(27, 55);
		map = new MapCanvas(16, 5, 16).room(2, 0, ENTRANCE).room(1, 1, YELLOW).mark(1, 1, WHITE).room(4, 4, TRAP);
		pass(30);
		assertEquals(List.of("296: Trap left"), shown);
	}

	/** Ohne lesbare Karte bleibt die Tab-Liste: Puzzles stimmen, sonst heißt es nur, wie viel noch fehlt. */
	@Test
	void withoutTheMap() {
		almost(33, 90);
		map = null;
		solved("Tic Tac Toe: [✦]");
		pass(30);
		assertEquals(List.of("286: Tic Tac Toe left"), shown);
		run("M7", 36);
		almost(33, 90);
		map = null;
		pass(30);
		assertEquals(List.of("296: 1 room left"), shown);
		run("M7", 36);
		almost(34, 80);
		map = null;
		pass(30);
		assertEquals(List.of("297: Only secrets left"), shown);
	}

	/** Die Karte ist bis zu einer Sekunde schneller als die Tab-Liste: dazwischen darf nichts Falsches stehen. */
	@Test
	void mapAheadOfTheTabList() {
		for (int offset = 0; offset < 20; offset++) {
			run("M7", 36);
			almost(33, 90);
			map.room(4, 4, TRAP);
			pass(20);
			assertEquals(List.of("296: Trap left"), shown);
			pass(offset / 20.0);
			map.mark(4, 4, GREEN);
			rooms++;
			pass(10);
			assertEquals(List.of("296: Trap left"), shown, "Tick " + offset);
			assertEquals(301, t.score.score());
		}
	}

	/** Umgekehrt kann ein fertiger Raum zuerst in der Tab-Liste stehen. Ist es Blood, zählte er bis zum Haken auf der Karte doppelt. */
	@Test
	void tabListAheadOfTheMap() {
		for (int lag = 1; lag <= 10; lag++) {
			run("M7", 36);
			almost(33, 80);
			solved("Quiz: [✦]");
			pass(20);
			assertEquals(282, t.score.score());
			chat(WATCHER);
			pass(5.4);
			blood = true;
			beforeTab();
			pass(lag / 20.0);
			map.mark(0, 0, GREEN);
			pass(10);
			assertEquals(282, t.score.score());
			assertEquals(List.of(), shown, lag + " Ticks");

			run("M7", 36);
			almost(32, 80); // Trap und ein normaler Raum fehlen
			map.room(4, 4, TRAP);
			pass(20);
			assertEquals(288, t.score.score());
			beforeTab();
			rooms++;
			pass(lag / 20.0);
			map.mark(4, 4, WHITE);
			pass(1.2);
			assertEquals("1 room left", t.score.shown(now).text(), lag + " Ticks");
			pass(10);
			assertEquals(292, t.score.score());
			assertEquals(1, shown.size());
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
		assertEquals(List.of("292: 1 room left"), shown);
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
		// den Mimic kann man auch fangen statt töten
		chat("CHARM You charmed a Bat and captured its Shard.");
		chat("CHARM You charmed a Mimic and captured its Shard.");
		bonus = 4;
		pass(1);
		assertEquals(293, t.score.score());
		chat("Party > [MVP+] Dora: Mimic Killed");
		pass(20);
		assertEquals(293, t.score.score());
	}

	/** „Der 295 reminder kommt immer erst bei 300“: Von 295 bis 300 sind es im Median vier Sekunden, da darf nichts mehr warten. */
	@Test
	void atOnce() {
		almost(34, 72.5);
		pass(20);
		beforeTab();
		secrets = 75;
		pass(0.25);
		assertEquals(List.of("295: Only secrets left"), shown);

		// der letzte Raum bringt mehrere Punkte auf einmal, dabei ändert sich auch der Text
		run("M7", 36);
		almost(33, 85);
		pass(20);
		assertEquals(List.of("294: 1 room left"), shown);
		beforeTab();
		rooms++;
		pass(0.25);
		assertEquals(List.of("294: 1 room left", "299: Only secrets left"), shown);
	}

	/** Den Mimic sagen die Mods der anderen im Party-Chat an. In der Sidebar steckt er erst bis zu zehn Sekunden später. */
	@Test
	void mimicFromThePartyChat() {
		almost(34, 70);
		pass(20);
		assertEquals(293, t.score.score());
		bonus = 2;
		chat("Party > [MVP+] Anna: Mimic Killed!");
		pass(0.25);
		assertEquals(List.of("295: Only secrets left"), shown);
		// die Mods von fünf Leuten, trotzdem nur einer
		for (String l : List.of("Party > Ben: Mimic dead!", "Party > [VIP] Cem: mimic slain", "Party > [MVP++] Dora: Mimic Killed", "P > Emil: $SKYTILS-DUNGEON-SCORE-MIMIC$")) chat(l);
		pass(30);
		assertEquals(295, t.score.score());
	}

	/** Prince einmal je Run, Bats je Spieler einer. Eigener Bat: die Zeile von Hypixel und die eigene Ansage sind derselbe. */
	@Test
	void princeAndBatsFromThePartyChat() {
		almost(34, 60);
		pass(15);
		assertEquals(289, t.score.score());
		String[] lines = {"Party > [MVP+] Anna: Prince Killed", "Party > Ben: Prince Killed!", "Party > Ben: Bat Killed", "Party > Ben: Bat Killed", "Party > [VIP+] Cem \u2692: bat dead!",
				"A Bat has been slain. +1 Bonus Score", "Party > [MVP+] Dora: Bat Killed", "Party > Emil: BatScore Killed!"};
		int[] score = {290, 290, 291, 291, 292, 293, 293, 294};
		for (int i = 0; i < lines.length; i++) {
			chat(lines[i]);
			pass(0.25);
			assertEquals(score[i], t.score.score(), lines[i]);
		}
		bonus = 5;
		pass(30);
		assertEquals(294, t.score.score());
	}

	/** Fragen, andere Chats und Scherze auf kleinen Floors zählen nicht. */
	@Test
	void otherChatDoesNotCount() {
		almost(34, 60);
		pass(15);
		for (String l : List.of("Party > Anna: mimic dead?", "Party > Anna: is mimic dead", "Party > Anna: mimic", "Party > Anna: Mimic Killed by Ben", "Party > Anna: 1 bat killed", "[215] [MVP+] Anna: Mimic Killed!",
				"Guild > Anna: Mimic Killed!", "From [MVP+] Anna: Prince Killed!", "Co-op > Anna: Bat Killed!")) chat(l);
		pass(0.25);
		assertEquals(289, t.score.score());

		run("F5", 36);
		needed = 70;
		almost(34, 42);
		pass(15);
		int before = t.score.score();
		chat("Party > Anna: Mimic Killed!"); // den Mimic gibt es erst ab Floor 6
		pass(0.25);
		assertEquals(before, t.score.score());
	}

	/** Eine Ansage gilt nur für ihren Run. */
	@Test
	void partyChatOfTheLastRun() {
		almost(34, 60);
		pass(15);
		for (String l : List.of("Party > Anna: Mimic Killed", "Party > Anna: Bat Killed")) chat(l);
		pass(1);
		assertEquals(292, t.score.score());
		run("M7", 36);
		almost(34, 60);
		pass(15);
		assertEquals(289, t.score.score());
	}

	/** Kommt die Ansage kurz nach der Zahl, in der der Kill schon steckt, zählt sie nicht noch einmal. */
	@Test
	void partyChatRightAfterTheNumber() {
		for (double late : new double[] {0.05, 0.3, 0.6}) {
			run("M7", 36);
			almost(34, 60);
			bonus = 1;
			pass(25);
			assertEquals(290, t.score.score());
			bonus = 2; // Prince
			newNumber();
			pass(late);
			chat("Party > Anna: Prince Killed");
			int most = 0;
			for (int i = 0; i < 60; i++) {
				pass(0.2);
				most = Math.max(most, t.score.score());
			}
			assertEquals(291, most, late + " s");
			assertEquals(291, t.score.score());
		}
	}

	/** Der Bonus steht fest, sobald nach einer neuen Zahl auch die Tab-Liste neu ist, selbst wenn dabei gerade ein Raum oder ein Puzzle fertig wird. */
	@Test
	void bonusRightAfterTheNumber() {
		for (int offset = 0; offset < 20; offset++) {
			run("M7", 36);
			almost(33, 50);
			pass(25);
			assertEquals(280, t.score.score());
			bonus = 5;
			newNumber();
			pass(offset / 20.0);
			rooms++;
			pass(1.5);
			assertEquals(290, t.score.score(), "Tick " + offset);
		}
	}

	/** „Cleared“ ist so alt wie die Zahl dahinter. Mit den Räumen von jetzt verglichen, käme in einem schnellen Run eine viel zu große Karte heraus. */
	@Test
	void fastRun() {
		almost(4, 0);
		bonus = 5;
		map = null;
		for (int i = 0; i < 30; i++) {
			rooms++;
			secrets += 2.5;
			pass(2.3);
		}
		assertEquals(300, t.score.score());
	}

	/** Gescheitertes Lernen: Wird direkt nach der Zahl ein Puzzle gelöst, darf vom Bonus nichts verloren gehen. */
	@Test
	void puzzleRightAfterTheNumber() {
		for (int offset = 0; offset < 20; offset++) {
			run("M7", 36);
			almost(33, 75);
			solved("Quiz: [✦]");
			pass(12);
			chat("Party > Anna: Mimic Killed");
			bonus = 2;
			pass(3);
			assertEquals(282, t.score.score());
			newNumber();
			pass(offset / 20.0);
			solved();
			rooms++;
			pass(1.3);
			assertEquals(List.of("297: Only secrets left"), shown, "Tick " + offset);
		}
	}

	/** Für den Dump nach dem Run: wie der Score zustande kam, ohne ein Wort aus dem Party-Chat. */
	@Test
	void historyForTheDump() {
		almost(34, 60);
		pass(25);
		chat("Party > Anna: Mimic Killed");
		bonus = 2;
		pass(12);
		secrets = 70;
		pass(12);
		chat("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
		pass(5);
		t.onWorldChange(now);
		String dump = t.score.toString();
		assertTrue(dump.contains("sidebar 256"), dump); // 94 + 56 + 75 + 24 + 5, dazu Mimic
		assertTrue(dump.contains("295 Only secrets left"), dump);
		assertFalse(dump.contains("Anna"), dump);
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

		// bis die Tab-Liste neu ist, kommt immer etwas dazu: gelernt werden nur 8 von 10, doppelt zählen dürfen sie trotzdem nicht
		run("M7", 36);
		almost(34, 40);
		bonus = 10;
		for (int i = 0; i < 20; i++, secrets += 2.5) pass(1);
		assertEquals(310, t.score.score());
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
