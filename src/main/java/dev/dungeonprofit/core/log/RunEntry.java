package dev.dungeonprofit.core.log;

import dev.dungeonprofit.core.rtca.DungeonClass;

import java.util.LinkedHashMap;
import java.util.Map;

/** Ein Run im Protokoll der Session (Statistik-Fenster). Wird mit Gson gespeichert. */
public final class RunEntry {
	/** Zeitpunkt des Endblocks */
	public long at;
	public String floor;
	public long ms;
	public int score;
	public String rank = "";
	/** geschafft? */
	public boolean ok;
	public boolean pb;
	public DungeonClass played;
	/** ganzes Team; -1 = nicht gesehen */
	public int secrets = -1, crypts = -1, deaths = -1;
	/** Mitspieler mit ihrer Klasse */
	public Map<String, DungeonClass> party = new LinkedHashMap<>();
	/** Abschnitte, siehe {@link dev.dungeonprofit.core.run.Splits} */
	public Map<String, Long> splits = new LinkedHashMap<>();

	public boolean sPlus() {
		return ok && "S+".equals(rank);
	}
}
