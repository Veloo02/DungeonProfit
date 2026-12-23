# Übergabe an Claude Code – DungeonProfit

Stand: 23.12.2026, Version 0.3.4

- **Was:** Dungeon-Tracker für Hypixel SkyBlock. Fabric-Mod nur für den Client, zeigt nur an. Eine Jar für Minecraft 26.2 und 26.3, Java 25.
- **Stand:** fertig gebaut, 110 Tests grün, im echten Client gegen ein nachgebautes Hypixel gespielt. **Auf Hypixel selbst lief die Mod noch nie.**
- **Als Nächstes:** Test auf Hypixel, Dump auswerten, falsche Annahmen korrigieren (Abschnitt 5).
- **Nicht neu anfangen.** Der Code liegt in `DungeonProfit-0.3.4-Projekt.zip`. Fehlt er, frag den Nutzer danach.

Diese Datei fasst alles zusammen, auch das, was nur im Chat stand. ❓ heißt: auf Hypixel nicht belegt. Widersprechen sich Datei und Code, gilt der Code. Im Repo danach `CLAUDE.md`, `FEATURES.md` und `docs/` pflegen, nicht diese Datei.

## 1. So startest du (Nutzer, 5 Minuten)

1. Auf GitHub ein leeres Repo `Veloo02/DungeonProfit` anlegen.
2. ZIP entpacken und den Inhalt des Ordners `dungeonprofit` ins Repo legen, sodass `CLAUDE.md` ganz oben liegt. Pushen, oder Claude Code pushen lassen.
3. Claude Code mit dem Repo starten und das hier einfügen:

```
Lies UEBERGABE.md ganz, danach CLAUDE.md. Im Repo liegt eine laufende Version 0.3.4 von
DungeonProfit (Fabric, Minecraft 26.2 und 26.3, Java 25). Fang nicht neu an, sondern arbeite
Abschnitt 5 der Reihe nach ab. Wo ein Standard steht, nimm ihn und sammle Rückfragen bis zum
Schluss. Jeder gefundene Fehler bekommt erst einen roten, dann einen grünen Test. Nach jedem
Schritt: Tests grün, Version erhöhen, Jar nach download/, pushen. Meine Repos GardenProfit und
BlazeUtils nur lesen. Klein bleiben: keine neuen Fenster, Befehle oder Einstellungen ohne
Rückfrage. Am Schluss: Download-Link und eine kurze Liste, was ich im Spiel testen soll.
```

## 2. Was der Nutzer will

### Auftrag im Wortlaut (22.12.2026)
```
Will nen dungeon tracker machen für skylock ähnlich wie blaze und garden profit
Aber der soll halt alles in dungeon tracken

ich würd so ein compact gui gut finden
irgendwie so zB

Time: 1h30min (20min DT)
Run Time: AVG 4:35 PB 3:58
Runs: 56 (17/h)
S+: 84% (48/56)
Profit: 520m (37m/h)
RTCA: H 320

RTCA ist runs till class average also bis man alle klassen auf 50 hat
```
Später dazu:
- „Nen event detector wäre auch gut das detected wann paul ist oder irgendwelche anderen events die mehr xp geben und das dann automatisch adapted bzw auf rtca rauf rechnet.“
- „Design wie von blaze traxker“
- „Mach 26.2 und 26.3“
- „Orientier dich mal an den ganzen aktuellen dungeon mods die es gibt wie odin noamm etc“, dazu drei Bilder (unten).

### Entschieden (nicht noch einmal fragen)
| Thema | Entscheidung |
|---|---|
| Preise | Bazaar: Instant Sell. Auktionshaus: Lowest BIN |
| Abzüge | immer 1 % Bazaar-Steuer, AH-Gebühren für eine 14-Tage-Auktion und der Truhenpreis |
| Werte pro Stunde | nur Zeit im Run, ohne Downtime |
| S+ % | nur geschaffte Runs |
| RTCA-Floor | immer M7 |
| Panel sichtbar | nach einem Run bis zum Start des nächsten und im Dungeon Hub, im Run nie |
| Design | wie der Blaze-Tracker in BlazeUtils |

Preisart, Downtime, RTCA-Floor und Sichtbarkeit sind in den Einstellungen umschaltbar, die Entscheidungen sind der Standard.

### Die drei Bilder
Sie zeigen das Statistik-Fenster einer anderen Mod (Titel „Player Tracker“, Herkunft unbekannt). Nur die Idee zählt: **weder Code noch Aussehen übernehmen.** Oben fünf Reiter und zwei Filter (Floor, Zeitraum).

| Reiter | Karten | Links | Rechts |
|---|---|---|---|
| Loot | Chests, Loot, Cost, Profit, Per chest | Drops mit Symbol, Menge, Wert; kleine zusammengefasst | Truhen: Alter, Floor, Art, „rerolled“, Gewinn |
| Runs | Runs, Average, Fastest, S+ rate, Avg score | Balken der letzten 30 Runs mit Medianlinie, Splits (Median, Bestzeit) | Runs: Alter, Floor, Zeit, Score |
| Sessions | Sessions, Runs, Played, Profit/h, S+ rate | Liste, anklickbar | Zeiten, S+, Score, XP je Klasse, Splits, Loot |
| Rare, Players | nicht zu sehen | | |

Auf den Bildern zu sehen, bei uns nicht gebaut: Item-Symbole vor den Namen, die Splits „SS“, „EE2“ und „Lag“, wählbare Anzahl der Balken, Splits und Drops direkt in den Session-Details (bei uns zeigen die anderen Reiter die angeklickte Session). Nur bauen, wenn der Nutzer es möchte.

### Noch offen beim Nutzer
| Frage | Standard, bis er antwortet |
|---|---|
| Passt der Inhalt von „Rare“ und „Players“? | Rare: Drops ab 10M je Stück mit Runs seit dem letzten. Players: Mitspieler mit gemeinsamen Runs, Durchschnitt, S+ |
| „H 320“ = nächste Klasse + **alle** Runs bis Class Average 50? | ja |
| AVG/PB für den zuletzt gespielten Floor, Runs/S+/Profit über alle Floors? | ja |
| Drops aus dem Run selbst (Mobs, Secrets) mitzählen? | nein, nur Reward Chests |
| Verlassene Runs | zählen als „failed“, nicht in Runs und S+ |

### Arbeitsweise
- Deutsch, kurz, praktisch. Er testet selbst auf Hypixel und schickt Dumps. Sein PC läuft mit Windows.
- Texte im Spiel und Code Englisch, Kommentare und Doku Deutsch.
- Nach jedem Update: Version in `gradle.properties` erhöhen, Jar als `download/dungeonprofit-<version>.jar` (alte entfernen), pushen, Download-Link nennen.

## 3. Feste Regeln

**Hypixel**
1. Nie klicken, tippen, Befehle senden oder Menüs bedienen. Auch nicht `/showextrastats` (Odin und Devonian tun das, wir nicht).
2. Keine Pakete senden, ändern oder verzögern.
3. Nichts Unsichtbares anzeigen, keinen Chat ausblenden.
4. Erlaubt: Chat, Sidebar, Tab-Liste und offene Menüs lesen und daraus rechnen.

**Umfang:** ein Panel, eine Einstellungsseite, ein Statistik-Fenster, wenige Befehle. Keine Karte, Solver, Sounds, Webhooks, Party-Nachrichten, kein Kuudra, kein API-Key. Neue Ideen erst fragen.

**Lizenzen:** Andere Mods nur lesen. Spieltexte und Verhalten nachbauen, keinen Code kopieren (Liste in Abschnitt 16). System22 ist „All rights reserved“: dort auch kein Aussehen übernehmen. GardenProfit und BlazeUtils gehören dem Nutzer: Code von dort ist erlaubt, geändert oder gepusht wird dort nie etwas.

**Technik**
- Logik in `core/` ohne Minecraft-Import, mit JUnit-Tests.
- Keine Mixins, nur Fabric API und JUnit 5.
- Tasten und Maus nur über `mc/Keys`.
- Nach jeder Änderung gegen 26.2 **und** 26.3 bauen und vergleichen.
- Dumps enthalten keine privaten Nachrichten und keinen Party-, Gilden- oder Co-op-Chat.

## 4. Stand 0.3.4

### Fertig
| Bereich | Inhalt |
|---|---|
| Panel | Time mit Downtime, Run Time AVG/PB, Runs/h, S+ %, Profit/h, RTCA; Marke neben dem Titel (Event oder Truhen-Limit) |
| Inventar | Hover zu Profit, Runs und RTCA; Knöpfe Stop, Reset, Total, Stats; Titel klappt zu |
| Statistik-Fenster | Loot, Runs, Sessions, Rare, Players; Filter nach Floor und Zeitraum |
| Croesus | Gewinn je Truhe neben dem Menü, beste oben |
| Profit | gekaufte Truhen minus Truhenpreis, Dungeon Chest Keys und Kismet Feathers; Archfiend Helmet |
| RTCA | exakte Rechnung mit gemessener XP je Floor und Klasse |
| Events | Paul, Derpy über die Wahl-API; unbekannte Boni durch Messung |
| Speichern | je SkyBlock-Profil, alte Sessions einzeln, kaputte Dateien werden repariert |
| Werkzeuge | `/dgp sim`, `/dgp dump`, `tools/dump_check.py`, `tools/e2e` |

### Geprüft
- 110 JUnit-Tests grün. Darunter 20.000 zufällige Truhen und 3.000 zufällige Runs, jeweils gegen eine zweite, unabhängige Rechnung.
- Gegen 26.2 und 26.3 gebaut: Klassen bytegleich.
- Im echten Client mit nachgebauten Hypixel-Texten: ganzer Ablauf mit 0.3.2 in 26.2 und 0.3.3 in 26.3. 0.3.4 kurz in beiden Versionen: Run, Truhe, ausgeblendeter Chat und Neustart mitten im Run zählen richtig, in 26.2 auch Croesus, Key, gelöschtes Item und Abbruch. Keine Fehler im Log.
- Bazaar-, BIN- und Wahl-API live abgefragt (22.12.).
- Im Quellcode von Odin, NoammAddons, SkyHanni, Skyblocker, FishMod und Devonian nachgelesen: Keine davon schluckt eine Chatzeile, bevor wir sie lesen. Zusammen gestartet wurden sie nie.

### Annahmen, die erst ein Dump klärt
| ❓ | Annahme im Code | Wenn sie falsch ist |
|---|---|---|
| **Fortschritt im Menü `Dungeoneering`** (wichtigster Punkt) | wie im Skills-Menü: `Progress to Level XLIV: 12.3%`, nächste Zeile `1,234,567/24M` | RTCA kennt nur ganze Level und zeigt `~`. Ausweg: `/dgp class healer 43.7` |
| Tab-Widget `Dungeons:` im Dungeon Hub | Zeilen wie `Healer 43: 12.3%` oder `Healer 50: MAX` | Level kommen nur aus dem Menü |
| Kismet | zählt über Chatzeile oder Menüwechsel, höchstens einmal je Run. Offen: Öffnet sich nach dem Reroll die Croesus-Übersicht? | Kismet fehlt im Profit |
| High Class Archfiend Helmet | `WOMP WOMP! You just DELETED a …!` / `JACKPOT! You just DOUBLED a …!`, wirkt auf den ganzen Stapel | gelöschtes Item bleibt im Profit, bei Essence falsche Menge |
| 72-h-Verfall bei Croesus | nicht gebaut; die Lore enthält eine Zeile mit `Chests expire`, Format unbekannt | – |
| Aura (Spezial-Bürgermeister) | kein fester Bonus, nur Messung (FishMod rechnet ×1,59 auf Catacombs-XP) | – |

### Fehler, die es schon gab (nicht wieder einbauen)
**Runs**
- EXTRA STATS (Klick oder Odin) schickt den Endblock noch einmal, auch erst in der Lobby des nächsten Dungeons. Das ist nie ein neuer Run.
- XP-Zeilen kommen manchmal Sekunden nach dem Endblock: bis zu 15 s warten.
- Dieselbe Mort-Zeile noch einmal auf demselben Server ist kein neuer Run.
- Nach Absturz und Reconnect fehlt der Anfang, der Endblock zählt trotzdem.
- Ein verlassener Run endet mit dem Weltwechsel. Die Zeit danach ist Downtime, und er gehört nicht zum nächsten Floor.
- Ein gescheiterter Run auf einem anderen Floor schaltet Panel und RTCA nicht um.

**Truhen und Preise**
- „You already rerolled a chest!“ steht nach einem Kismet in **jeder** Truhe des Runs.
- Menü und Chat melden dasselbe Kismet oder denselben Key: nur einmal zählen, auch bei zwei Truhen kurz nacheinander.
- `RARE REWARD! ` gehört nicht zum Itemnamen. Fremde Chatzeilen nach dem Truhenblock sind keine Drops.
- Die Items-API führt `SHADOW_FURY` und `STARRED_SHADOW_FURY` unter demselben Namen: `STARRED_` überspringen. In GardenProfit 0.2.35 steckt dieser Fehler noch; dort nichts ändern, nur dem Nutzer sagen.
- Preise unkomprimiert alle 15 s waren rund 900 MB pro Stunde. Jetzt gzip und jede Minute: etwa 33 MB.

**RTCA und Events**
- Bei „Stop“ zählt die Klassen-XP weiter, sonst läuft RTCA falsch.
- Nach einem Bürgermeisterwechsel liefert die API noch den alten: Ende der Amtszeit aus dem Wahljahr rechnen.
- Endet ein Event, endet es für alle Klassen und Floors.

**Anzeige und Speichern**
- Ohne `(NEW RECORD!)` ist die schnellste eigene Zeit nur eine Obergrenze: `PB <4:41`.
- Ein Fehler beim Zeichnen darf das Spiel nie beenden (`drawSafely`, `guard`).
- `null` in Speicherdateien wird repariert (`core/Defaults`).
- `InputConstants.KEY_*` wird beim Kompilieren fest eingebaut und ist in 26.3 falsch.
- In der Tab-Liste kann ein Rang wie `[MVP+]` vor dem Namen stehen.

## 5. Nächste Schritte

### 5.1 Einrichten und prüfen
Repo füllen, Java 25 einrichten, `tools/beide.sh`. Fertig, wenn 110 Tests grün sind, beide Versionen gleiche Klassen ergeben und GitHub Actions grün ist. **Dann dem Nutzer sofort den Link zur Jar geben**, damit er 5.2 machen kann, während du 5.4 erledigst.

### 5.2 Test auf Hypixel (Nutzer, etwa 20 Minuten)
Die Mod merkt sich die letzten 12 Menüs und 1.200 Chatzeilen, `/dgp dump` reicht einmal am Ende.
1. `dungeonprofit-0.3.4.jar` und die Fabric API in den Ordner `mods` legen.
2. SkyBlock-Menü → Skills → **Dungeoneering** öffnen, 2 s offen lassen. Danach steht bei RTCA eine Zahl statt `open Dungeoneering`.
3. **Zwei Runs** spielen, nach dem ersten auf `EXTRA STATS` klicken. Im Run ist das Panel weg, danach wieder da.
4. Bei **Croesus** Übersicht, Run-Menü und Truhe öffnen und eine Truhe **kaufen**. Wenn ohnehin geplant: eine mit Kismet, eine mit Chest Key.
5. `/dgp stats` ansehen: Stimmen Zeit, Score, Splits, Secrets, Tode und Truheninhalt?
6. **Im Dungeon Hub** `/dgp dump` tippen und die Datei aus `config/dungeonprofit/dumps/` schicken, dazu die Klassenlevel laut Spiel und was falsch aussah.

### 5.3 Dump auswerten
1. `python3 tools/dump_check.py <dump.txt>`: zeigt je Muster die Treffer, fast passende Zeilen, Truhenblöcke mit Einrückung, Splits, unbekannte Boss-Zeilen und die Klassen-Menüs.
2. Jedes ❓ aus Abschnitt 4 klären. Echte Zeilen als Tests in `RealLinesTest` übernehmen, dann das Muster ändern.
3. Vergleichen: Klassenlevel vor und nach einem Run, Truhengewinn gegen SkyHanni oder Odin im selben Menü.
4. Selbsttest: Laufzeiten + Downtime = Time. Runs = Zunahme der Boss-Collection.
5. Als 0.4.0 ausliefern.

### 5.4 Code gegenlesen
Besonders `RunTracker`, `ChestTracker` und `XpRates` gegen die Abschnitte 8 bis 13. Jeder Fund braucht erst einen roten Test.

### 5.5 Nur auf Wunsch
| Idee | Was dafür schon da ist |
|---|---|
| Warnung vor dem 72-h-Verfall | braucht das Format aus dem Dump |
| Item-Symbole, weitere Splits, wählbare Balkenzahl | siehe „Die drei Bilder“ |
| Kismet-Rechner: Lohnt sich der Reroll? | Truheninhalt und Preise; es fehlen Drop-Chancen je Floor (Wiki) |
| Sessions zusammenlegen oder benennen | `SessionStore`, eine Datei je Session |
| Export als CSV | `runLog`, `chestLog` |
| Splits live als kleines HUD | `Splits`; widerspricht dem Wunsch „im Run nichts anzeigen“ |

## 6. Bauen und testen

### Versionen
| | 26.2 | 26.3 |
|---|---|---|
| Fabric API | 0.161.2+26.2 | 0.170.0+26.3 |
| Fabric Loader | 0.20.1 | 0.20.1 |

Loom `1.19-SNAPSHOT`, Plugin-ID `net.fabricmc.fabric-loom`, **keine** `mappings`-Zeile (26.x ist nicht verschleiert), Gradle 9.8.2, Java 25.

### Linux oder Claude Code in der Cloud
```
mkdir -p ~/jdk && cd ~/jdk
curl -sSL -o j.tgz "https://api.adoptium.net/v3/binary/latest/25/ga/linux/x64/jdk/hotspot/normal/eclipse" && tar xzf j.tgz
export JAVA_HOME=$(ls -d ~/jdk/jdk-25*) PATH=$(ls -d ~/jdk/jdk-25*)/bin:$PATH

tools/beide.sh          # baut und testet 26.2 und 26.3, vergleicht die Klassen, legt die Jar nach download/
```
`JAVA_HOME` in jeder neuen Shell setzen, auch vor Aufrufen mit `setsid` oder im Hintergrund.

### Windows (PC des Nutzers)
```
.\gradlew.bat build
.\gradlew.bat build "-Pminecraft_version=26.2" "-Pfabric_api_version=0.161.2+26.2"
.\gradlew.bat runClient
```
Anführungszeichen sind in PowerShell nötig, sonst trennt sie die Werte am Punkt. Es braucht ein JDK 25 (`java -version`); fehlt es, erst fragen, dann Temurin 25 installieren. Die Skripte in `tools/` laufen nur unter Linux.

### Eine Jar für beide Versionen
Ausgeliefert wird die mit 26.3 gebaute Jar (`"minecraft": ">=26.2 <26.4"`). Sie läuft nur deshalb in beiden, weil die Klassen gleich sind. 26.3 nutzt SDL: Pfeil links 263 → 80, Rechtsklick 1 → 3, `Type.KEYSYM` → `KEYBOARD`. Darum nie Zahlen oder `InputConstants`-Konstanten, nur `mc/Keys`.

### Nachgebautes Hypixel (Linux, ohne Bildschirm)
```
apt-get update && apt-get install -y xvfb xdotool imagemagick mesa-vulkan-drivers
python3 tools/e2e/gen.py                                     # Datapack erzeugen, nur beim ersten Mal
tools/e2e/alle.sh "26.3 0.170.0+26.3" "26.2 0.161.2+26.2"    # alles, etwa 13 min je Version
```
`drive.sh <Version> <Fabric API>` startet den Client, `play.sh <Version>` spielt den Grundablauf, die Bilder liegen in `/tmp/e-<Version>`. Alle anderen brauchen die Welt aus `play.sh`:

| Skript | Prüft | Erwartet |
|---|---|---|
| `play` | Run, Klassen-Menü, Kismet, Kauf, Jackpot | 1 Run, 1 Kismet, Profit etwa 737M (Preise schwanken), RTCA 296 |
| `play2` | Croesus, Key, gelöschtes Item, Abbruch, gescheiterter Run | M7: 1 Run + 1 failed, M5: 1 failed, 2 Truhen, 1 Key, 1 Kismet, Floor bleibt M7 |
| `play3` | Tab-Liste, Profilwechsel (Test-Mod in `tools/e2e/mod`) | je Profil eigene Dateien |
| `play4` | Sichtbarkeit des Panels | im Run aus, danach und im Hub an |
| `play5` | andere Mod blendet den ganzen Chat aus | 1 Run und 1 Truhe mehr |
| `play6` | Gewinn je Truhe, Marke „57/60 chests“ | andere Menüs bleiben leer |
| `play7` | ganzer M7-Run mit Boss-Zeilen, Statistik-Fenster | alle Splits |
| `play8` | Session zurücksetzen und löschen, nach `play7` | Datei in `sessions/` |
| `play9` | kaputte Session-Dateien | 0 Fehler, Spiel läuft |
| `play10` | Spiel mitten im Run beendet | genau 1 Run mehr |
| `play11` | Fenster über Taste, Einstellungen, Inventar-Knopf | öffnet sich |

Klickpunkte gelten für 1280×720 bei GUI-Größe 2. Die Test-Mod aus `e2eJar` nie ausliefern. OpenGL schlägt ohne Grafikkarte fehl, Vulkan übernimmt: normal.

## 7. Code-Karte

Alles läuft im Client-Thread, nur Preise und Wahl-API laden im Hintergrund.

```
DungeonProfit         zentrale Objekte, Laden und Speichern, Profilwechsel
DungeonProfitClient   Einstieg: Events, HUD, Tasten, Befehle; guard() fängt Fehler je Teil ab
Messages              eigene Chatzeilen, nur lokal

core/                 reines Java
  Tracker             verbindet alles: onChat, onChestMenu, onCroesus, onRunMenu, onWorldChange, tick → rtca()
  Panel               Zeilen, Marke und Hover als Daten; visible()
  Defaults            repariert geladene Dateien
  run/RunLines        Muster für Start, Floor, Server, Endblock, XP
  run/RunTracker      Zustände IDLE, RUNNING, ENDING; Laufzeit und Downtime
  run/Splits          Abschnitte aus Boss-Zeilen
  run/Stats           Kassenbuch für Session und Gesamt
  run/Records, Run    Bestzeiten; ein Run
  chest/ChestParser   Lore und Chatzeilen → ChestOffer
  chest/ChestTracker  Kauf, Kismet, Key, Helm, Preise nachtragen
  chest/Valuer        Einnahmen und Kosten je Item
  chest/ChestProfit   Gewinn je Truhe im offenen Menü
  log/                RunEntry, ChestEntry (Protokoll einer Session), Report (Auswertung fürs Fenster)
  rtca/ClassXp        XP-Tabelle
  rtca/ClassBook      Stand je Klasse, genau oder nur ganzes Level
  rtca/ClassMenuParser, DungeonClass
  rtca/XpRates        gemessene XP pro Run, unbekannte Events
  rtca/RtcaCalc       Runs bis Class Average 50
  event/Mayor         Perks und Amtszeit
  price/              Quote, PriceSource, ItemIds, ItemIndex, Body (gzip)
  text/               Text.clean, Fmt, Patterns (überschreibbar), TabLines

mc/                   ChatHook, MenuReader, SidebarReader, ItemData, Texts, Keys,
                      PriceService, MayorService, DumpWriter, Simulation
hud/                  PanelHud, InventoryPanel, ChestPanel, Theme, Ui
gui/                  SettingsScreen, HudEditorScreen, StatsScreen (zeichnet nur, rechnet in log/Report)
config/               Config, ConfigManager (Temp-Datei, *.broken), SessionStore
command/              DungeonProfitCommand
```

- **`ChatHook` liest in einer eigenen frühen Phase von `ALLOW_GAME`.** Odin und Devonian blenden End- und Truhenblock in der Standard-Phase aus. Nicht ändern.
- `MenuReader`: Sidebar alle 10 Ticks, Tab-Liste alle 40, offene Menüs alle 2.
- `PanelHud` rechnet höchstens 4× pro Sekunde, `Report` einmal pro Sekunde und nur für den offenen Reiter.
- Tests: `RunTest`, `ChestTest`, `RtcaTest`, `TrackerTest`, `ReportTest`, `PriceTest`, `RealLinesTest`. `reference/rtca_reference.py` ist eine zweite, unabhängige RTCA-Rechnung.

## 8. Hypixel-Texte

Jede Zeile läuft zuerst durch `Text.clean`: Farbcodes weg (auch `§#RRGGBB`), Leerzeichen zusammengefasst, getrimmt. Belegt durch aktuelle Mods, Wiki und Foren, sofern kein ❓ dabeisteht.

### Alle Muster
Exakt wie im Code. Jedes lässt sich ohne Update ersetzen: `config/dungeonprofit/config.json` → `"patterns": {"run.score": "…"}`, wirkt nach einem Neustart. Gruppen in gleicher Reihenfolge lassen, Fehlerhaftes wird ignoriert.
```
run.start          ^\[NPC] Mort: Here, I found this map when I first entered the dungeon\.$
run.header         ^(Master Mode )?(?:The )?Catacombs - (Entrance|Floor [IV]+)$
run.score          ^Team Score: (\d+) \((.{1,2})\)(?: \(NEW RECORD!\))?$
run.defeated       ^☠ ?Defeated (.+) in ([\dhms ]+?) ?(\(NEW RECORD!\))?$
run.xp             ^\+([\d,.]+) (\w+) Experience(?: (\(Team Bonus\)))?.*$
run.cata           ^\+([\d,.]+) Catacombs Experience.*$
sidebar.floor      The Catacombs \((E|[FM][1-7])\)
sidebar.server     \d+/\d+/\d+ ([mM]\d+\w+)
chest.title        ^(Wood|Gold|Diamond|Emerald|Obsidian|Bedrock)(?: Chest)?$
chest.runMenu      ^.*Catacombs - Flo.*$
chest.croesus      ^(?:\(\d+/\d+\) )?Croesus$
chest.bought       ^(?:(WOOD|GOLD|DIAMOND|EMERALD|OBSIDIAN|BEDROCK) )?CHEST REWARDS$
chest.helmet       ^(?:WOMP WOMP|JACKPOT)! You just (DELETED|DOUBLED) an? (.+)!$
chest.kismet       ^You used a Kismet Feather!$
chest.key          ^You used a Dungeon Chest Key to open another chest!$
class.percent      Progress to Level [^:]+: ([\d.]+)%
class.fraction     ([\d,.]+)([kKmM]?)/([\d,.]+)([kKmM]?)
tab.profile        ^Profile: ([A-Za-z ]*[A-Za-z]).*$
tab.unclaimed      ^Unclaimed chests: (\d+)$
tab.class          ^\[\d+] (?:\[[^]]+] )*(\w+) .*\((\w+) ([IVXLC]+|\d+)\)$
tab.classProgress  ^(Healer|Mage|Berserk|Archer|Tank) (\d+|[IVXLC]+): (?:([\d.]+)%|MAX)$
tab.team           ^(Secrets Found|Crypts|Team Deaths): ([\d,]+)$
```

### Endblock eines Runs
```
Team Score: 301 (S+)
☠ Defeated Maxor, Storm, Goldor and Necron in 10m 08s
> EXTRA STATS <
+1,021,979.3 Catacombs Experience
+671,543 Berserk Experience
+167,885.8 Archer Experience (Team Bonus)
```
- Reihenfolge der Zeilen nicht voraussetzen. Ohne `Defeated` ist der Run gescheitert.
- `Defeated … in …` nennt die offizielle Zeit, am Ende evtl. ` (NEW RECORD!)`.

### Truhen
| Signal | Wo | Text |
|---|---|---|
| Übersicht | Menütitel | `Croesus`, evtl. `(1/2) ` davor |
| Run | Menütitel | `Master Catacombs - Floor VII` oder `Catacombs - Floor V`; Truhen in den Slots 9–17, Name `Bedrock` usw. |
| Vorschau | Lore | `Contents`, Items, Leerzeile, `Cost`, dann `1,000,000 Coins` oder `FREE`, evtl. `Dungeon Chest Key`; geöffnet: `Already opened!` |
| Truhe | Menütitel | `Bedrock Chest` oder `Bedrock`; Slot 31 `Open Reward Chest` (Inhalt und Kosten), Slot 50 `Reroll Chest` |
| Reroll benutzt | Lore Slot 50 | `Click to reroll this chest!` → `You already rerolled a chest!` |
| **Gekauft** | Chat | `BEDROCK CHEST REWARDS`, darunter die Items mit **4 Leerzeichen** Einrückung; manchmal nur `CHEST REWARDS` |
| Kismet, Key | Chat | `You used a Kismet Feather!`, `You used a Dungeon Chest Key to open another chest!` |
| Abgelehnt | Chat | `You cannot afford this!`, `You need a Dungeon Chest Key to open another chest!`; bucht nichts |
| Nur Bestätigung | Chat | `RARE REWARD! <Name> found a <Item> in their <Typ> Chest!`, `<Name> unlocked <Typ> Essence x<N>!`; nie extra buchen |

Echter Block (F5, 12.10.2026):
```
  WOOD CHEST REWARDS
    Enchanted Book (Rejuvenate I)
    Enchanted Book (Feather Falling VI)
    Undead Essence x19
    Wither Essence x10

      Click HERE to re-queue into The Catacombs!
```
Itemnamen: `Enchanted Book (Legion I)`, `Wither Essence x30` (bei einem Stück fehlt `x1` in der Vorschau), `[Lvl 1] Spirit` (lila = Epic, sonst Legendary).

### Splits
Das Ende eines Abschnitts ist der Anfang des nächsten. Client-Zeit, Lag inklusive.
| Abschnitt | endet mit |
|---|---|
| Blood rush (ab der Mort-Zeile) | `The BLOOD DOOR has been opened!` oder erste Zeile von `[BOSS] The Watcher:` |
| Camp | `[BOSS] The Watcher: You have proven yourself. You may pass.` |
| Portal | erste Zeile des Floor-Bosses: Bonzo, Scarf, The Professor, Thorn, Livid, Sadan, Maxor |
| Boss entry | Mort-Zeile bis Boss, läuft über die drei davor |
| Maxor | `[BOSS] Storm: Pathetic Maxor, just like expected.` |
| Storm | `[BOSS] Goldor: Who dares trespass into my domain?` |
| Terminals | `The Core entrance is opening!` |
| Goldor | `[BOSS] Necron: You went further than any human before, congratulations.` |
| Necron | F7: Endblock. M7: `[BOSS] Necron: All this, for nothing...` oder erste Zeile von `[BOSS] Wither King:` |
| Dragons (M7) | Endblock |
| Terracottas (F6/M6) | `[BOSS] Sadan: ENOUGH!` |
| Giants | `[BOSS] Sadan: You did it. I understand now, you have earned my respect.` |
| Sadan, sonst der Boss von F1–F5 | Endblock |

Fehlt der bekannte Satz, zählt bei Storm, Goldor und Necron die erste Zeile des Bosses. Ein Abschnitt ohne gesehenen Anfang oder Ende fällt weg und wird nie geschätzt.

### Klassenlevel und Tab-Liste
- Menü `Dungeoneering`: Klassen in den Slots 29–33, Level im Namen, Fortschritt in der Lore ❓.
- Menüs `Dungeon Classes` (Slots 11–15) und `Ready Up` (29–33): `[Lvl 43] Healer`, nur ganze Level.
- Tab-Liste: `Profile: Mango ♲` · `Unclaimed chests: 12` · `[393] Name (Mage XL)`, tot `(DEAD)`, leer `(EMPTY)` · `Secrets Found: 45`, `Crypts: 5`, `Team Deaths: 1` (Zeile `Secrets Found: 87.5%` ignorieren).
- Dungeon Hub: Sidebar enthält `Dungeon Hub`, `Catacombs Entrance` oder `Forgotten Skull` und keinen Floor.

## 9. Runs, Zeit, Bestzeit

- **Start:** Mort-Zeile. **Ende:** `Team Score` oder `Defeated`, was zuerst kommt. Gebucht wird 1 s nach der letzten XP-Zeile, ohne XP nach 15 s.
- **Gescheitert:** Endblock ohne `Defeated` oder verlassen. Zählt nicht in Runs, S+ und AVG, die Zeit bleibt in Time.
- **Verlassen:** Der Run endet mit dem Weltwechsel. Zeigt die Sidebar innerhalb von 10 min denselben Floor und Server, läuft er weiter und die Zwischenzeit wird zu Laufzeit. Sonst gescheitert.
- **Spiel mitten im Run neu gestartet:** Der Endblock zählt ohne Anfang, mit offizieller Zeit. Splits fehlen dann.
- **EXTRA STATS:** Ein weiterer Endblock desselben Servers zählt nie. In der nächsten Lobby auch nicht, wenn dieselbe `Defeated`-Zeile innerhalb von 60 min wiederkommt.
- **Entrance (E)** zählt nicht.
- **Laufzeit** = Start bis Ende. **Downtime** = Ende bis zum nächsten Start, höchstens 10 min am Stück, danach steht die Uhr. Vor dem ersten Run ist beides 0. Sprünge über 30 s zählen nicht (Standby).
- `Time = Laufzeiten + Downtime`.
- **Neue Session** nach 60 min ohne Dungeon-Aktivität. Croesus öffnen ist Aktivität.
- **Pro Stunde** unter 5 min Spielzeit: `–`.
- **AVG** = Mittel der geschafften Session-Runs auf dem zuletzt geschafften Floor.
- **PB** dauerhaft je Floor. `(NEW RECORD!)` überschreibt immer, auch einen kleineren gespeicherten Wert. Ohne diese Meldung und ohne `/dgp pb` ist die Zeit nur eine Obergrenze: `PB <4:41`.

## 10. Truhen und Profit

`Profit = Drops zum Kaufzeitpunkt − Truhenpreis − Dungeon Chest Keys − Kismet Feathers`

- **Nur gekaufte Truhen** buchen, im Moment des Kaufs und in der laufenden Session. Croesus hebt bis zu 60 Runs 72 h lang auf, viele öffnen gesammelt.
- **Auslöser ist nur die Chatzeile** `… CHEST REWARDS`. Inhalt und Kosten kommen aus dem Menü, das höchstens 2 min vorher offen war. Ohne Menü liest `ChestTracker` die eingerückten Chatzeilen, dann ohne Kosten.
- **Kosten immer aus der Lore**, nie fest: Paul senkt sie um 20 %.
- **Kismet** zählt beim Reroll, auch wenn die Truhe danach liegen bleibt. Höchstens eins je Run.
- **Key** zählt, wenn er in den Kosten steht. Steht er nur im Chat, bekommt ihn nach 5 s die letzte Truhe.
- **Archfiend Helmet:** `DELETED` zieht den Eintrag ab, `DOUBLED` rechnet ihn noch einmal dazu, bis 10 s nach oder 3 s vor dem Kauf.
- **Preis beim Buchen einfrieren.** Ohne Internet Gebuchtes wird beim nächsten Preisabruf nachgetragen.
- **Kein Preis:** 0 rechnen, `?` anzeigen, Name in den Hover. Nie still verschlucken.
- **Protokoll:** Nur Sessions merken sich jeden Run und jede Truhe (höchstens 3.000), das Gesamt ist eine Summe. Summe aller Truhen-Einträge = Profit der Session.

## 11. Preise

| Quelle | Rhythmus |
|---|---|
| `https://api.hypixel.net/v2/skyblock/bazaar` | jede Minute in Dungeon und Hub, sonst alle 30 min |
| `https://hysky.de/api/auctions/lowestbins`, Ersatz `https://lb.tricked.dev/lowestbins` | ebenso |
| `https://api.hypixel.net/v2/resources/skyblock/items` (Name → ID) | alle 6 h |
| `https://api.hypixel.net/v2/resources/skyblock/election` (Bürgermeister) | alle 10 min |

`moulberry.codes/lowestbin.json` ist tot (HTTP 525). Kein API-Key: Hypixels Profil-API verlangt einen, und die Proxys von Skyblocker oder Odin gehören den jeweiligen Mods.

- **Bazaar** aus dem Orderbuch: `sell_summary[0]` = Instant Sell, `buy_summary[0]` = Sell Offer. Kein Kaufgebot = 0, **nicht** auf Sell Offer ausweichen.
- **AH-Gebühren einer 14-Tage-BIN:** Listing 1 % unter 10M, 2 % unter 100M, sonst 2,5 %. Laufzeit 55.200. Abholen 1 % ab 1M, nie unter 1M Auszahlung, bei Derpy 4 %.
- **Kismet und Key** zum Instant-Buy-Preis.

### Fallen bei den IDs
- `STARRED_`-IDs beim Aufbau Name → ID überspringen.
- Nicht über den Namen auffindbar, fest eingetragen (`ItemIndex.OVERRIDES`): `SHINY_NECRON_HANDLE`, `SHINY_WITHER_HELMET/CHESTPLATE/LEGGINGS/BOOTS`, `AUTO_RECOMBOBULATOR`, `DYE_NECRON`, `DYE_LIVID`.
- Regeln: `… Shard` → `SHARD_<NAME>`, Essence → `ESSENCE_WITHER`, `[Lvl 1] Spirit` → `LVL_1_EPIC_SPIRIT` oder `LVL_1_LEGENDARY_SPIRIT`, Bücher → `ENCHANTMENT_<NAME>_<STUFE>`.
- Ultimate-Bücher heißen anders (`ItemIds.ULTIMATE`), z. B. No Pain No Gain → `ULTIMATE_NO_PAIN_NO_GAIN`.
- Sterne (`✪`) aus Namen entfernen.

Größenordnung am 22.12.2026, nur zum Vergleichen: Necron's Handle 409M · Implosion 176M · Shadow Warp 170M · Wither Shield 169M · Fifth Master Star 92M · Recombobulator 9,8M · Wither Essence 2.015 · Undead Essence 446 · Kismet Feather 1,5M · Dungeon Chest Key 431k.

## 12. RTCA (Runs till Class Average 50)

Ziel: **alle fünf** Klassen auf 50. Level über 50 gleichen niedrigere Klassen nicht aus.

- Level 50 braucht **569.809.640 XP** je Klasse. Schritte 0 → 50: 50, 75, 110, 160, 230, 330, 470, 670, 950, 1340, 1890, 2665, 3760, 5260, 7380, 10300, 14400, 20000, 27600, 38000, 52500, 71500, 97000, 132000, 180000, 243000, 328000, 445000, 600000, 800000, 1065000, 1410000, 1900000, 2500000, 3300000, 4300000, 5600000, 7200000, 9200000, 12000000, 15000000, 19000000, 24000000, 30000000, 38000000, 48000000, 60000000, 75000000, 93000000, 116250000. Danach 200 Mio. je Level.
- Die gespielte Klasse bekommt volle XP, jede andere Klasse in der Party **25 %** davon (`Team Bonus`). Annahme: Party mit allen fünf Klassen.

### Rechnung
`Rest[c] = max(0, 569809640 − xp[c])`. Gesucht ist das kleinste N mit `Σ x[c] ≤ N`, wobei
`x[c] = max(0, aufrunden((Rest[c] − N·off[c]) / (main[c] − off[c])))`.
N per Verdoppeln und Binärsuche. `x[c]` sind die nötigen Runs je Klasse für den Hover.

Prüfwerte bei 350.000 XP pro Run, Reihenfolge Archer, Berserk, Healer, Mage, Tank:
| Level | Runs |
|---|---|
| 50, 50, 45, 50, 50 | 1.121, alle als Healer |
| 42, 45, 38.5, 47, 40 | 3.164 (791 / 440 / 983 / 29 / 920) |
| alle 0 | 4.071 |

### XP pro Run: messen statt schätzen
Der Endblock nennt die echten Zahlen, `XpRates` merkt sie sich je Floor und Klasse, getrennt nach „selbst gespielt“ und „Team Bonus“.
- Normalwert = Mittel der letzten 10 Runs ohne Event, höchstens 40 gespeichert. Ab dem ersten S+-Run zählen nur S+-Runs.
- Fehlt eine Art: aus der anderen mit 25 % umrechnen. Fehlt die Klasse: Mittel der übrigen.
- Floor nie gespielt: Tabellenwert mit `~`, mal eigene Boni vom schwersten gemessenen Floor (begrenzt auf 0,8 bis 2,5). F1 110, F2 220, F3 560, F4 1.420, F5 2.400, F6 4.880, F7 28.000, M1 15.000, M2 20.000, M3 35.000, M4 55.000, M5 70.000, M6 100.000, M7 300.000.

### Aktueller Stand je Klasse
1. Menü `Dungeoneering` mit Fortschritt ❓
2. `/dgp class healer 43.7`
3. Ganze Level aus anderen Menüs oder der Tab-Liste: untere Grenze, Anzeige mit `~`

Danach nach jedem Run die XP aus dem Chat addieren. Genaue Menüwerte überschreiben immer, ungenaue nur bei Widerspruch.

### Anzeige `H 320`
Buchstabe = Klasse mit den meisten nötigen Runs, bei Gleichstand die zuletzt gespielte. Zahl = N. Alle auf 50: `done`. Keine Level bekannt: `open Dungeoneering`.

## 13. Events

| Event | Wirkung | Erkennung |
|---|---|---|
| **Derpy** (`MOAR SKILLZ!!!`) | +50 % Klassen-XP | Wahl-API |
| **Century-Event** | +50 % Dungeon- und Klassen-XP, zuletzt 1.–8. Juli 2026 | Messung |
| **Calvin** (Rückkehrer nach 90 Tagen) | +5–25 % für 7 Tage | Messung |
| **Paul** | **keine XP.** Truhen −20 % (`Marauder`), +10 Score (`EZPZ`) | Wahl-API, Marke `Paul` |

- **Wahl-API:** Faktor aus dem Perk-Namen oder aus einer Beschreibung, die Dungeon, Catacombs oder Class **und** XP mit Prozent nennt. Der Minister-Perk zählt mit.
- **Messung:** zwei Runs in Folge mindestens 4 % über normal = unbekannter Bonus, gilt für alle Klassen und Floors. Der erste normale Run beendet ihn. Länger als 8 Tage: dauerhafte Verbesserung, wird Normalwert.
- **Amtszeit:** SkyBlock-Jahr = 124 h ab 1560275700 s, Wechsel 88 Tage à 20 min nach Jahresbeginn. **Paul ist bis 26.12.2026, 20:15 MEZ im Amt**, danach lässt sich der Wechsel live prüfen.
- **Anzeige:** RTCA mit dem aktuellen Bonus, als würde er bleiben, dahinter `(+50%)`. Hover: `Without event 314 runs` und Restzeit.

## 14. Anzeige

```
▼ Dungeons  Paul                M7
──────────────────────────────────
Time              5h 10m (48m DT)
Run Time         AVG 4:41 PB 3:58
Runs                 56 (12.8/h)
S+                    86% (48/56)
Profit          520M (119.1M/h)
RTCA                       H 320
```
- Design „Obsidian“ aus BlazeUtils: kein Kasten, Textschatten, Haarlinie, Label links, Wert rechtsbündig.
- Farben: Label `#B4B4BC`, Wert `#F4F4F5`, Zusätze `#7C7C86`, gut `#4ADE80`, schlecht `#F87171`, Warnung `#FBBF24`, Gold (PB, Paul) `#FACC15`, Akzent `#FF6A1A`, Haarlinie Weiß 14 %.
- `<` vor der PB = Obergrenze, `?` am Profit = Drop ohne Preis, `~` vor RTCA = Schätzung.
- Marke neben dem Titel: `57/60 chests` ab 55 ungeöffneten Runs, sonst `XP +50%`, sonst `Paul`.
- Knöpfe nur im Inventar: Stop/Resume, Reset (zweimal klicken, nur Session), Total/Session, Stats.
- Bekannt: Bei 854 px Fensterbreite und GUI-Größe 2 überlappt das Panel mit dem Inventar, ab 1280 px nicht.

**Statistik-Fenster**
- Höchstens 600 × 332, zentriert. Passt es nicht, die nächstkleinere **ganze** Vergrößerung nehmen, damit die Schrift scharf bleibt.
- Fünf Karten, darunter zwei Spalten mit eigenem Scrollen. Karten mit `…` zeigen beim Drüberfahren eine Aufschlüsselung.
- Filter: Floor; This session, Today, 7 days, 30 days, All time. Linksklick weiter, Rechtsklick zurück.
- Diagramm: Abstand zum Median, oben langsamer (grau), unten schneller (grün), Bestzeit golden.
- Alte Session löschen: zweimal klicken. Das Gesamt bleibt.

## 15. Befehle, Einstellungen, Dateien

`/dungeonprofit` oder `/dgp`:
| Befehl | Wirkung |
|---|---|
| (ohne) | Einstellungen |
| `stats` | Statistik-Fenster; mit `loot`, `runs`, `sessions`, `rare` oder `players` dahinter gleich der passende Reiter |
| `class <klasse> <level>` | Klassenlevel setzen, z. B. `class healer 43.7` |
| `pb <floor> <m:ss>` | Bestzeit setzen, z. B. `pb M7 3:58` |
| `reset session`, `reset total` | zurücksetzen |
| `price <Item>` | ID und Preis eines Items |
| `sim`, `sim derpy`, `sim stop` | fünf Minuten Beispieldaten, werden nicht gespeichert |
| `dump` | Datei zur Fehlersuche |

Tasten `key.dungeonprofit.menu` und `key.dungeonprofit.stats`, beide ohne Belegung.

`config.json` mit Standardwerten: `enabled` true · `hiddenRows` [] · `sellOffer` false · `bazaarTaxPercent` 1 · `perHourWithDowntime` false · `downtimeCapMinutes` 10 · `newSessionMinutes` 60 · `onlyInDungeons` true · `hideDuringRun` true · `chestProfit` true · `rtcaFloor` "M7" (leer = zuletzt geschaffter) · `showTotal` false · `collapsed` false · `hudX` 6, `hudY` 60, `hudScale` 1 · `patterns` {} · `profile` "".

Dateien in `config/dungeonprofit/`:
| Datei | Inhalt |
|---|---|
| `session.json`, `total.json` | Kassenbücher; gespeichert 5 s nach Run oder Truhe, sonst jede Minute und beim Beenden |
| `sessions/<Beginn>.json` | abgeschlossene Sessions |
| `records.json`, `classes.json`, `xprates.json` | Bestzeiten, Klassen-XP, XP pro Run; ab dem ersten erkannten Profil in `profiles/<Name>/` |
| `prices.json` | letzter Preisstand |
| `dumps/` | Dumps |

## 16. Andere Mods zum Nachlesen (nicht kopieren)

| Thema | Wo |
|---|---|
| Kauf-Chatblock, Reroll | Devonian `features/dungeons/LootLogger.kt`, `api/dungeon/CroesusListener.kt` |
| Endblock | Odin `features/impl/boss/ExtraStats.kt` |
| Start, Floor, Klassen | SkyHanni `features/dungeon/DungeonApi.kt`; SkyblockAPI `api/area/dungeon/DungeonAPI.kt` |
| Croesus-Übersicht | SkyHanni `features/dungeon/CroesusChestTracker.kt` |
| Truhenwert | Skyblocker `skyblock/ChestValue.java`; NoammAddons `features/impl/dungeon/ChestProfit.kt` |
| Klassen-Menüs | Skyblocker `skyblock/item/slottext/adders/CatacombsLevelAdder.java` |
| Skills-Menü-Fortschritt | SkyHanni `data/SkillExperience.kt` |
| RTCA | `BLACKUM/rtca-bot-hypixel` `services/simulation_logic.py`; FishMod `pv/dungeons/ClassXpCalculator.kt` |

Gelesene Stände: SkyHanni `5c3cc8e`, NoammAddons `6961355` und SkyblockAPI `b56a178` (22.12.), Skyblocker `a82a6ab` und Devonian `59b374d` (21.12.), FishMod `c34ca52` (18.12.), Odin `925f086` (15.12.), DragsimUtils `3d4e94b` (12.11.), rtca-bot `a4fc173` (10.10.2026).

Lizenzen: SkyHanni LGPL-2.1, Skyblocker LGPL-3.0, NoammAddons und Devonian GPL-3.0, Odin BSD-3, FishMod CC0 (Klassen-XP-Teil MPL-2.0), rtca-bot MIT.

AH-Gebühren: hypixelskyblock.minecraft.wiki/w/Auction_House, skykings.net/tools/tax-calculator, outcrocalculator.com/wiki/auction-house-fees.
