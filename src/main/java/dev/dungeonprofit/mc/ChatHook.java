package dev.dungeonprofit.mc;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.DungeonProfitClient;
import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.text.Text;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.network.chat.Component;

/** Liest Systemzeilen in der frühen Phase mit: Odin, Devonian & Co. blenden End- und Truhenblock aus. Blendet selbst nie etwas aus. */
public final class ChatHook {
	private static boolean errorLogged;

	private ChatHook() {
	}

	public static void register() {
		var early = DungeonProfitClient.id("read_first");
		ClientReceiveMessageEvents.ALLOW_GAME.addPhaseOrdering(early, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
		ClientReceiveMessageEvents.ALLOW_GAME.register(early, (message, overlay) -> {
			if (!overlay) read(message);
			return true;
		});
	}

	private static void read(Component message) {
		try {
			DumpWriter.rememberChat(message);
			// mehrzeilige Nachrichten einzeln auswerten; immer für den echten Tracker, auch während /dgp sim
			for (String raw : Texts.legacy(message).split("\n", -1)) {
				String clean = Text.clean(raw);
				if (RunLines.start(clean)) Simulation.stop();
				DungeonProfit.realTracker().onChat(raw, clean, System.currentTimeMillis());
			}
		} catch (Exception e) {
			if (!errorLogged) {
				errorLogged = true;
				DungeonProfit.LOG.warn("Fehler im Chat-Hook (weitere werden nicht geloggt)", e);
			}
		}
	}
}
