package dev.dungeonprofit;

import dev.dungeonprofit.core.Spot;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Platz des Truhen-Fensters neben dem Menü. */
class SpotTest {
	/** Menü mit 6 Reihen: 176 × 222, mittig in 640 × 360. */
	@Test
	void nextToTheMenuByDefault() {
		assertEquals(new Spot(414, 75, 1), Spot.of(null, null, 1, 640, 360, 6, 120, 34));
		// schmales Fenster: kleiner statt abgeschnitten
		Spot narrow = Spot.of(null, null, 1, 320, 240, 6, 120, 34);
		assertEquals(254, narrow.x());
		assertEquals(64 / 120f, narrow.scale(), 1e-6);
	}

	@Test
	void draggedKeepsItsDistanceToTheMenu() {
		Integer dx = Spot.offset(20, 640), dy = Spot.offset(100, 360);
		assertEquals(new Spot(20, 100, 1), Spot.of(dx, dy, 1, 640, 360, 6, 120, 34));
		// andere GUI-Größe: gleicher Abstand zur Mitte, dort liegt auch das Menü
		assertEquals(new Spot(180, 190, 1), Spot.of(dx, dy, 1, 960, 540, 6, 120, 34));
		// größer gezogen
		assertEquals(new Spot(20, 100, 1.5f), Spot.of(dx, dy, 1.5f, 640, 360, 6, 120, 34));
	}

	@Test
	void neverLeavesTheScreen() {
		Random r = new Random(5);
		for (int i = 0; i < 20_000; i++) {
			int sw = 320 + r.nextInt(1600), sh = 240 + r.nextInt(900), w = 60 + r.nextInt(120), h = 14 + 10 * r.nextInt(7);
			float size = 0.5f + r.nextInt(16) / 10f;
			boolean moved = r.nextInt(3) > 0;
			Spot s = Spot.of(moved ? r.nextInt(4000) - 2000 : null, moved ? r.nextInt(4000) - 2000 : null, size, sw, sh, 1 + r.nextInt(6), w, h);
			assertTrue(s.x() >= 0 && s.y() >= 0, s.toString());
			assertTrue(s.x() + w * s.scale() <= sw + 1 && s.y() + h * s.scale() <= sh + 1, s + " " + sw + "x" + sh + " " + w + "x" + h);
			assertTrue(s.scale() >= 0.3f && s.scale() <= size);
		}
	}
}
