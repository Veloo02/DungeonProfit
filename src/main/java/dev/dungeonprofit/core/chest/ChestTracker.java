package dev.dungeonprofit.core.chest;

import dev.dungeonprofit.core.log.ChestEntry;
import dev.dungeonprofit.core.run.Stats;
import dev.dungeonprofit.core.text.Patterns;
import dev.dungeonprofit.core.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bucht gekaufte Truhen. Auslöser ist die Chatzeile „BEDROCK CHEST REWARDS“; Inhalt und Kosten kommen aus dem zuletzt
 * gesehenen Menü. Ohne Menü (z. B. Mod gerade erst geladen) wird der eingerückte Chatblock darunter gelesen, dann ohne Kosten.
 */
public final class ChestTracker {
	static final long SEEN_MS = 120_000, REROLL_MS = 10 * 60_000, HELMET_MS = 10_000, HELMET_BEFORE_MS = 3_000, BLOCK_MS = 2_000, NEAR_MS = 5_000;
	/** Truhenart nicht gesehen */
	private static final String UNKNOWN = "Chest";
	private static final Pattern HELMET = Patterns.of("chest.helmet", "^(?:WOMP WOMP|JACKPOT)! You just (DELETED|DOUBLED) an? (.+)!$");
	private static final Pattern KISMET = Patterns.of("chest.kismet", "^You used a Kismet Feather!$");
	private static final Pattern KEY = Patterns.of("chest.key", "^You used a Dungeon Chest Key to open another chest!$");

	private record Seen(ChestOffer offer, long at) {
	}

	private record Helmet(boolean doubled, String item, long at) {
	}

	private final Valuer valuer;
	/** Floor des Runs, zu dem die Truhe gehört (Run-Menü bei Croesus, sonst Sidebar) */
	public Supplier<String> floor = () -> null;
	/** Ende dieses Runs, siehe {@link ChestEntry#run} */
	public LongSupplier run = () -> 0;
	private final Map<String, Seen> offers = new HashMap<>();
	private Seen lastSeen;

	/** zuletzt eine Truhe dieses Runs ohne Reroll gesehen, -1 = keine oder Kismet schon gezählt */
	private long notRerolledAt = -1;
	private long kismetByMenuAt = -1;
	private boolean kismetByChat;
	/** Kismet dieses Runs, das noch keiner gekauften Truhe zugeordnet ist */
	private ChestEntry kismet;
	/** Chatzeile „You used a Dungeon Chest Key“, zu der noch keine Truhe mit Key gebucht ist */
	private long keyByChatAt = -1;
	/** der Key der letzten Truhe kam aus dem Menü, seine Chatzeile steht noch aus */
	private boolean keyLineDue;

	private final List<Helmet> early = new ArrayList<>();
	private ChestEntry last;
	/** Einträge der letzten Truhe, auf die der Helm noch wirken kann (jedes Item höchstens einmal) */
	private final List<ChestEntry.Drop> helmetable = new ArrayList<>();

	private List<ChestOffer.Reward> block;
	private String blockType;
	private long blockAt;
	/** Kosten zum Chatblock, falls das Menü nur den Preis, aber keinen Inhalt zeigte */
	private ChestOffer blockCost;

	public ChestTracker(Valuer valuer) {
		this.valuer = valuer;
	}

	/**
	 * Truhen-Menü offen. {@code isRerolled}: Lore von Slot 50 enthält „You already rerolled a chest!“ (null = Slot noch leer).
	 * Das gilt für den ganzen Run: nach einem Reroll steht es in jeder Truhe, es zählt also höchstens ein Kismet je Run.
	 */
	public void onMenu(ChestOffer offer, Boolean isRerolled, long now, Stats... books) {
		if (offer == null) return;
		lastSeen = new Seen(offer, now);
		if (!offer.opened()) offers.put(offer.type(), lastSeen);
		if (isRerolled == null) return;
		if (!isRerolled) {
			notRerolledAt = now;
			return;
		}
		boolean used = notRerolledAt >= 0 && now - notRerolledAt <= REROLL_MS && !kismetByChat;
		notRerolledAt = -1;
		if (used) {
			kismetByMenuAt = now;
			kismet(now, books);
		}
	}

	private void kismet(long now, Stats... books) {
		double cost = valuer.cost("KISMET_FEATHER");
		for (Stats s : books) s.addKismet(cost);
		if (kismet == null) {
			kismet = new ChestEntry();
			kismet.at = now;
			kismet.run = run.getAsLong();
			kismet.floor = floor.get();
			kismet.type = lastSeen == null ? UNKNOWN : lastSeen.offer().type();
			kismet.opened = false;
			kismet.rerolled = true;
		}
		kismet.kismetCost += cost;
		kismet.kismetUnpriced |= cost == 0;
	}

	/** Croesus-Übersicht offen oder Weltwechsel: nächste Truhen gehören zu einem anderen Run. */
	public void onOtherRun(Stats... books) {
		if (kismet != null) for (Stats s : books) s.addChest(kismet); // Kismet benutzt, aber nichts gekauft
		kismet = null;
		kismetByChat = false;
		offers.clear();
		lastSeen = null;
		notRerolledAt = -1;
	}

	/** Session zu Ende: ein Kismet ohne Kauf steht schon in deren Profit, also auch in deren Protokoll. */
	public void onSessionEnd(Stats old) {
		if (kismet != null) old.addChest(kismet);
		kismet = null;
	}

	/** @param raw mit Farbcodes. @return true, wenn etwas gebucht wurde */
	public boolean onChat(String raw, long now, Stats... books) {
		String line = Text.clean(raw);
		boolean booked = false;
		if (block != null) {
			if (line.isEmpty() && block.isEmpty() && now - blockAt <= BLOCK_MS) return false; // Leerzeile unter der Überschrift
			boolean indented = Text.stripFormatting(raw).startsWith("  ") && !line.isEmpty();
			if (indented && now - blockAt <= BLOCK_MS) {
				block.add(ChestParser.reward(raw));
				return false;
			}
			booked = endBlock(now, books);
		}
		String type = ChestParser.bought(line);
		if (type != null) return bought(type, now, books) || booked;
		if (KISMET.matcher(line).matches()) {
			// der Menüwechsel hat dasselbe Kismet eben schon gezählt
			if (kismetByMenuAt < 0 || now - kismetByMenuAt > NEAR_MS) kismet(now, books);
			kismetByChat = true;
			notRerolledAt = -1;
			return true;
		}
		if (KEY.matcher(line).matches()) {
			if (keyLineDue && now - last.at <= NEAR_MS) keyLineDue = false;
			else keyByChatAt = now;
			return booked;
		}
		Matcher h = HELMET.matcher(line);
		if (!h.matches()) return booked;
		Helmet e = new Helmet(h.group(1).equals("DOUBLED"), h.group(2), now);
		if (last != null && now - last.at <= HELMET_MS && apply(e, books)) return true;
		early.add(e);
		return booked;
	}

	private boolean bought(String type, long now, Stats... books) {
		// Überschrift ohne Truhennamen: die zuletzt offene Truhe
		if (type.isEmpty()) type = lastSeen != null && now - lastSeen.at() <= SEEN_MS ? lastSeen.offer().type() : UNKNOWN;
		Seen s = offers.remove(type);
		boolean seen = s != null && now - s.at() <= SEEN_MS;
		if (seen && !s.offer().rewards().isEmpty()) {
			book(s.offer(), now, books);
			return true;
		}
		block = new ArrayList<>();
		blockType = type;
		blockAt = now;
		blockCost = seen ? s.offer() : null;
		return false;
	}

	private boolean endBlock(long now, Stats... books) {
		ChestOffer o = new ChestOffer(blockType, List.copyOf(block), blockCost == null ? 0 : blockCost.coins(), blockCost != null && blockCost.key(), false);
		block = null;
		if (o.rewards().isEmpty()) return false;
		book(o, now, books);
		return true;
	}

	/** Regelmäßig: Block beenden, falls danach keine Zeile mehr kommt; Key nachbuchen, den kein Menü nannte. */
	public boolean tick(long now, Stats... books) {
		boolean booked = block != null && now - blockAt > BLOCK_MS && endBlock(now, books);
		if (keyByChatAt >= 0 && now - keyByChatAt > NEAR_MS) booked |= lateKey(books);
		return booked;
	}

	/** Kein Menü nannte den Key aus dem Chat: er gehört zur letzten Truhe. */
	private boolean lateKey(Stats... books) {
		boolean fits = last != null && !last.key && Math.abs(last.at - keyByChatAt) <= NEAR_MS;
		keyByChatAt = -1;
		if (!fits) return false;
		last.key = true;
		last.keyCost = valuer.cost("DUNGEON_CHEST_KEY");
		last.keyUnpriced = last.keyCost == 0;
		for (Stats s : books) s.addKey(last.keyCost);
		return true;
	}

	private void book(ChestOffer o, long now, Stats... books) {
		ChestEntry e = new ChestEntry();
		e.at = now;
		e.run = run.getAsLong();
		e.floor = floor.get();
		e.type = o.type();
		e.coins = o.coins();
		e.key = o.key();
		keyLineDue = false;
		if (e.key) {
			if (keyByChatAt >= 0 && now - keyByChatAt <= NEAR_MS) keyByChatAt = -1;
			else keyLineDue = true;
			e.keyCost = valuer.cost("DUNGEON_CHEST_KEY");
			e.keyUnpriced = e.keyCost == 0;
		}
		for (ChestOffer.Reward r : o.rewards()) {
			double each = valuer.income(r.key());
			ChestEntry.Drop d = new ChestEntry.Drop();
			d.name = r.name();
			d.amount = r.amount();
			d.unpriced = Double.isNaN(each);
			d.coins = d.unpriced ? 0 : each * r.amount();
			d.color = r.color();
			e.drops.add(d);
		}
		if (kismet != null) {
			e.kismetCost = kismet.kismetCost;
			e.kismetUnpriced = kismet.kismetUnpriced;
			e.rerolled = kismet.type.equals(e.type) || kismet.type.equals(UNKNOWN);
			kismet = null;
		}
		for (Stats s : books) s.addChest(e);
		last = e;
		helmetable.clear();
		helmetable.addAll(e.drops);
		early.removeIf(x -> now - x.at() > HELMET_BEFORE_MS);
		for (Helmet x : List.copyOf(early)) apply(x, books);
		early.clear();
	}

	/** High Class Archfiend Helmet: ganzer Eintrag gelöscht oder verdoppelt (❓ bei Stapeln wie Essence). */
	private boolean apply(Helmet e, Stats... books) {
		for (ChestEntry.Drop d : helmetable) {
			if (!same(d.name, e.item())) continue;
			int sign = e.doubled() ? 1 : -1;
			for (Stats s : books) {
				s.addDrop(d.name, sign * d.amount, sign * d.coins);
				if (d.unpriced) s.addUnpriced(d.name, sign * d.amount);
			}
			helmetable.remove(d);
			if (e.doubled()) {
				d.amount *= 2;
				d.coins *= 2;
			} else last.drops.remove(d);
			return true;
		}
		return false;
	}

	/** Ohne Preis Gebuchtes nachtragen, sobald es Preise gibt. @return true, wenn sich etwas geändert hat */
	public boolean reprice(Stats... books) {
		boolean changed = false;
		double kismetCost = valuer.cost("KISMET_FEATHER"), keyCost = valuer.cost("DUNGEON_CHEST_KEY");
		// Hunderte Drops, aber nur ein paar verschiedene Namen: jeden einmal suchen
		Map<String, Double> known = new HashMap<>();
		ToDoubleFunction<String> price = name -> known.computeIfAbsent(name, n -> valuer.income(ChestParser.keyOf(n)));
		for (Stats s : books) {
			for (String name : List.copyOf(s.unpriced.keySet())) {
				double each = price.applyAsDouble(name);
				if (Double.isNaN(each)) continue;
				s.addDrop(name, 0, each * s.unpriced.remove(name));
				changed = true;
			}
			if (s.kismetsUnpriced > 0 && kismetCost > 0) {
				s.kismetCoins += kismetCost * s.kismetsUnpriced;
				s.kismetsUnpriced = 0;
				changed = true;
			}
			if (s.keysUnpriced > 0 && keyCost > 0) {
				s.keyCoins += keyCost * s.keysUnpriced;
				s.keysUnpriced = 0;
				changed = true;
			}
			for (ChestEntry e : s.chestLog) if (!e.complete()) reprice(e, price, kismetCost, keyCost);
		}
		if (kismet != null) reprice(kismet, price, kismetCost, keyCost);
		return changed;
	}

	private static void reprice(ChestEntry e, ToDoubleFunction<String> price, double kismetCost, double keyCost) {
		for (ChestEntry.Drop d : e.drops) {
			double each = d.unpriced ? price.applyAsDouble(d.name) : Double.NaN;
			if (Double.isNaN(each)) continue;
			d.coins = each * d.amount;
			d.unpriced = false;
		}
		if (e.kismetUnpriced && kismetCost > 0) {
			e.kismetCost += kismetCost;
			e.kismetUnpriced = false;
		}
		if (e.keyUnpriced && keyCost > 0) {
			e.keyCost = keyCost;
			e.keyUnpriced = false;
		}
	}

	private static boolean same(String booked, String chat) {
		String c = ChestParser.reward(chat).name();
		return booked.equalsIgnoreCase(c) || booked.equalsIgnoreCase("Enchanted Book (" + c + ")");
	}
}
