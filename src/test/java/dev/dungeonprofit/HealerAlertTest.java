package dev.dungeonprofit;

import dev.dungeonprofit.core.HealerAlert;
import dev.dungeonprofit.core.text.TabLines;
import dev.dungeonprofit.core.text.Text;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Low-Health-Alarm für Healer: Meldung wie SkyHanni, der Amboss aber nur bei bereiter Ult. */
class HealerAlertTest {
	HealerAlert a;
	long now = 1_000_000;

	@BeforeEach
	void setUp() {
		a = new HealerAlert();
	}

	/** Sidebar mit einer Zeile je Mitspieler, eine Sekunde später. */
	void sidebar(String... mates) {
		now += 1_000;
		a.onSidebar(java.util.stream.Stream.concat(java.util.stream.Stream.of("§fTime Elapsed: §a§a§q§a02m 20s", "§fCleared: §c20% §8(32)"), java.util.stream.Stream.of(mates)).toList(), now);
	}

	/** Ambossschläge in der nächsten Sekunde, ein Tick = 50 ms */
	int strikes() {
		int n = 0;
		for (long t = now; t < now + 1_000; t += 50) if (a.strike(t)) n++;
		return n;
	}

	void ready() {
		a.onChat("Wish is ready to use! Press DROP to activate it!", now);
	}

	@Test
	void redHealthIsReported() {
		sidebar("§e[M] §bAnna §a7,361§c❤", "§e[A] §bBen §a19,504", "§e[T] §7Cem §e4,100§c❤");
		assertNull(a.shown(now));
		sidebar("§e[M] §bAnna §c§l769§c❤", "§e[A] §bBen §a19,504");
		assertEquals("Anna", a.shown(now).name());
		assertEquals("769", a.shown(now).health());
		assertNotNull(a.shown(now + 900));
		assertNull(a.shown(now + 1_001));
	}

	/** Tote, Mitspieler vor dem Start (nur Level) und das rote Herz hinter gutem Leben sind kein Alarm. */
	@Test
	void whatIsNoAlert() {
		sidebar("§e[B] §7Anna §cDEAD", "§a[H] §6Dora §7[Lv48]", "§e[A] §bBen §a19,504§c❤", "§3§3§lSolo§i", "§c§lBoss 769");
		assertNull(a.shown(now));
	}

	/** Hypixel teilt eine Zeile auf Präfix, Name und Suffix auf, die Farbcodes stehen dann mitten im Wort. */
	@Test
	void splitLines() {
		sidebar("§r§e[M] §bAn§r§bna §c§l7§r§c§l69§r§c❤");
		assertEquals("Anna", a.shown(now).name());
		assertEquals("769", a.shown(now).health());
	}

	@Test
	void lowestOfSeveral() {
		sidebar("§e[M] §bAnna §c2,769§c❤", "§e[A] §bBen §c950", "§e[T] §bCem §c1,100§c❤");
		assertEquals("Ben", a.shown(now).name());
	}

	/** Der Wunsch: der Amboss nervt nur dann, wenn man auch etwas tun kann. */
	@Test
	void anvilOnlyWhenTheUltIsReady() {
		sidebar("§e[M] §bAnna §c769§c❤");
		assertNotNull(a.shown(now));
		assertEquals(0, strikes());
		ready();
		sidebar("§e[M] §bAnna §c760§c❤");
		assertEquals(5, strikes());
		a.onChat("Used Wish!", now + 500);
		sidebar("§e[M] §bAnna §c700§c❤");
		assertNotNull(a.shown(now));
		assertEquals(0, strikes());
		a.onChat("Your Healer ULTIMATE Wish is now available!", now);
		sidebar("§e[M] §bAnna §c690§c❤");
		assertEquals(5, strikes());
	}

	/** Ult wird gleich nach einer stummen Meldung bereit: die nächste ist sofort zu hören. */
	@Test
	void readyRightAfterASilentAlert() {
		sidebar("§e[M] §bAnna §c769§c❤");
		assertFalse(a.strike(now));
		ready();
		a.onSidebar(List.of("§e[M] §bAnna §c760§c❤"), now += 200);
		assertEquals(5, strikes());
	}

	/** Wish benutzt, während der Amboss schlägt: sofort still. */
	@Test
	void usingTheUltStopsTheAnvil() {
		ready();
		sidebar("§e[M] §bAnna §c769§c❤");
		assertTrue(a.strike(now));
		assertFalse(a.strike(now + 50)); // Schläge alle 100 ms
		assertTrue(a.strike(now + 100));
		a.onChat("Used Wish!", now + 120);
		assertEquals(0, strikes());
	}

	/** Gleiche Zeile noch einmal ist nichts Neues; ändert sich das Leben ständig, beginnt der Amboss höchstens einmal pro Sekunde neu. */
	@Test
	void onlyChangesCount() {
		ready();
		sidebar("§e[M] §bAnna §c769§c❤");
		assertEquals(5, strikes());
		sidebar("§e[M] §bAnna §c769§c❤");
		assertNull(a.shown(now + 1));
		assertEquals(0, strikes());
		long from = now += 1_000;
		int n = 0;
		for (int i = 0; i < 60; i++, now += 50) {
			if (i % 4 == 0) a.onSidebar(List.of("§e[M] §bAnna §c" + (700 - i) + "§c❤"), now);
			if (a.strike(now)) n++;
		}
		assertEquals(3_000, now - from);
		assertEquals(15, n);
		// erholt und wieder gefallen: neue Meldung, auch mit derselben Zahl
		sidebar("§e[M] §bAnna §c769§c❤");
		sidebar("§e[M] §bAnna §a7,000§c❤");
		assertNull(a.shown(now));
		sidebar("§e[M] §bAnna §c769§c❤");
		assertNotNull(a.shown(now));
		assertEquals(5, strikes());
	}

	/** Zeile unter dem eigenen Namen in der Tab-Liste. Sie hinkt dem Chat hinterher und zählt darum kurz nach ihm nicht. */
	@Test
	void ultFromTheTabList() {
		a.onTab("Ultimate: N/A", false, now);
		assertFalse(a.ready());
		a.onTab("Ultimate: Ready", false, now);
		assertTrue(a.ready());
		a.onChat("Used Wish!", now);
		a.onTab("Ultimate: Ready", false, now + 1_000);
		assertFalse(a.ready());
		a.onTab("Ultimate: 1m 34s", false, now + 10_000);
		assertFalse(a.ready());
		a.onTab("Ultimate: Ready", false, now + 100_000);
		assertTrue(a.ready());
		a.onTab("Ultimate: Ready", true, now + 101_000); // selbst tot: kein Wish möglich
		assertFalse(a.ready());
		a.onTab("Revive Stones: 0", false, now + 102_000);
		assertFalse(a.ready());
	}

	@Test
	void newWorldStartsFresh() {
		ready();
		sidebar("§e[M] §bAnna §c769§c❤");
		a.reset();
		assertFalse(a.ready());
		assertNull(a.shown(now));
		assertEquals(0, strikes());
	}

	/** Nachgemachte Zeilen anderer Spieler ändern nichts. */
	@Test
	void chatOfPlayersIsIgnored() {
		a.onChat("Party > Anna: Wish is ready to use! Press DROP to activate it!", now);
		a.onChat("Ragnarok is ready to use! Press DROP to activate it!", now);
		assertFalse(a.ready());
		ready();
		a.onChat("Party > Anna: Used Wish!", now);
		assertTrue(a.ready());
	}

	@Test
	void ownTabLine() {
		assertEquals("Healer XXIV", TabLines.state("[85] Dora (Healer XXIV)", "Dora"));
		assertEquals("DEAD", TabLines.state("[85] [YOUTUBE] Dora ♲ (DEAD)", "Dora"));
		assertNull(TabLines.state("[85] Anna (Mage XXIV)", "Dora"));
		assertNull(TabLines.state("Ultimate: Ready", "Dora"));
	}

	@Test
	void colorOfAPosition() {
		assertEquals('c', Text.colorAt("§e[M] §bAnna §c§l769", 9));
		assertEquals('b', Text.colorAt("§e[M] §bAnna §c§l769", 4));
		assertEquals('e', Text.colorAt("§e[M] §bAnna §c§l769", 0));
		assertEquals('#', Text.colorAt("§#FF0000769", 0));
		assertEquals('r', Text.colorAt("§c§r769", 1));
		assertEquals('r', Text.colorAt("769", 0));
	}
}
