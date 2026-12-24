package dev.dungeonprofit.hud;

import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.HashSet;
import java.util.Set;

/**
 * Maus auf eigenen Flächen in fremden Menüs. Gehört uns das Drücken, gehören uns auch Ziehen und Loslassen: sonst wirft
 * Minecraft beim Loslassen ein Item am Mauszeiger weg, weil unsere Fläche neben dem Menü liegt.
 */
interface OwnMouse {
	/** @return true, wenn der Klick auf einer eigenen Fläche liegt */
	boolean press(MouseButtonEvent e);

	default void drag(MouseButtonEvent e) {
	}

	default void release() {
	}

	static void register(Screen screen, OwnMouse mouse) {
		Set<Integer> held = new HashSet<>();
		ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> {
			if (!mouse.press(e)) return true;
			held.add(e.button());
			return false;
		});
		ScreenMouseEvents.allowMouseDrag(screen).register((s, e, dx, dy) -> {
			if (held.isEmpty()) return true;
			mouse.drag(e);
			return false;
		});
		ScreenMouseEvents.allowMouseRelease(screen).register((s, e) -> {
			if (!held.remove(e.button())) return true;
			mouse.release();
			return false;
		});
	}
}
