package dev.dungeonprofit.core.log;

import java.util.List;
import java.util.Set;

/**
 * Ein seltener Drop für die Drop-Wand.
 *
 * @param label  kurz genug für ein Schild
 * @param color  Seltenheitsfarbe (ARGB)
 * @param floors dort gibt es ihn; leer = unbekannt, dann zählt jeder Floor
 */
public record RngItem(String name, String label, int color, Set<String> floors) {
	private static final int GOLD = 0xFFFFAA00, PURPLE = 0xFFC94DC9, BLUE = 0xFF8080FF, GREY = 0xFFB4B4BC;
	private static final Set<String> F7 = Set.of("F7", "M7"), M7 = Set.of("M7");
	private static final String SHINY = "Shiny ";

	public static final RngItem HANDLE = new RngItem("Necron's Handle", "Necron's Handle", GOLD, F7);

	/** In dieser Reihenfolge im Fenster; alles andere kommt ab {@link #MIN_COINS} dazu */
	public static final List<RngItem> KNOWN = List.of(HANDLE,
			new RngItem("Implosion", "Implosion", PURPLE, F7),
			new RngItem("Wither Shield", "Wither Shield", PURPLE, F7),
			new RngItem("Shadow Warp", "Shadow Warp", PURPLE, F7),
			new RngItem("Dark Claymore", "Dark Claymore", GOLD, M7),
			new RngItem("Fifth Master Star", "Fifth Star", PURPLE, M7),
			new RngItem("Fourth Master Star", "Fourth Star", PURPLE, Set.of("M6")),
			new RngItem("Third Master Star", "Third Star", PURPLE, Set.of("M5")),
			new RngItem("Second Master Star", "Second Star", PURPLE, Set.of("M4")),
			new RngItem("First Master Star", "First Star", PURPLE, Set.of("M3")),
			new RngItem("Necron Dye", "Necron Dye", GOLD, M7),
			new RngItem("Livid Dye", "Livid Dye", GREY, Set.of("M5")),
			new RngItem("Master Skull - Tier 5", "Master Skull 5", BLUE, M7),
			new RngItem("Giant's Sword", "Giant's Sword", GOLD, Set.of("F6", "M6")),
			new RngItem("Shadow Fury", "Shadow Fury", GOLD, Set.of("F5", "M5")),
			new RngItem("Precursor Eye", "Precursor Eye", GOLD, Set.of("F6", "M6")));

	/** Ab so vielen Coins je Stück zählt auch ein Drop, der nicht in der Liste steht (z. B. ein neuer) */
	static final double MIN_COINS = 50_000_000;

	/** null = kein seltener Drop */
	static RngItem of(ChestEntry.Drop d) {
		if (d.amount <= 0) return null;
		String name = d.name.startsWith(SHINY) ? d.name.substring(SHINY.length()) : d.name;
		for (RngItem i : KNOWN) if (i.name.equals(name)) return i;
		return d.coins / d.amount < MIN_COINS ? null : new RngItem(d.name, d.name, d.color == 0 ? GOLD : d.color, Set.of());
	}

	static boolean shiny(ChestEntry.Drop d) {
		return d.name.startsWith(SHINY);
	}

	/** Wo neben dem Namen noch etwas steht, ist nur „Necron's Handle“ zu lang */
	public String brief() {
		return this == HANDLE ? "Handle" : label;
	}

	boolean on(String floor) {
		return floors.isEmpty() || floors.contains(floor);
	}
}
