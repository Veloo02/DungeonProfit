package dev.dungeonprofit.config;

import dev.dungeonprofit.core.Panel;

import java.util.HashSet;
import java.util.Set;

/** config/dungeonprofit/config.json: die eine Einstellungsseite + HUD-Position. */
public class Config {
	public boolean enabled = true;
	/** ausgeblendete Zeilen (IDs aus Panel) */
	public Set<String> hiddenRows = new HashSet<>();
	public boolean sellOffer = false;
	/** Bazaar-Steuer und AH-Gebühren vom Loot abziehen */
	public boolean fees = true;
	public double bazaarTaxPercent = 1;
	public boolean perHourWithDowntime = false;
	public int downtimeCapMinutes = 10;
	public int newSessionMinutes = 60;
	/** wo das Panel zu sehen ist */
	public Panel.Show show;
	/** bis 0.3.7 zwei Schalter statt {@link #show} */
	private Boolean onlyInDungeons, hideDuringRun;
	/** Gewinn je Truhe neben dem Croesus- und Truhen-Menü */
	public boolean chestProfit = true;
	/** dessen Abstand zur Bildschirmmitte, null = automatisch neben dem Menü */
	public Integer chestX, chestY;
	public float chestScale = 1f;
	/** Healer: Mitspieler mit rotem Leben melden, Amboss nur bei bereiter Ult */
	public boolean healerAlert = true;
	/** 285, 290 oder 295 Score: melden, was noch bis S+ fehlt */
	public boolean scoreAlert = true;
	/** leer = zuletzt geschaffter Floor (Auto) */
	public String rtcaFloor = "M7";
	public boolean showTotal = false;
	public boolean collapsed = false;
	public int hudX = 6, hudY = 60;
	public float hudScale = 1f;

	/** Muster überschreiben, falls Hypixel einen Text ändert: ID → Regex (docs/SIGNALE.md). Wirkt nach Neustart. */
	public java.util.Map<String, String> patterns = new java.util.TreeMap<>();
	/** zuletzt gesehenes SkyBlock-Profil */
	public String profile = "";

	public void fill() {
		if (show == null) show = Boolean.FALSE.equals(onlyInDungeons) ? Panel.Show.ALWAYS : Boolean.FALSE.equals(hideDuringRun) ? Panel.Show.DUNGEONS : Panel.Show.AFTER_RUNS;
		onlyInDungeons = hideDuringRun = null;
		if (patterns == null) patterns = new java.util.TreeMap<>();
		if (profile == null) profile = "";
		if (hiddenRows == null) hiddenRows = new HashSet<>();
		if (rtcaFloor == null) rtcaFloor = "M7";
		if (hudScale < 0.5f || hudScale > 3f) hudScale = 1f;
		if (!(chestScale >= 0.5f && chestScale <= 2f)) chestScale = 1f;
		if (bazaarTaxPercent < 0 || bazaarTaxPercent > 10) bazaarTaxPercent = 1;
	}
}
