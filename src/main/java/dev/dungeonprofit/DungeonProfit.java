package dev.dungeonprofit;

import dev.dungeonprofit.config.Config;
import dev.dungeonprofit.config.ConfigManager;
import dev.dungeonprofit.config.SessionStore;
import dev.dungeonprofit.core.Tracker;
import dev.dungeonprofit.core.chest.Valuer;
import dev.dungeonprofit.core.rtca.ClassBook;
import dev.dungeonprofit.core.rtca.XpRates;
import dev.dungeonprofit.core.run.Records;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.mc.MayorService;
import dev.dungeonprofit.mc.PriceService;
import dev.dungeonprofit.mc.Simulation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/** Zentrale Objekte: Config, Preise, Tracker. Alles im Client-Thread (Preise und Bürgermeister laden im Hintergrund). */
public final class DungeonProfit {
	public static final String MOD_ID = "dungeonprofit";
	public static final Logger LOG = LoggerFactory.getLogger("DungeonProfit");
	public static final PriceService PRICES = new PriceService();
	public static final MayorService MAYOR = new MayorService();
	private static Config config;
	private static Tracker tracker;
	private static long lastSave;

	private DungeonProfit() {
	}

	private static Path file(String name) {
		return ConfigManager.dataDir().resolve(name + ".json");
	}

	/** Ohne bekanntes Profil direkt in config/dungeonprofit, sonst im Unterordner des Profils. */
	private static Path profileFile(String name) {
		return config.profile.isEmpty() ? file(name) : ConfigManager.dataDir().resolve("profiles").resolve(config.profile).resolve(name + ".json");
	}

	/** Profilname aus der Tab-Liste. Beim ersten Mal wandern die bisherigen Daten zu diesem Profil. */
	public static void onProfile(String name) {
		if (name == null || name.isEmpty() || name.equals(config.profile) || !name.matches("[A-Za-z ]{1,40}")) return;
		boolean first = config.profile.isEmpty();
		saveAll();
		config.profile = tracker.profile = name;
		if (!first) tracker.setProfile(ConfigManager.read(profileFile("records"), Records.class), ConfigManager.read(profileFile("classes"), ClassBook.class),
				ConfigManager.read(profileFile("xprates"), XpRates.class));
		saveAll();
		ConfigManager.saveConfig(config);
	}

	public static void init() {
		config = ConfigManager.loadConfig();
		// vor dem ersten Zugriff auf Parser-Klassen, die ihre Muster beim Laden holen
		dev.dungeonprofit.core.text.Patterns.OVERRIDES.putAll(config.patterns);
		tracker = new Tracker(ConfigManager.read(file("session"), Stats.class), ConfigManager.read(file("total"), Stats.class),
				ConfigManager.read(profileFile("records"), Records.class), ConfigManager.read(profileFile("classes"), ClassBook.class),
				ConfigManager.read(profileFile("xprates"), XpRates.class), new Valuer(PRICES));
		apply(tracker);
		tracker.profile = config.profile;
		tracker.onSessionEnd = SessionStore::add;
		tracker.past = SessionStore::real;
		PRICES.start();
	}

	/** Einstellungen auf einen Tracker übertragen. */
	public static void apply(Tracker t) {
		t.valuer.sellOffer = config.sellOffer;
		t.valuer.fees = config.fees;
		t.valuer.bazaarTax = config.bazaarTaxPercent / 100;
		t.newSessionMs = config.newSessionMinutes * 60_000L;
		t.rtcaFloor = config.rtcaFloor.isEmpty() ? null : config.rtcaFloor;
		t.runs.setDowntimeCap(config.downtimeCapMinutes * 60_000L);
		t.runs.setStopped(!config.enabled);
	}

	public static Config config() {
		return config;
	}

	/** Echter Tracker, während /dungeonprofit sim der simulierte. */
	public static Tracker tracker() {
		return Simulation.active() ? Simulation.tracker() : tracker;
	}

	public static Tracker realTracker() {
		return tracker;
	}

	/** Gerade angezeigtes Kassenbuch. */
	public static Stats shown() {
		return config.showTotal ? tracker().total : tracker().session;
	}

	public static long now() {
		return Simulation.active() ? Simulation.now() : System.currentTimeMillis();
	}

	public static void settingsChanged() {
		config.fill();
		apply(tracker);
		ConfigManager.saveConfig(config);
	}

	public static void maybeSave() {
		// nach Run oder Truhe zeitnah, damit ein Absturz höchstens Sekunden kostet
		if (System.currentTimeMillis() - lastSave >= (tracker.unsaved ? 5_000 : 60_000)) save(false);
	}

	public static void saveAll() {
		save(true);
	}

	/** @param force auch, was sich nur nach einem Run ändert */
	private static void save(boolean force) {
		if (tracker == null) return;
		lastSave = System.currentTimeMillis();
		boolean run = tracker.unsaved || force;
		tracker.unsaved = false;
		ConfigManager.save(file("session"), tracker.session);
		ConfigManager.save(file("total"), tracker.total);
		ConfigManager.save(profileFile("records"), tracker.records);
		ConfigManager.save(profileFile("classes"), tracker.classes);
		if (run) ConfigManager.save(profileFile("xprates"), tracker.rates);
	}
}
