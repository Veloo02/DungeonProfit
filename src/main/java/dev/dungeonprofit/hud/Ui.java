package dev.dungeonprofit.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Zeichenhelfer (aus BlazeUtils hud/Ui, gekürzt). */
public final class Ui {
	private Ui() {
	}

	/** Fläche mit 1-px-Rahmen und „pixel-runden“ Ecken (Eckpixel ausgespart). */
	public static void box(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int fill, int line) {
		g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
		g.fill(x1 + 1, y1, x2 - 1, y1 + 1, line);
		g.fill(x1 + 1, y2 - 1, x2 - 1, y2, line);
		g.fill(x1, y1 + 1, x1 + 1, y2 - 1, line);
		g.fill(x2 - 1, y1 + 1, x2, y2 - 1, line);
	}

	/** Nur der Rahmen, 1 px. */
	public static void frame(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
		g.fill(x1, y1, x2, y1 + 1, color);
		g.fill(x1, y2 - 1, x2, y2, color);
		g.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
		g.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
	}

	/** Rechtsbündig bis {@code right}. */
	public static void right(GuiGraphicsExtractor g, Font font, String s, int right, int y, int color) {
		g.text(font, s, right - font.width(s), y, color, true);
	}

	/** Auf {@code width} kürzen, mit „…“. */
	public static String cut(Font font, String s, int width) {
		return font.width(s) <= width ? s : font.plainSubstrByWidth(s, Math.max(0, width - font.width("…"))) + "…";
	}

	public static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
		return mx >= x1 && mx < x2 && my >= y1 && my < y2;
	}
}
