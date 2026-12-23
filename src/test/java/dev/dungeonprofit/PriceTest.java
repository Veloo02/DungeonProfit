package dev.dungeonprofit;

import dev.dungeonprofit.core.chest.ChestParser;
import dev.dungeonprofit.core.price.ItemIndex;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
		assertEquals("{\"a\":\"Bonzo’s\"}", dev.dungeonprofit.core.price.Body.text(out.toByteArray(), "gzip"));
		assertEquals("{\"a\":\"Bonzo’s\"}", dev.dungeonprofit.core.price.Body.text(plain, ""));
	}
}
