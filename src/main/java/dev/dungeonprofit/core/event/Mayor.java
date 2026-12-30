package dev.dungeonprofit.core.event;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bürgermeister aus der Wahl-API (kein Key) und was seine Perks für Dungeons bedeuten.
 * Paul: Truhen −20 %, +10 Score, KEINE XP. Derpy „MOAR SKILLZ!!!“: +50 % (gilt laut Wiki auch für Catacombs; Klassen-XP laut FishMod ×1,5).
 */
public record Mayor(String name, List<Perk> perks) {
	public record Perk(String name, String description) {
	}

	/** SkyBlock-Kalender: Start 11.06.2019, ein Jahr = 124 h, ein Tag = 20 min. */
	private static final long EPOCH = 1_560_275_700_000L, YEAR = 446_400_000L, DAY = 1_200_000L;
	/** Amtswechsel am 27. Late Spring = 88 volle Tage nach Jahresbeginn. */
	private static final long CHANGE = 88 * DAY;
	private static final Pattern PERCENT = Pattern.compile("(\\d+)%");
	public static final Mayor NONE = new Mayor("", List.of());

	/** Bonus auf Klassen-XP als 1 + Anteil am Tabellenwert, 1 = keiner. */
	public double classXpFactor() {
		double best = 1;
		for (Perk p : perks) {
			String n = p.name().toUpperCase(Locale.ROOT);
			String d = dev.dungeonprofit.core.text.Text.clean(p.description()).toLowerCase(Locale.ROOT);
			if (n.startsWith("MOAR SKILLZ")) best = Math.max(best, 1.5);
			else if ((d.contains("dungeon") || d.contains("catacombs") || d.contains("class")) && (d.contains(" xp") || d.contains("experience"))) {
				Matcher m = PERCENT.matcher(d);
				if (m.find()) best = Math.max(best, 1 + Integer.parseInt(m.group(1)) / 100.0);
			}
		}
		return best;
	}

	public boolean has(String perk) {
		return perks.stream().anyMatch(p -> p.name().equalsIgnoreCase(perk));
	}

	/** Derpy: vierfache Steuer beim Abholen im Auction House. */
	public boolean quadTaxes() {
		return perks.stream().anyMatch(p -> p.name().toUpperCase(Locale.ROOT).startsWith("QUAD TAXES"));
	}

	/** Paul: Truhen 20 % billiger. */
	public boolean cheaperChests() {
		return has("Marauder");
	}

	/** Paul: +10 Score, S+ ist leichter. */
	public boolean bonusScore() {
		return has("EZPZ");
	}

	/** Amtszeit-Ende eines in Wahljahr {@code year} (API-Feld mayor.election.year) gewählten Bürgermeisters. */
	public static long termEnd(int year) {
		return EPOCH + (year + 1) * YEAR + CHANGE;
	}

	/** Zeitpunkt des nächsten Amtswechsels. */
	public static long nextChange(long now) {
		long year = Math.floorDiv(now - EPOCH, YEAR);
		long t = EPOCH + year * YEAR + CHANGE;
		return t > now ? t : t + YEAR;
	}
}
