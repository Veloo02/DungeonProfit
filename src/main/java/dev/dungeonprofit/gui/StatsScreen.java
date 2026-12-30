package dev.dungeonprofit.gui;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.Messages;
import dev.dungeonprofit.config.SessionStore;
import dev.dungeonprofit.core.Panel;
import dev.dungeonprofit.core.Tracker;
import dev.dungeonprofit.core.log.ChestEntry;
import dev.dungeonprofit.core.log.Report;
import dev.dungeonprofit.core.log.RngItem;
import dev.dungeonprofit.core.log.RunEntry;
import dev.dungeonprofit.core.log.Wall;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.run.Splits;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.core.text.Fmt;
import dev.dungeonprofit.hud.Theme;
import dev.dungeonprofit.hud.Ui;
import dev.dungeonprofit.mc.Keys;
import dev.dungeonprofit.mc.Simulation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Statistik-Fenster mit den Reitern Loot, Runs, Sessions, Drops und Players. Zeigt nur an ({@link Report}, {@link Wall}); Klicks treffen nur eigene Flächen. */
public class StatsScreen extends Screen {
	public static final List<String> TABS = List.of("Loot", "Runs", "Sessions", "Drops", "Players");
	public static final int DROPS = 3;
	private static final int LOOT = 0, RUNS = 1, SESSIONS = 2, PLAYERS = 4;
	private static final String[] RANGES = {"This session", "Today", "7 days", "30 days", "All time"};
	private static final int PAD = 6, ROW = 12, GAP = 6, LAST_RUNS = 30;
	/** Drop-Wand: Breite der Karte links, Höhe eines Kästchens und eines Eintrags der Liste */
	private static final int CARD = 216, PICK = 28, DROP = 24;
	/** rechter Rand der Kismet-Spalte, links neben „+233.4M ?“ */
	private static final int KISMET = 60;
	private static final long DAY = 24 * 60 * 60_000L;
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.ENGLISH).withZone(ZoneId.systemDefault());

	private record Hit(int x1, int y1, int x2, int y2, Runnable left, Runnable right) {
	}

	/** Eine Zeile links/rechts mit Farben (Tooltip, Details). {@code left} leer = Trennlinie */
	private record Line(String left, int lc, String right, int rc) {
	}

	/** @param tip Zeilen beim Drüberfahren */
	private record Card(String label, String value, int color, List<Line> tip) {
		private Card(String label, String value, int color) {
			this(label, value, color, List.of());
		}
	}

	private interface Row {
		void draw(int i, int x1, int y, int x2, boolean hover);
	}

	// bleibt beim nächsten Öffnen erhalten
	private static int tab = LOOT, range, listRange = RANGES.length - 1;
	private static String floor;
	/** angeklickte alte Session, null = laufende */
	private static Stats picked;
	/** angeklickter Mitspieler, null = der häufigste */
	private static String mate;
	/** Reiter „Drops“: nur diese Drops, leer = alle */
	private static final Set<String> ONLY = new HashSet<>();

	private final List<Hit> hits = new ArrayList<>();
	private final List<Line> tip = new ArrayList<>();
	private final int[] scroll = new int[2];
	private int split, mx, my, lw, lh;
	private float scale = 1;
	private Report report, list;
	private Wall wall;
	/** ausgewählte Drops, neuester Run zuerst */
	private List<Wall.Entry> found = List.of();
	/** je Session der Liste ein eigener Report */
	private List<Report> each = List.of();
	private List<Line> details = List.of(), hours = List.of(), costs = List.of(), kinds = List.of(), byFloor = List.of(), byClass = List.of();
	private List<Report.Drop> drops = List.of();
	private List<Report.Split> splits = List.of();
	private List<Report.Group> mates = List.of();
	private List<String> floors = List.of();
	private long builtAt;
	private int builtSize;
	/** bis dahin löscht ein zweiter Klick die gezeigte Session */
	private long deleteUntil;
	private boolean broken;
	private GuiGraphicsExtractor g;

	/** @param tab Reiter oder -1 = zuletzt offener */
	public StatsScreen(int tab) {
		super(Component.literal("DungeonProfit statistics"));
		if (tab >= 0) StatsScreen.tab = tab;
		picked = null;
	}

	@Override
	protected void init() {
		// ganzzahlige Vergrößerung wählen, bei der alles hineinpasst: Schrift bleibt scharf
		var win = minecraft.getWindow();
		int gui = Math.max(1, (int) Math.round(win.getGuiScale())), s = gui;
		while (s > 1 && (width * gui / s < 540 || height * gui / s < 300)) s--;
		scale = s / (float) gui;
		lw = (int) (width / scale);
		lh = (int) (height / scale);
		builtAt = 0;
	}

	private void change(Runnable r) {
		r.run();
		scroll[0] = scroll[1] = 0;
		builtAt = 0;
	}

	/** Nach jeder Auswahl und jedem Run oder Kauf neu, sonst einmal pro Sekunde; bei Tausenden Runs nur einmal pro Minute. */
	private void build(long now) {
		Stats current = DungeonProfit.tracker().session;
		List<Stats> old = SessionStore.list();
		int size = current.runLog.size() + current.chestLog.size() + 1_000 * old.size();
		boolean big = report != null && report.runs.size() + (list == null ? 0 : list.runs.size()) > 2_000;
		if (size == builtSize && now - builtAt < (big ? 60_000 : 1000)) return;
		builtAt = now;
		builtSize = size;
		List<Stats> all = new ArrayList<>(old);
		all.addFirst(current);
		if (picked != null && !old.contains(picked)) picked = null;
		floors = Report.floors(all);
		if (floor != null && !floors.contains(floor)) floor = null;
		// nur rechnen, was der offene Reiter zeigt
		if (tab == SESSIONS) {
			long since = since(listRange, now);
			list = new Report(all, floor, since);
			each = list.sessions.stream().map(s -> new Report(List.of(s), floor, since)).toList();
			details = details(picked != null ? picked : current);
			return;
		}
		if (tab == DROPS) {
			Tracker t = DungeonProfit.tracker();
			wall = new Wall(all, t.records, t.profile, floor, since(listRange, now));
			ONLY.removeIf(n -> wall.counts.stream().noneMatch(c -> c.item().name().equals(n))); // anderer Floor
			found = wall.entries.stream().filter(e -> ONLY.isEmpty() || ONLY.contains(e.item().name())).toList();
			return;
		}
		report = new Report(range == 0 ? List.of(picked != null ? picked : current) : all, floor, since(range, now));
		drops = tab == LOOT ? report.drops() : List.of();
		splits = tab == RUNS ? report.splits(report.splitFloor()) : List.of();
		mates = tab == PLAYERS ? report.mates() : List.of();
		hours = hours(report);
		costs = costs(report);
		kinds = new ArrayList<>();
		for (Report.Kind k : report.kinds()) kinds.add(new Line(k.name() + " (" + k.count() + ")", chestColor(k.name()), signed(k.profit() / k.count()), money(k.profit())));
		if (report.kismets > 0) add(kinds, "Kismet Feather (" + report.kismets + ")", "-" + coins(report.kismetCoins / report.kismets), Theme.BAD);
		byFloor = groups(report.byFloor());
		byClass = groups(report.byClass());
	}

	private static List<Line> groups(List<Report.Group> l) {
		return l.stream().map(x -> new Line(x.name(), Theme.TEXT_2, x.runs().size() + (x.runs().size() == 1 ? " run, " : " runs, ") + Panel.clock(x.average()) + ", S+ " + percent(x.sPlusRate()), Theme.TEXT)).toList();
	}

	private static List<Line> hours(Report r) {
		List<Line> out = new ArrayList<>();
		add(out, "Runs only", signed(r.perHour(false)), Theme.TEXT);
		if (r.totalMs > r.playedMs) add(out, "With downtime", signed(r.perHour(true)), Theme.TEXT);
		return out;
	}

	private static List<Line> costs(Report r) {
		List<Line> out = new ArrayList<>();
		if (r.opened > 0) add(out, "Chests (" + r.opened + ")", "-" + coins(r.chestCoins), Theme.BAD);
		if (r.keys > 0) add(out, "Dungeon Chest Keys (" + r.keys + ")", "-" + coins(r.keyCoins), Theme.BAD);
		if (r.kismets > 0) add(out, "Kismet Feathers (" + r.kismets + ")", "-" + coins(r.kismetCoins), Theme.BAD);
		return out;
	}

	private static long since(int range, long now) {
		return switch (range) {
			case 1 -> LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
			case 2 -> now - 7 * DAY;
			case 3 -> now - 30 * DAY;
			default -> 0;
		};
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, 0x60000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		if (broken) return;
		try {
			draw(graphics, mouseX, mouseY);
		} catch (Exception e) {
			// ein Fehler beim Zeichnen würde sonst das Spiel beenden
			DungeonProfit.LOG.warn("Fehler im Statistik-Fenster, es wird geschlossen", e);
			broken = true;
		}
	}

	@Override
	public void tick() {
		if (!broken) return;
		onClose();
		Messages.info("Statistics closed after an error, see the log.");
	}

	private void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		g = graphics;
		mx = (int) (mouseX / scale);
		my = (int) (mouseY / scale);
		long now = DungeonProfit.now();
		build(now);
		hits.clear();
		tip.clear();
		int w = Math.min(600, lw - 16), h = Math.min(332, lh - 16), x = (lw - w) / 2, y = (lh - h) / 2;
		g.pose().pushMatrix();
		g.pose().scale(scale, scale);
		Ui.box(g, x, y, x + w, y + h, Theme.BG_BASE, Theme.LINE_STRONG);
		header(x + PAD + 2, y, x + w - PAD);
		g.fill(x + 1, y + 22, x + w - 1, y + 23, Theme.LINE);
		int left = x + PAD, right = x + w - PAD, top = y + 23 + GAP + 28 + GAP, bottom = y + h - PAD, colW = (right - left - GAP) / 2;
		split = tab == DROPS ? 0 : left + colW + GAP / 2; // dort scrollt nur die Liste
		int x2 = left + colW + GAP;
		switch (tab) {
			case LOOT -> loot(left, x2, y + 23 + GAP, top, bottom, colW, now);
			case RUNS -> runs(left, x2, y + 23 + GAP, top, bottom, colW, now);
			case SESSIONS -> sessions(left, x2, y + 23 + GAP, top, bottom, colW, now);
			case DROPS -> drops(left, right, y + 23 + GAP, bottom);
			default -> players(left, x2, y + 23 + GAP, top, bottom, colW, now);
		}
		if (!tip.isEmpty()) tooltip();
		g.pose().popMatrix();
	}

	private void header(int x, int y, int right) {
		g.text(font, "DungeonProfit", x, y + 7, Theme.TEXT, true);
		x += font.width("DungeonProfit") + 14;
		for (int i = 0; i < TABS.size(); i++) {
			int w = font.width(TABS.get(i)), t = i;
			boolean hover = Ui.inside(mx, my, x - 5, y + 1, x + w + 5, y + 22);
			g.text(font, TABS.get(i), x, y + 7, i == tab ? Theme.TEXT : hover ? Theme.TEXT_2 : Theme.TEXT_3, true);
			if (i == tab) g.fill(x - 1, y + 21, x + w + 1, y + 23, Theme.ACCENT);
			hits.add(new Hit(x - 5, y + 1, x + w + 5, y + 22, () -> change(() -> tab = t), null));
			x += w + 14;
		}
		if (Simulation.active()) g.text(font, "sample data", x, y + 7, Theme.WARN, true);
		String shown = lists() ? RANGES[listRange] : range == 0 && picked != null ? date(picked) : RANGES[range];
		right = chip(right, y + 4, "Show", shown, () -> step(1), () -> step(-1));
		chip(right - 4, y + 4, "Floor", floor == null ? "all" : floor, () -> nextFloor(1), () -> nextFloor(-1));
	}

	/** Diese Reiter gehen über alle Sessions und haben ihren eigenen Zeitraum: „This session“ wäre dort meist nur eine Zeile. */
	private static boolean lists() {
		return tab == SESSIONS || tab == DROPS;
	}

	private void step(int d) {
		int n = RANGES.length;
		if (lists()) listRange = 1 + Math.floorMod(listRange - 1 + d, n - 1);
		else if (picked != null && range == 0) picked = null;
		else range = Math.floorMod(range + d, n);
	}

	private void nextFloor(int d) {
		int i = Math.floorMod(floors.indexOf(floor) + 1 + d, floors.size() + 1);
		floor = i == 0 ? null : floors.get(i - 1);
	}

	/** Auswahlfeld, endet bei {@code right}: Klick = weiter, Rechtsklick = zurück. @return linke Kante */
	private int chip(int right, int y, String label, String value, Runnable next, Runnable back) {
		int lx = font.width(label) + 5, x = right - lx - font.width(value) - 10;
		boolean hover = Ui.inside(mx, my, x, y, right, y + 15);
		Ui.box(g, x, y, right, y + 15, hover ? Theme.BG_HOVER : Theme.BG_RAISED, hover ? Theme.LINE_STRONG : Theme.LINE);
		g.text(font, label, x + 5, y + 4, Theme.TEXT_3, true);
		g.text(font, value, x + 5 + lx, y + 4, Theme.TEXT, true);
		hits.add(new Hit(x, y, right, y + 15, () -> change(next), () -> change(back)));
		return x;
	}

	private void cards(int x, int y, int right, Card... cards) {
		int n = cards.length, w = (right - x - (n - 1) * GAP) / n;
		for (int i = 0; i < n; i++) {
			int cx = x + i * (w + GAP), end = i == n - 1 ? right : cx + w;
			Ui.box(g, cx, y, end, y + 28, Theme.BG_RAISED, Theme.LINE);
			g.text(font, Ui.cut(font, cards[i].label(), w - 2 * PAD), cx + PAD, y + 5, Theme.TEXT_3, true);
			g.text(font, Ui.cut(font, cards[i].value(), w - 2 * PAD), cx + PAD, y + 16, cards[i].color(), true);
			if (cards[i].tip().isEmpty()) continue;
			boolean hover = Ui.inside(mx, my, cx, y, end, y + 28);
			g.text(font, "…", end - PAD - font.width("…"), y + 5, hover ? Theme.TEXT_2 : Theme.TEXT_3, true);
			if (hover) tip.addAll(cards[i].tip());
		}
	}

	private int box(int x, int y, int w, int bottom, String title, String note) {
		Ui.box(g, x, y, x + w, bottom, Theme.BG_RAISED, Theme.LINE);
		g.text(font, title, x + PAD, y + 5, Theme.TEXT_3, true);
		Ui.right(g, font, note, x + w - PAD, y + 5, Theme.TEXT_3);
		g.fill(x + PAD, y + 16, x + w - PAD, y + 17, Theme.LINE);
		return y + 19;
	}

	private void rows(int col, int x, int y, int w, int bottom, String title, String note, int n, String empty, Row row) {
		rows(col, x, y, w, bottom, title, note, n, ROW, empty, row);
	}

	/** Kasten mit Überschrift und scrollbaren Zeilen. @param col 0 = linke, 1 = rechte Spalte (eigener Scrollstand), @param rh Zeilenhöhe */
	private void rows(int col, int x, int y, int w, int bottom, String title, String note, int n, int rh, String empty, Row row) {
		int top = box(x, y, w, bottom, title, note), view = bottom - 3 - top;
		if (n == 0) g.text(font, Ui.cut(font, empty, w - 2 * PAD), x + PAD, top + 2, Theme.TEXT_3, true);
		int max = Math.max(0, n * rh - view), pos = scroll[col] = Math.clamp(scroll[col], 0, max), end = x + w - PAD - (max > 0 ? 3 : 0);
		g.enableScissor(x + 1, top, x + w - 1, top + view);
		for (int i = pos / rh; i < n && top + i * rh - pos < top + view; i++) {
			int ry = top + i * rh - pos;
			boolean hover = my >= top && my < top + view && Ui.inside(mx, my, x + 1, ry, x + w - 1, ry + rh);
			if (hover) g.fill(x + 1, ry, x + w - 1, ry + rh, Theme.BG_HOVER);
			row.draw(i, x + PAD, ry + 2, end, hover);
		}
		g.disableScissor();
		scrollbar(x + w, top, view, n * rh, pos, Theme.LINE_STRONG);
	}

	private void scrollbar(int right, int top, int view, int total, int pos, int color) {
		if (total <= view) return;
		int bar = Math.max(10, view * view / total), by = top + (view - bar) * pos / (total - view);
		g.fill(right - 4, by, right - 2, by + bar, color);
	}

	private static int money(double v) {
		return v < 0 ? Theme.BAD : v > 0 ? Theme.GOOD : Theme.TEXT;
	}

	private static String coins(double v) {
		return Double.isNaN(v) ? "–" : Fmt.shortNumber(v);
	}

	private static String signed(double v) {
		return Double.isNaN(v) ? "–" : Fmt.signed(v);
	}

	private static String text(String s) {
		return s == null ? "?" : s;
	}

	/** „Enchanted Book (Soul Eater I)“ → „Soul Eater I“ */
	private static String shortName(String s) {
		return s.startsWith("Enchanted Book (") && s.endsWith(")") ? s.substring(16, s.length() - 1) : s;
	}

	private static int color(int c) {
		return c != 0 ? c : Theme.TEXT;
	}

	private static int chestColor(String type) {
		return switch (text(type)) {
			case "Wood" -> Theme.TEXT_2;
			case "Gold" -> 0xFFFFAA00;
			case "Diamond" -> 0xFF55FFFF;
			case "Emerald" -> 0xFF55FF55;
			case "Obsidian" -> 0xFFC94DC9;
			default -> Theme.TEXT;
		};
	}

	// ---------------------------------------------------------------- Loot

	private void loot(int x1, int x2, int y, int top, int bottom, int w, long now) {
		Report r = report;
		double hour = r.perHour(withDowntime());
		cards(x1, y, x2 + w, new Card("Profit", signed(r.profit()), money(r.profit())), new Card("Profit / h", signed(hour), Double.isNaN(hour) ? Theme.TEXT : money(hour), hours),
				new Card("Loot", coins(r.loot), Theme.TEXT), new Card("Costs", coins(r.cost()), Theme.TEXT, costs), new Card("Per chest", signed(r.perChest()), Theme.TEXT, kinds));
		rows(0, x1, top, w, bottom, "DROPS", Integer.toString(drops.size()), drops.size(), "Nothing here yet. Open a reward chest.", (i, x, ry, end, hover) -> {
			Report.Drop d = drops.get(i);
			// Balken hinter der Zeile: Anteil am ganzen Loot
			if (r.loot > 0) g.fill(x, ry - 2, x + (int) Math.round((end - x) * d.coins() / r.loot), ry + ROW - 3, 0x16FFFFFF);
			String value = d.priced() ? coins(d.coins()) : "no price", amount = d.amount() > 1 ? "×" + Fmt.grouped(d.amount()) : "";
			int vx = Math.min(end - 44, end - 8 - font.width(value)) - font.width(amount);
			g.fill(x, ry - 1, x + 2, ry + 8, color(d.color()));
			g.text(font, Ui.cut(font, shortName(d.name()), vx - x - 10), x + 6, ry, color(d.color()), true);
			g.text(font, amount, vx, ry, Theme.TEXT_3, true);
			Ui.right(g, font, value, end - 2, ry, d.priced() ? Theme.TEXT : Theme.TEXT_3);
			if (hover && d.priced() && d.amount() > 1) tip.add(new Line("Each", Theme.TEXT_2, coins(d.coins() / d.amount()), Theme.TEXT));
			if (hover && d.priced() && r.loot > 0) tip.add(new Line("Share of loot", Theme.TEXT_2, percent(d.coins() / r.loot), Theme.TEXT));
		});
		boolean kismets = r.kismets > 0;
		rows(1, x2, top, w, bottom, "CHESTS · " + r.opened, kismets ? "" : "profit", r.chests.size(), "Nothing here yet.", (i, x, ry, end, hover) -> {
			ChestEntry e = r.chests.get(i);
			g.text(font, Fmt.age(now - e.at), x, ry, Theme.TEXT_3, true);
			g.text(font, text(e.floor), x + 26, ry, Theme.TEXT_2, true);
			g.text(font, text(e.type), x + 46, ry, chestColor(e.type), true);
			String tags = !e.opened ? " · not opened" : (e.rerolled ? " · rerolled" : "") + (e.key ? " · key" : "");
			int tx = x + 46 + font.width(text(e.type));
			g.text(font, Ui.cut(font, tags, end - KISMET - 34 - tx), tx, ry, Theme.TEXT_3, true);
			if (e.kismetCost > 0) Ui.right(g, font, "-" + coins(e.kismetCost), end - KISMET, ry, Theme.BAD);
			if (e.opened) Ui.right(g, font, signed(e.ownProfit()) + (e.complete() ? "" : " ?"), end, ry, money(e.ownProfit()));
			if (hover) chestTip(e);
		});
		if (kismets) {
			Ui.right(g, font, "kismet", x2 + w - PAD - KISMET, top + 5, Theme.TEXT_3);
			Ui.right(g, font, "chest", x2 + w - PAD, top + 5, Theme.TEXT_3);
		}
	}

	private void chestTip(ChestEntry e) {
		for (ChestEntry.Drop d : e.drops)
			tip.add(new Line((d.amount > 1 ? Fmt.grouped(d.amount) + "x " : "") + shortName(d.name), color(d.color), d.unpriced ? "no price" : coins(d.coins), d.unpriced ? Theme.TEXT_3 : Theme.TEXT));
		if (e.opened) tip.add(new Line("Chest", Theme.TEXT_2, "-" + coins(e.coins), Theme.BAD));
		if (e.key) tip.add(new Line("Dungeon Chest Key", Theme.TEXT_2, "-" + coins(e.keyCost), Theme.BAD));
		if (e.kismetCost > 0 || e.kismetUnpriced) tip.add(new Line("Kismet Feather", Theme.TEXT_2, "-" + coins(e.kismetCost), Theme.BAD));
		if (e.opened) tip.add(new Line("Profit", Theme.TEXT_2, signed(e.profit()) + (e.complete() ? "" : " ?"), money(e.profit())));
	}

	private static String percent(double v) {
		return Double.isNaN(v) ? "–" : v > 0 && v < 0.01 ? "<1%" : Math.round(v * 100) + "%";
	}

	// ---------------------------------------------------------------- Runs

	private void runs(int x1, int x2, int y, int top, int bottom, int w, long now) {
		Report r = report;
		int failed = r.runs.size() - r.done.size();
		double plus = r.sPlusRate(), score = r.averageScore();
		cards(x1, y, x2 + w, new Card("Runs", r.done.size() + (failed > 0 ? " (" + failed + " failed)" : ""), Theme.TEXT, byFloor), new Card("Average", Panel.clock(r.average()), Theme.TEXT, byClass),
				new Card("Fastest", Panel.clock(r.best()), Theme.GOLD), new Card("S+ rate", percent(plus), Double.isNaN(plus) ? Theme.TEXT : plus >= 0.8 ? Theme.GOOD : plus >= 0.5 ? Theme.WARN : Theme.BAD),
				new Card("Average score", Double.isNaN(score) ? "–" : Long.toString(Math.round(score)), Theme.TEXT));
		int chart = top + 82;
		chart(x1, top, w, chart, now);
		rows(0, x1, chart + GAP, w, bottom, "SPLITS" + (r.splitFloor() == null ? "" : " · " + r.splitFloor()), "", splits.size(), "Shown after your next full run.", (i, x, ry, end, hover) -> {
			Report.Split s = splits.get(i);
			// läuft über die drei Abschnitte davor, darum eingerückt und gedämpft
			boolean sum = s.name().equals(Splits.ENTRY);
			g.text(font, sum ? "= " + s.name() : s.name(), x, ry, sum ? Theme.TEXT_3 : Theme.TEXT_2, true);
			long pb = DungeonProfit.tracker().records.split(r.splitFloor(), s.name());
			Ui.right(g, font, Fmt.split(s.median()), end - 88, ry, sum ? Theme.TEXT_2 : Theme.TEXT);
			Ui.right(g, font, Fmt.split(s.best()), end - 44, ry, sum ? Theme.TEXT_2 : Theme.TEXT);
			Ui.right(g, font, pb < 0 ? "–" : Fmt.split(pb), end, ry, Theme.GOLD);
		});
		int edge = x1 + w - PAD, head = chart + GAP + 5;
		Ui.right(g, font, "median", edge - 88, head, Theme.TEXT_3);
		Ui.right(g, font, "best", edge - 44, head, Theme.TEXT_3);
		Ui.right(g, font, "PB", edge, head, Theme.TEXT_3);
		rows(1, x2, top, w, bottom, "RECENT RUNS", "", r.runs.size(), "Nothing here yet. Finish a run.", (i, x, ry, end, hover) -> run(r.runs.get(i), r.runs.get(i).played, now, x, ry, end, hover));
	}

	private void run(RunEntry e, DungeonClass shown, long now, int x, int ry, int end, boolean hover) {
		g.text(font, Fmt.age(now - e.at), x, ry, Theme.TEXT_3, true);
		g.text(font, text(e.floor), x + 26, ry, Theme.TEXT_2, true);
		g.text(font, e.ok ? Panel.clock(e.ms) : "failed", x + 50, ry, !e.ok ? Theme.BAD : e.pb ? Theme.GOLD : Theme.TEXT, true);
		if (e.pb && e.ok) g.text(font, "PB", x + 82, ry, Theme.GOLD, true);
		if (shown != null) g.text(font, shown.label, x + 102, ry, Theme.TEXT_3, true);
		if (e.deaths > 0) g.text(font, e.deaths + (e.deaths == 1 ? " death" : " deaths"), x + 156, ry, Theme.TEXT_3, true);
		if (e.score > 0) Ui.right(g, font, e.score + " " + e.rank, end, ry, e.sPlus() ? Theme.GOOD : e.ok ? Theme.WARN : Theme.TEXT_3);
		if (!hover) return;
		// Bestzeit eines Abschnitts golden
		e.splits.forEach((name, ms) -> tip.add(new Line(name, name.equals(Splits.ENTRY) ? Theme.TEXT_3 : Theme.TEXT_2, Fmt.split(ms),
				ms <= DungeonProfit.tracker().records.split(e.floor, name) ? Theme.GOLD : Theme.TEXT)));
		if (e.secrets >= 0) tip.add(new Line("Team secrets", Theme.TEXT_2, Integer.toString(e.secrets), Theme.TEXT));
		if (e.crypts >= 0) tip.add(new Line("Crypts", Theme.TEXT_2, Integer.toString(e.crypts), e.crypts < 5 ? Theme.WARN : Theme.TEXT));
		if (e.deaths >= 0) tip.add(new Line("Team deaths", Theme.TEXT_2, Integer.toString(e.deaths), e.deaths > 0 ? Theme.BAD : Theme.TEXT));
		e.party.forEach((name, c) -> tip.add(new Line(name, Theme.TEXT_2, c == null ? "?" : c.label, Theme.TEXT_3)));
	}

	/** Letzte Runs als Balken um den Median: nach oben langsamer (grau), nach unten schneller (grün), der schnellste golden. */
	private void chart(int x, int y, int w, int bottom, long now) {
		Report r = report;
		int n = Math.min(LAST_RUNS, r.done.size()), top = box(x, y, w, bottom, "RUN TIMES" + (n > 0 ? " · LAST " + n : ""), n > 0 ? "median " + Panel.clock(r.median()) : "");
		if (n == 0) {
			g.text(font, "Nothing here yet.", x + PAD, top + 2, Theme.TEXT_3, true);
			return;
		}
		List<RunEntry> last = r.done.subList(0, n).reversed();
		long median = r.median(), best = r.best();
		// ein einzelner Ausreißer soll die anderen Balken nicht plattdrücken: ab dem größten Zehntel gekappt, mit Kerbe
		long[] off = last.stream().mapToLong(e -> Math.abs(e.ms - median)).sorted().toArray();
		long far = Math.max(1, off[(n - 1) * 9 / 10]);
		int left = x + PAD, mid = (top + bottom - 2) / 2, half = mid - top - 1, end = x + w - PAD, words = font.width("slower") + 6, slot = Math.clamp((w - 2 * PAD - words) / n, 4, 14);
		for (int i = 0; i < n; i++) {
			RunEntry e = last.get(i);
			int bx = left + i * slot, len = Math.clamp(Math.abs(e.ms - median) * half / far, 1, half);
			boolean slow = e.ms > median, cut = Math.abs(e.ms - median) > far, hover = Ui.inside(mx, my, bx, top, bx + slot, bottom - 2);
			if (hover) g.fill(bx - 1, top, bx + slot - 1, bottom - 2, Theme.BG_HOVER);
			g.fill(bx, slow ? mid - len : mid + 1, bx + slot - 2, slow ? mid : mid + 1 + len, e.ms == best ? Theme.GOLD : slow ? Theme.TEXT_3 : Theme.GOOD);
			if (cut) g.fill(bx, slow ? mid - half + 4 : mid + half - 4, bx + slot - 2, slow ? mid - half + 6 : mid + half - 2, hover ? Theme.BG_HOVER : Theme.BG_RAISED);
			if (hover) {
				tip.add(new Line(text(e.floor) + " · " + Fmt.age(now - e.at), Theme.TEXT_2, Panel.clock(e.ms), Theme.TEXT));
				tip.add(new Line("vs. median", Theme.TEXT_2, (slow ? "+" : e.ms < median ? "-" : "") + Fmt.split(Math.abs(e.ms - median)), e.ms < median ? Theme.GOOD : Theme.TEXT));
				if (e.score > 0) tip.add(new Line("Score", Theme.TEXT_2, e.score + " " + e.rank, Theme.TEXT));
			}
		}
		g.fill(left, mid, end, mid + 1, Theme.TEXT_3);
		Ui.right(g, font, "slower", end, mid - 11, Theme.TEXT_3);
		Ui.right(g, font, "faster", end, mid + 4, Theme.TEXT_3);
	}

	// ---------------------------------------------------------------- Sessions

	private void sessions(int x1, int x2, int y, int top, int bottom, int w, long now) {
		double hour = list.perHour(withDowntime());
		cards(x1, y, x2 + w, new Card("Sessions", Integer.toString(each.size()), Theme.TEXT), new Card("Runs", Integer.toString(list.done.size()), Theme.TEXT),
				new Card("Played", Fmt.duration(list.playedMs), Theme.TEXT), new Card("Profit", signed(list.profit()), money(list.profit())),
				new Card("Profit / h", signed(hour), Double.isNaN(hour) ? Theme.TEXT : money(hour)));
		Stats current = DungeonProfit.tracker().session, shown = picked != null ? picked : current;
		rows(0, x1, top, w, bottom, "SESSIONS", "click to view", each.size(), "Nothing here yet. Finish a run.", (i, x, ry, end, hover) -> {
			Report r = each.get(i);
			Stats s = r.sessions.getFirst();
			if (s == shown) g.fill(x - PAD + 1, ry - 2, x - PAD + 3, ry + ROW - 2, Theme.ACCENT);
			g.text(font, s == current ? "now" : date(s), x, ry, s == shown ? Theme.TEXT : Theme.TEXT_2, true);
			g.text(font, text(floor != null ? floor : s.lastFloor), x + 80, ry, Theme.TEXT_2, true);
			g.text(font, r.done.size() + (r.done.size() == 1 ? " run" : " runs"), x + 102, ry, Theme.TEXT_3, true);
			Ui.right(g, font, signed(r.profit()), end, ry, money(r.profit()));
			hits.add(new Hit(x - PAD, ry - 2, end + PAD, ry + ROW - 2, () -> {
				picked = s == current ? null : s;
				deleteUntil = 0;
				range = 0;
				scroll[1] = 0;
				builtAt = 0;
			}, null));
		});
		boolean old = shown != current && !Simulation.active();
		rows(1, x2, top, w, bottom, shown == current ? "THIS SESSION" : date(shown).toUpperCase(Locale.ROOT), old ? "" : "also in the other tabs", details.size(), "", (i, x, ry, end, hover) -> {
			Line e = details.get(i);
			if (e.left().isEmpty()) g.fill(x, ry + 4, end, ry + 5, Theme.LINE);
			else {
				g.text(font, e.left(), x, ry, e.lc(), true);
				Ui.right(g, font, e.right(), end, ry, e.rc());
			}
		});
		if (old) delete(shown, x2 + w - PAD, top + 5);
	}

	/** „delete“ rechts oben, löscht erst beim zweiten Klick. */
	private void delete(Stats s, int right, int y) {
		boolean sure = System.currentTimeMillis() < deleteUntil;
		String label = sure ? "click again to delete" : "delete";
		int x = right - font.width(label);
		boolean hover = Ui.inside(mx, my, x - 3, y - 3, right + 3, y + 10);
		g.text(font, label, x, y, sure || hover ? Theme.BAD : Theme.TEXT_3, true);
		hits.add(new Hit(x - 3, y - 3, right + 3, y + 10, () -> {
			if (!sure) {
				deleteUntil = System.currentTimeMillis() + 3_000;
				return;
			}
			deleteUntil = 0;
			SessionStore.delete(s);
			change(() -> picked = null);
		}, null));
	}

	private static String date(Stats s) {
		return DATE.format(Instant.ofEpochMilli(s.startedMs));
	}

	private static boolean withDowntime() {
		return DungeonProfit.config().perHourWithDowntime;
	}

	private static void add(List<Line> out, String left, String right, int color) {
		out.add(new Line(left, Theme.TEXT_2, right, color));
	}

	/** Alles zu einer Session; Downtime und XP gibt es nur für die ganze, nicht je Floor. */
	private static List<Line> details(Stats s) {
		Report r = new Report(List.of(s), floor, 0);
		List<Line> out = new ArrayList<>();
		int failed = r.runs.size() - r.done.size();
		add(out, "Runs", r.done.size() + (failed > 0 ? ", " + failed + " failed" : ""), Theme.TEXT);
		add(out, "Played", Fmt.duration(r.playedMs), Theme.TEXT);
		if (floor == null) add(out, "Downtime", Fmt.duration(s.downtimeMs), Theme.TEXT);
		add(out, "Average run", Panel.clock(r.average()), Theme.TEXT);
		if (floor == null && !r.done.isEmpty()) add(out, "Average with downtime", Panel.clock(s.totalMs() / r.done.size()), Theme.TEXT);
		add(out, "Fastest run", Panel.clock(r.best()), Theme.GOLD);
		add(out, "S+ rate", percent(r.sPlusRate()), Theme.TEXT);
		add(out, "Average score", Double.isNaN(r.averageScore()) ? "–" : Long.toString(Math.round(r.averageScore())), Theme.TEXT);
		double secrets = r.averageOf(e -> e.secrets), deaths = r.averageOf(e -> e.deaths);
		if (!Double.isNaN(secrets)) add(out, "Team secrets per run", Long.toString(Math.round(secrets)), Theme.TEXT);
		if (!Double.isNaN(deaths)) add(out, "Team deaths per run", String.format(Locale.ROOT, "%.1f", deaths), Theme.TEXT);
		Line hair = new Line("", 0, "", 0);
		out.add(hair);
		add(out, "Loot", coins(r.loot), Theme.TEXT);
		out.addAll(costs(r));
		add(out, "Profit", signed(r.profit()), money(r.profit()));
		double hour = r.perHour(withDowntime());
		add(out, withDowntime() && floor == null ? "Profit / h, with downtime" : "Profit / h, runs only", signed(hour), Double.isNaN(hour) ? Theme.TEXT : money(hour));
		if (s.cata <= 0 || floor != null) return out;
		out.add(hair);
		add(out, "Catacombs XP", coins(s.cata), Theme.TEXT);
		for (DungeonClass c : DungeonClass.values()) if (s.xp.getOrDefault(c, 0d) > 0) add(out, c.label + " XP", coins(s.xp.get(c)), Theme.TEXT);
		return out;
	}

	// ---------------------------------------------------------------- Drops

	/** Links groß der neueste Drop mit den Zahlen, rechts je Drop ein Kästchen zum Auswählen und darunter die früheren. Vom Nutzer aus 20 Entwürfen gewählt (30.12.2026). */
	private void drops(int x1, int right, int y, int bottom) {
		// eine Run-Nummer gehört zu einem Floor: nur bei mehreren steht er dabei
		boolean floors = wall.entries.stream().map(e -> e.chest().floor).distinct().count() > 1;
		int x2 = x1 + CARD + GAP + 2;
		newest(x1, y, x1 + CARD, bottom, floors);
		earlier(x2, picks(x2, y, right), right, bottom, floors);
	}

	/** Je Drop ein Kästchen: ein Klick nimmt ihn zur Auswahl dazu oder wieder heraus, das letzte zeigt alle. @return Unterkante */
	private int picks(int x, int y, int right) {
		List<Wall.Count> counts = wall.counts;
		if (counts.isEmpty()) return y;
		int wide = 0;
		for (Wall.Count c : counts) wide = Math.max(wide, Math.max(font.width(tag(c) + "×" + Fmt.grouped(c.count())), font.width(since(c))));
		int n = counts.size() + 1, fit = Math.max(1, (right - x + 4) / (wide + 33)), lines = (n + fit - 1) / fit, cols = (n + lines - 1) / lines;
		for (int i = 0; i < n; i++) {
			int bx = x + i % cols * (right - x + 4) / cols, end = x + (i % cols + 1) * (right - x + 4) / cols - 4, by = y + i / cols * (PICK + 4);
			boolean hover = Ui.inside(mx, my, bx, by, end, by + PICK);
			if (i < n - 1) pick(counts.get(i), bx, by, end, hover);
			else {
				boolean all = ONLY.isEmpty();
				Ui.box(g, bx, by, end, by + PICK, hover && !all ? Theme.BG_HOVER : Theme.BG_RAISED, all ? Theme.LINE : Theme.ACCENT);
				centered("Show all", (bx + end) / 2, by + 5, 1, all ? Theme.TEXT_3 : Theme.TEXT);
				centered(Fmt.grouped(wall.sum(Set.of()).count()) + " drops", (bx + end) / 2, by + 15, 1, Theme.TEXT_3);
				hits.add(new Hit(bx, by, end, by + PICK, () -> change(ONLY::clear), null));
			}
		}
		return y + lines * (PICK + 4) + 2;
	}

	private void pick(Wall.Count c, int x, int y, int end, boolean hover) {
		RngItem item = c.item();
		boolean got = c.count() > 0, on = ONLY.contains(item.name()), pale = !on && (!got || !ONLY.isEmpty());
		int fill = hover ? Theme.BG_HOVER : Theme.BG_RAISED, tx = x + 26;
		String tag = tag(c);
		Ui.box(g, x, y, end, y + PICK, fill, hover ? Theme.LINE_STRONG : Theme.LINE);
		if (on) {
			g.fill(x, y, end, y + PICK, Theme.alpha(item.color(), 0x30));
			RngArt.neon(g, x, y, end, y + PICK, item.color(), 3);
		}
		RngArt.icon(g, item, x + 6, y + 6, 1, pale ? fill : 0);
		g.text(font, tag, tx, y + 5, pale ? Theme.TEXT_3 : Theme.light(item.color(), .3f), true);
		g.text(font, "×" + Fmt.grouped(c.count()), tx + font.width(tag), y + 5, pale ? Theme.TEXT_3 : Theme.TEXT, true);
		g.text(font, since(c), tx, y + 15, Theme.TEXT_3, true);
		hits.add(new Hit(x, y, end, y + PICK, () -> change(() -> {
			if (!ONLY.remove(item.name())) ONLY.add(item.name());
		}), null));
		if (!hover) return;
		tip.add(new Line(item.label(), Theme.light(item.color(), .3f), c.shiny() > 0 ? c.shiny() + " shiny" : "", Theme.GOLD));
		if (got) tip.add(new Line("Worth", Theme.TEXT_2, worth(c.coins(), c.priced()), Theme.TEXT));
		tip.add(new Line(item.floors().isEmpty() ? "Runs" : "Runs on " + String.join(", ", new TreeSet<>(item.floors())), Theme.TEXT_2, Fmt.grouped(c.runs()), Theme.TEXT));
		if (c.every() > 0) tip.add(new Line("Runs per drop", Theme.TEXT_2, Fmt.grouped(c.every()), Theme.TEXT));
		tip.add(new Line(on ? "Click to remove" : ONLY.isEmpty() ? "Click to show only this" : "Click to show this too", Theme.TEXT_3, "", 0));
	}

	/** „WS “, wenn das Bild allein nicht reicht: Die drei Scrolls sehen gleich aus */
	private String tag(Wall.Count c) {
		return wall.counts.stream().anyMatch(o -> o != c && RngArt.twins(o.item(), c.item())) ? c.item().tag() + " " : "";
	}

	private static String since(Wall.Count c) {
		return c.ago() < 0 ? "none" : c.ago() <= 1 ? "last run" : Fmt.grouped(c.ago()) + " ago";
	}

	/** Der neueste Drop der Auswahl und ihre Zahlen, Reihenfolge vom Nutzer. */
	private void newest(int x1, int y, int x2, int bottom, boolean floors) {
		Wall w = wall;
		Wall.Entry e = found.isEmpty() ? null : found.getFirst();
		RngItem item = e != null ? e.item() : w.counts.stream().map(Wall.Count::item).filter(i -> ONLY.isEmpty() || ONLY.contains(i.name())).findFirst().orElse(RngItem.HANDLE);
		int color = e == null ? Theme.TEXT_3 : color(e), mid = (x1 + x2) / 2, left = x1 + 12, right = x2 - 12, numbers = bottom - 91;
		if (e == null) Ui.box(g, x1, y, x2, bottom, Theme.BG_RAISED, Theme.LINE);
		else {
			g.fillGradient(x1, y, x2, bottom, Theme.alpha(color, 0x50), Theme.alpha(color, 0x08));
			RngArt.neon(g, x1, y, x2, bottom, color, 4);
		}
		g.text(font, "LATEST DROP", left, y + 11, Theme.TEXT_2, true);
		String on = e != null ? text(e.chest().floor) : w.latest.isEmpty() ? "" : w.latest.keySet().iterator().next();
		if (w.uncounted.contains(on)) uncounted(on, right, y + 11);
		else if (w.latest.containsKey(on)) Ui.right(g, font, (floors ? on + " " : "") + "RUN " + Fmt.grouped(w.latest.get(on)), right, y + 11, Theme.ACCENT);

		int space = numbers - (y + 20), size = Math.clamp((space - 72) / 16, 2, 6), iy = y + 20 + (space - 60 - 16 * size) / 2, ty = iy + 16 * size + 6;
		if (e != null) RngArt.glow(g, mid, iy + 8 * size, 13, size, color);
		RngArt.icon(g, item, mid - 8 * size, iy, size, e == null ? Theme.BG_RAISED : 0);
		if (e == null) {
			centered("none yet", mid, ty + 10, 2, Theme.TEXT_3);
		} else {
			centered(Ui.cut(font, label(e), (right - left) / 2), mid, ty, 2, Theme.TEXT);
			centered(e.number() > 0 ? (floors ? on + " " : "") + "Run " + Fmt.grouped(e.number()) : DATE.format(Instant.ofEpochMilli(e.chest().at)), mid, ty + 22, 2, Theme.light(color, .3f));
			String when = when(e) + "  ·  " + (e.chest().rerolled ? "rerolled" : "no reroll");
			centered(font.width(when) > right - left ? when.replace("  ", " ") : when, mid, ty + 44, 1, Theme.TEXT_2);
			if (Ui.inside(mx, my, x1, iy, x2, ty + 54)) entryTip(e);
		}

		Wall.Count sum = w.sum(ONLY), main = ONLY.isEmpty() && !w.counts.isEmpty() ? w.counts.getFirst() : sum;
		String what = main.item() == null ? "drop" : main.item() == RngItem.HANDLE ? "handle" : main.item().label();
		long rolled = found.stream().filter(f -> f.chest().rerolled).mapToLong(f -> f.drop().amount).sum();
		List<Line> rows = new ArrayList<>();
		add(rows, "Worth", found.isEmpty() ? "–" : worth(sum.coins(), sum.priced()), Theme.TEXT);
		add(rows, "RNG drops", Fmt.grouped(sum.count()) + " in " + runs(sum.runs()), Theme.TEXT);
		add(rows, "Rerolled", found.isEmpty() ? "–" : Fmt.grouped(rolled) + " of " + Fmt.grouped(sum.count()), Theme.TEXT);
		add(rows, "Last " + what, main.ago() < 0 ? "none yet" : ago(main.ago()), Theme.TEXT);
		add(rows, "Runs per " + what, main.every() < 0 ? "–" : Fmt.grouped(main.every()), Theme.TEXT);
		g.fill(left, numbers, right, numbers + 1, Theme.HAIR);
		for (int i = 0; i < rows.size(); i++) {
			int ry = numbers + 9 + i * 13 + (i < 3 ? 0 : 8);
			g.text(font, Ui.cut(font, rows.get(i).left(), right - left - 6 - font.width(rows.get(i).right())), left, ry, Theme.TEXT_2, true);
			Ui.right(g, font, rows.get(i).right(), right, ry, Theme.TEXT);
		}
	}

	/** Die Drops vor dem neuesten: Name und Alter links, Reroll und Run-Nummer rechts. */
	private void earlier(int x, int y, int right, int bottom, boolean floors) {
		int n = Math.max(0, found.size() - 1), view = bottom - y, pos = scroll[1] = Math.clamp(scroll[1], 0, Math.max(0, n * DROP - view));
		if (n == 0) g.text(font, !found.isEmpty() ? "Nothing before that." : ONLY.isEmpty() ? "Handles, scrolls, stars and dyes show up here." : "None in " + runs(wall.sum(ONLY).runs()) + ".", x + 2, y + 6, Theme.TEXT_3, true);
		g.enableScissor(x, y, right, bottom);
		for (int i = pos / DROP; i < n && y + i * DROP - pos < bottom; i++) {
			Wall.Entry e = found.get(i + 1);
			int ry = y + i * DROP - pos, color = Theme.light(color(e), .3f);
			boolean hover = my >= y && my < bottom && Ui.inside(mx, my, x, ry, right, ry + DROP - 1);
			if (hover) {
				g.fill(x, ry, right, ry + DROP - 1, Theme.BG_HOVER);
				entryTip(e);
			}
			RngArt.icon(g, e.item(), x + 4, ry + 3, 1, 0);
			g.text(font, Ui.cut(font, label(e), 140), x + 28, ry + 3, color, true);
			g.text(font, (floors ? text(e.chest().floor) + "  ·  " : "") + when(e), x + 28, ry + 13, Theme.TEXT_3, true);
			if (e.chest().rerolled) Ui.right(g, font, "rerolled", right - 116, ry + 8, Theme.ACCENT);
			String number = e.number() > 0 ? Fmt.grouped(e.number()) : "–";
			RngArt.text(g, font, number, right - 36 - 2 * font.width(number), ry + 4, 2, Theme.light(color(e), .6f));
			g.fill(x, ry + DROP - 1, right, ry + DROP, Theme.LINE);
		}
		if (n * DROP - pos > view) g.fillGradient(x, bottom - DROP, right, bottom, Theme.alpha(Theme.BG_BASE, 0), Theme.BG_BASE); // da kommt noch etwas
		g.disableScissor();
		scrollbar(right, y, view, n * DROP, pos, Theme.LINE_STRONG);
	}

	private void centered(String s, int mid, int y, int size, int color) {
		RngArt.text(g, font, s, mid - font.width(s) * size / 2, y, size, color);
	}

	private static int color(Wall.Entry e) {
		return e.shiny() ? Theme.GOLD : e.item().color();
	}

	/** „Implosion“, „Shiny Handle“, „2x Fifth Star“ (verdoppelt vom Archfiend Helmet) */
	private static String label(Wall.Entry e) {
		boolean many = e.drop().amount > 1;
		return (many ? e.drop().amount + "x " : "") + (e.shiny() ? "Shiny " : "") + (many || e.shiny() ? e.item().brief() : e.item().label());
	}

	/** „50 runs ago“; dahinter, wenn von vor 0.5.0 nicht feststeht, aus welchem Run die Truhe kam */
	private static String when(Wall.Entry e) {
		return e.run() == null ? "run unknown" : ago(e.ago()) + (e.exact() ? "" : "  ·  estimated");
	}

	private void entryTip(Wall.Entry e) {
		RunEntry r = e.run();
		tip.add(new Line(DATE.format(Instant.ofEpochMilli(r == null ? e.chest().at : r.at)), Theme.TEXT_2, r == null ? "" : Panel.clock(r.ms), Theme.TEXT));
		if (r != null && r.score > 0) tip.add(new Line("Score", Theme.TEXT_2, r.score + " " + r.rank, r.sPlus() ? Theme.GOOD : Theme.TEXT));
		if (r != null && !e.exact()) tip.add(new Line("Estimated: last run before this chest", Theme.TEXT_3, "", 0));
		if (r != null && wall.uncounted.contains(r.floor)) tip.add(new Line("Run number counted since install", Theme.WARN, "", 0));
		chestTip(e.chest());
	}

	/** Hinweis, solange Hypixels Zählung für diesen Floor fehlt. */
	private void uncounted(String floor, int right, int y) {
		String s = "counted since install";
		int x = right - font.width(s);
		boolean hover = Ui.inside(mx, my, x - 3, y - 3, right + 3, y + 10);
		g.text(font, s, x, y, Theme.WARN, true);
		if (!hover) return;
		tip.add(new Line("Open Mort > Catacombs Profile once,", Theme.TEXT, "", 0));
		tip.add(new Line("then run numbers match Hypixel's.", Theme.TEXT, "", 0));
		tip.add(new Line("Or type your total: /dgp runs " + floor + " 1234", Theme.TEXT_2, "", 0));
	}

	private static String worth(double coins, boolean priced) {
		return priced ? coins(coins) : coins > 0 ? coins(coins) + " ?" : "no price";
	}

	/** „last run“, „2 runs ago“, „105 runs ago“ */
	private static String ago(int runs) {
		return runs <= 1 ? "last run" : runs(runs) + " ago";
	}

	private static String runs(int n) {
		return Fmt.grouped(n) + (n == 1 ? " run" : " runs");
	}

	// ---------------------------------------------------------------- Players

	private void players(int x1, int x2, int y, int top, int bottom, int w, long now) {
		Report r = report;
		Report.Group shown = mates.stream().filter(m -> m.name().equals(mate)).findFirst().orElse(mates.isEmpty() ? null : mates.getFirst());
		double plus = shown == null ? Double.NaN : shown.sPlusRate();
		cards(x1, y, x2 + w, new Card("Players", Integer.toString(mates.size()), Theme.TEXT), new Card("Selected", shown == null ? "–" : shown.name(), Theme.ACCENT),
				new Card("Runs together", shown == null ? "–" : Integer.toString(shown.runs().size()), Theme.TEXT),
				new Card("Average together", shown == null ? "–" : Panel.clock(shown.average()), Theme.TEXT), new Card("S+ together", percent(plus), Theme.TEXT));
		rows(0, x1, top, w, bottom, "PLAYERS", "all runs: " + Panel.clock(r.average()), mates.size(), "Shown after your next run.", (i, x, ry, end, hover) -> {
			Report.Group m = mates.get(i);
			if (m == shown) g.fill(x - PAD + 1, ry - 2, x - PAD + 3, ry + ROW - 2, Theme.ACCENT);
			g.text(font, m.name(), x, ry, m == shown ? Theme.TEXT : Theme.TEXT_2, true);
			DungeonClass c = m.runs().getFirst().party.get(m.name());
			if (c != null) g.text(font, c.label, x + 110, ry, Theme.TEXT_3, true);
			Ui.right(g, font, m.runs().size() + (m.runs().size() == 1 ? " run" : " runs"), end - 40, ry, Theme.TEXT_3);
			Ui.right(g, font, Panel.clock(m.average()), end, ry, m.average() < r.average() ? Theme.GOOD : Theme.TEXT);
			hits.add(new Hit(x - PAD, ry - 2, end + PAD, ry + ROW - 2, () -> {
				mate = m.name();
				scroll[1] = 0;
			}, null));
		});
		List<RunEntry> runs = shown == null ? List.of() : shown.runs();
		rows(1, x2, top, w, bottom, shown == null ? "RUNS" : "RUNS WITH " + shown.name().toUpperCase(Locale.ROOT), "", runs.size(), "", (i, x, ry, end, hover) ->
				run(runs.get(i), runs.get(i).party.get(shown.name()), now, x, ry, end, hover));
	}

	// ---------------------------------------------------------------- Maus

	private void tooltip() {
		int w = 0, h = tip.size() * 11 + 7;
		for (Line l : tip) w = Math.max(w, font.width(l.left()) + 12 + font.width(l.right()));
		w += 10;
		int x = mx + 10 + w > lw ? mx - 6 - w : mx + 10, y = Math.clamp(my + 8, 2, Math.max(2, lh - h - 2));
		g.nextStratum();
		Ui.box(g, Math.max(2, x), y, Math.max(2, x) + w, y + h, 0xFF000000 | Theme.TOOLTIP_BG, Theme.TOOLTIP_LINE);
		int ly = y + 4;
		for (Line l : tip) {
			g.text(font, l.left(), Math.max(2, x) + 5, ly, l.lc(), true);
			Ui.right(g, font, l.right(), Math.max(2, x) + w - 5, ly, l.rc());
			ly += 11;
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (Hit h : List.copyOf(hits)) {
			if (!Ui.inside(event.x() / scale, event.y() / scale, h.x1(), h.y1(), h.x2(), h.y2())) continue;
			Runnable r = event.button() == Keys.MOUSE_RIGHT && h.right() != null ? h.right() : h.left();
			r.run();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		int col = x / scale < split ? 0 : 1;
		scroll[col] -= (int) Math.signum(v) * 2 * ROW;
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
