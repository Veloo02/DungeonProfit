package dev.dungeonprofit;

import dev.dungeonprofit.core.chest.*;
import dev.dungeonprofit.core.price.*;
import dev.dungeonprofit.core.run.Stats;
import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ChestTest {
	static final Map<String, Double> P = Map.of("Recombobulator 3000", 9_760_000d, "ESSENCE_WITHER", 2_000d, "Enchanted Book (Legion I)", 1_960_000d,
			"KISMET_FEATHER", 1_500_000d, "DUNGEON_CHEST_KEY", 430_000d, "Necron's Handle", 409_000_000d);
	Stats s;
	ChestTracker t;

	@BeforeEach
	void setUp() {
		s = new Stats();
		Valuer v = new Valuer(k -> P.containsKey(k) ? new Quote(P.get(k), P.get(k), P.get(k), Double.NaN, Double.NaN) : Quote.NONE);
		v.bazaarTax = 0;
		t = new ChestTracker(v);
	}

	static ChestOffer offer(String type, String cost, String... items) {
		List<String> lore = new ArrayList<>(List.of("§7Contents"));
		lore.addAll(List.of(items));
		lore.addAll(List.of("", "§7Cost"));
		lore.addAll(List.of(cost.split("\\|")));
		lore.addAll(List.of("", "§eClick to open!"));
		return ChestParser.parse(type, lore);
	}

	void buy(ChestOffer o) {
		t.onMenu(o, false, 0, s);
		t.onChat("  §6§l" + o.type().toUpperCase() + " CHEST REWARDS", 1000, s);
	}

	@Test
	void p1() {
		buy(offer("Obsidian", "§61,000,000 Coins", "§6Recombobulator 3000", "§dWither Essence §8x30"));
		assertEquals(8_820_000, s.profit(), 1);
		assertEquals(1, s.chests);
	}

	@Test
	void p2LookingIsFree() {
		t.onMenu(offer("Obsidian", "1,000,000 Coins", "Recombobulator 3000"), false, 0, s);
		assertTrue(s.isEmpty());
	}

	@Test
	void p3CannotAfford() {
		t.onMenu(offer("Obsidian", "1,000,000 Coins", "Recombobulator 3000"), false, 0, s);
		t.onChat("§cYou cannot afford this!", 10, s);
		assertTrue(s.isEmpty());
	}

	@Test
	void p4p5FreeChest() {
		buy(offer("Wood", "§aFREE", "§fEnchanted Book (§d§lLegion I§f)", "§dWither Essence"));
		assertEquals(1_962_000, s.profit(), 1);
	}

	@Test
	void p6KismetWithoutBuying() {
		var o = offer("Bedrock", "2,000,000 Coins", "Recombobulator 3000");
		t.onMenu(o, false, 0, s);
		t.onMenu(o, true, 2000, s);
		t.onMenu(o, true, 3000, s);
		assertEquals(-1_500_000, s.profit(), 1);
		assertEquals(1, s.kismets);
	}

	@Test
	void rerolledChestOfOtherRunIsNoKismet() {
		var o = offer("Bedrock", "2,000,000 Coins", "Recombobulator 3000");
		t.onMenu(o, false, 0, s);
		t.onOtherRun();
		t.onMenu(o, true, 2000, s);
		assertEquals(0, s.kismets);
	}

	@Test
	void p7Key() {
		buy(offer("Gold", "250,000 Coins|§9Dungeon Chest Key", "Enchanted Book (Legion I)"));
		assertEquals(1_280_000, s.profit(), 1);
	}

	@Test
	void p8PaulPrice() {
		buy(offer("Obsidian", "800,000 Coins", "Recombobulator 3000"));
		assertEquals(8_960_000, s.profit(), 1);
	}

	@Test
	void p9Deleted() {
		buy(offer("Bedrock", "100,000,000 Coins", "Necron's Handle"));
		t.onChat("§c§lWOMP WOMP! §eYou just §c§lDELETED §ea §6Necron's Handle§e!", 1500, s);
		assertEquals(-100_000_000, s.profit(), 1);
	}

	@Test
	void p10DoubledEvenIfMessageComesFirst() {
		var o = offer("Bedrock", "100,000,000 Coins", "Necron's Handle");
		t.onMenu(o, false, 0, s);
		t.onChat("§a§lJACKPOT! §eYou just §a§lDOUBLED §ea §6Necron's Handle§e!", 900, s);
		t.onChat("  BEDROCK CHEST REWARDS", 1000, s);
		assertEquals(718_000_000, s.profit(), 1);
	}

	@Test
	void p11RareRewardLineIgnored() {
		buy(offer("Bedrock", "100,000,000 Coins", "Necron's Handle"));
		t.onChat("§6§lRARE REWARD! §bvelo02 §efound a §6Necron's Handle §ein their Bedrock Chest§e!", 1200, s);
		assertEquals(309_000_000, s.profit(), 1);
	}

	@Test
	void p12UnknownItem() {
		buy(offer("Wood", "FREE", "Foo Relic"));
		assertEquals(0, s.profit(), 1);
		assertEquals(1L, s.unpriced.get("Foo Relic"));
	}

	@Test
	void withoutMenuFallsBackToChat() {
		for (String l : List.of("  WOOD CHEST REWARDS", "    Recombobulator 3000", "    Wither Essence x8", "")) t.onChat(l, 5, s);
		assertEquals(9_776_000, s.profit(), 1);
		t.onChat("    Recombobulator 3000", 6, s);
		assertEquals(9_776_000, s.profit(), 1);
	}

	@Test
	void keysAndTitles() {
		assertEquals("SHARD_APEX_DRAGON", ChestParser.reward("§6Apex Dragon Shard §8x1").key());
		assertEquals("LVL_1_EPIC_SPIRIT", ChestParser.reward("§7[Lvl 1] §5Spirit").key());
		assertEquals("LVL_1_LEGENDARY_SPIRIT", ChestParser.reward("§7[Lvl 1] §6Spirit").key());
		assertEquals("Shadow Fury", ChestParser.reward("§6Shadow Fury §6✪✪✪").key());
		assertEquals("Bedrock", ChestParser.chestTitle("Bedrock"));
		assertNull(ChestParser.chestTitle("Large Chest"));
		assertEquals(1, ChestParser.croesusPage("(1/3) Croesus"));
		assertTrue(ChestParser.runMenu("Master Catacombs - Floor VII"));
		assertEquals("ENCHANTMENT_ULTIMATE_NO_PAIN_NO_GAIN_1", ItemIds.guessId("Enchanted Book (No Pain No Gain I)").orElseThrow());
		assertEquals("ENCHANTMENT_THUNDERLORD_7", ItemIds.guessId("Enchanted Book (Thunderlord VII)").orElseThrow());
	}

	@Test
	void instantSellZeroStaysZero() {
		Valuer v = new Valuer(k -> new Quote(29_068, 0, 29_068, Double.NaN, Double.NaN));
		assertEquals(0, v.income("x"));
		v.sellOffer = true;
		assertEquals(28_777, v.income("x"), 1);
	}

	/** Zufällige Abläufe gegen eine unabhängige Rechnung: Ansehen, Reroll, Kauf mit/ohne Key, Helm, zweite Truhe, Kauf ohne gesehenes Menü. */
	@Test
	void ledgerMatchesIndependentSum() {
		Random r = new Random(7);
		List<String> names = List.of("Recombobulator 3000", "Wither Essence", "Enchanted Book (Legion I)", "Necron's Handle", "Unknown Thing");
		double want = 0, logged = 0;
		int chests = 0, keys = 0, kismets = 0;
		long now = 0;
		s.log = true;
		for (int i = 0; i < 20_000; i++) {
			now += 200_000;
			t.onOtherRun(s);
			logged += s.chestLog.stream().mapToDouble(e -> e.profit()).sum();
			s.chestLog.clear();
			List<String> pick = new ArrayList<>(names);
			Collections.shuffle(pick, r);
			pick = pick.subList(0, 1 + r.nextInt(4));
			Map<String, Integer> amount = new HashMap<>();
			String[] lore = new String[pick.size()];
			double value = 0;
			for (int k = 0; k < lore.length; k++) {
				String n = pick.get(k);
				int a = n.endsWith("Essence") ? 1 + r.nextInt(120) : 1;
				amount.put(n, a);
				lore[k] = a > 1 ? "§d" + n + " §8x" + a : "§6" + n;
				value += a * P.getOrDefault(n.equals("Wither Essence") ? "ESSENCE_WITHER" : n, 0d);
			}
			boolean key = r.nextInt(4) == 0, reroll = r.nextInt(5) == 0, menu = r.nextInt(10) != 0;
			long coins = 1000L * r.nextInt(10_000);
			String type = r.nextBoolean() ? "Bedrock" : "Obsidian";
			ChestOffer o = offer(type, (coins == 0 ? "FREE" : String.format(Locale.ROOT, "%,d Coins", coins)) + (key ? "|§9Dungeon Chest Key" : ""), lore);
			int kismetLine = r.nextInt(3); // vor dem neuen Menü, danach, keine
			String feather = "§aYou used a §9Kismet Feather§a!";
			if (!menu && reroll && kismetLine < 2) { // Mod erst nach dem Öffnen geladen: nur der Chat meldet das Kismet
				t.onChat(feather, now + 400, s);
				kismets++;
				want -= 1_500_000;
			}
			if (menu) {
				if (reroll) {
					t.onMenu(offer(type, "5 Coins", "Necron's Handle"), false, now, s);
					if (kismetLine == 0) t.onChat(feather, now + 400, s);
					t.onMenu(o, true, now + 500, s);
					if (kismetLine == 1) t.onChat(feather, now + 600, s);
					kismets++;
					want -= 1_500_000;
				}
				for (int k = r.nextInt(3); k >= 0; k--) t.onMenu(o, reroll, now + 1000 + k, s);
				t.onMenu(offer(type.equals("Bedrock") ? "Gold" : "Bedrock", "77 Coins", "Necron's Handle"), false, now + 1500, s);
			}
			if (r.nextInt(6) == 0) continue; // nur angesehen
			String hit = pick.get(r.nextInt(pick.size()));
			int helmet = r.nextInt(8);
			boolean early = r.nextBoolean();
			String msg = helmet == 0 ? "§aJACKPOT! §eYou just §aDOUBLED §ea §6" + hit + "§e!" : "§cWOMP WOMP! §eYou just §cDELETED §ea §6" + hit + "§e!";
			if (helmet < 2 && early) t.onChat(msg, now + 1900, s);
			int keyLine = key ? r.nextInt(3) : 2; // davor, danach, keine
			String used = "§aYou used a §9Dungeon Chest Key §ato open another chest!";
			if (keyLine == 0) t.onChat(used, now + 1990, s);
			t.onChat("  §6§l" + type.toUpperCase(Locale.ROOT) + " CHEST REWARDS", now + 2000, s);
			for (String l : lore) t.onChat("    " + l, now + 2000, s);
			t.onChat("", now + 2000, s);
			if (keyLine == 1) t.onChat(used, now + 2050, s);
			t.tick(now + 60_000, s);
			if (!menu && keyLine < 2) {
				keys++;
				want -= 430_000;
			}
			if (helmet < 2 && !early) t.onChat(msg, now + 2100, s);
			if (helmet < 2) value += (helmet == 0 ? 1 : -1) * amount.get(hit) * P.getOrDefault(hit.equals("Wither Essence") ? "ESSENCE_WITHER" : hit, 0d);
			want += value;
			chests++;
			if (menu) {
				want -= coins;
				if (key) {
					keys++;
					want -= 430_000;
				}
			}
		}
		t.onOtherRun(s);
		logged += s.chestLog.stream().mapToDouble(e -> e.profit()).sum();
		assertEquals(want, logged, 100);
		assertEquals(chests, s.chests);
		assertEquals(keys, s.keys);
		assertEquals(kismets, s.kismets);
		assertEquals(want, s.profit(), 100);
	}

	@Test
	void auctionFeesFor14Days() {
		Valuer v = new Valuer(k -> new Quote(Double.NaN, Double.NaN, Double.NaN, 400_000_000, Double.NaN));
		// 2,5 % Listing + 55.200 Laufzeit + 1 % Abholen
		assertEquals(400_000_000 - 10_000_000 - 55_200 - 4_000_000, v.income("x"), 0.01);
		assertEquals(20_000_000 - 400_000 - 55_200 - 200_000, v.afterAuctionFees(20_000_000), 0.01);
		assertEquals(5_000_000 - 50_000 - 55_200 - 50_000, v.afterAuctionFees(5_000_000), 0.01);
		assertEquals(500_000 - 5_000 - 55_200, v.afterAuctionFees(500_000), 0.01); // unter 1M keine Abholsteuer
		assertEquals(1_005_000 - 10_050 - 55_200 - 5_000, v.afterAuctionFees(1_005_000), 0.01); // nie unter 1M
		assertEquals(0, v.afterAuctionFees(30_000), 0); // Listen lohnt nicht
		v.claimTax = 0.04;
		assertEquals(20_000_000 - 400_000 - 55_200 - 800_000, v.afterAuctionFees(20_000_000), 0.01);
	}

	/** Bild des Nutzers vom 24.12.2026: dieselbe Bedrock-Truhe zeigt Skyblocker mit -444,347 und wir mit -463.9k. Es fehlt genau die Steuer. */
	@Test
	void sameChestAsSkyblocker() {
		Valuer v = new Valuer(k -> new Quote(2_000_000, 1_955_653, 2_000_000, Double.NaN, Double.NaN));
		List<ChestOffer> menu = List.of(offer("Bedrock", "2,400,000 Coins", "Precursor Gear"));
		assertEquals(-463_903.53, ChestProfit.of(menu, v).getFirst().profit(), 0.01);
		v.fees = false;
		assertEquals(-444_347, ChestProfit.of(menu, v).getFirst().profit(), 0.01);
		Valuer bin = new Valuer(k -> new Quote(Double.NaN, Double.NaN, Double.NaN, 400_000_000, Double.NaN));
		bin.fees = false;
		assertEquals(400_000_000, bin.income("x"));
	}

	/** Loot zum niedrigen und Kismet zum hohen Preis machte jede Rechnung doppelt schlecht. */
	@Test
	void kismetHasTheSamePriceTypeAsTheLoot() {
		Valuer v = new Valuer(k -> new Quote(1_503_000, 1_480_000, 1_503_000, Double.NaN, Double.NaN));
		assertEquals(1_480_000, v.cost("KISMET_FEATHER"));
		v.sellOffer = true;
		assertEquals(1_503_000, v.cost("KISMET_FEATHER"));
		// ohne Kauforder ist es nicht umsonst
		assertEquals(1_503_000, new Valuer(k -> new Quote(1_503_000, 0, 1_503_000, Double.NaN, Double.NaN)).cost("KISMET_FEATHER"));
		assertEquals(1_600_000, new Valuer(k -> new Quote(Double.NaN, Double.NaN, Double.NaN, 1_600_000, Double.NaN)).cost("KISMET_FEATHER"));
		assertEquals(0, new Valuer(k -> Quote.NONE).cost("KISMET_FEATHER"));
	}

	/** Truhenpreis und Key gehen immer ab, auch wenn kein Item einen Preis hat. */
	@Test
	void chestPriceIsAlwaysSubtracted() {
		buy(offer("Bedrock", "2,000,000 Coins|Dungeon Chest Key", "Unknown Thing"));
		assertEquals(-2_430_000, s.profit(), 1);
	}

	/** Offline gekauft: sobald Preise da sind, stimmt der Profit nachträglich, auch nach Jackpot. */
	@Test
	void missingPricesAreAddedLater() {
		boolean[] online = {false};
		Valuer v = new Valuer(k -> online[0] && P.containsKey(k) ? new Quote(P.get(k), P.get(k), P.get(k), Double.NaN, Double.NaN) : Quote.NONE);
		v.bazaarTax = 0;
		t = new ChestTracker(v);
		t.onMenu(offer("Bedrock", "1 Coins", "Unknown Thing"), false, 0, s);
		t.onMenu(offer("Bedrock", "80,000,000 Coins|Dungeon Chest Key", "Necron's Handle", "Wither Essence x90", "Unknown Thing"), true, 500, s);
		t.onChat("  BEDROCK CHEST REWARDS", 1000, s);
		t.onChat("JACKPOT! You just DOUBLED a Necron's Handle!", 1100, s);
		assertEquals(-80_000_000, s.profit(), 1);
		assertEquals(2, s.unpriced.get("Necron's Handle"));
		assertFalse(t.reprice(s));
		online[0] = true;
		assertTrue(t.reprice(s));
		assertEquals(2 * 409_000_000d + 90 * 2_000 - 80_000_000 - 1_500_000 - 430_000, s.profit(), 1);
		assertEquals(Map.of("Unknown Thing", 1L), s.unpriced);
		assertFalse(t.reprice(s)); // nichts doppelt
	}

	@Test
	void deletedItemWithoutPriceLeavesNothing() {
		buy(offer("Bedrock", "5 Coins", "Unknown Thing"));
		t.onChat("WOMP WOMP! You just DELETED a Unknown Thing!", 1100, s);
		assertTrue(s.unpriced.isEmpty());
		assertTrue(s.drops.isEmpty());
	}

	@Test
	void keyOfBookedNames() {
		for (String l : List.of("§6[Lvl 1] Spirit", "§5[Lvl 1] Spirit", "Wither Essence x3", "Bonzo Shard x1", "Necron's Handle", "Enchanted Book (Legion I)")) {
			ChestOffer.Reward r = ChestParser.reward(l);
			assertEquals(r.key(), ChestParser.keyOf(r.name()), l);
		}
	}

	/** „You already rerolled a chest!“ steht nach einem Reroll in allen Truhen des Runs: trotzdem nur ein Kismet. */
	@Test
	void oneKismetPerRun() {
		ChestOffer bedrock = offer("Bedrock", "5 Coins", "Unknown Thing"), obsidian = offer("Obsidian", "5 Coins", "Unknown Thing");
		t.onMenu(bedrock, false, 0, s);
		t.onMenu(obsidian, false, 1000, s);
		t.onMenu(bedrock, false, 2000, s);
		t.onMenu(bedrock, true, 5000, s);
		t.onMenu(obsidian, true, 6000, s);
		t.onMenu(bedrock, true, 7000, s);
		assertEquals(1, s.kismets);
		// nächster Run: schon vorher gerollte Truhe zählt nicht, neuer Reroll schon
		t.onOtherRun();
		t.onMenu(obsidian, true, 20_000, s);
		assertEquals(1, s.kismets);
		t.onOtherRun();
		t.onMenu(obsidian, false, 30_000, s);
		t.onMenu(obsidian, true, 31_000, s);
		assertEquals(2, s.kismets);
	}

	/** Croesus-Vorschau: beste zuerst, Key abgezogen, geöffnete weg, fehlender Preis markiert. */
	@Test
	void chestProfitOrder() {
		Valuer v = new Valuer(k -> P.containsKey(k) ? new Quote(P.get(k), P.get(k), P.get(k), Double.NaN, Double.NaN) : Quote.NONE);
		v.bazaarTax = 0;
		ChestOffer opened = ChestParser.parse("Emerald", List.of("Contents", "Necron's Handle", "", "Cost", "5 Coins", "", "§aAlready opened!"));
		var l = ChestProfit.of(List.of(offer("Wood", "FREE", "Unknown Thing"), offer("Obsidian", "1,000,000 Coins|Dungeon Chest Key", "Recombobulator 3000"),
				offer("Bedrock", "2,000,000 Coins", "Necron's Handle", "Wither Essence x10"), offer("Gold", "50,000 Coins", "- Wither Essence x5"), opened), v);
		assertEquals(List.of("Bedrock", "Obsidian", "Wood", "Gold"), l.stream().map(ChestProfit.Line::type).toList());
		assertEquals(409_000_000 + 20_000 - 2_000_000, l.get(0).profit(), 1);
		assertEquals(9_760_000 - 1_000_000 - 430_000, l.get(1).profit(), 1);
		assertTrue(l.get(1).key());
		assertFalse(l.get(2).complete());
		assertEquals(-40_000, l.get(3).profit(), 1);
	}

	/** Zeigt der Kaufknopf nur den Preis, kommt der Inhalt aus dem Chatblock, die Kosten bleiben. */
	@Test
	void contentsFromChatWhenMenuHasOnlyTheCost() {
		ChestOffer o = ChestParser.parse("Bedrock", List.of("Cost", "2,000,000 Coins", "Dungeon Chest Key", "", "Click to open!"));
		t.onMenu(o, false, 0, s);
		t.onChat("  BEDROCK CHEST REWARDS", 1000, s);
		t.onChat("    Necron's Handle", 1000, s);
		t.onChat("    Wither Essence x10", 1000, s);
		t.onChat("", 1000, s);
		assertEquals(1, s.chests);
		assertEquals(409_000_000 + 20_000 - 2_000_000 - 430_000, s.profit(), 1);
	}

	void chat(long at, String... lines) {
		for (String l : lines) t.onChat(l, at, s);
	}

	/** Echter Block (F5, Oktober 2026); die Party-Zeile dazwischen beendet ihn, ohne als Drop zu zählen. */
	@Test
	void realBlockEndsAtForeignChat() {
		chat(5, "  WOOD CHEST REWARDS", "    Enchanted Book (Rejuvenate I)", "    Enchanted Book (Feather Falling VI)", "    Undead Essence x19", "    Wither Essence x10",
				"§9Party §8> §b[MVP] Someone§f: nice", "    Recombobulator 3000", "      Click HERE to re-queue into The Catacombs!");
		assertEquals(Set.of("Enchanted Book (Rejuvenate I)", "Enchanted Book (Feather Falling VI)", "Undead Essence", "Wither Essence"), s.drops.keySet());
		assertEquals(1, s.chests);
		// ohne jede weitere Zeile endet der Block nach 2 s von selbst
		chat(10_000, "  GOLD CHEST REWARDS", "", "    Recombobulator 3000");
		assertFalse(t.tick(11_000, s));
		assertTrue(t.tick(12_100, s));
		assertFalse(t.tick(13_000, s));
		assertEquals(2, s.chests);
	}

	@Test
	void rareRewardPrefixIsNotPartOfTheName() {
		chat(5, "  BEDROCK CHEST REWARDS", "    §6§lRARE REWARD! §6Necron's Handle", "");
		assertEquals(Set.of("Necron's Handle"), s.drops.keySet());
		assertEquals(409_000_000, s.profit(), 1);
		assertEquals("Necron's Handle", ChestParser.reward("RARE REWARD! Necron's Handle").name());
	}

	/** Überschrift ohne Truhennamen → die zuletzt offene Truhe */
	@Test
	void headerWithoutChestName() {
		t.onMenu(offer("Obsidian", "1,000,000 Coins", "Recombobulator 3000"), false, 0, s);
		t.onMenu(offer("Bedrock", "2,000,000 Coins", "Necron's Handle"), false, 500, s);
		chat(1000, "  CHEST REWARDS");
		assertEquals(407_000_000, s.profit(), 1);
	}

	@Test
	void keyFromChat() {
		String used = "You used a Dungeon Chest Key to open another chest!";
		// Menü nannte den Key schon: nicht doppelt
		buy(offer("Gold", "5 Coins|Dungeon Chest Key", "Unknown Thing"));
		chat(1100, used);
		t.tick(10_000, s);
		assertEquals(1, s.keys);
		// Menü nannte ihn nicht, Zeile vor oder nach der Überschrift: nach 5 s nachgebucht
		t.onMenu(offer("Obsidian", "5 Coins", "Unknown Thing"), false, 20_000, s);
		chat(20_500, used, "  OBSIDIAN CHEST REWARDS");
		t.tick(26_000, s);
		assertEquals(2, s.keys);
		t.onMenu(offer("Emerald", "5 Coins", "Unknown Thing"), false, 40_000, s);
		chat(40_500, "  EMERALD CHEST REWARDS", used);
		t.tick(46_000, s);
		assertEquals(3, s.keys);
		assertEquals(3 * -430_005, s.profit(), 1);
	}

	/** Erste Truhe ohne, zweite mit Key, keine 5 s dazwischen: der Key gehört nur zur zweiten. */
	@Test
	void keyOfTheSecondChestInQuickSuccession() {
		for (boolean lineFirst : new boolean[]{true, false}) {
			setUp();
			s.log = true;
			String used = "You used a Dungeon Chest Key to open another chest!";
			buy(offer("Bedrock", "5 Coins", "Unknown Thing"));
			t.onMenu(offer("Obsidian", "5 Coins|Dungeon Chest Key", "Unknown Thing"), false, 2000, s);
			if (lineFirst) chat(3000, used, "  OBSIDIAN CHEST REWARDS");
			else chat(3000, "  OBSIDIAN CHEST REWARDS", used);
			t.tick(20_000, s);
			assertEquals(1, s.keys);
			assertFalse(s.chestLog.get(0).key);
			assertTrue(s.chestLog.get(1).key);
		}
	}

	@Test
	void kismetFromChatCountsOnce() {
		s.log = true;
		String used = "§aYou used a §9Kismet Feather§a!";
		ChestOffer o = offer("Bedrock", "2,000,000 Coins", "Recombobulator 3000");
		// Chat vor dem Menü
		t.onMenu(o, false, 0, s);
		chat(900, used);
		t.onMenu(o, true, 1000, s);
		assertEquals(1, s.kismets);
		// nächster Run: Menü vor dem Chat
		t.onOtherRun(s);
		t.onMenu(o, false, 20_000, s);
		t.onMenu(o, true, 21_000, s);
		chat(21_050, used);
		assertEquals(2, s.kismets);
		// Menü nie ohne Reroll gesehen: der Chat reicht
		t.onOtherRun(s);
		t.onMenu(o, true, 40_000, s);
		chat(40_100, used);
		chat(40_500, "  BEDROCK CHEST REWARDS");
		assertEquals(3, s.kismets);
		assertEquals(-3 * 1_500_000 + 9_760_000 - 2_000_000, s.profit(), 1);
		// Protokoll: zwei Kismets ohne Kauf, eins auf der gekauften Truhe – die Summe stimmt mit dem Kassenbuch
		assertEquals(3, s.chestLog.size());
		assertFalse(s.chestLog.get(0).opened);
		assertTrue(s.chestLog.get(2).opened && s.chestLog.get(2).rerolled);
		assertEquals(s.profit(), s.chestLog.stream().mapToDouble(e -> e.profit()).sum(), 1);
	}

	@Test
	void logFollowsHelmetAndLatePrices() {
		s.log = true;
		boolean[] online = {false};
		Valuer v = new Valuer(k -> online[0] && P.containsKey(k) ? new Quote(P.get(k), P.get(k), P.get(k), Double.NaN, Double.NaN) : Quote.NONE);
		v.bazaarTax = 0;
		t = new ChestTracker(v);
		t.floor = () -> "M7";
		t.onMenu(offer("Bedrock", "1 Coins", "Unknown Thing"), false, 0, s);
		t.onMenu(offer("Bedrock", "80,000,000 Coins|Dungeon Chest Key", "§6Necron's Handle", "Wither Essence x90", "§5Recombobulator 3000"), true, 500, s);
		chat(1000, "  BEDROCK CHEST REWARDS", "JACKPOT! You just DOUBLED a Necron's Handle!", "WOMP WOMP! You just DELETED a Recombobulator 3000!");
		var e = s.chestLog.getFirst();
		assertEquals("M7", e.floor);
		assertEquals(List.of("Necron's Handle", "Wither Essence"), e.drops.stream().map(d -> d.name).toList());
		assertEquals(2, e.drops.getFirst().amount);
		assertEquals(0xFFFFAA00, e.drops.getFirst().color);
		assertFalse(e.complete());
		online[0] = true;
		assertTrue(t.reprice(s));
		assertTrue(e.complete());
		assertEquals(s.profit(), e.profit(), 1);
		assertEquals(2 * 409_000_000d + 90 * 2_000 - 80_000_000 - 1_500_000 - 430_000, e.profit(), 1);
	}

	@Test
	void colorsAndFloors() {
		assertEquals(0xFFFFAA00, ChestParser.reward("§6Recombobulator 3000").color());
		assertEquals(0xFFFF55FF, ChestParser.reward("§fEnchanted Book (§d§lLegion I§f)").color());
		assertEquals(0xFFFF55FF, ChestParser.reward("    §dWither Essence §8x30").color());
		assertEquals(0xFF8080FF, ChestParser.reward("§7- §9Precursor Gear").color());
		assertEquals(0xFFFFAA00, ChestParser.reward("    §6§lRARE REWARD! §6Necron's Handle").color());
		assertEquals(0xFFC94DC9, ChestParser.reward("§7[Lvl 1] §5Spirit").color());
		assertEquals(0xFF12AB3F, ChestParser.reward("§#12AB3FThing").color());
		assertEquals(0, ChestParser.reward("Undead Essence x19").color());
		assertEquals("M7", ChestParser.menuFloor("Master Catacombs - Floor VII"));
		assertEquals("F4", ChestParser.menuFloor("The Catacombs - Floor IV"));
		assertNull(ChestParser.menuFloor("Croesus"));
	}
}
