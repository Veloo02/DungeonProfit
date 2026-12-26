package dev.dungeonprofit.core;

/** Platz des Truhen-Fensters: von selbst rechts neben dem Menü oder dort, wo der Spieler es hingezogen hat. */
public record Spot(int x, int y, float scale) {
	/** Breite aller Truhenmenüs, sie liegen immer in der Bildschirmmitte */
	public static final int MENU = 176;
	private static final int GAP = 6;

	/** @param rows Reihen über dem eigenen Inventar */
	public static int menuHeight(int rows) {
		return 114 + 18 * rows;
	}

	/**
	 * @param dx Abstand der linken oberen Ecke zur Bildschirmmitte, null = automatisch. So bleibt der Abstand zum Menü gleich,
	 *           auch bei anderer Fenster- oder GUI-Größe.
	 * @param w  Größe des Fensters ohne Skalierung
	 */
	public static Spot of(Integer dx, Integer dy, float size, int sw, int sh, int rows, int w, int h) {
		boolean auto = dx == null || dy == null;
		int x = auto ? (sw + MENU) / 2 + GAP : sw / 2 + dx, y = auto ? (sh - menuHeight(rows)) / 2 + GAP : sh / 2 + dy;
		// automatisch nie über den Rand, sondern kleiner; sonst nur, wenn es gar nicht auf den Bildschirm passt
		float s = Math.min(size, Math.min((auto ? Math.max(sw - x - 2, w * 0.5f) : sw) / (float) w, sh / (float) h));
		return new Spot(clamp(x, sw - w * s), clamp(y, sh - h * s), s);
	}

	/** Umkehrung für {@link #of}: Bildschirmposition → gespeicherter Abstand. */
	public static int offset(int pos, int screen) {
		return pos - screen / 2;
	}

	private static int clamp(int v, float max) {
		return Math.max(0, Math.min(v, Math.round(max)));
	}
}
