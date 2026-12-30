package dev.dungeonprofit.mc;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.DungeonProfitClient;
import dev.dungeonprofit.config.ConfigManager;
import dev.dungeonprofit.core.Panel;
import dev.dungeonprofit.core.run.DungeonMap;
import dev.dungeonprofit.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Debug-Dump: Panel samt Hover der RTCA-Zeile, Chat mit Farbcodes, Sidebar, Tab-Liste, Dungeon-Karte, interner Stand und die letzten 12 Menüs.
 * Menüs werden beim Ansehen gemerkt, weil man bei offenem Menü keinen Befehl tippen kann.
 */
public final class DumpWriter {
	private static final int CHAT = 1200, MENUS = 12;
	private static final Deque<String> LINES = new ArrayDeque<>();
	private static final Map<String, String> SEEN = new LinkedHashMap<>();

	/** zuletzt gemerktes Menü und seine Items */
	private static AbstractContainerScreen<?> lastScreen;
	private static ItemStack[] lastItems = {};

	private DumpWriter() {
	}

	static void rememberChat(Component message) {
		if (Text.privateChat(Text.clean(message.getString()))) return;
		StringBuilder b = new StringBuilder(LocalTime.now().toString()).append("  ").append(Texts.legacy(message));
		for (String h : Texts.hovers(message)) b.append("\n      [hover] ").append(h.replace("\n", "\n              "));
		LINES.addLast(b.toString());
		while (LINES.size() > CHAT) LINES.removeFirst();
	}

	static void rememberMenu(AbstractContainerScreen<?> cs) {
		int own = Math.max(0, cs.getMenu().slots.size() - 36); // ohne eigenes Inventar
		if (unchanged(cs, own)) return;
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < own; i++) {
			ItemStack s = cs.getMenu().slots.get(i).getItem();
			String name = Texts.legacy(s.getHoverName());
			if (s.isEmpty() || Text.clean(name).isEmpty()) continue;
			b.append('[').append(i).append("] ").append(name).append("  x").append(s.getCount()).append("  id=").append(ItemData.skyblockId(ItemData.tag(s))).append('\n');
			for (String l : ItemData.coloredLore(s)) b.append("      ").append(l).append('\n');
		}
		if (b.isEmpty()) return;
		String title = Texts.legacy(cs.getTitle());
		SEEN.remove(title);
		SEEN.put(title, b.toString());
		if (SEEN.size() > MENUS) SEEN.remove(SEEN.keySet().iterator().next());
	}

	/** Der Server schickt für jede Änderung neue Items: sind es noch dieselben, steht der Text schon da. */
	private static boolean unchanged(AbstractContainerScreen<?> cs, int own) {
		boolean same = cs == lastScreen && own == lastItems.length;
		if (!same) lastItems = new ItemStack[own];
		lastScreen = cs;
		for (int i = 0; i < own; i++) {
			ItemStack s = cs.getMenu().slots.get(i).getItem();
			same &= s == lastItems[i];
			lastItems[i] = s;
		}
		return same;
	}

	/** @return Datei oder null */
	public static Path write(Minecraft mc) {
		var t = DungeonProfit.tracker();
		long now = DungeonProfit.now();
		StringBuilder b = new StringBuilder("DungeonProfit Dump ").append(LocalDateTime.now()).append("  version ").append(DungeonProfitClient.modVersion()).append('\n');
		b.append("\n== State ==\nfloor=").append(t.runs.floor()).append(" running=").append(t.runs.running()).append(" stopped=").append(t.runs.stopped())
				.append("\nmayor=").append(t.mayor(now)).append(" until=").append(java.time.Instant.ofEpochMilli(t.mayorUntil()))
				.append("\nbonus=").append(t.bonus(now)).append("\nrtca=").append(t.rtca(now)).append("\nprices=").append(DungeonProfit.PRICES.known()).append(' ').append(DungeonProfit.PRICES.lastError())
				.append(" BIN=").append(DungeonProfit.PRICES.binSourceUsed()).append('\n');
		b.append("\n== Panel ==\n");
		boolean downtime = DungeonProfit.config().perHourWithDowntime;
		for (var part : List.of(Panel.rows(t, DungeonProfit.shown(), downtime, now), Panel.tooltip("rtca", t, DungeonProfit.shown(), downtime, now)))
			for (Panel.Row row : part) b.append(row.label()).append("  ").append(row.value().stream().map(Panel.Seg::text).collect(Collectors.joining())).append('\n');
		b.append("\n== Settings ==\n").append(ConfigManager.GSON.toJson(DungeonProfit.config())).append('\n');
		b.append("\n== Session ==\n").append(ConfigManager.GSON.toJson(t.session)).append("\n\n== Classes ==\n").append(ConfigManager.GSON.toJson(t.classes))
				.append("\n\n== XP samples ==\n").append(ConfigManager.GSON.toJson(t.rates)).append('\n');
		byte[] map = MapReader.colors(mc);
		b.append("\n== Score ==\n").append(DungeonProfit.realTracker().score).append("\n\n== Map ==\n").append(map == null ? "none\n" : DungeonMap.text(map));
		b.append("\n== Sidebar ==\n");
		for (String l : SidebarReader.rawLines(mc)) b.append(l).append('\n');
		b.append("\n== Tab list ==\n");
		for (Component l : TabReader.lines(mc)) b.append(Texts.legacy(l)).append('\n');
		SEEN.forEach((title, body) -> b.append("\n== Menu: ").append(title).append(" ==\n").append(body));
		b.append("\n== Chat ==\n");
		for (String l : LINES) b.append(l).append('\n');
		try {
			Path dir = ConfigManager.dataDir().resolve("dumps");
			Files.createDirectories(dir);
			Path f = dir.resolve("dump-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".txt");
			Files.writeString(f, b, StandardCharsets.UTF_8);
			return f;
		} catch (Exception e) {
			DungeonProfit.LOG.warn("Dump failed", e);
			return null;
		}
	}
}
