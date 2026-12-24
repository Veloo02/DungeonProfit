package dev.dungeonprofit.e2e;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.gui.StatsScreen;
import dev.dungeonprofit.hud.PanelHud;
import dev.dungeonprofit.mc.MenuReader;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;

import java.lang.management.ManagementFactory;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** „/perf“ an/aus: misst einmal ohne Menü und in jedem Menü und Reiter, was die Mod je Bild und je Tick kostet. Ergebnis im Log: „PERF …“. */
final class Perf {
	private static final com.sun.management.ThreadMXBean MX = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
	private static boolean on, busy;
	private static String last;
	private static final Set<String> seen = new HashSet<>();
	private static int wait;

	private Perf() {
	}

	static void register() {
		ClientCommandRegistrationCallback.EVENT.register((d, ctx) -> d.register(ClientCommands.literal("perf").executes(x -> {
			on = !on;
			last = null;
			seen.clear();
			return 1;
		})));
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("dungeonprofit_e2e", "perf"), (g, delta) -> {
			if (Minecraft.getInstance().gui.screen() == null) frame(null, 0, 0);
		});
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> frame(s, mx, my)));
	}

	private static void frame(Screen s, int mx, int my) {
		String name = s == null ? "ohne Menü" : s instanceof StatsScreen ? "Statistik " + tab() : s instanceof AbstractContainerScreen<?> ? s.getTitle().getString() : null;
		if (!on || busy || name == null || seen.contains(name)) return;
		if (!name.equals(last)) {
			last = name;
			wait = 15;
		}
		if (--wait >= 0) return;
		busy = true;
		seen.add(name);
		Minecraft mc = Minecraft.getInstance();
		// eigene Zeichenliste, die niemand anzeigt
		GuiRenderState state = new GuiRenderState();
		GuiGraphicsExtractor g = new GuiGraphicsExtractor(mc, state, mx, my);
		if (s == null) measure("Bild " + name, () -> PanelHud.draw(g, mc.font, DungeonProfit.config()), state);
		else if (s instanceof StatsScreen) measure("Bild " + name, () -> s.extractRenderState(g, mx, my, 0), state);
		else measure("Bild " + name, () -> ScreenEvents.afterExtract(s).invoker().afterExtract(s, g, mx, my, 0), state);
		if (!(s instanceof StatsScreen)) measure("Tick " + name, () -> MenuReader.tick(mc, System.currentTimeMillis()), state);
		DungeonProfit.LOG.info("PERF fertig: " + name);
		busy = false;
	}

	private static String tab() {
		try {
			Field f = StatsScreen.class.getDeclaredField("tab");
			f.setAccessible(true);
			return StatsScreen.TABS.get(f.getInt(null));
		} catch (ReflectiveOperationException e) {
			return "?";
		}
	}

	/** Eine Sekunde warmlaufen, dann der beste von fünf Durchgängen */
	private static void measure(String name, Runnable r, GuiRenderState state) {
		int n = 0;
		for (long end = System.nanoTime() + 1_000_000_000L; System.nanoTime() < end; n++) {
			state.reset();
			r.run();
		}
		n = Math.max(1, n / 5);
		double best = Double.MAX_VALUE;
		long bytes = 0;
		for (int k = 0; k < 5; k++) {
			long mem = MX.getCurrentThreadAllocatedBytes(), t = System.nanoTime();
			for (int i = 0; i < n; i++) {
				state.reset();
				r.run();
			}
			best = Math.min(best, (System.nanoTime() - t) / 1e3 / n);
			bytes = (MX.getCurrentThreadAllocatedBytes() - mem) / n;
		}
		DungeonProfit.LOG.info(String.format(Locale.ROOT, "PERF %-44s %9.2f µs %8.1f KB", name, best, bytes / 1024.0));
	}
}
