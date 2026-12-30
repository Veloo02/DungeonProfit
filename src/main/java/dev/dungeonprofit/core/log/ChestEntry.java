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

		Drop copy() {
			Drop d = new Drop();
			d.name = name;
			d.amount = amount;
			d.coins = coins;
			d.unpriced = unpriced;
			d.color = color;
			return d;
		}
	}

	public long at;
	/** {@link RunEntry#at} des Runs, aus dem sie stammt; steht er nicht im Protokoll, sein spätestmögliches Ende; 0 = unbekannt */
	public long run;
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

	/** Unabhängige Kopie: der Helm und nachgetragene Preise ändern einen Eintrag noch */
	public ChestEntry copy() {
		ChestEntry e = new ChestEntry();
		e.at = at;
		e.run = run;
		e.floor = floor;
		e.type = type;
		e.opened = opened;
		e.rerolled = rerolled;
		e.key = key;
		e.coins = coins;
		e.keyCost = keyCost;
		e.kismetCost = kismetCost;
		e.keyUnpriced = keyUnpriced;
		e.kismetUnpriced = kismetUnpriced;
		for (Drop d : drops) e.drops.add(d.copy());
		return e;
	}

	public double loot() {
		double s = 0;
		for (Drop d : drops) s += d.coins;
		return s;
	}

	/** Gewinn der Truhe selbst; das Kismet davor lag oft auf einer anderen Truhe des Runs */
	public double ownProfit() {
		return loot() - coins - keyCost;
	}

	/** samt Kismet, die Summe über alle Einträge ist der Profit der Session */
	public double profit() {
		return ownProfit() - kismetCost;
	}

	/** Alle Preise bekannt? */
	public boolean complete() {
		return !keyUnpriced && !kismetUnpriced && drops.stream().noneMatch(d -> d.unpriced);
	}
}
