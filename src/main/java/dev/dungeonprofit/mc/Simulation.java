package dev.dungeonprofit.mc;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.Messages;
import dev.dungeonprofit.core.Tracker;
import dev.dungeonprofit.core.chest.ChestParser;
import dev.dungeonprofit.core.chest.Valuer;
import dev.dungeonprofit.core.event.Mayor;
import dev.dungeonprofit.core.price.Quote;
import dev.dungeonprofit.core.rtca.ClassXp;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.core.text.TabLines;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** /dungeonprofit sim: füttert einen eigenen Tracker im Zeitraffer mit echten Beispielzeilen und zeigt ihn 5 Minuten. Speichert nichts. */
public final class Simulation {
	private static final long SHOW_MS = 5 * 60_000;
	private static final List<Stats> OLD = new ArrayList<>();
	private static Tracker sim;
	private static long clock, until;
	/** bisher gezeigte Drops aus {@link #RNG} */
	private static int rng;

	private Simulation() {
	}

	public static boolean active() {
		return sim != null;
	}

	public static Tracker tracker() {
		return sim;
	}

	public static long now() {
		return clock;
	}

	/** Ältere Sessions {vor so vielen Tagen, so viele Runs}, neueste zuerst */
	private static final int[][] OLDER = {{1, 21}, {4, 9}, {6, 38}, {9, 27}, {13, 44}, {20, 31}, {27, 40}};
	/** Seltene Drops, der Reihe nach verteilt */
	private static final String[] RNG = {"§5Wither Shield", "§5Shadow Warp", "§6Necron's Handle", "§6Dark Claymore", "§5Implosion", "§5Fifth Master Star", "§6Shiny Necron's Handle",
			"§5Wither Shield", "§6Necron's Handle", "§5Shadow Warp", "§6Necron Dye", "§5Implosion", "§9Master Skull - Tier 5", "§5Shadow Warp"};

	/** Ältere Beispiel-Sessions für das Statistik-Fenster, neueste zuerst */
	public static List<Stats> sessions() {
		return OLD;
	}

	/** Abschnitte eines M7-Runs: typische Sekunden und die Zeile an ihrem Ende */
	private static final Object[][] SPLITS = {{25, "The BLOOD DOOR has been opened!"}, {51, "[BOSS] The Watcher: You have proven yourself. You may pass."},
			{5, "[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!"}, {15, "[BOSS] Storm: Pathetic Maxor, just like expected."},
			{46, "[BOSS] Goldor: Who dares trespass into my domain?"}, {44, "The Core entrance is opening!"},
			{9, "[BOSS] Necron: You went further than any human before, congratulations."}, {19, "[BOSS] Necron: All this, for nothing..."}, {38, null}};

	/** @param derpy zusätzlich ein +50-%-Event */
	public static void start(boolean derpy) {
		stop();
		Random r = new Random(7);
		long now = System.currentTimeMillis(), day = 24 * 60 * 60_000L;
		OLD.clear();
		rng = 0;
		for (int[] o : OLDER) OLD.add(play(now - o[0] * day - 3 * 60 * 60_000L, o[1], r).session);
		Tracker t = play(now - 3 * 60 * 60_000L, 34, r);
		t.onCompletions("M7", 1337);
		clock = now;
		t.setMayor(derpy ? new Mayor("Derpy", List.of(new Mayor.Perk("MOAR SKILLZ!!!", "")))
				: new Mayor("Paul", List.of(new Mayor.Perk("Marauder", ""), new Mayor.Perk("EZPZ", ""))), Mayor.nextChange(clock));
		until = now + SHOW_MS;
		sim = t;
		Messages.info("Simulation running for 5 min – nothing is saved. /dgp stats shows it too, /dgp sim stop ends it.");
	}

	/** Eine Session mit {@code runs} Runs samt Truhen im Zeitraffer. */
	private static Tracker play(long from, int runs, Random r) {
		Tracker t = new Tracker(null, null, null, null, null, new Valuer(Simulation::price));
		DungeonProfit.apply(t);
		t.runs.setStopped(false);
		for (DungeonClass c : DungeonClass.values()) t.classes.set(c, ClassXp.xpAt(c == DungeonClass.HEALER ? 49.1 : c == DungeonClass.TANK ? 49.6 : 50), true);
		clock = from;
		long best = 238;
		t.records.set("M7", best * 1000);
		t.runs.onFloor("M7");
		for (int i = 0; i < runs; i++) {
			line(t, RunLines.START);
			long start = clock;
			boolean fail = i == 6;
			int k = 0;
			for (DungeonClass c : DungeonClass.values()) if (c != own(i)) t.runs.onMate(new TabLines.Player("Player_" + (char) ('A' + k++ + (i / 9 % 2 == 0 ? 0 : 2)), c));
			t.runs.onTab(new TabLines.Team("Secrets Found", 38 + r.nextInt(16)));
			t.runs.onTab(new TabLines.Team("Crypts", 5 + r.nextInt(4)));
			t.runs.onTab(new TabLines.Team("Team Deaths", r.nextInt(5) == 0 ? 1 + r.nextInt(2) : 0));
			for (Object[] s : SPLITS) {
				pass(t, Math.max(3, (int) Math.round((int) s[0] * (1 + 0.12 * r.nextGaussian()))));
				t.tick(clock += r.nextInt(1000));
				if (s[1] != null) line(t, (String) s[1]);
				if (fail && s[1] != null && s[1].toString().startsWith("[BOSS] Goldor")) break;
			}
			if (fail) line(t, "Team Score: 187 (B)");
			else {
				line(t, r.nextInt(10) == 0 ? "Team Score: " + (285 + r.nextInt(14)) + " (S)" : "Team Score: " + (301 + r.nextInt(8)) + " (S+)");
				long sec = (clock - start) / 1000;
				line(t, String.format(Locale.ROOT, "☠ Defeated Maxor, Storm, Goldor, Necron, and Wither King in %02dm %02ds", sec / 60, sec % 60));
				if (sec < best) line(t, "(NEW RECORD!)");
				best = Math.min(best, sec);
				line(t, "+741,000 Catacombs Experience");
				DungeonClass own = own(i);
				for (DungeonClass c : DungeonClass.values()) line(t, c == own ? "+372,000 " + c.label + " Experience" : "+93,000 " + c.label + " Experience (Team Bonus)");
			}
			pass(t, 20);
			if (!fail) chest(t, r, i);
			pass(t, 15 + r.nextInt(40));
		}
		return t;
	}

	/** Ersatz, falls noch keine Preise geladen sind */
	private static final Map<String, Double> DEMO = Map.ofEntries(Map.entry("Necron's Handle", 424e6), Map.entry("Shiny Necron's Handle", 520e6), Map.entry("Dark Claymore", 189e6),
			Map.entry("Implosion", 179e6), Map.entry("Wither Shield", 173e6), Map.entry("Shadow Warp", 170e6), Map.entry("Fifth Master Star", 105e6), Map.entry("Necron Dye", 20e6),
			Map.entry("Master Skull - Tier 5", 31e6), Map.entry("Recombobulator 3000", 9.76e6), Map.entry("ESSENCE_WITHER", 2_015.0));

	private static Quote price(String key) {
		Double d = DungeonProfit.PRICES.known() > 0 ? null : DEMO.get(key);
		return d == null ? DungeonProfit.PRICES.quote(key) : new Quote(d, d, d, Double.NaN, Double.NaN);
	}

	private static DungeonClass own(int run) {
		return run % 4 == 3 ? DungeonClass.MAGE : DungeonClass.HEALER;
	}

	private static void chest(Tracker t, Random r, int i) {
		List<String> lore = new ArrayList<>(List.of("Contents"));
		boolean big = i % 17 == 9, reroll = big ? rng % 3 == 0 : i % 8 == 1;
		if (big) lore.add(RNG[rng++ % RNG.length]);
		if (r.nextInt(5) == 0) lore.add("§6Recombobulator 3000");
		if (r.nextInt(3) == 0) lore.add("§fEnchanted Book (§d§lSoul Eater I§f)");
		lore.add(r.nextBoolean() ? "§5Wither Catalyst" : r.nextBoolean() ? "§9Precursor Gear" : "§5Wither Blood");
		if (r.nextInt(3) == 0) lore.add("§fEnchanted Book (§9Feather Falling VI§f)");
		if (r.nextBoolean()) lore.add("§5Apex Dragon Shard");
		lore.add("§dWither Essence §8x" + (40 + r.nextInt(60)));
		lore.add("§dUndead Essence §8x" + (60 + r.nextInt(90)));
		lore.addAll(List.of("", "Cost", String.format(Locale.ROOT, "%,d Coins", big ? 8_000_000 : 800_000 + r.nextInt(12) * 100_000)));
		if (i % 5 == 3) lore.add("Dungeon Chest Key");
		String type = big || r.nextInt(3) == 0 ? "Bedrock" : "Obsidian";
		var offer = ChestParser.parse(type, lore);
		t.onChestMenu(offer, false, clock);
		if (reroll) {
			t.onChestMenu(offer, true, clock);
			line(t, "You used a Kismet Feather!");
		}
		line(t, type.toUpperCase(Locale.ROOT) + " CHEST REWARDS");
		t.onCroesus(clock);
	}

	private static void line(Tracker t, String s) {
		t.onChat(s, s, clock);
	}

	private static void pass(Tracker t, int seconds) {
		for (int i = 0; i < seconds; i++) t.tick(clock += 1000);
	}

	public static void tick() {
		if (sim == null) return;
		clock = System.currentTimeMillis();
		if (clock > until) stop();
	}

	public static void stop() {
		sim = null;
	}
}
