# Ablaufplan

Start-Prompt und Einrichtung stehen in `UEBERGABE.md` Abschnitt 1. Hier stehen die Phasen mit Fertig-Kriterien.

## Phase 1 – Prüfen (ohne Nutzer)
| Schritt | Fertig, wenn |
|---|---|
| Java 25 einrichten, `tools/beide.sh` | 183 Tests grün, gegen 26.2 **und** 26.3 gleiche Klassen |
| Code gegen `docs/` lesen, Fehler suchen; besonders `RunTracker`, `ChestTracker`, `XpRates` | jeder gefundene Fehler hat erst einen roten, dann grünen Test |
| GitHub Actions | baut die Jar |
| `tools/e2e` in beiden Versionen | wie `docs/screenshot-26.3.png`: 1 Run, 1 Kismet, Profit 708M (Preise aus `api.py`), RTCA `H ~232 (296)` |

## Phase 2 – Weitere Härtung (ohne Nutzer)
O1–O5 sind in 0.2.0 fertig. Noch sinnvoll:
1. Warnung vor dem 72-h-Verfall: die Lore eines Runs bei Croesus enthält eine Zeile mit `Chests expire`, das genaue Format kennt keine der gelesenen Mods. Erst per Dump nachsehen, sonst nicht raten

## Phase 3 – Test auf Hypixel (Nutzer, ~20 Minuten)
Schritte in `docs/SIGNALE.md` → Dump-Plan. Ergebnis: eine Dump-Datei.

## Phase 4 – Dump auswerten
0. `python3 tools/dump_check.py <dump.txt>` zuerst: zeigt je Muster die Treffer, fast passende Zeilen, Truhenblöcke mit Einrückung, gemessene Splits, unbekannte Boss-Zeilen und die Klassenlevel-Menüs. Die Muster liest das Skript aus dem Java-Code.
1. Jedes ❓ in `docs/SIGNALE.md` auf ✅ oder korrigiertes Muster setzen, echte Zeilen als Tests übernehmen.
2. Vergleichen: eigene Rechnung gegen Hypixel (Klassenlevel vor/nach Run), Truhenprofit gegen SkyHanni/Odin im selben Menü.
3. Selbsttest: `Summe Laufzeiten + DT = Time`, Runs = Zunahme der Boss-Collection.
4. Neue Version ausliefern.

## Phase 5 – Feinschliff nach Wunsch des Nutzers
Erst fragen, dann bauen. Ideen, die zum Tracker passen (System22 und DRT haben Ähnliches, Code und Aussehen nicht übernehmen):
| Idee | Was dafür schon da ist |
|---|---|
| Kismet-Rechner: Lohnt sich der Reroll dieser Truhe? | Truheninhalt und Preise; es fehlen Drop-Chancen je Floor (Wiki) |
| Zwei Sessions zusammenlegen oder benennen | `SessionStore`, eine Datei je Session |
| Export als CSV für Excel | `runLog`, `chestLog` |
| Splits live im Run als eigenes kleines HUD | `Splits`; widerspricht aber dem Wunsch „im Run nichts anzeigen“ |

## Fragen (Standard gilt, bis der Nutzer antwortet)
| Frage | Standard |
|---|---|
| Was zeigt RTCA? | **vom Nutzer (Dezember 2026):** die gespielte Klasse mit ihren eigenen Runs, dahinter alle Runs bis CA 50: `H 56 (1900)`, ohne Event gerechnet |
| Preise? | **vom Nutzer (22.12.):** Instant Sell im Bazaar, Lowest BIN im AH; 1 % Bazaar-Steuer, AH-Gebühren für 14 Tage und Truhenpreis immer abziehen (Steuer und Gebühren umschaltbar) |
| Wann ist das Panel sichtbar? | **vom Nutzer (22.12.):** nach einem Run bis zum nächsten Start und im Dungeon Hub, im Run nie; `Show panel` stellt es um |
| Werte pro Stunde mit Downtime? | **vom Nutzer (22.12.): nein**, nur Zeit im Run (umschaltbar) |
| Zählen gescheiterte Runs bei S+ %? | **vom Nutzer (22.12.): nein**, nur geschaffte |
| RTCA-Floor? | **vom Nutzer (22.12.): immer M7** (umschaltbar) |
| Welche PB steht im Panel? | **vom Nutzer (25.12.2026):** die der Session, die Bestzeit überhaupt nur im Hover |
| AVG/PB für den zuletzt gespielten Floor, Runs/S+/Profit über alle Floors? | ja |
| Was soll „Players“ zeigen? (auf den Bildern nicht zu sehen) | Mitspieler mit gemeinsamen Runs, Durchschnitt, S+ |
| Wie soll die Drop-Wand aussehen? | **vom Nutzer (26.12.2026):** Schilder in Reihen wie an seiner früheren Wand: Run-Nummer, Drop, gerollt ja/nein; dazu Runs seit dem letzten, Runs je Drop und Anzahl. Sie ersetzt den Reiter „Rare“ |
| Drops aus der Zeit vor der Mod nachtragen? | nein, die Wand beginnt mit der Installation |
| Drops aus dem Run selbst (Mobs, Secrets) mitzählen? | nein, nur Reward Chests |
| Verlassene Runs | zählen als „failed“, nicht in Runs/S+ |
