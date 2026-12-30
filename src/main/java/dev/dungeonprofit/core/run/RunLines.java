package dev.dungeonprofit.core.run;

import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.text.Patterns;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dungeon-Chatzeilen (docs/SIGNALE.md G1–G7). Eingabe immer nach Text.clean. */
public final class RunLines {
	public static final String START = "[NPC] Mort: Here, I found this map when I first entered the dungeon.";
	private static final Pattern START_LINE = Patterns.of("run.start", "^\\[NPC] Mort: Here, I found this map when I first entered the dungeon\\.$");
	private static final Pattern SERVER = Patterns.of("sidebar.server", "\\d+/\\d+/\\d+ ([mM]\\d+\\w+)");
	private static final Pattern FLOOR = Patterns.of("sidebar.floor", "The Catacombs \\((E|[FM][1-7])\\)");
	private static final Pattern HEADER = Patterns.of("run.header", "^(Master Mode )?(?:The )?Catacombs - (Entrance|Floor (?:[IV]+|[1-7]))$");
	private static final Pattern SCORE = Patterns.of("run.score", "^Team Score: (\\d+) \\((.{1,2})\\)(?: \\(NEW RECORD!\\))?$");
	private static final Pattern DEFEATED = Patterns.of("run.defeated", "^☠ ?Defeated (.+) in ([\\dhms ]+?) ?(\\(NEW RECORD!\\))?$");
	private static final Pattern RECORD = Patterns.of("run.record", "^\\(NEW RECORD!\\)$");
	private static final Pattern XP = Patterns.of("run.xp", "^\\+([\\d,.]+) (\\w+) Experience(?: (\\(Team Bonus\\)))?.*$");
	private static final Pattern CATA = Patterns.of("run.cata", "^\\+([\\d,.]+) Catacombs Experience.*$");
	private static final Pattern TIME = Pattern.compile("(\\d+)([hms])");
	private static final List<String> ROMAN = List.of("I", "II", "III", "IV", "V", "VI", "VII");

	private RunLines() {
	}

	public record Score(int score, String rank) {
	}

	public record Defeated(long millis, boolean record) {
	}

	public record Xp(DungeonClass clazz, double amount, boolean teamBonus) {
	}

	public static boolean start(String line) {
		return START_LINE.matcher(line).matches();
	}

	/** Sidebar „12/22/26 m123AB“ → „m123AB“ oder null. */
	public static String server(String line) {
		Matcher m = SERVER.matcher(line);
		return m.find() ? m.group(1) : null;
	}

	/** Sidebar-Zeile → „M7“ oder null. In der Warteschlange steht der Floor schon im Hub da. */
	public static String floor(String line) {
		Matcher m = FLOOR.matcher(line);
		return m.find() && !line.contains("Queue") ? m.group(1) : null;
	}

	/** „VII“ oder „7“ (beides kommt vor) → „F7“ oder „M7“, sonst null */
	public static String floor(String number, boolean master) {
		int n = number.matches("[1-7]") ? number.charAt(0) - '0' : ROMAN.indexOf(number) + 1;
		return n == 0 ? null : (master ? "M" : "F") + n;
	}

	public static boolean header(String line) {
		return HEADER.matcher(line).matches();
	}

	public static Score score(String line) {
		Matcher m = SCORE.matcher(line);
		return m.matches() ? new Score(Integer.parseInt(m.group(1)), m.group(2)) : null;
	}

	public static Defeated defeated(String line) {
		Matcher m = DEFEATED.matcher(line);
		return m.matches() ? new Defeated(time(m.group(2)), m.group(3) != null) : null;
	}

	/** Bei langen Boss-Namen (F7, M7) steht die Rekord-Meldung allein unter der Zeit. */
	public static boolean record(String line) {
		return RECORD.matcher(line).matches();
	}

	/** Nur Klassen-XP; Catacombs-XP und „+0 Experience (No Class Milestone Reached)“ → null. */
	public static Xp xp(String line) {
		Matcher m = XP.matcher(line);
		if (!m.matches()) return null;
		DungeonClass c = DungeonClass.of(m.group(2));
		return c == null ? null : new Xp(c, Double.parseDouble(m.group(1).replace(",", "")), m.group(3) != null);
	}

	/** Catacombs-XP oder -1 */
	public static double cata(String line) {
		Matcher m = CATA.matcher(line);
		return m.matches() ? Double.parseDouble(m.group(1).replace(",", "")) : -1;
	}

	/** „1h 02m 03s“ → Millisekunden */
	static long time(String s) {
		long sec = 0;
		Matcher m = TIME.matcher(s);
		while (m.find()) sec += Long.parseLong(m.group(1)) * switch (m.group(2)) {
			case "h" -> 3600;
			case "m" -> 60;
			default -> 1;
		};
		return sec * 1000;
	}
}
