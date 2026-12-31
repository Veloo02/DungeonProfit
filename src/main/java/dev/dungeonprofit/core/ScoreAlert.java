package dev.dungeonprofit.core;

import dev.dungeonprofit.core.run.DungeonMap;
import dev.dungeonprofit.core.run.DungeonMap.Room;
import dev.dungeonprofit.core.run.RunTracker;
import dev.dungeonprofit.core.text.Fmt;
import dev.dungeonprofit.core.text.Patterns;
import dev.dungeonprofit.core.text.TabLines;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Meldung kurz vor S+ (Wunsch des Nutzers, 30.12.2026): ab 285, wenn noch ein Puzzle fehlt, ab 290, wenn Trap oder Gelb fehlt, ab 295,
 * wenn nur noch Secrets fehlen. Die Zahl in der Sidebar allein taugt dafür nicht: vor dem Boss steht sie rund 30 zu tief und ist bis zu
 * zehn Sekunden alt. Gerechnet wird deshalb aus der Tab-Liste wie bei den Karten der anderen Mods, Blood und Boss gelten als geschafft.
 * Mimic, Prince und Bats sagen die Mods der Mitspieler im Party-Chat an; was dort fehlt, steckt in der Sidebar. Von 295 bis 300 sind es oft
 * nur vier Sekunden, deshalb kommt die Meldung, sobald die Tab-Liste es hergibt. Formel und Belege: docs/SCORE.md.
 */
public final class ScoreAlert {
	/** @param score und @param text laufen mit, solange die Meldung steht; @param from Schwelle, @param at Zeitpunkt der Meldung */
	public record Alert(int score, int from, String text, long at) {
	}

	private record Missing(int from, String text) {
	}

	public static final int PUZZLE = 285, ROOM = 290, SECRETS = 295, S_PLUS = 300;
	static final long SHOW_MS = 3_000;
	/** Weiter kommen Karte, Tab-Liste und Sidebar nicht auseinander: Die Tab-Liste ist jede Sekunde neu, gelesen wird fünfmal pro Sekunde */
	private static final long LAG_MS = 1_250;
	/** Eine Ansage so kurz nach einer neuen Zahl in der Sidebar steckt dort schon drin */
	private static final long SAID_MS = 500;
	/** So lange nach seinem letzten Satz ist der Raum des Watchers frühestens und spätestens geschafft, falls die Karte es nicht zeigt */
	private static final long WATCHER_MIN_MS = 5_000, WATCHER_MS = 7_000;
	private static final int MIN_FIELDS = 10, MAX_FIELDS = 40;
	/** Mimic 2, Prince 1, je Spieler ein Bat; Paul 10 */
	private static final int MAX_BONUS = 8, PAUL = 10;
	/** Zeitlimit in Sekunden und nötige Secrets in Prozent: E, F1–F7; im Master Mode immer alle Secrets */
	private static final int[] LIMIT = {600, 600, 600, 600, 720, 600, 720, 840}, MASTER_LIMIT = {600, 480, 480, 480, 480, 480, 600, 840}, NEEDED = {30, 30, 40, 50, 60, 70, 85, 100};
	private static final int[] FIELDS = {16, 20, 25, 25, 30, 36, 36, 36};
	private static final Pattern CLEARED = Patterns.of("sidebar.cleared", "^Cleared: (\\d+)% \\((\\d+)\\)");
	/** Den Mimic kann man auch fangen statt töten */
	private static final Pattern OWN = Patterns.of("chat.bonusScore", "(?i)^(?:a (prince|bat) (?:falls|has been slain)\\. \\+1 bonus score|charm you charmed a (mimic) and captured .+)$");
	/** „Party > [MVP+] Name: Mimic Killed!“, so schicken es NoammAddons, Odin, Devonian, Skyblocker, SkyHanni und Skytils */
	private static final Pattern PARTY = Patterns.of("chat.partyScore",
			"(?i)^(?:Party|P) > (?:\\[[^]]+] )*(\\w+)[^:]*: \\$?(?:skytils-dungeon-score-)?(mimic|prince|bat)(?: ?score)?(?:\\$| (?:killed|dead|slain)!?)$");

	private final RunTracker runs;
	/** eigener Name: die eigene Ansage im Party-Chat ist kein zweiter Bat */
	public String me = "";
	/** Beginn des Runs, zu dem alles Folgende gehört */
	private long run;
	/** Tab-Liste; -1 und null = noch nicht gelesen */
	private List<String> tab;
	private int rooms, crypts, deaths;
	private double secrets;
	private List<TabLines.Puzzle> puzzles;
	private DungeonMap map;
	/** Wann die Tab-Liste zuletzt neu war, wann dort zuletzt ein Raum dazukam und wann auf der Karte zuletzt Trap, Gelb oder Blood fertig wurde */
	private long tabAt, roomsAt, doneAt;
	/** „Cleared: 92% (214)“ und seit wann es da steht; {@code open} = noch nicht mit der Tab-Liste danach verglichen */
	private int cleared, number;
	private long numberAt;
	private boolean open;
	/** Eigene Rechnung und Räume kurz vor dieser Zahl */
	private int plainBefore, roomsBefore;
	/** Wie oft „Completed Rooms“ und „Cleared“ zu einer Karte mit so vielen Feldern passten */
	private final int[] fits = new int[MAX_FIELDS + 1];
	/** Mimic, Prince und Bats: laut Sidebar, danach angesagt (davon vor der letzten Zahl), alle Ansagen */
	private int learned, fresh, before, said;
	private final Set<String> known = new HashSet<>();
	private int score, warned;
	private Missing missing;
	private Alert alert;
	/** Verlauf für den Dump, bleibt bis zum nächsten Run stehen */
	private final List<String> log = new ArrayList<>();

	public ScoreAlert(RunTracker runs) {
		this.runs = runs;
		reset(-1);
	}

	private void reset(long start) {
		run = start;
		rooms = score = plainBefore = roomsBefore = -1;
		secrets = -1;
		crypts = deaths = cleared = number = learned = fresh = before = said = warned = 0;
		tabAt = roomsAt = doneAt = numberAt = 0;
		open = false;
		tab = null;
		puzzles = null;
		map = null;
		missing = null;
		alert = null;
		known.clear();
		log.clear();
		Arrays.fill(fits, 0);
	}

	/** Mimic, Prince und Bats zählen sofort, nicht erst mit der nächsten Zahl in der Sidebar: den Mimic und den Prince gibt es einmal, Bats je Spieler. */
	public void onChat(String line, long now) {
		if (runs.clearingSince() != run) return;
		Matcher own = OWN.matcher(line), party = PARTY.matcher(line);
		if (!own.matches() && !party.matches()) return;
		String what = (!own.matches() ? party.group(2) : own.group(1) != null ? own.group(1) : own.group(2)).toLowerCase(Locale.ROOT);
		boolean mimic = what.equals("mimic");
		if (mimic && number() < 6 || !known.add(what.equals("bat") ? "bat " + (own.matches() ? me : party.group(1)) : what)) return;
		said += mimic ? 2 : 1;
		if (now - numberAt > SAID_MS) fresh += mimic ? 2 : 1;
		note(now, what + " in the chat");
	}

	/**
	 * Fünfmal pro Sekunde im Run.
	 * @param sidebar und @param lines Tab-Liste nach Text.clean, @param seen null = Karte gerade nicht zu lesen, @param paul +10 vom Bürgermeister
	 */
	public void update(List<String> sidebar, List<String> lines, DungeonMap seen, boolean paul, long now) {
		long start = runs.clearingSince();
		if (start < 0) return;
		if (start != run) reset(start);
		boolean next = readSidebar(sidebar, now), changed = !lines.equals(tab);
		if (changed) readTab(lines, now);
		if (seen != null) {
			if (map != null && done(seen) > done(map)) doneAt = now;
			map = seen;
		}
		if (rooms < 0 || secrets < 0 || puzzles == null) return;
		int late = late((now - run) / 1000, limit());
		if (open && !next && (changed || now - numberAt >= LAG_MS)) learn(late, now);
		int fields = fields(), done = Math.min(fields, rooms + (bloodDone(now) ? 1 : 2)), left = fields - done, last = score;
		score = 100 - late + 60 * done / fields + 20 + Math.max(0, 80 * done / fields - penalty()) + secretScore() + Math.min(5, crypts) + bonus(paul);
		Missing m = missing(left);
		boolean even = !uneven(now), due = even && m.from() > warned && score >= m.from() && score < S_PLUS;
		if (due) {
			warned = m.from();
			alert = new Alert(score, m.from(), m.text(), now);
		} else if (even && shown(now) != null) alert = score < S_PLUS ? new Alert(score, alert.from(), m.text(), alert.at()) : null;
		if (due || score >= PUZZLE && (score != last || !m.equals(missing))) note(now, score + " " + m.text() + (due ? " (shown)" : ""));
		missing = m;
	}

	private void readTab(List<String> lines, long now) {
		tab = lines;
		List<TabLines.Puzzle> list = new ArrayList<>();
		int count = -1, before = rooms;
		for (String l : lines) {
			if (TabLines.rooms(l) >= 0) rooms = TabLines.rooms(l);
			if (TabLines.secrets(l) >= 0) secrets = TabLines.secrets(l);
			if (TabLines.puzzles(l) >= 0) count = TabLines.puzzles(l);
			TabLines.Team t = TabLines.team(l);
			if (t != null && t.name().equals("Crypts")) crypts = t.count();
			if (t != null && t.name().equals("Team Deaths")) deaths = t.count();
			TabLines.Puzzle p = TabLines.puzzle(l);
			if (p != null) list.add(p);
		}
		tabAt = now;
		if (rooms != before) roomsAt = now;
		if (list.size() == count) puzzles = list;
	}

	/** Vor der Tab-Liste zu lesen. @return neue Zahl? */
	private boolean readSidebar(List<String> sidebar, long now) {
		for (String l : sidebar) {
			Matcher m = CLEARED.matcher(l);
			if (!m.find()) continue;
			int n = Integer.parseInt(m.group(2));
			if (n == number) return false;
			cleared = Integer.parseInt(m.group(1));
			number = n;
			numberAt = now;
			open = true;
			before = fresh;
			roomsBefore = rooms;
			plainBefore = puzzles == null ? -1 : plain();
			return true;
		}
		return false;
	}

	/**
	 * Was in der Sidebar über der eigenen Rechnung liegt, sind Mimic, Prince und Bats. Genau stimmt das nur, wenn sich um die Zahl herum nichts
	 * geändert hat; sonst zeigt sie, wie viel es mindestens ist.
	 */
	private void learn(int late, long now) {
		open = false;
		int fields = fields();
		if (rooms == roomsBefore) for (int n = MIN_FIELDS; n <= MAX_FIELDS; n++) if (Math.round(100f * rooms / n) == cleared) fits[n]++;
		if (fields() != fields) learned = 0;
		int plain = plain(), found = number - Math.max(plainBefore, plain);
		if (late == 0 && (plain == plainBefore || found > learned + before)) {
			learned = Math.max(learned, found);
			fresh -= before;
		}
		note(now, "sidebar " + number + " (" + cleared + "%) own " + plainBefore + "/" + plain + " rooms " + rooms + "/" + fields() + " secrets " + secrets + "% crypts " + crypts
				+ " deaths " + deaths + " bonus " + learned + "+" + fresh + " chat " + said);
	}

	/** Mimic, Prince und Bats, dazu Paul. Acht ohne ihn gibt es so gut wie nie: Dann rechnet Hypixel seine zehn schon in die Sidebar. */
	private int bonus(boolean paul) {
		int found = paul && learned >= MAX_BONUS ? learned - PAUL : learned;
		return Math.min(MAX_BONUS, Math.max(found + fresh, said)) + (paul ? PAUL : 0);
	}

	private static int done(DungeonMap m) {
		return (m.trap() == Room.DONE ? 1 : 0) + (m.yellow() == Room.DONE ? 1 : 0) + (m.blood() == Room.DONE ? 1 : 0);
	}

	/**
	 * Zeigt erst die Tab-Liste, dass Blood geschafft ist, zählte er bis zum Haken auf der Karte doppelt. Zeigt erst die Karte einen fertigen Raum,
	 * stimmt der Text nicht, bis die Tab-Liste eine Sekunde später nachkommt.
	 */
	private boolean uneven(long now) {
		long watcher = runs.watcherDone();
		return watcher >= 0 && roomsAt >= watcher + WATCHER_MIN_MS && !bloodDone(now) || doneAt >= tabAt && doneAt != roomsAt && now < doneAt + LAG_MS;
	}

	private void note(long now, String what) {
		if (log.size() < 300) log.add(Fmt.split(now - run) + " " + what);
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

	/** Felder der Karte. Hypixel nennt sie nirgends, aber „Completed Rooms: 33“ und „Cleared: 92%“ passen nur bei 36 zusammen; einmal kann Zufall sein. */
	private int fields() {
		int usual = FIELDS[number()], best = usual;
		for (int n = MIN_FIELDS; n <= MAX_FIELDS; n++) if (fits[n] > fits[best] && fits[n] > fits[usual] + 1) best = n;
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

	/** Das rechnet Hypixel vor dem Boss in die Sidebar, ohne Mimic, Prince und Bats. Die Räume kommen aus „Cleared“, denn das ist so alt wie die Zahl. */
	private int plain() {
		int n = fields(), c = Math.round(cleared * n / 100f);
		return cleared + 60 * c / n + Math.max(0, 80 * c / n - penalty()) + secretScore() + Math.min(5, crypts);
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
		if (text.isEmpty()) return fields <= 0 ? new Missing(SECRETS, "Only secrets left") : new Missing(ROOM, fields == 1 ? "1 room left" : "Rooms left");
		return new Missing(puzzle ? PUZZLE : ROOM, text);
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
				+ "\npuzzles=" + puzzles + "\nmap=" + map + "\n" + String.join("\n", log);
	}
}
