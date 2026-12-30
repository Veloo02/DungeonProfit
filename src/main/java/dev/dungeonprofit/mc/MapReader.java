package dev.dungeonprofit.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Die Karte in Hotbar-Slot 9: genau das Bild, das der Spieler dort sieht. */
final class MapReader {
	private static final int SLOT = 8;
	/** Als Geist liegt sie zeitweise nicht im Slot, ihr Bild kommt trotzdem weiter */
	private static MapId last;

	private MapReader() {
	}

	/** @return 128×128 Farbwerte für {@link dev.dungeonprofit.core.run.DungeonMap}, null = keine Karte */
	static byte[] colors(Minecraft mc) {
		MapId id = mc.player.getInventory().getItem(SLOT).get(DataComponents.MAP_ID);
		if (id != null) last = id;
		MapItemSavedData map = last == null ? null : MapItem.getSavedData(last, mc.level);
		return map == null ? null : map.colors;
	}
}
