package dev.dungeonprofit;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dungeonprofit.command.DungeonProfitCommand;
import dev.dungeonprofit.config.ConfigManager;
import dev.dungeonprofit.gui.SettingsScreen;
import dev.dungeonprofit.gui.StatsScreen;
import dev.dungeonprofit.hud.AlertHud;
import dev.dungeonprofit.hud.ChestPanel;
import dev.dungeonprofit.hud.InventoryPanel;
import dev.dungeonprofit.hud.PanelHud;
import dev.dungeonprofit.mc.ChatHook;
import dev.dungeonprofit.mc.Keys;
import dev.dungeonprofit.mc.MenuReader;
import dev.dungeonprofit.mc.Simulation;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

import java.util.HashSet;
import java.util.Set;

/** Einstiegspunkt: Events, HUD, Tasten (Standard: keine) und Befehle registrieren. */
public class DungeonProfitClient implements ClientModInitializer {
	private static final Set<String> GUARD_LOGGED = new HashSet<>();
	private static Screen pending;
	private static KeyMapping menuKey, statsKey;
	private static boolean connected;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(DungeonProfit.MOD_ID, path);
	}

	/** Im nächsten Tick öffnen (sonst schließt der Chat den Bildschirm sofort wieder). */
	public static void open(Screen s) {
		pending = s;
	}

	@Override
	public void onInitializeClient() {
		DungeonProfit.init();
		var category = KeyMapping.Category.register(id("main"));
		menuKey = key("menu", category);
		statsKey = key("stats", category);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"), PanelHud::render);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("healer_alert"), AlertHud::render);
		ChatHook.register();
		InventoryPanel.register();
		ChestPanel.register();
		MenuReader.register();
		ClientTickEvents.END_CLIENT_TICK.register(DungeonProfitClient::onTick);
		ClientCommandRegistrationCallback.EVENT.register((d, ctx) -> DungeonProfitCommand.register(d));
		ClientPlayConnectionEvents.JOIN.register((h, s, c) -> c.execute(() -> {
			connected = true;
			guard("Join", () -> DungeonProfit.realTracker().onWorldChange(System.currentTimeMillis()));
		}));
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> c.execute(() -> {
			connected = false;
			Simulation.stop();
			guard("Save", DungeonProfit::saveAll);
		}));
		ClientLifecycleEvents.CLIENT_STOPPING.register(c -> {
			DungeonProfit.saveAll();
			ConfigManager.flush();
		});
		DungeonProfit.LOG.info("DungeonProfit geladen ({})", modVersion());
	}

	private static KeyMapping key(String name, KeyMapping.Category category) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.dungeonprofit." + name, Keys.keyboard(), InputConstants.UNKNOWN.getValue(), category));
	}

	private static void onTick(Minecraft mc) {
		if (pending != null) {
			Screen s = pending;
			pending = null;
			mc.gui.setScreen(s);
		}
		while (menuKey.consumeClick()) open(new SettingsScreen());
		while (statsKey.consumeClick()) open(new StatsScreen(-1));
		guard("Simulation", Simulation::tick);
		if (!connected) return; // Hauptmenü: Uhr steht
		long now = System.currentTimeMillis();
		var t = DungeonProfit.realTracker();
		guard("Mayor", () -> {
			var m = DungeonProfit.MAYOR.poll(now);
			if (m != null) t.setMayor(m, DungeonProfit.MAYOR.until());
		});
		guard("Reader", () -> MenuReader.tick(mc, now));
		guard("Tracker", () -> t.tick(now));
		guard("Save", DungeonProfit::maybeSave);
	}

	/** Ein fehlerhafter Teil darf das Spiel nie abstürzen lassen. */
	public static void guard(String part, Runnable r) {
		try {
			r.run();
		} catch (Exception e) {
			if (GUARD_LOGGED.add(part)) DungeonProfit.LOG.warn("Fehler in {} (weitere werden nicht geloggt)", part, e);
		}
	}

	public static String modVersion() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(DungeonProfit.MOD_ID)
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}
}
