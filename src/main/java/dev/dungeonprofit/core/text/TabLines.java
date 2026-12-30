package dev.dungeonprofit.core.text;

import dev.dungeonprofit.core.rtca.ClassMenuParser;
import dev.dungeonprofit.core.rtca.DungeonClass;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Zeilen der Tab-Liste (nach Text.clean). */
public final class TabLines {
	/** „Profile: Mango ♲“ → Mango */
	private static final Pattern PROFILE = Patterns.of("tab.profile", "^Profile: ([A-Za-z ]*[A-Za-z]).*$");
	private static final Pattern UNCLAIMED = Patterns.of("tab.unclaimed", "^Unclaimed chests: (\\d+)$");
	private static final Pattern PLAYER = Patterns.of("tab.class", "^\\[\\d+] (?:\\[[^]]+] )*(\\w+) .*\\((\\w+) ([IVXLC]+|\\d+)\\)$");

	private TabLines() {
	}

	public static String profile(String line) {
		Matcher m = PROFILE.matcher(line);
		return m.matches() ? m.group(1) : null;
	}

	public static int unclaimed(String line) {
		Matcher m = UNCLAIMED.matcher(line);
		return m.matches() ? Integer.parseInt(m.group(1)) : -1;
	}

	/** Dungeon-Zeile eines Spielers: „[393] Name (Mage XL)“; tot, leer oder ohne Klasse → null */
	public record Player(String name, DungeonClass clazz) {
	}

	public static Player player(String line) {
		Matcher m = PLAYER.matcher(line);
		DungeonClass c = m.matches() ? DungeonClass.of(m.group(2)) : null;
		return c == null ? null : new Player(m.group(1), c);
	}

	private static final Pattern STATE = Patterns.of("tab.state", "^\\[\\d+] (?:\\[[^]]+] )*(\\w+) .*\\(([^()]+)\\)$");

	/** Text in der Klammer hinter dem Spieler {@code name}: „Healer XXIV“, „DEAD“ …; null = andere Zeile */
	public static String state(String line, String name) {
		Matcher m = STATE.matcher(line);
		return m.matches() && m.group(1).equals(name) ? m.group(2) : null;
	}

	/** ❓ Zeile im Tab-Widget „Dungeons:“ des Dungeon Hub, vermutet wie bei den Skills: „Healer 43: 12.3%“ */
	private static final Pattern PROGRESS = Patterns.of("tab.classProgress", "^(Healer|Mage|Berserk|Archer|Tank) (\\d+|[IVXLC]+): (?:([\\d.]+)%|MAX)$");

	public static ClassMenuParser.Reading classProgress(String line) {
		Matcher m = PROGRESS.matcher(line);
		if (!m.matches()) return null;
		return ClassMenuParser.parse(m.group(1) + " " + m.group(2), m.group(3) == null ? List.of() : List.of("Progress to Level +1: " + m.group(3) + "%"));
	}

	/** Eigene Klasse mit ganzem Level oder null. */
	public static ClassMenuParser.Reading ownClass(String line, String me) {
		Matcher m = PLAYER.matcher(line);
		return m.matches() && m.group(1).equals(me) ? ClassMenuParser.parse(m.group(2) + " " + m.group(3), List.of()) : null;
	}
	private static final Pattern TEAM = Patterns.of("tab.team", "^(Secrets Found|Crypts|Team Deaths): ([\\d,]+)$");

	/** Zahl eines Runs aus der Tab-Liste: {@code name} = „Secrets Found“, „Crypts“ oder „Team Deaths“ */
	public record Team(String name, int count) {
	}

	/** null, wenn es keine solche Zeile ist (auch „Secrets Found: 87.5%“) */
	public static Team team(String line) {
		Matcher m = TEAM.matcher(line);
		return m.matches() ? new Team(m.group(1), Integer.parseInt(m.group(2).replace(",", ""))) : null;
	}

	private static final Pattern ROOMS = Patterns.of("tab.rooms", "^Completed Rooms: (\\d+)$");
	private static final Pattern SECRETS = Patterns.of("tab.secrets", "^Secrets Found: (\\d+(?:\\.\\d+)?)%$");
	private static final Pattern PUZZLES = Patterns.of("tab.puzzles", "^Puzzles: \\((\\d+)\\)$");
	private static final Pattern PUZZLE = Patterns.of("tab.puzzle", "^(.+): \\[([✦✔✖])\\uFE0F?].*$");

	/** Geschaffte Felder der Karte (ein großer Raum zählt mehrfach) oder -1 */
	public static int rooms(String line) {
		Matcher m = ROOMS.matcher(line);
		return m.matches() ? Integer.parseInt(m.group(1)) : -1;
	}

	/** Gefundene Secrets in Prozent oder -1 */
	public static double secrets(String line) {
		Matcher m = SECRETS.matcher(line);
		return m.matches() ? Double.parseDouble(m.group(1)) : -1;
	}

	/** „Puzzles: (4)“ → 4, sonst -1; darunter folgt je Puzzle eine Zeile */
	public static int puzzles(String line) {
		Matcher m = PUZZLES.matcher(line);
		return m.matches() ? Integer.parseInt(m.group(1)) : -1;
	}

	/** @param name „???“ = noch nicht entdeckt, @param failed ✖, geht nur mit einem Neustart des Puzzles weiter */
	public record Puzzle(String name, boolean solved, boolean failed) {
	}

	/** „Ice Fill: [✔] (Name)“ oder null */
	public static Puzzle puzzle(String line) {
		Matcher m = PUZZLE.matcher(line);
		return m.matches() ? new Puzzle(m.group(1), m.group(2).equals("✔"), m.group(2).equals("✖")) : null;
	}
}
