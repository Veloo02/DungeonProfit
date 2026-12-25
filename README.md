# DungeonProfit

Dungeon-Tracker für Hypixel SkyBlock. Fabric, Minecraft 26.2 und 26.3, dieselbe Jar für beide.
Nur Anzeige: Die Mod klickt nichts, tippt nichts und schickt nichts an den Server.

![Statistik-Fenster mit Beispieldaten](docs/screenshot-stats-loot.png)

## Installieren
1. Fabric Loader und die Fabric API für deine Minecraft-Version installieren.
2. `dungeonprofit-<version>.jar` aus [download/](download/) in den Ordner `mods` legen.
3. Im Spiel einmal SkyBlock-Menü → Skills → Dungeoneering öffnen. Erst danach kennt RTCA deine Klassenlevel.

Zum Ansehen ohne Run: `/dgp sim`, dann `/dgp stats`.

## Was es zeigt
- **Panel** nach jedem Run und im Dungeon Hub, auf Wunsch auch im Run: Zeit mit Downtime, Durchschnitt und Bestzeit der Session, Runs pro Stunde, S+-Quote, Profit und RTCA (Runs bis Class Average 50). `H 56 (1900)` heißt: noch 56 Runs als Healer, 1900 mit allen Klassen zusammen. XP-Events wie Derpy und die 40 % extra der ersten fünf Runs am Tag sind darin nicht enthalten, der Hover zeigt die Zahl mit Event.
- **Statistik-Fenster** `/dgp stats`: Loot, Runs mit Splits, frühere Sessions, seltene Drops und Mitspieler, filterbar nach Floor und Zeitraum.
- **Croesus:** Gewinn je Truhe neben dem Menü, die beste oben. Mit der Maus verschiebbar, Mausrad ändert die Größe, Rechtsklick setzt zurück.
- **Healer:** große Meldung, wenn ein Mitspieler wenig Leben hat. Den Amboss hörst du nur, wenn deine Ult bereit ist.

Gerechnet wird mit Instant Sell im Bazaar (minus 1 %) und Lowest BIN im Auktionshaus (minus Gebühren für 14 Tage). Truhenpreis, Dungeon Chest Keys und Kismet Feathers gehen immer ab. Steuer und Gebühren lassen sich in den Einstellungen ausschalten.

## Befehle
| Befehl | Wirkung |
|---|---|
| `/dgp` | Einstellungen, auch Position und Größe des Panels |
| `/dgp stats` | Statistik-Fenster, auch als Knopf `Stats` im Inventar oder über eine eigene Taste |
| `/dgp pb M7 3:58` | deine Bestzeit aus der Zeit vor der Mod eintragen. Sie steht im Hover als `All-time PB`, das Panel zeigt die Bestzeit der Session |
| `/dgp reset session` | neue Session; die alte bleibt im Statistik-Fenster |
| `/dgp sim` | fünf Minuten Beispieldaten, `/dgp sim stop` beendet sie |
| `/dgp dump` | Datei zur Fehlersuche in `config/dungeonprofit/dumps/`, ohne private Nachrichten |

Für die Weiterentwicklung: `CLAUDE.md`, `ABLAUFPLAN.md`, `docs/`.
