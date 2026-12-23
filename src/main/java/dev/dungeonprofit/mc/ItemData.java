package dev.dungeonprofit.mc;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** SkyBlock-Daten eines Items lesen ({@code minecraft:custom_data}, Lore). Nur lesen. */
public final class ItemData {
	private ItemData() {
	}

	public static CompoundTag tag(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return new CompoundTag();
		CustomData cd = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
		return cd.copyTag();
	}

	public static String skyblockId(CompoundTag t) {
		return t.getStringOr("id", "");
	}

	/** Lore mit Farbcodes (Spirit-Pet: Seltenheit steckt in der Farbe). */
	public static List<String> coloredLore(ItemStack stack) {
		List<String> out = new ArrayList<>();
		if (stack == null || stack.isEmpty()) return out;
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore != null) for (Component c : lore.lines()) out.add(Texts.legacy(c));
		return out;
	}

	public static List<String> lore(ItemStack stack) {
		List<String> out = new ArrayList<>();
		if (stack == null || stack.isEmpty()) return out;
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore != null) for (Component c : lore.lines()) out.add(c.getString());
		return out;
	}
}
