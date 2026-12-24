package dev.dungeonprofit.core.price;

import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import dev.dungeonprofit.core.text.Text;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Liest die Antworten der Preis-APIs im Vorbeigehen und behält nur, was gebraucht wird. Als Baum im Speicher
 * brauchte allein der Bazaar jede Minute rund 60 MB, die der Garbage Collector dann neben dem Spiel wegräumen musste.
 */
public final class Feed {
	/** Items-API. @param names ID → Anzeigename, @param npc ID → NPC-Preis */
	public record Items(Map<String, String> names, Map<String, Double> npc) {
	}

	private interface Field {
		void read(String name) throws IOException;
	}

	private Feed() {
	}

	/**
	 * Bazaar: ID → {Sell Offer, Instant Sell}, NaN = unbekannt.
	 * Orderbuch statt quick_status (Nutzer 20.12.: Werte immer etwas daneben, z. B. Cropie 24.164 statt 25.001):
	 * quick_status ist ein Mittel über die obersten 2 % – „Sell Sacks Now“ nimmt die beste echte Order.
	 * sell_summary = Kauforders (Instant Sell, höchste zuerst), buy_summary = Verkaufsangebote (niedrigste zuerst).
	 */
	public static Map<String, double[]> bazaar(Reader body) throws IOException {
		Map<String, double[]> out = new HashMap<>();
		JsonReader r = open(body);
		boolean[] found = {false};
		object(r, top -> {
			if (!top.equals("products")) {
				r.skipValue();
				return;
			}
			found[0] = object(r, id -> product(r, id, out));
		});
		if (!found[0]) throw new IOException("no products");
		return out;
	}

	private static void product(JsonReader r, String id, Map<String, double[]> out) throws IOException {
		// Orderbuch: Angebot, Gebot; dahinter dasselbe aus quick_status
		double[] v = {Double.NaN, Double.NaN, Double.NaN, Double.NaN};
		boolean[] status = {false};
		object(r, name -> {
			switch (name) {
				case "buy_summary" -> v[0] = first(r);
				case "sell_summary" -> v[1] = first(r);
				case "quick_status" -> status[0] = object(r, q -> {
					switch (q) {
						case "buyPrice" -> v[2] = number(r);
						case "sellPrice" -> v[3] = number(r);
						default -> r.skipValue();
					}
				});
				default -> r.skipValue();
			}
		});
		if (status[0]) out.put(id, new double[]{known(v[0], v[2]), known(v[1], v[3])});
	}

	private static double known(double order, double status) {
		return order > 0 || Double.isNaN(status) ? order : status;
	}

	/** {@code pricePerUnit} der ersten Order oder NaN */
	private static double first(JsonReader r) throws IOException {
		if (r.peek() != JsonToken.BEGIN_ARRAY) {
			r.skipValue();
			return Double.NaN;
		}
		double[] v = {Double.NaN};
		r.beginArray();
		if (r.hasNext()) object(r, name -> {
			if (name.equals("pricePerUnit")) v[0] = number(r);
			else r.skipValue();
		});
		while (r.hasNext()) r.skipValue();
		r.endArray();
		return v[0];
	}

	/** Lowest BIN: {"ITEM_ID": Preis, …}; alles andere als Zahlen wird übergangen */
	public static Map<String, Double> bins(Reader body) throws IOException {
		Map<String, Double> out = new HashMap<>();
		JsonReader r = open(body);
		boolean ok = object(r, id -> {
			if (r.peek() == JsonToken.NUMBER) out.put(id, r.nextDouble());
			else r.skipValue();
		});
		if (!ok) throw new IOException("no object");
		return out;
	}

	public static Items items(Reader body) throws IOException {
		Items out = new Items(new HashMap<>(), new HashMap<>());
		JsonReader r = open(body);
		boolean[] found = {false};
		object(r, top -> {
			if (!top.equals("items") || r.peek() != JsonToken.BEGIN_ARRAY) {
				r.skipValue();
				return;
			}
			found[0] = true;
			r.beginArray();
			while (r.hasNext()) item(r, out);
			r.endArray();
		});
		if (!found[0]) throw new IOException("no items");
		return out;
	}

	private static void item(JsonReader r, Items out) throws IOException {
		String[] s = {null, null};
		double[] npc = {Double.NaN};
		object(r, name -> {
			switch (name) {
				case "id" -> s[0] = string(r);
				case "name" -> s[1] = string(r);
				case "npc_sell_price" -> npc[0] = number(r);
				default -> r.skipValue();
			}
		});
		if (s[0] == null || s[1] == null) return;
		out.names().put(s[0], Text.clean(s[1]));
		if (!Double.isNaN(npc[0])) out.npc().put(s[0], npc[0]);
	}

	private static JsonReader open(Reader body) {
		JsonReader r = new JsonReader(body);
		r.setStrictness(Strictness.LENIENT);
		return r;
	}

	/** Alle Felder eines Objekts durchgehen; {@code field} muss den Wert lesen oder überspringen. @return false = kein Objekt, übersprungen */
	private static boolean object(JsonReader r, Field field) throws IOException {
		if (r.peek() != JsonToken.BEGIN_OBJECT) {
			r.skipValue();
			return false;
		}
		r.beginObject();
		while (r.hasNext()) field.read(r.nextName());
		r.endObject();
		return true;
	}

	private static double number(JsonReader r) throws IOException {
		if (r.peek() == JsonToken.NUMBER) return r.nextDouble();
		r.skipValue();
		return Double.NaN;
	}

	private static String string(JsonReader r) throws IOException {
		if (r.peek() == JsonToken.STRING) return r.nextString();
		r.skipValue();
		return null;
	}
}
