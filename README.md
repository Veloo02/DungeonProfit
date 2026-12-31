# DungeonProfit

Dungeon-Tracker für Hypixel SkyBlock. Fabric, Minecraft 26.2 und 26.3, dieselbe Jar für beide.
Nur Anzeige: Die Mod klickt nichts, tippt nichts und schickt nichts an den Server.

![Statistik-Fenster mit Beispieldaten](docs/screenshot-stats-loot.png)

## Installieren
1. Fabric Loader und die Fabric API für deine Minecraft-Version installieren.
2. `dungeonprofit-<version>.jar` aus [download/](download/) in den Ordner `mods` legen. Beim Update die alte Jar dort löschen.
3. Im Spiel einmal SkyBlock-Menü → Skills → Dungeoneering öffnen. Erst danach kennt RTCA deine Klassenlevel.
4. Einmal bei Mort das `Catacombs Profile` öffnen. Erst danach stimmen die Run-Nummern auf der Drop-Wand mit Hypixel überein.

Zum Ansehen ohne Run: `/dgp sim`, dann `/dgp stats`.

## Was es zeigt
- **Panel** nach jedem Run und im Dungeon Hub, auf Wunsch auch im Run: Zeit mit Downtime, Durchschnitt und Bestzeit der Session, Runs pro Stunde, S+-Quote, Profit und RTCA (Runs bis Class Average 50). `H 56 (1900)` heißt: noch 56 Runs als Healer, 1900 mit allen Klassen zusammen. Bei `H done → M 670 (1813)` ist Healer fertig, als Mage fehlen die meisten Runs. XP-Events wie Derpy und die 40 % extra der ersten fünf Runs am Tag sind darin nicht enthalten, der Hover zeigt die Zahl mit Event.
- **Statistik-Fenster** `/dgp stats`: Loot, Runs mit Splits, frühere Sessions, seltene Drops und Mitspieler, filterbar nach Floor und Zeitraum.
- **Drop-Wand** `/dgp drops`: links groß der neueste Handle, Scroll, Claymore, Star oder Dye mit der Nummer seines Runs, darunter Wert, Anzahl, gerollt, Runs seit dem letzten Handle und Runs je Handle. Rechts alle früheren. Ein Klick auf ein Kästchen oben zeigt nur diesen Drop, weitere kommen dazu, `Show all` zeigt wieder alle. `IM`, `WS` und `SW` sind Implosion, Wither Shield und Shadow Warp.

![Drop-Wand mit Beispieldaten](docs/screenshot-stats-drops.png)

- **Croesus:** Gewinn je Truhe neben dem Menü, die beste oben. Mit der Maus verschiebbar, Mausrad ändert die Größe, Rechtsklick setzt zurück.
- **Healer:** große Meldung, wenn ein Mitspieler wenig Leben hat. Den Amboss hörst du nur, wenn deine Ult bereit ist.
- **Kurz vor S+:** Meldung im Run ab Score 285, wenn noch ein Puzzle fehlt, ab 290, wenn Trap, Gelb oder ein anderer Raum fehlt, und ab 295, wenn nur noch Secrets fehlen. Was fehlt, liest die Mod aus der Tab-Liste und der Karte in Slot 9.

![Meldung kurz vor S+](docs/screenshot-score.png)

Gerechnet wird mit Instant Sell im Bazaar (minus 1 %) und Lowest BIN im Auktionshaus (minus Gebühren für 14 Tage). Truhenpreis, Dungeon Chest Keys und Kismet Feathers gehen immer ab. Steuer und Gebühren lassen sich in den Einstellungen ausschalten.

## Befehle
| Befehl | Wirkung |
|---|---|
| `/dgp` | Einstellungen, auch Position und Größe des Panels |
| `/dgp stats` | Statistik-Fenster, auch als Knopf `Stats` im Inventar oder über eine eigene Taste |
| `/dgp drops` | Drop-Wand |
| `/dgp runs M7 1234` | wie viele M7-Runs du insgesamt hast, falls du das `Catacombs Profile` bei Mort nicht öffnen willst |
| `/dgp pb M7 3:58` | deine Bestzeit aus der Zeit vor der Mod eintragen. Sie steht im Hover als `All-time PB`, das Panel zeigt die Bestzeit der Session |
| `/dgp reset session` | neue Session; die alte bleibt im Statistik-Fenster |
| `/dgp sim` | fünf Minuten Beispieldaten, `/dgp sim stop` beendet sie |
| `/dgp dump` | Datei zur Fehlersuche in `config/dungeonprofit/dumps/`, ohne private Nachrichten |

Für die Weiterentwicklung: `CLAUDE.md`, `ABLAUFPLAN.md`, `docs/`.
