package dev.dungeonprofit;

import dev.dungeonprofit.core.*;
import dev.dungeonprofit.core.chest.Valuer;
import dev.dungeonprofit.core.event.Mayor;
import dev.dungeonprofit.core.log.Wall;
import dev.dungeonprofit.core.price.Quote;
import dev.dungeonprofit.core.rtca.*;
import dev.dungeonprofit.core.run.RunLines;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class TrackerTest {
	static final Mayor PAUL = new Mayor("Paul", List.of(new Mayor.Perk("Marauder", "Dungeon reward chests are §e20% §7cheaper."),
			new Mayor.Perk("EZPZ", "Gain §e10 §7bonus score on dungeon runs."), new Mayor.Perk("Benediction", "Blessings are §d25% §7stronger.")));
	static final Mayor DERPY = new Mayor("Derpy", List.of(new Mayor.Perk("MOAR SKILLZ!!!", "")));

	static final List<String> HUB = List.of("12/29/26 m99Z", "⏣ Dungeon Hub"), M7 = List.of("12/29/26 m12AB 730,420", "⏣ The Catacombs (M7)", "Time Elapsed: 04m 02s"),
			/** Phase 5 in M7: die Zeilen der Drachen verdrängen den Ort, auch noch nach dem Run */
			DRAGONS = List.of("12/29/26 m12AB 730,420", "Time Elapsed: 05m 02s", "Cleared: 100% (305)", "No Alive Dragons"),
			ISLAND = List.of("12/29/26 m31C", "⏣ Your Island");

	long now = 1_797_943_200_000L;
	Tracker t = new Tracker(null, null, null, null, null, new Valuer(k -> Quote.NONE));

	void run(double main) {
		t.runs.onFloor("M7");
		chat(RunLines.START);
		for (int i = 0; i < 280; i++) t.tick(now += 1000);
		chat("Team Score: 305 (S+)");
		chat("☠ Defeated Maxor, Storm, Goldor, Necron, and Wither King in 04m 40s");
		chat("+" + String.format(java.util.Locale.ROOT, "%,.1f", main) + " Healer Experience");
		for (String c : List.of("Archer", "Berserk", "Mage", "Tank")) chat("+" + main / 4 + " " + c + " Experience (Team Bonus)");
		for (int i = 0; i < 50; i++) t.tick(now += 1000);
	}

	/**
	 * M7-Run mit den Werten des Nutzers (Bilder vom 25.12.2026): 31 % Boni, Score 305, kein Essence-Perk, also 399.55k ohne Bonus.
	 * @param bonus Event × Tagesbonus
	 */
	void userRun(DungeonClass played, double bonus, int seconds) {
		t.runs.onFloor("M7");
		chat(RunLines.START);
		for (int i = 0; i < seconds; i++) t.tick(now += 1000);
		chat("Team Score: 305 (S+)");
		chat(String.format(java.util.Locale.ROOT, "☠ Defeated Maxor, Storm, Goldor, Necron, and Wither King in %02dm %02ds", seconds / 60, seconds % 60));
		double xp = 300_000 * 1.31 * 305 / 300 * bonus;
		for (DungeonClass c : DungeonClass.values())
			chat(String.format(java.util.Locale.ROOT, "+%,.1f %s Experience%s", c == played ? xp : xp / 4, c.label, c == played ? "" : " (Team Bonus)"));
		for (int i = 0; i < 50; i++) t.tick(now += 1000);
	}

	void chat(String l) {
		t.onChat(l, l, now);
	}

	void levels(double healer) {
		for (DungeonClass c : DungeonClass.values()) t.classes.set(c, ClassXp.xpAt(c == DungeonClass.HEALER ? healer : 50), true);
	}

	String badge() {
		return Panel.badge(t, now).stream().map(Panel.Seg::text).collect(Collectors.joining(" | "));
	}

	/** Laufender XP-Bonus, „+30%“, leer = keiner. */
	String bonus() {
		long percent = Math.round(100 * (t.bonus(now).factor() - 1));
		return percent == 0 ? "" : "+" + percent + "%";
	}

	/** Wert der Hover-Zeile mit dieser Beschriftung oder null. */
	String hover(String id, String label) {
		return Panel.tooltip(id, t, t.session, true, now).stream().filter(r -> r.label().equals(label)).findFirst()
				.map(r -> r.value().stream().map(Panel.Seg::text).collect(Collectors.joining())).orElse(null);
	}

	String row(String id) {
		return Panel.rows(t, t.session, true, now).stream().filter(r -> r.id().equals(id)).findFirst().orElseThrow()
				.value().stream().map(Panel.Seg::text).collect(Collectors.joining());
	}

	@Test
	void paulHelpsButGivesNoXp() {
		assertEquals(1, PAUL.classXpFactor());
		assertTrue(PAUL.cheaperChests() && PAUL.bonusScore());
		assertEquals(1.5, DERPY.classXpFactor());
	}

	@Test
	void termEnd() {
		assertEquals(Instant.parse("2026-12-26T19:15:00Z").toEpochMilli(), Mayor.nextChange(now));
	}

	@Test
	void panelRows() {
		assertEquals("open Dungeoneering", row("rtca"));
		levels(49);
		for (int i = 0; i < 6; i++) run(350_000);
		assertEquals("AVG 4:40 PB 4:40", row("runtime"));
		assertEquals("<4:40", hover("runtime", "All-time PB (M7)")); // ohne „NEW RECORD!“ war er früher schon schneller
		assertEquals("/dgp pb M7 m:ss", hover("runtime", "Know your PB? Set it"));
		t.records.set("M7", 238_000);
		assertEquals("AVG 4:40 PB 4:40", row("runtime"));
		assertEquals("3:58", hover("runtime", "All-time PB (M7)"));
		assertNull(hover("runtime", "Know your PB? Set it"));
		assertEquals("100% (6/6)", row("splus"));
		assertEquals("32m (5:00 DT)", row("time"));
		assertEquals("27:59", hover("time", "In runs")); // der allererste Tick zählt nicht
		assertEquals("5:00", hover("time", "Downtime"));
		// 116,25 Mio. − 6 × 350k = 114,15 Mio. → 327
		assertEquals("H 327", row("rtca"));
		assertEquals("", bonus());
		assertTrue(t.classes.average() < 50);
	}

	/** Wunsch vom 25.12.2026: PB im Panel ist die der Session, die allgemeine steht nur im Hover. */
	@Test
	void pbIsTheOneOfTheSession() {
		assertEquals("AVG – PB –", row("runtime"));
		assertNull(hover("runtime", "All-time PB (null)"));
		t.records.set("M7", 221_000);
		userRun(DungeonClass.BERSERK, 1, 280);
		userRun(DungeonClass.BERSERK, 1, 261);
		userRun(DungeonClass.BERSERK, 1, 290);
		assertEquals("AVG 4:37 PB 4:21", row("runtime"));
		assertEquals("3:41", hover("runtime", "All-time PB (M7)"));
		t.resetSession();
		assertEquals("AVG – PB –", row("runtime"));
		assertEquals("3:41", hover("runtime", "All-time PB (M7)"));
	}

	/** Die Zeile zeigt immer die Zahl ohne Event (es dauert keine hundert Runs), der Hover auch die mit. Neben dem Titel stört das Event nur (29.12.2026). */
	@Test
	void derpyIsOnlyInHover() {
		levels(49);
		for (int i = 0; i < 6; i++) run(350_000);
		t.setMayor(DERPY, now + 3_600_000);
		assertEquals("H 327", row("rtca"));
		assertEquals("+50%", bonus());
		assertEquals("", badge());
		assertEquals("218 runs", hover("rtca", "With Derpy +50%, 1h left"));
		now += 3_600_001;
		assertEquals("H 327", row("rtca"));
		assertEquals("", bonus());
	}

	@Test
	void unknownEventIsShown() {
		levels(45);
		for (int i = 0; i < 6; i++) run(350_000);
		run(525_000);
		run(525_000);
		assertEquals("+50%", bonus());
		assertNotNull(hover("rtca", "With XP event +50%"));
		run(350_000);
		assertEquals("", bonus());
	}

	static final String HOLIDAYS = "HOLIDAYS! Temporarily earn 30% more skill AND dungeon experience!", WELCOME = "Welcome to Hypixel SkyBlock!";

	/** Fehlende XP so, dass NoammAddons mit seinen festen 420k pro Run (Team Bonus 105k) genau diese Zahlen zeigt. */
	void userLevels(int all, int archer, int berserk, int healer, int mage) {
		int[] plays = {archer, berserk, healer, mage, 0};
		for (DungeonClass c : DungeonClass.values()) {
			int n = plays[c.ordinal()];
			t.classes.set(c, ClassXp.LEVEL_50 - (n == 0 ? 0 : 420_000d * n + 105_000d * (all - n)), true);
		}
	}

	/**
	 * Gemeldet am 25.12.2026: „XP +82%“ und RTCA B ~683 (1934) statt 1842 (NoammAddons). Die 82 % waren 30 % Holidays × 40 %
	 * Tagesbonus, ein Event ist nur das erste. Die Zahl stimmt: der Nutzer bekommt keine 420k pro Run, das steht jetzt im Hover.
	 */
	@Test
	void userCaseDailyBonusDuringHolidays() {
		t.setMayor(PAUL, now + 86_400_000);
		chat(WELCOME);
		chat(HOLIDAYS);
		for (int i = 1; i <= 7; i++) {
			userRun(DungeonClass.BERSERK, i <= 5 ? 1.82 : 1.3, 277);
			userLevels(1842, 506, 656, 0, 680);
			assertEquals("+30%", bonus(), "Run " + i);
			assertEquals("B ~690 (1937)", row("rtca"), "Run " + i);
			assertEquals("Archer, Mage", hover("rtca", "Not measured yet"));
			assertTrue(hover("rtca", "XP per run (M7)").matches("399\\.[56]k, others 99\\.89k"), "Run " + i); // 399 550
			assertEquals(i < 4 ? 5 - i + " runs left" : i == 4 ? "1 run left" : "used up today", hover("rtca", "Daily bonus +40%"));
		}
		assertEquals("1842 runs", hover("rtca", "With maxed boosts (420k)"));
		assertEquals("1490 runs", hover("rtca", "With Holidays +30%"));
		// ohne „~“ erst, wenn jede Klasse unter 50 einmal selbst gespielt ist: vorher fehlt ihr Essence-Perk
		userRun(DungeonClass.ARCHER, 1.3, 277);
		assertEquals("Mage", hover("rtca", "Not measured yet"));
		userRun(DungeonClass.MAGE, 1.3, 277);
		userLevels(1842, 506, 656, 0, 680);
		assertNull(hover("rtca", "Not measured yet"));
		assertEquals("M 715 (1937)", row("rtca"));
		now += 86_400_000; // neuer Tag
		assertEquals("5 runs left", hover("rtca", "Daily bonus +40%"));
	}

	/** Der Essence-Perk zählt nur für seine Klasse. Wer schon mehr als 420k bekommt, braucht die Zeile „With maxed boosts“ nicht. */
	@Test
	void hoverShowsOwnXp() {
		levels(49);
		RtcaTest.run(t.rates, 380_000, 1, 0);
		t.rates.addRun(RtcaTest.block("M7", DungeonClass.MAGE, 418_000, 95_000), 1, 1);
		t.rtcaFloor = "M7";
		t.classes.played = DungeonClass.HEALER;
		assertEquals("380k, others 95k", hover("rtca", "XP per run (M7)"));
		t.classes.played = DungeonClass.MAGE;
		assertEquals("418k, others 95k", hover("rtca", "XP per run (M7)"));
		assertNotNull(hover("rtca", "With maxed boosts (420k)"));
		t = new Tracker(null, null, null, null, null, new Valuer(k -> Quote.NONE));
		levels(49);
		t.rates.addRun(RtcaTest.m7(317, 0.3, 0.1, 1.4), 1, 0); // alles voll, dazu Score 317
		t.rtcaFloor = "M7";
		t.classes.played = DungeonClass.HEALER;
		assertEquals("443.8k, others 103k", hover("rtca", "XP per run (M7)"));
		assertNull(hover("rtca", "With maxed boosts (420k)"));
	}

	/** Ohne Event darf der Tagesbonus nie als eines gelten. */
	@Test
	void dailyBonusAloneIsNoEvent() {
		for (int day = 0; day < 3; day++) {
			for (int i = 1; i <= 7; i++) {
				userRun(DungeonClass.BERSERK, i <= 5 ? 1.4 : 1, 277);
				userLevels(1842, 506, 656, 0, 680);
				assertEquals("", bonus(), "Tag " + day + ", Run " + i);
				assertEquals("B ~690 (1937)", row("rtca"), "Tag " + day + ", Run " + i);
			}
			now += 86_400_000;
		}
	}

	/** Gemeldet am 23.12.2026: „M 1251“ statt Healer und 1900. Das Event lief schon beim ersten Run und war nicht angesagt. */
	@Test
	void userCaseHealerDuringUnknownEvent() {
		for (int i = 1; i <= 10; i++) {
			userRun(DungeonClass.HEALER, i <= 5 ? 1.82 : 1.3, 271);
			userLevels(1900, 507, 657, 56, 680);
			assertEquals("H ~59 (1998)", row("rtca"), "Run " + i); // Normalwert nur geschätzt
			assertEquals("+30%", bonus(), "Run " + i);
		}
		assertEquals("1900 runs", hover("rtca", "With maxed boosts (420k)"));
		chat(WELCOME);
		chat(HOLIDAYS); // nach dem nächsten Betreten steht das Event fest
		assertEquals("+30%", bonus());
		assertEquals("1538 runs", hover("rtca", "With Holidays +30%"));
		assertEquals("1998 runs", hover("rtca", "All classes"));
		userRun(DungeonClass.HEALER, 1.3, 271);
		userLevels(1900, 507, 657, 56, 680);
		assertEquals("Archer, Berserk, Mage", hover("rtca", "Not measured yet"));
		for (DungeonClass c : DungeonClass.values()) t.rates.perks.putIfAbsent(c, 1d);
		assertEquals("H 59 (1998)", row("rtca"));
	}

	/** Event endet, während der Spieler online bleibt: der erste normale Run räumt die Ansage weg, auch an einem Tag mit Tagesbonus. */
	@Test
	void announcedEventEndsWhileOnline() {
		for (int start : new int[]{6, 3}) { // letzter Run mit Event: der sechste oder der dritte des Tages
			t = new Tracker(null, null, null, null, null, new Valuer(k -> Quote.NONE));
			now += 2 * 86_400_000 - now % 86_400_000;
			chat(WELCOME);
			chat(HOLIDAYS);
			for (int i = 1; i <= start; i++) userRun(DungeonClass.HEALER, i <= 5 ? 1.82 : 1.3, 271);
			assertEquals("+30%", bonus());
			for (int i = start + 1; i <= start + 4; i++) {
				userRun(DungeonClass.HEALER, i <= 5 ? 1.4 : 1, 271);
				assertEquals("", bonus(), "Run " + i);
				assertEquals(399_550, t.rates.main("M7", DungeonClass.HEALER), 1);
			}
		}
	}

	/** Dasselbe unter Derpy: die +50 % des Bürgermeisters bleiben. */
	@Test
	void announcedEventEndsUnderDerpy() {
		t.setMayor(DERPY, now + 5 * 86_400_000);
		chat(WELCOME);
		chat(HOLIDAYS);
		for (int i = 0; i < 6; i++) userRun(DungeonClass.HEALER, 1.95 * (i < 5 ? 1.4 : 1), 271);
		assertEquals("+95%", bonus());
		for (int i = 0; i < 2; i++) {
			userRun(DungeonClass.HEALER, 1.5, 271);
			assertEquals("+50%", bonus());
			assertEquals(399_550, t.rates.main("M7", DungeonClass.HEALER), 1);
		}
	}

	/** Beim nächsten Betreten fehlt die Zeile: Event vorbei. */
	@Test
	void joinWithoutNoticeEndsEvent() {
		levels(49);
		run(350_000);
		chat(HOLIDAYS);
		now += 1000;
		chat(WELCOME); // Reihenfolge egal
		assertEquals("+30%", bonus());
		now += 3_600_000;
		chat(WELCOME);
		assertEquals("", bonus());
	}

	@Test
	void onlyHypixelAnnouncesEvents() {
		levels(49);
		run(350_000);
		for (String l : List.of("[312] [MVP+] Someone: HOLIDAYS! Temporarily earn 50% more skill AND dungeon experience!",
				"Party > Someone: Temporarily earn 50% more skill AND dungeon experience!", "Gain +20% more Dungeons class experience.",
				"HOLIDAYS! Temporarily earn 30% more skill experience!")) {
			chat(l);
			assertEquals("", bonus(), l);
		}
		chat("Temporarily earn 20% more skill and dungeon experience!");
		assertEquals("+20%", bonus());
	}

	/** Die Klasse steht schon im Run in der Tab-Liste und bleibt danach gemerkt, je Profil. */
	@Test
	void playedClassFromTabList() {
		for (DungeonClass c : DungeonClass.values()) t.classes.set(c, ClassXp.xpAt(48), true);
		RtcaTest.run(t.rates, 350_000, 1, 0);
		t.rtcaFloor = "M7";
		assertEquals("~1495", row("rtca")); // noch keine Klasse gesehen
		for (DungeonClass c : DungeonClass.values()) t.rates.perks.put(c, 1d);
		assertEquals("1495", row("rtca"));
		t.onOwnClass(ClassMenuParser.parse("Healer 48", List.of()));
		assertEquals("H 299 (1495)", row("rtca"));
		chat("You have selected the Tank Dungeon Class!");
		assertEquals("T 299 (1495)", row("rtca"));
		t.classes.set(DungeonClass.TANK, ClassXp.xpAt(50), true);
		assertEquals("T done (1368)", row("rtca"));
		var gson = new com.google.gson.Gson();
		assertEquals(DungeonClass.TANK, gson.fromJson(gson.toJson(t.classes), ClassBook.class).played);
	}

	/** Nach dem Update kennt die Mod die Klasse aus den schon gespeicherten Runs. */
	@Test
	void playedClassFromSavedRuns() {
		run(350_000);
		var again = new Tracker(t.session, t.total, null, null, null, new Valuer(k -> Quote.NONE));
		assertEquals(DungeonClass.HEALER, again.classes.played);
	}

	/** Zeit im Hub gehört zur neuen Session, nicht zu der von gestern. */
	@Test
	void hubStartsNewSessionAfterLongBreak() {
		run(350_000);
		long before = t.session.totalMs();
		var old = t.session;
		now += 5 * 3_600_000;
		t.onSidebar(HUB, false, now); // nur eingeloggt, noch nichts getan
		assertSame(old, t.session);
		t.onSidebar(HUB, true, now);
		assertNotSame(old, t.session);
		assertEquals(now, t.session.startedMs);
		for (int i = 0; i < 65; i++) t.tick(now += 1000);
		assertEquals("1m (1:04 DT)", row("time")); // der erste Tick nach der Pause zählt nicht
		assertEquals(before, old.totalMs());
		// nur im Hub gestanden, nichts gespielt: nächstes Mal wieder bei null
		now += 5 * 3_600_000;
		t.onSidebar(HUB, true, now);
		assertEquals(0, t.session.totalMs());
		// Party Finder: Uhr läuft weiter, auch ohne Bewegung
		for (int i = 0; i < 9; i++) {
			chat("Party Finder > Someone joined the dungeon group! (Healer Level 45)");
			for (int k = 0; k < 300; k++) t.tick(now += 1000);
		}
		assertEquals(45 * 60, Math.round(t.session.downtimeMs / 1000.0), 1);
	}

	@Test
	void newSessionAfterLongBreak() {
		run(350_000);
		now += 2 * 3_600_000;
		run(350_000);
		assertEquals(1, t.session.runs());
		assertEquals(2, t.total.runs());
	}

	/** Nach langer Pause mitten in einem Run gestartet: das Ende gehört in eine neue Session. */
	@Test
	void lateRunAfterLongBreakStartsNewSession() {
		run(350_000);
		now += 2 * 3_600_000;
		t.onWorldChange(now);
		t.runs.onFloor("M7", "m9ZZ", now);
		for (int i = 0; i < 60; i++) t.tick(now += 1000);
		chat("Team Score: 305 (S+)");
		chat("☠ Defeated Maxor, Storm, Goldor, Necron, and Wither King in 04m 40s");
		for (int i = 0; i < 20; i++) t.tick(now += 1000);
		assertEquals(1, t.session.runs());
		assertEquals(60_000, t.session.runMs);
		assertEquals(2, t.total.runs());
	}

	@Test
	void finishedSessionsAreHandedOver() {
		List<dev.dungeonprofit.core.run.Stats> old = new java.util.ArrayList<>();
		t.onSessionEnd = old::add;
		t.onCroesus(now); // nur bei Croesus geschaut, dann lange Pause
		now += 3 * 3_600_000;
		long first = now;
		run(350_000);
		assertEquals(first, t.session.startedMs);
		assertTrue(old.isEmpty());
		now += 2 * 3_600_000;
		long second = now;
		run(350_000);
		assertEquals(1, old.size());
		assertEquals(1, old.getFirst().runLog.size());
		assertEquals(second, t.session.startedMs);
		t.resetSession();
		t.resetSession(); // eine leere Session wird nicht abgelegt
		assertEquals(2, old.size());
		assertTrue(t.total.runLog.isEmpty());
		assertEquals(2, t.total.runs());
	}

	/** Speichern und Laden ändert keine Zahl im Statistik-Fenster. */
	@Test
	void sessionSurvivesSaving() {
		t.runs.onFloor("M7");
		chat(RunLines.START);
		t.runs.onMate(new dev.dungeonprofit.core.text.TabLines.Player("Ben", DungeonClass.TANK));
		t.runs.onTab(new dev.dungeonprofit.core.text.TabLines.Team("Team Deaths", 1));
		for (int i = 0; i < 25; i++) t.tick(now += 1000);
		chat("The BLOOD DOOR has been opened!");
		run(350_000);
		for (String l : List.of("  BEDROCK CHEST REWARDS", "    §6Necron's Handle", "")) chat(l);
		var gson = new com.google.gson.Gson();
		var again = Defaults.fill(gson.fromJson(gson.toJson(t.session), dev.dungeonprofit.core.run.Stats.class));
		var a = new dev.dungeonprofit.core.log.Report(List.of(t.session), null, 0);
		var b = new dev.dungeonprofit.core.log.Report(List.of(again), null, 0);
		assertEquals(2, a.runs.size());
		assertEquals(gson.toJson(a.runs), gson.toJson(b.runs));
		assertEquals(gson.toJson(a.chests), gson.toJson(b.chests));
		assertEquals(a.playedMs, b.playedMs);
		assertEquals(DungeonClass.HEALER, b.runs.getFirst().played);
		assertEquals(gson.toJson(t.session), gson.toJson(again));
	}

	@Test
	void failedRunKeepsFloor() {
		run(350_000);
		String before = t.shownFloor();
		dev.dungeonprofit.core.run.Run bad = new dev.dungeonprofit.core.run.Run();
		assertTrue(t.unsaved);
		assertEquals("M7", before);
		bad.floor = "M5";
		t.session.add(bad);
		assertEquals("M7", t.shownFloor());
		assertEquals(1, t.session.failed());
	}

	@Test
	void paulBadge() {
		t.setMayor(PAUL, now + 1000);
		chat(HOLIDAYS); // beides zugleich, wie im Dezember 2026
		assertEquals("+30%", bonus());
		assertEquals("Paul", badge());
		now += 1000;
		assertEquals("", badge());
	}

	@Test
	void stoppedStillTracksClassXp() {
		levels(49);
		t.runs.setStopped(true);
		run(350_000);
		assertEquals(0, t.session.runs());
		assertEquals(ClassXp.xpAt(49) + 350_000, t.classes.xp.get(DungeonClass.HEALER), 1);
	}

	@Test
	void termFromElectionYear() {
		assertEquals(Mayor.nextChange(now), Mayor.termEnd(532));
	}

	@Test
	void randomChatNeverThrows() {
		java.util.Random r = new java.util.Random(3);
		String[] parts = {"+", "Experience", "Team Score: ", "(S+)", "☠ Defeated ", " in ", "9m", "CHEST REWARDS", "BEDROCK ", "", "§6", "x99", "JACKPOT! You just DOUBLED a ", "!", "1,2.3", "Healer", RunLines.START, "Wither Essence x"};
		for (int i = 0; i < 200_000; i++) {
			StringBuilder b = new StringBuilder();
			for (int k = r.nextInt(5); k >= 0; k--) b.append(parts[r.nextInt(parts.length)]);
			t.onChat(b.toString(), dev.dungeonprofit.core.text.Text.clean(b.toString()), now += r.nextInt(3000));
			t.tick(now);
			if (i % 500 == 0) Panel.rows(t, t.session, true, now);
		}
		assertTrue(t.session.totalMs() >= 0);
	}

	@Test
	void nullFieldsInSavedFilesAreRepaired() {
		ClassBook c = new ClassBook();
		c.xp = null;
		var r = new dev.dungeonprofit.core.run.Records();
		r.best = null;
		var s = new dev.dungeonprofit.core.run.Stats();
		s.floors = null;
		s.runMs = 7;
		t = new Tracker(Defaults.fill(s), null, Defaults.fill(r), Defaults.fill(c), Defaults.fill(new XpRates()), new Valuer(k -> Quote.NONE));
		run(350_000);
		assertEquals("open Dungeoneering", row("rtca"));
		assertTrue(t.session.runMs > 7);
		assertNull(Defaults.fill(null));
	}

	@Test
	void unopenedRunsTurnRed() {
		t.unclaimed = 49;
		assertEquals(Panel.Tone.WARN, Panel.tooltip("profit", t, t.session, true, now).getFirst().value().getFirst().tone());
		t.unclaimed = 52;
		assertEquals(Panel.Tone.BAD, Panel.tooltip("profit", t, t.session, true, now).getFirst().value().getFirst().tone());
	}

	/** Der Hover rechnet vor: Loot − Truhen − Kismets = Profit. */
	@Test
	void profitHoverAddsUp() {
		t.session.addDrop("Recombobulator 3000", 1, 9_820_000);
		t.session.addDrop("Wither Essence", 799, 1_530_000);
		t.session.chests = 10;
		t.session.chestCoins = 12_400_000;
		for (int i = 0; i < 9; i++) t.session.addKismet(1_480_000);
		assertEquals("11.35M", hover("profit", "Loot"));
		assertEquals("-12.4M", hover("profit", "10x Chest costs"));
		assertEquals("-13.32M", hover("profit", "9x Kismet Feather"));
		assertEquals("-14.37M (–/h)", row("profit"));
	}

	/** „+N more“ zählt nur, was oben fehlt. Drops ohne Preis stehen immer da, auch hinter Platz 10 (im Client standen sie in beidem). */
	@Test
	void profitHoverCountsOnlyWhatItLeavesOut() {
		for (int i = 1; i <= 10; i++) t.session.addDrop("Drop " + i, 1, i * 1_000_000d);
		t.session.addDrop("Foo Relic", 2, 0);
		t.session.addUnpriced("Foo Relic", 2);
		assertEquals("no price", hover("profit", "2x Foo Relic"));
		assertEquals(0, Panel.tooltip("profit", t, t.session, true, now).stream().filter(r -> r.label().endsWith(" more")).count());
		t.session.addDrop("Cheap A", 1, 1_000);
		t.session.addDrop("Cheap B", 1, 2_000);
		assertEquals("3k", hover("profit", "+2 more"));
		assertEquals("no price", hover("profit", "2x Foo Relic"));
	}

	/** Sidebar lesen, dann zeichnen, wie im Spiel. */
	private boolean shown(Panel.Show s, List<String> sidebar) {
		t.onSidebar(sidebar, false, now);
		return s.visible(t.area, t.runs.running());
	}

	/** Gemeldet am 29.12.2026: „wird pre run und im dhub angezeigt, aber leider nicht after run“. Nach M7 fehlt die Ortszeile. */
	@Test
	void panelVisibility() {
		for (Panel.Show s : Panel.Show.values()) {
			t = new Tracker(null, null, null, null, null, new Valuer(k -> Quote.NONE));
			boolean always = s == Panel.Show.ALWAYS, inRun = s != Panel.Show.AFTER_RUNS;
			t.onWorldChange(now);
			assertEquals(always, shown(s, ISLAND), s + " andere Insel");
			t.onWorldChange(now);
			assertTrue(shown(s, HUB), s + " im Dungeon Hub");
			t.onWorldChange(now);
			assertTrue(shown(s, M7), s + " vor dem Run");
			chat(RunLines.START);
			assertEquals(inRun, shown(s, M7), s + " im Run");
			assertEquals(inRun, shown(s, DRAGONS), s + " bei den Drachen");
			for (int i = 0; i < 280; i++) t.tick(now += 1000);
			chat("Team Score: 305 (S+)");
			chat("☠ Defeated Maxor, Storm, Goldor, Necron, and Wither King in 04m 40s");
			assertTrue(shown(s, DRAGONS), s + " nach dem Run");
			for (int i = 0; i < 50; i++) t.tick(now += 1000);
			assertTrue(shown(s, DRAGONS), s + " nach dem Run, später");
			assertTrue(shown(s, List.of()), s + " nach dem Run, Sidebar kurz weg");
			t.onWorldChange(now);
			assertEquals(always, shown(s, List.of()), s + " andere Insel, noch keine Sidebar");
			assertEquals(always, shown(s, ISLAND), s + " danach andere Insel");
			// Run verlassen
			t.onWorldChange(now);
			shown(s, M7);
			chat(RunLines.START);
			t.onWorldChange(now);
			assertTrue(shown(s, HUB), s + " Run verlassen, im Hub");
			t.onWorldChange(now);
			assertEquals(always, shown(s, ISLAND), s + " Run verlassen, andere Insel");
		}
	}

	/**
	 * Gemeldet am 23.12.2026: „Only in dungeons + hub“ ausgeschaltet, im Run trotzdem kein Panel, weil ein zweiter Schalter
	 * („Hide during runs“) noch an war. Jetzt ist es eine Einstellung; die beiden alten Schalter werden einmal übernommen.
	 */
	@Test
	void oldVisibilitySwitchesAreTakenOver() {
		var gson = new com.google.gson.Gson();
		java.util.function.Function<String, Panel.Show> load = json -> {
			var c = gson.fromJson(json, dev.dungeonprofit.config.Config.class);
			c.fill();
			assertFalse(gson.toJson(c).contains("hideDuringRun"));
			return c.show;
		};
		assertEquals(Panel.Show.AFTER_RUNS, load.apply("{}"));
		assertEquals(Panel.Show.AFTER_RUNS, load.apply("{\"onlyInDungeons\":true,\"hideDuringRun\":true}"));
		assertEquals(Panel.Show.ALWAYS, load.apply("{\"onlyInDungeons\":false,\"hideDuringRun\":true}"));
		assertEquals(Panel.Show.ALWAYS, load.apply("{\"onlyInDungeons\":false,\"hideDuringRun\":false}"));
		assertEquals(Panel.Show.DUNGEONS, load.apply("{\"onlyInDungeons\":true,\"hideDuringRun\":false}"));
		assertEquals(Panel.Show.DUNGEONS, load.apply("{\"show\":\"DUNGEONS\"}"));
		assertEquals(Panel.Show.AFTER_RUNS, load.apply("{\"show\":\"???\"}"));
	}

	@Test
	void chestLimitBadge() {
		t.setMayor(PAUL, now + 1000);
		t.unclaimed = 54;
		assertEquals("Paul", badge());
		t.unclaimed = 55;
		assertEquals("55/60 chests", badge());
	}

	/** Neue Session, erster Run scheitert auf M5: das Panel bleibt beim zuletzt geschafften Floor. */
	@Test
	void failedFirstRunOfSessionKeepsFloor() {
		run(350_000);
		t.resetSession();
		var bad = new dev.dungeonprofit.core.run.Run();
		bad.floor = "M5";
		t.session.add(bad);
		t.total.add(bad);
		assertEquals("M7", t.shownFloor());
		assertEquals(-1, t.session.best("M5"));
		assertEquals("AVG – PB –", row("runtime"));
	}

	/** Kauf einer Truhe im gerade offenen Menü. */
	void buy() {
		t.onChestMenu(ChestTest.offer("Bedrock", "5 Coins", "Implosion"), false, now += 1000);
		chat("  BEDROCK CHEST REWARDS");
	}

	/** Drop-Wand: jede Truhe kennt ihren Run, im Dungeon wie bei Croesus. */
	@Test
	void chestsRememberTheirRun() {
		t.records.completions.put("M7", 1336);
		run(350_000);
		buy();
		long first = t.session.runLog.getFirst().at;
		assertEquals(1337, t.session.runLog.getFirst().no);
		assertEquals(first, t.session.chestLog.getLast().run);
		// Truhe geöffnet, bevor der Endblock ganz da ist
		t.onWorldChange(now += 1000);
		t.runs.onFloor("M7");
		chat(RunLines.START);
		for (int i = 0; i < 280; i++) t.tick(now += 1000);
		chat("Team Score: 305 (S+)");
		chat("☠ Defeated Maxor, Storm, Goldor, Necron, and Wither King in 04m 40s");
		long second = now;
		buy();
		for (int i = 0; i < 20; i++) t.tick(now += 1000);
		assertEquals(second, t.session.runLog.getLast().at);
		assertEquals(second, t.session.chestLog.getLast().run);
		assertEquals(1338, t.session.runLog.getLast().no);
		t.onWorldChange(now += 1000);
		run(350_000);
		long third = t.session.runLog.getLast().at;
		t.onWorldChange(now += 1000);
		// Croesus: der dritte Run steht oben, die ersten beiden sind als geöffnet bekannt
		t.onCroesus(now += 1000);
		t.onCroesusClick(1, List.of(CroesusTest.at(10, "M7", now - third, now)), 10);
		t.onCroesusClick(1, List.of(), 10); // Doppelklick: der Kopf hängt schon am Mauszeiger
		t.onCroesus(now += 50); // bis der Server das nächste Menü schickt
		t.onRunMenu("M7", now += 50);
		t.onRunMenu("M7", now += 100);
		buy();
		assertEquals(third, t.session.chestLog.getLast().run);
		// zweite Truhe mit Key aus demselben Run
		t.onRunMenu("M7", now += 100);
		t.onChestMenu(ChestTest.offer("Obsidian", "5 Coins", "Wither Shield"), false, now += 1000);
		chat("  OBSIDIAN CHEST REWARDS");
		assertEquals(third, t.session.chestLog.getLast().run);
		// nächster Eintrag, dessen Klick nicht zu sehen war: unbekannt statt falsch
		t.onCroesus(now += 1000);
		t.onRunMenu("M7", now += 1000);
		buy();
		assertEquals(0, t.session.chestLog.getLast().run);
	}

	/** Drop aus einem Run ohne Mod, bei Croesus erst nach weiteren Runs geöffnet: Er zählt ab dem Run davor und nicht als der letzte Run. */
	@Test
	void chestOfARunWithoutTheMod() {
		t.records.completions.put("M7", 100);
		run(350_000);
		long first = t.session.runLog.getLast().at, missed = first + 5 * 60_000;
		t.onWorldChange(now += 6 * 60_000);
		run(350_000);
		long second = t.session.runLog.getLast().at;
		t.onWorldChange(now += 1000);
		run(350_000);
		long third = t.session.runLog.getLast().at;
		t.onWorldChange(now += 1000);
		t.onCroesus(now += 1000);
		t.onCroesusClick(1, List.of(CroesusTest.at(10, "M7", now - third, now), CroesusTest.at(11, "M7", now - second, now),
				CroesusTest.at(12, "M7", now - missed, now), CroesusTest.at(13, "M7", now - first, now)), 12);
		t.onRunMenu("M7", now += 1000);
		buy();
		var drop = new Wall(List.of(t.session), t.records, "", null, 0).entries.getFirst();
		assertEquals("Implosion 101 false 3", drop.drop().name + " " + drop.number() + " " + drop.exact() + " " + drop.ago());
	}

	/** Titel im Master Mode können abgeschnitten sein, dann nennt der angeklickte Eintrag den Floor. */
	@Test
	void floorFromTheClickedEntry() {
		run(350_000);
		t.onWorldChange(now += 1000);
		t.onCroesus(now += 1000);
		t.onCroesusClick(1, List.of(CroesusTest.at(10, "M5", 40 * 60_000, now)), 10);
		t.onRunMenu(null, now += 1000);
		buy();
		assertEquals("M5", t.session.chestLog.getLast().floor);
		assertEquals(40, (now - t.session.chestLog.getLast().run) / 60_000d, 1); // Run ohne Mod: nur ungefähr
		t.onCroesus(now += 1000);
		t.onRunMenu(null, now += 1000);
		buy();
		assertEquals("M7", t.session.chestLog.getLast().floor);
	}

	/** Truhe im Hub ohne gesehenes Run-Menü: Run unbekannt statt geraten. */
	@Test
	void chestInTheHubWithoutRunMenu() {
		run(350_000);
		t.onWorldChange(now += 1000);
		buy();
		assertEquals(0, t.session.chestLog.getLast().run);
		// verlassener Run, der erst im Hub als gescheitert gilt
		t.runs.onFloor("M7");
		chat(RunLines.START);
		for (int i = 0; i < 60; i++) t.tick(now += 1000);
		t.onWorldChange(now += 1000);
		for (int i = 0; i < 11 * 60; i++) t.tick(now += 1000);
		assertFalse(t.session.runLog.getLast().ok);
		buy();
		assertEquals(0, t.session.chestLog.getLast().run);
	}

	/** Das Verlaufs-Menü bei Mort hat vor dem Run denselben Titel, und ein Klick bei Croesus gilt nach dem Serverwechsel nicht mehr. */
	@Test
	void staleMenusAndClicks() {
		t.onRunMenu("F5", now += 1000);
		run(350_000);
		buy();
		long end = t.session.runLog.getLast().at;
		assertEquals("M7", t.session.chestLog.getLast().floor);
		assertEquals(end, t.session.chestLog.getLast().run);
		t.onWorldChange(now += 1000);
		t.onCroesus(now += 1000);
		t.onCroesusClick(1, List.of(CroesusTest.at(10, "M7", now - end, now)), 10);
		t.onWorldChange(now += 1000);
		t.onRunMenu("F5", now += 1000);
		buy();
		assertEquals("F5", t.session.chestLog.getLast().floor);
		assertEquals(0, t.session.chestLog.getLast().run);
	}

	/** Öffnet sich ein Run mit anderem Floor als angeklickt (zwei schnelle Klicks), gilt der Titel und der Run ist unbekannt. */
	@Test
	void titleBeatsTheClick() {
		run(350_000);
		long end = t.session.runLog.getLast().at;
		t.onWorldChange(now += 1000);
		t.onCroesus(now += 1000);
		t.onCroesusClick(1, List.of(CroesusTest.at(10, "M7", now - end, now)), 10);
		t.onRunMenu("F5", now += 1000);
		buy();
		assertEquals("F5", t.session.chestLog.getLast().floor);
		assertEquals(0, t.session.chestLog.getLast().run);
		t.onCroesus(now += 1000);
		t.onCroesusClick(1, List.of(CroesusTest.at(10, "F7", now - end, now)), 10);
		t.onRunMenu("M7", now += 1000);
		buy();
		assertEquals("M7", t.session.chestLog.getLast().floor);
	}

	/** Ob der Titel den Master Mode nennt, ist nicht belegt: „The Catacombs - Floor VII“ kann auch zu einem M7-Run gehören. */
	@Test
	void titleWithoutMasterModeFitsTheClick() {
		run(350_000);
		long end = t.session.runLog.getLast().at;
		t.onWorldChange(now += 1000);
		t.onCroesus(now += 1000);
		t.onCroesusClick(1, List.of(CroesusTest.at(10, "M7", now - end, now)), 10);
		t.onRunMenu("F7", now += 1000);
		buy();
		assertEquals("M7", t.session.chestLog.getLast().floor);
		assertEquals(end, t.session.chestLog.getLast().run);
	}

	/** Gerollt, aber nichts gekauft: auch dieser Eintrag kennt seinen Run. */
	@Test
	void rerollWithoutPurchaseKnowsItsRun() {
		run(350_000);
		var o = ChestTest.offer("Bedrock", "5 Coins", "Implosion");
		t.onChestMenu(o, false, now += 1000);
		t.onChestMenu(o, true, now += 500);
		t.onWorldChange(now += 1000);
		assertFalse(t.session.chestLog.getLast().opened);
		assertEquals(t.session.runLog.getLast().at, t.session.chestLog.getLast().run);
	}

	/** Runs aus früheren Sessions stehen auch bei Croesus. */
	@Test
	void croesusFindsRunsOfOlderSessions() {
		run(350_000);
		long at = t.session.runLog.getFirst().at;
		var old = t.session;
		t.past = () -> List.of(old);
		t.resetSession();
		t.onCroesus(now += 3 * 60 * 60_000);
		t.onCroesusClick(1, List.of(CroesusTest.at(10, "M7", now - at, now)), 10);
		t.onRunMenu("M7", now += 100);
		buy();
		assertEquals(at, t.session.chestLog.getLast().run);
	}

	/** Run-Nummern und Croesus gelten je Profil, also merkt sich jeder Run seins. */
	@Test
	void runsKnowTheirProfile() {
		t.profile = "Kiwi";
		run(350_000);
		t.profile = "Lime";
		run(350_000);
		assertEquals(List.of("Kiwi", "Lime"), t.session.runLog.stream().map(r -> r.profile).toList());
		// zwei Stunden später zurück auf Kiwi: bei Croesus liegt nur der ältere
		t.profile = "Kiwi";
		var old = t.session;
		t.past = () -> List.of(old);
		t.resetSession();
		long at = old.runLog.getFirst().at;
		t.onCroesus(now += 2 * 60 * 60_000);
		t.onCroesusClick(1, List.of(CroesusTest.at(10, "M7", now - at, now)), 10);
		t.onRunMenu("M7", now += 100);
		buy();
		assertEquals(at, t.session.chestLog.getLast().run);
	}

	@Test
	void profileMenuSetsRunNumbers() {
		assertTrue(t.onCompletions("M7", 1337));
		assertTrue(t.unsaved);
		assertFalse(t.onCompletions("M7", 1337));
		run(350_000);
		assertEquals(1338, t.session.runLog.getFirst().no);
		assertFalse(t.onCompletions("M7", 1338));
		assertTrue(t.onCompletions("M7", 1345)); // anderswo ohne Mod gespielt
		var look = t.records.readings.getLast();
		assertEquals(7, look.missed());
		assertEquals(now, look.at);
	}

	/** Kismet benutzt, dann Reset, dann gekauft: in jeder Session passen Protokoll und Profit zusammen. */
	@Test
	void resetBetweenKismetAndPurchase() {
		t = new Tracker(null, null, null, null, null, new Valuer(k -> new Quote(1000, 1000, 1000, Double.NaN, Double.NaN)));
		var o = ChestTest.offer("Bedrock", "5 Coins", "Necron's Handle");
		t.onChestMenu(o, false, now);
		t.onChestMenu(o, true, now + 500);
		var old = t.session;
		t.resetSession();
		t.onChestMenu(o, true, now + 1000);
		chat("  BEDROCK CHEST REWARDS");
		for (var s : List.of(old, t.session)) {
			assertFalse(s.chestLog.isEmpty());
			assertEquals(s.profit(), s.chestLog.stream().mapToDouble(e -> e.profit()).sum(), 0.01);
		}
	}
}
