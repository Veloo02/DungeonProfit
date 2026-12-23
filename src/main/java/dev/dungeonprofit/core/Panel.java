package dev.dungeonprofit.core;

import dev.dungeonprofit.core.event.Mayor;
import dev.dungeonprofit.core.rtca.ClassXp;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.core.text.Fmt;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Zeilen des Panels und seiner Hover-Fenster als Daten (Farben als Bedeutung, gezeichnet wird in hud/). */
public final class Panel {
	public enum Tone {TEXT, LABEL, MUTED, GOOD, BAD, WARN, GOLD, ACCENT}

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
		out.add(new Row("time", "Time", List.of(s(hm(st.totalMs()), Tone.TEXT), s(" (" + hm(st.downtimeMs) + " DT)", Tone.MUTED))));
		out.add(new Row("runtime", "Run Time", List.of(s("AVG ", Tone.MUTED), s(clock(st.average(floor)), Tone.TEXT),
				s(" PB " + (openPb(t, floor) ? "<" : ""), Tone.MUTED), s(clock(t.records.get(floor)), Tone.GOLD))));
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
		if (r.now().next() == null) return List.of(s("done", Tone.GOOD));
		List<Seg> out = new ArrayList<>();
		out.add(s(r.now().next().letter() + " ", Tone.ACCENT));
		out.add(s((r.estimated() ? "~" : "") + r.now().runs(), Tone.TEXT));
		if (bonus(r) > 0) out.add(s(" (+" + bonus(r) + "%)", Tone.GOOD));
		return out;
	}

	private static long bonus(Tracker.Rtca r) {
		return Math.round((r.bonus() - 1) * 100);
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

	/** Kleine Marke neben dem Titel: Truhen-Limit, aktives Event oder leer. */
	public static Seg badge(Tracker t, long now) {
		if (t.unclaimed >= CHEST_WARN) return s(t.unclaimed + "/" + CHEST_LIMIT + " chests", Tone.BAD);
		Tracker.Rtca r = t.rtca(now);
		if (r != null && bonus(r) > 0) return s("XP +" + bonus(r) + "%", Tone.GOOD);
		Mayor m = t.mayor(now);
		if (m.classXpFactor() > 1) return s("XP +" + Math.round((m.classXpFactor() - 1) * 100) + "%", Tone.GOOD);
		if (m.cheaperChests()) return s(m.name(), Tone.GOLD);
		return null;
	}

	/**
	 * Panel sichtbar? Nach einem Run bis zum Start des nächsten und im Dungeon Hub.
	 * Im Hub auch dann, wenn ein verlassener Run noch bis zu 10 min auf einen Reconnect wartet.
	 */
	public static boolean visible(boolean onlyInDungeons, boolean hideDuringRun, boolean inDungeon, boolean inHub, boolean running) {
		if (inHub) return true;
		if (hideDuringRun && running) return false;
		return inDungeon || !onlyInDungeons;
	}

	/** Hover: Zeilen als {links, rechts} mit Farben; leer = kein Hover. */
	public static List<Row> tooltip(String id, Tracker t, Stats st, boolean withDowntime, long now) {
		List<Row> out = new ArrayList<>();
		switch (id) {
			case "profit" -> profit(st, t.mayor(now), t.unclaimed, out);
			case "runs", "runtime", "splus" -> {
				for (var e : st.floors.entrySet()) {
					Stats.Floor f = e.getValue();
					line(out, e.getKey() + "  " + f.runs + " runs" + (f.failed > 0 ? ", " + f.failed + " failed" : ""),
							f.runs == 0 ? "–" : "avg " + clock(f.sumMs / f.runs) + "  best " + clock(f.bestMs), Tone.TEXT);
				}
				if (openPb(t, t.shownFloor())) line(out, "Your real PB is faster", "/dgp pb " + t.shownFloor() + " m:ss", Tone.GOLD);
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
		for (int i = 0; i < top.size(); i++) {
			var e = top.get(i);
			boolean none = st.unpriced.getOrDefault(e.getKey(), 0L) >= e.getValue().amount;
			if (i < 10 || none) line(out, Fmt.grouped(e.getValue().amount) + "x " + e.getKey(), none ? "no price" : Fmt.shortNumber(e.getValue().coins), none ? Tone.WARN : Tone.GOOD);
			else rest += e.getValue().coins;
		}
		if (top.size() > 10) line(out, "+" + (top.size() - 10) + " more", Fmt.shortNumber(rest), Tone.GOOD);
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
		for (DungeonClass c : DungeonClass.values()) {
			double lvl = ClassXp.levelOf(t.classes.xp.get(c));
			long n = r.now().plays().get(c);
			line(out, c.label + String.format(Locale.ROOT, " %.2f", lvl), lvl >= 50 ? "done" : n + " runs", lvl >= 50 ? Tone.GOOD : c == r.now().next() ? Tone.ACCENT : Tone.TEXT);
		}
		if (r.now().next() == null) return;
		line(out, "XP per run (" + r.floor() + ")", Fmt.shortNumber(r.mainXp()) + ", others " + Fmt.shortNumber(r.mainXp() / 4), Tone.TEXT);
		if (bonus(r) > 0) {
			Mayor m = t.mayor(now);
			String name = m.classXpFactor() > 1 ? m.name() : "XP event";
			String left = m.classXpFactor() > 1 && r.unknown() <= 1 ? ", " + left(t.mayorUntil() - now) + " left" : "";
			line(out, name + left, "+" + bonus(r) + "%", Tone.GOOD);
			line(out, "Without event", r.normal().runs() + " runs", Tone.MUTED);
		}
		double perHour = st.perHour(st.runs(), withDowntime);
		if (perHour > 0) line(out, "At your pace", Math.round(r.now().runs() / perHour) + "h", Tone.MUTED);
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
