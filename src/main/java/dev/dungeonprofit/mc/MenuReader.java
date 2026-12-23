package dev.dungeonprofit.mc;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.core.Tracker;
import dev.dungeonprofit.core.chest.ChestOffer;
import dev.dungeonprofit.core.chest.ChestParser;
import dev.dungeonprofit.core.rtca.ClassMenuParser;
import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.text.TabLines;
import dev.dungeonprofit.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Liest Sidebar (Floor, Dungeon Hub) und offene Menüs. Nur lesen: keine Klicks, keine Pakete. */
public final class MenuReader {
	private static int tick;
	private static boolean dungeonArea, dungeonHub;

	private MenuReader() {
	}

	/** Dungeon oder Dungeon Hub? (für die Sichtbarkeit des Panels) */
	public static boolean dungeonArea() {
		return dungeonArea;
	}

	/** Im Dungeon Hub, nicht in einem Dungeon? */
	public static boolean dungeonHub() {
		return dungeonHub;
	}

	public static void tick(Minecraft mc, long now) {
		tick++;
		if (mc.player == null || mc.level == null) return;
		Tracker t = DungeonProfit.realTracker();
		if (tick % 10 == 0) {
			String floor = null, server = null;
			boolean hub = false;
			for (String raw : SidebarReader.rawLines(mc)) {
				String l = Text.clean(raw);
				if (floor == null) floor = RunLines.floor(l);
				if (server == null) server = RunLines.server(l);
				hub |= l.contains("Dungeon Hub") || l.contains("Catacombs Entrance") || l.contains("Forgotten Skull");
			}
			dungeonArea = floor != null || hub;
			dungeonHub = floor == null && hub;
			t.runs.onFloor(floor, server, now);
			PriceService.fast = dungeonArea;
			if (tick % 40 == 0) readTab(mc, t);
		}
		if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> cs) || cs instanceof InventoryScreen) {
			t.menu = List.of();
			return;
		}
		if (tick % 2 != 0) return;
		// einmal pro Sekunde reicht: der Text eines vollen Menüs ist groß
		if (tick % 20 == 0) DumpWriter.rememberMenu(cs);
		String title = Text.clean(cs.getTitle().getString());
		String chest = ChestParser.chestTitle(title);
		if (chest == null && !ChestParser.runMenu(title)) t.menu = List.of();
		if (chest != null) readChest(t, cs, chest, now);
		else if (ChestParser.croesus(title)) t.onCroesus(now);
		else if (ChestParser.runMenu(title)) {
			t.onRunMenu(ChestParser.menuFloor(title), now);
			t.menu = preview(cs);
		}
		else if (title.startsWith("Dungeoneering")) readClasses(t, cs, 29);
		else if (title.startsWith("Dungeon Classes")) readClasses(t, cs, 11);
		else if (title.startsWith("Ready Up")) readClasses(t, cs, 29);
	}

	/** Tab-Liste: Profil, ungeöffnete Runs, Secrets/Crypts/Tode des Teams, Mitspieler, eigene Klasse („[393] Name (Mage XL)“). */
	private static void readTab(Minecraft mc, Tracker t) {
		if (mc.getConnection() == null) return;
		String me = mc.getUser().getName();
		for (var p : mc.getConnection().getListedOnlinePlayers()) {
			var name = p.getTabListDisplayName();
			if (name == null) continue;
			String l = Text.clean(name.getString());
			String profile = TabLines.profile(l);
			if (profile != null) DungeonProfit.onProfile(profile);
			int n = TabLines.unclaimed(l);
			if (n >= 0) t.unclaimed = n;
			var team = TabLines.team(l);
			if (team != null) t.runs.onTab(team);
			var player = TabLines.player(l);
			if (player != null && !player.name().equals(me)) t.runs.onMate(player);
			t.classes.readRounded(TabLines.classProgress(l));
			var own = TabLines.ownClass(l, me);
			if (own != null) t.classes.read(own);
		}
	}

	private static ItemStack slot(AbstractContainerScreen<?> cs, int i) {
		List<Slot> slots = cs.getMenu().slots;
		return i < slots.size() ? slots.get(i).getItem() : ItemStack.EMPTY;
	}

	/** Croesus-Run: je Truhe ein Kopf in der zweiten Reihe, Name „Bedrock“, Inhalt und Kosten in der Lore. */
	private static List<ChestOffer> preview(AbstractContainerScreen<?> cs) {
		List<ChestOffer> out = new java.util.ArrayList<>();
		for (int i = 9; i < 18; i++) {
			ItemStack s = slot(cs, i);
			String type = s.isEmpty() ? null : ChestParser.chestTitle(Text.clean(s.getHoverName().getString()));
			ChestOffer o = type == null ? null : ChestParser.parse(type, ItemData.coloredLore(s));
			if (o != null) out.add(o);
		}
		return out;
	}

	/** Slot 31 „Open Reward Chest“ (Inhalt + Kosten), Slot 50 „Reroll Chest“. */
	private static void readChest(Tracker t, AbstractContainerScreen<?> cs, String type, long now) {
		ItemStack open = slot(cs, 31), reroll = slot(cs, 50);
		if (open.isEmpty()) return;
		ChestOffer offer = ChestParser.parse(type, ItemData.coloredLore(open));
		if (offer == null) return;
		t.menu = List.of(offer);
		Boolean rerolled = null;
		if (Text.clean(reroll.getHoverName().getString()).equals("Reroll Chest"))
			rerolled = ItemData.lore(reroll).stream().anyMatch(l -> Text.clean(l).equals("You already rerolled a chest!"));
		t.onChestMenu(offer, rerolled, now);
	}

	private static void readClasses(Tracker t, AbstractContainerScreen<?> cs, int first) {
		for (int i = first; i < first + 5; i++) {
			ItemStack s = slot(cs, i);
			if (!s.isEmpty()) t.classes.read(ClassMenuParser.parse(s.getHoverName().getString(), ItemData.lore(s)));
		}
	}
}
