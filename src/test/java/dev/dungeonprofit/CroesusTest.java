package dev.dungeonprofit;

import dev.dungeonprofit.core.chest.ChestParser;
import dev.dungeonprofit.core.chest.Croesus;
import dev.dungeonprofit.core.log.RunEntry;
import dev.dungeonprofit.core.run.FloorMenu;
import dev.dungeonprofit.core.run.Records;
import dev.dungeonprofit.core.run.Run;
import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.run.Stats;
import org.junit.jupiter.api.Test;

import java.util.*;

import static dev.dungeonprofit.ReportTest.*;
import static org.junit.jupiter.api.Assertions.*;

/** Woher die Run-Nummer eines Drops kommt: Croesus-Übersicht (welcher Run?) und Catacombs Profile (der wievielte?). Texte aus docs/SIGNALE.md. */
class CroesusTest {
	static final long H = 60 * MIN, DAY = 24 * H, NOW = 100 * DAY;

	/** Eintrag in der Übersicht wie im Spiel. */
	static Croesus.Entry entry(int slot, String floor, String completed, String expires, boolean opened) {
		boolean master = floor.startsWith("M");
		List<String> lore = new ArrayList<>(List.of("§eFloor " + List.of("I", "II", "III", "IV", "V", "VI", "VII").get(floor.charAt(1) - '1'), "",
				"§7Players:", " §bAnna §f(§dHealer§f)", " §bBen §f(§dMage§f)", "", "§7Completed: §b" + completed + " ago"));
		if (opened) lore.add("§7Opened Chest: §bDiamond");
		else lore.add("§cNo chests opened yet!");
		if (expires != null) lore.add("§8Chests expire in " + expires + "!");
		lore.addAll(List.of("", "§eClick to view chests!"));
		return Croesus.parse(slot, (master ? "§cMaster Mode " : "§a") + "The Catacombs", lore, NOW);
	}

	/** Eintrag eines Runs, der vor {@code age} ms zu Ende war. */
	static Croesus.Entry at(int slot, String floor, long age, long now) {
		return Croesus.parse(slot, floor.startsWith("M") ? "Master Mode The Catacombs" : "The Catacombs",
				List.of("Floor " + List.of("I", "II", "III", "IV", "V", "VI", "VII").get(floor.charAt(1) - '1'), "Completed: " + age(age, 0) + " ago", "No chests opened yet!"), now);
	}

	static Croesus.Entry entry(int slot, String completed) {
		return entry(slot, "M7", completed, null, false);
	}

	/** Protokoll mit Runs, die vor so vielen Minuten zu Ende waren. */
	static Stats log(double... minutesAgo) {
		Stats s = new Stats();
		for (double m : minutesAgo) s.runLog.addFirst(run(NOW - Math.round(m * MIN), "M7", 4 * MIN, 305, "S+", true));
		return s;
	}

	/** Vor so vielen Minuten endete der Run hinter dem Eintrag; -1 = kein Eintrag. */
	static double ago(long end) {
		return end == 0 ? -1 : (NOW - end) / (double) MIN;
	}

	@Test
	void readsAnEntry() {
		Croesus.Entry e = entry(10, "M7", "8 mins", null, false);
		assertEquals(10, e.slot());
		assertEquals("M7", e.floor());
		assertFalse(e.opened());
		assertTrue(e.from() <= NOW - 9 * MIN && e.from() > NOW - 12 * MIN);
		assertTrue(e.to() >= NOW - 8 * MIN && e.to() < NOW - 7 * MIN);
		assertEquals("F4", entry(11, "F4", "1 hour", null, true).floor());
		assertTrue(entry(11, "F4", "1 hour", null, true).opened());
		// Kuudra, Pfeile, Glasscheiben
		assertNull(Croesus.parse(12, "Kuudra's Hollow", List.of("§eInfernal Tier", "", "§7Completed: §b3 hours ago"), NOW));
		assertNull(Croesus.parse(53, "§aNext Page", List.of("§ePage 2"), NOW));
		assertNull(Croesus.parse(0, " ", List.of(), NOW));
	}

	/** So stand es am 29.12.2026 auf dem Bild des Nutzers: „Floor 7“ statt „Floor VII“ (Namen hier erfunden). */
	@Test
	void arabicFloorNumbers() {
		Croesus.Entry e = Croesus.parse(10, "§aMaster Mode The Catacombs", List.of("§eFloor 7", "", "§7Players:", " §bAnna§f: §eArcher §f(§b45§f)", " §bBen§f: §eMage §f(§b50§f)",
				" §bCem§f: §eBerserk §f(§b46§f)", " §6Dora§f: §eHealer §f(§b47§f)", "", "§7Completed: §b23 mins ago", "", "§7Opened Chest: §5Obsidian", "§8Chests expire in 2d 23h!"), NOW);
		assertEquals("M7", e.floor());
		assertTrue(e.opened());
		assertTrue(e.from() <= NOW - 23 * MIN && e.to() >= NOW - 23 * MIN && e.to() - e.from() < 6 * MIN);
		assertNull(Croesus.parse(10, "The Catacombs", List.of("Floor 8", "Completed: 23 mins ago"), NOW));
		// dieselbe Schreibweise an den anderen Stellen, an denen ein Floor steht
		assertEquals("M7", ChestParser.menuFloor("Master Catacombs - Floor 7"));
		assertEquals("F4", ChestParser.menuFloor("The Catacombs - Floor 4"));
		assertEquals(new FloorMenu.Floor("M7", 1291), FloorMenu.parse("Master Mode The Catacombs - Floor 7", List.of("Necron Kills: 1,291")));
		assertTrue(RunLines.header("Master Mode The Catacombs - Floor 7"));
	}

	/** „2 days ago“ allein ist ungenau, der Ablauf nennt die Stunde: 72 h nach dem Run verfallen die Truhen. */
	@Test
	void expiryNarrowsTheTime() {
		Croesus.Entry e = entry(10, "M7", "2 days", "23h 10m", false);
		assertTrue(e.to() - e.from() < 5 * MIN, "" + (e.to() - e.from()));
		long at = NOW - (72 * H - 23 * H - 10 * MIN);
		assertTrue(e.from() <= at && at <= e.to());
		assertTrue(entry(10, "2 days").to() - entry(10, "2 days").from() > DAY);
		// widersprüchlich oder unbekannt: lieber die ganze Aufbewahrungszeit als nichts
		Croesus.Entry odd = Croesus.parse(10, "The Catacombs", List.of("Floor VII", "Completed: a moment ago"), NOW);
		assertEquals("F7", odd.floor());
		assertTrue(odd.from() <= NOW - 72 * H && odd.to() >= NOW);
	}

	/** Croesus zeigt nur die Runs des aktuellen Profils, das Protokoll kennt alle. */
	@Test
	void runsOfAnotherProfileAreNotAtCroesus() {
		Stats s = log(10, 9.5);
		RunEntry kiwi = s.runLog.get(0), lime = s.runLog.get(1);
		kiwi.profile = "Kiwi";
		lime.profile = "Lime";
		List<Croesus.Entry> one = List.of(entry(10, "10 mins"));
		assertEquals(lime.at, new Croesus().click(1, one, 10, List.of(s), "Lime"));
		assertEquals(kiwi.at, new Croesus().click(1, one, 10, List.of(s), "Kiwi"));
		assertUnknown(new Croesus().click(1, one, 10, List.of(s), "Mango"), s);
		lime.profile = ""; // von vor 0.5.0
		assertEquals(lime.at, new Croesus().click(1, one, 10, List.of(s), "Mango"));
	}

	/** Zwei Angaben zusammen: die genauere gilt, eine widersprüchliche oder unlesbare zählt nicht. */
	@Test
	void twoTimesNarrowEachOther() {
		Croesus.Entry e = entry(10, "M7", "8 mins", "2d 23h", false);
		assertTrue(e.from() > NOW - 12 * MIN && e.to() < NOW - 7 * MIN);
		assertEquals(entry(10, "8 mins"), entry(10, "M7", "8 mins", "2h 5m", false));
		Croesus.Entry odd = Croesus.parse(10, "The Catacombs", List.of("Floor VII", "Chests expire in a moment!"), NOW);
		assertTrue(odd.from() <= NOW - 72 * H && odd.to() >= NOW);
		assertNull(Croesus.parse(10, "The Catacombs", List.of("Floor VIII", "Completed: 8 mins ago"), NOW));
	}

	/** Das Menü war schon eine Weile offen, oder der Endblock kam später an, als Hypixel den Run zählte. */
	@Test
	void timesHaveSomeSlack() {
		assertEquals(10.3, ago(new Croesus().click(1, List.of(entry(10, "8 mins")), 10, List.of(log(10.3)), "")), 0.01);
		assertEquals(0.1, ago(new Croesus().click(1, List.of(entry(10, "10 seconds")), 10, List.of(log(0.1)), "")), 0.01);
	}

	/** Fünf Runs, alle „2 hours ago“: die Reihenfolge entscheidet, neueste zuerst. */
	@Test
	void sameHourIsSolvedByOrder() {
		Croesus c = new Croesus();
		Stats s = log(125, 130, 135, 140, 145);
		List<Croesus.Entry> page = new ArrayList<>();
		for (int i = 0; i < 5; i++) page.add(entry(10 + i, "2 hours"));
		for (int i = 0; i < 5; i++) assertEquals(125 + 5 * i, ago(c.click(1, page, 10 + i, List.of(s), "")));
		assertEquals(-1, ago(c.click(1, page, 40, List.of(s), ""))); // leerer Slot
	}

	/** Im Dungeon schon geöffnete Truhe: der Run fehlt bei Croesus und darf die anderen nicht verschieben. */
	@Test
	void runsOpenedInTheDungeonAreSkipped() {
		Stats s = log(125, 130, 135);
		s.chestLog.add(chest(NOW - 124 * MIN, "M7", 1, "Implosion", 1, 179e6));
		s.chestLog.getFirst().run = NOW - 125 * MIN;
		List<Croesus.Entry> page = List.of(entry(10, "2 hours"), entry(11, "2 hours"));
		assertEquals(130, ago(new Croesus().click(1, page, 10, List.of(s), "")));
		assertEquals(135, ago(new Croesus().click(1, page, 11, List.of(s), "")));
		// steht er doch dort, dann als geöffnet
		page = List.of(entry(10, "M7", "2 hours", null, true), entry(11, "2 hours"));
		assertEquals(125, ago(new Croesus().click(1, page, 10, List.of(s), "")));
		assertEquals(130, ago(new Croesus().click(1, page, 11, List.of(s), "")));
		// nur gerollt, nicht gekauft: die Truhe liegt noch dort
		s.chestLog.getFirst().opened = false;
		assertEquals(125, ago(new Croesus().click(1, List.of(entry(10, "2 hours")), 10, List.of(s), "")));
	}

	/** F7 ohne Mod gespielt: sein Eintrag passt zufällig zu einem älteren F7, verschiebt aber den M7 darunter nicht. */
	@Test
	void runsWithoutTheModDoNotShiftOtherFloors() {
		Stats s = log(130);
		s.runLog.addFirst(run(NOW - 170 * MIN, "F7", 5 * MIN, 300, "S+", true));
		List<Croesus.Entry> page = List.of(entry(10, "F7", "2 hours", null, false), entry(11, "2 hours"), entry(12, "F7", "2 hours", null, false));
		assertEquals(130, ago(new Croesus().click(1, page, 11, List.of(s), "")));
	}

	@Test
	void otherFloorsAndFailedRunsDoNotInterfere() {
		Stats s = log(10, 20, 30);
		s.runLog.add(run(NOW - 5 * MIN, "F7", 5 * MIN, 300, "S+", true));
		s.runLog.add(run(NOW - 15 * MIN, "M7", 2 * MIN, 0, "", false));
		List<Croesus.Entry> page = List.of(entry(10, "F7", "5 mins", null, false), entry(11, "10 mins"), entry(12, "20 mins"));
		assertEquals(5, ago(new Croesus().click(1, page, 10, List.of(s), "")));
		assertEquals(20, ago(new Croesus().click(1, page, 12, List.of(s), "")));
		// Run ohne Mod gespielt: kein passender im Protokoll
		assertUnknown(new Croesus().click(1, List.of(entry(10, "15 mins")), 10, List.of(s), ""), s);
	}

	/** Eintrag da, aber sein Run steht nicht im Protokoll. */
	private static void assertUnknown(long end, Stats s) {
		assertTrue(end > 0);
		assertTrue(s.runLog.stream().noneMatch(r -> r.at == end));
	}

	/** Run ohne Mod gespielt: Wann er spätestens zu Ende war, steht trotzdem da, nämlich vor dem Eintrag darüber. */
	@Test
	void runWithoutTheModKeepsItsTime() {
		assertEquals(14.2, ago(new Croesus().click(1, List.of(entry(10, "10 mins"), entry(11, "15 mins"), entry(12, "20 mins")), 11, List.of(log(10, 20)), "")), 0.1);
		// „2 hours ago“ ist grob: der Eintrag darüber gehört zum Run vor 110 Minuten
		assertEquals(110, ago(new Croesus().click(1, List.of(entry(10, "1 hour"), entry(11, "2 hours"), entry(12, "3 hours")), 11, List.of(log(110, 190)), "")), 0.01);
	}

	/** Seite 2 geht dort weiter, wo Seite 1 aufhört; wieder auf Seite 1 beginnt alles von vorn. */
	@Test
	void secondPageContinues() {
		Croesus c = new Croesus();
		Stats s = log(125, 130, 135, 140);
		List<Croesus.Entry> one = List.of(entry(10, "2 hours"), entry(11, "2 hours")), two = List.of(entry(10, "2 hours"), entry(11, "2 hours"));
		assertEquals(0, c.click(1, one, 53, List.of(s), "")); // Pfeil
		assertEquals(140, ago(c.click(2, two, 11, List.of(s), "")));
		assertEquals(135, ago(c.click(2, two, 10, List.of(s), "")));
		assertEquals(125, ago(c.click(1, one, 10, List.of(s), "")));
	}

	/** Zufällige Listen, wie sie das Spiel schreiben könnte: jeder Eintrag findet seinen Run, egal wie die Zeiten gerundet sind. */
	@Test
	void everyEntryFindsItsRun() {
		Random r = new Random(7);
		for (int n = 0; n < 2_000; n++) {
			int runs = 1 + r.nextInt(40), rounding = r.nextInt(3);
			boolean expiry = r.nextBoolean();
			Stats s = new Stats();
			List<Croesus.Entry> list = new ArrayList<>();
			List<Long> times = new ArrayList<>();
			long at = NOW - 30_000;
			for (int i = 0; i < runs; i++) {
				at -= (r.nextInt(12) == 0 ? r.nextInt(600) : 0) * MIN + 170_000 + r.nextInt(240_000);
				if (at < NOW - 71 * H) break;
				String floor = r.nextInt(5) == 0 ? "F7" : "M7";
				RunEntry e = run(at, floor, 3 * MIN, 305, "S+", true);
				s.runLog.addFirst(e);
				boolean direct = r.nextInt(6) == 0; // Truhe gleich im Dungeon geöffnet, fehlt bei Croesus
				if (direct) {
					var c = chest(at + 20_000, floor, 1, "Recombobulator 3000", 1, 10e6);
					c.run = at;
					s.chestLog.add(c);
					continue;
				}
				times.add(at);
				list.add(entry(list.size(), floor, age(NOW - at + r.nextInt(4_000), rounding), expiry ? left(at + 72 * H - NOW) : null, false));
			}
			for (int i = 0; i < list.size(); i++) {
				assertEquals(times.get(i), new Croesus().click(1, list, i, List.of(s), ""), n + ": " + list.get(i));
			}
		}
	}

	private static String age(long ms, int rounding) {
		for (Object[] u : new Object[][]{{DAY, "day"}, {H, "hour"}, {MIN, "min"}, {1000L, "second"}}) {
			long unit = (Long) u[0];
			if (ms < unit) continue;
			long v = rounding == 0 ? ms / unit : Math.round(ms / (double) unit);
			return v + " " + u[1] + (v == 1 ? "" : "s");
		}
		return "0 seconds";
	}

	private static String left(long ms) {
		return ms >= DAY ? ms / DAY + "d " + ms % DAY / H + "h" : ms >= H ? ms / H + "h " + ms % H / MIN + "m" : ms / MIN + "m";
	}

	@Test
	void pageNumber() {
		assertEquals(1, ChestParser.croesusPage("Croesus"));
		assertEquals(1, ChestParser.croesusPage("(1/2) Croesus"));
		assertEquals(2, ChestParser.croesusPage("(2/3) Croesus"));
		assertEquals(0, ChestParser.croesusPage("Catacombs - Floor VII"));
		assertEquals(0, ChestParser.croesusPage("Croesus's Hoard"));
	}

	/** Mort › Catacombs Profile: „Necron Kills“ ist die Zahl der geschafften Runs auf dem Floor. */
	@Test
	void profileMenu() {
		var f7 = FloorMenu.parse("§aThe Catacombs §8- §eFloor VII", List.of("§7Necron Kills: §a1,337§7 (Top §60.52%§7)", "§7Fastest Time: §a04m 05s",
				"§7Best Score: §a317§7 (Top §62.1%§7)", "§7Total Enemies Killed: §a403,000§7 (Top §61%§7)", "§7Most Enemies Killed: §a683§7 (#§b281§7)"));
		assertEquals(new FloorMenu.Floor("F7", 1337), f7);
		// langer Boss-Name umgebrochen, ohne Rang
		assertEquals(new FloorMenu.Floor("M7", 412), FloorMenu.parse("§cMaster Mode The Catacombs §8- §eFloor VII",
				List.of("§7Maxor, Storm, Goldor, Necron and", "§7Wither King Kills: §a412")));
		assertEquals(new FloorMenu.Floor("M3", 25), FloorMenu.parse("Master Mode The Catacombs - Floor III", List.of("The Professor Kills: 25")));
		assertNull(FloorMenu.parse("§aThe Catacombs §8- §eFloor VII", List.of("§7Loading stats...")));
		assertNull(FloorMenu.parse("§aThe Catacombs §8- §eFloor V", List.of("§7Play this floor once to unlock stats", "§7for it!")));
		assertNull(FloorMenu.parse("§aThe Catacombs §8- §eEntrance", List.of("§7The Watcher Kills: §a10")));
		assertNull(FloorMenu.parse("§aGo Back", List.of("§7To Catacombs Gate")));
		assertNull(FloorMenu.parse("§aThe Catacombs §8- §eFloor I", List.of("§7Mobs Killed: §a28", "§7Total Enemies Killed: §a5")));
	}

	/** Ab der bekannten Zahl zählt jeder geschaffte Run eins weiter, vorher bleibt die Nummer unbekannt. */
	@Test
	void recordsCountOn() {
		Records r = new Records();
		assertEquals(0, numbered(r, "M7", true).no);
		r.completions.put("M7", 1337);
		assertEquals(1338, numbered(r, "M7", true).no);
		assertEquals(0, numbered(r, "M7", false).no);
		assertEquals(0, numbered(r, "F7", true).no);
		assertEquals(1339, numbered(r, "M7", true).no);
		assertEquals(Map.of("M7", 1339), r.completions);
	}

	private static RunEntry numbered(Records r, String floor, boolean completed) {
		Run x = new Run();
		x.floor = floor;
		x.completed = completed;
		x.millis = 1;
		r.add(x);
		Stats s = new Stats();
		s.log = true;
		s.add(x);
		return s.runLog.getFirst();
	}
}
