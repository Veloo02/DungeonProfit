package dev.dungeonprofit.core.rtca;

import java.util.EnumMap;
import java.util.Map;

/** Aktuelle XP je Klasse. Genaue Werte überschreiben immer, ungenaue (ganze Level) nur bei Widerspruch. */
public final class ClassBook {
	public Map<DungeonClass, Double> xp = new EnumMap<>(DungeonClass.class);
	public Map<DungeonClass, Boolean> exact = new EnumMap<>(DungeonClass.class);
	/** zuletzt gewählte Klasse, null = noch nie gesehen */
	public DungeonClass played;

	public void read(ClassMenuParser.Reading r) {
		if (r == null) return;
		if (r.exact()) {
			set(r.clazz(), r.xp(), true);
			return;
		}
		Double have = xp.get(r.clazz());
		int level = (int) Math.floor(ClassXp.levelOf(r.xp()) + 1e-6);
		if (have == null || (int) Math.floor(ClassXp.levelOf(have) + 1e-6) != level) set(r.clazz(), r.xp(), false);
	}

	/** Auf 0,1 % gerundete Angabe: zählt nur, wenn sie dem eigenen genaueren Stand widerspricht. */
	public void readRounded(ClassMenuParser.Reading r) {
		if (r == null) return;
		Double have = xp.get(r.clazz());
		boolean same = have != null && r.exact() && exact.getOrDefault(r.clazz(), false) && Math.abs(ClassXp.levelOf(have) - ClassXp.levelOf(r.xp())) <= 0.0011;
		if (!same) read(r);
	}

	public void set(DungeonClass c, double value, boolean isExact) {
		xp.put(c, value);
		exact.put(c, isExact);
	}

	public void gain(DungeonClass c, double amount) {
		xp.computeIfPresent(c, (k, v) -> v + amount);
	}

	public boolean complete() {
		return xp.size() == DungeonClass.values().length;
	}

	/** Alle noch nicht fertigen Klassen genau bekannt? Sonst ist RTCA nur geschätzt. */
	public boolean exact() {
		for (DungeonClass c : DungeonClass.values())
			if (xp.getOrDefault(c, 0d) < ClassXp.LEVEL_50 && !exact.getOrDefault(c, false)) return false;
		return true;
	}

	/** Class Average wie im Spiel: Level über 50 zählen als 50. */
	public double average() {
		double s = 0;
		for (DungeonClass c : DungeonClass.values()) s += Math.min(50, ClassXp.levelOf(xp.getOrDefault(c, 0d)));
		return s / DungeonClass.values().length;
	}
}
