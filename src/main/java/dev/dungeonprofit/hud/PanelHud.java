package dev.dungeonprofit.hud;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.config.Config;
import dev.dungeonprofit.core.Panel;
import dev.dungeonprofit.gui.HudEditorScreen;
import dev.dungeonprofit.gui.StatsScreen;
import dev.dungeonprofit.mc.MenuReader;
import dev.dungeonprofit.mc.Simulation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import java.util.ArrayList;
import java.util.List;

/** Das eine Panel im Stil des Blaze-Session-Panels: kein Kasten, Textschatten, Haarlinie, Label links, Wert rechtsbündig. */
public final class PanelHud {
	static final int LH = 10, MIN_W = 120, GAP = 12;
	/** Zuletzt gezeichnete Fläche {x1, y1, x2, y2}. */
	public static int[] bounds = {0, 0, 0, 0};
	/** Flächen der Zeilen für den Hover. */
	static final List<Hit> HITS = new ArrayList<>();
	private static boolean errorLogged;
	private static Lines lines = Lines.NONE;
	private static List<Panel.Seg> badge = List.of();
	private static long builtAt;
	private static Object builtFor;

	record Hit(String id, int x1, int y1, int x2, int y2) {
	}

	private PanelHud() {
	}

	static boolean visible() {
		Config c = DungeonProfit.config();
		return c != null && Minecraft.getInstance().player != null && (Simulation.active()
				|| c.show.visible(MenuReader.dungeonArea(), MenuReader.dungeonHub(), DungeonProfit.realTracker().runs.running()));
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (!visible() || mc.gui.hud.isHidden()) return;
		// Editor und Inventar zeichnen das Panel selbst, im Statistik-Fenster stünde es nur im Weg
		var screen = mc.gui.screen();
		if (screen instanceof HudEditorScreen || screen instanceof InventoryScreen || screen instanceof StatsScreen) return;
		drawSafely(g, mc.font, DungeonProfit.config());
	}

	/** Wie {@link #draw}, aber ein Fehler landet im Log, statt das Spiel zu beenden. */
	public static void drawSafely(GuiGraphicsExtractor g, Font font, Config cfg) {
		try {
			draw(g, font, cfg);
		} catch (Exception e) {
			if (!errorLogged) {
				errorLogged = true;
				DungeonProfit.LOG.warn("HUD-Fehler (weitere werden nicht geloggt)", e);
			}
		}
	}

	/** RTCA-Rechnung und Texte höchstens 4× pro Sekunde, nicht in jedem Frame. */
	private static void build(Font font, Config cfg) {
		long real = System.currentTimeMillis();
		Object key = DungeonProfit.shown();
		if (key == builtFor && real - builtAt < 250) return;
		builtAt = real;
		builtFor = key;
		var t = DungeonProfit.tracker();
		long now = DungeonProfit.now();
		lines = new Lines(font, Panel.rows(t, DungeonProfit.shown(), cfg.perHourWithDowntime, now).stream().filter(r -> !cfg.hiddenRows.contains(r.id())).toList());
		badge = Panel.badge(t, now);
	}

	public static void draw(GuiGraphicsExtractor g, Font font, Config cfg) {
		build(font, cfg);
		var t = DungeonProfit.tracker();
		boolean stopped = t.runs.stopped();
		String title = (cfg.collapsed ? "▶ " : "▼ ") + (cfg.showTotal ? "Dungeons Total" : "Dungeons") + (stopped ? " (stopped)" : "");
		String floor = t.shownFloor() == null ? "" : t.shownFloor();
		int head = font.width(title) + badge.stream().mapToInt(b -> 6 + font.width(b.text())).sum() + GAP + font.width(floor);
		int w = Math.max(MIN_W, cfg.collapsed ? head : Math.max(head, lines.width));
		int h = cfg.collapsed ? LH : LH + 4 + lines.height();
		Minecraft mc = Minecraft.getInstance();
		float s = cfg.hudScale;
		int x = Math.max(0, Math.min(Math.round(mc.getWindow().getGuiScaledWidth() - w * s), cfg.hudX));
		int y = Math.max(0, Math.min(Math.round(mc.getWindow().getGuiScaledHeight() - h * s), cfg.hudY));
		bounds = new int[]{x, y, x + Math.round(w * s), y + Math.round(h * s)};
		HITS.clear();
		HITS.add(new Hit("title", x, y, bounds[2], y + Math.round(LH * s)));
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(s, s);
		g.text(font, title, 0, 0, stopped ? Theme.WARN : Theme.TEXT_3, true);
		int bx = font.width(title) + 6;
		for (Panel.Seg b : badge) {
			g.text(font, b.text(), bx, 0, Theme.of(b.tone()), true);
			bx += font.width(b.text()) + 6;
		}
		g.text(font, floor, w - font.width(floor), 0, Theme.TEXT_3, true);
		if (!cfg.collapsed) {
			g.fill(0, LH, w, LH + 1, Theme.HAIR);
			int ly = LH + 4;
			lines.draw(g, font, 0, w, ly);
			for (Panel.Row r : lines.rows) {
				HITS.add(new Hit(r.id(), x, y + Math.round((ly - 1) * s), bounds[2], y + Math.round((ly + LH - 1) * s)));
				ly += LH;
			}
		}
		g.pose().popMatrix();
	}
}
