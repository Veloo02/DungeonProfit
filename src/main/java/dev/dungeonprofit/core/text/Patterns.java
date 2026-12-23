package dev.dungeonprofit.core.text;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Hypixel-Muster mit ID; über config.json → patterns ersetzbar. Ungültige Ersatzmuster oder andere Gruppenzahl → Standard. */
public final class Patterns {
	public static final Map<String, String> OVERRIDES = new ConcurrentHashMap<>();

	private Patterns() {
	}

	public static Pattern of(String id, String regex) {
		Pattern def = Pattern.compile(regex);
		String o = OVERRIDES.get(id);
		if (o == null || o.isBlank()) return def;
		try {
			Pattern p = Pattern.compile(o);
			return groups(p) >= groups(def) ? p : def;
		} catch (PatternSyntaxException e) {
			return def;
		}
	}

	private static int groups(Pattern p) {
		Matcher m = p.matcher("");
		return m.groupCount();
	}
}
