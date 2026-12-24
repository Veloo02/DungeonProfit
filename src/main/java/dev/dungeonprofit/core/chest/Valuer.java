package dev.dungeonprofit.core.chest;

import dev.dungeonprofit.core.price.PriceSource;
import dev.dungeonprofit.core.price.Quote;

/**
 * Bewertet Drops und Kosten. Einnahmen: Bazaar nach gewählter Preisart minus Steuer, sonst Lowest BIN minus AH-Gebühren.
 * Kismet und Key zählen mit derselben Preisart: Loot zum niedrigen und Kosten zum hohen Preis ergäbe fast immer ein Minus.
 */
public final class Valuer {
	private final PriceSource prices;
	public boolean sellOffer;
	/** false = rohe Marktpreise ohne Bazaar-Steuer und AH-Gebühren, so rechnen z. B. Skyblocker und NoammAddons */
	public boolean fees = true;
	public double bazaarTax = 0.01;
	/** Steuer beim Abholen, 4 % unter Derpy („QUAD TAXES!!!“) */
	public double claimTax = 0.01;
	/** Laufzeitgebühr für 14 Tage */
	static final double DURATION_FEE = 55_200;

	public Valuer(PriceSource prices) {
		this.prices = prices;
	}

	/** Wert je Stück oder NaN (kein Preis). Bazaar ohne Kaufgebot = 0, kein Ausweichen auf Sell Offer. */
	public double income(String key) {
		Quote q = prices.quote(key);
		boolean bazaar = !Double.isNaN(q.sellOffer()) || !Double.isNaN(q.instantSell());
		if (bazaar) {
			double v = sellOffer ? q.sellOffer() : q.instantSell();
			return !Quote.ok(v) ? 0 : fees ? v * (1 - bazaarTax) : v;
		}
		return !Quote.ok(q.lowestBin()) ? Double.NaN : fees ? afterAuctionFees(q.lowestBin()) : q.lowestBin();
	}

	/**
	 * Was von einer verkauften 14-Tage-BIN übrig bleibt: minus Listing (1 % unter 10M, 2 % unter 100M, sonst 2,5 %),
	 * minus Laufzeit, minus Abholsteuer (ab 1M, drückt den Betrag nie unter 1M). Lohnt das Listen nicht: 0.
	 */
	public double afterAuctionFees(double price) {
		double listing = price * (price < 10_000_000 ? 0.01 : price < 100_000_000 ? 0.02 : 0.025);
		double claim = price > 1_000_000 ? Math.min(price * claimTax, price - 1_000_000) : 0;
		return Math.max(0, price - listing - DURATION_FEE - claim);
	}

	public long updatedAt() {
		return prices.updatedAt();
	}

	/** Preis von Kismet oder Key: bei Instant Sell die höchste Kauforder, ohne die oder bei Sell Offer das niedrigste Verkaufsangebot. 0 = kein Preis. */
	public double cost(String key) {
		Quote q = prices.quote(key);
		if (!sellOffer && Quote.ok(q.instantSell())) return q.instantSell();
		return Quote.ok(q.instantBuy()) ? q.instantBuy() : Quote.ok(q.lowestBin()) ? q.lowestBin() : 0;
	}
}
