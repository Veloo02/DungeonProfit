package dev.dungeonprofit.mc;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.DungeonProfitClient;
import dev.dungeonprofit.Messages;
import dev.dungeonprofit.config.SessionStore;
import dev.dungeonprofit.core.Spot;
import dev.dungeonprofit.core.Tracker;
import dev.dungeonprofit.core.chest.ChestOffer;
import dev.dungeonprofit.core.chest.ChestParser;
import dev.dungeonprofit.core.chest.Croesus;
import dev.dungeonprofit.core.rtca.ClassMenuParser;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.run.DungeonMap;
import dev.dungeonprofit.core.run.FloorMenu;
import dev.dungeonprofit.core.text.Fmt;
import dev.dungeonprofit.core.text.TabLines;
import dev.dungeonprofit.core.text.Text;
import dev.dungeonprofit.hud.Ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Liest Sidebar (Floor, Dungeon Hub) und offene Menüs. Nur lesen: keine Klicks, keine Pakete. */
public final class MenuReader {
	private static int tick, pose;
	/** frisch gelesene Run-Zahlen, noch nicht gemeldet: „1,291 (+2)“, wenn der Mod zwei Runs fehlten */
	private static final Map<String, String> COUNTED = new TreeMap<>(Comparator.reverseOrder());
	private static int unchanged;

	private MenuReader() {
	}

	/** Welcher Run bei Croesus geöffnet wird: Klicks dort nur beobachten, sie gehen unverändert ans Menü. */
	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> cs) || screen instanceof InventoryScreen) return;
			ScreenMouseEvents.beforeMouseClick(screen).register((s, e) -> DungeonProfitClient.guard("Croesus", () -> onClick(cs, e.x(), e.y())));
		});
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
			t.onSidebar(sidebar(mc), active(mc), now);
			PriceService.fast = t.area.here();
			if (tick % 40 == 0) readTab(mc, t, now);
		}
		healerAlert(mc, t, now);
		scoreAlert(mc, t, now);
		if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> cs) || cs instanceof InventoryScreen) {
			t.menu = List.of();
			reportRuns();
			return;
		}
		if (tick % 2 != 0) return;
		// einmal pro Sekunde reicht: der Text eines vollen Menüs ist groß
		if (tick % 20 == 0) DumpWriter.rememberMenu(cs);
		String title = Text.clean(cs.getTitle().getString());
		String chest = ChestParser.chestTitle(title);
		if (chest == null && !ChestParser.runMenu(title)) t.menu = List.of();
		if (chest != null) readChest(t, cs, chest, now);
		else if (ChestParser.croesusPage(title) > 0) {
			SessionStore.real(); // schon laden: beim Klick auf einen Run zählen auch die von gestern
			t.onCroesus(now);
		}
		else if (ChestParser.runMenu(title)) {
			t.onRunMenu(ChestParser.menuFloor(title), now);
			t.menu = preview(cs);
		}
		else if (title.equals(FloorMenu.TITLE)) readRuns(t, cs);
		else if (title.startsWith("Dungeoneering")) readClasses(t, cs, 29);
		else if (title.startsWith("Dungeon Classes")) readClasses(t, cs, 11);
		else if (title.startsWith("Ready Up")) readClasses(t, cs, 29);
	}

	/** Nur als Healer im Dungeon: fünfmal pro Sekunde das Leben der Mitspieler lesen, sonst reicht die Sidebar zweimal pro Sekunde. */
	private static void healerAlert(Minecraft mc, Tracker t, long now) {
		if (!DungeonProfit.config().healerAlert || !t.area.dungeon() || t.classes.played != DungeonClass.HEALER) return;
		if (tick % 4 == 0) t.alert.onSidebar(SidebarReader.rawLines(mc), now);
		// wie bei SkyHanni: Kategorie „UI“, volle Lautstärke (der Amboss selbst ist mit 0,5 aufgenommen)
		if (t.alert.strike(now)) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_LAND, 1f, 2f));
	}

	/** Nur solange die Räume laufen: fünfmal pro Sekunde Sidebar, Tab-Liste und Karte, denn von 295 bis 300 sind es oft nur vier Sekunden. */
	private static void scoreAlert(Minecraft mc, Tracker t, long now) {
		if (tick % 4 != 0 || !DungeonProfit.config().scoreAlert || t.runs.clearingSince() < 0) return;
		t.score.me = mc.getUser().getName();
		t.score.update(sidebar(mc), tab(mc), DungeonMap.read(MapReader.colors(mc)), t.mayor(now).bonusScore(), now);
	}

	private static List<String> sidebar(Minecraft mc) {
		return SidebarReader.rawLines(mc).stream().map(Text::clean).toList();
	}

	private static List<String> tab(Minecraft mc) {
		return TabReader.lines(mc).stream().map(c -> Text.clean(c.getString())).toList();
	}

	/** Tab-Liste: Profil, ungeöffnete Runs, Secrets/Crypts/Tode des Teams, Mitspieler, eigene Klasse („[393] Name (Mage XL)“) und Ult. */
	private static void readTab(Minecraft mc, Tracker t, long now) {
		String me = mc.getUser().getName(), mine = null;
		List<DungeonClass> listed = new ArrayList<>();
		for (String l : tab(mc)) {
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
		List<ChestOffer> out = new ArrayList<>();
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

	/** Mort › Catacombs Profile: wie oft jeder Floor geschafft ist. Die Items füllen sich nach und nach, gemeldet wird einmal. */
	private static void readRuns(Tracker t, AbstractContainerScreen<?> cs) {
		unchanged++;
		for (int i = 0; i < cs.getMenu().slots.size() - 36; i++) {
			ItemStack s = slot(cs, i);
			var f = s.isEmpty() ? null : FloorMenu.parse(s.getHoverName().getString(), ItemData.lore(s));
			if (f == null) continue;
			int more = f.runs() - t.records.completions.getOrDefault(f.floor(), f.runs());
			if (!t.onCompletions(f.floor(), f.runs())) continue;
			COUNTED.put(f.floor(), Fmt.grouped(f.runs()) + (more > 0 ? " (+" + more + ")" : ""));
			unchanged = 0;
		}
		if (unchanged >= 5) reportRuns();
	}

	private static void reportRuns() {
		if (COUNTED.isEmpty()) return;
		Messages.info("Run numbers read: " + COUNTED.entrySet().stream().map(e -> e.getKey() + " " + e.getValue()).collect(Collectors.joining(", ")) + ".");
		COUNTED.clear();
	}

	private static void onClick(AbstractContainerScreen<?> cs, double x, double y) {
		int page = ChestParser.croesusPage(Text.clean(cs.getTitle().getString()));
		if (page == 0) return;
		List<Slot> slots = cs.getMenu().slots;
		int own = slots.size() - 36, left = (cs.width - Spot.MENU) / 2, top = (cs.height - Spot.menuHeight(own / 9)) / 2, hit = -1;
		long now = System.currentTimeMillis();
		List<Croesus.Entry> entries = new ArrayList<>();
		for (int i = 0; i < own; i++) {
			Slot s = slots.get(i);
			if (Ui.inside(x - left, y - top, s.x - 1, s.y - 1, s.x + 17, s.y + 17)) hit = i;
			Croesus.Entry e = s.getItem().isEmpty() ? null : Croesus.parse(i, s.getItem().getHoverName().getString(), ItemData.lore(s.getItem()), now);
			if (e != null) entries.add(e);
		}
		DungeonProfit.realTracker().onCroesusClick(page, entries, hit);
	}

	private static void readClasses(Tracker t, AbstractContainerScreen<?> cs, int first) {
		for (int i = first; i < first + 5; i++) {
			ItemStack s = slot(cs, i);
			if (!s.isEmpty()) t.classes.read(ClassMenuParser.parse(s.getHoverName().getString(), ItemData.lore(s)));
		}
	}
}
