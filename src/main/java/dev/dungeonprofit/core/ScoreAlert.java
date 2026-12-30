package dev.dungeonprofit.core;

import dev.dungeonprofit.core.run.DungeonMap;
import dev.dungeonprofit.core.run.DungeonMap.Room;
import dev.dungeonprofit.core.run.RunTracker;
import dev.dungeonprofit.core.text.Patterns;
import dev.dungeonprofit.core.text.TabLines;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Meldung kurz vor S+ (Wunsch des Nutzers, 30.12.2026): ab 285, wenn noch ein Puzzle fehlt, ab 290, wenn Trap oder Gelb fehlt, ab 295,
 * wenn nur noch Secrets fehlen. Die Zahl in der Sidebar allein taugt dafür nicht: vor dem Boss steht sie rund 30 zu tief und ist bis zu
 * zehn Sekunden alt. Gerechnet wird deshalb aus der Tab-Liste wie bei den Karten der anderen Mods, Blood und Boss gelten als geschafft.
 * Aus der Sidebar kommt, was sonst nirgends steht: Mimic, Prince und Bats der Mitspieler. Formel und Belege: docs/SCORE.md.
 */
public final class ScoreAlert {
	/** @param score Schwelle, @param text was noch fehlt, @param at Zeitpunkt der Meldung */
	public record Alert(int score, String text, long at) {
	}

	private record Missing(int from, String text) {
	}

	public static final int PUZZLE = 285, TRAP = 290, SECRETS = 295, S_PLUS = 300;
	static final long SHOW_MS = 3_000;
	/** So lange muss dasselbe fehlen: Karte und Tab-Liste kommen bis zu einer Sekunde auseinander */
	private static final long HOLD_MS = 1_000;
	/** So lange nach einer neuen Zahl in der Sidebar ist auch die Tab-Liste sicher neu; die Zahl selbst ist höchstens {@code AGE_MS} alt, wenn sie auffällt */
	private static final long LAG_MS = 2_000, AGE_MS = 1_000;
	/** So lange nach seinem letzten Satz zählt der Raum des Watchers spätestens als geschafft, falls die Karte es nicht zeigt */
	private static final long WATCHER_MS = 7_000;
	private static final int MIN_FIELDS = 10, MAX_FIELDS = 40;
	/** Mimic 2, Prince 1, je Spieler ein Bat; Paul 10. Ob Hypixel Pauls 10 schon mitzählt, sieht man daran, dass es ohne sie selten 6 sind. */
	private static final int MAX_BONUS = 8, PAUL = 10, WITH_PAUL = 6;
	/** Zeitlimit in Sekunden und nötige Secrets in Prozent: E, F1–F7; im Master Mode immer alle Secrets */
	private static final int[] LIMIT = {600, 600, 600, 600, 720, 600, 720, 840}, MASTER_LIMIT = {600, 480, 480, 480, 480, 480, 600, 840}, NEEDED = {30, 30, 40, 50, 60, 70, 85, 100};
	private static final int[] FIELDS = {16, 20, 25, 25, 30, 36, 36, 36};
	private static final Pattern CLEARED = Patterns.of("sidebar.cleared", "^Cleared: (\\d+)% \\((\\d+)\\)");
	private static final Pattern BONUS = Patterns.of("chat.bonusScore", "^A (?:Prince falls|Bat has been slain)\\. \\+1 Bonus Score$");

	private final RunTracker runs;
	/** Beginn des Runs, zu dem alles Folgende gehört */
	private long run;
	/** Tab-Liste; -1 und null = noch nicht gelesen */
	private int rooms, crypts, deaths;
	private double secrets;
	private List<TabLines.Puzzle> puzzles;
	private DungeonMap map;
	/** „Cleared: 92% (214)“: Zahl in der Klammer, wann sie ausgewertet wird (0 = schon geschehen) und wann zuletzt jemand gestorben ist */
	private int number;
	private long learnAt, deathAt;
	/** Wie oft „Completed Rooms“ und „Cleared“ zu einer Karte mit so vielen Feldern passten */
	private final int[] fits = new int[MAX_FIELDS + 1];
	/** Mimic, Prince und Bats, mindestens; davon seit der letzten Zahl der Sidebar aus dem Chat */
	private int bonus, fresh;
	private final Set<String> own = new HashSet<>();
	private int score, warned;
	private String missing;
	/** Seit wann genau das fehlt und der Score dafür reicht */
	private long since;
	private Alert alert;

	public ScoreAlert(RunTracker runs) {
		this.runs = runs;
		reset(-1);
	}

	private void reset(long start) {
		run = start;
		rooms = score = -1;
		secrets = -1;
		crypts = deaths = number = bonus = fresh = warned = 0;
		puzzles = null;
		map = null;
		learnAt = deathAt = 0;
		missing = null;
		alert = null;
		own.clear();
		Arrays.fill(fits, 0);
	}

	/** Eigener Prince oder Bat: zählt sofort, nicht erst mit der nächsten Zahl in der Sidebar. */
	public void onChat(String line) {
		if (runs.clearingSince() != run || !BONUS.matcher(line).matches() || !own.add(line)) return;
		bonus++;
		fresh++;
	}

	/**
	 * Zweimal pro Sekunde im Run.
	 * @param sidebar und @param tab nach Text.clean, @param seen null = Karte gerade nicht zu lesen, @param paul +10 vom Bürgermeister
	 */
	public void update(List<String> sidebar, List<String> tab, DungeonMap seen, boolean paul, long now) {
		long start = runs.clearingSince();
		if (start < 0) return;
		if (start != run) reset(start);
		if (seen != null) map = seen;
		readTab(tab, now);
		int cleared = readSidebar(sidebar, now);
		if (rooms < 0 || secrets < 0 || puzzles == null) return;
		for (int n = MIN_FIELDS; n <= MAX_FIELDS; n++) if (Math.round(100f * rooms / n) == cleared) fits[n]++;
		int late = late((now - run) / 1000, limit());
		if (learnAt > 0 && now >= learnAt) {
			learnAt = 0;
			// was in der Sidebar über der eigenen Rechnung liegt; ein Tod danach würde es zu groß machen
			if (late == 0 && deathAt < now - LAG_MS - AGE_MS) bonus = Math.min(Math.max(bonus, number - plain() + fresh), MAX_BONUS + (paul ? PAUL : 0));
		}
		int fields = fields(), done = Math.min(fields, rooms + (bloodDone(now) ? 1 : 2));
		score = 100 - late + 60 * done / fields + 20 + Math.max(0, 80 * done / fields - penalty()) + secretScore() + Math.min(5, crypts)
				+ bonus + (paul && bonus < WITH_PAUL ? PAUL : 0);
		Missing m = missing(fields - 1 - rooms - (bloodDone(now) ? 0 : 1));
		if (!m.text().equals(missing) || score < m.from()) {
			missing = m.text();
			since = now;
		}
		if (now - since < HOLD_MS || m.from() <= warned || score >= S_PLUS) return;
		warned = m.from();
		alert = new Alert(m.from(), m.text(), now);
	}

	private void readTab(List<String> tab, long now) {
		List<TabLines.Puzzle> list = new ArrayList<>();
		int count = -1;
		for (String l : tab) {
			if (TabLines.rooms(l) >= 0) rooms = TabLines.rooms(l);
			if (TabLines.secrets(l) >= 0) secrets = TabLines.secrets(l);
			if (TabLines.puzzles(l) >= 0) count = TabLines.puzzles(l);
			TabLines.Team t = TabLines.team(l);
			if (t != null && t.name().equals("Crypts")) crypts = t.count();
			if (t != null && t.name().equals("Team Deaths") && t.count() != deaths) {
				deaths = t.count();
				deathAt = now;
			}
			TabLines.Puzzle p = TabLines.puzzle(l);
			if (p != null) list.add(p);
		}
		if (list.size() == count) puzzles = list;
	}

	/** @return „Cleared“ in Prozent oder -1 */
	private int readSidebar(List<String> sidebar, long now) {
		for (String l : sidebar) {
			Matcher m = CLEARED.matcher(l);
			if (!m.find()) continue;
			int n = Integer.parseInt(m.group(2));
			if (n != number) {
				number = n;
				learnAt = now + LAG_MS;
				fresh = 0;
			}
			return Integer.parseInt(m.group(1));
		}
		return -1;
	}

	/** Nummer des Floors, 0 = Entrance; unbekannt = 7 */
	private int number() {
		String f = runs.floor();
		return f == null ? 7 : f.equals("E") ? 0 : f.charAt(1) - '0';
	}

	private boolean master() {
		return runs.floor() == null || runs.floor().startsWith("M");
	}

	private int limit() {
		return (master() ? MASTER_LIMIT : LIMIT)[number()];
	}

	/** Felder der Karte. Hypixel nennt sie nirgends, aber „Completed Rooms: 33“ und „Cleared: 92%“ passen nur bei 36 zusammen. */
	private int fields() {
		int best = FIELDS[number()];
		for (int n = MIN_FIELDS; n <= MAX_FIELDS; n++) if (fits[n] > fits[best]) best = n;
		return best;
	}

	private boolean bloodDone(long now) {
		long watcher = runs.watcherDone();
		return map != null && map.blood() == Room.DONE || watcher >= 0 && now - watcher >= WATCHER_MS;
	}

	private int secretScore() {
		return (int) (40 * Math.min(1, secrets / (master() ? 100 : NEEDED[number()])) + 1e-6);
	}

	private int penalty() {
		return 10 * (int) puzzles.stream().filter(p -> !p.solved()).count() + Math.max(0, 2 * deaths - 1);
	}

	/** Das rechnet Hypixel vor dem Boss in die Sidebar, ohne Mimic, Prince und Bats. */
	private int plain() {
		int n = fields();
		return Math.round(100f * rooms / n) + 60 * rooms / n + Math.max(0, 80 * rooms / n - penalty()) + secretScore() + Math.min(5, crypts);
	}

	/** Abzug für die Zeit: je Prozent über dem Limit, am Anfang am meisten. */
	private static int late(long seconds, int limit) {
		double over = Math.max(0, (seconds - limit) * 100.0 / limit), lost = 0;
		double[] part = {20, 20, 10, 10, Double.MAX_VALUE}, per = {2, 3.5, 4, 5, 6};
		for (int i = 0; i < part.length; i++) {
			lost += Math.min(over, part[i]) / per[i];
			over = Math.max(0, over - part[i]);
		}
		return Math.min(100, (int) Math.ceil(lost));
	}

	/** Was fehlt noch? @param fields Felder, die laut Tab-Liste offen sind, ohne Blood und Boss */
	private Missing missing(int fields) {
		List<String> left = new ArrayList<>(), failed = new ArrayList<>();
		int hidden = 0;
		for (TabLines.Puzzle p : puzzles) {
			if (p.solved()) continue;
			fields--;
			if (p.failed()) failed.add(p.name());
			else if (p.name().startsWith("?")) hidden++;
			else left.add(p.name());
		}
		if (hidden > 0) left.add(hidden == 1 ? "Puzzle" : hidden + " Puzzles");
		boolean puzzle = !left.isEmpty() || !failed.isEmpty();
		if (fields > 0 && map != null) {
			boolean all = map.seen() >= fields();
			if (number() >= 3 && open(map.trap(), all)) left.add("Trap");
			if (open(map.yellow(), all)) left.add("Yellow");
		}
		String text = left.isEmpty() ? "" : String.join(" + ", left) + " left";
		if (!failed.isEmpty()) text = String.join(" + ", failed) + " failed" + (text.isEmpty() ? "" : ", " + text);
		if (text.isEmpty()) return new Missing(SECRETS, fields <= 0 ? "Only secrets left" : fields == 1 ? "1 room left" : "Rooms left");
		return new Missing(puzzle ? PUZZLE : TRAP, text);
	}

	/** Noch nicht entdeckt heißt auch offen, außer es sind schon alle Felder zu sehen. */
	private static boolean open(Room r, boolean all) {
		return r == Room.OPEN || r == Room.UNSEEN && !all;
	}

	/** Aktuelle Meldung oder null; im Boss oder draußen ist sie sofort weg. */
	public Alert shown(long now) {
		return alert != null && runs.clearingSince() == run && now - alert.at() < SHOW_MS ? alert : null;
	}

	/** Score, falls Blood und Boss geschafft wären; -1 = unbekannt */
	public int score() {
		return score;
	}

	/** Alles auf einen Blick, für den Dump. */
	@Override
	public String toString() {
		return "score=" + score + " missing=" + missing + " warned=" + warned + " rooms=" + rooms + "/" + fields() + " secrets=" + secrets + "% crypts=" + crypts + " deaths=" + deaths
				+ " bonus=" + bonus + " sidebar=" + number + "\npuzzles=" + puzzles + "\nmap=" + map;
	}
}
