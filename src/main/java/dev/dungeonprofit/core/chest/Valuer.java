package dev.dungeonprofit.core.chest;

import dev.dungeonprofit.core.price.PriceSource;
import dev.dungeonprofit.core.price.Quote;

/** Bewertet Drops und Kosten. Einnahmen: Bazaar nach gewählter Preisart minus Steuer, sonst Lowest BIN minus AH-Gebühren. */
public final class Valuer {
	private final PriceSource prices;
	public boolean sellOffer;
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
			return Quote.ok(v) ? v * (1 - bazaarTax) : 0;
		}
		return Quote.ok(q.lowestBin()) ? afterAuctionFees(q.lowestBin()) : Double.NaN;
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

	/** Kaufpreis (Kismet, Key) oder 0. */
	public double cost(String key) {
		Quote q = prices.quote(key);
		return Quote.ok(q.instantBuy()) ? q.instantBuy() : Quote.ok(q.lowestBin()) ? q.lowestBin() : 0;
	}
}
