# Entwickeln

## Bauen (Cloud-Container ohne Java 25)
```
mkdir -p ~/jdk && cd ~/jdk
curl -sSL -o j.tgz "https://api.adoptium.net/v3/binary/latest/25/ga/linux/x64/jdk/hotspot/normal/eclipse" && tar xzf j.tgz
export JAVA_HOME=$(ls -d ~/jdk/jdk-25*) PATH=$(ls -d ~/jdk/jdk-25*)/bin:$PATH
./gradlew build        # Jar: build/libs/
```

## Eine Jar für 26.2 und 26.3
```
./gradlew build                                                                  # 26.3
./gradlew build -Pminecraft_version=26.2 -Pfabric_api_version=0.161.2+26.2       # 26.2
```
Beide Builds ergeben dieselben Klassen, ausgeliefert wird die 26.3-Jar (`"minecraft": ">=26.2 <26.4"`). Damit das so bleibt:
- **Nie `InputConstants.KEY_*`, `MOUSE_BUTTON_*` oder Zahlen für Tasten benutzen, nur `mc/Keys`.** 26.3 nutzt SDL: Pfeil links 263 → 80, Rechtsklick 1 → 3, `Type.KEYSYM` → `KEYBOARD`. Konstanten werden beim Kompilieren fest eingebaut und fallen nicht als Fehler auf.
- Nach jeder Änderung `tools/beide.sh`: baut und testet gegen beide, vergleicht die Klassen (nur `MANIFEST.MF` darf abweichen) und legt die Jar nach `download/`.

## Nachgebautes Hypixel
```
python3 tools/e2e/gen.py                  # Datapack erzeugen
tools/e2e/drive.sh 26.3 0.170.0+26.3      # Client starten (Pakete siehe unten)
tools/e2e/play.sh 26.3                    # Welt anlegen und Ablauf spielen, Bilder in /tmp/e-26.3
```
Ohne Zugang zu `api.hypixel.net` vorher `eval "$(python3 tools/e2e/api.py)"`: nachgebaute Preis- und Wahl-API, nur für Java sichtbar. Danach prüft `python3 tools/e2e/api.py check run/config/dungeonprofit/session.json` jeden gebuchten Drop, Key und jedes Kismet gegen ihre Preise.
Mit diesen Variablen kann Gradle nichts nachladen (eigener Zertifikatsspeicher). Liegt der letzte Build über 24 h zurück, will Gradle Loom und die Asset-Liste neu prüfen und bricht ab. Dann einmal je Version **ohne** die Variablen: `./gradlew downloadAssets configureLaunch compileJava …`, danach `./gradlew runClient --dry-run …`, beide mit `-Pminecraft_version` und `-Pfabric_api_version`.
Klickpunkte gelten für 1280×720 bei GUI-Größe 2. `JAVA_HOME` muss auf Java 25 zeigen. Alles nacheinander, etwa 25 Minuten je Version: `tools/e2e/alle.sh "26.3 0.170.0+26.3" "26.2 0.161.2+26.2"`. Steht nach einem Schritt „Fehler: Client weg“, zählt er nicht.
Steht das Bild still und zählt der Alarm 0 Schläge: Der Software-Grafiktreiber (Mesa llvmpipe) kann sich selbst blockieren (einmal gesehen, 30.12.2026). `jstack` zeigt den Render-Thread dann in `glDrawElements…`, ohne eine Zeile von uns. Client beenden, Schritt wiederholen.

Danach `tools/e2e/play2.sh 26.3` im selben Client: Croesus, Key, WOMP WOMP, Abbruch, gescheiterter Run. Erwartet: M7 1 Run + 1 failed, M5 1 failed, 2 Truhen, 1 Key, 1 Kismet, Floor bleibt M7.
`tools/e2e/play3.sh 26.3` (nach `play.sh`): Tab-Liste mit Profilwechsel über die Test-Mod aus `tools/e2e/mod` (`/tabline <Text>`).
`tools/e2e/play4.sh 26.3` (nach `play.sh`): Sichtbarkeit des Panels vor, in und nach dem Run und im Hub. Bei den Drachen (`t:dragons`) fehlt die Ortszeile in der Sidebar wie auf Hypixel, das Panel muss danach trotzdem kommen. Gilt nur mit `Show panel: After runs + hub`; `play14.sh` stellt es um, das Skript warnt dann.
`tools/e2e/play5.sh 26.3` (nach `play.sh`): eine andere Mod blendet alle Chatzeilen aus (`/hidechat`), Run und Truhe müssen trotzdem zählen. So arbeiten Odins „Extra Stats“ und Devonians „Chest Rewards“: `ALLOW_GAME`, Standard-Phase. `ChatHook` liest in einer früheren Phase, das nicht ändern.
`tools/e2e/play6.sh 26.3` (nach `play.sh`): Gewinn je Truhe neben Croesus- und Truhen-Menü, andere Menüs bleiben leer, Marke „57/60 chests“.
`tools/e2e/play7.sh 26.3` (nach `play.sh`): ganzer M7-Run mit allen Boss-Zeilen (`t:m7`, je Abschnitt 2,5 s), Kismet, Key und seltener Drop aus dem Chat (`t:real`), dann das Statistik-Fenster mit echten und mit Beispieldaten. Gibt die Einträge aus `session.json` aus.
`tools/e2e/play8.sh 26.3` (nach `play7.sh`): Session zurücksetzen, die Datei in `sessions/` prüfen, alte Session anklicken. Der letzte Schritt löscht sie wieder.
`tools/e2e/restart.sh 26.3 0.170.0+26.3 [GUI-Größe]`: Client mit derselben Welt und denselben Daten neu starten, z. B. um gespeicherte Sessions oder GUI-Größe 3 zu prüfen.
`tools/e2e/play9.sh 26.3 0.170.0+26.3` (nach `play.sh`): kaputte Session-Dateien. Erwartet: 0 Fehler, „Spiel läuft noch“.
`tools/e2e/play10.sh 26.3 0.170.0+26.3` (nach `play.sh`): Spiel mitten im Run schließen, neu starten, Run beenden. Erwartet: ein Run mehr, auch nach dem zweiten Endblock.
`tools/e2e/play11.sh 26.3 0.170.0+26.3` (nach `play.sh`): Statistik-Fenster über Taste, Einstellungen und Inventar-Knopf öffnen.
`tools/e2e/play12.sh 26.3` (nach `play.sh`): Healer-Alarm. Sidebar mit Mitspielern (`t:mates`, `t:hp_low0` …), Tab-Liste einer Party (`/tabparty Healer Ready`), gezählt werden die Ambossschläge im Log (`TON block.anvil.land`). Erwartet: ohne bereite Ult 0, sonst 5 je Meldung.
`tools/e2e/play13.sh 26.3` (nach `play.sh`): Klick auf unsere Flächen mit einem Item am Mauszeiger (erwartet: `ITEM NOCH DA`; bis 0.3.7 flog es weg), Truhen-Fenster ziehen, vergrößern, zurücksetzen.
`tools/e2e/play14.sh 26.3` (nach `play.sh`): Downtime im Hub vor dem ersten Run, `Show panel` im laufenden Run, XP-Events aus dem Chat (Holidays, dann Anniversary), fertige Klasse gespielt (erwartet: `RTCA  M done → …`). Schreibt am Ende die RTCA-Zeile und ihren Hover aus dem Dump hin. `t:end_user` ist der echte Endblock des Nutzers vom 30.12.2026.
`tools/e2e/play15.sh 26.3` (nach `play.sh`): Drop-Wand. `Catacombs Profile` (`t:profile`), zwei Runs, Doppelklick auf den vorletzten in der Croesus-Übersicht (`t:overview`), Truhe kaufen. Erwartet: Nummern 1338 und 1339, „Truhe gehört zum vorletzten Run: True“. Dann zeigt das `Catacombs Profile` zwei Runs mehr (`t:profile2`, dort `Floor 7` statt `Floor VII`): Im Chat steht `(+2)`, das Skript zeigt `(1341, 2)`, und der neueste Drop rückt auf 1,340. Danach ein Run auf einem zweiten Profil: `Zwei Profile: [('Mango', 1339), ('Zucchini', 50)]`. Zuletzt eine Truhe aus einem M7 von gestern, den die Mod nicht sah: `Run ohne Mod, spätestens vor Stunden (erwartet 23.9): 23.9`, der Drop steht ganz unten mit `run unknown` und `–` statt Nummer.
`tools/e2e/play16.sh 26.3` (nach `play.sh`): Score-Meldung in sieben Runs. `/dungeon <Cleared> <Zahl> <Räume> <Secrets> <Crypts> <fertige Räume> <Puzzles>` stellt Sidebar, Tab-Liste und Karte nach, die Karte kommt wie auf Hypixel als Paket. Mehrere Zustände mit ` ; ` dazwischen kommen im Abstand von einer Sekunde. `/dungeonmap` legt die Karte in Slot 9 oder nimmt sie weg. Hinter jeder Zeile steht, was erwartet wird und wie lange es dauerte, z. B. `mimic: 295 Only secrets left nach 172 ms (erwartet: 295 Only secrets left)`. Rund 1.500 ms sind richtig, wo der Mimic nur in der Sidebar steht.
`tools/e2e/perf.sh 26.3 0.170.0+26.3` (nach `play.sh`): Zeit und neuer Speicher je Bild und je Tick, für Panel, Menüs und jeden Reiter im Statistik-Fenster. Misst über `/perf` in der Test-Mod. Für viele Runs vorher eine große Session-Datei nach `run/config/dungeonprofit/sessions/` legen.
`drive.sh` verschiebt ein vorhandenes `run/` nach `run-old-*` und baut die Test-Mod neu. `restart.sh` nimmt die vorhandene: Nach einer Änderung unter `tools/e2e/mod` also mit `drive.sh` anfangen.

## Dump von Hypixel prüfen
```
python3 tools/dump_check.py dump-….txt
```
Treffer je Muster, fast passende Zeilen, Truhenblöcke, Splits aus den Zeitstempeln, Klassenlevel-Menüs.

## Spiel ohne Bildschirm ansehen (geprüft 22.12.2026)
```
apt-get update && apt-get install -y xvfb xdotool imagemagick mesa-vulkan-drivers
export DISPLAY=:7 XDG_RUNTIME_DIR=/tmp/xdg VK_DRIVER_FILES=/usr/share/vulkan/icd.d/lvp_icd.json; mkdir -p -m 700 $XDG_RUNTIME_DIR
Xvfb :7 -screen 0 1280x720x24 &
./gradlew runClient    # OpenGL schlägt fehl, Vulkan übernimmt: normal
import -window root shot.png ; xdotool key t ; xdotool type "/dgp sim derpy" ; xdotool key Return
```
Vorher `run/options.txt` mit `onboardAccessibility:false`, `pauseOnLostFocus:false`, `guiScale:2` anlegen, sonst kommt der Begrüßungsbildschirm. Klickkoordinaten vom Screenshot ablesen.

## Code-Karte
```
core/           reines Java, JUnit
  Tracker       verbindet alles; Eingang onChat/onChestMenu/onFloor/tick, Ausgang rtca()
  Panel         HUD-Zeilen, Titelmarke und Hover als Daten
  run/          RunLines (Muster), RunTracker (Zustände, Uhr), Splits, Stats, Records, Run, Area (Dungeon, Hub oder anderswo), FloorMenu (geschaffte Runs bei Mort), DungeonMap (Karte: Trap, Gelb, Blood)
  chest/        ChestParser (Lore), ChestTracker (Kauf, Kismet, Key, Helm), ChestProfit (Vorschau), Croesus (Eintrag → Run), Valuer
  log/          RunEntry, ChestEntry (Protokoll einer Session), Report (Auswertung für das Fenster), Wall + RngItem (Drop-Wand)
  rtca/         ClassXp, RtcaCalc, XpRates, ClassBook, ClassMenuParser
  event/        Mayor (Perks, Amtszeit), XpNotice (Ansage im Chat)
  HealerAlert   Mitspieler mit rotem Leben, Ult bereit?, Takt des Ambosses
  ScoreAlert    Score aus Tab-Liste, Karte, Party-Chat und Sidebar; Meldung ab 285, 290, 295 (docs/SCORE.md)
  Spot          Platz des Truhen-Fensters
  price/        aus GardenProfit; Feed (Preisantworten im Vorbeigehen lesen)
  text/         Text, Fmt, Patterns (überschreibbare Muster), TabLines
mc/             Keys (26.2/26.3), ChatHook, MenuReader, SidebarReader, TabReader (Anzeigereihenfolge), MapReader (Karte in Slot 9), PriceService, MayorService, DumpWriter, Simulation
hud/            PanelHud, InventoryPanel, ChestPanel, AlertHud (Healer-Alarm und Score-Meldung), OwnMouse, Lines (fertige Zeilen für alle Panels), Theme, Ui
gui/            SettingsScreen, HudEditorScreen, StatsScreen, RngArt (Bilder, Schein und große Schrift der Drop-Wand)
config/         Config, ConfigManager, SessionStore (sessions/)
command/
```
- Alles läuft im Client-Thread; nur Preise und Wahl-API laden im Hintergrund.
- `PanelHud.build` und der Hover rechnen höchstens 4× pro Sekunde, `ChestPanel` bei neuem Inhalt und 1× pro Sekunde. Dabei entstehen fertige `Lines`: Schreibrichtung und Breite eines Textes zu bestimmen kostet mehr als ihn zu zeichnen.
- Reiter Loot: etwa 80 % der Zeit je Bild ist Minecrafts Textausgabe (JFR-Profil 24.12.2026). Im eigenen Code ist dort kaum noch etwas zu holen.
- Eigene Klickflächen in fremden Menüs immer über `hud/OwnMouse`: Wer nur das Drücken abfängt, lässt Minecraft beim Loslassen das Item am Mauszeiger wegwerfen.
- Speichern: `ConfigManager.save` übergibt an `core/SaveQueue` (eigener Thread). Neues Feld in `Stats` oder `ChestEntry` → auch in `copy()` eintragen, sonst fehlt es in der Datei (`SaveTest` prüft das für einfache Felder; neue Listen und Maps dort ergänzen).
- `ChatHook` hört in einer frühen Phase zu, weil Odin und Devonian End- und Truhenblock ausblenden. Nachgelesen am 22.12.2026: NoammAddons und FishMod blenden erst später im Chatfenster aus, SkyHanni und Skyblocker in der Standard-Phase. Keine davon verschluckt eine Zeile, die wir brauchen, schon als Paket.

## Zum Nachlesen (nicht kopieren)
| Thema | Wo |
|---|---|
| Kauf-Chatblock, Reroll | Devonian `features/dungeons/LootLogger.kt`, `api/dungeon/CroesusListener.kt` |
| Endblock | Odin `features/impl/boss/ExtraStats.kt` |
| Start, Floor, Klassen | SkyHanni `features/dungeon/DungeonApi.kt`; SkyblockAPI `api/area/dungeon/DungeonAPI.kt` |
| Croesus-Übersicht | SkyHanni `features/dungeon/CroesusChestTracker.kt` |
| Truhenwert | Skyblocker `skyblock/ChestValue.java`; NoammAddons `features/impl/dungeon/ChestProfit.kt` |
| Klassen-Menüs | Skyblocker `skyblock/item/slottext/adders/CatacombsLevelAdder.java` |
| Dungeon Score, Karte | NoammAddons `utils/dungeons/map/handlers/ScoreTracker.kt`, Skyblocker `skyblock/dungeon/DungeonScore.java`, Odin `utils/skyblock/dungeon/DungeonUtils.kt` |
| RTCA | `BLACKUM/rtca-bot-hypixel` `services/simulation_logic.py`; FishMod `pv/dungeons/ClassXpCalculator.kt` |
| Skills-Menü-Fortschritt | SkyHanni `data/SkillExperience.kt` |
