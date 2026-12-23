# Preise

Geprüft am 22.12.2026 gegen Bazaar-API, Items-API und Lowest-BIN-Liste mit 131 Dungeon-Drops.

## Quellen
| Quelle | Status |
|---|---|
| `https://api.hypixel.net/v2/skyblock/bazaar` | ✅ kein Key nötig |
| `https://api.hypixel.net/v2/resources/skyblock/items` | ✅ |
| `https://hysky.de/api/auctions/lowestbins` | ✅ zuerst fragen |
| `https://lb.tricked.dev/lowestbins` | ✅ Ersatz (`.pro` aus GardenProfit antwortet auch noch) |
| `https://moulberry.codes/lowestbin.json` | ❌ HTTP 525, weglassen |
| `https://hysky.de/api/auctions/lowestbins/average?days=3` | erreichbar, wird nicht benutzt |

AH-Items: **Lowest BIN** (Wunsch des Nutzers, 22.12.2026). Bei seltenen Items kann das zu hoch sein, z. B. Shadow Assassin Chestplate: BIN 4,7M, 3-Tage-Schnitt 1,0M.
Bazaar: Orderbuch (`sell_summary[0]` = Instant Sell, `buy_summary[0]` = Sell Offer), 1 % Steuer wie in GardenProfit. Kein Kaufgebot = 0, nicht auf Sell Offer ausweichen.

### AH-Gebühren (14-Tage-BIN, geprüft 22.12.2026)
| Gebühr | Betrag |
|---|---|
| Listing | 1 % unter 10M, 2 % unter 100M, sonst 2,5 % |
| Laufzeit 14 Tage | 55.200 |
| Abholen | 1 % ab 1M, nie unter 1M Auszahlung; Derpy 4 % |

Quellen: hypixelskyblock.minecraft.wiki/w/Auction_House, skykings.net/tools/tax-calculator, outcrocalculator.com/wiki/auction-house-fees.

## Warum Instant Sell als Standard
| Item | Sell Offer | Instant Sell |
|---|---|---|
| Lethality VI | 178.206 | 305 |
| Spirit Stone | 528.391 | 35.924 |
| Feather Falling VII | 29.068 | 0 |
| Recombobulator 3000 | 9.894.099 | 9.760.008 |

## Fallen bei den IDs
1. **Doppelte Namen (hier behoben, in GardenProfit 0.2.35 noch drin):** Die Items-API führt `SHADOW_FURY` und `STARRED_SHADOW_FURY` unter demselben Namen. Das alte `setNames` nahm irgendeine davon. Regel: IDs mit `STARRED_` beim Namen→ID-Aufbau **überspringen**. Betroffen u. a. Bonzo's Mask, Shadow Fury, Shadow Assassin Helmet/Leggings/Cloak, Adaptive Helmet/Leggings/Boots.
2. **Nicht über den Namen auffindbar**, feste Zuordnung nötig:

| Anzeige | ID |
|---|---|
| Shiny Necron's Handle | `SHINY_NECRON_HANDLE` |
| Shiny Wither Helmet/Chestplate/Leggings/Boots | `SHINY_WITHER_HELMET` … |
| Auto Recombobulator | `AUTO_RECOMBOBULATOR` |
| Necron Dye, Livid Dye | `DYE_NECRON`, `DYE_LIVID` |
| Bonzo/Scarf/Thorn/Wither/Apex Dragon/Power Dragon Shard | `SHARD_BONZO` … (Regel `SHARD_<NAME>` passt) |
| `[Lvl 1] Spirit` | `LVL_1_EPIC_SPIRIT` / `LVL_1_LEGENDARY_SPIRIT` |
| Essence | `ESSENCE_WITHER`, `ESSENCE_UNDEAD` |

3. Namen, deren ID anders heißt, löst die Items-API richtig auf: Spirit Boots → `THORNS_BOOTS`, Adaptive Blade → `STONE_BLADE`, Warped Stone → `AOTE_STONE`, Spirit Shortbow → `ITEM_SPIRIT_BOW`.
4. Bücher: `ItemIds.guessId`, aber in der `ULTIMATE`-Liste fehlte **„no pain no gain“ → `ULTIMATE_NO_PAIN_NO_GAIN`**.
5. Sterne (`✪`) aus Namen entfernen. Im gekauften Item steht die ID zusätzlich in `custom_data.id`: im Truhen-Menü (G14) immer die nehmen, Namen nur in der Vorschau.

## Größenordnung am 22.12.2026 (nur zum Vergleichen im Test)
Necron's Handle 409M · Shiny 510M · Implosion 176M · Shadow Warp 170M · Wither Shield 169M · Dark Claymore 181M · Fifth Master Star 92M · Recombobulator 9,8M · Wither Essence 2.015 · Undead Essence 446 · Kismet Feather 1,5M (Kauf) · Dungeon Chest Key 431k (Kauf)
