package dev.dungeonprofit.config;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.mc.Simulation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** Abgeschlossene Sessions: je eine Datei in config/dungeonprofit/sessions/, gelesen erst, wenn das Statistik-Fenster oder Croesus sie braucht. */
public final class SessionStore {
	private static final DateTimeFormatter NAME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").withZone(ZoneId.systemDefault());
	/** seit dem Spielstart abgeschlossen */
	private static final List<Stats> FRESH = new ArrayList<>();
	private static final Map<Stats, Path> FILES = Collections.synchronizedMap(new IdentityHashMap<>());
	private static CompletableFuture<List<Stats>> job;
	private static List<Stats> all;

	private SessionStore() {
	}

	private static Path dir() {
		return ConfigManager.dataDir().resolve("sessions");
	}

	public static void add(Stats s) {
		long at = s.startedMs > 0 ? s.startedMs : s.lastActivityMs;
		Path file = dir().resolve(NAME.format(Instant.ofEpochMilli(at)) + ".json");
		ConfigManager.save(file, s);
		FILES.put(s, file);
		FRESH.addFirst(s);
		if (all != null) all.addFirst(s);
	}

	/** Vom Nutzer im Fenster gelöscht; das Gesamt bleibt, wie es ist. */
	public static void delete(Stats s) {
		Path file = FILES.remove(s);
		try {
			ConfigManager.flush(); // sonst schriebe ein noch wartender Auftrag sie gleich wieder
			if (file != null) Files.deleteIfExists(file);
		} catch (IOException e) {
			DungeonProfit.LOG.warn("Konnte {} nicht löschen", file, e);
		}
		FRESH.remove(s);
		if (all != null) all.remove(s);
	}

	/** Für das Fenster, während /dungeonprofit sim die Beispiele. */
	public static List<Stats> list() {
		return Simulation.active() ? Simulation.sessions() : real();
	}

	/** Neueste zuerst. Der erste Aufruf startet das Laden im Hintergrund, bis dahin fehlen ältere. */
	public static List<Stats> real() {
		if (job == null) job = CompletableFuture.supplyAsync(SessionStore::read);
		if (all == null && job.isDone()) {
			all = new ArrayList<>(FRESH);
			for (Stats s : job.join()) if (FRESH.stream().noneMatch(f -> f.startedMs == s.startedMs)) all.add(s);
		}
		return all != null ? all : FRESH;
	}

	private static Stats read(Path file) {
		Stats s = ConfigManager.read(file, Stats.class);
		if (s != null) FILES.put(s, file);
		return s;
	}

	private static List<Stats> read() {
		if (!Files.isDirectory(dir())) return List.of();
		try (var files = Files.list(dir())) {
			return files.filter(f -> f.toString().endsWith(".json")).map(SessionStore::read).filter(Objects::nonNull)
					.sorted(Comparator.comparingLong((Stats s) -> s.startedMs).reversed()).toList();
		} catch (IOException e) {
			DungeonProfit.LOG.warn("Alte Sessions nicht lesbar", e);
			return List.of();
		}
	}
}
