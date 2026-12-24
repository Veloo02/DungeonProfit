package dev.dungeonprofit.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Tab-Liste in Anzeigereihenfolge: Zeilen wie „Ultimate: Ready“ gehören zum Spieler darüber. */
public final class TabReader {
	private static final Comparator<PlayerInfo> ORDER = Comparator.comparingInt((PlayerInfo p) -> -p.getTabListOrder())
			.thenComparing(p -> p.getGameMode() == GameType.SPECTATOR)
			.thenComparing(p -> p.getTeam() == null ? "" : p.getTeam().getName())
			.thenComparing(p -> p.getProfile().name(), String::compareToIgnoreCase);

	private TabReader() {
	}

	public static List<Component> lines(Minecraft mc) {
		if (mc.getConnection() == null) return List.of();
		return mc.getConnection().getListedOnlinePlayers().stream().sorted(ORDER).map(PlayerInfo::getTabListDisplayName).filter(Objects::nonNull).toList();
	}
}
