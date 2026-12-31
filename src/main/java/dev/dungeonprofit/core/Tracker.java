package dev.dungeonprofit.core;

import dev.dungeonprofit.core.chest.ChestOffer;
import dev.dungeonprofit.core.chest.ChestTracker;
import dev.dungeonprofit.core.chest.Croesus;
import dev.dungeonprofit.core.chest.Valuer;
import dev.dungeonprofit.core.event.Mayor;
import dev.dungeonprofit.core.event.XpNotice;
import dev.dungeonprofit.core.rtca.ClassBook;
import dev.dungeonprofit.core.rtca.ClassMenuParser;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.rtca.RtcaCalc;
import dev.dungeonprofit.core.rtca.XpRates;
import dev.dungeonprofit.core.run.Area;
import dev.dungeonprofit.core.run.Records;
import dev.dungeonprofit.core.run.Run;
import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.run.RunTracker;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.core.text.Patterns;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Verbindet alles: Chat/Menü/Ticks hinein, Zahlen für das Panel heraus. Nur im Client-Thread benutzen. */
public final class Tracker {
	/**
	 * @param normal ohne Event und Tagesbonus, @param event als bliebe das laufende bis zum Schluss
	 * @param maxed mit vollen Boni und Score 300 ({@link XpRates#maxed}), zum Vergleich mit anderen Mods; null = für den Floor unbekannt
	 * @param own XP pro Run als zuletzt gespielte Klasse, @param team für jede andere als Team Bonus, im Schnitt
	 * @param unmeasured Klassen, die noch Runs brauchen, für die auf dem Floor aber noch nie XP kamen
	 */
	public record Rtca(RtcaCalc.Result normal, RtcaCalc.Result event, RtcaCalc.Result maxed, double own, double team, String floor, List<DungeonClass> unmeasured) {
	}

	/** Laufender Bonus auf Klassen-XP. @param factor 1 + Anteil am Tabellenwert, 1 = keiner, @param until Ende in ms, 0 = unbekannt */
	public record Bonus(String name, double factor, long until) {
	}

	/** Run bei Croesus. @param floor null = unbekannt, @param end sein Ende, 0 = unbekannt */
	private record Picked(String floor, long end) {
	}

	private static final Pattern SELECTED = Patterns.of("chat.class", "^You have selected the (\\w+) Dungeon Class!$");

	public Stats session, total;
	/** je SkyBlock-Profil, siehe {@link #setProfile} */
	public Records records;
	/** sein Name, leer = noch nicht gesehen */
	public String profile = "";
	public ClassBook classes;
	public XpRates rates;
	/** ungeöffnete Runs bei Croesus laut Tab-Liste, -1 = unbekannt */
	public int unclaimed = -1;
	/** Run oder Truhe gebucht, noch nicht gespeichert */
	public boolean unsaved;
	/** Truhen im gerade offenen Croesus- oder Truhen-Menü, sonst leer */
	public java.util.List<ChestOffer> menu = java.util.List.of();
	public final Valuer valuer;
	public final ChestTracker chests;
	public final RunTracker runs;
	public final Area area = new Area();
	private Mayor mayor = Mayor.NONE;
	private long mayorUntil;
	public final XpNotice notice = new XpNotice();
	public final HealerAlert alert = new HealerAlert();
	public final ScoreAlert score;
	/** null = zuletzt geschaffter Floor */
	public String rtcaFloor;
	public long newSessionMs = 60 * 60_000;
	private long now, repricedFor = -1;
	private final Croesus croesus = new Croesus();
	/** gerade in der Übersicht angeklickt, und der Run, dessen Menü seitdem offen war (null = keins) */
	private Picked clicked, picked;
	/** wann das Run-Menü zuletzt offen war */
	private long pickedAt;
	/** abgeschlossene Sessions: bei Croesus liegen auch Truhen von gestern */
	public java.util.function.Supplier<List<Stats>> past = List::of;
	/** bekommt jede abgeschlossene Session (zum Speichern) */
	public java.util.function.Consumer<Stats> onSessionEnd = s -> {
	};

	public Tracker(Stats session, Stats total, Records records, ClassBook classes, XpRates rates, Valuer valuer) {
		this.session = session != null ? session : new Stats();
		this.session.log = true;
		this.total = total != null ? total : new Stats();
		use(records, classes, rates);
		this.valuer = valuer;
		this.chests = new ChestTracker(valuer);
		this.chests.floor = this::chestFloor;
		this.chests.run = this::chestRun;
		this.runs = new RunTracker(this::onRun, (run, down) -> {
			this.session.runMs += run;
			this.total.runMs += run;
			this.session.downtimeMs += down;
			this.total.downtimeMs += down;
		});
		this.score = new ScoreAlert(runs);
	}

	/** Profilwechsel: Klassen, Bestzeiten und XP-Messung austauschen (null = leer). */
	public void setProfile(Records r, ClassBook c, XpRates x) {
		use(r, c, x);
		unclaimed = -1;
	}

	private void use(Records r, ClassBook c, XpRates x) {
		records = r != null ? r : new Records();
		classes = c != null ? c : new ClassBook();
		rates = (x != null ? x : new XpRates()).repair();
		// Datei von vor 0.4.0: die Klasse steht erst in den letzten Runs
		if (classes.played == null) session.runLog.stream().map(e -> e.played).filter(java.util.Objects::nonNull).reduce((a, b) -> b).ifPresent(p -> classes.played = p);
	}

	public void setMayor(Mayor m, long until) {
		mayor = m == null ? Mayor.NONE : m;
		mayorUntil = until;
	}

	/** Bürgermeister, solange seine Amtszeit läuft. */
	public Mayor mayor(long at) {
		return at < mayorUntil ? mayor : Mayor.NONE;
	}

	public long mayorUntil() {
		return mayorUntil;
	}

	/** Bekannter Bonus auf Klassen-XP: Bürgermeister und Ansage im Chat zusammengezählt, 1 = keiner. */
	private double knownBonus(long at) {
		return mayor(at).classXpFactor() + notice.factor() - 1;
	}

	public Bonus bonus(long at) {
		Mayor m = mayor(at);
		boolean term = m.classXpFactor() != 1, event = notice.factor() != 1;
		String name = term && event ? m.name() + " + " + notice.name() : term ? m.name() : event ? notice.name() : "XP event";
		return new Bonus(name, rates.factor(knownBonus(at)), term && !event ? mayorUntil : 0);
	}

	/** Eigene Klasse aus der Tab-Liste, dort nur mit ganzem Level. */
	public void onOwnClass(ClassMenuParser.Reading r) {
		classes.read(r);
		classes.played = r.clazz();
	}

	/** @param raw Zeile mit Farbcodes, @param clean dieselbe nach Text.clean */
	public void onChat(String raw, String clean, long at) {
		now = at;
		notice.onChat(clean, at);
		alert.onChat(clean, at);
		score.onChat(clean, at);
		if (clean.startsWith("Party Finder > ")) runs.onActivity();
		Matcher m = SELECTED.matcher(clean);
		if (m.matches() && DungeonClass.of(m.group(1)) != null) classes.played = DungeonClass.of(m.group(1));
		// auch am Ende: nach einem Neustart mitten im Run fehlt der Anfang
		if (RunLines.start(clean) || RunLines.score(clean) != null) activity(at);
		runs.onChat(clean, at);
		if (!runs.stopped() && chests.onChat(raw, at, session, total)) {
			activity(at);
			unsaved = true;
		}
	}

	/** Zweimal pro Sekunde. @param sidebar nach Text.clean, @param active Spieler bewegt sich oder benutzt ein Menü */
	public void onSidebar(List<String> sidebar, boolean active, long at) {
		area.onSidebar(sidebar);
		runs.onFloor(area.floor(), area.server(), at);
		if (area.here() && active && !runs.stopped()) activity(at);
		runs.onArea(area.here());
		if (active) runs.onActivity();
	}

	public void onChestMenu(ChestOffer offer, Boolean rerolled, long at) {
		activity(at);
		if (!runs.stopped()) chests.onMenu(offer, rerolled, at, session, total);
	}

	/** Croesus-Übersicht offen. */
	public void onCroesus(long at) {
		activity(at);
		otherRun();
	}

	/** Klick in die Croesus-Übersicht, nur beobachtet: der Titel des nächsten Menüs nennt den Run nicht. */
	public void onCroesusClick(int page, List<Croesus.Entry> entries, int slot) {
		List<Stats> logs = new ArrayList<>(past.get());
		logs.add(session);
		long end = croesus.click(page, entries, slot, logs, profile);
		// daneben, oder ein Doppelklick, bei dem der Kopf schon am Mauszeiger hängt: der erste Klick gilt weiter
		entries.stream().filter(e -> e.slot() == slot).forEach(e -> clicked = new Picked(e.floor(), end));
	}

	/** Menü eines Runs bei Croesus offen. @param floor aus dem Titel oder null */
	public void onRunMenu(String floor, long at) {
		activity(at);
		if (clicked != null && floor != null && !fits(floor, clicked.floor())) clicked = null; // ein anderer Run ging auf
		if (picked == null) picked = clicked != null ? clicked : new Picked(floor, 0);
		clicked = null;
		pickedAt = at;
	}

	/** Passt der Titel zum angeklickten Eintrag? Ob er den Master Mode nennt, ist nicht belegt: „F7“ kann auch M7 sein. */
	private static boolean fits(String title, String clicked) {
		return title.equals(clicked) || title.equals(clicked.replace('M', 'F'));
	}

	/** Geschaffte Runs laut Hypixel (Catacombs Profile). @return true, wenn die Zahl neu ist */
	public boolean onCompletions(String floor, int count) {
		boolean fresh = records.read(floor, count, now);
		unsaved |= fresh;
		return fresh;
	}

	private void otherRun() {
		picked = null;
		if (runs.stopped()) chests.onOtherRun();
		else chests.onOtherRun(session, total);
	}

	/** Gehören die Truhen zum Run-Menü? Sonst zum gerade beendeten Run (solche Menüs gibt es auch bei Mort vor dem Run). */
	private boolean atCroesus() {
		return picked != null && pickedAt > runs.endedAt();
	}

	private long chestRun() {
		return atCroesus() ? picked.end() : runs.endedAt();
	}

	private String chestFloor() {
		if (atCroesus() && picked.floor() != null) return picked.floor();
		return runs.floor() != null ? runs.floor() : shownFloor();
	}

	public void onWorldChange(long at) {
		clicked = null;
		alert.reset();
		area.onWorldChange();
		runs.onWorldChange(at);
		otherRun();
	}

	public void tick(long at) {
		now = at;
		valuer.claimTax = mayor(at).quadTaxes() ? 0.04 : 0.01;
		runs.tick(at);
		if (runs.running()) session.lastActivityMs = at;
		if (!runs.stopped()) unsaved |= chests.tick(at, session, total);
		if (valuer.updatedAt() != repricedFor) {
			repricedFor = valuer.updatedAt();
			unsaved |= chests.reprice(session, total);
		}
	}

	/** Dungeon-Aktivität; nach langer Pause beginnt vorher eine neue Session. */
	private void activity(long at) {
		boolean pause = newSessionMs > 0 && session.lastActivityMs > 0 && at - session.lastActivityMs > newSessionMs;
		if (pause) resetSession();
		if (pause || session.startedMs == 0) session.startedMs = at;
		session.lastActivityMs = at;
	}

	public void resetSession() {
		Stats old = session;
		chests.onSessionEnd(old);
		session = new Stats();
		session.log = true;
		if (!old.isEmpty()) onSessionEnd.accept(old);
		runs.resetGap();
	}

	public void resetTotal() {
		total = new Stats();
	}

	private void onRun(Run r) {
		unsaved = true;
		records.add(r); // zuerst: gibt dem Run seine Nummer
		r.profile = profile;
		if (!runs.stopped()) {
			if (session.startedMs == 0) session.startedMs = r.endedAt - r.millis;
			session.add(r);
			total.add(r);
			session.lastActivityMs = now;
		}
		if (r.completed && unclaimed >= 0) unclaimed++; // bis die Tab-Liste im Hub den echten Wert zeigt
		if (r.played != null) classes.played = r.played;
		r.xp.values().forEach(x -> classes.gain(x.clazz(), x.amount()));
		if (!r.completed) return;
		// zu Ende gegangen, während der Spieler auf SkyBlock war: dann kommt keine neue Ansage
		if (notice.factor() != 1 && rates.without(r, knownBonus(now), mayor(now).classXpFactor(), now)) notice.clear();
		rates.addRun(r, knownBonus(now), now);
	}

	public String shownFloor() {
		if (done(session)) return session.lastFloor;
		if (done(total)) return total.lastFloor;
		return session.lastFloor != null ? session.lastFloor : total.lastFloor;
	}

	/** Zuletzt geschaffter Floor bekannt? Vor dem ersten geschafften Run steht in {@code lastFloor} ein gescheiterter. */
	private static boolean done(Stats s) {
		Stats.Floor f = s.floors.get(s.lastFloor);
		return f != null && f.runs > 0;
	}

	/** @return null, wenn Klassen-XP oder Floor fehlen */
	public Rtca rtca(long at) {
		String floor = rtcaFloor != null ? rtcaFloor : shownFloor();
		if (floor == null || !classes.complete()) return null;
		Map<DungeonClass, RtcaCalc.Rate> each = rates.rates(floor, 1);
		RtcaCalc.Result normal = RtcaCalc.calc(classes.xp, each), event = RtcaCalc.calc(classes.xp, rates.rates(floor, bonus(at).factor()));
		if (normal == null || event == null) return null;
		double team = each.entrySet().stream().filter(e -> e.getKey() != classes.played).mapToDouble(e -> e.getValue().off()).average().orElse(0);
		List<DungeonClass> unmeasured = !rates.measured(floor) ? List.of() : Arrays.stream(DungeonClass.values()).filter(c -> normal.plays().get(c) > 0 && !rates.measured(floor, c)).toList();
		return new Rtca(normal, event, RtcaCalc.calc(classes.xp, RtcaCalc.flat(XpRates.maxed(floor))), rates.main(floor, classes.played), team, floor, unmeasured);
	}
}
