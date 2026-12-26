package dev.dungeonprofit.core.run;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Dauerhafte Bestzeiten je Floor und je Abschnitt. „(NEW RECORD!)“ von Hypixel schlägt den gespeicherten Wert immer.
 * Ohne diesen Zusatz ist auch der schnellste eigene Run nicht die echte Bestzeit: die stammt dann von vor der Installation.
 * Ausnahme sind Dateien bis 0.4.0, dort fehlt er auf F7 und M7 auch bei echten Rekorden.
 */
public final class Records {
	public Map<String, Long> best = new HashMap<>();
	/** Floors, deren Bestzeit feststeht (von Hypixel bestätigt oder mit /dgp pb gesetzt) */
	public Set<String> exact = new HashSet<>();
	/** Floor → Abschnitt → Millisekunden */
	public Map<String, Map<String, Long>> splits = new HashMap<>();
	/** Geschaffte Runs je Floor wie bei Hypixel, zählt ab da mit. Fehlt, bis das Spiel sie einmal gezeigt hat (Mort › Catacombs Profile). */
	public Map<String, Integer> completions = new HashMap<>();

	public void add(Run r) {
		if (!r.completed || r.floor == null) return;
		Integer n = completions.computeIfPresent(r.floor, (floor, before) -> before + 1);
		if (n != null) r.number = n;
		if (!r.splits.isEmpty()) {
			Map<String, Long> s = splits.computeIfAbsent(r.floor, k -> new HashMap<>());
			r.splits.forEach((name, ms) -> s.merge(name, ms, Math::min));
		}
		if (!r.official) return;
		if (r.record) set(r.floor, r.millis);
		else if (r.millis < best.getOrDefault(r.floor, Long.MAX_VALUE)) {
			best.put(r.floor, r.millis);
			exact.remove(r.floor); // schneller als die feste Bestzeit und trotzdem kein Rekord
		}
	}

	public void set(String floor, long millis) {
		best.put(floor, millis);
		exact.add(floor);
	}

	/** Steht die Bestzeit fest? Sonst war der Spieler früher schon schneller. */
	public boolean exact(String floor) {
		return exact.contains(floor);
	}

	public long get(String floor) {
		return floor == null ? -1 : best.getOrDefault(floor, -1L);
	}

	/** Bestzeit eines Abschnitts oder -1 */
	public long split(String floor, String name) {
		return splits.getOrDefault(floor, Map.of()).getOrDefault(name, -1L);
	}
}
