package dev.dungeonprofit.hud;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.core.Panel;
import dev.dungeonprofit.core.chest.ChestOffer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import java.util.List;

/** Gewinn je Truhe rechts neben dem Croesus- und Truhen-Menü. Zeichnet nur, klickt nie. */
public final class ChestPanel {
	private static boolean errorLogged;
	private static Lines lines = Lines.NONE;
	private static List<ChestOffer> builtFor = List.of();
	private static long builtAt;

	private ChestPanel() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> cs) || screen instanceof InventoryScreen) return;
			ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> {
				if (!DungeonProfit.config().chestProfit) return;
				try {
					draw(g, mc.font, lines(mc.font), s.width, s.height, cs.getMenu().slots.size());
				} catch (Exception e) {
					if (!errorLogged) {
						errorLogged = true;
						DungeonProfit.LOG.warn("Fehler beim Truhen-Profit (weitere werden nicht geloggt)", e);
					}
				}
			});
		});
	}

	/** Preise suchen und rechnen nur bei neuem Inhalt, sonst einmal pro Sekunde, nicht in jedem Bild. */
	private static Lines lines(Font font) {
		var t = DungeonProfit.tracker();
		long now = System.currentTimeMillis();
		if (t.menu != builtFor) {
			if (!t.menu.equals(builtFor)) builtAt = 0;
			builtFor = t.menu;
		}
		if (now - builtAt >= 1000) {
			builtAt = now;
			lines = new Lines(font, Panel.chests(t));
		}
		return lines;
	}

	private static void draw(GuiGraphicsExtractor g, Font font, Lines lines, int sw, int sh, int slots) {
		if (lines.rows.isEmpty()) return;
		int w = Math.max(font.width("Chest profit"), lines.width);
		// Truhenmenüs sind 176 breit und 114 + 18 je Reihe hoch, immer mittig
		int x = (sw + 176) / 2 + 6, y = (sh - 114 - 18 * Math.max(1, (slots - 36) / 9)) / 2 + 6;
		float scale = Math.max(0.5f, Math.min(1f, (sw - x - 2) / (float) w));
		g.pose().pushMatrix();
		g.pose().translate(x, Math.max(2, y));
		g.pose().scale(scale, scale);
		g.text(font, "Chest profit", 0, 0, Theme.TEXT_3, true);
		g.fill(0, PanelHud.LH, w, PanelHud.LH + 1, Theme.HAIR);
		lines.draw(g, font, 0, w, PanelHud.LH + 4);
		g.pose().popMatrix();
	}
}
