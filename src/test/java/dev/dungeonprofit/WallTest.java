package dev.dungeonprofit;

import dev.dungeonprofit.core.log.*;
import dev.dungeonprofit.core.run.Stats;
import org.junit.jupiter.api.Test;

import java.util.*;

import static dev.dungeonprofit.ReportTest.*;
import static org.junit.jupiter.api.Assertions.*;

/** Drop-Wand: Run-Nummer, Reroll, „vor N Runs“, Schnitt und Zählung. */
class WallTest {
	static final double HANDLE = 409e6;

	/** Geschaffte Runs auf dem Floor, alle fünf Minuten einer, der erste bei {@code first}. */
	static Stats runs(String floor, long first, int n) {
		Stats s = new Stats();
		for (int i = 0; i < n; i++) s.runLog.add(run(first + i * 5 * MIN, floor, 4 * MIN, 305, "S+", true));
		return s;
	}

	/** Truhe eine Minute nach dem Run Nummer {@code i} (ab 0). */
	static ChestEntry after(Stats s, int i, String item, double coins) {
		RunEntry r = s.runLog.get(i);
		ChestEntry e = chest(r.at + MIN, r.floor, 1, item, 1, coins);
		s.chestLog.add(e);
		return e;
	}

	static Wall wall(Stats s, Map<String, Integer> totals) {
		return new Wall(List.of(s), totals, "", null, 0);
	}

	static Wall.Count count(Wall w, String name) {
		return w.counts.stream().filter(c -> c.item().name().equals(name)).findFirst().orElse(null);
	}

	/** Das Schild: Nummer des Runs laut Hypixel-Gesamtzahl, Drop, Reroll und wie lange es her ist. */
	@Test
	void signShowsRunDropAndReroll() {
		Stats s = runs("M7", 0, 10);
		after(s, 2, "Implosion", 179e6);
		after(s, 7, "Necron's Handle", HANDLE).rerolled = true;
		after(s, 8, "Recombobulator 3000", 10e6);
		Wall w = wall(s, Map.of("M7", 1337));
		assertEquals(List.of("Necron's Handle 1335 true 3", "Implosion 1330 false 8"), w.signs.stream()
				.map(x -> x.drop().name + " " + x.number() + " " + x.chest().rerolled + " " + x.ago()).toList());
		assertEquals(10, w.runs);
		assertTrue(w.uncounted.isEmpty());
	}

	/** Fall des Nutzers (29.12.2026): Drop in Run 1138, danach 1139 bis 1142. Das ist „vor 5 Runs“, der Run des Drops zählt mit wie in der Liste bei Croesus. */
	@Test
	void theRunOfTheDropCounts() {
		Stats s = runs("M7", 0, 10);
		after(s, 5, "Fifth Master Star", 105e6);
		Wall w = wall(s, Map.of("M7", 1142));
		assertEquals(1138, w.signs.getFirst().number());
		assertEquals(5, w.signs.getFirst().ago());
		assertEquals(5, count(w, "Fifth Master Star").ago());
		after(s, 9, "Implosion", 179e6);
		assertEquals(1, count(wall(s, Map.of("M7", 1142)), "Implosion").ago()); // gerade eben
	}

	/** Ohne die Zahl von Hypixel zählt die Nummer ab dem ersten mitgeschriebenen Run, das Fenster sagt es dazu. */
	@Test
	void withoutTotalItCountsLoggedRuns() {
		Stats s = runs("M7", 0, 10);
		after(s, 2, "Implosion", 179e6);
		Wall w = wall(s, Map.of());
		assertEquals(3, w.signs.getFirst().number());
		assertEquals(Set.of("M7"), w.uncounted);
	}

	/** Neue Runs kennen ihre Nummer; Runs ohne Mod dazwischen verschieben ältere Schilder nicht. */
	@Test
	void ownNumberBeatsCountingBack() {
		Stats s = runs("M7", 0, 6);
		s.runLog.get(3).no = 1000;
		s.runLog.get(4).no = 1051; // dazwischen 50 Runs ohne Mod
		s.runLog.get(5).no = 1052;
		for (int i : new int[]{1, 3, 5}) after(s, i, "Shadow Warp", 170e6);
		assertEquals(List.of(1052, 1000, 998), wall(s, Map.of("M7", 1052)).signs.stream().map(Wall.Sign::number).toList());
		// Gesamtzahl verloren (records.json gelöscht): die bekannten Nummern bleiben
		Wall other = wall(s, Map.of());
		assertEquals(List.of(1052, 1000, 998), other.signs.stream().map(Wall.Sign::number).toList());
		assertTrue(other.uncounted.isEmpty());
		// mit /dgp runs auf eine kleinere Zahl berichtigt
		assertEquals(List.of(500, 498, 496), wall(s, Map.of("M7", 500)).signs.stream().map(Wall.Sign::number).toList());
	}

	/** Jedes SkyBlock-Profil hat seine eigene Zählung, im Protokoll stehen sie durcheinander. */
	@Test
	void eachProfileHasItsOwnNumbers() {
		Stats s = runs("M7", 0, 6); // 0 und 1 von vor 0.5.0
		for (int i = 2; i < 6; i++) {
			s.runLog.get(i).profile = i < 4 ? "Kiwi" : "Lime";
			s.runLog.get(i).no = i < 4 ? 47 + i : 1332 + i;
		}
		for (int i : new int[]{1, 3, 5}) after(s, i, "Shadow Warp", 170e6);
		assertEquals(List.of(1337, 50, 1335), numbers(s, Map.of("M7", 1337), "Lime"));
		assertEquals(List.of(1337, 50, 48), numbers(s, Map.of("M7", 50), "Kiwi")); // alte ohne Angabe zählen zum aktuellen
		// drittes Profil ohne Gesamtzahl: nur seine eigenen sind gezählt
		assertEquals(List.of(1337, 50, 2), numbers(s, Map.of(), "Mango"));
		assertEquals(Set.of("M7"), new Wall(List.of(s), Map.of(), "Mango", null, 0).uncounted);
	}

	/** Auf einem anderen Profil nie bei Mort nachgesehen: keine Nummer, und der Hinweis hülfe hier nicht. */
	@Test
	void otherProfileWithoutTotalHasNoNumber() {
		Stats s = runs("M7", 0, 4);
		s.runLog.get(1).profile = s.runLog.get(2).profile = "Kiwi";
		for (int i : new int[]{0, 2, 3}) after(s, i, "Shadow Warp", 170e6);
		assertEquals(List.of(1337, 0, 1336), numbers(s, Map.of("M7", 1337), "Lime"));
		Wall w = new Wall(List.of(s), Map.of("M7", 1337), "Lime", null, 0);
		assertTrue(w.uncounted.isEmpty());
		assertEquals(List.of(1, 2, 4), w.signs.stream().map(Wall.Sign::ago).toList()); // „vor N Runs“ zählt alle
		// dort selbst: ab dem ersten mitgeschriebenen gezählt, mit Hinweis
		s.runLog.get(0).profile = s.runLog.get(3).profile = "Lime";
		assertEquals(List.of(0, 2, 0), numbers(s, Map.of(), "Kiwi"));
		assertEquals(Set.of("M7"), new Wall(List.of(s), Map.of(), "Kiwi", null, 0).uncounted);
	}

	static List<Integer> numbers(Stats s, Map<String, Integer> totals, String profile) {
		return new Wall(List.of(s), totals, profile, null, 0).signs.stream().map(Wall.Sign::number).toList();
	}

	/** Mehr mitgeschriebene Runs als Gesamtzahl: lieber keine Nummer als eine falsche. */
	@Test
	void numbersNeverGoBelowOne() {
		Stats s = runs("M7", 0, 10);
		after(s, 1, "Implosion", 179e6);
		assertEquals(0, wall(s, Map.of("M7", 4)).signs.getFirst().number());
	}

	/** Bei Croesus angeklickt: der Run steht fest. Sonst gilt der letzte vor dem Kauf, und das Schild sagt, dass es geschätzt ist. */
	@Test
	void chestBelongsToItsRun() {
		Stats s = runs("M7", 0, 20);
		ChestEntry old = after(s, 19, "Wither Shield", 173e6), guess = after(s, 19, "Implosion", 179e6);
		old.run = s.runLog.get(4).at;
		Wall w = wall(s, Map.of("M7", 100));
		assertEquals(List.of("Implosion 100 false 1", "Wither Shield 85 true 16"), w.signs.stream()
				.map(x -> x.drop().name + " " + x.number() + " " + x.exact() + " " + x.ago()).toList()); // nach Runs sortiert, nicht nach dem Kauf
		assertSame(s.runLog.get(4), w.signs.getLast().run());
		assertSame(guess, w.signs.getFirst().chest());
		// der Run selbst ist nicht mehr im Protokoll: der letzte davor, geschätzt
		s.runLog.remove(4);
		Wall.Sign x = wall(s, Map.of("M7", 100)).signs.getLast();
		assertFalse(x.exact());
		assertSame(s.runLog.get(3), x.run());
	}

	@Test
	void chestWithoutAnyRun() {
		Stats s = new Stats();
		s.chestLog.add(chest(5, "M7", 1, "Implosion", 1, 179e6));
		s.chestLog.add(chest(6, null, 1, "Shadow Warp", 1, 170e6));
		Wall w = wall(s, Map.of("M7", 100));
		assertEquals(2, w.signs.size());
		for (Wall.Sign x : w.signs) {
			assertNull(x.run());
			assertEquals(0, x.number());
			assertEquals(1, x.ago());
		}
	}

	/** „5 Handle, 3 Implosion …“, „letztes vor N Runs“ und Runs je Stück. */
	@Test
	void counts() {
		Stats s = runs("M7", 0, 40);
		after(s, 5, "Necron's Handle", HANDLE);
		after(s, 17, "Shiny Necron's Handle", 2 * HANDLE);
		after(s, 20, "Wither Shield", 173e6).drops.getFirst().amount = 2; // Archfiend-Helm: verdoppelt
		Wall w = wall(s, Map.of());
		Wall.Count h = count(w, "Necron's Handle"), shield = count(w, "Wither Shield"), implosion = count(w, "Implosion");
		assertEquals(2, h.count());
		assertEquals(1, h.shiny());
		assertEquals(23, h.ago());
		assertEquals(40, h.runs());
		assertEquals(20, h.every());
		assertEquals(3 * HANDLE, h.coins(), 1);
		assertEquals(2, shield.count());
		assertEquals(20, shield.every());
		assertEquals(0, implosion.count());
		assertEquals(-1, implosion.ago());
		assertEquals(-1, implosion.every());
		// Reihenfolge wie gewünscht: Handle, Scrolls, Claymore, Stern, Dye
		assertEquals(List.of("Necron's Handle", "Implosion", "Wither Shield", "Shadow Warp", "Dark Claymore", "Fifth Master Star", "Necron Dye"),
				w.counts.stream().map(c -> c.item().name()).limit(7).toList());
		assertNull(count(w, "Livid Dye")); // gibt es nur auf M5
		assertTrue(w.signs.get(1).shiny());
		assertFalse(w.signs.get(2).shiny());
	}

	/** Gezählt werden nur Runs, in denen es den Drop gibt: Handle auf F7 und M7, Fifth Master Star nur auf M7. */
	@Test
	void onlyFloorsWithTheDropCount() {
		Stats m7 = runs("M7", 0, 10), f7 = runs("F7", 1000 * MIN, 5), m5 = runs("M5", 2000 * MIN, 30);
		after(m7, 8, "Necron's Handle", HANDLE);
		after(m7, 8, "Fifth Master Star", 105e6);
		after(m5, 28, "Livid Dye", 43e6);
		List<Stats> all = List.of(m5, f7, m7);
		Wall w = new Wall(all, Map.of(), "", null, 0);
		assertEquals(7, count(w, "Necron's Handle").ago());
		assertEquals(15, count(w, "Necron's Handle").runs());
		assertEquals(2, count(w, "Fifth Master Star").ago());
		assertEquals(2, count(w, "Livid Dye").ago());
		assertEquals(30, count(w, "Livid Dye").runs());
		assertNull(count(w, "First Master Star")); // nie auf M3 gewesen
		Wall only = new Wall(all, Map.of(), "", "M7", 0);
		assertEquals(2, count(only, "Necron's Handle").ago());
		assertEquals(10, only.runs);
		assertEquals(2, only.signs.size());
		assertEquals(Set.of("M7"), only.uncounted);
	}

	/** Zeitraum: Schilder, Zahl und Schnitt daraus, „vor N Runs“ und die Nummern bleiben wahr. */
	@Test
	void rangeKeepsNumbersAndAge() {
		Stats s = runs("M7", 0, 20);
		after(s, 3, "Necron's Handle", HANDLE);
		after(s, 15, "Implosion", 179e6);
		Wall w = new Wall(List.of(s), Map.of("M7", 1337), "", null, s.runLog.get(10).at);
		assertEquals(1, w.signs.size());
		assertEquals(1333, w.signs.getFirst().number());
		assertEquals(10, w.runs);
		Wall.Count h = count(w, "Necron's Handle");
		assertEquals(0, h.count());
		assertEquals(10, h.runs());
		assertEquals(17, h.ago());
		// genau auf der Kante gehört dazu; ein unbekannter Drop davor bekommt keine leere Zeile
		after(s, 1, "Wither Relic", 80e6);
		w = new Wall(List.of(s), Map.of(), "", null, s.chestLog.get(1).at);
		assertEquals(1, w.signs.size());
		assertNull(count(w, "Wither Relic"));
	}

	/** Neue, hier unbekannte Drops fehlen nicht, wenn sie teuer genug sind; Essence im Stapel zählt nie. */
	@Test
	void unknownDropsNeedAPrice() {
		Stats s = runs("M7", 0, 3);
		after(s, 0, "Wither Relic", 80e6).drops.getFirst().color = 0xFF55FFFF;
		after(s, 1, "Recombobulator 3000", 10e6);
		after(s, 2, "Wither Essence", 90e6).drops.getFirst().amount = 40_000;
		Wall w = wall(s, Map.of());
		assertEquals(1, w.signs.size());
		assertEquals(0xFF55FFFF, w.signs.getFirst().item().color());
		assertEquals(1, count(w, "Wither Relic").count());
		assertEquals(3, count(w, "Wither Relic").every());
	}

	/** Handle ohne bekannten Preis ist trotzdem einer; er ist dann nicht „0“ wert. */
	@Test
	void knownDropsNeedNoPrice() {
		Stats s = runs("M7", 0, 3);
		s.chestLog.add(chest(6 * MIN, "M7", 1, "Necron's Handle", 1, null));
		after(s, 2, "Implosion", 179e6);
		Wall w = wall(s, Map.of());
		assertEquals(2, w.signs.size());
		assertFalse(count(w, "Necron's Handle").priced());
		assertTrue(count(w, "Implosion").priced());
		after(s, 2, "Necron's Handle", HANDLE);
		assertFalse(count(wall(s, Map.of()), "Necron's Handle").priced()); // einer von zweien
	}

	/** Gescheiterte Runs zählen bei Hypixel nicht und hier auch nicht. */
	@Test
	void failedRunsDoNotCount() {
		Stats s = runs("M7", 0, 5);
		after(s, 1, "Implosion", 179e6);
		s.runLog.get(3).ok = false;
		Wall w = wall(s, Map.of("M7", 50));
		assertEquals(3, w.signs.getFirst().ago());
		assertEquals(48, w.signs.getFirst().number());
		assertEquals(4, w.runs);
	}

	/** Vom Archfiend-Helm gelöscht (Anzahl 0): kein Schild. */
	@Test
	void deletedDropIsNoDrop() {
		Stats s = runs("M7", 0, 3);
		after(s, 1, "Necron's Handle", 0).drops.getFirst().amount = 0;
		Wall w = wall(s, Map.of());
		assertTrue(w.signs.isEmpty());
		assertEquals(-1, count(w, "Necron's Handle").ago());
	}

	/** Truhe von einem Floor, auf dem es noch keinen mitgeschriebenen Run gibt: gezählt, aber ohne „1 in 0“. */
	@Test
	void dropWithoutRunsHasNoAverage() {
		Stats s = runs("M7", 0, 3);
		s.runLog.get(1).floor = null; // Floor nie gesehen: stört nicht
		s.chestLog.add(chest(100 * MIN, "M5", 1, "Livid Dye", 1, 43e6));
		Wall w = wall(s, Map.of());
		assertEquals(2, w.runs);
		assertEquals(1, count(w, "Livid Dye").count());
		assertEquals(0, count(w, "Livid Dye").runs());
		assertEquals(-1, count(w, "Livid Dye").every());
	}

	/** Der Schnitt ist gerundet und nie „1 in 0“. */
	@Test
	void averageIsRounded() {
		Stats s = runs("M7", 0, 11);
		for (int i = 0; i < 4; i++) after(s, i, "Shadow Warp", 170e6);
		for (int i = 0; i < 30; i++) after(s, 5, "Implosion", 179e6);
		Wall w = wall(s, Map.of());
		assertEquals(3, count(w, "Shadow Warp").every());
		assertEquals(1, count(w, "Implosion").every());
	}

	/** Der Hinweis nennt den Floor mit Schild und den zuletzt gespielten, auch ohne Schild. */
	@Test
	void hintNeedsNoSign() {
		Stats f7 = runs("F7", 0, 3), m7 = runs("M7", 100 * MIN, 3);
		assertEquals(Set.of("M7"), new Wall(List.of(m7, f7), Map.of(), "", null, 0).uncounted);
		after(f7, 1, "Implosion", 179e6);
		assertEquals(List.of("M7", "F7"), List.copyOf(new Wall(List.of(m7, f7), Map.of(), "", null, 0).uncounted));
		assertEquals(Set.of("F7"), new Wall(List.of(m7, f7), Map.of("M7", 9), "", null, 0).uncounted);
		assertTrue(new Wall(List.of(), Map.of(), "", null, 0).uncounted.isEmpty());
	}

	/** Neueste Runs ohne Nummer (Profil gewechselt): sie zählen von der letzten bekannten weiter. */
	@Test
	void runsAfterTheLastKnownNumber() {
		Stats s = runs("M7", 0, 5);
		s.runLog.get(2).no = 100;
		after(s, 4, "Implosion", 179e6);
		after(s, 1, "Shadow Warp", 170e6);
		assertEquals(List.of(102, 99), wall(s, Map.of()).signs.stream().map(Wall.Sign::number).toList());
	}

	/** Vermuteter Run: „vor N Runs“ zählt ab diesem Run, also auch einen F7 zwischen ihm und dem Kauf. */
	@Test
	void guessedRunCountsFromTheRun() {
		Stats m7 = runs("M7", 0, 3), f7 = runs("F7", 20 * MIN, 1);
		m7.chestLog.add(chest(30 * MIN, "M7", 1, "Necron's Handle", 1, HANDLE));
		Wall.Sign x = new Wall(List.of(f7, m7), Map.of(), "", null, 0).signs.getFirst();
		assertFalse(x.exact());
		assertEquals(2, x.ago());
	}

	/** Jedes Schild ist beschriftbar, und die Namen passen zu dem, was wirklich in den Truhen steht. */
	@Test
	void itemListIsConsistent() throws Exception {
		Set<String> known = new HashSet<>();
		for (RngItem i : RngItem.KNOWN) {
			assertTrue(known.add(i.name()), i.name());
			assertFalse(i.floors().isEmpty(), i.name());
			for (String f : i.floors()) assertTrue(f.matches("[FM][1-7]"), f);
			assertTrue(i.label().length() <= 16, i.label());
			assertEquals(0xFF, i.color() >>> 24);
		}
		Set<String> real = new HashSet<>();
		try (var in = Objects.requireNonNull(getClass().getResourceAsStream("/drops.tsv"))) {
			for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) real.add(line.split("\t")[0]);
		}
		for (RngItem i : RngItem.KNOWN) assertTrue(real.contains(i.name()), i.name() + " steht nicht in der Namensliste");
	}
}
