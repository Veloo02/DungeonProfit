# Dungeon Score und die Meldung vor S+

Wunsch des Nutzers (30.12.2026): „285 wenn ein puzzle fehlt, 290 wenn trap/yellow fehlt, 295 wenn nur noch secrets fehlen“. 300 ist S+, dann geht es in den Boss. Weil jede Karte anders ist, soll die Mod selbst sehen, was fehlt.

| Es fehlt | Meldung ab | Beispiele |
|---|---|---|
| ein Puzzle, offen oder gescheitert | **285** | `Ice Fill left`, `Quiz + Trap left`, `Higher Or Lower failed`; noch nicht entdeckt: `Puzzle left` |
| Trap, der gelbe oder ein normaler Raum | **290** | `Trap left`, `Trap + Yellow left`, `1 room left`, `Rooms left` |
| nur noch Secrets | **295** | `Only secrets left` |

- Es zählt der erste Treffer von oben: Fehlen Puzzle und Trap, gilt 285, und beides steht da.
- 3 s lang, ohne Ton, nur auf dem eigenen Bildschirm. Zahl und Text laufen so lange mit, bei 300 ist sie sofort weg.
- Je Run jede Stufe höchstens einmal und nur aufwärts: nach 290 kommt keine 285 mehr. Ab 300 kommt nichts mehr.
- Im Boss, nach dem Run und draußen ist sie sofort weg. Schalter: `Dungeon score alert`.
- Ein normaler Raum zählt seit 0.7.1 zu 290 (unsere Entscheidung): Er bringt 4 bis 5 Punkte wie Trap und Gelb. Bis 0.7.0 kam `1 room left` erst ab 295, da springt der Score mit dem letzten Raum schon auf 300.
- Springt der Score im selben Augenblick auf 300, kommt keine Meldung, z. B. wenn das letzte Puzzle gleich nach 286 fertig wird und 301 daraus macht.

Code: `core/ScoreAlert` (rechnen, Regeln), `core/run/DungeonMap` (Karte), `core/text/TabLines` (Tab-Liste), `mc/MapReader` (Slot 9), `mc/MenuReader` (liest fünfmal pro Sekunde), `hud/AlertHud` (Anzeige).

## Warum jede Sekunde zählt
Rückmeldung des Nutzers vom 31.12.2026 zu 0.7.0: „Der 295 reminder kommt immer erst bei 300“. Von 295 bis 300 sind es auf M7 oft nur rund 4 s. In 0.7.0 ging davon im Median die Hälfte verloren, in jedem vierten Lauf alles:
- **Gewartet:** Gelesen wurde zweimal pro Sekunde, und dann musste eine Sekunde lang dasselbe fehlen. Jetzt fünfmal pro Sekunde und ohne Warten. Nur wenn Karte und Tab-Liste sich gerade widersprechen, wartet die Meldung höchstens 2 s.
- **Zu tief gerechnet:** Mimic, Prince und Bats kannte die Mod erst aus der Sidebar, bis zu 12 s zu spät. So lange fehlten bis zu 4 Punkte, die NoammAddons schon mitzählte. Jetzt zählen die Ansagen im Party-Chat.

## Warum nicht die Zahl aus der Sidebar
In der Sidebar steht `Cleared: 92% (214)`. Die Zahl in der Klammer ist der Score, aber:
- **Sie ist vor dem Boss rund 30 zu klein**, weil Blood und Boss fehlen und das Tempo anders gerechnet wird. Bei 300 auf der Karte von NoammAddons steht dort etwa 270.
- **Sie ist nur alle 10 Sekunden neu.**

Die Mod rechnet deshalb wie NoammAddons, Skyblocker und Odin aus der Tab-Liste, als wären Blood und Boss schon geschafft. Aus der Sidebar kommt nur, was in keiner Liste steht und niemand ansagt: Mimic, Prince und Bats.

## Formel
Räume zählen in Feldern der Karte: Ein großer Raum aus vier Feldern zählt vier. `N` = alle Felder, ab F5 meist 36, der Boss zählt mit. `c` = `Completed Rooms` aus der Tab-Liste. `u` = ungelöste Puzzles, `d` = Tode.

| Teil | bis | So rechnet die Meldung |
|---|---|---|
| Speed | 100 | 100, nach Ablauf des Zeitlimits weniger |
| Exploration, Räume | 60 | `60 × c' / N`, abgerundet |
| Exploration, Secrets | 40 | `40 × Secrets % / nötige %`, abgerundet |
| Skill | 100 | `20 + 80 × c' / N − 10 × u − (2 × d − 1)`, mindestens 20 |
| Bonus | | Crypts bis 5, Mimic 2, Prince 1, je Spieler ein Bat 1, Paul mit EZPZ 10 |

`c'` = `c` + Boss, solange der Raum des Watchers offen ist auch + Blood.

- Nötige Secrets: Entrance und F1 30 %, F2 40, F3 50, F4 60, F5 70, F6 85, F7 und Master Mode 100.
- Zeitlimit: F1–F3, F5 und Entrance 10 min, F4 und F6 12, F7 14; M1–M5 8, M6 10, M7 14.
- Der erste Tod kostet 1, jeder weitere 2. Dass der erste mit einem Spirit Pet 1 weniger kostet, ist nicht zu erkennen: gerechnet wird mit Pet.
- `N` steht nirgends. Es ist die Zahl, bei der `Completed Rooms` und `Cleared` am öftesten zusammenpassen: 33 Räume und 92 % gibt es nur bei 36.
- Ein Puzzle bringt rund 15 Punkte, Trap oder Gelb 4 bis 5 und ihre Secrets. Genau deshalb passen 285, 290 und 295.

**Die Zahl in der Sidebar** ist dieselbe Rechnung mit `c` statt `c'` und `100 × c / N` statt Speed. Belegt an 1.589 Messpunkten aus echten F7- und M7-Runs.

## Mimic, Prince und Bats
Stehen in keiner Liste. Die Mod nimmt, was zuerst kommt:
1. **Party-Chat:** Die Mods der Mitspieler sagen es an, z. B. `Party > [MVP+] Ben: Mimic Killed!`. Mimic und Prince zählen einmal, ein Bat je Spieler, der Mimic erst ab Floor 6.
2. **Eigene Zeilen von Hypixel** für den eigenen Prince und Bat und einen gefangenen Mimic.
3. **Sidebar:** Was dort über der eigenen Rechnung liegt. Verglichen wird, sobald nach einer neuen Zahl auch die Tab-Liste neu ist, spätestens nach 1,25 s. Hat sich dazwischen etwas geändert, zählt nur, was sicher darüber liegt.

Nichts zählt doppelt: Was die Zahl in der Sidebar schon enthält, kommt durch eine Ansage nicht noch einmal dazu.

## Signale
IDs in `docs/SIGNALE.md` (G44–G50).

**Tab-Liste** (echter Mitschnitt vom 20.10.2026):
```
 Opened Rooms: 3
 Completed Rooms: 3
 Secrets Found: 0%
Puzzles: (3)
 ???: [✦]
```
`[✔]` gelöst, `[✖]` gescheitert, dahinter manchmal der Name des Spielers.

**Karte in Slot 9:** 128 × 128 Farbwerte. Die Mod liest genau das Bild, das der Spieler dort sieht. Unentdeckte Räume sucht sie nicht in der Welt.

| Farbe | Raum | | Farbe | Raum |
|---|---|---|---|---|
| 30 | Eingang (grün) | | 74 | gelb (Miniboss) |
| 63 | normal | | 82 | Fairy |
| 66 | Puzzle | | 18 | Blood |
| 62 | Trap | | 85 | noch zu, mit Fragezeichen |

- Jede Karte ist anders gebaut. Der grüne Eingang verrät, wie groß ein Feld ist und wo das Raster anfängt (F7: 16 Pixel, dazwischen 4).
- Geschafft ist ein Raum mit weißem (34) oder grünem (30) Haken in der Mitte.
- Ist Trap oder Gelb noch nicht entdeckt, fehlt der Raum auch. Erst wenn alle Felder zu sehen sind und keiner davon dabei ist, gibt es ihn nicht. Trap gibt es ab Floor 3.
- Liegt die Karte gerade nicht im Slot, kommt ihr Bild trotzdem weiter: Die Mod merkt sich die Nummer der Karte. Liegt dort ein anderes Bild (am Ende des Runs), zählt es nicht.
- Karte und Tab-Liste sind nicht gleichzeitig neu: Ein fertiger Raum hat oft schon seinen Haken und zählt in der Tab-Liste erst bis zu eine Sekunde später. So lange wartet die Meldung, sonst stünde dort kurz das Falsche.

## Geprüft
**Nachgespielt** mit den echten Messpunkten, zu 128 Runs zusammengesetzt. Sie liegen 10 s auseinander, was dazwischen geschah, ist je sechsmal gewürfelt: 768 Läufe, 468 davon mit 300 vor dem Boss.

| | 0.7.0 | 0.7.1, niemand sagt etwas an | 0.7.1 mit Ansagen im Party-Chat |
|---|---|---|---|
| Meldung `295` nach den wahren 295 (Median) | 2,0 s | 0,8 s | 0,5 s |
| wahrer Score dabei (Median, höchstens in 95 %) | 297, 302 | 297, 300 | 296, 299 |
| danach noch bis 300 (Median) | 2,3 s | 3,9 s | 4,5 s |
| ein Viertel hat höchstens | 0,1 s | 2,0 s | 2,8 s |
| keine einzige Meldung vor 300 | 121 von 468 | 21 | 12 |
| zu früh | 51, bis 6 Punkte | 0 | 4, um 1 Punkt |

- Bis 0.7.0 stand hier „bis 300 vergehen im Median 13 s“. Das galt für alle drei Stufen zusammen und mit zu langsam gewürfelten Secrets, für 295 stimmte es nicht.
- **Im echten Client** (26.2 und 26.3) mit nachgestellter Karte: `tools/e2e/play16.sh`. Von der neuen Tab-Liste bis zur Meldung vergehen höchstens 0,2 s. Das Lesen kostet im Schnitt 0,03 ms je Tick.
- 0.7.1 auf Hypixel noch nicht gesehen. `/dgp dump` direkt nach einem Run schreibt dafür den ganzen Verlauf (`Score`) und die Karte (`Map`).

## Offen
- ❓ Ob Hypixel Pauls 10 Punkte schon in die Sidebar rechnet. Beides ist abgedeckt: Liegt die Sidebar 8 oder mehr über der eigenen Rechnung, sind sie schon drin.
- ❓ NoammAddons zählt höchstens einen Bat, solange man dort nichts umstellt, die Mod einen je Spieler. Ihre Zahl kann deshalb 1 bis 3 höher sein.
- ❓ Die Zeilen im Party-Chat stammen aus dem Code von sechs Mods (G50), auf Hypixel sind sie noch nicht gegengeprüft. Was die Mod nicht erkennt, zählt erst mit der Sidebar.
- Wer nach einem Absturz mitten in den Run kommt, bekommt keine Meldung: Der Anfang fehlt.

Quellen: Wiki „Dungeon Score“, Hypixel-Forum (Thread 5041310), Regeln nachgelesen bei NoammAddons, Skyblocker, Odin und SkyHanni (kein Code übernommen).
