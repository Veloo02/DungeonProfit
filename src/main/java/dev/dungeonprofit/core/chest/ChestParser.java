package dev.dungeonprofit.core.chest;

import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.text.Patterns;
import dev.dungeonprofit.core.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lore einer Truhe → {@link ChestOffer} (docs/SIGNALE.md G12–G16). */
public final class ChestParser {
	private static final Pattern TITLE = Patterns.of("chest.title", "^(Wood|Gold|Diamond|Emerald|Obsidian|Bedrock)(?: Chest)?$");
	private static final Pattern RUN_MENU = Patterns.of("chest.runMenu", "^.*Catacombs - Flo.*$");
	private static final Pattern CROESUS = Patterns.of("chest.croesus", "^(?:\\((\\d+)/\\d+\\) )?Croesus$");
	private static final Pattern COINS = Pattern.compile("^([\\d,]+) Coins$");
	private static final Pattern AMOUNT = Pattern.compile("^(.+?) x([\\d,]+)$");
	private static final Pattern ESSENCE = Pattern.compile("^(\\w+) Essence$");
	private static final Pattern SHARD = Pattern.compile("^(.+) Shard$");
	private static final Pattern BOUGHT = Patterns.of("chest.bought", "^(?:(WOOD|GOLD|DIAMOND|EMERALD|OBSIDIAN|BEDROCK) )?CHEST REWARDS$");

	private ChestParser() {
	}

	/** Menütitel → „Bedrock“ oder null */
	public static String chestTitle(String title) {
		Matcher m = TITLE.matcher(title);
		return m.matches() ? m.group(1) : null;
	}

	public static boolean runMenu(String title) {
		return RUN_MENU.matcher(title).matches();
	}

	private static final Pattern MENU_FLOOR = Pattern.compile("Catacombs - Floor ([IV]+|[1-7])$");

	/** Titel des Run-Menüs „Master Catacombs - Floor VII“ → „M7“ oder null */
	public static String menuFloor(String title) {
		Matcher m = MENU_FLOOR.matcher(title);
		return m.find() ? RunLines.floor(m.group(1), title.contains("Master")) : null;
	}

	/** Croesus-Übersicht: Seite ab 1, 0 = anderes Menü */
	public static int croesusPage(String title) {
		Matcher m = CROESUS.matcher(title);
		if (!m.matches()) return 0;
		return m.groupCount() == 0 || m.group(1) == null ? 1 : Integer.parseInt(m.group(1));
	}

	/** Chatzeile „BEDROCK CHEST REWARDS“ (kommt nur beim Kauf) → „Bedrock“, ohne Truhennamen „“, sonst null */
	public static String bought(String line) {
		Matcher m = BOUGHT.matcher(line);
		if (!m.matches()) return null;
		String s = m.group(1);
		if (s == null) return "";
		return s.charAt(0) + s.substring(1).toLowerCase(Locale.ROOT);
	}

	/** @param lore Zeilen mit Farbcodes (Spirit-Pet: Seltenheit steckt in der Farbe) */
	public static ChestOffer parse(String type, List<String> lore) {
		List<ChestOffer.Reward> rewards = new ArrayList<>();
		long coins = 0;
		boolean key = false, opened = false, contents = false, cost = false, found = false;
		for (String raw : lore) {
			String l = Text.clean(raw);
			if (l.equals("Contents")) {
				contents = found = true;
				continue;
			}
			if (l.equals("Cost")) {
				cost = found = true;
				contents = false;
				continue;
			}
			if (l.equals("Already opened!")) opened = true;
			if (l.isEmpty()) {
				if (!rewards.isEmpty()) contents = false;
				cost = false;
				continue;
			}
			if (contents) rewards.add(reward(raw));
			else if (cost) {
				Matcher c = COINS.matcher(l);
				if (c.matches()) coins = Long.parseLong(c.group(1).replace(",", ""));
				else if (l.equals("Dungeon Chest Key")) key = true;
			}
		}
		return found ? new ChestOffer(type, List.copyOf(rewards), coins, key, opened) : null;
	}

	/** Preisschlüssel zu einem gebuchten Namen (Gegenstück zu {@link #reward}). */
	public static String keyOf(String bookedName) {
		if (bookedName.equals("Spirit Pet (Epic)")) return "LVL_1_EPIC_SPIRIT";
		if (bookedName.equals("Spirit Pet (Legendary)")) return "LVL_1_LEGENDARY_SPIRIT";
		return reward(bookedName).key();
	}

	/** Eine Item-Zeile aus Lore oder Chat. */
	public static ChestOffer.Reward reward(String raw) {
		String name = Text.clean(raw).replace("✪", "").strip();
		if (name.startsWith("- ")) name = name.substring(2).strip();
		if (name.startsWith("RARE REWARD! ")) name = name.substring(13).strip(); // so steht es im Chat vor seltenen Drops
		long amount = 1;
		Matcher a = AMOUNT.matcher(name);
		if (a.matches()) {
			name = a.group(1);
			amount = Long.parseLong(a.group(2).replace(",", ""));
		}
		String key = name;
		Matcher e = ESSENCE.matcher(name), s = SHARD.matcher(name);
		if (e.matches()) key = "ESSENCE_" + e.group(1).toUpperCase(Locale.ROOT);
		else if (s.matches()) key = "SHARD_" + s.group(1).toUpperCase(Locale.ROOT).replace("'", "").replace(' ', '_');
		else if (name.equals("[Lvl 1] Spirit")) {
			boolean epic = raw.contains("§5") || raw.toUpperCase(Locale.ROOT).contains("§#AA00AA");
			key = epic ? "LVL_1_EPIC_SPIRIT" : "LVL_1_LEGENDARY_SPIRIT";
			name = "Spirit Pet (" + (epic ? "Epic" : "Legendary") + ")";
		}
		return new ChestOffer.Reward(name, key, amount, color(raw));
	}

	/** Minecraft-Farben 0–f, auf dunklem Grund aufgehellt (Design „Obsidian“ aus BlazeUtils) */
	private static final int[] COLORS = {0xFF7C7C86, 0xFF8080FF, 0xFF55FF55, 0xFF55FFFF, 0xFFFF5555, 0xFFC94DC9, 0xFFFFAA00, 0xFFB4B4BC,
			0xFF7C7C86, 0xFF8080FF, 0xFF55FF55, 0xFF55FFFF, 0xFFFF5555, 0xFFFF55FF, 0xFFFFFF55, 0xFFFFFFFF};

	/** Letzter Farbcode vor dem Namen; bei „Enchanted Book (Soul Eater I)“ die Farbe der Verzauberung. 0 = keiner. */
	static int color(String raw) {
		String s = raw;
		for (String skip : new String[]{"RARE REWARD! ", "Enchanted Book (", "[Lvl 1] "}) {
			int i = s.indexOf(skip);
			if (i >= 0) s = s.substring(i + skip.length());
		}
		int c = 0;
		for (int i = 0; i < s.length(); i++) {
			char ch = s.charAt(i);
			if (ch == '§' && i + 1 < s.length()) {
				if (s.charAt(i + 1) == '#' && i + 8 <= s.length()) {
					c = 0xFF000000 | Integer.parseInt(s, i + 2, i + 8, 16);
					i += 7;
				} else {
					int n = "0123456789abcdef".indexOf(Character.toLowerCase(s.charAt(++i)));
					if (n >= 0) c = COLORS[n];
				}
			} else if (ch != ' ' && ch != '-') break;
		}
		return c;
	}
}
