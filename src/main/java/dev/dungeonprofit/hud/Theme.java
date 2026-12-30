package dev.dungeonprofit.hud;

import dev.dungeonprofit.core.Panel;

/** Farben des Blaze-Trackers (BlazeUtils hud/Theme, Design „Obsidian“, Standard-Stil Minimal). ARGB. */
public final class Theme {
	/** Haarlinie: Weiß 14 % */
	public static final int HAIR = 0x24FFFFFF;
	public static final int TOOLTIP_BG = 0xF0101012, TOOLTIP_LINE = 0xFF3A3A40, BUTTON_BG = 0xFF1E1E1E;
	/** Flächen und Linien der Fenster */
	public static final int BG_BASE = 0xF20A0A0B, BG_RAISED = 0xFF17171A, BG_HOVER = 0xFF1E1E22, LINE = 0xFF222226, LINE_STRONG = 0xFF2F2F35;
	public static final int TEXT = 0xFFF4F4F5, TEXT_2 = 0xFFB4B4BC, TEXT_3 = 0xFF7C7C86;
	public static final int ACCENT = 0xFFFF6A1A, GOOD = 0xFF4ADE80, BAD = 0xFFF87171, WARN = 0xFFFBBF24, GOLD = 0xFFFACC15;

	private Theme() {
	}

	/** Dieselbe Farbe mit Deckkraft {@code a} (0–255) */
	public static int alpha(int color, int a) {
		return color & 0xFFFFFF | a << 24;
	}

	/** So weit Richtung Weiß: 0 = unverändert, 1 = weiß */
	public static int light(int color, float by) {
		int out = color & 0xFF000000;
		for (int s = 0; s < 24; s += 8) {
			int c = color >> s & 0xFF;
			out |= Math.round(c + (255 - c) * by) << s;
		}
		return out;
	}

	public static int of(Panel.Tone t) {
		return switch (t) {
			case TEXT -> TEXT;
			case LABEL -> TEXT_2;
			case MUTED -> TEXT_3;
			case GOOD -> GOOD;
			case BAD -> BAD;
			case WARN -> WARN;
			case GOLD -> GOLD;
			case ACCENT -> ACCENT;
		};
	}
}
