package dev.dungeonprofit.core.run;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Abschnitte eines Runs aus Chatzeilen (docs/SIGNALE.md „Splits“). Client-Zeit, Lag inklusive.
 * Hypixel ändert Boss-Texte gelegentlich. Fehlt der bekannte Satz, zählt die erste Zeile des jeweiligen Bosses.
 */
public final class Splits {
	/** Start bis Boss, läuft über die drei Abschnitte davor (nicht dazuzählen) */
	public static final String ENTRY = "Boss entry";
	/** Reihenfolge der Anzeige */
	public static final List<String> ORDER = List.of("Blood rush", "Camp", "Portal", ENTRY, "Maxor", "Storm", "Terminals", "Goldor", "Necron", "Dragons",
			"Terracottas", "Giants", "Sadan", "Bonzo", "Scarf", "Professor", "Thorn", "Livid");
	private static final Map<String, Character> BOSSES = Map.of("Bonzo", '1', "Scarf", '2', "The Professor", '3', "Thorn", '4', "Livid", '5', "Sadan", '6', "Maxor", '7');
	private static final String[] NAMES = {"", "Bonzo", "Scarf", "Professor", "Thorn", "Livid"};

	private final Map<String, Long> marks = new HashMap<>(), first = new HashMap<>();
	private long start = -1;

	public void start(long now) {
		marks.clear();
		first.clear();
		start = now;
	}

	public void reset() {
		start = -1;
	}

	/** @param l Zeile nach Text.clean */
	public void line(String l, long now) {
		if (start < 0) return;
		if (l.equals("The BLOOD DOOR has been opened!")) mark("blood", now);
		else if (l.startsWith("The Core entrance is opening")) mark("core", now);
		int colon = l.indexOf(':');
		if (!l.startsWith("[BOSS] ") || colon < 7) return;
		String who = l.substring(7, colon), text = l.substring(colon + 1).strip();
		if (BOSSES.containsKey(who)) mark("entry", now);
		first.putIfAbsent(who, now);
		switch (who) {
			case "The Watcher" -> mark(text.startsWith("You have proven yourself") ? "camp" : "blood", now);
			case "Storm" -> known(text.startsWith("Pathetic Maxor"), "storm", now);
			case "Goldor" -> known(text.startsWith("Who dares trespass"), "goldor", now);
			case "Necron" -> {
				known(text.startsWith("You went further than any human"), "necron", now);
				known(text.startsWith("All this, for nothing"), "dragons", now);
			}
			case "Wither King" -> mark("dragons", now);
			case "Sadan" -> {
				known(text.equals("ENOUGH!"), "giants", now);
				known(text.startsWith("You did it"), "sadan", now);
			}
			default -> {
			}
		}
	}

	/** Boss betreten? */
	boolean boss() {
		return marks.containsKey("entry");
	}

	/** Wann der Watcher fertig war, -1 = noch nicht */
	long watcher() {
		return at("camp", null);
	}

	private void known(boolean match, String name, long now) {
		if (match) mark(name, now);
	}

	private void mark(String name, long now) {
		marks.putIfAbsent(name, now);
	}

	private long at(String mark, String boss) {
		Long t = marks.get(mark);
		if (t == null && boss != null) t = first.get(boss);
		return t == null ? -1 : t;
	}

	/** Run zu Ende; die Marken bleiben, falls es doch nur EXTRA STATS des letzten Runs war. @return Abschnitt → Millisekunden, nur was von Anfang bis Ende gesehen wurde */
	public Map<String, Long> end(String floor, long now) {
		Map<String, Long> out = new LinkedHashMap<>();
		if (start < 0 || floor == null || floor.isEmpty()) return out;
		long blood = at("blood", null), camp = at("camp", null), entry = at("entry", null);
		put(out, "Blood rush", start, blood);
		put(out, "Camp", blood, camp);
		put(out, "Portal", camp, entry);
		put(out, ENTRY, start, entry);
		char n = floor.charAt(floor.length() - 1);
		if (n == '7') {
			long storm = at("storm", "Storm"), goldor = at("goldor", "Goldor"), core = at("core", null), necron = at("necron", "Necron");
			put(out, "Maxor", entry, storm);
			put(out, "Storm", storm, goldor);
			put(out, "Terminals", goldor, core);
			put(out, "Goldor", core, necron);
			if (floor.startsWith("M")) {
				long dragons = at("dragons", null);
				put(out, "Necron", necron, dragons);
				put(out, "Dragons", dragons, now);
			} else put(out, "Necron", necron, now);
		} else if (n == '6') {
			long giants = at("giants", null), sadan = at("sadan", null);
			put(out, "Terracottas", entry, giants);
			put(out, "Giants", giants, sadan);
			put(out, "Sadan", sadan, now);
		} else if (n >= '1' && n <= '5') put(out, NAMES[n - '0'], entry, now);
		return out;
	}

	private static void put(Map<String, Long> out, String name, long from, long to) {
		if (from >= 0 && to > from) out.put(name, to - from);
	}
}
