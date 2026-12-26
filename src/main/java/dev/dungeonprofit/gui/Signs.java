package dev.dungeonprofit.gui;

import dev.dungeonprofit.core.log.RngItem;
import dev.dungeonprofit.hud.Theme;
import dev.dungeonprofit.hud.Ui;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Wand, Schilder und Item-Bilder der Drop-Wand. Alle Texturen kommen aus Minecraft, folgen also dem Texturenpaket. */
final class Signs {
	/** Das Brett ist in der Textur 24 × 12 Pixel groß (darunter der Pfosten), hier viermal so groß; ein Block ist wie in der Welt so breit wie ein Schild */
	static final int W = 96, H = 48;
	private static final Identifier BOARD = Identifier.withDefaultNamespace("textures/gui/signs/dark_oak.png"),
			STONE = Identifier.withDefaultNamespace("textures/block/stone_bricks.png");
	private static final Map<String, ItemStack> ICONS = new HashMap<>();

	/** Eine Zeile auf dem Schild */
	record Ink(String text, int color) {
	}

	private Signs() {
	}

	/** Gemauerter Hintergrund, der beim Scrollen mitläuft. */
	static void wall(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int scroll) {
		float v = scroll / (float) W;
		g.blit(STONE, x1, y1, x2, y2, 0, (x2 - x1) / (float) W, v, v + (y2 - y1) / (float) W);
		g.fill(x1, y1, x2, y2, 0x98000000);
	}

	/** @param frame Farbe des Rahmens, 0 = keiner. Er liegt als Fläche unter dem Brett: Minecraft ordnet nach gerundeten Rechtecken, ein Strich darüber verschwände bei halber Größe. */
	static void sign(GuiGraphicsExtractor g, Font font, int x, int y, boolean hover, int frame, List<Ink> lines) {
		g.fill(x + 2, y + 3, x + W + 2, y + H + 3, 0x60000000);
		if (frame != 0) g.fill(x - 1, y - 1, x + W + 1, y + H + 1, frame);
		g.blit(BOARD, x, y, x + W, y + H, 0, 1, 0, 12 / 26f);
		if (hover) g.fill(x, y, x + W, y + H, 0x18FFFFFF);
		int ty = y + 5;
		for (Ink l : lines) {
			String s = Ui.cut(font, l.text(), W - 8);
			g.text(font, s, x + (W - font.width(s)) / 2, ty, l.color(), true);
			ty += 10;
		}
	}

	/** @param got false = noch keiner, dann blass */
	static void icon(GuiGraphicsExtractor g, RngItem i, int x, int y, boolean got) {
		g.fakeItem(ICONS.computeIfAbsent(i.name(), Signs::stack), x, y);
		if (!got) g.fill(x, y, x + 16, y + 16, Theme.BG_RAISED & 0xA0FFFFFF);
	}

	/** So sehen die Items auch auf SkyBlock aus; Köpfe durch etwas Ähnliches ersetzt. */
	private static ItemStack stack(String name) {
		Item item = switch (name) {
			case "Necron's Handle" -> Items.STICK;
			case "Implosion", "Wither Shield", "Shadow Warp" -> Items.WRITABLE_BOOK;
			case "Dark Claymore" -> Items.STONE_SWORD;
			case "Necron Dye" -> Items.DYE.red();
			case "Livid Dye" -> Items.DYE.lightGray();
			case "Master Skull - Tier 5" -> Items.SKELETON_SKULL;
			case "Giant's Sword" -> Items.IRON_SWORD;
			case "Shadow Fury" -> Items.DIAMOND_SWORD;
			case "Precursor Eye" -> Items.ENDER_EYE;
			default -> name.endsWith("Master Star") ? Items.NETHER_STAR : Items.CHEST;
		};
		ItemStack s = new ItemStack(item);
		if (item == Items.STICK || item == Items.WRITABLE_BOOK) s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		return s;
	}
}
