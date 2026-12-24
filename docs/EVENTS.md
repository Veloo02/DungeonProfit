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

## Drei Wege, die sich ergänzen
1. **Wahl-API** `https://api.hypixel.net/v2/resources/skyblock/election`, ohne Key, alle 10 min. Faktor aus Perk-Name (`MOAR SKILLZ`) oder aus einer Beschreibung, die Dungeon/Catacombs/Class und XP mit Prozent nennt. Minister-Perk zählt mit.
2. **Ansage im Chat** (`core/event/XpNotice`): `HOLIDAYS! Temporarily earn 30% more skill AND dungeon experience!`. Sie kommt nur beim Betreten von SkyBlock aus einer anderen Lobby, zusammen mit `Welcome to Hypixel SkyBlock!`. Begrüßung ohne Ansage = kein Event. Endet es, während du auf SkyBlock bist, merkt es der erste Run mit normaler XP. Nach einem Neustart des Spiels ist die Ansage beim nächsten Betreten wieder da, deshalb wird sie nicht gespeichert.
3. **Messung** je Run über alle Klassen: Auf M7 zeigt schon der erste Run ein Event, wenn er mehr gibt, als ohne möglich ist (`docs/RTCA.md`). Sonst gilt: zwei Runs in Folge ≥ 4 % über dem Normalwert = unbekannter Bonus, gilt für alle Klassen und Floors. Der erste normale Run beendet ihn. Ein Run ohne Vergleichswert (erster auf einem Floor) ändert nichts, sein Bonus wird herausgerechnet. Hält er länger als 8 Tage, war es eine dauerhafte Verbesserung und wird Normalwert.

Deshalb muss kein Eventkalender gepflegt werden. Wer eine Speicherdatei von vor 0.4.0 hat, in der ein Event als normal gilt: Zu hohe M7-Werte werden beim Laden eingeordnet (`XpRates.repair`).

## Amtszeit
SkyBlock-Jahr = 124 h ab 1560275700 s. Wechsel am 27. Late Spring = 88 Tage à 20 min nach Jahresbeginn. Geprüft: Paul bis 26.12.2026 20:15 MEZ. Danach gilt der Perk sofort nicht mehr, auch wenn die API noch alt ist.

## Rechnung
- HUD: RTCA **ohne** Event, die Marke `XP +50%` steht neben dem Titel (bei Paul zusätzlich `Paul`).
- Hover: `With Derpy +50%, 2d 4h left  1252 runs` (normal 1877), als bliebe das Event bis zum Schluss. Restzeit nur bei Bürgermeistern.
- Bei bekanntem Event zählen ab zwei Runs die gemessenen Werte statt der Hochrechnung.
- Grenze: Dauert ein Event nicht bis Class Average 50, liegt der echte Wert zwischen beiden Zahlen.
