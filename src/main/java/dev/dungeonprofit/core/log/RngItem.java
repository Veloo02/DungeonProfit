package dev.dungeonprofit.core.log;

import dev.dungeonprofit.core.price.ItemIds;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Ein seltener Drop für die Drop-Wand.
 *
 * @param label  kurz genug für eine Zeile
 * @param tag    Kürzel, wo mehrere Drops dasselbe Bild haben
 * @param color  eigene Farbe (ARGB), je Floor nur einmal vergeben
 * @param floors dort gibt es ihn; leer = unbekannt, dann zählt jeder Floor
 */
public record RngItem(String name, String label, String tag, int color, Set<String> floors) {
	private static final int GOLD = 0xFFD28E05, PINK = 0xFFE24D8B, GREEN = 0xFF0AAC23, VIOLET = 0xFF9887EF, RED = 0xFFEB6263, BLUE = 0xFF338CED, ORANGE = 0xFFE76624, TEAL = 0xFF00A888, GREY = 0xFFB4B4BC;
	private static final Set<String> F7 = Set.of("F7", "M7"), M7 = Set.of("M7");
	private static final String SHINY = "Shiny ";

	public static final RngItem HANDLE = new RngItem("Necron's Handle", "Necron's Handle", "", GOLD, F7);

	/** In dieser Reihenfolge im Fenster; alles andere kommt ab {@link #MIN_COINS} dazu */
	public static final List<RngItem> KNOWN = List.of(HANDLE,
			new RngItem("Implosion", "Implosion", "IM", PINK, F7),
			new RngItem("Wither Shield", "Wither Shield", "WS", GREEN, F7),
			new RngItem("Shadow Warp", "Shadow Warp", "SW", VIOLET, F7),
			new RngItem("Dark Claymore", "Dark Claymore", "", RED, M7),
			new RngItem("Fifth Master Star", "Fifth Star", "5th", BLUE, M7),
			new RngItem("Fourth Master Star", "Fourth Star", "4th", BLUE, Set.of("M6")),
			new RngItem("Third Master Star", "Third Star", "3rd", BLUE, Set.of("M5")),
			new RngItem("Second Master Star", "Second Star", "2nd", BLUE, Set.of("M4")),
			new RngItem("First Master Star", "First Star", "1st", BLUE, Set.of("M3")),
			new RngItem("Necron Dye", "Necron Dye", "", ORANGE, M7),
			new RngItem("Livid Dye", "Livid Dye", "", GREY, Set.of("M5")),
			new RngItem("Giant's Sword", "Giant's Sword", "", RED, Set.of("F6", "M6")),
			new RngItem("Shadow Fury", "Shadow Fury", "", VIOLET, Set.of("F5", "M5")),
			new RngItem("Precursor Eye", "Precursor Eye", "", TEAL, Set.of("F6", "M6")));

	/** Ab so vielen Coins je Stück zählt auch ein Drop, der nicht in der Liste steht (z. B. ein neuer) */
	static final double MIN_COINS = 50_000_000;

	/** null = kein seltener Drop */
	static RngItem of(ChestEntry.Drop d) {
		if (d.amount <= 0 || d.name.startsWith("Master Skull")) return null; // Skulls will der Nutzer hier nicht sehen
		String name = d.name.startsWith(SHINY) ? d.name.substring(SHINY.length()) : d.name;
		for (RngItem i : KNOWN) if (i.name.equals(name)) return i;
		if (d.coins / d.amount < MIN_COINS) return null;
		String label = ItemIds.bookName(d.name), tag = Arrays.stream(label.split("\\W+")).filter(w -> !w.isEmpty()).limit(3).map(w -> w.substring(0, 1)).collect(Collectors.joining());
		return new RngItem(d.name, label, tag, d.color == 0 ? GOLD : d.color, Set.of());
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
