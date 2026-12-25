package dev.dungeonprofit;

import dev.dungeonprofit.core.run.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RunTest {
	Stats st;
	Records rec;
	RunTracker t;
	Run last;
	long now;

	RunTracker tracker() {
		return new RunTracker(r -> {
			last = r;
			st.add(r);
			rec.add(r);
		}, (run, down) -> {
			st.runMs += run;
			st.downtimeMs += down;
		});
	}

	@BeforeEach
	void setUp() {
		st = new Stats();
		rec = new Records();
		last = null;
		now = 1_000_000;
		t = tracker();
		t.onFloor("M7");
		t.tick(now);
	}

	void pass(int seconds) {
		for (int i = 0; i < seconds; i++) t.tick(now += 1000);
	}

	/** Block ohne XP-Zeilen: so lange wartet der Tracker noch auf sie */
	void settle() {
		pass(16);
	}

	void start() {
		t.onChat(RunLines.START, now);
	}

	void end(String... lines) {
		for (String l : lines) t.onChat(l, now);
	}

	@Test
	void t1OfficialTimeAndSplus() {
		start();
		pass(600);
		end("Master Mode The Catacombs - Floor VII", "Team Score: 301 (S+)", "☠ Defeated Maxor, Storm, Goldor and Necron in 10m 08s",
				"> EXTRA STATS <", "+1,021,979.3 Catacombs Experience", "+671,543 Berserk Experience", "+167,885.8 Archer Experience (Team Bonus)");
		pass(3);
		assertEquals(608_000, last.millis);
		assertTrue(last.sPlus() && last.completed);
		assertEquals("Berserk", last.played.label);
		assertEquals(2, last.xp.size());
		assertEquals(608_000, rec.get("M7"));
		assertFalse(rec.exact("M7"));
	}

	@Test
	void t2NewRecordBeatsStored() {
		rec.best.put("M7", 200_000L);
		start();
		pass(300);
		end("Team Score: 285 (S)", "☠ Defeated Sadan in 04m 35s (NEW RECORD!)");
		settle();
		assertFalse(last.sPlus());
		assertEquals(275_000, rec.get("M7"));
		assertTrue(rec.exact("M7"));
	}

	/** Auf F7 und M7 ist die Zeile mit allen Boss-Namen zu lang, „(NEW RECORD!)“ steht dann allein darunter (Chat-Log vom November 2024). */
	@Test
	void recordOnItsOwnLine() {
		rec.best.put("M7", 200_000L);
		start();
		pass(457);
		end("The Catacombs - Floor VII", "", "Team Score: 305 (S+)", "☠ Defeated Maxor, Storm, Goldor, and Necron in 07m 37s", "(NEW RECORD!)",
				"> EXTRA STATS <", "+59,780 Catacombs Experience", "+41,447.5 Archer Experience");
		pass(3);
		assertTrue(last.record);
		assertEquals(457_000, rec.get("M7"));
		assertTrue(rec.exact("M7"));
	}

	/** Schneller als die gespeicherte Bestzeit, aber ohne Rekord-Meldung: dazwischen war der Spieler ohne die Mod noch schneller. */
	@Test
	void fasterWithoutRecordIsOpenAgain() {
		rec.set("M7", 320_000);
		start();
		pass(300);
		end("Team Score: 301 (S+)", "☠ Defeated Maxor, Storm, Goldor, and Necron in 05m 20s", "+100 Mage Experience");
		pass(3);
		assertTrue(rec.exact("M7"));
		start();
		pass(300);
		end("Team Score: 301 (S+)", "☠ Defeated Maxor, Storm, Goldor, and Necron in 05m 00s", "+100 Mage Experience");
		pass(3);
		assertEquals(300_000, rec.get("M7"));
		assertFalse(rec.exact("M7"));
	}

	/** Ohne lesbare Zeit zählt der Run, aber die selbst gestoppte wird nie zur Bestzeit. */
	@Test
	void noTimeNoBestTime() {
		start();
		pass(300);
		end("Team Score: 301 (S+)", "☠ Defeated Maxor, Storm, Goldor, and Necron in 0s", "(NEW RECORD!)", "+100 Mage Experience");
		pass(3);
		assertTrue(last.completed && last.millis >= 300_000);
		assertEquals(-1, rec.get("M7"));
	}

	/** Im selben Block stehen auch Bestmarken für Score, Schaden und Gegner: das sind keine Bestzeiten. */
	@Test
	void otherRecordsAreNoBestTime() {
		start();
		pass(457);
		end("Team Score: 305 (S+) (NEW RECORD!)", "☠ Defeated Maxor, Storm, Goldor, and Necron in 07m 37s", "> EXTRA STATS <", "+41,447.5 Archer Experience",
				"Total Damage as Archer: 12,345,678,901", "(NEW RECORD!)", "Enemies Killed: 143 (NEW RECORD!)");
		pass(3);
		assertFalse(last.record || rec.exact("M7"));
		start();
		pass(100);
		end("Team Score: 120 (C)", "(NEW RECORD!)");
		settle();
		assertFalse(last.record || last.completed);
	}

	@Test
	void t3Failed() {
		start();
		pass(100);
		end("Master Mode The Catacombs - Floor VII", "Team Score: 120 (C)");
		settle();
		assertEquals(0, st.runs());
		assertEquals(1, st.failed());
	}

	@Test
	void t4SecondBlockIgnored() {
		start();
		pass(300);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 05m 00s", "+100 Mage Experience");
		pass(10);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 05m 00s", "+100 Mage Experience");
		pass(10);
		assertEquals(1, st.runs());
	}

	@Test
	void t5Seconds() {
		assertEquals(58_000, RunLines.defeated("☠ Defeated Bonzo in 58s").millis());
	}

	void fiveMinuteRun() {
		start();
		pass(300);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 05m 00s");
	}

	@Test
	void t6Downtime() {
		fiveMinuteRun();
		pass(120);
		fiveMinuteRun();
		assertEquals(600_000, st.runMs);
		assertEquals(120_000, st.downtimeMs);
	}

	@Test
	void t7DowntimeCapped() {
		fiveMinuteRun();
		pass(40 * 60);
		fiveMinuteRun();
		assertEquals(20 * 60_000, st.totalMs());
		assertEquals(10 * 60_000, st.downtimeMs);
	}

	@Test
	void t8NoDowntimeBeforeFirstRun() {
		pass(600);
		assertEquals(0, st.totalMs());
	}

	/** Gemeldet am 23.12.2026: Mit der Party im Party Finder des Dungeon Hub stand die Uhr. Vor dem ersten Run lief sie dort gar nicht. */
	@Test
	void hubCountsBeforeFirstRun() {
		t.onArea(true);
		pass(90);
		assertEquals(90_000, st.downtimeMs);
		t.onArea(false); // andere Insel: dort erst ab dem ersten Run
		pass(300);
		assertEquals(90_000, st.downtimeMs);
		t.onArea(true);
		pass(30);
		fiveMinuteRun();
		assertEquals(120_000, st.downtimeMs);
		assertEquals(300_000, st.runMs);
	}

	/** … und nach einem Run höchstens 10 min. Jetzt zählen die 10 min ab dem letzten Lebenszeichen. */
	@Test
	void downtimeRunsWhileThePlayerIsActive() {
		fiveMinuteRun();
		for (int i = 0; i < 25; i++) {
			t.onActivity();
			pass(60);
		}
		assertEquals(25 * 60_000, st.downtimeMs);
		assertFalse(t.paused());
		pass(20 * 60);
		assertEquals(34 * 60_000, st.downtimeMs);
		assertTrue(t.paused());
		t.onActivity();
		pass(60);
		assertEquals(35 * 60_000, st.downtimeMs);
		assertEquals(300_000, st.runMs);
	}

	@Test
	void t9Stopped() {
		fiveMinuteRun();
		pass(60);
		t.setStopped(true);
		pass(180);
		t.setStopped(false);
		pass(60);
		assertEquals(120_000, st.downtimeMs);
	}

	@Test
	void t10LeftRunFails() {
		start();
		pass(120);
		t.onWorldChange(now);
		pass(599);
		assertEquals(0, st.failed());
		assertFalse(t.running());
		pass(2);
		assertEquals(1, st.failed());
		assertEquals(120_000, last.millis);
		assertEquals(120_000, st.runMs);
		assertEquals(600_000, st.downtimeMs);
		assertFalse(t.running());
	}

	@Test
	void reconnectKeepsRun() {
		start();
		pass(120);
		t.onWorldChange(now);
		pass(20);
		t.onFloor("M7");
		pass(160);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 05m 00s");
		settle();
		assertEquals(1, st.runs());
	}

	@Test
	void t11Rates() {
		st.runMs = 262 * 60_000;
		st.downtimeMs = 48 * 60_000;
		assertEquals(10.84, st.perHour(56, true), 0.01);
		assertTrue(Double.isNaN(new Stats().perHour(1, true)));
	}

	@Test
	void t12OrderDoesNotMatter() {
		start();
		pass(300);
		end("☠ Defeated Necron in 05m 00s", "+100 Mage Experience", "Team Score: 301 (S+)");
		pass(3);
		assertTrue(last.sPlus() && last.completed && last.xp.size() == 1);
	}

	@Test
	void sleepDoesNotCount() {
		start();
		pass(60);
		t.tick(now += 3_600_000);
		assertEquals(60_000, st.runMs);
	}

	@Test
	void floors() {
		assertEquals("M7", RunLines.floor(" ⏣ The Catacombs (M7)"));
		assertNull(RunLines.floor("Dungeon Hub"));
		assertNull(RunLines.xp("+0 Experience (No Class Milestone Reached)"));
		assertNull(RunLines.xp("+1,021,979.3 Catacombs Experience"));
	}

	@Test
	void otherServerFailsOldRunOnOldFloor() {
		t.onFloor("M7", "m1AA", now);
		start();
		pass(60);
		t.onWorldChange(now);
		pass(10);
		t.onFloor("M6", "m2BB", now);
		assertFalse(t.running());
		assertEquals("M7", last.floor);
		start();
		pass(300);
		end("Team Score: 301 (S+)", "☠ Defeated Sadan in 05m 00s");
		settle();
		assertEquals("M6", last.floor);
		assertEquals(1, st.runs());
		assertEquals(1, st.failed());
	}

	@Test
	void sameFloorOtherServerIsNewRun() {
		t.onFloor("M7", "m1AA", now);
		start();
		pass(60);
		t.onWorldChange(now);
		pass(5);
		t.onFloor("M7", "m2BB", now);
		assertFalse(t.running());
	}

	@Test
	void tabAndServer() {
		assertEquals("m123AB", RunLines.server("12/22/26 m123AB 730,420"));
		assertNull(RunLines.server("Cleared: 45% (123)"));
		assertEquals("Mango", dev.dungeonprofit.core.text.TabLines.profile("Profile: Mango ♲"));
		assertEquals(12, dev.dungeonprofit.core.text.TabLines.unclaimed("Unclaimed chests: 12"));
		var c = dev.dungeonprofit.core.text.TabLines.ownClass("[393] velo02 ❤ (Mage XL)", "velo02");
		assertEquals("Mage", c.clazz().label);
		assertNull(dev.dungeonprofit.core.text.TabLines.ownClass("[393] other (Mage XL)", "velo02"));
		assertNotNull(dev.dungeonprofit.core.text.TabLines.ownClass("[393] velo02 (Mage XL)", "velo02"));
	}

	@Test
	void secondMortLineOnSameServerKeepsRun() {
		t.onFloor("M7", "m1AA", now);
		start();
		pass(100);
		start();
		pass(200);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 05m 00s", "+100 Mage Experience");
		pass(2);
		assertEquals(1, st.runs());
		assertEquals(0, st.failed());
		assertEquals(300_000, st.runMs);
	}

	/** XP-Zeilen kommen manchmal Sekunden nach „Defeated“. */
	@Test
	void lateXpStillCounts() {
		start();
		pass(300);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 05m 00s");
		pass(9);
		end("+239,486 Catacombs Experience", "+42,783.3 Berserk Experience (Team Bonus)", "+171,133 Healer Experience");
		pass(2);
		assertEquals(239_486, last.cata);
		assertEquals(2, last.xp.size());
		assertEquals("Healer", last.played.label);
		assertEquals(239_486, st.cata);
		assertEquals(171_133, st.xp.get(last.played));
	}

	void say(int secondsLater, String line) {
		pass(secondsLater);
		t.onChat(line, now);
	}

	@Test
	void splitsMasterSeven() {
		st.log = true;
		start();
		say(25, "The BLOOD DOOR has been opened!");
		say(1, "[BOSS] The Watcher: Congratulations, you made it through the Entrance.");
		say(50, "[BOSS] The Watcher: You have proven yourself. You may pass.");
		say(5, "[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
		say(3, "[BOSS] Maxor: I'VE BEEN TOLD I COULD HAVE A BIT OF FUN WITH YOU.");
		say(12, "[BOSS] Storm: Pathetic Maxor, just like expected.");
		say(48, "[BOSS] Goldor: Who dares trespass into my domain?");
		say(45, "The Core entrance is opening!");
		say(9, "[BOSS] Necron: You went further than any human before, congratulations.");
		say(19, "[BOSS] Necron: All this, for nothing...");
		say(4, "[BOSS] Wither King: You... again?");
		say(35, "Master Mode The Catacombs - Floor VII");
		end("Team Score: 305 (S+)", "☠ Defeated Maxor, Storm, Goldor, Necron, and Wither King in 04m 16s", "+100 Mage Experience");
		pass(2);
		assertEquals("{Blood rush=25000, Camp=51000, Portal=5000, Boss entry=81000, Maxor=15000, Storm=48000, Terminals=45000, Goldor=9000, Necron=19000, Dragons=39000}",
				last.splits.toString());
		assertTrue(Splits.ORDER.containsAll(last.splits.keySet()));
		assertEquals(last.splits, st.runLog.getFirst().splits);
		assertEquals(25_000, rec.split("M7", "Blood rush"));
		assertEquals(-1, rec.split("F7", "Blood rush"));
		// schnellerer Abschnitt in einem langsameren Run zählt, ein gescheiterter Run nicht
		start();
		say(20, "The BLOOD DOOR has been opened!");
		say(900, "Team Score: 305 (S+)");
		end("☠ Defeated Maxor, Storm, Goldor, Necron, and Wither King in 15m 20s", "+100 Mage Experience");
		pass(2);
		start();
		say(3, "The BLOOD DOOR has been opened!");
		say(3, "Team Score: 5 (D)");
		settle();
		assertEquals(20_000, rec.split("M7", "Blood rush"));
		assertEquals(51_000, rec.split("M7", "Camp"));
		assertTrue(st.runLog.getFirst().sPlus());
	}

	@Test
	void splitsOtherFloors() {
		t.onFloor("F7");
		start();
		say(40, "[BOSS] The Watcher: Things feel a little more roomy now, eh?");
		say(60, "[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
		say(200, "[BOSS] Necron: You went further than any human before, congratulations.");
		say(30, "Team Score: 300 (S+)");
		end("☠ Defeated Maxor, Storm, Goldor, and Necron in 05m 30s", "+100 Mage Experience");
		pass(2);
		// ohne „You may pass“ kein Camp/Portal, ohne Storm und Goldor nur, was sicher ist
		assertEquals("{Blood rush=40000, Boss entry=100000, Necron=30000}", last.splits.toString());
		t.onFloor("M6");
		start();
		say(60, "[BOSS] Sadan: So you made it all the way here... Now you wish to defy me? Sadan?!");
		say(50, "[BOSS] Sadan: ENOUGH!");
		say(20, "[BOSS] Sadan: You did it. I understand now, you have earned my respect.");
		say(10, "Team Score: 300 (S+)");
		end("☠ Defeated Sadan in 02m 20s", "+100 Mage Experience");
		pass(2);
		assertEquals("{Boss entry=60000, Terracottas=50000, Giants=20000, Sadan=10000}", last.splits.toString());
		// zweiter Run ohne jede Zeile: nichts vom letzten übrig
		start();
		pass(60);
		end("Team Score: 300 (S+)", "☠ Defeated Sadan in 01m 00s", "+100 Mage Experience");
		pass(2);
		assertTrue(last.splits.isEmpty());
	}

	@Test
	void teamNumbersFromTab() {
		st.log = true;
		var line = (java.util.function.Consumer<String>) l -> {
			var x = dev.dungeonprofit.core.text.TabLines.team(l);
			if (x != null) t.onTab(x);
		};
		line.accept("Secrets Found: 99"); // Rest der alten Tab-Liste vor dem Start
		start();
		line.accept("Team Deaths: 0");
		pass(100);
		line.accept("Secrets Found: 45");
		line.accept("Secrets Found: 87.5%");
		line.accept("Crypts: 5");
		line.accept("Team Deaths: 2");
		pass(100);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 03m 20s", "+100 Mage Experience");
		pass(2);
		line.accept("Team Deaths: 7"); // nach dem Run zählt nichts mehr
		var e = st.runLog.getFirst();
		assertEquals(45, e.secrets);
		assertEquals(5, e.crypts);
		assertEquals(2, e.deaths);
		start();
		pass(100);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 01m 40s", "+100 Mage Experience");
		pass(2);
		assertEquals(-1, st.runLog.getLast().deaths);
	}

	/** Spiel stürzt mitten im Run ab, Reconnect, Run zu Ende: zählt mit der offiziellen Zeit, EXTRA STATS danach nicht noch einmal. */
	@Test
	void restartDuringRun() {
		t.onWorldChange(now);
		t.onFloor("M7", "m1AA", now);
		start();
		pass(100);
		t = tracker(); // Neustart: alles vergessen
		now += 90_000;
		t.onWorldChange(now);
		pass(5);
		t.onFloor("M7", "m1AA", now);
		pass(95);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 04m 50s", "+100 Mage Experience");
		pass(2);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 04m 50s", "+100 Mage Experience");
		pass(20);
		assertEquals(1, st.runs());
		assertEquals(290_000, last.millis);
		assertEquals(200_000, st.runMs); // 100 s vor dem Absturz, 100 s danach
		assertEquals(22_000, st.downtimeMs);
	}

	/** In der Lobby des nächsten Dungeons noch EXTRA STATS des letzten Runs angeklickt: kein neuer Run. */
	@Test
	void extraStatsInTheNextLobby() {
		String[] block = {"Team Score: 301 (S+)", "☠ Defeated Necron in 05m 00s", "+100 Mage Experience"};
		t.onFloor("M7", "m1AA", now);
		start();
		pass(300);
		end(block);
		pass(20);
		t.onWorldChange(now);
		pass(10);
		t.onFloor("M7", "m2BB", now);
		pass(10);
		end(block);
		pass(20);
		assertEquals(1, st.runs());
		assertEquals(300_000, st.runMs);
		assertEquals(60_000, st.downtimeMs);
		start();
		pass(300);
		end(block); // zufällig dieselbe Zeit, aber mit gesehenem Anfang
		pass(2);
		assertEquals(2, st.runs());
		assertEquals(600_000, st.runMs);
	}

	/** Reconnect dauert Minuten: der Run läuft weiter und die Zeit zählt als Laufzeit. */
	@Test
	void slowReconnect() {
		t.onFloor("M7", "m1AA", now);
		start();
		pass(100);
		t.onWorldChange(now);
		pass(120);
		t.onWorldChange(now); // über die Lobby
		pass(60);
		assertEquals(180_000, st.downtimeMs);
		t.onFloor("M7", "m1AA", now);
		assertEquals(0, st.downtimeMs);
		pass(20);
		end("Team Score: 301 (S+)", "☠ Defeated Necron in 05m 00s", "+100 Mage Experience");
		pass(2);
		assertEquals(1, st.runs());
		assertEquals(0, st.failed());
		assertEquals(300_000, st.runMs);
	}

	/**
	 * 3.000 zufällige Runs gegen eine unabhängige Buchführung: geschafft, gescheitert, verlassen, Reconnect, Absturz mit Neustart,
	 * doppelte Mort-Zeile, EXTRA STATS geklickt, späte XP-Zeilen, lange Pausen mit und ohne Lebenszeichen, sofort der nächste Run.
	 */
	@Test
	void thousandsOfRandomRuns() {
		java.util.Random r = new java.util.Random(11);
		st.log = true;
		String[] floors = {"M7", "M6", "F7", "M5"};
		java.util.Map<String, int[]> count = new java.util.HashMap<>();
		long running = 0, down = 0, sum = 0, idleFrom = -1, unseen = 0; // idleFrom: letztes Lebenszeichen seit dem letzten Run
		int done = 0, sPlus = 0, failed = 0;
		double xp = 0;
		String[] lastBlock = null;
		for (int i = 0; i < 3_000; i++) {
			String floor = floors[r.nextInt(4)], server = "m" + i + "AB";
			// Weg in den Dungeon, manchmal über den Hub; erst nach dem Laden zeigt die Sidebar Floor und Server
			for (int k = r.nextInt(2); k >= 0; k--) {
				t.onWorldChange(now);
				pass(1 + r.nextInt(r.nextInt(20) == 0 ? 1500 : 120));
				if (idleFrom >= 0 && r.nextInt(3) == 0) {
					t.onActivity();
					down += Math.min(now - idleFrom, 600_000);
					idleFrom = now;
				}
			}
			t.onFloor(floor, server, now);
			if (lastBlock != null && r.nextInt(5) == 0) end(lastBlock); // EXTRA STATS erst in der nächsten Lobby
			pass(1 + r.nextInt(30));
			if (idleFrom >= 0) down += Math.min(now - idleFrom, 600_000);
			start();
			long begin = now;
			int seconds = 30 + r.nextInt(600), at = r.nextInt(seconds);
			pass(at);
			if (r.nextInt(8) == 0) start(); // dieselbe Zeile noch einmal
			boolean restart = false;
			if (r.nextInt(6) == 0) {
				restart = r.nextInt(3) == 0;
				t.onWorldChange(now);
				int away = 1 + r.nextInt(r.nextInt(4) == 0 ? 590 : 50);
				if (restart) {
					t = tracker();
					now += away * 1000L; // Spiel ist zu, keine Ticks
					t.onWorldChange(now);
					begin += away * 1000L;
					unseen += away * 1000L;
				} else {
					pass(away / 2);
					if (r.nextBoolean()) t.onWorldChange(now);
					pass(away - away / 2);
				}
				seconds = Math.max(seconds, at + away + 1);
				at += away;
				t.onFloor(floor, server, now);
			}
			pass(seconds - at);
			running += now - begin;
			idleFrom = now;
			int[] c = count.computeIfAbsent(floor, k -> new int[2]);
			int kind = r.nextInt(10);
			if (kind == 0 && !restart) { // verlassen und nicht zurückgekommen
				c[1]++;
				failed++;
				continue;
			}
			boolean ok = kind > 1 || restart, plus = r.nextInt(4) != 0;
			end("Master Mode The Catacombs - Floor VII", "Team Score: 305 (" + (ok && plus ? "S+" : "S") + ")");
			if (ok) {
				lastBlock = new String[]{"Team Score: 305 (" + (plus ? "S+" : "S") + ")", String.format("☠ Defeated Someone in %02dm %02ds", seconds / 60, seconds % 60), "+400 Mage Experience"};
				end(lastBlock[1]);
			}
			pass(r.nextInt(13));
			end("+1,000 Catacombs Experience", "+400 Mage Experience", "+100 Tank Experience (Team Bonus)");
			pass(2);
			if (r.nextInt(3) == 0) end("Team Score: 305 (S+)", "☠ Defeated Someone in 01m 00s", "+400 Mage Experience"); // EXTRA STATS
			xp += 400;
			if (ok) {
				c[0]++;
				done++;
				sum += seconds * 1000L;
				if (plus) sPlus++;
			} else {
				c[1]++;
				failed++;
			}
		}
		t.onWorldChange(now);
		pass(700);
		down += Math.min(now - idleFrom, 600_000);
		assertEquals(done, st.runs());
		assertEquals(failed, st.failed());
		assertEquals(sPlus, st.sPlus());
		count.forEach((f, c) -> assertArrayEquals(c, new int[]{st.floors.get(f).runs, st.floors.get(f).failed}, f));
		assertEquals(running, st.runMs);
		assertEquals(down, st.downtimeMs);
		assertEquals(sum, st.floors.values().stream().mapToLong(f -> f.sumMs).sum());
		assertEquals(xp, st.xp.get(dev.dungeonprofit.core.rtca.DungeonClass.MAGE), 0.1);
		var rep = new dev.dungeonprofit.core.log.Report(java.util.List.of(st), null, 0);
		assertEquals(done, rep.done.size());
		assertEquals(sum / done, rep.average());
		// Laufzeit aller Runs im Protokoll = Uhr des Panels, nur die Zeit bei geschlossenem Spiel fehlt dort
		assertEquals(running + unseen, rep.runs.stream().mapToLong(e -> e.ms).sum());
		assertTrue(unseen > 0 && failed > 300);
	}

	/** EXTRA STATS des letzten Runs erst angeklickt, als der nächste schon läuft: der laufende Run geht weiter, samt Splits. */
	@Test
	void extraStatsWhileTheNextRunIsRunning() {
		String[][] orders = {{"Team Score: 301 (S+)", "☠ Defeated Necron in 05m 00s", "+100 Mage Experience"},
				{"☠ Defeated Necron in 05m 00s", "Team Score: 301 (S+)", "+100 Mage Experience"}};
		for (String[] block : orders) {
			setUp();
			t.onFloor("M7", "m1AA", now);
			start();
			pass(300);
			end(block);
			pass(20);
			t.onWorldChange(now);
			t.onFloor("M7", "m2BB", now);
			start();
			say(20, "The BLOOD DOOR has been opened!");
			pass(20);
			end(block);
			assertTrue(t.running());
			pass(20);
			assertEquals(1, st.runs());
			pass(200);
			end("Team Score: 301 (S+)", "☠ Defeated Necron in 04m 20s", "+100 Mage Experience");
			pass(2);
			assertEquals(2, st.runs());
			assertEquals(0, st.failed());
			assertEquals(560_000, st.runMs);
			assertEquals(260_000, last.millis);
			assertEquals(20_000, last.splits.get("Blood rush"));
		}
	}

	/** Auch EXTRA STATS eines gescheiterten Runs (ohne „Defeated“) sind in der nächsten Lobby kein weiterer Run. */
	@Test
	void extraStatsOfFailedRunInTheNextLobby() {
		t.onFloor("M7", "m1AA", now);
		start();
		pass(100);
		end("Team Score: 120 (C)");
		settle();
		t.onWorldChange(now);
		t.onFloor("M7", "m2BB", now);
		pass(10);
		end("Team Score: 120 (C)");
		settle();
		assertEquals(1, st.failed());
		assertEquals(100_000, st.runMs);
	}
}
