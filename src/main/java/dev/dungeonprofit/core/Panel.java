package dev.dungeonprofit.core;

import dev.dungeonprofit.core.event.Mayor;
import dev.dungeonprofit.core.rtca.ClassXp;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.rtca.XpRates;
import dev.dungeonprofit.core.run.Area;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.core.text.Fmt;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Zeilen des Panels und seiner Hover-Fenster als Daten (Farben als Bedeutung, gezeichnet wird in hud/). */
public final class Panel {
	public enum Tone {TEXT, LABEL, MUTED, GOOD, BAD, WARN, GOLD, ACCENT}

	/** Wo das Panel zu sehen ist. */
	public enum Show {
		/** nach einem Run bis zum Start des nächsten und im Dungeon Hub */
		AFTER_RUNS("After runs + hub"),
		/** auch im laufenden Run */
		DUNGEONS("Dungeons + hub"),
		ALWAYS("Everywhere");

		public final String label;

		Show(String label) {
			this.label = label;
		}

		public Show next() {
			return values()[(ordinal() + 1) % values().length];
		}

		/** @param running auch noch bis zu 10 min nach dem Verlassen eines Runs (Reconnect), im Hub zählt das nicht */
		public boolean visible(Area area, boolean running) {
			return this == ALWAYS || area.hub() || area.dungeon() && (this == DUNGEONS || !running);
		}
	}

	public record Seg(String text, Tone tone) {
	}

	/** @param id Zeilenname für Hover und Ein/Aus */
	public record Row(String id, String label, List<Seg> value) {
	}

	private Panel() {
	}

	private static Seg s(String t, Tone tone) {
		return new Seg(t, tone);
	}

	public static List<Row> rows(Tracker t, Stats st, boolean withDowntime, long now) {
		List<Row> out = new ArrayList<>();
		String floor = t.shownFloor();
		int runs = st.runs();
		out.add(new Row("time", "Time", List.of(s(hm(st.totalMs()), Tone.TEXT), s(" (" + (st.downtimeMs < 500 ? "0:00" : clock(st.downtimeMs)) + " DT)", Tone.MUTED))));
		out.add(new Row("runtime", "Run Time", List.of(s("AVG ", Tone.MUTED), s(clock(st.average(floor)), Tone.TEXT),
				s(" PB ", Tone.MUTED), s(clock(st.best(floor)), Tone.GOLD))));
		out.add(new Row("runs", "Runs", List.of(s(Integer.toString(runs), Tone.TEXT), s(" (" + rate(st.perHour(runs, withDowntime)) + "/h)", Tone.MUTED))));
		if (runs == 0) out.add(new Row("splus", "S+", List.of(s("–", Tone.MUTED))));
		else {
			long pct = Math.round(100.0 * st.sPlus() / runs);
			out.add(new Row("splus", "S+", List.of(s(pct + "%", pct >= 80 ? Tone.GOOD : pct >= 50 ? Tone.WARN : Tone.BAD),
					s(" (" + st.sPlus() + "/" + runs + ")", Tone.MUTED))));
		}
		double p = st.profit(), ph = st.perHour(p, withDowntime);
		out.add(new Row("profit", "Profit", List.of(s(Fmt.shortNumber(p) + (st.unpriced.isEmpty() ? "" : " ?"), p < 0 ? Tone.BAD : Tone.GOOD),
				s(" (" + (Double.isNaN(ph) ? "–" : Fmt.shortNumber(ph)) + "/h)", Tone.MUTED))));
		out.add(new Row("rtca", "RTCA", rtca(t, now)));
		return out;
	}

	/** Nur eine obere Grenze bekannt: Hypixel meldete für die schnellste eigene Zeit keinen neuen Rekord. */
	private static boolean openPb(Tracker t, String floor) {
		return t.records.get(floor) > 0 && !t.records.exact(floor);
	}

	private static List<Seg> rtca(Tracker t, long now) {
		if (!t.classes.complete()) return List.of(s("open Dungeoneering", Tone.WARN));
		Tracker.Rtca r = t.rtca(now);
		if (r == null) return List.of(s("play a run", Tone.MUTED));
		long all = r.normal().runs();
		if (all == 0) return List.of(s("done", Tone.GOOD));
		DungeonClass me = t.classes.played;
		List<Seg> out = new ArrayList<>();
		if (me == null) out.add(s(Long.toString(all), Tone.TEXT));
		else {
			out.add(s(me.letter() + " ", Tone.ACCENT));
			if (enough(r, me)) { // dahinter die Klasse, zu der man wechseln sollte
				out.add(s("done", Tone.GOOD));
				out.add(s(" → ", Tone.MUTED));
				me = r.normal().most();
				out.add(s(me.letter() + " ", Tone.ACCENT));
			}
			long own = r.normal().plays().get(me);
			out.add(s(Long.toString(own), Tone.TEXT));
			if (own != all) out.add(s(" (" + all + ")", Tone.MUTED));
		}
		if (!estimates(t, r).isEmpty()) out.add(s(" est.", Tone.MUTED));
		return out;
	}

	/** Braucht die Klasse keine eigenen Runs mehr? Dann ist sie 50, oder den Rest bringt der Team Bonus. */
	private static boolean enough(Tracker.Rtca r, DungeonClass c) {
		return r.normal().plays().get(c) == 0;
	}

	/** Was an der Zahl noch geschätzt ist und wie es weggeht; leer = alles gemessen. */
	private static List<Row> estimates(Tracker t, Tracker.Rtca r) {
		List<Row> out = new ArrayList<>();
		if (!t.rates.measured(r.floor())) line(out, "est. until your first " + r.floor() + " run", "", Tone.WARN);
		if (t.rates.rough(r.floor())) line(out, "est. until the event is known", "rejoin SkyBlock", Tone.WARN);
		if (!r.unmeasured().isEmpty()) line(out, "est. until your party has", String.join(", ", r.unmeasured().stream().map(c -> c.label).toList()), Tone.WARN);
		if (!t.classes.exact()) line(out, "est. until you open", "Dungeoneering", Tone.WARN);
		return out;
	}

	private static boolean done(Tracker t, DungeonClass c) {
		return t.classes.xp.get(c) >= ClassXp.LEVEL_50;
	}

	private static long percent(double factor) {
		return Math.round((factor - 1) * 100);
	}

	/** Anteil: „25%“, „22.7%“ */
	private static String share(double part) {
		return String.format(Locale.ROOT, "%.1f", 100 * part).replace(".0", "") + "%";
	}

	/** Hypixel behält höchstens 60 ungeöffnete Runs, danach verfällt der älteste. */
	static final int CHEST_LIMIT = 60, CHEST_WARN = 55;

	/** Gewinn je Truhe im offenen Menü: beste grün, Verlust rot. */
	public static List<Row> chests(Tracker t) {
		List<Row> out = new ArrayList<>();
		for (var l : dev.dungeonprofit.core.chest.ChestProfit.of(t.menu, t.valuer)) {
			Tone tone = l.profit() < 0 ? Tone.BAD : out.isEmpty() ? Tone.GOOD : Tone.TEXT;
			out.add(new Row("", l.type() + (l.key() ? " + key" : ""), List.of(s(Fmt.shortNumber(l.profit()) + (l.complete() ? "" : " ?"), tone))));
		}
		return out;
	}

	/** Kleine Marke neben dem Titel: Truhen-Limit, sonst Paul. XP-Event und Floor stehen seit 0.5.1 nur noch im Hover (Wunsch des Nutzers). */
	public static List<Seg> badge(Tracker t, long now) {
		if (t.unclaimed >= CHEST_WARN) return List.of(s(t.unclaimed + "/" + CHEST_LIMIT + " chests", Tone.BAD));
		return t.mayor(now).cheaperChests() ? List.of(s(t.mayor(now).name(), Tone.GOLD)) : List.of();
	}

	/** Hover: Zeilen als {links, rechts} mit Farben; leer = kein Hover. */
	public static List<Row> tooltip(String id, Tracker t, Stats st, boolean withDowntime, long now) {
		List<Row> out = new ArrayList<>();
		switch (id) {
			case "time" -> {
				line(out, "In runs", clock(st.runMs), Tone.TEXT);
				line(out, "Downtime" + (t.runs.paused() ? " (paused)" : ""), clock(st.downtimeMs), Tone.TEXT);
				line(out, "Counts after runs and in the hub", "", Tone.MUTED);
				line(out, "Stops after", t.runs.downtimeCap() / 60_000 + " min AFK", Tone.MUTED);
			}
			case "profit" -> profit(st, t.mayor(now), t.unclaimed, out);
			case "runs", "runtime", "splus" -> {
				for (var e : st.floors.entrySet()) {
					Stats.Floor f = e.getValue();
					line(out, e.getKey() + "  " + f.runs + " runs" + (f.failed > 0 ? ", " + f.failed + " failed" : ""),
							f.runs == 0 ? "–" : "avg " + clock(f.sumMs / f.runs) + "  best " + clock(f.bestMs), Tone.TEXT);
				}
				String floor = t.shownFloor();
				if (t.records.get(floor) > 0) line(out, "All-time PB (" + floor + ")", (openPb(t, floor) ? "<" : "") + clock(t.records.get(floor)), Tone.GOLD);
				if (openPb(t, floor)) line(out, "Know your PB? Set it", "/dgp pb " + floor + " m:ss", Tone.MUTED);
				if (t.mayor(now).bonusScore()) line(out, "Paul: EZPZ", "+10 score", Tone.GOLD);
			}
			case "rtca" -> rtcaTooltip(t, st, withDowntime, now, out);
			default -> {
			}
		}
		return out;
	}

	private static void line(List<Row> out, String left, String right, Tone tone) {
		out.add(new Row("", left, List.of(s(right, tone))));
	}

	private static void profit(Stats st, Mayor mayor, int unclaimed, List<Row> out) {
		var top = st.drops.entrySet().stream().sorted(Comparator.comparingDouble((java.util.Map.Entry<String, Stats.Item> e) -> -e.getValue().coins)).toList();
		double rest = 0;
		int more = 0;
		for (int i = 0; i < top.size(); i++) {
			var e = top.get(i);
			boolean none = st.unpriced.getOrDefault(e.getKey(), 0L) >= e.getValue().amount;
			if (i < 10 || none) line(out, Fmt.grouped(e.getValue().amount) + "x " + e.getKey(), none ? "no price" : Fmt.shortNumber(e.getValue().coins), none ? Tone.WARN : Tone.GOOD);
			else {
				rest += e.getValue().coins;
				more++;
			}
		}
		if (more > 0) line(out, "+" + more + " more", Fmt.shortNumber(rest), Tone.GOOD);
		if (!top.isEmpty()) line(out, "Loot", Fmt.shortNumber(st.revenue()), Tone.TEXT);
		if (st.chests > 0) line(out, st.chests + "x Chest costs", "-" + Fmt.shortNumber(st.chestCoins), Tone.BAD);
		if (st.keys > 0) line(out, st.keys + "x Dungeon Chest Key", "-" + Fmt.shortNumber(st.keyCoins), Tone.BAD);
		if (st.kismets > 0) line(out, st.kismets + "x Kismet Feather", "-" + Fmt.shortNumber(st.kismetCoins), Tone.BAD);
		if (unclaimed >= 0) line(out, "Unopened runs", unclaimed + " / " + CHEST_LIMIT, unclaimed >= 50 ? Tone.BAD : Tone.WARN);
		st.unpriced.forEach((n, a) -> {
			Stats.Item it = st.drops.get(n);
			if (it != null && a < it.amount) line(out, a + "x " + n, "no price", Tone.WARN);
		});
		if (mayor.cheaperChests()) line(out, "Paul: Marauder", "chests -20%", Tone.GOLD);
		if (out.isEmpty()) line(out, "No chests opened yet", "", Tone.MUTED);
	}

	private static void rtcaTooltip(Tracker t, Stats st, boolean withDowntime, long now, List<Row> out) {
		Tracker.Rtca r = t.rtca(now);
		if (r == null) {
			line(out, "SkyBlock Menu → Skills → Dungeoneering", "", Tone.WARN);
			return;
		}
		line(out, "Class Average", String.format(Locale.ROOT, "%.2f", t.classes.average()), Tone.TEXT);
		DungeonClass me = t.classes.played;
		for (DungeonClass c : DungeonClass.values())
			line(out, c.label + String.format(Locale.ROOT, " %.2f", ClassXp.levelOf(t.classes.xp.get(c))), done(t, c) ? "done" : enough(r, c) ? "team bonus only" : r.normal().plays().get(c) + " runs",
					enough(r, c) ? Tone.GOOD : c == me ? Tone.ACCENT : Tone.TEXT);
		long all = r.normal().runs();
		if (all == 0) return;
		if (me != null && enough(r, me)) line(out, "Switch to", r.normal().most().label, Tone.ACCENT);
		line(out, "All classes", all + " runs", Tone.TEXT);
		line(out, "XP per run (" + r.floor() + ")", Fmt.shortNumber(r.own()) + ", others " + Fmt.shortNumber(r.team())
				+ (t.rates.measured(r.floor()) ? " (" + share(r.team() / r.own()) + ")" : ""), Tone.TEXT);
		out.addAll(estimates(t, r));
		if (r.maxed() != null && r.maxed().runs() != all) line(out, "With maxed boosts, score 300 (" + Fmt.shortNumber(XpRates.maxed(r.floor())) + ")", r.maxed().runs() + " runs", Tone.MUTED);
		Tracker.Bonus b = t.bonus(now);
		if (percent(b.factor()) > 0) line(out, "With " + b.name() + " +" + percent(b.factor()) + "%" + (b.until() > 0 ? ", " + left(b.until() - now) + " left" : ""), r.event().runs() + " runs", Tone.GOOD);
		int daily = t.rates.dailyLeft(now);
		line(out, "Daily bonus +" + percent(XpRates.DAILY) + "%", daily == 0 ? "used up today" : daily + (daily == 1 ? " run left" : " runs left"), daily == 0 ? Tone.MUTED : Tone.GOOD);
		double perHour = st.perHour(st.runs(), withDowntime);
		if (perHour > 0) line(out, "At your pace", Math.round(all / perHour) + "h", Tone.MUTED);
	}

	static String hm(long ms) {
		long m = ms / 60_000;
		return m < 60 ? m + "m" : m / 60 + "h " + String.format(Locale.ROOT, "%02d", m % 60) + "m";
	}

	static String left(long ms) {
		long h = Math.max(0, ms) / 3_600_000;
		return h >= 24 ? h / 24 + "d " + h % 24 + "h" : h + "h";
	}

	public static String clock(long ms) {
		if (ms <= 0) return "–";
		long s = Math.round(ms / 1000.0);
		return s >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
	}

	private static String rate(double v) {
		return Double.isNaN(v) ? "–" : String.format(Locale.ROOT, "%.1f", v);
	}
}
