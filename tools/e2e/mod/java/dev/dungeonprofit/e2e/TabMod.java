package dev.dungeonprofit.e2e;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Nur für den Nachbau, nie ausliefern. „/tabline <Text>“ setzt den eigenen Tab-Eintrag, {me} = eigener Name.
 * „/hidechat“ blendet alle Systemzeilen aus, so wie Odin (Extra Stats) und Devonian (Chest Rewards) es tun.
 */
public class TabMod implements ClientModInitializer {
	private static boolean hide;

	@Override
	public void onInitializeClient() {
		Perf.register();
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
}
