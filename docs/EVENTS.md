# Event-Erkennung

## Was wirklich mehr Dungeon-XP gibt
| Event | Wirkung | Erkennung | Quelle |
|---|---|---|---|
| **Derpy** (Bürgermeister), Perk `MOAR SKILLZ!!!` | +50 % | Wahl-API | Wiki: gilt auch für Catacombs; Klassen-XP ×1,5 laut FishMod |
| **Holidays** und andere angesagte Events | im Chat genannt, 30 % am 26.11.2026, der Wert wechselt | Ansage im Chat | Mitschnitt in SkyBlockZH |
| **Century-Event** (Raffle of the Century) | +50 % Dungeon- und Klassen-XP; zuletzt 1.–8. Juli 2026 | Messung | Patchnotes 1.7.2026 |
| **Calvin** (Rückkehrer nach 90 Tagen Pause) | +5–25 % für 7 Tage | Messung | Patchnotes 6.10.2026 |
| **Paul** (Bürgermeister) | **keine XP.** Truhen −20 % (`Marauder`), +10 Score (`EZPZ`), Blessings +25 % | Wahl-API, Anzeige `Paul` | Wahl-API 22.12.2026 |
| Aura (Spezial-Bürgermeister) | FishMod rechnet ×1,59 auf Catacombs-XP, im Wiki nicht belegt ❓ | Messung | – |
| Jerry | wechselnde Perks | Messung | – |

## Tagesbonus: kein Event
**Die ersten fünf geschafften Runs eines Tages geben 40 % mehr** Catacombs- und Klassen-XP, auch im Team Bonus. ✅ (Chat-Log vom November 2024, vom Nutzer am 25.12.2026 bestätigt)
- Alle Floors zählen zusammen, gescheiterte Runs nicht. Neuer Tag um 00:00 UTC, also 1 Uhr MEZ.
- Er wird mit einem Event **multipliziert**: Holidays 1,3 × Tagesbonus 1,4 = 1,82. Das waren die `XP +82%`, die 0.4.0 als Event anzeigte.
- Die Mod zählt die Runs mit und rechnet ihn aus dem Normalwert heraus. Neben dem Titel steht nur das Event, der Hover der RTCA-Zeile sagt `Daily bonus +40%  3 runs left` oder `used up today`.
- Wer heute schon ohne die Mod gespielt hat: Der erste Run ohne die 40 % setzt den Zähler auf „used up today“.
- 0.4.0 rechnete beides zusammen und blieb auch nach dem fünften Run bei `XP +69%` bis `+82%`. 0.4.1 zeigt in den Holidays immer `+30%`, auch mit den alten Speicherdateien (nachgestellt mit 200 Spieltagen).

## Drei Wege, die sich ergänzen
1. **Wahl-API** `https://api.hypixel.net/v2/resources/skyblock/election`, ohne Key, alle 10 min. Faktor aus Perk-Name (`MOAR SKILLZ`) oder aus einer Beschreibung, die Dungeon/Catacombs/Class und XP mit Prozent nennt. Minister-Perk zählt mit.
2. **Ansage im Chat** (`core/event/XpNotice`): `HOLIDAYS! Temporarily earn 30% more skill AND dungeon experience!`. Sie kommt nur beim Betreten von SkyBlock aus einer anderen Lobby, zusammen mit `Welcome to Hypixel SkyBlock!`. Begrüßung ohne Ansage = kein Event. Endet es, während du auf SkyBlock bist, merkt es der erste Run mit normaler XP. Nach einem Neustart des Spiels ist die Ansage beim nächsten Betreten wieder da, deshalb wird sie nicht gespeichert.
3. **Messung** je Run, bei gleichem Score und ohne Tagesbonus: Auf F7 und M1–M7 zeigt schon der erste Run ein Event, wenn er mehr gibt, als ohne möglich ist (`docs/RTCA.md`). Sonst gilt: zwei Runs in Folge ≥ 8 % über dem Normalwert = unbekannter Bonus, gilt für alle Klassen und Floors. Weniger ist neue Ausrüstung. Der erste normale Run beendet ihn. Auf F1–F6 wird nicht verglichen, dort schwanken die XP mit den Secrets. Ein Run ohne Vergleichswert (erster auf einem Floor) ändert nichts, sein Bonus wird herausgerechnet. Hält er länger als 8 Tage, war es eine dauerhafte Verbesserung und wird Normalwert.

Deshalb muss kein Eventkalender gepflegt werden. Speicherdateien bis 0.4.0 kennen den Tagesbonus nicht: Ihre Werte werden beim Laden umgerechnet und gelten als geschätzt (`~`), bis der erste neue Run da ist (`XpRates.repair`).

## Amtszeit
SkyBlock-Jahr = 124 h ab 1560275700 s. Wechsel am 27. Late Spring = 88 Tage à 20 min nach Jahresbeginn. Geprüft: Paul bis 26.12.2026 20:15 MEZ, um 22:50 MEZ meldete die Wahl-API den Nachfolger Aatrox. Danach gilt der Perk sofort nicht mehr, auch wenn die API noch alt ist.

## Rechnung
- HUD: RTCA **ohne** Event, die Marke `XP +30%` steht neben dem Titel (bei Paul zusätzlich `Paul`).
- Hover: `With Holidays +30%  1490 runs` (normal 1937), als bliebe das Event bis zum Schluss. Bei Bürgermeistern mit Restzeit: `With Derpy +50%, 2d 4h left`.
- Bei bekanntem Event zählen ab zwei Runs die gemessenen Werte statt der Hochrechnung.
- Grenze: Dauert ein Event nicht bis Class Average 50, liegt der echte Wert zwischen beiden Zahlen.
