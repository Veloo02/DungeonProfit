package dev.dungeonprofit.hud;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.core.HealerAlert;
import dev.dungeonprofit.core.ScoreAlert;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Kurze Meldungen groß im oberen Drittel: „Name is low“ mit dem Leben und „296 Score“ mit dem, was fehlt. Hypixels eigene Titel stehen tiefer. */
public final class AlertHud {
	/** Höhe einer Meldung: kommen beide zugleich, steht die zweite darunter */
	private static final int HEIGHT = 50;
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
				DungeonProfit.LOG.warn("Fehler in einer Meldung (weitere werden nicht geloggt)", e);
			}
		}
	}

	private static void draw(GuiGraphicsExtractor g, Minecraft mc) {
		if (mc.gui.hud.isHidden()) return;
		long now = System.currentTimeMillis();
		int y = g.guiHeight() / 5;
		HealerAlert.Alert low = DungeonProfit.config().healerAlert ? DungeonProfit.realTracker().alert.shown(now) : null;
		if (low != null) {
			message(g, mc.font, y, low.name(), " is low", low.health() + "❤", Theme.BAD, Theme.BAD);
			y += HEIGHT;
		}
		ScoreAlert.Alert score = DungeonProfit.config().scoreAlert ? DungeonProfit.realTracker().score.shown(now) : null;
		if (score != null) message(g, mc.font, y, String.valueOf(score.score()), " Score", score.text(), color(score.from()), Theme.TEXT);
	}

	/** @param from Schwelle, ab der gemeldet wurde: Die Farbe sagt, was fehlt */
	private static int color(int from) {
		return from == ScoreAlert.PUZZLE ? Theme.ACCENT : from == ScoreAlert.ROOM ? Theme.GOLD : Theme.GOOD;
	}

	/** Zwei Zeilen in der Mitte: {@code big} farbig und {@code rest} weiß, darunter kleiner {@code small}. */
	private static void message(GuiGraphicsExtractor g, Font font, int y, String big, String rest, String small, int color, int smallColor) {
		int left = scaled(g, font.width(big + rest), y, 2.5f);
		g.text(font, big, left, 0, color, true);
		g.text(font, rest, left + font.width(big), 0, Theme.TEXT, true);
		g.pose().popMatrix();
		g.text(font, small, scaled(g, font.width(small), y + 28, 1.5f), 0, smallColor, true);
		g.pose().popMatrix();
	}

	/** Verschiebt in die Mitte und vergrößert, aber nie über den Rand hinaus. @return linker Rand des Texts */
	private static int scaled(GuiGraphicsExtractor g, int width, int y, float scale) {
		float s = Math.min(scale, (g.guiWidth() - 10f) / width);
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2, y);
		g.pose().scale(s, s);
		return -width / 2;
	}
}
