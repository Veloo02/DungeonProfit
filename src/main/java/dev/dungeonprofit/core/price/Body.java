package dev.dungeonprofit.core.price;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

/** Antwort eines Webabrufs lesen. Java entpackt gzip nicht selbst; ungepackt ist die Bazaar-Liste 3,7 MB statt 0,5 MB, darum erst beim Lesen entpacken. */
public final class Body {
	private Body() {
	}

	public static Reader reader(byte[] body, String encoding) throws IOException {
		InputStream in = new ByteArrayInputStream(body);
		return new InputStreamReader("gzip".equalsIgnoreCase(encoding) ? new GZIPInputStream(in, 16 * 1024) : in, StandardCharsets.UTF_8);
	}
}
