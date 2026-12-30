package dev.dungeonprofit.core.chest;

import dev.dungeonprofit.core.log.RunEntry;
import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.core.text.Patterns;
import dev.dungeonprofit.core.text.Text;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Welcher Run aus dem Protokoll steckt hinter einem Eintrag der Croesus-Übersicht? Dort stehen nur Floor und ungefähre Zeit
 * („2 hours ago“), aber neueste zuerst. Einträge und Protokoll werden deshalb zusammen von oben nach unten durchgegangen.
 */
public final class Croesus {
	private static final long SECOND = 1_000, MINUTE = 60 * SECOND, HOUR = 60 * MINUTE, DAY = 24 * HOUR;
	/** So lange hebt Croesus einen Run auf */
	private static final long KEEP_MS = 3 * DAY;
	/** Luft für ein länger offenes Menü und eine verspätete Chatzeile */
	private static final long OLDER_MS = 2 * MINUTE, NEWER_MS = 10 * SECOND;
	private static final Pattern FLOOR = Patterns.of("croesus.floor", "^Floor ([IV]+|[1-7])$");
	private static final Pattern COMPLETED = Patterns.of("croesus.completed", "^Completed: (\\d+) ([smhd])\\w* ago$");
	private static final Pattern EXPIRES = Patterns.of("croesus.expires", "^Chests expire in (.+)!$");
	private static final Pattern UNOPENED = Patterns.of("croesus.unopened", "^No chests opened yet!$");
	private static final Pattern PART = Pattern.compile("(\\d+) ?([smhd])");

	/** @param from frühestes, @param to spätestes Ende des Runs, @param opened schon eine Truhe daraus geöffnet? */
	public record Entry(int slot, String floor, long from, long to, boolean opened) {
	}

	/** zuletzt gesehene Seiten der Übersicht */
	private final Map<Integer, List<Entry>> pages = new TreeMap<>();

	/** Kopf in der Übersicht. @return null = kein Dungeon-Run (Kuudra, Pfeile, Glasscheiben) */
	public static Entry parse(int slot, String name, List<String> lore, long now) {
		String floor = null;
		long from = now - KEEP_MS - HOUR, to = now + NEWER_MS;
		boolean opened = true;
		for (String raw : lore) {
			String l = Text.clean(raw);
			Matcher f = FLOOR.matcher(l), c = COMPLETED.matcher(l), e = EXPIRES.matcher(l);
			if (f.matches()) floor = RunLines.floor(f.group(1), name.contains("Master"));
			opened &= !UNOPENED.matcher(l).matches();
			long min, max;
			// auf- oder abgerundet ist nicht bekannt, deshalb nach beiden Seiten Luft
			if (c.matches()) {
				long unit = unit(c.group(2)), n = Long.parseLong(c.group(1));
				max = now - n * unit + unit * 6 / 10;
				min = now - n * unit - unit * 11 / 10;
			} else if (e.matches()) {
				long left = 0, unit = DAY;
				Matcher p = PART.matcher(e.group(1));
				while (p.find()) left += Long.parseLong(p.group(1)) * (unit = unit(p.group(2)));
				if (left == 0) continue;
				min = now - KEEP_MS + left - unit * 6 / 10;
				max = now - KEEP_MS + left + unit * 11 / 10;
			} else continue;
			min -= OLDER_MS;
			max += NEWER_MS;
			if (max < from || min > to) continue; // widersprechen sich
			from = Math.max(from, min);
			to = Math.min(to, max);
		}
		return floor == null ? null : new Entry(slot, floor, from, to, opened);
	}

	private static long unit(String s) {
		return switch (s) {
			case "d" -> DAY;
			case "h" -> HOUR;
			case "m" -> MINUTE;
			default -> SECOND;
		};
	}

	/**
	 * Klick in die Übersicht.
	 *
	 * @param entries alle Einträge dieser Seite, @param logs Sessions mit den Runs, @param profile nur seine Runs liegen dort
	 * @return Ende des Runs hinter dem angeklickten Slot ({@link RunEntry#at}), 0 = kein Eintrag. Fehlt er im Protokoll
	 * (ohne Mod gespielt), sein spätestmögliches Ende: vor dem Run, der in der Übersicht über ihm steht
	 */
	public long click(int page, List<Entry> entries, int slot, Collection<Stats> logs, String profile) {
		pages.put(page, entries);
		Set<Long> opened = logs.stream().flatMap(s -> s.chestLog.stream()).filter(c -> c.opened).map(c -> c.run).collect(Collectors.toSet());
		List<RunEntry> runs = logs.stream().flatMap(s -> s.runLog.stream()).filter(r -> r.ok && r.floor != null && r.on(profile))
				.sorted(Comparator.comparingLong((RunEntry r) -> r.at).reversed()).toList();
		Entry clicked = entries.stream().filter(e -> e.slot() == slot).findFirst().orElse(null);
		if (clicked == null) return 0;
		long before = Long.MAX_VALUE;
		for (Entry e : pages.values().stream().flatMap(List::stream).toList()) {
			if (!e.floor().equals(clicked.floor())) continue;
			RunEntry hit = null;
			for (RunEntry r : runs) {
				if (r.at < e.from()) break;
				if (r.at >= before || r.at > e.to() || !r.floor.equals(e.floor())) continue;
				if (!e.opened() && opened.contains(r.at)) continue; // Truhe gleich im Dungeon geöffnet, fehlt in der Übersicht
				hit = r;
				break;
			}
			if (e == clicked) return hit == null ? Math.min(e.to(), before - 1) : hit.at;
			if (hit != null) before = hit.at;
		}
		return 0;
	}
}
