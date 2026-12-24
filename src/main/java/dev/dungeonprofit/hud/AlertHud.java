package dev.dungeonprofit.hud;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.core.HealerAlert;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Meldung des Healer-Alarms: „Name is low“ groß im oberen Drittel, darunter das Leben. Hypixels eigene Titel stehen tiefer. */
public final class AlertHud {
	private static boolean errorLogged;

	private AlertHud() {
	}

	/** Wie beim Panel: Ein Fehler landet im Log, statt das Spiel zu beenden. */
	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		try {
			draw(g, Minecraft.getInstance());
		} catch (Exception e) {
			if (!errorLogged) {
				errorLogged = true;
				DungeonProfit.LOG.warn("Fehler im Healer-Alarm (weitere werden nicht geloggt)", e);
			}
		}
	}

	private static void draw(GuiGraphicsExtractor g, Minecraft mc) {
		HealerAlert.Alert a = DungeonProfit.realTracker().alert.shown(System.currentTimeMillis());
		if (a == null || !DungeonProfit.config().healerAlert || mc.gui.hud.isHidden()) return;
		int x = g.guiWidth() / 2, y = g.guiHeight() / 5;
		String low = " is low";
		int w = mc.font.width(a.name() + low);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(2.5f, 2.5f);
		g.text(mc.font, a.name(), -w / 2, 0, Theme.BAD, true);
		g.text(mc.font, low, -w / 2 + mc.font.width(a.name()), 0, Theme.TEXT, true);
		g.pose().popMatrix();
		centered(g, mc.font, a.health() + "❤", x, y + 28);
	}

	private static void centered(GuiGraphicsExtractor g, Font font, String s, int x, int y) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(1.5f, 1.5f);
		g.text(font, s, -font.width(s) / 2, 0, Theme.BAD, true);
		g.pose().popMatrix();
	}
}
