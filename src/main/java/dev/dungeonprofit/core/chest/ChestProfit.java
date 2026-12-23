package dev.dungeonprofit.core.chest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Lohnt sich die Truhe? Gewinn je Truhe mit denselben Preisen und Abzügen wie der Tracker, beste zuerst. */
public final class ChestProfit {
	/** @param key braucht einen Dungeon Chest Key (Preis schon abgezogen), @param complete false = mindestens ein Item ohne Preis */
	public record Line(String type, double profit, boolean key, boolean complete) {
	}

	private ChestProfit() {
	}

	public static List<Line> of(Collection<ChestOffer> offers, Valuer valuer) {
		List<Line> out = new ArrayList<>();
		for (ChestOffer o : offers) {
			if (o.opened() || o.rewards().isEmpty()) continue;
			double sum = -o.coins() - (o.key() ? valuer.cost("DUNGEON_CHEST_KEY") : 0);
			boolean complete = true;
			for (ChestOffer.Reward r : o.rewards()) {
				double each = valuer.income(r.key());
				if (Double.isNaN(each)) complete = false;
				else sum += each * r.amount();
			}
			out.add(new Line(o.type(), sum, o.key(), complete));
		}
		out.sort(Comparator.comparingDouble((Line l) -> -l.profit()));
		return out;
	}
}
