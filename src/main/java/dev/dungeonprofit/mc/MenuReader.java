package dev.dungeonprofit.mc;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.core.Tracker;
import dev.dungeonprofit.core.chest.ChestOffer;
import dev.dungeonprofit.core.chest.ChestParser;
import dev.dungeonprofit.core.rtca.ClassMenuParser;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.text.TabLines;
import dev.dungeonprofit.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;

/** Liest Sidebar (Floor, Dungeon Hub) und offene Menüs. Nur lesen: keine Klicks, keine Pakete. */
public final class MenuReader {
	private static int tick, pose;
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

	/** Seit dem letzten Mal bewegt, umgesehen oder ein Menü geöffnet? */
	private static boolean active(Minecraft mc) {
		var p = mc.player;
		int before = pose;
		pose = Objects.hash(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot(), mc.gui.screen());
		return pose != before;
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
			t.onArea(dungeonArea, active(mc), now);
			PriceService.fast = dungeonArea;
			if (tick % 40 == 0) readTab(mc, t, now);
		}
		healerAlert(mc, t, now);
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

	/** Nur als Healer im Dungeon: fünfmal pro Sekunde das Leben der Mitspieler lesen, sonst reicht die Sidebar zweimal pro Sekunde. */
	private static void healerAlert(Minecraft mc, Tracker t, long now) {
		if (!DungeonProfit.config().healerAlert || !dungeonArea || dungeonHub || t.classes.played != DungeonClass.HEALER) return;
		if (tick % 4 == 0) t.alert.onSidebar(SidebarReader.rawLines(mc), now);
		// wie bei SkyHanni: Kategorie „UI“, volle Lautstärke (der Amboss selbst ist mit 0,5 aufgenommen)
		if (t.alert.strike(now)) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_LAND, 1f, 2f));
	}

	/** Tab-Liste: Profil, ungeöffnete Runs, Secrets/Crypts/Tode des Teams, Mitspieler, eigene Klasse („[393] Name (Mage XL)“) und Ult. */
	private static void readTab(Minecraft mc, Tracker t, long now) {
		String me = mc.getUser().getName(), mine = null;
		List<DungeonClass> listed = new java.util.ArrayList<>();
		for (Component line : TabReader.lines(mc)) {
			String l = Text.clean(line.getString());
			if (mine != null) t.alert.onTab(l, mine.equals("DEAD"), now);
			mine = TabLines.state(l, me);
			String profile = TabLines.profile(l);
			if (profile != null) DungeonProfit.onProfile(profile);
			int n = TabLines.unclaimed(l);
			if (n >= 0) t.unclaimed = n;
			var team = TabLines.team(l);
			if (team != null) t.runs.onTab(team);
			var player = TabLines.player(l);
			if (player != null && !player.name().equals(me)) t.runs.onMate(player);
			var progress = TabLines.classProgress(l);
			if (progress != null) {
				t.classes.readRounded(progress);
				listed.add(progress.clazz());
			}
			var own = TabLines.ownClass(l, me);
			if (own != null) t.onOwnClass(own);
		}
		// im Hub steht nur die gewählte Klasse
		if (listed.size() == 1) t.classes.played = listed.getFirst();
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
