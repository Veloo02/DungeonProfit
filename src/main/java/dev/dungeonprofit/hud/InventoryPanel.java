package dev.dungeonprofit.hud;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.DungeonProfitClient;
import dev.dungeonprofit.config.Config;
import dev.dungeonprofit.core.Panel;
import dev.dungeonprofit.gui.StatsScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import java.util.ArrayList;
import java.util.List;

/**
 * Panel im eigenen Inventar wie beim Blaze-Tracker: Titel klickt auf/zu, Knöpfe Stop/Reset/Total/Stats darunter, Hover zeigt Details.
 * Nur Klicks auf eigene Flächen werden abgefangen, nichts geht an den Server.
 */
public final class InventoryPanel {
	private static final long CONFIRM_MS = 3_000;
	private static final int STOP = 0, RESET = 1, TOTAL = 2, STATS = 3, FOLD = 4;
	private static final List<int[]> BUTTONS = new ArrayList<>();
	private static long confirmUntil;
	private static boolean errorLogged;
	private static List<Panel.Row> tip = List.of();
	private static String tipId = "";
	private static Object tipFor;
	private static long tipAt;

	private InventoryPanel() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof InventoryScreen)) return;
			ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> {
				BUTTONS.clear();
				if (!PanelHud.visible()) return;
				try {
					Config cfg = DungeonProfit.config();
					PanelHud.draw(g, mc.font, cfg);
					buttons(g, mc.font, cfg);
					for (PanelHud.Hit hit : PanelHud.HITS)
						if (mx >= hit.x1() && mx < hit.x2() && my >= hit.y1() && my < hit.y2())
							tooltip(g, mc.font, tip(hit.id(), cfg), mx, my, s.width, s.height);
				} catch (Exception e) {
					if (!errorLogged) {
						errorLogged = true;
						DungeonProfit.LOG.warn("Fehler beim Panel im Inventar (weitere werden nicht geloggt)", e);
					}
				}
			});
			ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
				for (int[] b : List.copyOf(BUTTONS)) {
					if (event.x() >= b[0] && event.x() < b[2] && event.y() >= b[1] && event.y() < b[3]) {
						click(b[4]);
						return false;
					}
				}
				return true;
			});
		});
	}

	/** Wie das Panel höchstens 4× pro Sekunde neu rechnen. */
	private static List<Panel.Row> tip(String id, Config cfg) {
		long now = System.currentTimeMillis();
		Object stats = DungeonProfit.shown();
		if (!id.equals(tipId) || stats != tipFor || now - tipAt >= 250) {
			tip = Panel.tooltip(id, DungeonProfit.tracker(), DungeonProfit.shown(), cfg.perHourWithDowntime, DungeonProfit.now());
			tipId = id;
			tipFor = stats;
			tipAt = now;
		}
		return tip;
	}

	private static void buttons(GuiGraphicsExtractor g, Font font, Config cfg) {
		int[] r = PanelHud.bounds;
		BUTTONS.add(new int[]{r[0], r[1], r[2], r[1] + Math.round(PanelHud.LH * cfg.hudScale), FOLD});
		String[] labels = {cfg.enabled ? "Stop" : "Resume", System.currentTimeMillis() < confirmUntil ? "Click again!" : "Reset", cfg.showTotal ? "Session" : "Total", "Stats"};
		int[] colors = {cfg.enabled ? 0xFFFFAA00 : 0xFF55FF55, 0xFFFF5555, 0xFFFFFF55, Theme.ACCENT};
		int all = 0;
		for (String l : labels) all += font.width(l) + 9;
		// am rechten Bildschirmrand nach links rücken, damit kein Knopf hinausragt
		int x = Math.max(0, Math.min(r[0], Minecraft.getInstance().getWindow().getGuiScaledWidth() - all)), y = r[3] + 4;
		if (y + 14 > Minecraft.getInstance().getWindow().getGuiScaledHeight()) y = r[1] - 18;
		for (int i = 0; i < labels.length; i++) {
			int w = font.width(labels[i]) + 6;
			g.fill(x, y, x + w, y + 12, Theme.BUTTON_BG);
			g.fill(x, y + 11, x + w, y + 12, colors[i]);
			g.text(font, labels[i], x + 3, y + 2, colors[i], true);
			BUTTONS.add(new int[]{x, y, x + w, y + 12, i});
			x += w + 3;
		}
	}

	private static void tooltip(GuiGraphicsExtractor g, Font font, List<Panel.Row> lines, int mx, int my, int sw, int sh) {
		if (lines.isEmpty()) return;
		int w = 0;
		for (Panel.Row r : lines) w = Math.max(w, font.width(r.label()) + PanelHud.GAP + PanelHud.width(font, r.value()));
		int bw = w + 8, bh = lines.size() * PanelHud.LH + 7;
		// das Spielermodell im Inventar würde den Kasten überdecken → links davon bleiben, notfalls kleiner zeichnen
		int invLeft = (sw - 176) / 2 - 2, invRight = (sw + 176) / 2 + 2;
		boolean right = mx >= sw / 2;
		int room = right ? sw - invRight : invLeft;
		float s = bw > room ? Math.max(0.5f, room / (float) bw) : 1f;
		int x = right ? Math.max(invRight, Math.min(mx + 10, Math.round(sw - bw * s))) : Math.max(0, Math.min(mx + 10, Math.round(invLeft - bw * s)));
		int y = Math.max(0, Math.min(my + 10, Math.round(sh - bh * s)));
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(s, s);
		g.fill(0, 0, bw, bh, Theme.TOOLTIP_BG);
		g.fill(0, 0, bw, 1, Theme.TOOLTIP_LINE);
		g.fill(0, bh - 1, bw, bh, Theme.TOOLTIP_LINE);
		int ly = 4;
		for (Panel.Row r : lines) {
			g.text(font, r.label(), 4, ly, Theme.TEXT_2, true);
			PanelHud.segs(g, font, r.value(), bw - 4 - PanelHud.width(font, r.value()), ly);
			ly += PanelHud.LH;
		}
		g.pose().popMatrix();
	}

	private static void click(int action) {
		Config cfg = DungeonProfit.config();
		switch (action) {
			case STOP -> cfg.enabled = !cfg.enabled;
			case TOTAL -> cfg.showTotal = !cfg.showTotal;
			case STATS -> DungeonProfitClient.open(new StatsScreen(-1));
			case FOLD -> cfg.collapsed = !cfg.collapsed;
			default -> {
				long now = System.currentTimeMillis();
				if (now < confirmUntil) {
					confirmUntil = 0;
					// immer nur die Session; das Gesamt setzt nur die Einstellungsseite zurück
					DungeonProfit.realTracker().resetSession();
					DungeonProfit.saveAll();
				} else confirmUntil = now + CONFIRM_MS;
			}
		}
		DungeonProfit.settingsChanged();
	}
}
