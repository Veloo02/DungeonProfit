# Datenmodell und Regeln

## Run
`Run { floor, startMs, endMs, officialMs, rank, score, completed, playedClass, xp{klasse→menge, teamBonus} }`

- **Start:** G1. **Ende:** G4 (Score). `officialMs` aus G5 ist die Zeit für AVG und PB; fehlt sie, `endMs - startMs` nehmen und nicht als PB werten.
- **Gescheitert:** Endblock ohne G5, oder Weltwechsel nach G1 ohne Endblock (Leave, Kick, Neustart). Zählt nicht in Runs, S+ und AVG. Die Zeit bis dahin bleibt in Time, der Hover zeigt `Failed: 2`.
- Verlassen: Der Run endet mit dem ersten Weltwechsel, die Zeit danach zählt sofort als Downtime.
- Wiederverbinden: Zeigt die Sidebar innerhalb von 10 min denselben Floor **und** Server (`m12AB`), läuft der Run weiter und die Zwischenzeit wird zu Laufzeit. Anderer Server oder Floor, oder 10 min vorbei: gescheitert.
- Spiel mitten im Run neu gestartet: Der Endblock zählt auch ohne gesehenen Anfang, mit der offiziellen Zeit. Als Laufzeit zählt nur, was seit dem Reconnect vergangen ist. Splits fehlen dann.
- Ein weiterer Endblock desselben Servers (EXTRA STATS) ist nie ein neuer Run. Kommt der Block des letzten Runs erst im nächsten laufenden Run, erkennt ihn der Tracker an derselben `Defeated`-Zeile mit einer Zeit, die zum laufenden Run nicht passt (mehr als 30 s zu lang oder 60 s zu kurz); der Run läuft weiter.
- Endblock: Reihenfolge egal, Schluss 1 s nach der letzten XP-Zeile, ohne XP nach 15 s.
- Entrance (E) zählt nicht.

## Zeit und Downtime
- **Laufzeit** = G1 bis G4. **Downtime** = G4 bis zum nächsten G1 (Croesus, Party suchen, Warp, Ready-Phase), dazu die Zeit im Dungeon Hub oder Dungeon **vor** dem ersten Run.
- Downtime läuft live mit und steht mit Sekunden im Panel: `Time 50m (5:12 DT)`.
- Pause: `E5` Minuten (Standard 10) nach dem letzten Lebenszeichen steht die Uhr. Lebenszeichen = bewegen, umsehen, Menü öffnen oder eine Zeile `Party Finder > …`. Das nächste Lebenszeichen lässt sie weiterlaufen. So macht eine Essenspause die Session nicht kaputt, langes Suchen im Party Finder zählt aber ganz.
- Bis 0.3.7 zählte vor dem ersten Run nichts, und nach 10 min Pause stand die Uhr bis zum nächsten Run, auch wenn man am Suchen war.
- `Time = Σ Laufzeit + Σ Downtime`.
- Folge: `Runs × AVG + DT ≈ Time`. Als Selbsttest im Dump ausgeben.
- Stop-Knopf: Uhr und alle Buchungen stehen.
- Neue Session nach `E6` Minuten ohne Dungeon-Aktivität. **Croesus öffnen ist Aktivität.**

## Pro Stunde
`wert / Time` (E4 „Runs only“: `wert / Laufzeit`). Unter 5 min Time `–` zeigen.

## AVG und PB
- AVG = Mittel aller abgeschlossenen Session-Runs auf dem zuletzt gespielten Floor.
- **PB im Panel = schnellster Run der Session** auf diesem Floor (Wunsch des Nutzers, 25.12.2026). Steht der Knopf auf Total, ist es der schnellste seit der Installation. Noch kein Run: `–`.
- Die Bestzeit überhaupt steht je Floor dauerhaft in `records.json` und erscheint nur im Hover: `All-time PB (M7)  3:41`. Quellen: eigene Runs, `/dungeonprofit pb`. Meldet G5 `(NEW RECORD!)`, die Zeit immer übernehmen, auch wenn der gespeicherte Wert kleiner ist (dann war er falsch). Ohne Rekord-Meldung und ohne `/dgp pb` ist die gespeicherte Zeit nur eine Obergrenze, der Hover zeigt `<4:41` (`Records.exact`).

## Profit
`Profit = Σ (Drops zum Kaufzeitpunkt bewertet) − Truhenkosten − Dungeon Chest Keys − Kismet Feathers`

| Regel | Warum |
|---|---|
| Nur **gekaufte** Truhen buchen, in dem Moment und in der laufenden Session | Croesus hebt 60 Runs für 72 h auf, viele öffnen gesammelt |
| Hover zeigt `N runs unopened` (Tab-Liste) | erklärt, warum Profit/h vor dem Öffnen niedrig ist |
| Kosten immer aus der Lore lesen, nie fest eintragen | Mayor Paul (gerade im Amt) senkt sie um 20 % |
| Kismet zählt beim Reroll, auch wenn die Truhe danach liegen bleibt | Feder ist weg |
| Kismet und Key zum selben Preis wie der Loot (Instant Sell → höchste Kauforder) | Loot zum niedrigen und Kosten zum hohen Preis ergab fast immer ein Minus |
| Key zählt, wenn er in den Kosten der gekauften Truhe steht | zweite Truhe je Run |
| `DELETED` → Eintrag abziehen, `DOUBLED` → noch einmal dazu, bis 10 s nach oder 3 s vor dem Kauf | sonst liegt ein gelöschtes Handle mit 400M+ im Profit |
| Preis beim Buchen einfrieren | wie GardenProfit |
| Zählt der Chat denselben Reroll oder Key wie das Menü, wird er nur einmal gebucht | Menü und Chat melden dasselbe |
| Key-Zeile ohne passende Truhe mit Key: nach 5 s der letzten Truhe zurechnen | Menü nicht gesehen, z. B. Mod gerade erst geladen |
| Kein Preis → 0, `?` anzeigen, Name in den Hover | nie still verschlucken |

**Doppelzählung:** Hypixel schreibt `… CHEST REWARDS` genau einmal je Kauf, danach ist das gemerkte Menü verbraucht. Reward-Chat (G18/G19) bucht nie selbst.
**Truhe direkt im Dungeon** nach dem Boss nutzt dasselbe Menü (G14) und läuft durch dieselbe Logik.

## Protokoll (Statistik-Fenster)
- Nur die Session schreibt jeden Run (`RunEntry`: Zeit, Floor, Dauer, Score, Klasse, Splits) und jede gekaufte Truhe (`ChestEntry`: Inhalt, Kosten) mit, höchstens 3.000. Das Gesamt bleibt eine Summe.
- Summe aller Truhen-Einträge = Profit des Kassenbuchs. Jackpot, WOMP WOMP und nachgetragene Preise ändern auch den Eintrag. Geprüft mit 20.000 zufälligen Truhen (`ChestTest`).
- In der Truhenliste und je Truhensorte steht der Gewinn **ohne** Kismet, das Kismet in einer eigenen Spalte: Es lag meist auf einer anderen Truhe des Runs, und eine kostenlose Wood-Truhe zeigte sonst −1,4M. Im Profit des Panels ist es abgezogen.
- Kismet ohne Kauf: eigener Eintrag „not opened“. Kismet mit Kauf gehört zur gekauften Truhe, „rerolled“ nur, wenn es dieselbe war.
- Floor einer Truhe: Titel des Run-Menüs bei Croesus, sonst Sidebar.
- Bestzeit je Abschnitt: kleinster Wert aller geschafften Runs auf dem Floor, dauerhaft in `records.json`.
- Löschen im Fenster entfernt nur die Datei in `sessions/`, nicht die Summen im Gesamt.
- Session zu Ende mit benutztem Kismet ohne Kauf: Der Eintrag „not opened“ bleibt in der alten Session.
- Session zu Ende (Reset oder Pause länger als E6): Datei `sessions/<Beginn>.json`. Gelesen wird der Ordner erst, wenn das Fenster zum ersten Mal aufgeht, im Hintergrund.
- Jede Truhe merkt sich das Ende ihres Runs (`ChestEntry.run`): im Dungeon der gerade geschaffte, bei Croesus der angeklickte. Steht der nicht im Protokoll (ohne Mod gespielt), sein spätestmögliches Ende laut Croesus. 0 = unbekannt.
- `Report` filtert nach Floor und Zeitraum. Trifft der Filter nur einen Teil einer Session, ist die Spielzeit die Summe der Run-Zeiten, sonst dieselbe wie im Panel.

## Drop-Wand (`core/log/Wall`, `RngItem`)
- Gerechnet wird aus dem Protokoll aller Sessions, neueste Runs zuerst. Gelöschte Sessions und die Zeit vor der Mod fehlen.
- Auf die Wand kommt, was in `RngItem.KNOWN` steht (Handle, Scrolls, Claymore, Master Stars, Dyes, Giant's Sword, Shadow Fury, Precursor Eye), und alles andere ab 50M je Stück. So ist auch ein neuer Drop dabei. Master Skulls nie, egal wie teuer (Wunsch des Nutzers, 29.12.2026).
- **Run-Nummer:** Hypixels Zahl der geschafften Runs auf diesem Floor (`Records.completions`, aus dem Menü bei Mort oder `/dgp runs M7 1234`), danach zählt die Mod mit. Jeder neue Run speichert seine Nummer (`RunEntry.no`). Ältere bekommen sie rückwärts gezählt.
- **Fehlende Runs:** Zeigt Hypixel mehr Runs als hier gezählt, hat die Mod welche nicht enden sehen, z. B. nach einem Absturz am Schluss oder ohne Mod gespielt. `Records.readings` merkt sich jeden Blick auf Hypixels Zahl und wie viele hier gezählt waren.
  - Wann sie waren, steht nirgends. Angenommen wird die längste Pause seit dem Blick davor: Runs nach ihr rücken auf, ältere behalten ihre Nummer. Fehlen mehr als fünf, zählt auch die Pause zwischen dem neuesten Run und dem Blick, dann lief die Mod wohl nicht.
  - Jeder Blick legt die Runs davor fest, auch die von vor dem ersten Blick, die keine eigene Nummer haben.
  - Ohne Run dazwischen: Eine neue Zahl in den zwei Minuten danach ist eine Berichtigung (`/dgp runs` vertippt), später lief ein Run ohne Mod.
  - Eine kleinere Zahl zieht alle Nummern herunter, der nächste Blick richtet es wieder.
  - 0.5.0 merkte sich die Blicke nicht: Dort gilt der Sprung zwischen zwei Nummern als Blick. Ein Sprung danach ist eine gelöschte Session, er verschiebt nichts.
- Gezählt wird je SkyBlock-Profil (`RunEntry.profile`), denn Hypixels Zahl gilt nur für das eigene. Runs von vor 0.5.0 kennen ihr Profil nicht und zählen zum aktuellen. Ein Run auf einem anderen Profil ohne bekannte Zahl bekommt keine Nummer. „Vor N Runs“ zählt die Runs aller Profile und den Run des Drops mit: 1 = der letzte Run (`last run`). Runs, die hier fehlen, zählen auch, wenn sie sicher nach dem Drop lagen. Auf einem Floor ist es deshalb immer Gesamtzahl minus Nummer plus 1. Der Schnitt (`Runs per handle`) nimmt nur Runs, die die Mod gesehen hat.
- Ohne Hypixels Zahl zählt die Mod ab dem ersten Run mit der Mod, dann steht oben ein Hinweis.
- **Welcher Run?** Der gespeicherte (`ChestEntry.run`). Zwei Fälle bleiben offen, dann gilt der letzte bekannte Run davor auf diesem Floor:
  - Truhen von vor 0.5.0 haben ihn nicht gespeichert, er lässt sich nachträglich nicht feststellen. Davor heißt hier: vor dem Kauf.
  - Runs ohne Mod stehen nicht im Protokoll. Davor heißt hier: vor dem Ende laut Croesus. Gibt es keinen älteren, steht der Drop ganz unten, mit `–` statt Nummer und `run unknown`.
  - Auf der Wand steht nichts davon (Wunsch des Nutzers, 30.12.2026; bis 0.5.1 war es ein `~`, in 0.6.0 `estimated`). Nur der Hover zeigt dann das Kaufdatum und weder Zeit noch Score, denn die gehören zu einem anderen Run.
  - Bekannte Grenze: Nach einer Stunde nennt Croesus nur noch ganze Stunden. Fehlt im Protokoll ein Run aus derselben Zeit, kann eine später geöffnete Truhe beim Nachbar-Run landen (gerechnet 5 von 100 Klicks, wenn jeder 75. Run fehlt; ohne fehlende Runs keiner). Die Mitspieler zu vergleichen brächte davon nur etwa zwei weg, darum nicht gebaut.
- **Runs seit dem letzten** und **Runs je Drop** zählen nur geschaffte Runs auf Floors, auf denen es den Drop gibt, beim Handle also F7 und M7. Der Schnitt ist einfach Runs geteilt durch Anzahl im gewählten Zeitraum.
- `rerolled` heißt: Kismet auf genau diese Truhe.
- **Auswahl:** Karte und Zahlen gelten für die angeklickten Drops zusammen (`Wall.sum`): Wert, Anzahl und gerollt zusammengezählt, Runs auf allen Floors, auf denen es einen davon gibt. Ohne Auswahl zählt jeder geschaffte Run, `Last handle` und `Runs per handle` gelten dann dem Handle, sonst der Auswahl.
- Ein leeres Kästchen (`×0`) zeigt die Wand nur für Drops von Floors, die mindestens ein Zehntel so oft geschafft sind wie der meistgespielte. Wer einmal M4 war, braucht dort keinen `Second Star`.

## Dateien (`config/dungeonprofit/`)
`config.json`, `session.json`, `total.json`, `records.json` (PB je Floor und je Abschnitt, geschaffte Runs je Floor, Blicke auf Hypixels Zahl), `classes.json` (XP je Klasse), `xprates.json` (gemessene XP pro Run), `prices.json`, `sessions/`, `dumps/`. `records`, `classes`, `xprates` liegen ab dem ersten erkannten Profil in `profiles/<Name>/`.
