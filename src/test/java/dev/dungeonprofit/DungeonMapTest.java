package dev.dungeonprofit;

import dev.dungeonprofit.core.run.DungeonMap;
import dev.dungeonprofit.core.run.DungeonMap.Room;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static dev.dungeonprofit.MapCanvas.*;
import static org.junit.jupiter.api.Assertions.*;

/** Karte aus Slot 9: Trap, Gelb und Blood finden, egal wo sie liegen. */
class DungeonMapTest {
	/** {Spalten, Reihen, Kantenlänge, linker Rand, oberer Rand} der Dungeon-Größen */
	private static final int[][] GRIDS = {{6, 6, 16, 5, 5}, {6, 5, 16, 5, 16}, {5, 5, 18, 11, 11}, {4, 5, 18, 22, 11}, {4, 4, 18, 22, 22}};

	private static DungeonMap read(MapCanvas m) {
		return DungeonMap.read(m.colors);
	}

	/** Jeder Dungeon ist anders gebaut: alle Größen, die Räume an zufälligen Stellen, Türen kreuz und quer. */
	@Test
	void roomsAreFoundWhereverTheyAre() {
		Random r = new Random(5);
		for (int i = 0; i < 2_000; i++) {
			int[] g = GRIDS[i % GRIDS.length];
			MapCanvas m = new MapCanvas(g[2], g[3], g[4]).clutter(g[0], g[1], r);
			List<Integer> spots = new ArrayList<>();
			for (int k = 0; k < g[0] * g[1]; k++) spots.add(k);
			Collections.shuffle(spots, r);
			Room[] want = new Room[3];
			int seen = 0;
			for (int k = 0; k < spots.size(); k++) {
				int col = spots.get(k) % g[0], row = spots.get(k) / g[0];
				int color = k == 0 ? ENTRANCE : k <= 3 ? new int[]{TRAP, YELLOW, BLOOD}[k - 1] : k == 4 ? FAIRY : k < 8 ? PUZZLE : NORMAL;
				int state = k == 0 ? 1 : r.nextInt(5); // 0 = nichts zu sehen, 1 = offen, 2 = weiß, 3 = grün, 4 = noch zu
				if (k >= 1 && k <= 3) want[k - 1] = state == 0 || state == 4 ? Room.UNSEEN : state == 1 ? Room.OPEN : Room.DONE;
				if (state == 0) continue;
				if (state == 4) {
					m.closed(col, row);
					continue;
				}
				seen++;
				m.room(col, row, color);
				if (state > 1) m.mark(col, row, state == 2 ? WHITE : GREEN);
			}
			assertEquals(new DungeonMap(want[0], want[1], want[2], seen), read(m), "Karte " + i);
		}
	}

	/** Ein gescheitertes Puzzle bekommt ein rotes Kreuz, ein Raum über mehrere Felder nur einen Haken; beides ändert an den drei Räumen nichts. */
	@Test
	void otherRoomsDoNotMatter() {
		MapCanvas m = big().room(0, 5, ENTRANCE).room(1, 5, PUZZLE).mark(1, 5, RED).room(2, 2, NORMAL).joinRight(2, 2, NORMAL).room(3, 2, NORMAL)
				.joinDown(2, 2, NORMAL).room(2, 3, NORMAL).mark(2, 2, GREEN).room(4, 4, TRAP).room(5, 5, YELLOW).mark(5, 5, WHITE);
		assertEquals(new DungeonMap(Room.OPEN, Room.DONE, Room.UNSEEN, 7), read(m));
	}

	/** Türen neben dem Eingang haben seine Höhe nicht: das Raster bleibt. */
	@Test
	void doorsAtTheEntrance() {
		MapCanvas m = big().room(2, 0, ENTRANCE).doorRight(2, 0, ENTRANCE).doorDown(2, 0, ENTRANCE).room(3, 0, TRAP).room(2, 1, YELLOW).mark(2, 1, GREEN);
		assertEquals(new DungeonMap(Room.OPEN, Room.DONE, Room.UNSEEN, 3), read(m));
	}

	/** Im Dump steht das ganze Bild, damit sich ein Fehler nachstellen lässt. */
	@Test
	void textForTheDump() {
		String[] l = DungeonMap.text(big().room(0, 0, ENTRANCE).room(1, 0, YELLOW).colors).split("\n");
		assertEquals("A=0 B=30 C=74 ", l[0]);
		assertEquals("0-4 " + "A".repeat(128), l[1]);
		assertEquals("5-20 " + "A".repeat(5) + "B".repeat(16) + "A".repeat(4) + "C".repeat(16) + "A".repeat(87), l[2]);
		assertEquals("21-127 " + "A".repeat(128), l[3]);
		assertEquals(4, l.length);
	}

	/** Leere Karte, einfarbig, Rauschen, falsche Größe, ein fremdes Bild: keine Dungeon-Karte. Am Ende des Runs kann dort ein anderes Bild liegen. */
	@Test
	void otherPictures() {
		assertNull(DungeonMap.read(null));
		assertNull(DungeonMap.read(new byte[0]));
		assertNull(DungeonMap.read(new byte[100]));
		assertNull(DungeonMap.read(new byte[128 * 128]));
		for (int color = -128; color < 128; color++) {
			byte[] one = new byte[128 * 128];
			java.util.Arrays.fill(one, (byte) color);
			assertNull(DungeonMap.read(one), "Farbe " + color);
		}
		Random r = new Random(1);
		for (int i = 0; i < 200; i++) {
			byte[] noise = new byte[128 * 128];
			r.nextBytes(noise);
			assertNull(DungeonMap.read(noise));
			// grünes Quadrat irgendwo in einem fremden Bild
			MapCanvas m = new MapCanvas(16, r.nextInt(20), r.nextInt(20));
			System.arraycopy(noise, 0, m.colors, 0, noise.length);
			assertNull(read(m.room(r.nextInt(5), r.nextInt(5), ENTRANCE)));
		}
	}
}
