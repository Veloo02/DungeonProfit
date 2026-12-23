package dev.dungeonprofit.core.chest;

import java.util.List;

/** Inhalt und Kosten einer Reward Chest, gelesen aus der Lore von „Open Reward Chest“ bzw. der Vorschau. */
public record ChestOffer(String type, List<Reward> rewards, long coins, boolean key, boolean opened) {
	/** @param key Anzeigename oder ID für die Preissuche, @param color Seltenheitsfarbe (ARGB), 0 = unbekannt */
	public record Reward(String name, String key, long amount, int color) {
	}
}
