package dev.dungeonprofit.core.event;

import dev.dungeonprofit.core.text.Patterns;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * XP-Bonus, den Hypixel im Chat ansagt: „HOLIDAYS! Temporarily earn 30% more skill AND dungeon experience!“ (docs/EVENTS.md).
 * Die Zeile kommt nur beim Betreten von SkyBlock, zusammen mit der Begrüßung. Begrüßung ohne sie = kein Bonus.
 */
public final class XpNotice {
	/** Ohne Doppelpunkt davor: Chat von Spielern hat immer einen. */
	private static final Pattern BONUS = Patterns.of("event.bonus", "(?i)^(?:([^:!]{1,40})! )?[^:]*\\bearn \\+?(\\d{1,3})% more [^:]*\\bdungeon (?:experience|xp)\\b[^:]*$");
	private static final Pattern JOIN = Patterns.of("event.join", "^Welcome to Hypixel SkyBlock!$");
	private static final long SAME_JOIN_MS = 10_000;

	private String name = "";
	private double factor = 1;
	private long seenAt;

	public void onChat(String line, long now) {
		Matcher m = BONUS.matcher(line);
		if (m.matches()) {
			String n = m.group(1) == null ? "XP event" : m.group(1).strip();
			name = n.equals(n.toUpperCase(Locale.ROOT)) ? n.charAt(0) + n.substring(1).toLowerCase(Locale.ROOT) : n;
			factor = 1 + Integer.parseInt(m.group(2)) / 100.0;
			seenAt = now;
		} else if (factor != 1 && now - seenAt > SAME_JOIN_MS && JOIN.matcher(line).matches()) clear();
	}

	public void clear() {
		name = "";
		factor = 1;
	}

	/** „Holidays“ */
	public String name() {
		return name;
	}

	/** 1 = kein Bonus */
	public double factor() {
		return factor;
	}
}
