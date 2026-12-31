# Features

## Fertig in 0.7.1
| ID | Feature | Code |
|---|---|---|
| D1 | `Time 5h 10m (48:12 DT)`, Downtime auch vor dem ersten Run | `RunTracker`, `Stats` |
| D2 | `Run Time AVG 4:41 PB 4:12`: Bestzeit der Session, die Bestzeit überhaupt im Hover | `Stats`, `Records` |
| D3 | `Runs 56 (12.8/h)` | `Stats` |
| D4 | `S+ 86% (48/56)` | `Stats` |
| D5 | `Profit 520M (119.1M/h)`: gekaufte Truhen − Kosten − Keys − Kismets, Archfiend Helmet | `ChestParser`, `ChestTracker`, `Valuer` |
| D6 | `RTCA H 56 (1900)`: gespielte Klasse, ihre Runs, alle Runs bis Class Average 50, ohne Event und Tagesbonus. Ist sie fertig, steht dahinter die Klasse, zu der man wechseln sollte: `H done → M 670 (1813)` | `RtcaCalc`, `XpRates`, `ClassBook` |
| D7 | Event-Erkennung über Wahl, Chat-Ansage und Messung. Event und Tagesbonus (+40 % in den ersten fünf Runs) stehen im RTCA-Hover, neben dem Titel nur `Paul` | `Mayor`, `MayorService`, `XpNotice`, `XpRates` |
| D8 | Hover im Inventar: Profit, Runs, RTCA; Knöpfe Stop, Reset, Total, Stats; Titel klappt zu | `Panel`, `InventoryPanel` |
| D9 | Session/Gesamt, Speichern 5 s nach Run oder Truhe, sonst alle 60 s und beim Beenden | `DungeonProfit` |
| D10 | Einstellungsseite, HUD-Editor | `gui/` |
| D11 | Dump inkl. der letzten 12 Menüs (bei offenem Menü kann man nichts tippen) | `DumpWriter` |
| D12 | `/dgp sim`, `/dgp sim derpy`: Beispieldaten für Panel und Statistik-Fenster | `Simulation` |
| D13 | **Statistik-Fenster** (Bilder des Nutzers vom 22.12.): Loot (alle Drops, jede Truhe mit Inhalt und Kosten im Hover), Runs (Zeiten-Diagramm, Splits mit Median und Bestzeit, jeder Run mit Klasse, Secrets, Crypts und Toden des Teams), Sessions (alle früheren, anklickbar), Drops (D16), Players (gemeinsame Runs, Durchschnitt, S+). Filter nach Floor und Zeitraum | `gui/StatsScreen`, `core/log/`, `core/run/Splits`, `config/SessionStore` |
| D14 | Gewinn je Truhe neben dem Croesus- und Truhen-Menü, beste oben; im Menü verschiebbar | `ChestProfit`, `hud/ChestPanel`, `Spot` |
| D15 | Healer-Alarm: `Name is low` bei rotem Leben, Amboss nur bei bereiter Ult | `HealerAlert`, `hud/AlertHud`, `mc/TabReader` |
| D16 | **Drop-Wand** `/dgp drops`: der neueste seltene Drop groß mit Run-Nummer, alle früheren als Liste mit gerollt ja/nein und vor wie vielen Runs, je Drop ein Kästchen mit Anzahl zum Filtern (mehrere zugleich), dazu Wert, Runs seit dem letzten und Runs je Stück. Run-Nummer aus dem `Catacombs Profile` bei Mort | `core/log/Wall`, `RngItem`, `core/chest/Croesus`, `core/run/FloorMenu`, `gui/RngArt` |
| D17 | **Meldung kurz vor S+**: ab 285, wenn ein Puzzle fehlt, ab 290, wenn Trap, Gelb oder ein anderer Raum fehlt, ab 295, wenn nur noch Secrets fehlen (`docs/SCORE.md`) | `ScoreAlert`, `core/run/DungeonMap`, `mc/MapReader`, `hud/AlertHud` |
| O1 | Ungeöffnete Runs im Profit-Hover, rot ab 50 von 60; ab 55 Marke neben dem Titel | Tab-Liste `Unclaimed chests: N`, `TabLines` |
| O2 | Klassen-XP, PBs, Run-Nummern und XP-Messung je SkyBlock-Profil | `DungeonProfit.onProfile`, Ordner `profiles/<Name>` |
| O3 | Muster überschreibbar: `config.json` → `patterns` | `Patterns` |
| O4 | Eigenes Klassenlevel aus der Tab-Liste | `TabLines.ownClass` |
| O5 | Minecraft 26.2 und 26.3 in einer Jar | `mc/Keys` |

O1, O2 und O4 sind im Client 26.2 und 26.3 mit nachgebauten Tab-Zeilen geprüft (`tools/e2e/play3.sh`).

### Änderungen 0.7.0 → 0.7.1
Rückmeldung des Nutzers vom 31.12.2026: „Der 295 reminder kommt immer erst bei 300“.
- Behoben: Die Meldung wartet nicht mehr. Von 295 bis 300 sind es oft nur rund 4 Sekunden, davon gingen bisher etwa 2 verloren. Jetzt liest die Mod fünfmal pro Sekunde und meldet sofort.
- Behoben: Mimic, Prince und Bats zählen, sobald sie im Party-Chat stehen (`Mimic Killed!`). Bisher kannte die Mod sie erst aus der Sidebar, bis zu 12 Sekunden später, und lag so lange bis zu 4 Punkte unter NoammAddons.
- Geändert: Fehlt noch ein normaler Raum, kommt `1 room left` schon ab 290 wie bei Trap und Gelb. Die 295 gilt nur noch, wenn wirklich nur Secrets fehlen.
- Geändert: Zahl und Text laufen mit, solange die Meldung steht. Bei 300 ist sie sofort weg.
- Geprüft: 768 Läufe aus echten Messpunkten nachgespielt. Die Meldung kommt im Median 0,5 statt 2,0 Sekunden nach den 295, danach bleiben 4,5 statt 2,3 Sekunden. Gar keine Meldung vor 300 gab es in 12 statt 121 von 468 Läufen (`docs/SCORE.md`).

### Änderungen 0.6.2 → 0.7.0
Wunsch des Nutzers vom 30.12.2026: eine Meldung mit drei Stufen, kurz bevor der Score für S+ reicht.
- Neu: `285 Score` mit `Ice Fill left`, `290 Score` mit `Trap left` oder `Yellow left`, `295 Score` mit `Only secrets left`. Regeln, Formel und Belege: `docs/SCORE.md`.
- Neu: Welche Räume fehlen, liest die Mod aus der Karte in Slot 9 und der Tab-Liste. Das geht mit jeder Anordnung der Räume.
- Die Zahl in der Sidebar reicht dafür nicht: Sie ist vor dem Boss rund 30 zu klein und nur alle 10 Sekunden neu. Gerechnet wird deshalb wie bei der Karte von NoammAddons, als wären Blood und Boss schon geschafft.
- Neu in den Einstellungen: `Dungeon score alert`.
- Neu im Dump: die Abschnitte `Score` und `Map`.
- Geprüft: 121 echte F7- und M7-Runs nachgespielt, je fünfmal mit anderen Secrets, Crypts und Toden. In allen 605 Läufen stimmt die Stufe.

### Änderungen 0.6.1 → 0.6.2
Der Nutzer hat am 30.12.2026 aufgeschrieben, wie RTCA rechnen soll, dazu ein Endblock von Hypixel (M7 in den Holidays).
- Behoben: RTCA zeigte zu viele Runs, wenn während eines Events gemessen wurde, in den Holidays rund 7 %. Hypixel zählt ein Event zu den eigenen Boni dazu, die Mod rechnete es als „mal 1,3“ heraus. Für denselben Stand sind es jetzt 1813 statt 1937, NoammAddons zeigt 1842. Nachweis und Rechnung: `docs/RTCA.md`. Die gespeicherten Messwerte bleiben und werden neu gelesen.
- Behoben: Der erste normale Run nach einem Event konnte als neues Event mit +10 % gelten.
- Geändert: XP pro Run wird für jede Klasse einzeln gemessen, auch aus dem Team Bonus. Ein Run mit voller Party genügt, bisher musste man jede Klasse einmal selbst spielen.
- Geändert: Neue Perks und Ausrüstung zählen auch in einem angesagten Event sofort, bisher erst danach.
- Behoben: Kam durch neue Ausrüstung viel auf einmal dazu (ab 8 % für alle Klassen), konnte die Mod das für immer für ein Event halten, wenn man auch andere Floors spielte.
- Neu: Braucht die gespielte Klasse keine eigenen Runs mehr, nennt die Zeile die mit den meisten: `H done → M 670 (1813)`, im Hover `Switch to  Mage`.
- Geändert: Statt `~` vor der Zahl steht `est.` dahinter, solange etwas geschätzt ist. Der Hover sagt, was fehlt.
- Neu: Der Hover zeigt den gemessenen Anteil des Team Bonus: `XP per run (M7)  427k, others 106.8k (25%)`.
- Neu: Die Ansage zum SkyBlock Anniversary (+20 %) wird erkannt.
- Geändert: gerechnet wird mit ganzen Zahlen.
- Neu im Dump: die Zeilen des Panels mit Hover. `tools/dump_check.py` listet dazu die Klassen-XP je Run und meldet, wenn der Team Bonus kein Viertel ist.
- Geprüft: Alle Testfälle aus der Datei des Nutzers stimmen, dazu 300.000 zufällige gegen seine Formel. Sein Endblock läuft als Test und im echten Client mit. In rund 74.000 nachgestellten Runs liegt die gemessene XP-Zahl jeder Klasse nie mehr als 0,3 % neben dem wahren Wert.

### Änderungen 0.6.0 → 0.6.1
Rückmeldung des Nutzers vom 30.12.2026: Die Wand soll nicht schätzen, und falls doch, soll es nicht dastehen.
- Entfallen: `estimated` auf der Drop-Wand, in Liste, Karte und Hover.
- Geändert: Wird bei Croesus eine Truhe aus einem Run geöffnet, den die Mod nicht gesehen hat, nimmt sie die Zeit aus dem Eintrag dort. Bisher galt der letzte Run vor dem Kauf, das konnte viele Runs daneben liegen.
- Geändert: Weiß die Mod den Run einer Truhe nicht (Truhen von vor 0.5.0, Runs ohne Mod), zeigt der Hover das Kaufdatum statt Zeit und Score eines anderen Runs.
- Geprüft: Bei 430.000 nachgestellten Klicks in die Croesus-Übersicht trifft die Mod immer den richtigen Run, solange sie alle gesehen hat. Fehlt jeder 75. Run, liegt eine Truhe daraus im Schnitt einen Run daneben (0.6.0: vier). In 30.000 zufälligen Spielverläufen stimmen Nummer, Abstand und Reihenfolge mit einer zweiten, unabhängigen Rechnung überein.

### Änderungen 0.5.1 → 0.6.0
Der Nutzer hat am 30.12.2026 aus 20 Entwürfen das Aussehen der Drop-Wand gewählt (`ABLAUFPLAN.md`).
- Geändert: Keine Minecraft-Schilder mehr. Links steht groß der neueste Drop mit seiner Run-Nummer, darüber der aktuelle Run, darunter Wert, Anzahl in N Runs, gerollt, Runs seit dem letzten Handle und Runs je Handle. Rechts alle früheren Drops als Liste.
- Neu: Oben je Drop ein Kästchen mit Anzahl und Runs seit dem letzten. Ein Klick zeigt nur diesen Drop, weitere kommen dazu, ein zweiter Klick nimmt ihn wieder heraus, `Show all` zeigt alle. Karte und Zahlen links gelten immer für die Auswahl.
- Neu: `IM`, `WS` und `SW` in den Kästchen, denn die drei Scrolls haben dasselbe Bild.
- Geändert: Ist der Run einer Truhe nur vermutet (Truhen von vor 0.5.0), steht `estimated` daneben statt `~` vor der Nummer.
- Geändert: Ein leeres Kästchen gibt es nur noch für Drops von Floors, die man auch wirklich spielt.
- Behoben: Ein neues, teures Buch stand als `Enchanted Book (…)` auf der Wand und war abgeschnitten. Jetzt steht dort nur die Verzauberung.
- Geprüft: In 30.000 zufälligen Spielverläufen stimmen aktueller Run, Kästchen und die Zahlen der Karte für jede Auswahl mit einer zweiten, unabhängigen Rechnung überein. Im echten Client dazu 68 Drops in 1.306 Runs, Drops von allen Floors, frisch installiert und das kleinste Fenster.

### Änderungen 0.5.0 → 0.5.1
Rückmeldung des Nutzers vom 29.12.2026.
- Behoben: Nach einem M7-Run fehlte das Panel mit `Show panel: After runs + hub`. Bei den Drachen ist die Sidebar voll, die Zeile `The Catacombs (M7)` fällt heraus, und die Mod hielt das für „nicht im Dungeon“. Jetzt gilt man bis zum Weltwechsel als im Dungeon (`core/run/Area`).
- Geändert: Die Titelzeile zeigt kein `XP +30%` und keinen Floor mehr. Das Event steht weiter im RTCA-Hover.
- Geändert: `N runs ago` zählt den Run des Drops mit, wie die Liste bei Croesus: der letzte Run ist `last run`, der davor `2 runs ago`. Bisher war es einer zu wenig.
- Behoben: Zeigt Hypixel mehr Runs, als die Mod gezählt hat, rücken jetzt auch Schilder nach, die schon eine Nummer haben (`docs/DATENMODELL.md`). Der Chat nennt den Unterschied: `Run numbers read: M7 1,291 (+2).` `N runs ago` zählt solche Runs mit, Nummer und Abstand auf einem Schild passen immer zusammen.
- Behoben: Steht ein Floor mit arabischer Zahl da (`Floor 7` statt `Floor VII`, so auf einem Bild des Nutzers), erkennt die Mod ihn jetzt auch bei Croesus und im `Catacombs Profile`.
- Entfallen: Master Skull Tier 5 auf der Drop-Wand. Im Reiter Loot steht er weiter.
- Behoben: Im Profit-Hover zählte `+N more` auch Drops ohne Preis, die schon in der Liste standen.
- Geprüft: In 60.000 zufälligen Spielverläufen, die meisten mit Runs ohne Mod, stimmen Nummer und Abstand auf jedem Schild mit einer zweiten, unabhängigen Rechnung überein. Das Update mit Daten wie beim Nutzer (Drop in Run 1,287, zwei Runs danach) lief in 26.2 und 26.3: erst `1,287, 3 runs ago`, mit Hypixels 1,291 dann `1,289, 3 runs ago`.

### Änderungen 0.4.1 → 0.5.0
Wunsch des Nutzers vom 26.12.2026: eine Wand wie seine frühere, mit einem Schild je Drop.
- Neu: `/dgp drops` (auch `/dungeonprofit drops` oder der Reiter Drops im Statistik-Fenster) zeigt Handle, Shiny Handle, Scrolls, Claymore, Master Stars, Skull 5, Dyes und die teuren Drops von Floor 5 und 6 auf Schildern: Run-Nummer, Drop, gerollt ja/nein, vor wie vielen Runs. Im Hover: Datum, Zeit, Score, ganzer Truheninhalt und Gewinn.
- Neu daneben: Anzahl je Drop, wie viele davon shiny, Runs seit dem letzten, Runs je Drop. Ein Klick zeigt nur diesen Drop.
- Neu: Die Mod liest bei Mort im `Catacombs Profile`, wie oft jeder Floor geschafft ist, und zählt ab da mit. Ohne Mort: `/dgp runs M7 1234`.
- Neu: Jede Truhe merkt sich ihren Run, auch wenn sie erst später bei Croesus geöffnet wird.
- Entfallen: der Reiter Rare. Günstigere Drops stehen weiter im Reiter Loot.
- Geprüft: In 6.000 zufälligen Spielverläufen stimmen Run-Nummern, Anzahl, „vor N Runs“ und Schnitt mit einer zweiten, einfachen Rechnung überein. Im Chat-Log von 0.4.1 hängen die 15 Truhen, die gleich im Dungeon geöffnet wurden, am richtigen Run. Für die 22 von Croesus fehlen dort die Menüs, den Weg prüft nur der nachgebaute Client.

### Änderungen 0.4.0 → 0.4.1
Rückmeldung des Nutzers vom 25.12.2026.
- Geändert: `PB` im Panel ist die Bestzeit der Session, beim Knopf Total die seit der Installation. Die Bestzeit überhaupt steht im Hover: `All-time PB (M7)`.
- Behoben: Auf F7 und M7 erkannte die Mod keinen Rekord, weil `(NEW RECORD!)` dort allein in der nächsten Zeile steht. Darum blieb vor der Bestzeit immer ein `<`.
- Behoben: Neben dem Titel stand `XP +82%`, obwohl das Event nur 30 % gab. Die ersten fünf Runs eines Tages geben 40 % mehr, und 1,3 × 1,4 = 1,82. Dieser Tagesbonus wird jetzt getrennt gerechnet und steht nur im RTCA-Hover: `Daily bonus +40%  3 runs left`.
- Genauer: RTCA rechnet Score, Tagesbonus und Event aus jedem Run heraus und misst den Essence-Perk jeder Klasse einzeln (`docs/RTCA.md`).
- Neu im RTCA-Hover: XP pro Run für die gespielte Klasse und im Team, Klassen ohne gemessenen Perk (`Not measured yet`) und die Runs mit vollen Boni (`With maxed boosts (420k)`). Dazu passt die Zahl von NoammAddons.
- Behoben: War ein Run schneller als die feste Bestzeit, ohne dass Hypixel einen Rekord meldete, galt er trotzdem als echte Bestzeit.
- Geprüft: Ein öffentliches Chat-Log vom November 2024 (12 Sessions, rund 25.000 Zeilen) lief durch den echten `Tracker`. Alle 28 geschafften Runs sind einmal gezählt, alle 37 Truhen mit ihren 135 Drops gebucht.

### Änderungen 0.3.7 → 0.4.0
Rückmeldung des Nutzers vom ersten Spielen auf Hypixel.
- Behoben: RTCA zeigte während eines XP-Events zu wenige Runs (1251 statt 1900), weil das Event schon beim ersten gemessenen Run lief und als normal galt. Jetzt erkennt es die Ansage im Chat oder eine XP, die es ohne Event nicht gibt.
- Geändert: Vorn steht die Klasse, die du spielst, mit ihren eigenen Runs, dahinter alle zusammen: `H 56 (1900)`. Vorher war es die Klasse mit den meisten fehlenden Runs.
- Behoben: Downtime stand vor dem ersten Run still und blieb nach 10 min Party-Suche stehen. Sie zählt jetzt im Dungeon Hub von Anfang an, mit Sekunden, und pausiert erst 10 min nach dem letzten Lebenszeichen.
- Behoben: Das Panel fehlte im Run, wenn man nur einen der zwei Schalter ausstellte. Jetzt gibt es eine Einstellung `Show panel` mit drei Stufen, alte Einstellungen werden übernommen.
- Behoben: Kismets und Keys zählten zum höheren Verkaufsangebot, der Loot zum niedrigeren Kaufgebot. Jetzt gilt für beides dieselbe Preisart (`docs/PREISE.md`).
- Behoben: Ein Klick auf unsere Knöpfe im Inventar mit einem Item am Mauszeiger warf das Item weg.
- Neu: Kismets stehen in der Truhenliste in einer eigenen Spalte, der Profit-Hover nennt den Loot zusammen.
- Neu: `Prices` kann ohne Steuer und Gebühren rechnen, wie Skyblocker und NoammAddons.
- Neu: Healer-Alarm (D15), Truhen-Fenster verschiebbar (D14).
- Neu: Dump mit Einstellungen, Tab-Liste in Anzeigereihenfolge.

### Änderungen 0.3.6 → 0.3.7
Nur Leistung, Zahlen und Aussehen sind gleich. Gemessen im echten Client 26.3 im Container (`tools/e2e/perf.sh`), Statistik-Fenster mit 3.000 Runs; der Preisabruf außerhalb des Spiels mit einer nachgebauten Antwort in Originalgröße.

| | 0.3.6 | 0.3.7 |
|---|---|---|
| Panel im Spiel, je Bild | 13,5 µs, 52 KB | 6,0 µs, 15 KB |
| Inventar mit Hover, je Bild | 19,2 µs, 70 KB | 9,7 µs, 29 KB |
| Fenster, Reiter Runs, je Bild | 1.287 µs | 271 µs |
| Fenster, Reiter Players, je Bild | 833 µs | 306 µs |
| Bazaar-Antwort lesen, im Dungeon jede Minute (Hintergrund) | 36 ms, 63 MB | 23 ms, 4 MB |

- Schneller: Die Preisantworten werden im Vorbeigehen gelesen (`core/price/Feed`) statt erst ganz als Baum aufgebaut.
- Schneller: Schreibrichtung und Breite der Panel-Texte werden nur bei neuem Text bestimmt (`hud/Lines`), Durchschnitt, Median und Quoten einmal je Auswertung (`Report`).
- Schneller: Fehlende Preise nachtragen schlägt jedes Item nur einmal nach.
- Behoben: Ein Run ohne Floor in einer von Hand geänderten Datei schloss das Statistik-Fenster.
- Geprüft: 400 zufällige Kassenbücher und 20.000 zufällige Preisantworten ergeben dasselbe wie mit 0.3.6.
- Repo: `tools/e2e/api.py` stellt eine Preis-API nach, damit laufen die Tests im Client auch ohne Zugang zu Hypixel mit Preisen.

### Änderungen 0.3.5 → 0.3.6
Nur Leistung, Zahlen und Aussehen sind gleich. Gemessen außerhalb des Spiels im Container, Session mit 300 Runs und 300 Truhen.
- Schneller: Speichern hält das Spiel nicht mehr auf. Session und Gesamt werden nur noch kopiert (0,03 ms), Text und Datei entstehen im Hintergrund (vorher etwa 6,5 ms je Datei im Spiel). Unveränderte Dateien werden nicht neu geschrieben (`core/SaveQueue`).
- Schneller: Gewinn neben dem Truhen-Menü wird bei neuem Inhalt und einmal pro Sekunde gerechnet statt in jedem Bild (0,1 ms), Hover-Texte 4× pro Sekunde statt in jedem Bild (bis 0,1 ms).
- Schneller: Ein offenes Menü wird für den Dump nur neu gelesen, wenn sich ein Item geändert hat.

### Änderungen 0.3.4 → 0.3.5
- Behoben: Wer EXTRA STATS des letzten Runs anklickte, als der nächste schon lief, beendete damit den laufenden Run. Er läuft jetzt weiter, samt Splits.
- Behoben: EXTRA STATS eines gescheiterten Runs zählte in der nächsten Lobby als zweiter gescheiterter Run.
- Behoben: Während eines unbekannten XP-Events beendete der erste Run auf einem neuen Floor die Erkennung, und seine erhöhte XP galt als normal.
- Behoben: Scheiterte der erste Run einer neuen Session auf einem anderen Floor, sprangen AVG und PB dorthin.
- Behoben: Reset zwischen Kismet und Kauf buchte das Kismet im Protokoll der falschen Session.
- Repo: `.gitignore` schloss mit `run/` auch das Paket `core/run` aus.

### Änderungen 0.3.3 → 0.3.4
- Behoben: Wer EXTRA STATS erst in der Lobby des nächsten Dungeons anklickte, bekam den letzten Run doppelt gezählt.
- `tools/dump_check.py` wertet einen Dump von Hypixel aus.

### Änderungen 0.3.2 → 0.3.3
- Behoben: Das Panel zeigte als PB die schnellste Zeit seit der Installation, auch wenn man früher schon schneller war. Meldet Hypixel keinen `(NEW RECORD!)`, steht dort jetzt `PB <4:41`; mit `/dgp pb M7 3:58` oder dem nächsten Rekord stimmt sie.
- Neu: Karten mit „…“ zeigen beim Drüberfahren mehr: Runs je Floor, Durchschnitt je eigener Klasse, Gewinn je Truhensorte, Kosten nach Truhen, Keys und Kismets, Profit/h mit und ohne Downtime (`Report.byFloor`, `byClass`, `kinds`).

### Änderungen 0.3.1 → 0.3.2
- Behoben: Ein Fehler beim Zeichnen des Statistik-Fensters, etwa durch eine kaputte Session-Datei, hätte das Spiel beendet. Jetzt schließt sich nur das Fenster, mit Hinweis im Chat.
- Behoben: Stürzte das Spiel mitten im Run ab, zählte der Run nach dem Reconnect gar nicht. Jetzt zählt er mit der offiziellen Zeit.
- Behoben: Dauerte ein Reconnect länger als 60 s, galt der Run als gescheitert. Jetzt sind 10 min Zeit, erkannt wird derselbe Run am Server-Kürzel.
- Genauer: Verließ man einen Run, zählten bis zu 60 s danach als Laufzeit und drückten Profit/h und Runs/h. Sie zählen jetzt als Downtime, der Run endet mit dem Verlassen.
- `RunTest.thousandsOfRandomRuns`: 3.000 zufällige Runs gegen eine zweite Buchführung (verlassen, Reconnect, Absturz, EXTRA STATS, späte XP). Mit sieben eingebauten Fehlern geprüft, dass der Test sie findet.

### Änderungen 0.3.0 → 0.3.1
- Neu: Bestzeit je Abschnitt und Floor bleibt dauerhaft gespeichert (`records.json`), Spalte `PB` bei den Splits, im Hover eines Runs golden.
- Neu: Alte Sessions lassen sich im Fenster löschen (zweimal klicken). Das Gesamt bleibt unverändert.
- Klassenlevel für RTCA auch aus dem Tab-Widget `Dungeons:`, falls dort Zeilen wie `Healer 43: 12.3%` stehen (Format vermutet, G33). Sonst wie bisher über das Dungeoneering-Menü.
- Schneller: Mit einem Jahr Daten (365 Sessions, 16.000 Runs) rechnete das Fenster 250 ms am Stück; jetzt nur noch den offenen Reiter und nur nach Änderungen.

### Änderungen 0.2.8 → 0.3.0
- Neu: Statistik-Fenster (D13), offen über `/dgp stats`, den Knopf `Stats` im Inventar, die Einstellungen oder eine Taste (Standard: keine).
- Neu: Gewinn je Truhe (D14) und Marke „57/60 chests“.
- Neu: Runs, Truhen, Splits, Catacombs-XP, Mitspieler sowie Secrets, Crypts und Tode des Teams werden je Session mitgeschrieben. Alte Sessions bleiben nach Reset oder Pause in `sessions/` erhalten.
- Genauer: Kismet und Chest Key werden auch an ihrer Chatzeile erkannt, doppelt gezählt wird nichts. `RARE REWARD! ` gehört nicht mehr zum Itemnamen.
- `/dgp sim` läuft fünf Minuten und füllt auch das Statistik-Fenster. Echte Runs zählen währenddessen weiter, ein echter Run-Start beendet die Beispieldaten.
- `/dgp dump` merkt sich 1.200 statt 400 Chatzeilen, damit zwei ganze Runs samt Boss-Texten hineinpassen.
- Behoben: Fremde Chatzeilen direkt nach dem Truhenblock konnten als Drop zählen, wenn das Menü keinen Inhalt zeigte.
- Behoben: XP-Zeilen, die mehr als 3 s nach dem Endblock kommen, gingen für RTCA verloren (jetzt 15 s).
- Behoben: Kam dieselbe Mort-Zeile im laufenden Run noch einmal, zählte er als gescheitert.

### Änderungen 0.2.7 → 0.2.8
- Behoben: Ein Kismet wurde doppelt abgezogen, wenn man nach dem Reroll noch eine andere Truhe desselben Runs ansah. „You already rerolled a chest!“ gilt für den ganzen Run.

### Änderungen 0.2.6 → 0.2.7
- RTCA-Schätzung für einen noch nicht gespielten Floor übernimmt die eigenen XP-Boni vom schwersten gemessenen Floor (`XpRates.boost`).

### Änderungen 0.2.5 → 0.2.6
- Neu (Wunsch des Nutzers): Panel im laufenden Run ausgeblendet, auch im Inventar; nach dem Run und im Dungeon Hub sichtbar. Schalter „Hide during runs“ (`Panel.visible`, `tools/e2e/play4.sh`).
- Datenverbrauch: Preise komprimiert und jede Minute statt alle 15 s, außerhalb von Dungeons alle 30 min. Vorher rund 900 MB pro Stunde im Dungeon, jetzt etwa 33 MB (im Client 26.2 gemessen: 559 KB pro Minute).
- Ohne Internet gekaufte Items, Kismets und Keys bekommen ihren Preis beim nächsten Abruf nachgetragen (`ChestTracker.reprice`). Im Client 26.2 geprüft: offline gekauft, nach dem Neustart mit Internet stimmte der Wert.

### Änderungen 0.2.4 → 0.2.5
- Behoben: Stand in einer Speicherdatei `null`, verschwand das Panel bis zum Neustart (`core/Defaults`).
- Behoben: Die Warnung vor zu vielen ungeöffneten Runs war grau statt rot; jetzt „Unopened runs 52 / 60“.
- Testaufbau: `e2eJar` baut eine Test-Mod mit `/tabline`, nie ausliefern.

### Änderungen 0.2.3 → 0.2.4
- Neu: AH-Items minus Gebühren einer 14-Tage-BIN (`Valuer.afterAuctionFees`), unter Derpy mit vierfacher Abholsteuer.

### Änderungen 0.2.2 → 0.2.3 (Antworten des Nutzers)
- Standard: Runs/h und Profit/h ohne Downtime, RTCA immer für M7, AH-Items zum Lowest BIN statt zum kleineren Wert aus BIN und 3-Tage-Schnitt.
- `/dgp dump` enthält keine privaten Nachrichten und keinen Party-, Gilden- oder Co-op-Chat mehr.

### Änderungen 0.2.1 → 0.2.2
- Behoben: Eigene Klasse in der Tab-Liste wurde mit Rang wie `[MVP+]` nicht erkannt.
- `RealLinesTest`: Beispielzeilen aus SkyHanni, DragsimUtils und Devonian. Bei neuen Dumps die echten Zeilen dort ergänzen.
- `ChestTest.ledgerMatchesIndependentSum`: 20.000 zufällige Truhen gegen eine zweite Rechnung.

### Änderungen 0.2.0 → 0.2.1
- Behoben: Ein gescheiterter Run auf einem anderen Floor schaltete Panel und RTCA auf diesen Floor um.
- Neu: Nach Run oder Truhe wird nach höchstens 5 s gespeichert (vorher 60 s).
- Preis-Zuordnung in `core/price/ItemIndex`, Test mit allen 129 Drops gegen echte API-Daten (`PriceTest`). Bei doppelten Namen gewinnt immer dieselbe ID.

### Änderungen 0.1.0 → 0.2.0
- Behoben: Im HUD-Editor setzte Linksklick in 26.3 die Position zurück, Pfeiltasten taten nichts (SDL-Codes).
- Behoben: Ein verlassener Run wurde dem nächsten Floor zugerechnet; ein neuer Server auf demselben Floor galt als Reconnect.
- Behoben: Endete ein XP-Event, während eine andere Klasse gespielt wurde, blieben die übrigen Klassen erhöht.
- Behoben: Bei „Stop“ ging Klassen-XP verloren, RTCA lief falsch weiter.
- Behoben: Nach einem Bürgermeisterwechsel konnte eine alte API-Antwort den alten Bonus verlängern.
- Neu: „selbst gespielt“ und „Team Bonus“ werden getrennt gemessen.
- Schneller: Menüs werden einmal statt zehnmal pro Sekunde für den Dump gelesen.

## Offen
| ID | Feature |
|---|---|
| O6 | Warnung vor dem 72-h-Verfall |

## Befehle
`/dungeonprofit` oder `/dgp`: Menü · `stats [loot|runs|sessions|drops|players]` · `drops` · `reset session|total` · `dump` · `sim [derpy|stop]` · `price <Item>` · `class <klasse> <level>` · `pb <floor> <m:ss>` · `runs <floor> <total>`

## Bewusst nicht
Eigene Karte, Solver, Secrets, Kuudra, Party-Nachrichten, API-Key.
