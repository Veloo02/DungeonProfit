package dev.dungeonprofit.mc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.dungeonprofit.core.event.Mayor;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Bürgermeister + Minister aus der öffentlichen Wahl-API, alle 10 min (kein Key). */
public final class MayorService {
	private static final URI URL = URI.create("https://api.hypixel.net/v2/resources/skyblock/election");
	private static final long EVERY_MS = 10 * 60_000;
	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
	private final AtomicBoolean busy = new AtomicBoolean();
	private volatile Mayor latest;
	private volatile long until;
	private long lastTry;

	/** Im Tick aufrufen; liefert neue Daten genau einmal, sonst null. */
	public Mayor poll(long now) {
		if (now - lastTry >= EVERY_MS && busy.compareAndSet(false, true)) {
			lastTry = now;
			http.sendAsync(HttpRequest.newBuilder(URL).timeout(Duration.ofSeconds(15)).header("User-Agent", "DungeonProfit (Minecraft mod)").build(),
					HttpResponse.BodyHandlers.ofString()).whenComplete((r, e) -> {
				try {
					if (e == null && r.statusCode() == 200) {
						Mayor m = parse(r.body());
						until = until(r.body(), System.currentTimeMillis());
						latest = m;
					}
				} catch (RuntimeException ignored) {
					// nächster Versuch in 10 min; die Messung aus dem Endblock erkennt XP-Boni trotzdem
				} finally {
					busy.set(false);
				}
			});
		}
		Mayor m = latest;
		latest = null;
		return m;
	}

	/** Amtszeit-Ende zu den zuletzt geladenen Daten. */
	public long until() {
		return until;
	}

	/** Aus dem Wahljahr, damit nach einem Wechsel eine noch alte API-Antwort nicht als neue Amtszeit gilt. */
	private static long until(String json, long now) {
		JsonObject m = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("mayor");
		if (m.has("election") && m.getAsJsonObject("election").has("year")) return Mayor.termEnd(m.getAsJsonObject("election").get("year").getAsInt());
		return Mayor.nextChange(now);
	}

	static Mayor parse(String json) {
		JsonObject m = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("mayor");
		List<Mayor.Perk> perks = new ArrayList<>();
		JsonArray a = m.getAsJsonArray("perks");
		if (a != null) for (JsonElement e : a) perks.add(perk(e.getAsJsonObject()));
		JsonObject minister = m.has("minister") && m.get("minister").isJsonObject() ? m.getAsJsonObject("minister") : null;
		if (minister != null && minister.has("perk")) perks.add(perk(minister.getAsJsonObject("perk")));
		return new Mayor(m.get("name").getAsString(), List.copyOf(perks));
	}

	private static Mayor.Perk perk(JsonObject o) {
		return new Mayor.Perk(o.get("name").getAsString(), o.has("description") ? o.get("description").getAsString() : "");
	}
}
