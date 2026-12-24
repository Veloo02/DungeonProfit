package dev.dungeonprofit.hud;

import dev.dungeonprofit.core.Panel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Zeilen eines Panels, fertig zum Zeichnen: Beschriftung links, Wert rechtsbündig. Schreibrichtung und Breite zu bestimmen
 * kostet mehr als das Zeichnen selbst, das passiert darum hier einmal je neuem Text und nicht in jedem Bild.
 */
final class Lines {
	static final Lines NONE = new Lines(null, List.of());

	private record Part(FormattedCharSequence text, int width, int color) {
		private Part(Font font, String s, int color) {
			// wie GuiGraphicsExtractor.text(String)
			this(Language.getInstance().getVisualOrder(FormattedText.of(s)), font.width(s), color);
		}
	}

	private record Line(Part label, List<Part> value, int width) {
	}

	final List<Panel.Row> rows;
	/** breiteste Zeile samt Lücke */
	final int width;
	private final List<Line> lines = new ArrayList<>();

	Lines(Font font, List<Panel.Row> rows) {
		this.rows = rows;
		int w = 0;
		for (Panel.Row r : rows) {
			Part label = new Part(font, r.label(), Theme.TEXT_2);
			List<Part> value = r.value().stream().map(s -> new Part(font, s.text(), Theme.of(s.tone()))).toList();
			Line l = new Line(label, value, value.stream().mapToInt(Part::width).sum());
			lines.add(l);
			w = Math.max(w, label.width() + PanelHud.GAP + l.width());
		}
		width = w;
	}

	int height() {
		return rows.size() * PanelHud.LH;
	}

	void draw(GuiGraphicsExtractor g, Font font, int left, int right, int y) {
		for (Line l : lines) {
			g.text(font, l.label().text(), left, y, l.label().color(), true);
			int x = right - l.width();
			for (Part p : l.value()) {
				g.text(font, p.text(), x, y, p.color(), true);
				x += p.width();
			}
			y += PanelHud.LH;
		}
	}
}
