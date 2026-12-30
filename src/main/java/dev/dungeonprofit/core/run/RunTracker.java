package dev.dungeonprofit.core.run;

import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.text.TabLines;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Erkennt Runs und misst Laufzeit/Downtime (docs/DATENMODELL.md). Ohne Minecraft: bekommt Chatzeilen, Floor und Ticks.
 * Der Endblock endet 1 s nach der letzten XP-Zeile (Reihenfolge egal). XP-Zeilen kommen manchmal verspätet, dann wird bis 15 s
 * gewartet. Ein zweiter Block (EXTRA STATS geklickt) wird ignoriert.
 */
public final class RunTracker {
	static final long AFTER_XP_MS = 1_000, WAIT_XP_MS = 15_000, LEAVE_MS = 10 * 60_000, OLD_BLOCK_MS = 60 * 60_000, MAX_TICK_MS = 30_000;
	/** So weit darf die offizielle Zeit über bzw. unter der gesehenen liegen, bevor eine wiederholte Zeile als EXTRA STATS gilt (Lag) */
	static final long AHEAD_MS = 30_000, BEHIND_MS = 60_000, SAME_BLOCK_MS = 1_000;

	private enum State {IDLE, RUNNING, ENDING}

	/** Empfänger der Zeiten: laufend, je Tick. */
	public interface Clock {
		void add(long runMs, long downtimeMs);
	}

	private final Consumer<Run> onRun;
	private final Clock clock;
	private long downtimeCapMs = 10 * 60_000;
	private State state = State.IDLE;
	private String floor, server;
	/** Floor und Server des laufenden Runs (nach dem Verlassen zeigt die Sidebar schon den nächsten) */
	private String runFloor, runServer;
	private long startMs, blockMs, leftMs = -1, lastTick = -1;
	/** Es gab schon einen Run in dieser Session; {@code here}: im Dungeon oder Dungeon Hub, dort läuft die Uhr auch davor */
	private boolean afterRun, here;
	/** Downtime seit dem letzten Run, und wie viel davon seit dem letzten Lebenszeichen des Spielers */
	private long gapMs, idleMs;
	/** Zeit seit dem Verlassen eines laufenden Runs; zählt als Downtime, bis der Spieler zurückkommt */
	private long awayMs;
	/** letzter Weltwechsel, und Server des zuletzt beendeten Runs (dessen EXTRA STATS sind kein neues Ende) */
	private long joinedMs = -1;
	private String endedServer;
	/** Anfang des Runs nicht gesehen: Spiel mitten im Run gestartet */
	private boolean lateStart;
	/** {@code gapMs} und {@code idleMs} am Ende eines solchen Runs */
	private long lateGapMs, lateIdleMs;
	/** „☠ Defeated …“-Zeile des letzten Runs: kommt sie in der nächsten Lobby noch einmal, war es EXTRA STATS aus dem Verlauf */
	private String lastDefeated;
	private long lastDefeatedMs;
	/** „Team Score“-Zeile des letzten Runs, falls er gescheitert ist (dann gibt es keine „Defeated“-Zeile), und ihre Zeit */
	private String scoreLine, lastFailedScore;
	private long lastFailedMs;
	/** bis dahin gehören „Team Score“-Zeilen zu einem schon erkannten EXTRA STATS */
	private long oldBlockUntil = -1;
	/** {@code endedServer} vor dem gerade begonnenen Endblock */
	private String endedBefore;
	private boolean stopped;
	private long lastXpMs = -1;
	/** Die Zeile davor war „☠ Defeated …“ dieses Runs: nur direkt darunter meint „(NEW RECORD!)“ die Zeit */
	private boolean afterDefeated;
	private Run run;
	/** siehe {@link #endedAt()} */
	private long endedMs;
	private final Splits splits = new Splits();
	/** letzter Stand der Tab-Liste im laufenden Run, -1 = noch nichts gesehen */
	private int secrets = -1, crypts = -1, deaths = -1;
	private Map<String, DungeonClass> party = new LinkedHashMap<>();

	public RunTracker(Consumer<Run> onRun, Clock clock) {
		this.onRun = onRun;
		this.clock = clock;
	}

	public void setDowntimeCap(long ms) {
		downtimeCapMs = Math.max(0, ms);
	}

	public void setStopped(boolean s) {
		stopped = s;
	}

	public boolean stopped() {
		return stopped;
	}

	/** Im laufenden Run? Nicht, solange der Spieler ihn verlassen hat. */
	public boolean running() {
		return state == State.RUNNING && leftMs < 0;
	}

	/** Beginn des laufenden Runs, solange die Räume laufen; -1 = kein Run, verlassen oder schon im Boss */
	public long clearingSince() {
		return running() && !splits.boss() ? startMs : -1;
	}

	/** Wann der Watcher in diesem Run fertig war, -1 = noch nicht */
	public long watcherDone() {
		return splits.watcher();
	}

	public String floor() {
		return floor;
	}

	/** Ende des geschafften Runs, in dessen Dungeon der Spieler noch steht; 0 = keiner */
	public long endedAt() {
		return state == State.ENDING ? blockMs : endedMs;
	}

	/** Floor aus der Sidebar (null = keine Dungeon-Sidebar). */
	public void onFloor(String f) {
		onFloor(f, null, lastTick);
	}

	/** @param srv Server-Kürzel aus der Sidebar („m123AB“) oder null; anderer Server oder Floor = anderer Run */
	public void onFloor(String f, String srv, long now) {
		if (f == null) return;
		if (state == State.RUNNING) {
			if (runFloor == null) runFloor = f;
			if (runServer == null && leftMs < 0) runServer = srv;
			if (!f.equals(runFloor) || srv != null && runServer != null && !srv.equals(runServer)) {
				endedServer = runServer;
				fail(now);
			} else if (leftMs >= 0) { // zurück im selben Run
				if (awayMs > 0) clock.add(awayMs, -gapMs);
				awayMs = gapMs = idleMs = 0;
				leftMs = -1;
			}
		}
		floor = f;
		server = srv;
	}

	public void onWorldChange(long now) {
		joinedMs = now;
		if (state == State.RUNNING && leftMs < 0) leftMs = now;
		else if (state == State.ENDING) finish();
		endedMs = 0;
	}

	public void onChat(String line, long now) {
		boolean underTime = afterDefeated;
		afterDefeated = false;
		if (RunLines.start(line)) {
			if (state == State.ENDING) finish();
			// dieselbe Zeile noch einmal auf demselben Server (Reconnect, Klick auf Mort): der Run läuft weiter
			if (state == State.RUNNING && leftMs < 0 && server != null && server.equals(runServer)) return;
			if (state == State.RUNNING) fail(now);
			state = State.RUNNING;
			startMs = now;
			runFloor = floor;
			runServer = server;
			leftMs = -1;
			awayMs = gapMs = idleMs = 0;
			splits.start(now);
			secrets = crypts = deaths = -1;
			party = new LinkedHashMap<>();
			return;
		}
		RunLines.Score score = RunLines.score(line);
		RunLines.Defeated defeated = RunLines.defeated(line);
		if (score != null && state != State.ENDING && now <= oldBlockUntil) return;
		if (state == State.IDLE) {
			if (line.equals(lastFailedScore) && now - lastFailedMs <= OLD_BLOCK_MS) return;
			// Ende eines Runs ohne gesehenen Anfang, z. B. nach Absturz und Reconnect
			if (score == null && defeated == null || joinedMs < 0 || floor == null || server == null || server.equals(endedServer)) return;
			state = State.RUNNING;
			lateStart = true;
			lateGapMs = gapMs;
			lateIdleMs = idleMs;
			gapMs = idleMs = 0;
			startMs = joinedMs;
			runFloor = floor;
			runServer = server;
			leftMs = -1;
			splits.reset();
			secrets = crypts = deaths = -1;
			party = new LinkedHashMap<>();
		}
		if (state == State.RUNNING) {
			// die Floor-Überschrift allein beweist kein Ende, sie steht auch anderswo
			if (score == null && defeated == null) {
				splits.line(line, now);
				return;
			}
			state = State.ENDING;
			endedBefore = endedServer;
			endedServer = runServer;
			scoreLine = null;
			blockMs = now;
			lastXpMs = -1;
			run = new Run();
			run.floor = runFloor != null ? runFloor : floor;
			run.millis = now - startMs;
			run.endedAt = now;
			run.splits = splits.end(run.floor, now);
		}
		if (score != null) {
			scoreLine = line;
			run.score = score.score();
			run.rank = score.rank();
		}
		if (defeated != null) {
			boolean again = line.equals(lastDefeated) && now - lastDefeatedMs <= OLD_BLOCK_MS;
			if (again && !lateStart && !fits(defeated.millis())) { // EXTRA STATS des letzten Runs: der laufende geht weiter
				run = null;
				state = State.RUNNING;
				endedServer = endedBefore;
				gapMs = idleMs = 0;
				oldBlockUntil = now + SAME_BLOCK_MS;
				return;
			}
			if (again && lateStart) {
				run = null;
				oldBlockUntil = now + SAME_BLOCK_MS;
				state = State.IDLE;
				lateStart = false;
				gapMs = lateGapMs;
				idleMs = lateIdleMs;
				return;
			}
			lastDefeated = line;
			lastDefeatedMs = now;
			afterDefeated = true;
			run.completed = true;
			run.record = defeated.record();
			if (defeated.millis() > 0) {
				run.millis = defeated.millis();
				run.official = true;
			}
		}
		if (underTime && RunLines.record(line)) run.record = true;
		double cata = RunLines.cata(line);
		if (cata >= 0) {
			run.cata = cata;
			lastXpMs = now;
		}
		RunLines.Xp xp = RunLines.xp(line);
		if (xp != null) {
			lastXpMs = now;
			run.xp.put(xp.clazz(), xp);
			if (!xp.teamBonus()) run.played = xp.clazz();
		}
	}

	/** Kann der laufende Run, dessen Anfang gesehen wurde, so lange gedauert haben? */
	private boolean fits(long official) {
		long seen = blockMs - startMs;
		return official <= seen + AHEAD_MS && official >= seen - BEHIND_MS;
	}

	/** Zeile der Tab-Liste mit Team-Zahlen, zählt nur im laufenden Run. */
	public void onTab(TabLines.Team t) {
		if (state == State.IDLE || leftMs >= 0) return;
		switch (t.name()) {
			case "Secrets Found" -> secrets = t.count();
			case "Crypts" -> crypts = t.count();
			default -> deaths = t.count();
		}
	}

	/** Mitspieler aus der Tab-Liste, zählt nur im laufenden Run (vorher stehen dort noch andere). */
	public void onMate(TabLines.Player p) {
		if (state != State.IDLE && leftMs < 0) party.put(p.name(), p.clazz());
	}

	/** @param here im Dungeon oder Dungeon Hub */
	public void onArea(boolean here) {
		this.here = here;
	}

	/** Lebenszeichen: Spieler bewegt sich, benutzt ein Menü oder bekommt Mitspieler vom Party Finder. */
	public void onActivity() {
		idleMs = 0;
	}

	/** Steht die Uhr, weil der Spieler zu lange nichts getan hat? */
	public boolean paused() {
		return idleMs >= downtimeCapMs;
	}

	public long downtimeCap() {
		return downtimeCapMs;
	}

	/** Jeden Tick, auch im Ladebildschirm. */
	public void tick(long now) {
		long d = lastTick < 0 ? 0 : now - lastTick;
		lastTick = now;
		if (d < 0 || d > MAX_TICK_MS) d = 0; // Spiel war zu / Rechner im Standby
		if (state == State.ENDING && (lastXpMs >= 0 && now - lastXpMs >= AFTER_XP_MS || now - blockMs >= WAIT_XP_MS)) finish();
		if (state == State.RUNNING && leftMs >= 0 && now - leftMs >= LEAVE_MS) fail(now);
		if (stopped) return;
		if (state == State.RUNNING && leftMs < 0) clock.add(d, 0);
		else if (state != State.IDLE || afterRun || here) {
			if (state == State.RUNNING) awayMs += d;
			long add = Math.min(d, Math.max(0, downtimeCapMs - idleMs));
			idleMs += add;
			gapMs += add;
			if (add > 0) clock.add(0, add);
		}
	}

	private void finish() {
		Run r = run;
		run = null;
		state = State.IDLE;
		afterRun = true;
		if (r == null) return;
		endedMs = r.completed ? r.endedAt : 0;
		if (lateStart && !stopped) {
			// gesehene Zeit nachbuchen; lief die Uhr weiter, stand sie bisher als Downtime da
			long seen = Math.max(0, blockMs - startMs), add = r.official ? Math.min(seen, r.millis) : seen;
			clock.add(add, -Math.min(add, lateGapMs));
		}
		lateStart = false;
		if (r.score > 0) {
			lastFailedScore = r.completed ? null : scoreLine;
			lastFailedMs = r.endedAt;
		}
		r.secrets = secrets;
		r.crypts = crypts;
		r.deaths = deaths;
		r.party = party;
		onRun.accept(r);
	}

	private void fail(long now) {
		run = new Run();
		run.floor = runFloor != null ? runFloor : floor;
		// verlassen: der Run endete mit dem Weltwechsel, die Zeit danach steht schon als Downtime da
		run.endedAt = leftMs >= 0 ? leftMs : now;
		run.millis = run.endedAt - startMs;
		if (leftMs < 0) gapMs = idleMs = 0;
		awayMs = 0;
		splits.reset();
		finish();
	}

	/** Neue Session: vor dem ersten Run zählt Downtime nur im Dungeon Hub. */
	public void resetGap() {
		afterRun = false;
		gapMs = idleMs = 0;
	}
}
