package dev.dungeonprofit;

import dev.dungeonprofit.core.chest.ChestParser;
import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.text.TabLines;
import dev.dungeonprofit.core.text.Text;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Zeilen, die SkyHanni, DragsimUtils, FishMod und Devonian als Testbeispiele oder feste Texte mitliefern. */
class RealLinesTest {
	@Test
	void header() {
		for (String s : new String[]{"§f                        §r§cThe Catacombs §r§8- §r§eFloor VI", "§f                §r§cMaster Mode The Catacombs §r§8- §r§eFloor III",
				"                                 Master Mode The Catacombs - Floor V", "The Catacombs - Entrance"})
			assertTrue(RunLines.header(Text.clean(s)), s);
		for (String s : new String[]{"§r§b[MVP§r§5+§r§b] Chissl§r§f §r§eentered §r§c§lMM§r§c The Catacombs§r§e, §r§eFloor I§r§e!", "(1/2) Bestiary ➜ The Catacombs", "Floor VII"})
			assertFalse(RunLines.header(Text.clean(s)), s);
	}

	@Test
	void sidebar() {
		assertEquals("m4F", RunLines.server(Text.clean("§711/15/24 §8m4F 830,-420")));
		assertEquals("F7", RunLines.floor(Text.clean(" ⏣ The Catacombs (F7)")));
		assertEquals("F7", RunLines.floor(Text.clean("  The Catacombs (F7)")));
		assertNull(RunLines.floor("Dungeon: The Catacombs"));
	}

	@Test
	void end() {
		assertEquals(515_000, RunLines.defeated(Text.clean("☠ Defeated Necron in 08m 35s")).millis());
		assertNull(RunLines.defeated(Text.clean(" ☠ Defeated Bonzo")));
		assertNull(RunLines.defeated(Text.clean(" ☠ Someone disconnected from the Dungeon and became a ghost.")));
		assertNull(RunLines.xp("Mage Milestone ❷: You have dealt 300,000 Total Damage so far! 07s"));
	}

	/** Aus einem öffentlichen Chat-Log vom November 2024: kurz genug steht der Rekord hinter der Zeit, sonst in einer eigenen Zeile. */
	@Test
	void newRecord() {
		var d = RunLines.defeated(Text.clean("§f     §r§c☠ §r§eDefeated §r§cMaxor, Storm, Goldor, and Necron §r§ein §r§a07m 37s"));
		assertEquals(457_000, d.millis());
		assertFalse(d.record());
		assertTrue(RunLines.record(Text.clean("§a§r§f                              §r§d§l§r§d§l(NEW RECORD!)")));
		assertTrue(RunLines.defeated("☠ Defeated Sadan in 04m 35s (NEW RECORD!)").record());
		assertEquals(10_361.9, RunLines.xp(Text.clean("§f               §r§8+§r§310,361.9 Mage Experience §r§b(Team Bonus)")).amount());
		assertEquals(272, RunLines.score(Text.clean("§f                 §r§fTeam Score: §r§a272 §r§f(§r§bS§r§f) §r§d§l(NEW RECORD!)")).score());
		assertFalse(RunLines.record(Text.clean("§f                  §r§fEnemies Killed: §r§a143 §r§d§l(NEW RECORD!)")));
	}

	/** Zeilen vom Oktober 2026 */
	@Test
	void xpLines() {
		assertEquals(239_486, RunLines.cata("+239,486 Catacombs Experience"));
		assertEquals(-1, RunLines.cata("+42,783.3 Berserk Experience (Team Bonus)"));
		var x = RunLines.xp("+42,783.3 Berserk Experience (Team Bonus)");
		assertTrue(x.teamBonus());
		assertEquals(42_783.3, x.amount());
		assertEquals(302, RunLines.score("Team Score: 302 (S+)").score());
	}

	/** Endblock des Nutzers vom 30.12.2026, M7. Was der Mod daraus rechnet, steht in TrackerTest. */
	static final java.util.List<String> USER_XP = java.util.List.of("+718,458 Catacombs Experience", "+513,400 Berserk Experience", "+128,350 Mage Experience (Team Bonus)",
			"+128,350 Healer Experience (Team Bonus)", "+128,350 Tank Experience (Team Bonus)", "+128,350 Archer Experience (Team Bonus)");

	@Test
	void xpLinesOfTheUser() {
		assertEquals(718_458, RunLines.cata(USER_XP.getFirst()));
		assertNull(RunLines.xp(USER_XP.getFirst()));
		for (String l : USER_XP.subList(1, 6)) {
			var x = RunLines.xp(Text.clean("                  §r§8+§r§3" + l.substring(1)));
			assertEquals(!l.contains("Berserk"), x.teamBonus(), l);
			assertEquals(x.teamBonus() ? 128_350 : 513_400, x.amount(), l);
			assertEquals(-1, RunLines.cata(l));
		}
	}

	@Test
	void tab() {
		assertNotNull(TabLines.ownClass(Text.clean("[273] Ovi_1 Ӄ (Mage XXXVI)"), "Ovi_1"));
		assertNotNull(TabLines.ownClass(Text.clean("[393] [YOUTUBE] Remittal Σ♲ (Mage XL)"), "Remittal"));
		assertNotNull(TabLines.ownClass(Text.clean("[300] [MVP++] Someone (Tank L)"), "Someone"));
		assertNull(TabLines.ownClass(Text.clean("[319] Empa_ α (Mage XXXIV)"), "Ovi_1"));
		assertNull(TabLines.ownClass("[319] Empa_ (EMPTY)", "Empa_"));
		assertEquals(new TabLines.Player("Remittal", dev.dungeonprofit.core.rtca.DungeonClass.MAGE), TabLines.player(Text.clean("[393] [YOUTUBE] Remittal Σ♲ (Mage XL)")));
		assertNull(TabLines.player("[319] Empa_ (DEAD)"));
		assertNull(TabLines.player("[319] Empa_ (EMPTY)"));
		assertEquals(new TabLines.Team("Secrets Found", 45), TabLines.team(Text.clean(" Secrets Found: §b45")));
		assertEquals(new TabLines.Team("Team Deaths", 0), TabLines.team(Text.clean("§a§lTeam Deaths: §f0")));
		assertNull(TabLines.team(Text.clean(" Secrets Found: §e87.5%")));
		assertNull(TabLines.ownClass("[319] Empa_ (DEAD)", "Empa_"));
		assertEquals(12, TabLines.unclaimed(Text.clean(" Unclaimed chests: 12")));
	}

	@Test
	void menus() {
		assertEquals(1, ChestParser.croesusPage("(1/3) Croesus"));
		assertEquals(1, ChestParser.croesusPage("Croesus"));
		assertEquals("Bedrock", ChestParser.bought(Text.clean("  BEDROCK CHEST REWARDS")));
		assertNull(ChestParser.bought("PAID CHEST REWARDS")); // Kuudra
		for (String s : new String[]{"The Catacombs - Floor VII", "Master Catacombs - Floor VII", "Catacombs - Floor I"})
			assertTrue(ChestParser.runMenu(s), s);
	}

	@Test
	void privateChatStaysOutOfTheDump() {
		for (String s : new String[]{"§dFrom §b[MVP§c+§b] Someone§7: §7hi", "§dTo §7Someone§7: hey", "§9Party §8> §b[MVP] Someone§f: ready", "§2Guild > §7Someone: hi", "Co-op > Someone: hi", "Officer > A: b"})
			assertTrue(Text.privateChat(Text.clean(s)), s);
		for (String s : new String[]{"§dParty Finder §f> §bGhostsTM §ejoined the dungeon group! (§bArcher Level 9§e)", RunLines.START, "+350,000 Healer Experience", "  BEDROCK CHEST REWARDS"})
			assertFalse(Text.privateChat(Text.clean(s)), s);
	}
}
