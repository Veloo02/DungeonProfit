package dev.dungeonprofit.gui;

import dev.dungeonprofit.core.log.RngItem;
import dev.dungeonprofit.hud.Theme;
import dev.dungeonprofit.hud.Ui;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/** Item-Bilder, Schein und große Schrift der Drop-Wand. Die Bilder kommen aus Minecraft, folgen also dem Texturenpaket. */
final class RngArt {
	private static final Map<String, ItemStack> ICONS = new HashMap<>();
	/** Deckkraft des Scheins um einen Rahmen, von innen nach außen */
	private static final int[] HALO = {0x48, 0x2A, 0x16, 0x0A};

	private RngArt() {
	}

	/** @param size Vielfaches von 16 Pixeln, @param veil Farbe des Grundes, wenn das Bild blass sein soll; 0 = kräftig */
	static void icon(GuiGraphicsExtractor g, RngItem i, int x, int y, int size, int veil) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size, size);
		g.fakeItem(stack(i), 0, 0);
		if (veil != 0) g.fill(0, 0, 16, 16, Theme.alpha(veil, 0xA0));
		g.pose().popMatrix();
	}

	/** Haben beide dasselbe Bild? */
	static boolean twins(RngItem a, RngItem b) {
		return stack(a).is(stack(b).getItem());
	}

	/** Rahmen wie eine Leuchtröhre: heller Strich, außen herum die Farbe. @param reach so viele Pixel Schein, höchstens 4 */
	static void neon(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color, int reach) {
		for (int i = 0; i < reach; i++) Ui.frame(g, x1 - 1 - i, y1 - 1 - i, x2 + 1 + i, y2 + 1 + i, Theme.alpha(color, HALO[i]));
		Ui.frame(g, x1, y1, x2, y2, Theme.light(color, .4f));
	}

	/** Runder Schein, zur Mitte heller. @param pixel so groß sind seine Pixel, passend zum Bild davor */
	static void glow(GuiGraphicsExtractor g, int x, int y, int radius, int pixel, int color) {
		for (int r = radius; r > 2; r -= 2)
			for (int row = -r; row < r; row++) {
				int half = (int) Math.round(Math.sqrt(r * r - (row + .5) * (row + .5))) * pixel;
				g.fill(x - half, y + row * pixel, x + half, y + (row + 1) * pixel, Theme.alpha(color, 0x0D));
			}
	}

	static void text(GuiGraphicsExtractor g, Font font, String s, int x, int y, int size, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size, size);
		g.text(font, s, 0, 0, color, true);
		g.pose().popMatrix();
	}

	/** So sehen die Items auch auf SkyBlock aus; Köpfe durch etwas Ähnliches ersetzt. */
	private static ItemStack stack(RngItem i) {
		return ICONS.computeIfAbsent(i.name(), name -> {
			Item item = switch (name) {
				case "Necron's Handle" -> Items.STICK;
				case "Implosion", "Wither Shield", "Shadow Warp" -> Items.WRITABLE_BOOK;
				case "Dark Claymore" -> Items.STONE_SWORD;
				case "Necron Dye" -> Items.DYE.red();
				case "Livid Dye" -> Items.DYE.lightGray();
				case "Giant's Sword" -> Items.IRON_SWORD;
				case "Shadow Fury" -> Items.DIAMOND_SWORD;
				case "Precursor Eye" -> Items.ENDER_EYE;
				default -> name.endsWith("Master Star") ? Items.NETHER_STAR : Items.CHEST;
			};
			ItemStack s = new ItemStack(item);
			if (item == Items.STICK || item == Items.WRITABLE_BOOK) s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
			return s;
		});
	}
}
