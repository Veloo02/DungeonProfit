package dev.dungeonprofit.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Schreibt Dateien nacheinander im Hintergrund, damit das Spiel beim Speichern nicht ruckelt: über Temp-Datei + atomares Umbenennen.
 * Je Datei zählt nur der neueste Stand; steht genau das schon auf der Platte, wird nichts geschrieben.
 */
public final class SaveQueue {
	private final Map<Path, Supplier<String>> waiting = new HashMap<>();
	private final BiConsumer<Path, Exception> onError;
	private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "DungeonProfit save");
		t.setDaemon(true);
		return t;
	});

	public SaveQueue(BiConsumer<Path, Exception> onError) {
		this.onError = onError;
	}

	/** @param content läuft im Hintergrund, darf also nichts lesen, was sich noch ändert */
	public void put(Path file, Supplier<String> content) {
		synchronized (waiting) {
			// steht die Datei schon an, nimmt derselbe Auftrag den neuen Stand mit
			if (waiting.put(file, content) != null) return;
		}
		worker.execute(() -> {
			Supplier<String> newest;
			synchronized (waiting) {
				newest = waiting.remove(file);
			}
			try {
				write(file, newest.get().getBytes(StandardCharsets.UTF_8));
			} catch (Exception e) {
				onError.accept(file, e);
			}
		});
	}

	/** Wartet, bis alles bisher Übergebene geschrieben ist, höchstens 10 s. */
	public void flush() {
		try {
			worker.submit(() -> {
			}).get(10, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (Exception e) {
			onError.accept(null, e);
		}
	}

	private static void write(Path file, byte[] data) throws IOException {
		if (Files.exists(file) && Files.size(file) == data.length && Arrays.equals(Files.readAllBytes(file), data)) return;
		Files.createDirectories(file.getParent());
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		Files.write(tmp, data);
		try {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
