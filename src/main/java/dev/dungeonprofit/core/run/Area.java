package dev.dungeonprofit.core.run;

import java.util.List;

/**
 * Wo steht der Spieler? Zweimal pro Sekunde aus der Sidebar gelesen. Ein Dungeon ist eine eigene Welt und bleibt es bis zum
 * Weltwechsel: Bei den Drachen in M7 ist die Sidebar voll, dann fehlt die Ortszeile, auch noch nach dem Run.
 */
public final class Area {
	/** steht vor dem Ort, z. B. „⏣ Dungeon Hub“ */
	private static final String PLACE = "⏣";
	private String floor, server;
	private boolean dungeon, hub;

	/** @param lines Sidebar nach Text.clean, leer = gerade keine */
	public void onSidebar(List<String> lines) {
		floor = server = null;
		hub = false;
		boolean elsewhere = false;
		for (String l : lines) {
			if (floor == null) floor = RunLines.floor(l);
			if (server == null) server = RunLines.server(l);
			hub |= l.contains("Dungeon Hub") || l.contains("Catacombs Entrance") || l.contains("Forgotten Skull");
			elsewhere |= l.contains(PLACE);
		}
		hub &= floor == null;
		dungeon = floor != null || dungeon && !elsewhere;
	}

	public void onWorldChange() {
		dungeon = false;
	}

	/** „M7“, solange er in der Sidebar steht, sonst null. */
	public String floor() {
		return floor;
	}

	/** Server-Kürzel „m123AB“ oder null. */
	public String server() {
		return server;
	}

	/** In einem Dungeon, auch wenn der Floor gerade nicht in der Sidebar steht. */
	public boolean dungeon() {
		return dungeon;
	}

	public boolean hub() {
		return hub;
	}

	/** Im Dungeon oder im Dungeon Hub. */
	public boolean here() {
		return dungeon || hub;
	}
}
