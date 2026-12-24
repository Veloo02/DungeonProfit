package dev.dungeonprofit;

import dev.dungeonprofit.core.chest.ChestParser;
import dev.dungeonprofit.core.price.Body;
import dev.dungeonprofit.core.price.Feed;
import dev.dungeonprofit.core.price.ItemIndex;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Alle Dungeon-Drops gegen einen Ausschnitt der echten APIs vom 22.12.2026. */
class PriceTest {
	private static List<String> lines(String file) throws IOException {
		try (var in = PriceTest.class.getResourceAsStream("/" + file)) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
		}
	}

	private static ItemIndex index() throws IOException {
		Map<String, String> names = new HashMap<>();
		for (String l : lines("item-names.tsv")) names.put(l.split("\t")[0], l.split("\t")[1]);
		return new ItemIndex(names);
	}

	@Test
	void everyDropFindsItsPrice() throws IOException {
		ItemIndex index = index();
		Set<String> priced = new HashSet<>(lines("priced-ids.txt"));
		List<String> wrong = new ArrayList<>();
		List<String> drops = lines("drops.tsv");
		for (String l : drops) {
			String name = l.split("\t")[0], want = l.split("\t")[1];
			// Spirit-Pet: die Farbe ist die Seltenheit, deshalb nur unverändert prüfen
			for (String shown : name.startsWith("§") ? List.of(name) : List.of(name, "§6" + name, name + " §8x3", "§d" + name + " §6✪✪✪")) {
				String got = index.resolve(ChestParser.reward(shown).key(), priced::contains);
				if (!want.equals(got)) wrong.add(shown + " → " + got + " statt " + want);
			}
		}
		assertEquals(List.of(), wrong);
		assertEquals(129, drops.size());
	}

	@Test
	void unknownItemHasNoId() throws IOException {
		assertNull(index().resolve("Something New", x -> false));
		assertNull(index().resolve(null, x -> false));
	}

	@Test
	void gzipBody() throws IOException {
		byte[] plain = "{\"a\":\"Bonzo’s\"}".getBytes(StandardCharsets.UTF_8);
		var out = new java.io.ByteArrayOutputStream();
		try (var gz = new java.util.zip.GZIPOutputStream(out)) {
			gz.write(plain);
		}
		assertEquals("{\"a\":\"Bonzo’s\"}", Body.reader(out.toByteArray(), "gzip").readAllAsString());
		assertEquals("{\"a\":\"Bonzo’s\"}", Body.reader(plain, "").readAllAsString());
	}

	private static double[] pair(double offer, double instant) {
		return new double[]{offer, instant};
	}

	/** Beste Order zählt; leeres Orderbuch → quick_status; Reihenfolge der Felder und Unbekanntes sind egal. */
	@Test
	void bazaarFeed() throws IOException {
		var m = Feed.bazaar(new StringReader("""
				{"success":true,"lastUpdated":1798000000000,"products":{
				"ESSENCE_WITHER":{"product_id":"ESSENCE_WITHER","sell_summary":[{"amount":5,"pricePerUnit":2015.4,"orders":1},{"amount":9,"pricePerUnit":2015.3,"orders":2}],
					"buy_summary":[{"amount":7,"pricePerUnit":2100.1,"orders":1}],"quick_status":{"productId":"ESSENCE_WITHER","sellPrice":2001.5,"buyPrice":2140.9,"sellOrders":3}},
				"NUR_STATUS":{"quick_status":{"buyPrice":12,"sellPrice":10.5},"buy_summary":[],"sell_summary":[]},
				"LEER":{"sell_summary":[],"buy_summary":[],"quick_status":{"sellPrice":0.0,"buyPrice":0.0}},
				"NUR_GEBOT":{"sell_summary":[{"pricePerUnit":3}],"quick_status":{}},
				"NULL":{"sell_summary":null,"buy_summary":null,"quick_status":{"sellPrice":null,"buyPrice":4}},
				"NULL_ORDER":{"sell_summary":[{"pricePerUnit":0.0}],"buy_summary":[{"pricePerUnit":0.0}],"quick_status":{"buyPrice":5}},
				"OHNE_STATUS":{"sell_summary":[{"pricePerUnit":3}],"buy_summary":[{"pricePerUnit":4}]},
				"KAPUTT":null},"neu":[1,{"a":[]}]}"""));
		assertEquals(Set.of("ESSENCE_WITHER", "NUR_STATUS", "LEER", "NUR_GEBOT", "NULL", "NULL_ORDER"), m.keySet());
		assertArrayEquals(pair(2100.1, 2015.4), m.get("ESSENCE_WITHER"));
		assertArrayEquals(pair(12, 10.5), m.get("NUR_STATUS"));
		assertArrayEquals(pair(0, 0), m.get("LEER"));
		assertArrayEquals(pair(Double.NaN, 3), m.get("NUR_GEBOT"));
		assertArrayEquals(pair(4, Double.NaN), m.get("NULL"));
		assertArrayEquals(pair(5, 0), m.get("NULL_ORDER"));
	}

	/** Fehlermeldung oder abgebrochene Antwort: lieber die alten Preise behalten als eine halbe Liste nehmen. */
	@Test
	void brokenFeedFails() {
		String error = "{\"success\":false,\"cause\":\"Key throttle\"}";
		assertThrows(IOException.class, () -> Feed.bazaar(new StringReader(error)));
		assertThrows(IOException.class, () -> Feed.bazaar(new StringReader("{\"products\":null}")));
		assertThrows(IOException.class, () -> Feed.bazaar(new StringReader("{\"products\":{\"A\":{\"quick_status\":{\"buyPrice\":1}},\"B\":{\"sell_su")));
		assertThrows(IOException.class, () -> Feed.items(new StringReader(error)));
		assertThrows(IOException.class, () -> Feed.items(new StringReader("{\"items\":{}}")));
		assertThrows(IOException.class, () -> Feed.bins(new StringReader("[]")));
		assertThrows(IOException.class, () -> Feed.bins(new StringReader("{\"A\":1,")));
		assertThrows(IOException.class, () -> Feed.bins(new StringReader("")));
	}

	@Test
	void binFeed() throws IOException {
		assertEquals(Map.of("NECRON_HANDLE", 4.2e8, "BONZO_MASK", 1500000.0),
				Feed.bins(new StringReader("{\"NECRON_HANDLE\":4.2E8,\"BONZO_MASK\":1500000,\"X\":null,\"Y\":\"12\",\"Z\":{\"a\":1}}")));
	}

	@Test
	void itemFeed() throws IOException {
		var i = Feed.items(new StringReader("""
				{"success":true,"items":[{"material":"SKULL_ITEM","skin":{"value":"abc","name":"falsch"},"name":"§6Necron's Handle","tier":"LEGENDARY","id":"NECRON_HANDLE"},
				{"id":"HOT_POTATO_BOOK","npc_sell_price":13000,"name":"Hot Potato Book"},{"id":"OHNE_NAME"},{"name":"Ohne ID"},{"id":"NULL","name":null},null]}"""));
		assertEquals(Map.of("NECRON_HANDLE", "Necron's Handle", "HOT_POTATO_BOOK", "Hot Potato Book"), i.names());
		assertEquals(Map.of("HOT_POTATO_BOOK", 13000.0), i.npc());
	}
}
