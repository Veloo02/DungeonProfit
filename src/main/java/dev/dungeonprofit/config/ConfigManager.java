package dev.dungeonprofit.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.core.Defaults;
import dev.dungeonprofit.core.SaveQueue;
import dev.dungeonprofit.core.run.Stats;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * JSON lesen/schreiben (aus BlazeUtils). Geschrieben wird im Hintergrund ({@link SaveQueue});
 * kaputte Dateien werden als *.broken gesichert und durch Standardwerte ersetzt – das Spiel crasht nie.
 */
public final class ConfigManager {
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
			.serializeSpecialFloatingPointValues().setStrictness(com.google.gson.Strictness.LENIENT).create();

	private static final SaveQueue QUEUE = new SaveQueue((file, e) -> DungeonProfit.LOG.warn("Konnte {} nicht speichern", file, e));

	private ConfigManager() {
	}

	/** config/dungeonprofit/ */
	public static Path dataDir() {
		Path p = FabricLoader.getInstance().getConfigDir().resolve("dungeonprofit");
		try {
			Files.createDirectories(p);
		} catch (IOException e) {
			DungeonProfit.LOG.warn("Konnte {} nicht anlegen", p, e);
		}
		return p;
	}

	public static Config loadConfig() {
		Path file = dataDir().resolve("config.json");
		Config cfg = read(file, Config.class);
		if (cfg == null) cfg = new Config();
		cfg.fill();
		save(file, cfg);
		return cfg;
	}

	public static void saveConfig(Config cfg) {
		save(dataDir().resolve("config.json"), cfg);
	}

	public static <T> T read(Path file, Class<T> type) {
		flush();
		if (!Files.exists(file)) return null;
		try {
			return Defaults.fill(GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), type));
		} catch (Exception e) {
			DungeonProfit.LOG.warn("Datei {} ist beschädigt – wird gesichert und neu angelegt", file, e);
			try {
				Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException ignored) {
			}
			return null;
		}
	}

	/** Text jetzt erzeugen, im Hintergrund schreiben. */
	public static void save(Path file, Object data) {
		String json = GSON.toJson(data);
		QUEUE.put(file, () -> json);
	}

	/** Kassenbücher können groß werden: jetzt nur kopieren, auch den Text im Hintergrund erzeugen. */
	public static void save(Path file, Stats data) {
		Stats copy = data.copy();
		QUEUE.put(file, () -> GSON.toJson(copy));
	}

	/** Wartet, bis alles geschrieben ist: beim Beenden, vor dem Lesen und Löschen. */
	public static void flush() {
		QUEUE.flush();
	}
}
