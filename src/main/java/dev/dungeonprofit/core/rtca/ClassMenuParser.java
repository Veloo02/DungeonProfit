package dev.dungeonprofit.core.rtca;

import dev.dungeonprofit.core.text.Patterns;
import dev.dungeonprofit.core.text.Text;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Klassenlevel aus Menüs: „[Lvl 43] Healer“ (Dungeon Classes, Ready Up) oder „Healer XLIII“ (Dungeoneering).
 * ❓ Fortschritt im Dungeoneering-Menü ist nicht belegt; Annahme wie im Skills-Menü: „Progress to Level XLIV: 12.3%“, danach „1,234/24M“.
 */
public final class ClassMenuParser {
	/** @param exact false = nur ganzes Level bekannt (untere Grenze) */
	public record Reading(DungeonClass clazz, double xp, boolean exact) {
	}

	private static final Pattern BRACKET = Pattern.compile("^\\[Lvl (\\d+)] (\\w+)$");
	private static final Pattern TRAILING = Pattern.compile("^(\\w+)(?: (\\d+|[IVXLC]+))?(?: ✯)?$");
	private static final Pattern PERCENT = Patterns.of("class.percent", "Progress to Level [^:]+: ([\\d.]+)%");
	private static final Pattern FRACTION = Patterns.of("class.fraction", "([\\d,.]+)([kKmM]?)/([\\d,.]+)([kKmM]?)");

	private ClassMenuParser() {
	}

	public static Reading parse(String rawName, List<String> lore) {
		String name = Text.clean(rawName);
		DungeonClass c;
		int level;
		Matcher b = BRACKET.matcher(name);
		if (b.matches()) {
			level = Integer.parseInt(b.group(1));
			c = DungeonClass.of(b.group(2));
		} else {
			Matcher t = TRAILING.matcher(name);
			if (!t.matches()) return null;
			c = DungeonClass.of(t.group(1));
			level = t.group(2) == null ? 0 : number(t.group(2));
		}
		if (c == null || level < 0) return null;
		boolean progress = false;
		double percent = -1;
		for (String raw : lore) {
			String l = Text.clean(raw);
			Matcher p = PERCENT.matcher(l);
			if (p.find()) {
				progress = true;
				percent = Double.parseDouble(p.group(1));
				continue;
			}
			if (!progress) continue;
			Matcher f = FRACTION.matcher(l);
			// nur ungekürzte Zahlen sind genauer als die Prozentangabe
			if (f.find() && f.group(2).isEmpty()) {
				double have = Double.parseDouble(f.group(1).replace(",", ""));
				if (have <= ClassXp.step(level)) return new Reading(c, ClassXp.xpAt(level) + have, true);
			}
		}
		if (percent >= 0 && level < 50) return new Reading(c, ClassXp.xpAt(level + Math.min(100, percent) / 100), true);
		return new Reading(c, ClassXp.xpAt(level), false);
	}

	static int number(String s) {
		if (Character.isDigit(s.charAt(0))) return Integer.parseInt(s);
		int sum = 0, prev = 0;
		for (int i = s.length() - 1; i >= 0; i--) {
			int v = switch (s.toUpperCase(Locale.ROOT).charAt(i)) {
				case 'I' -> 1;
				case 'V' -> 5;
				case 'X' -> 10;
				case 'L' -> 50;
				case 'C' -> 100;
				default -> 0;
			};
			sum += v < prev ? -v : v;
			prev = Math.max(prev, v);
		}
		return sum;
	}
}
