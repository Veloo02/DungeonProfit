package dev.dungeonprofit.core.rtca;

/** XP-Tabelle der Klassen (gleich wie Catacombs). Quelle: NEU-REPO constants/leveling.json, 22.12.2026. */
public final class ClassXp {
	private static final long[] STEP = {50, 75, 110, 160, 230, 330, 470, 670, 950, 1340, 1890, 2665, 3760, 5260, 7380, 10300, 14400,
			20000, 27600, 38000, 52500, 71500, 97000, 132000, 180000, 243000, 328000, 445000, 600000, 800000, 1065000, 1410000,
			1900000, 2500000, 3300000, 4300000, 5600000, 7200000, 9200000, 12000000, 15000000, 19000000, 24000000, 30000000,
			38000000, 48000000, 60000000, 75000000, 93000000, 116250000};
	private static final long OVERFLOW = 200_000_000;
	/** XP für Level 50: 569.809.640 */
	public static final long LEVEL_50 = sum(50);

	private ClassXp() {
	}

	private static long sum(int levels) {
		long s = 0;
		for (int i = 0; i < Math.min(levels, STEP.length); i++) s += STEP[i];
		return s;
	}

	/** 43.7 → XP. Über 50 je Level 200 Mio. */
	public static double xpAt(double level) {
		if (level <= 0) return 0;
		int whole = (int) level;
		double frac = level - whole;
		if (whole >= 50) return LEVEL_50 + (level - 50) * OVERFLOW;
		return sum(whole) + STEP[whole] * frac;
	}

	public static double levelOf(double xp) {
		double left = Math.max(0, xp);
		for (int i = 0; i < STEP.length; i++) {
			if (left < STEP[i]) return i + left / STEP[i];
			left -= STEP[i];
		}
		return 50 + left / OVERFLOW;
	}

	/** XP innerhalb des Levels, die bis zum nächsten nötig sind (level 0–49). */
	public static long step(int level) {
		return level < 0 || level >= STEP.length ? OVERFLOW : STEP[level];
	}
}
