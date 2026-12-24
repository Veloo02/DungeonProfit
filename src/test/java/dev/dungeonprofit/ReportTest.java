package dev.dungeonprofit;

import dev.dungeonprofit.core.Defaults;
import dev.dungeonprofit.core.log.*;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.core.text.Fmt;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ReportTest {
	static final long MIN = 60_000;

	static RunEntry run(long at, String floor, long ms, int score, String rank, boolean ok, Object... splits) {
		RunEntry e = new RunEntry();
		e.at = at;
		e.floor = floor;
		e.ms = ms;
		e.score = score;
		e.rank = rank;
		e.ok = ok;
		for (int i = 0; i < splits.length; i += 2) e.splits.put((String) splits[i], ((Number) splits[i + 1]).longValue());
		return e;
	}

	static ChestEntry chest(long at, String floor, long coins, Object... drops) {
		ChestEntry e = new ChestEntry();
		e.at = at;
		e.floor = floor;
		e.type = "Bedrock";
		e.coins = coins;
		for (int i = 0; i < drops.length; i += 3) {
			var d = new ChestEntry.Drop();
			d.name = (String) drops[i];
			d.amount = (Integer) drops[i + 1];
			d.unpriced = drops[i + 2] == null;
			d.coins = d.unpriced ? 0 : ((Number) drops[i + 2]).doubleValue();
			e.drops.add(d);
		}
		return e;
	}

	static Stats session(long started) {
		Stats s = new Stats();
		s.startedMs = started;
		s.runLog.addAll(List.of(run(started + 5 * MIN, "M7", 5 * MIN, 305, "S+", true, "Maxor", 15_000, "Storm", 40_000),
				run(started + 12 * MIN, "M7", 4 * MIN, 291, "S", true, "Maxor", 13_000), run(started + 20 * MIN, "M7", 2 * MIN, 0, "", false),
				run(started + 30 * MIN, "F7", 6 * MIN, 300, "S+", true, "Necron", 30_000)));
		s.chestLog.addAll(List.of(chest(started + 6 * MIN, "M7", 100, "A", 2, 1000, "B", 5, null), chest(started + 13 * MIN, "M7", 50, "A", 1, 700, "C", 1, 5000),
				chest(started + 31 * MIN, "F7", 1, "B", 1, null)));
		ChestEntry kismet = chest(started + 32 * MIN, "F7", 0);
		kismet.opened = false;
		kismet.kismetCost = 1000;
		s.chestLog.add(kismet);
		s.runMs = 17 * MIN;
		s.downtimeMs = 13 * MIN;
		return s;
	}

	@Test
	void wholeSession() {
		Report r = new Report(List.of(session(1000)), null, 0);
		assertEquals(4, r.runs.size());
		assertEquals(3, r.done.size());
		assertEquals("F7", r.runs.getFirst().floor); // neueste zuerst
		assertEquals(5 * MIN, r.average());
		assertEquals(5 * MIN, r.median());
		assertEquals(4 * MIN, r.best());
		assertEquals(2 / 3.0, r.sPlusRate(), 1e-9);
		assertEquals((305 + 291 + 300) / 3.0, r.averageScore(), 1e-9);
		assertEquals(17 * MIN, r.playedMs);
		assertEquals(30 * MIN, r.totalMs);
		assertEquals(3, r.opened);
		assertEquals(6700, r.loot);
		assertEquals(1151, r.cost());
		assertEquals(1, r.kismets);
		assertEquals(0, r.keys);
		assertEquals(5549 / 3.0, r.perChest(), 1e-9);
		assertEquals(5549 * 60 / 17.0, r.perHour(false), 1e-6);
		assertEquals(5549 * 2, r.perHour(true), 1e-6);
		assertEquals(List.of("C 1", "A 3", "B 6"), r.drops().stream().map(d -> d.name() + " " + d.amount()).toList());
		assertFalse(r.drops().getLast().priced());
	}

	@Test
	void filters() {
		List<Stats> two = List.of(session(100 * MIN), session(0));
		Report m7 = new Report(two, "M7", 0);
		assertEquals(4, m7.done.size());
		assertEquals(4, m7.opened);
		assertEquals(2 * 11 * MIN, m7.playedMs); // nur M7: Summe der Run-Zeiten samt gescheitertem
		assertEquals(4 * MIN + 30_000, m7.median());
		Report late = new Report(two, null, 100 * MIN);
		assertEquals(1, late.sessions.size());
		assertEquals(17 * MIN, late.playedMs);
		Report part = new Report(two, null, 110 * MIN);
		assertEquals(3, part.runs.size());
		assertEquals(12 * MIN, part.playedMs);
		assertEquals(List.of("M7", "F7"), Report.floors(two));
	}

	@Test
	void splitsPerFloor() {
		Report r = new Report(List.of(session(0)), null, 0);
		assertEquals("F7", r.splitFloor());
		assertEquals(List.of(new Report.Split("Necron", 30_000, 30_000)), r.splits("F7"));
		assertEquals(List.of(new Report.Split("Maxor", 14_000, 13_000), new Report.Split("Storm", 40_000, 40_000)), r.splits("M7"));
	}

	/** Kommt nur in einer von Hand verstellten Datei vor: ein Run ohne Floor darf das Fenster nicht schließen. */
	@Test
	void runWithoutFloor() {
		Stats s = session(0);
		s.runLog.add(run(40 * MIN, null, 5 * MIN, 300, "S+", true, "Maxor", 15_000));
		Report r = new Report(List.of(s), null, 0);
		assertEquals(4, r.done.size());
		assertEquals("F7", r.splitFloor());
		assertNull(new Report(List.of(s), null, 40 * MIN).splitFloor());
	}

	@Test
	void emptyIsHarmless() {
		Report r = new Report(List.of(new Stats()), null, 0);
		assertTrue(r.sessions.isEmpty() && r.drops().isEmpty() && r.splits("M7").isEmpty());
		assertNull(r.splitFloor());
		assertEquals(-1, r.average());
		assertEquals(-1, r.median());
		assertEquals(-1, r.best());
		assertTrue(Double.isNaN(r.perChest()) && Double.isNaN(r.perHour(true)) && Double.isNaN(r.sPlusRate()) && Double.isNaN(r.averageScore()));
	}

	@Test
	void formats() {
		assertEquals("25.2s", Fmt.split(25_200));
		assertEquals("1:24.4", Fmt.split(84_420));
		assertEquals("1:00.0", Fmt.split(59_960));
		assertEquals("+278M", Fmt.signed(278e6));
		assertEquals("-990.9k", Fmt.signed(-990_900));
		assertEquals("0", Fmt.signed(0));
		assertEquals("now", Fmt.age(59_000));
		assertEquals("59m", Fmt.age(59 * MIN));
		assertEquals("23h", Fmt.age(23 * 60 * MIN));
		assertEquals("2d", Fmt.age(49 * 60 * MIN));
	}

	/** Von Hand verstellte Datei: null in Listen und Feldern darf nichts abstürzen lassen. */
	@Test
	void brokenLogIsRepaired() {
		Stats s = Defaults.fill(new com.google.gson.Gson().fromJson("{\"runLog\":[null,{\"floor\":\"M7\",\"ok\":true,\"ms\":5,\"splits\":null}],"
				+ "\"chestLog\":[{\"type\":\"Gold\",\"drops\":null},null,{\"type\":null,\"drops\":[{\"name\":null,\"amount\":1},{\"name\":null,\"amount\":1}]}],\"xp\":null,\"floors\":{\"M7\":null}}", Stats.class));
		assertEquals(1, s.runLog.size());
		assertEquals(2, s.chestLog.size());
		assertTrue(s.floors.isEmpty());
		Report r = new Report(List.of(s), null, 0);
		assertEquals(1, r.done.size());
		assertNull(r.splitFloor());
		assertEquals("?", r.drops().getFirst().name());
		assertEquals(2, r.drops().getFirst().amount());
	}

	@Test
	void rareDropsAndMates() {
		Stats s = session(0);
		s.chestLog.add(chest(7 * MIN, "M7", 1, "Handle", 2, 800e6, "Essence", 5000, 20e6));
		s.runLog.get(0).party.putAll(Map.of("Anna", dev.dungeonprofit.core.rtca.DungeonClass.MAGE, "Ben", dev.dungeonprofit.core.rtca.DungeonClass.TANK));
		s.runLog.get(1).party.put("Ben", dev.dungeonprofit.core.rtca.DungeonClass.ARCHER);
		s.runLog.get(2).party.put("Cem", dev.dungeonprofit.core.rtca.DungeonClass.ARCHER); // gescheiterter Run
		Report r = new Report(List.of(s), null, 0);
		assertEquals(1, r.rare(10e6).size()); // 5000 Essence sind zusammen teuer, aber nicht selten
		assertEquals("Handle", r.rare(10e6).getFirst().drop().name);
		assertEquals(2, r.rare(10e6).getFirst().runsAgo());
		assertEquals(List.of("Ben 2 270000", "Anna 1 300000"), r.mates().stream().map(m -> m.name() + " " + m.runs().size() + " " + m.average()).toList());
	}

	@Test
	void groups() {
		Stats s = session(0);
		s.runLog.get(0).played = dev.dungeonprofit.core.rtca.DungeonClass.HEALER;
		s.runLog.get(1).played = dev.dungeonprofit.core.rtca.DungeonClass.MAGE;
		s.chestLog.get(1).type = "Obsidian";
		Report r = new Report(List.of(s), null, 0);
		assertEquals(List.of("M7 2 0.5", "F7 1 1.0"), r.byFloor().stream().map(g -> g.name() + " " + g.runs().size() + " " + g.sPlusRate()).toList());
		assertEquals(List.of("Healer 300000", "Mage 240000"), r.byClass().stream().map(g -> g.name() + " " + g.average()).toList());
		// Bedrock: 1000 − 100 und 0 − 1; Obsidian: 5700 − 50. Das Kismet ohne Kauf ist keine Truhe
		assertEquals(List.of(new Report.Kind("Obsidian", 1, 5650), new Report.Kind("Bedrock", 2, 899)), r.kinds());
	}

	/** Eine Wood-Truhe ist umsonst und nie ein Verlust: das Kismet auf Bedrock davor steht extra. */
	@Test
	void kismetIsShownApartFromTheChest() {
		Stats s = session(0);
		ChestEntry wood = chest(8 * MIN, "M7", 0, "Essence", 40, 91_000);
		wood.type = "Wood";
		wood.key = true;
		wood.keyCost = 1_000;
		wood.kismetCost = 1_500_000;
		s.chestLog.add(wood);
		assertEquals(90_000, wood.ownProfit());
		assertEquals(-1_410_000, wood.profit());
		Report r = new Report(List.of(s), null, 0);
		assertEquals(new Report.Kind("Wood", 1, 90_000), r.kinds().getFirst());
		assertEquals(2, r.kismets);
		double chests = r.kinds().stream().mapToDouble(Report.Kind::profit).sum();
		assertEquals(r.profit(), chests - r.kismetCoins, 1e-6);
	}
}
