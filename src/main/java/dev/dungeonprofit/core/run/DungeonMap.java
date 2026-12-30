package dev.dungeonprofit.core.run;

import java.util.ArrayList;
import java.util.List;

/**
 * Die Karte aus Hotbar-Slot 9: 128×128 Farbwerte, genau das Bild, das der Spieler dort sieht. Jeder Raum ist aus Quadraten in seiner Farbe
 * gezeichnet, geschafft ist er mit einem weißen oder grünen Haken. Jede Karte ist anders gebaut; wo das Raster anfängt und wie groß es ist,
 * verrät der grüne Eingang. Gesucht werden nur die Räume, die es einmal gibt und die nur ein Feld groß sind.
 *
 * @param seen Felder, deren Raum schon zu erkennen ist, samt Eingang (graue mit Fragezeichen nicht)
 */
public record DungeonMap(Room trap, Room yellow, Room blood, int seen) {
	public enum Room {UNSEEN, OPEN, DONE}

	/** Breite und Höhe in Pixeln */
	public static final int SIZE = 128;
	private static final int ENTRANCE = 30, BLOOD = 18, TRAP = 62, NORMAL = 63, PUZZLE = 66, YELLOW = 74, FAIRY = 82, RARE = 34, CLOSED = 85;
	private static final int WHITE = 34, GREEN = 30;
	/** Lücke zwischen zwei Feldern; bis zu diesem Abstand vom Rand steht kein Haken */
	private static final int GAP = 4, EDGE = 3;
	/** So lang ist nur eine Reihe Pixel des Eingangs, kein Haken und keine Tür */
	private static final int MIN_ROOM = 14, MAX_ROOM = 22;

	/** @param c Farbwerte zeilenweise, null = keine Karte. @return null, wenn es keine Dungeon-Karte ist (am Ende kann dort ein anderes Bild liegen) */
	public static DungeonMap read(byte[] c) {
		if (c == null || c.length != SIZE * SIZE) return null;
		int entrance = entrance(c);
		if (entrance < 0) return null;
		int size = run(c, entrance), step = size + GAP;
		Room trap = Room.UNSEEN, yellow = Room.UNSEEN, blood = Room.UNSEEN;
		int seen = 0, wrong = 0;
		for (int y = entrance / SIZE % step; y + size <= SIZE; y += step)
			for (int x = entrance % SIZE % step; x + size <= SIZE; x += step) {
				int at = y * SIZE + x, color = c[at];
				if (!square(c, at, size)) {
					wrong++;
					continue;
				}
				switch (color) {
					case 0, CLOSED -> {
						continue;
					}
					case TRAP -> trap = state(c, at, size);
					case YELLOW -> yellow = state(c, at, size);
					case BLOOD -> blood = state(c, at, size);
					case ENTRANCE, NORMAL, PUZZLE, FAIRY, RARE -> {
					}
					default -> {
						wrong++;
						continue;
					}
				}
				seen++;
			}
		return wrong > seen / 4 ? null : new DungeonMap(trap, yellow, blood, seen);
	}

	/** Für den Dump: ein Buchstabe je Farbe, gleiche Zeilen zusammengefasst. */
	public static String text(byte[] c) {
		StringBuilder names = new StringBuilder(), rows = new StringBuilder();
		List<Byte> known = new ArrayList<>();
		String last = null;
		int from = 0;
		for (int y = 0; y <= c.length / SIZE; y++) {
			StringBuilder row = new StringBuilder();
			for (int x = 0; x < SIZE && y * SIZE + x < c.length; x++) {
				byte color = c[y * SIZE + x];
				if (!known.contains(color)) {
					names.append((char) ('A' + known.size())).append('=').append(color & 255).append(' ');
					known.add(color);
				}
				row.append((char) ('A' + known.indexOf(color)));
			}
			if (last != null && !last.contentEquals(row)) {
				rows.append(from).append('-').append(y - 1).append(' ').append(last).append('\n');
				from = y;
			}
			last = row.toString();
		}
		return names.append('\n').append(rows).toString();
	}

	/** Linke obere Ecke des Eingangs oder -1. */
	private static int entrance(byte[] c) {
		for (int i = 0; i < c.length; i++) {
			if (c[i] != ENTRANCE) continue;
			int n = run(c, i);
			if (n >= MIN_ROOM && n <= MAX_ROOM && i / SIZE + n <= SIZE && square(c, i, n)) return i;
			i += n - 1;
		}
		return -1;
	}

	/** So viele Pixel ab {@code i} haben in derselben Zeile dieselbe Farbe. */
	private static int run(byte[] c, int i) {
		int n = 1;
		while ((i + n) % SIZE != 0 && c[i + n] == c[i]) n++;
		return n;
	}

	/** Haben alle vier Seiten dieselbe Farbe? */
	private static boolean square(byte[] c, int at, int size) {
		int last = size - 1;
		for (int i = 0; i < size; i++)
			if (c[at + i] != c[at] || c[at + last * SIZE + i] != c[at] || c[at + i * SIZE] != c[at] || c[at + i * SIZE + last] != c[at]) return false;
		return true;
	}

	private static Room state(byte[] c, int at, int size) {
		for (int y = EDGE; y < size - EDGE; y++)
			for (int x = EDGE; x < size - EDGE; x++) {
				int color = c[at + y * SIZE + x];
				if (color == WHITE || color == GREEN) return Room.DONE;
			}
		return Room.OPEN;
	}
}
