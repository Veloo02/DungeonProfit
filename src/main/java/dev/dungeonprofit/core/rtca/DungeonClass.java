package dev.dungeonprofit.core.rtca;

/** Die fünf Klassen, alphabetisch (= Reihenfolge der Anzeige). */
public enum DungeonClass {
	ARCHER("Archer"), BERSERK("Berserk"), HEALER("Healer"), MAGE("Mage"), TANK("Tank");

	public final String label;

	DungeonClass(String label) {
		this.label = label;
	}

	public char letter() {
		return label.charAt(0);
	}

	public static DungeonClass of(String name) {
		if (name != null) for (DungeonClass c : values()) if (c.label.equalsIgnoreCase(name.strip())) return c;
		return null;
	}
}
