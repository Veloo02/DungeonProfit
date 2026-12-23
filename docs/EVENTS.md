# Event-Erkennung

## Was wirklich mehr Dungeon-XP gibt
| Event | Wirkung | Erkennung | Quelle |
|---|---|---|---|
| **Derpy** (Bürgermeister), Perk `MOAR SKILLZ!!!` | +50 % | Wahl-API | Wiki: gilt auch für Catacombs; Klassen-XP ×1,5 laut FishMod |
| **Century-Event** (Raffle of the Century) | +50 % Dungeon- und Klassen-XP; zuletzt 1.–8. Juli 2026 | Messung | Patchnotes 1.7.2026 |
| **Calvin** (Rückkehrer nach 90 Tagen Pause) | +5–25 % für 7 Tage | Messung | Patchnotes 6.10.2026 |
| **Paul** (Bürgermeister) | **keine XP.** Truhen −20 % (`Marauder`), +10 Score (`EZPZ`), Blessings +25 % | Wahl-API, Anzeige `Paul` | Wahl-API 22.12.2026 |
| Aura (Spezial-Bürgermeister) | FishMod rechnet ×1,59 auf Catacombs-XP, im Wiki nicht belegt ❓ | Messung | – |
| Jerry | wechselnde Perks | Messung | – |

## Zwei Wege, die sich ergänzen
1. **Wahl-API** `https://api.hypixel.net/v2/resources/skyblock/election`, ohne Key, alle 10 min. Faktor aus Perk-Name (`MOAR SKILLZ`) oder aus einer Beschreibung, die Dungeon/Catacombs/Class und XP mit Prozent nennt. Minister-Perk zählt mit.
2. **Messung** je Run über alle Klassen: zwei Runs in Folge ≥ 4 % über dem Normalwert = unbekannter Bonus, gilt für alle Klassen und Floors. Der erste normale Run beendet ihn. Ein Run ohne Vergleichswert (erster auf einem Floor) ändert nichts, sein Bonus wird herausgerechnet. Hält er länger als 8 Tage, war es eine dauerhafte Verbesserung und wird Normalwert.

Deshalb muss kein Eventkalender gepflegt werden, und ein neues Event wird nach zwei Runs erkannt.

## Amtszeit
SkyBlock-Jahr = 124 h ab 1560275700 s. Wechsel am 27. Late Spring = 88 Tage à 20 min nach Jahresbeginn. Geprüft: Paul bis 26.12.2026 20:15 MEZ. Danach gilt der Perk sofort nicht mehr, auch wenn die API noch alt ist.

## Rechnung
- HUD: RTCA mit dem **aktuellen** Bonus, als würde er bleiben, dahinter `(+50%)`.
- Hover: `Without event 314 runs` und Restzeit bei Bürgermeistern.
- Bei bekanntem Event zählen ab zwei Runs die gemessenen Werte statt der Hochrechnung.
- Grenze: Dauert ein Event nicht bis Class Average 50, liegt der echte Wert zwischen beiden Zahlen.
