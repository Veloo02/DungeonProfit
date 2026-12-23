package dev.dungeonprofit;

import dev.dungeonprofit.core.*;
import dev.dungeonprofit.core.chest.Valuer;
import dev.dungeonprofit.core.event.Mayor;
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

	void chat(String l) {
		t.onChat(l, l, now);
	}

	void levels(double healer) {
		for (DungeonClass c : DungeonClass.values()) t.classes.set(c, ClassXp.xpAt(c == DungeonClass.HEALER ? healer : 50), true);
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
		assertEquals("AVG 4:40 PB <4:40", row("runtime")); // ohne „NEW RECORD!“ war er früher schon schneller
		assertTrue(Panel.tooltip("runtime", t, t.session, true, now).stream().anyMatch(r -> r.value().getFirst().text().equals("/dgp pb M7 m:ss")));
		t.records.set("M7", 238_000);
		assertEquals("AVG 4:40 PB 3:58", row("runtime"));
		assertEquals("100% (6/6)", row("splus"));
		assertEquals("32m (5m DT)", row("time"));
		// 116,25 Mio. − 6 × 350k = 114,15 Mio. → 327
		assertEquals("H 327", row("rtca"));
		assertNull(Panel.badge(t, now));
		assertTrue(t.classes.average() < 50);
	}

	@Test
	void derpyShrinksRtcaAndEndsWithTerm() {
		levels(49);
		for (int i = 0; i < 6; i++) run(350_000);
		t.setMayor(DERPY, now + 3_600_000);
		assertEquals("H 218 (+50%)", row("rtca"));
		assertEquals("XP +50%", Panel.badge(t, now).text());
		assertTrue(Panel.tooltip("rtca", t, t.session, true, now).stream().anyMatch(r -> r.label().equals("Without event") && r.value().getFirst().text().equals("327 runs")));
		now += 3_600_001;
		assertEquals("H 327", row("rtca"));
	}

	@Test
	void unknownEventIsShown() {
		levels(45);
		for (int i = 0; i < 6; i++) run(350_000);
		run(525_000);
		run(525_000);
		assertTrue(row("rtca").endsWith("(+50%)"), row("rtca"));
		run(350_000);
		assertFalse(row("rtca").contains("%"));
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
		assertEquals("Paul", Panel.badge(t, now).text());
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

	@Test
	void panelOnlyBetweenRunsAndInHub() {
		assertFalse(Panel.visible(true, true, true, false, true)); // im Run
		assertTrue(Panel.visible(true, true, true, false, false)); // nach dem Run, noch im Dungeon
		assertTrue(Panel.visible(true, true, true, true, false)); // Dungeon Hub
		assertTrue(Panel.visible(true, true, true, true, true)); // Run verlassen, im Hub
		assertFalse(Panel.visible(true, true, false, false, false)); // andere Insel
		assertTrue(Panel.visible(true, false, true, false, true)); // Schalter aus: auch im Run
		assertFalse(Panel.visible(false, true, false, false, true));
	}

	@Test
	void chestLimitBadge() {
		t.setMayor(PAUL, now + 1000);
		t.unclaimed = 54;
		assertEquals("Paul", Panel.badge(t, now).text());
		t.unclaimed = 55;
		assertEquals("55/60 chests", Panel.badge(t, now).text());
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
