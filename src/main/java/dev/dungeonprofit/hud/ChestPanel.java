package dev.dungeonprofit.hud;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.config.Config;
import dev.dungeonprofit.core.Panel;
import dev.dungeonprofit.core.Spot;
import dev.dungeonprofit.core.chest.ChestOffer;
import dev.dungeonprofit.mc.Keys;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.List;

/**
 * Gewinn je Truhe neben dem Croesus- und Truhen-Menü. Ziehen, Mausrad = Größe, Rechtsklick = wieder automatisch, alles direkt
 * im Menü: dort sieht man, was er verdeckt. Fängt nur Klicks auf die eigene Fläche ab, nichts geht an den Server.
 */
public final class ChestPanel {
	private static final String TITLE = "Chest profit", HELP = "Drag · scroll = size · right-click = default";
	private static boolean errorLogged;
	private static Lines lines = Lines.NONE;
	private static List<ChestOffer> builtFor = List.of();
	private static long builtAt;
	/** zuletzt gezeichnete Fläche {x1, y1, x2, y2}, leer = nicht zu sehen */
	private static int[] bounds = {0, 0, 0, 0};
	private static boolean dragging, changed;
	private static int grabX, grabY;

	private ChestPanel() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> cs) || screen instanceof InventoryScreen) return;
			bounds = new int[4];
			dragging = false;
			ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> {
				bounds = new int[4];
				if (!DungeonProfit.config().chestProfit) return;
				try {
					draw(g, mc.font, lines(mc.font), s.width, s.height, cs.getMenu().slots.size(), mx, my);
				} catch (Exception e) {
					if (!errorLogged) {
						errorLogged = true;
						DungeonProfit.LOG.warn("Fehler beim Truhen-Profit (weitere werden nicht geloggt)", e);
					}
				}
			});
			OwnMouse.register(screen, new Mouse(screen));
			ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, dx, dy) -> {
				if (!inside(x, y)) return true;
				Config c = DungeonProfit.config();
				c.chestScale = Math.clamp(Math.round(c.chestScale * 10 + Math.signum(dy)) / 10f, 0.5f, 2f);
				changed = true;
				return false;
			});
			ScreenEvents.remove(screen).register(s -> save());
		});
	}

	private record Mouse(Screen screen) implements OwnMouse {
		@Override
		public boolean press(MouseButtonEvent e) {
			if (!inside(e.x(), e.y())) return false;
			if (e.button() == Keys.MOUSE_RIGHT) {
				Config c = DungeonProfit.config(), def = new Config();
				c.chestX = def.chestX;
				c.chestY = def.chestY;
				c.chestScale = def.chestScale;
				changed = true;
			} else if (e.button() == Keys.MOUSE_LEFT) {
				dragging = true;
				grabX = (int) e.x() - bounds[0];
				grabY = (int) e.y() - bounds[1];
			}
			return true;
		}

		@Override
		public void drag(MouseButtonEvent e) {
			if (!dragging) return;
			Config c = DungeonProfit.config();
			c.chestX = Spot.offset((int) e.x() - grabX, screen.width);
			c.chestY = Spot.offset((int) e.y() - grabY, screen.height);
			changed = true;
		}

		@Override
		public void release() {
			dragging = false;
			save();
		}
	}

	private static void save() {
		if (changed) DungeonProfit.settingsChanged();
		changed = false;
	}

	private static boolean inside(double mx, double my) {
		return Ui.inside(mx, my, bounds[0], bounds[1], bounds[2], bounds[3]);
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

	private static void draw(GuiGraphicsExtractor g, Font font, Lines lines, int sw, int sh, int slots, int mx, int my) {
		if (lines.rows.isEmpty()) return;
		Config c = DungeonProfit.config();
		int w = Math.max(font.width(TITLE), lines.width), h = PanelHud.LH + 4 + lines.height();
		Spot p = Spot.of(c.chestX, c.chestY, c.chestScale, sw, sh, Math.max(1, (slots - 36) / 9), w, h);
		int x2 = p.x() + Math.round(w * p.scale()), y2 = p.y() + Math.round(h * p.scale());
		bounds = new int[]{p.x(), p.y(), x2, y2};
		g.pose().pushMatrix();
		g.pose().translate(p.x(), p.y());
		g.pose().scale(p.scale(), p.scale());
		g.text(font, TITLE, 0, 0, Theme.TEXT_3, true);
		g.fill(0, PanelHud.LH, w, PanelHud.LH + 1, Theme.HAIR);
		lines.draw(g, font, 0, w, PanelHud.LH + 4);
		g.pose().popMatrix();
		if (!dragging && !inside(mx, my)) return;
		Ui.frame(g, p.x() - 2, p.y() - 2, x2 + 2, y2 + 2, Theme.GOLD);
		// links vom Menü nicht hineinragen, dort wäre der Text kaum zu lesen
		int hw = font.width(HELP), hy = y2 + 14 <= sh ? y2 + 4 : p.y() - 12, menu = (sw - Spot.MENU) / 2 - 4;
		int hx = Math.min(p.x(), p.x() < menu ? menu - hw : sw - hw - 2);
		g.text(font, HELP, Math.max(2, hx), hy, Theme.TEXT_2, true);
	}
}
