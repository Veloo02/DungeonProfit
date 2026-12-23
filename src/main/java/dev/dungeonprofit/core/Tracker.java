package dev.dungeonprofit.core;

import dev.dungeonprofit.core.chest.ChestOffer;
import dev.dungeonprofit.core.chest.ChestTracker;
import dev.dungeonprofit.core.chest.Valuer;
import dev.dungeonprofit.core.event.Mayor;
import dev.dungeonprofit.core.rtca.ClassBook;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.rtca.RtcaCalc;
import dev.dungeonprofit.core.rtca.XpRates;
import dev.dungeonprofit.core.run.Records;
import dev.dungeonprofit.core.run.Run;
import dev.dungeonprofit.core.run.RunLines;
import dev.dungeonprofit.core.run.RunTracker;
import dev.dungeonprofit.core.run.Stats;

/** Verbindet alles: Chat/Menü/Ticks hinein, Zahlen für das Panel heraus. Nur im Client-Thread benutzen. */
public final class Tracker {
	/** @param bonus Faktor aller aktiven XP-Boni, @param unknown davon unbekannter Anteil (nur gemessen) */
	public record Rtca(RtcaCalc.Result now, RtcaCalc.Result normal, double bonus, double unknown, double mainXp, String floor, boolean estimated) {
	}

	public Stats session, total;
	/** je SkyBlock-Profil, siehe {@link #setProfile} */
	public Records records;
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
	private Mayor mayor = Mayor.NONE;
	private long mayorUntil;
	private DungeonClass lastPlayed;
	/** null = zuletzt geschaffter Floor */
	public String rtcaFloor;
	public long newSessionMs = 60 * 60_000;
	private long now, repricedFor = -1;
	/** Floor laut Titel des Croesus-Run-Menüs, null = Truhen des gerade beendeten Runs */
	private String menuFloor;
	/** bekommt jede abgeschlossene Session (zum Speichern) */
	public java.util.function.Consumer<Stats> onSessionEnd = s -> {
	};

	public Tracker(Stats session, Stats total, Records records, ClassBook classes, XpRates rates, Valuer valuer) {
		this.session = session != null ? session : new Stats();
		this.session.log = true;
		this.total = total != null ? total : new Stats();
		this.records = records != null ? records : new Records();
		this.classes = classes != null ? classes : new ClassBook();
		this.rates = rates != null ? rates : new XpRates();
		this.valuer = valuer;
		this.chests = new ChestTracker(valuer);
		this.chests.floor = this::chestFloor;
		this.runs = new RunTracker(this::onRun, (run, down) -> {
			this.session.runMs += run;
			this.total.runMs += run;
			this.session.downtimeMs += down;
			this.total.downtimeMs += down;
		});
	}

	/** Profilwechsel: Klassen, Bestzeiten und XP-Messung austauschen (null = leer). */
	public void setProfile(Records r, ClassBook c, XpRates x) {
		records = r != null ? r : new Records();
		classes = c != null ? c : new ClassBook();
		rates = x != null ? x : new XpRates();
		lastPlayed = null;
		unclaimed = -1;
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

	/** @param raw Zeile mit Farbcodes, @param clean dieselbe nach Text.clean */
	public void onChat(String raw, String clean, long at) {
		now = at;
		// auch am Ende: nach einem Neustart mitten im Run fehlt der Anfang
		if (RunLines.start(clean) || RunLines.score(clean) != null) activity(at);
		runs.onChat(clean, at);
		if (!runs.stopped() && chests.onChat(raw, at, session, total)) {
			activity(at);
			unsaved = true;
		}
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

	/** Menü eines Runs bei Croesus offen. @param floor aus dem Titel oder null */
	public void onRunMenu(String floor, long at) {
		activity(at);
		if (floor != null) menuFloor = floor;
	}

	private void otherRun() {
		menuFloor = null;
		if (runs.stopped()) chests.onOtherRun();
		else chests.onOtherRun(session, total);
	}

	private String chestFloor() {
		return menuFloor != null ? menuFloor : runs.floor() != null ? runs.floor() : shownFloor();
	}

	public void onWorldChange(long at) {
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
		if (pause && !session.isEmpty()) resetSession();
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
		if (!runs.stopped()) {
			if (session.startedMs == 0) session.startedMs = r.endedAt - r.millis;
			session.add(r);
			total.add(r);
			session.lastActivityMs = now;
		}
		if (r.completed && unclaimed >= 0) unclaimed++; // bis die Tab-Liste im Hub den echten Wert zeigt
		records.add(r);
		if (r.played != null) lastPlayed = r.played;
		double known = mayor(now).classXpFactor();
		r.xp.values().forEach(x -> classes.gain(x.clazz(), x.amount()));
		if (r.completed) rates.addRun(r.floor, r.xp.values(), r.sPlus(), known, now);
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
		double known = mayor(at).classXpFactor();
		double factor = rates.factor(known);
		RtcaCalc.Result with = RtcaCalc.calc(classes.xp, rates.rates(floor, factor), lastPlayed);
		RtcaCalc.Result normal = RtcaCalc.calc(classes.xp, rates.rates(floor, 1), lastPlayed);
		if (with == null || normal == null) return null;
		double main = 0;
		for (DungeonClass c : DungeonClass.values()) main += rates.main(floor, c) * factor / DungeonClass.values().length;
		return new Rtca(with, normal, factor, known > 1 ? 1 : factor, main, floor, !rates.measured(floor) || !classes.exact());
	}
}
