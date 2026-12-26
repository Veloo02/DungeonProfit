package dev.dungeonprofit.core.run;

import dev.dungeonprofit.core.rtca.DungeonClass;

import java.util.EnumMap;
import java.util.Map;

/** Ein abgeschlossener oder gescheiterter Run. */
public final class Run {
	public String floor;
	/** der wievielte auf diesem Floor, 0 = unbekannt */
	public int number;
	/** SkyBlock-Profil, leer = unbekannt */
	public String profile = "";
	public long millis;
	/** Zeit stammt aus „Defeated … in“ */
	public boolean official;
	public boolean completed;
	public boolean record;
	public int score;
	public String rank = "";
	public DungeonClass played;
	/** Zeitpunkt des Endblocks */
	public long endedAt;
	/** ganzes Team, laut Tab-Liste; -1 = nicht gesehen */
	public int secrets = -1, crypts = -1, deaths = -1;
	/** Mitspieler laut Tab-Liste mit ihrer Klasse */
	public Map<String, DungeonClass> party = Map.of();
	/** Catacombs-XP */
	public double cata;
	public Map<String, Long> splits = Map.of();
	public final Map<DungeonClass, RunLines.Xp> xp = new EnumMap<>(DungeonClass.class);

	public boolean sPlus() {
		return "S+".equals(rank);
	}
}
