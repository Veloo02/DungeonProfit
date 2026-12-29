package dev.dungeonprofit;

import dev.dungeonprofit.core.run.Area;
import dev.dungeonprofit.core.run.RunLines;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dev.dungeonprofit.TrackerTest.*;
import static org.junit.jupiter.api.Assertions.*;

/** Ort aus der Sidebar: Dungeon, Dungeon Hub oder anderswo. */
class AreaTest {
	final Area a = new Area();

	void at(boolean dungeon, boolean hub, List<String> sidebar) {
		a.onSidebar(sidebar);
		assertEquals(dungeon + " " + hub + " " + (dungeon || hub), a.dungeon() + " " + a.hub() + " " + a.here(), sidebar.toString());
	}

	@Test
	void readsPlaceAndServer() {
		at(true, false, M7);
		assertEquals("M7 m12AB", a.floor() + " " + a.server());
		at(false, true, HUB);
		assertEquals("null m99Z", a.floor() + " " + a.server());
		at(false, true, List.of("⏣ Catacombs Entrance"));
		at(false, true, List.of("⏣ Forgotten Skull"));
		at(false, false, ISLAND);
	}

	/** Ein Dungeon ist eine eigene Welt: Er bleibt es, auch wenn die Ortszeile fehlt oder die Sidebar kurz weg ist. */
	@Test
	void dungeonLastsUntilTheWorldChanges() {
		at(true, false, M7);
		at(true, false, DRAGONS);
		assertNull(a.floor()); // nur der Ort ist gemerkt, der Floor steht gerade nicht da
		at(true, false, List.of());
		a.onWorldChange();
		at(false, false, List.of());
		at(false, false, DRAGONS); // allein beweisen diese Zeilen nichts
	}

	/** Steht ein anderer Ort da, gilt der, auch ohne gemeldeten Weltwechsel. */
	@Test
	void anotherPlaceWins() {
		at(true, false, M7);
		at(false, false, ISLAND);
		at(false, false, DRAGONS);
		at(true, false, M7);
		at(false, true, HUB);
		at(false, false, List.of());
	}

	/** Die Warteschlange nennt den Floor schon im Hub. */
	@Test
	void queueIsNotThePlace() {
		assertNull(RunLines.floor("Queued: The Catacombs (M7)"));
		at(false, true, List.of("12/29/26 m99Z", "⏣ Dungeon Hub", "Queued: The Catacombs (M7)"));
		assertNull(a.floor());
		at(false, false, List.of("12/29/26 m31C", "⏣ Your Island", "Queued: The Catacombs (M7)"));
	}
}
