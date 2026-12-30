package dev.dungeonprofit.e2e;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.dungeonprofit.DungeonProfit;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Nur für den Nachbau, nie ausliefern. „/tabline <Text>“ setzt den eigenen Tab-Eintrag, {me} = eigener Name.
 * „/tabparty <Klasse> <Ult>“ baut die Tab-Liste einer Party: „/tabparty Healer Ready“, „/tabparty DEAD N/A“.
 * „/hidechat“ blendet alle Systemzeilen aus, so wie Odin (Extra Stats) und Devonian (Chest Rewards) es tun.
 * Jeder Ton steht als „TON …“ im Log (braucht ALSOFT_DRIVERS=null, damit die Tonausgabe ohne Soundkarte läuft).
 */
public class TabMod implements ClientModInitializer {
	private static boolean hide;

	@Override
	public void onInitializeClient() {
		Perf.register();
		ClientLifecycleEvents.CLIENT_STARTED.register(mc -> mc.getSoundManager().addListener((sound, events, range) -> DungeonProfit.LOG.info("TON " + sound.getIdentifier().getPath())));
		Dungeon.register();
		ClientCommandRegistrationCallback.EVENT.register((d, ctx) -> d.register(ClientCommands.literal("tabparty")
				.then(ClientCommands.argument("class", StringArgumentType.word()).then(ClientCommands.argument("ult", StringArgumentType.greedyString()).executes(x -> {
					show(party(StringArgumentType.getString(x, "class"), StringArgumentType.getString(x, "ult")));
					return 1;
				})))));
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || !hide);
		ClientCommandRegistrationCallback.EVENT.register((d, ctx) -> d.register(ClientCommands.literal("hidechat").executes(x -> {
			hide = !hide;
			return 1;
		})));
		ClientCommandRegistrationCallback.EVENT.register((d, ctx) -> d.register(ClientCommands.literal("tabline")
				.then(ClientCommands.argument("text", StringArgumentType.greedyString()).executes(x -> {
					Minecraft mc = Minecraft.getInstance();
					String t = StringArgumentType.getString(x, "text").replace("{me}", mc.getUser().getName()).replace('&', '§');
					for (var p : mc.getConnection().getListedOnlinePlayers()) p.setTabListDisplayName(Component.literal(t));
					return 1;
				}))));
	}

	/** Erste Spalte: je Spieler vier Zeilen wie auf Hypixel. */
	static List<String> party(String clazz, String ult) {
		String me = Minecraft.getInstance().getUser().getName(), own = clazz.equals("DEAD") ? "§cDEAD" : "§d" + clazz + " XLIX";
		List<String> lines = new ArrayList<>(List.of("         §b§lParty §f(3)"));
		for (String[] p : new String[][]{{"Anna", "§dMage XXIV", "Ready"}, {me, own, ult}, {"Ben", "§dTank XXX", "Ready"}})
			lines.addAll(List.of("§8[§e85§8] §b" + p[0] + " §f(" + p[1] + "§f)", " Ultimate: §a" + p[2], " Revive Stones: §c0", ""));
		return lines;
	}

	/** Einträge „!A-a“, „!A-b“ … mit 20 je Spalte wie auf Hypixel, absichtlich in falscher Reihenfolge eingetragen. */
	static void show(List<String> lines) {
		try {
			Field f = ClientPacketListener.class.getDeclaredField("listedPlayers");
			f.setAccessible(true);
			@SuppressWarnings("unchecked") Set<PlayerInfo> listed = (Set<PlayerInfo>) f.get(Minecraft.getInstance().getConnection());
			listed.clear();
			for (int i = lines.size() - 1; i >= 0; i--) {
				String name = "!" + (char) ('A' + i / 20) + "-" + (char) ('a' + i % 20);
				PlayerInfo info = new PlayerInfo(new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name), false);
				info.setTabListDisplayName(Component.literal(lines.get(i)));
				listed.add(info);
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
