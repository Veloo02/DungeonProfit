package dev.dungeonprofit.core.log;

import java.util.ArrayList;
import java.util.List;

/** Eine gekaufte Truhe im Protokoll der Session. {@code opened == false}: nur ein Kismet ohne Kauf. */
public final class ChestEntry {
	public static final class Drop {
		public String name = "?";
		public long amount;
		public double coins;
		/** noch kein Preis bekannt, wird nachgetragen */
		public boolean unpriced;
		/** Seltenheitsfarbe aus der Lore (ARGB), 0 = unbekannt */
		public int color;
	}

	public long at;
	public String floor;
	/** Bedrock, Obsidian … */
	public String type = "Chest";
	public boolean opened = true;
	/** Kismet auf genau diese Truhe */
	public boolean rerolled;
	public boolean key;
	public long coins;
	public double keyCost, kismetCost;
	public boolean keyUnpriced, kismetUnpriced;
	public List<Drop> drops = new ArrayList<>();

	public double loot() {
		double s = 0;
		for (Drop d : drops) s += d.coins;
		return s;
	}

	public double cost() {
		return coins + keyCost + kismetCost;
	}

	public double profit() {
		return loot() - cost();
	}

	/** Alle Preise bekannt? */
	public boolean complete() {
		return !keyUnpriced && !kismetUnpriced && drops.stream().noneMatch(d -> d.unpriced);
	}
}
