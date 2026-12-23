package dev.dungeonprofit.core.price;

import dev.dungeonprofit.core.text.Text;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/** Anzeigename → SkyBlock-ID. Unveränderlich, aus der Items-API gebaut (docs/PREISE.md „Fallen bei den IDs“). */
public final class ItemIndex {
	/** Anzeigenamen, die die Items-API nicht kennt (geprüft 22.12.2026). */
	static final Map<String, String> OVERRIDES = Map.of(
			"shiny necron's handle", "SHINY_NECRON_HANDLE",
			"shiny wither helmet", "SHINY_WITHER_HELMET",
			"shiny wither chestplate", "SHINY_WITHER_CHESTPLATE",
			"shiny wither leggings", "SHINY_WITHER_LEGGINGS",
			"shiny wither boots", "SHINY_WITHER_BOOTS",
			"auto recombobulator", "AUTO_RECOMBOBULATOR",
			"necron dye", "DYE_NECRON",
			"livid dye", "DYE_LIVID");

	/** nach OVERRIDES, sonst ist die Tabelle beim Anlegen noch null */
	public static final ItemIndex EMPTY = new ItemIndex(Map.of());

	private final Map<String, String> nameToId = new HashMap<>();
	private final Map<String, String> idToName;

	public ItemIndex(Map<String, String> idNames) {
		idToName = Map.copyOf(idNames);
		// sortiert, damit bei doppelten Namen immer dieselbe ID gewinnt
		idNames.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
			// gleicher Anzeigename wie das normale Item (STARRED_SHADOW_FURY/SHADOW_FURY) → nie die Starred-ID nehmen
			if (!e.getKey().startsWith("STARRED_")) nameToId.putIfAbsent(normalize(e.getValue()), e.getKey());
		});
		nameToId.putAll(OVERRIDES);
	}

	public String name(String id) {
		return idToName.get(id);
	}

	/** @param key ID oder Anzeigename, @param priced hat diese ID einen Preis? @return ID oder null */
	public String resolve(String key, Predicate<String> priced) {
		if (key == null) return null;
		if (priced.test(key) || idToName.containsKey(key)) return key;
		String id = nameToId.get(normalize(key));
		if (id != null) return id;
		String canon = ItemIds.canonical(key);
		id = nameToId.get(normalize(canon));
		if (id != null) return id;
		String guess = ItemIds.guessId(canon).orElse(null);
		if (guess != null && (priced.test(guess) || idToName.containsKey(guess))) return guess;
		if (canon.endsWith(" Shard")) {
			String sid = "SHARD_" + canon.substring(0, canon.length() - 6).strip().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
			if (priced.test(sid)) return sid;
		}
		int semi = key.indexOf(';');
		if (semi > 0 && priced.test(key.substring(0, semi))) return key.substring(0, semi);
		return null;
	}

	static String normalize(String name) {
		return Text.clean(name).replace("◆", "").strip().toLowerCase(Locale.ROOT);
	}
}
