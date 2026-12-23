package dev.dungeonprofit.core.price;

/** Rohe Marktpreise (im Spiel: PriceService, in Tests: Map). Schlüssel = Item-ID oder Anzeigename. */
public interface PriceSource {
	/** @return Preise oder {@link Quote#NONE} */
	Quote quote(String itemKey);

	/** Anzeigename für einen Schlüssel (ID → „Enchanted Potato“), Standard: Schlüssel selbst. */
	default String displayName(String itemKey) {
		return itemKey;
	}

	/** Zeitpunkt des letzten Preisabrufs, -1 = noch keiner. */
	default long updatedAt() {
		return -1;
	}
}
