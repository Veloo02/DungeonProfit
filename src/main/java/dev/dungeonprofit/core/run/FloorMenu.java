package dev.dungeonprofit.core.run;

import dev.dungeonprofit.core.text.Patterns;
import dev.dungeonprofit.core.text.Text;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Menü „Catacombs Profile“ (bei Mort): je Floor steht dort als „Necron Kills: 1,337“, wie oft er geschafft ist. */
public final class FloorMenu {
	public static final String TITLE = "Catacombs Profile";
	private static final Pattern FLOOR = Patterns.of("profile.floor", "^(Master Mode )?The Catacombs - Floor ([IV]+|[1-7])$");
	/** lange Boss-Namen können umgebrochen sein */
	private static final Pattern KILLS = Patterns.of("profile.kills", "^(?:.+ )?Kills: ([\\d,]+)(?: .*)?$");

	private FloorMenu() {
	}

	public record Floor(String floor, int runs) {
	}

	/** @return null = kein Floor, noch nie geschafft oder noch nicht geladen */
	public static Floor parse(String name, List<String> lore) {
		Matcher f = FLOOR.matcher(Text.clean(name));
		String floor = f.matches() ? RunLines.floor(f.group(2), f.group(1) != null) : null;
		if (floor == null) return null;
		for (String l : lore) {
			Matcher k = KILLS.matcher(Text.clean(l));
			if (k.matches()) return new Floor(floor, Integer.parseInt(k.group(1).replace(",", "")));
		}
		return null;
	}
}
