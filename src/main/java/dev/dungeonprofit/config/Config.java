package dev.dungeonprofit.config;

import java.util.HashSet;
import java.util.Set;

/** config/dungeonprofit/config.json: die eine Einstellungsseite + HUD-Position. */
public class Config {
	public boolean enabled = true;
	/** ausgeblendete Zeilen (IDs aus Panel) */
	public Set<String> hiddenRows = new HashSet<>();
	public boolean sellOffer = false;
	public double bazaarTaxPercent = 1;
	public boolean perHourWithDowntime = false;
	public int downtimeCapMinutes = 10;
	public int newSessionMinutes = 60;
	public boolean onlyInDungeons = true;
	/** im laufenden Run ausblenden, danach und im Dungeon Hub zeigen */
	public boolean hideDuringRun = true;
	/** Gewinn je Truhe neben dem Croesus- und Truhen-Menü */
	public boolean chestProfit = true;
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
		if (patterns == null) patterns = new java.util.TreeMap<>();
		if (profile == null) profile = "";
		if (hiddenRows == null) hiddenRows = new HashSet<>();
		if (rtcaFloor == null) rtcaFloor = "M7";
		if (hudScale < 0.5f || hudScale > 3f) hudScale = 1f;
		if (bazaarTaxPercent < 0 || bazaarTaxPercent > 10) bazaarTaxPercent = 1;
	}
}
