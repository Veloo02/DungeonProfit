package dev.dungeonprofit.core.price;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

/** Antwort eines Webabrufs als Text. Java entpackt gzip nicht selbst; ungepackt ist die Bazaar-Liste 3,7 MB statt 0,5 MB. */
public final class Body {
	private Body() {
	}

	public static String text(byte[] body, String encoding) {
		if (!"gzip".equalsIgnoreCase(encoding)) return new String(body, StandardCharsets.UTF_8);
		try (var in = new GZIPInputStream(new ByteArrayInputStream(body))) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
