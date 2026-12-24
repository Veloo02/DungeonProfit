package dev.dungeonprofit.core;

import dev.dungeonprofit.core.text.Patterns;
import dev.dungeonprofit.core.text.Text;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Für Healer: meldet Mitspieler, deren Leben in der Sidebar rot steht, so wie der Low Health Alert von SkyHanni (nachgebaut,
 * kein Code übernommen). Der Amboss kommt hier aber nur, solange die eigene Ult (Wish) bereit ist.
 */
public final class HealerAlert {
	/** Mitspieler in Gefahr, {@code at} = Zeitpunkt der Meldung */
	public record Alert(String name, String health, long at) {
	}

	/** So lange steht eine Meldung; öfter beginnt auch der Amboss nicht neu. */
	static final long SHOW_MS = 1_000, STRIKE_MS = 100;
	static final int STRIKES = 5;
	/** So lange gilt der Chat mehr als die Tab-Liste, die erst etwas später nachzieht */
	private static final long TAB_LAG_MS = 5_000;
	/** „[M] Name 7,361❤“ */
	private static final Pattern MATE = Patterns.of("sidebar.mate", "^ *\\[[AMBHT]] (\\w{2,16}) +(\\d[\\d,.]*)");
	private static final Pattern READY = Patterns.of("ult.ready", "^(?:Wish is ready to use! .+|Your Healer ULTIMATE Wish is now available!)$");
	private static final Pattern USED = Patterns.of("ult.used", "^Used Wish!$");
	private static final Pattern TAB = Patterns.of("tab.ultimate", "^Ultimate: (.+)$");

	private boolean ready;
	private long chatAt;
	/** Mitspieler mit rotem Leben beim letzten Lesen */
	private Map<String, String> low = Map.of();
	private Alert alert;
	private long anvilAt;
	private int strikes = STRIKES;

	public void reset() {
		ready = false;
		chatAt = 0;
		low = Map.of();
		alert = null;
		strikes = STRIKES;
	}

	/** Ult bereit? */
	public boolean ready() {
		return ready;
	}

	public void onChat(String line, long now) {
		boolean on = READY.matcher(line).matches();
		if (!on && !USED.matcher(line).matches()) return;
		ready = on;
		chatAt = now;
	}

	/** Zeile unter dem eigenen Namen in der Tab-Liste. @param dead selbst tot, dann geht auch keine Ult */
	public void onTab(String line, boolean dead, long now) {
		Matcher m = TAB.matcher(line);
		if (m.matches() && (dead || now - chatAt > TAB_LAG_MS)) ready = !dead && m.group(1).equals("Ready");
	}

	/** @param lines Sidebar mit Farbcodes, nur im Dungeon als Healer */
	public void onSidebar(List<String> lines, long now) {
		Map<String, String> red = new HashMap<>();
		Alert next = null;
		for (String raw : lines) {
			Matcher m = MATE.matcher(Text.stripFormatting(raw));
			if (!m.find() || Text.colorAt(raw, m.start(2)) != 'c') continue;
			red.put(m.group(1), m.group(2));
			if (m.group(2).equals(low.get(m.group(1)))) continue;
			if (next == null || number(m.group(2)) < number(next.health())) next = new Alert(m.group(1), m.group(2), now);
		}
		low = red;
		if (next == null) return;
		alert = next;
		if (ready && now - anvilAt >= SHOW_MS) {
			anvilAt = now;
			strikes = 0;
		}
	}

	private static double number(String health) {
		return Double.parseDouble(health.replaceAll("\\D", ""));
	}

	/** Aktuelle Meldung oder null. */
	public Alert shown(long now) {
		return alert != null && now - alert.at() < SHOW_MS ? alert : null;
	}

	/** In jedem Tick fragen: jetzt den Amboss schlagen? */
	public boolean strike(long now) {
		if (!ready) strikes = STRIKES;
		if (strikes >= STRIKES || now < anvilAt + strikes * STRIKE_MS) return false;
		strikes++;
		return true;
	}
}
