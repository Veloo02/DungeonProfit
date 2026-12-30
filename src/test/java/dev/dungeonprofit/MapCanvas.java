package dev.dungeonprofit;

import java.util.Random;

/** Zeichnet Karten wie die in Hotbar-Slot 9: Felder im Raster, Lücken, Türen, Zeichen in der Mitte (eigene Form). Nur für Tests. */
final class MapCanvas {
	static final int ENTRANCE = 30, NORMAL = 63, PUZZLE = 66, TRAP = 62, YELLOW = 74, FAIRY = 82, BLOOD = 18, CLOSED = 85;
	static final int WHITE = 34, GREEN = 30, RED = 18, BLACK = 119;

	final byte[] colors = new byte[128 * 128];
	private final int size, left, top;

	/** @param size Kantenlänge eines Raums, @param left und @param top Ecke des ersten Felds */
	MapCanvas(int size, int left, int top) {
		this.size = size;
		this.left = left;
		this.top = top;
	}

	/** Raster eines großen Dungeons: 6×6 Felder */
	static MapCanvas big() {
		return new MapCanvas(16, 5, 5);
	}

	private MapCanvas fill(int x, int y, int w, int h, int color) {
		for (int i = y; i < y + h; i++) for (int k = x; k < x + w; k++) colors[i * 128 + k] = (byte) color;
		return this;
	}

	private int x(int col) {
		return left + col * (size + 4);
	}

	private int y(int row) {
		return top + row * (size + 4);
	}

	MapCanvas room(int col, int row, int color) {
		return fill(x(col), y(row), size, size, color);
	}

	/** Noch zu: grau mit Fragezeichen */
	MapCanvas closed(int col, int row) {
		return room(col, row, CLOSED).mark(col, row, BLACK);
	}

	/** Haken oder Kreuz */
	MapCanvas mark(int col, int row, int color) {
		for (int i = 4; i <= 12; i++) fill(x(col) + i, y(row) + 16 - i, 1, 1, color);
		return fill(x(col) + 5, y(row) + 9, 2, 2, color);
	}

	/** Lücke rechts ganz gefüllt: beide Felder gehören zu einem Raum */
	MapCanvas joinRight(int col, int row, int color) {
		return fill(x(col) + size, y(row), 4, size, color);
	}

	MapCanvas joinDown(int col, int row, int color) {
		return fill(x(col), y(row) + size, size, 4, color);
	}

	MapCanvas doorRight(int col, int row, int color) {
		return fill(x(col) + size, y(row) + 6, 4, 5, color);
	}

	MapCanvas doorDown(int col, int row, int color) {
		return fill(x(col) + 6, y(row) + size, 5, 4, color);
	}

	/** Türen und verbundene Felder überall, wo Platz ist: dürfen beim Lesen nichts ändern */
	MapCanvas clutter(int cols, int rows, Random r) {
		int[] doors = {BLACK, BLOOD, CLOSED, NORMAL, PUZZLE, TRAP, YELLOW, FAIRY};
		for (int row = 0; row < rows; row++)
			for (int col = 0; col < cols; col++) {
				if (col + 1 < cols && r.nextBoolean()) doorRight(col, row, doors[r.nextInt(doors.length)]);
				if (row + 1 < rows && r.nextBoolean()) doorDown(col, row, doors[r.nextInt(doors.length)]);
			}
		return this;
	}
}
