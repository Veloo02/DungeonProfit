package dev.dungeonprofit.mc;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Tasten- und Mauscodes zur Laufzeit nachschlagen. 26.3 ist auf SDL umgestellt: Pfeil links 263 → 80, Rechtsklick 1 → 3,
 * Type.KEYSYM → KEYBOARD. Konstanten würden beim Kompilieren fest eingebaut, dann liefe eine Jar nur auf einer Version.
 */
public final class Keys {
	public static final int LEFT = code("key.keyboard.left"), RIGHT = code("key.keyboard.right"), UP = code("key.keyboard.up"),
			DOWN = code("key.keyboard.down"), MOUSE_RIGHT = code("key.mouse.right"), MOUSE_LEFT = code("key.mouse.left");

	private Keys() {
	}

	private static int code(String name) {
		return InputConstants.getKey(name).getValue();
	}

	/** Typ „Tastatur“ (26.2 KEYSYM, 26.3 KEYBOARD) */
	public static InputConstants.Type keyboard() {
		return InputConstants.getKey("key.keyboard.left").getType();
	}
}
