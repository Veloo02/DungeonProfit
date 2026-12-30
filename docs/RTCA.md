# RTCA – Runs till Class Average 50

Ziel: **alle fünf** Klassen auf 50. Level über 50 gleichen niedrigere Klassen nicht aus. ✅ (Bot und FishMod rechnen genauso)

## Grundlagen
- 0 → 50 braucht **569.809.640 XP** je Klasse (Tabelle in `reference/rtca_reference.py`, stimmt mit NEU-REPO überein). ✅
- Pro Run bekommt die gespielte Klasse volle XP. Jede andere Klasse, die **ein Mitspieler** spielt, gibt dir **25 %** davon (`Team Bonus`). Beleg: 513.400 Berserk → 4 × 128.350 (Endblock des Nutzers vom 30.12.2026). ✅
- Fehlt eine Klasse in der Party, gibt es für sie nichts. Doppelte Klassen bringen keinen zweiten Bonus. ✅ (Forum)

## So rechnet Hypixel
`XP = Tabellenwert × Score/300 × (1 + Boni + Event) × Tagesbonus` ✅ geprüft an echten Endblöcken: 32 aus einem öffentlichen Chat-Log auf GitHub (November 2024, F3, F4 und F7, stimmt auf vier Stellen), einer aus dem Forum (M7, Derpy) und einer vom Nutzer (M7, Holidays, 30.12.2026).

| Teil | Wert |
|---|---|
| Tabellenwert | F1 110, F2 220, F3 560, F4 1.420, F5 2.400, F6 4.880, F7 28.000, M1 15.000, M2 20.000, M3 35.000, M4 55.000, M5 70.000, M6 100.000, M7 300.000 (FishMod = Bot; Wiki nennt F7 30k) |
| Boni, werden addiert | Hecatomb bis 4 % (2 %, bei S+ doppelt), Scarf-Accessory 2/4/6 %, Shard „Catacombs Graduate“ bis 20 %, Essence-Perk der Klasse 2 % je Stufe bis 10 %. Alles voll sind 40 % |
| Event | wird zu den Boni **addiert**: 30 % in den Holidays, 50 % bei Derpy |
| Tagesbonus | ×1,4 auf alles für die ersten fünf geschafften Runs des Tages (`docs/EVENTS.md`) |

- **In jeder Zeile steckt der Essence-Perk der Klasse, die die XP bekommt**, auch im Team Bonus. Er heißt Toxophilite (Archer), Unbridled Rage (Berserk), Heart of Gold (Healer), Cold Efficiency (Mage) und Diamond in the Rough (Tank).
- Auf F1–F6 geben auch die Secrets Bonus-XP (0,5 % je Prozentpunkt über der Vorgabe), dort schwankt der Wert.

### Das Event zählt zu den Boni
Endblock des Nutzers, M7 in den Holidays, Tagesbonus schon verbraucht:
```
+513,400 Berserk Experience
+128,350 Mage Experience (Team Bonus)
```
Healer, Tank und Archer bekamen dasselbe wie Mage. 513.400 = 300.000 × 302/300 × **1,70**, also Score 302 und 1 + 0,40 (alle Boni voll) + 0,30 (Holidays). Mit „mal 1,3“ gibt es für keinen Score Boni, die genau 513.400 ergeben. Der Block aus dem Forum passt genauso: 300.000 × 301/300 × (1 + 0,0936 + 0,50) × 1,4 = 671.543.

**Bis 0.6.1 teilte die Mod das Event heraus** (1,70 ÷ 1,30) statt es abzuziehen (1,70 − 0,30). Der Normalwert war damit rund 7 % zu klein und RTCA zu groß: beim Nutzer 1937 Runs statt 1813.

Bei den Catacombs-XP wird das Event dagegen malgenommen (718.458 = 300.000 × 302/300 × 1,5 × 1,22 × 1,3). Für RTCA zählen die nicht.

### Team Bonus: ein Viertel
- Endblock des Nutzers: 128.350 ÷ 513.400 = 0,25.
- Endblock aus dem Forum: 167.885,8 ÷ 671.543 = 0,25.
- 32 Endblöcke im Chat-Log, alle als Archer gespielt: 21-mal genau 0,25, elfmal 0,232 bis 0,233. Bei den elf hatte nur Archer den Perk (8 %).

„Ein Fünftel“ liest man auch: Das ist der Anteil an der Summe beider Zeilen, 128.350 von 641.750. Der gemessene Anteil steht im Hover und im Dump: `XP per run (M7)  427k, others 106.8k (25%)`. Andere Werte als 25 % kommen nur von verschieden weiten Perks.

## XP pro Run: messen statt schätzen
Andere Rechner schätzen die Boni. **Der Endblock nennt die echten Zahlen für alle Klassen der Party**, also nehmen wir die (`XpRates`):
- Je Floor bis zu 40 Runs mit allen Klassenzeilen. Normalwert einer Klasse = Mittel der letzten 10 Runs, in denen sie XP bekam. Tagesbonus und Event sind immer herausgerechnet. Sobald es einen S+-Run gibt, zählen nur S+-Runs.
- Die eigene Zeile und der Team Bonus werden getrennt gemessen. Fehlt in diesen 10 Runs das eine, gilt das andere (× 4 oder ÷ 4).
- Ein Run in einem angesagten Event zählt voll mit, wenn ihn Ansage und Boni erklären. So wirkt ein neuer Perk auch in den Holidays gleich. Runs, die nicht dazu passen, zählen für eine Klasse nur, solange es keine besseren gibt.
- Verglichen wird bei gleichem Score. In die Zahl geht der mittlere Score der letzten 10 Runs ein.
- War eine Klasse auf dem Floor noch nie dabei, gilt der Schnitt der anderen.
- Floor noch nie gespielt → Tabellenwert, dazu die eigenen Boni, abgelesen am schwersten schon gemessenen Floor (begrenzt auf 0,8–2,5). Noch gar nichts gespielt → 36 % Boni und Score 305, auf M7 also 414.800.
- Events: `docs/EVENTS.md`.
- Geprüft mit rund 74.000 nachgestellten Runs durch den echten `Tracker` (Boni, Score, Klasse, Floors, fehlende Mitspieler, Tagesbonus, Holidays, Anniversary, Derpy und neue Perk-Stufen gewürfelt): Der Messwert jeder Klasse liegt nie mehr als 0,3 % neben dem wahren Wert. Nach einer neuen Perk-Stufe braucht das Mittel dafür 10 Runs. Kommen Events ohne Ansage dazu (Century, Calvin), liegen 3 von 1.000 Runs weiter daneben.
- **Warum nicht der Median der letzten 20 Runs** (Vorschlag aus der Datei des Nutzers): Er enthält den Tagesbonus. Wer höchstens acht Runs am Tag spielt, hätte im Median immer einen Run mit ×1,4, beim Nutzer also 1295 Runs statt 1813. Ohne Tagesbonus und Event schwanken die Werte kaum, dann genügt das Mittel.

Solange etwas geschätzt ist, steht `est.` hinter der Zahl (bis 0.6.1 ein `~` davor). Der Hover sagt, was es genau macht:

| Hover | Grund |
|---|---|
| `est. until your first M7 run` | Rechen-Floor noch nie gespielt |
| `est. until your party has  Tank` | Tank muss noch auf 50, war auf dem Floor aber nie in der Party |
| `est. until the event is known  rejoin SkyBlock` | Event ohne Ansage, seine Stärke ist geschätzt (nächster Absatz) |
| `est. until you open  Dungeoneering` | Klassen-XP nur als ganze Level bekannt |

**Obergrenze ohne Event (F7 und M1–M7):** Alle Boni voll sind ×1,40. Gibt ein Run mehr als ×1,41, umgerechnet auf Score 300 und ohne Tagesbonus, läuft ein Event, auch wenn es der erste gemessene Run ist. Fehlt ein Vergleichswert, wird seine Stärke geschätzt: was über 1,36 liegt, gerundet auf 10 %. Die Zahl gilt als geschätzt, bis ein Run ohne Event oder in einem angesagten Event da ist.

Beispiel (Nutzer, Dezember 2026, Score 305): normal 427.000 XP, in den Holidays 518.500, in den ersten fünf Runs des Tages dort 725.900. Bis 0.3.7 galt das Mittel aus zehn solchen Runs (rund 620.000) als normal, daher `RTCA 1251`. 0.4.0 hielt den Tagesbonus für einen Teil des Events und zeigte `XP +82%`. Seit 0.4.1 sind es `+30%`, seit 0.5.1 nur noch im Hover der RTCA-Zeile.

### Vergleich mit NoammAddons
NoammAddons bekommt die Zahl von einem eigenen Server, dessen Code nicht offen ist. Zurückgerechnet passt sie genau zu festen 420.000 XP pro eigenem M7-Run und 105.000 Team Bonus: alle Boni voll, Score 300. Der Nutzer hat alles voll, sein Score liegt aber etwas über 300. Bei 305 sind es 427.000 und 106.750: Derselbe Stand ergibt dort 1842 Runs und hier 1813. Der Unterschied ist nur noch der Score. Die Zahl von dort steht im Hover, sobald sie abweicht: `With maxed boosts, score 300 (420k)  1842 runs`.

Rechen-Floor: M7 (Wunsch des Nutzers, einstellbar).

## Aktuelle Klassen-XP
Reihenfolge nach Genauigkeit:
1. Menü `Dungeoneering` mit Fortschritt in der Lore (G30/G31 ❓)
2. `/dungeonprofit class healer 43.7`
3. Ganze Level aus `Dungeon Classes`, `Ready Up` oder Tab-Liste → untere Grenze, Anzeige mit `est.`

Danach nach jedem Run die XP aus dem Chat addieren. Neue genaue Menüwerte überschreiben immer; ungenaue nur, wenn sie dem gespeicherten Level widersprechen. Ohne Daten: `open Dungeoneering`.

Kein API-Key: Hypixels Profil-API verlangt einen. Fremde Proxys (Skyblocker, Odin) gehören den jeweiligen Mods, nicht mitbenutzen.

## Rechnung (exakt, ohne Schleife über alle Runs)
`Rest[c] = max(0, 569809640 − xp[c])`. Gesucht: kleinstes N mit
`Σ x[c] ≤ N`, wobei `x[c] = max(0, aufrunden((Rest[c] − N·off[c]) / (main[c] − off[c])))`.
N per Verdoppeln + Binärsuche. `x[c]` sind die eigenen Runs je Klasse. Durch das Aufrunden bleiben bis zu vier Runs übrig; sie zählen zur Klasse, die am meisten braucht, damit die Summe N ergibt.
Seit 0.6.2 mit ganzen Zahlen in Hundertsteln XP (`long`), also ohne Rundungsfehler. Die Ergebnisse sind dieselben wie vorher.

Gegenproben:
- Alle Testfälle aus der Datei des Nutzers stimmen, als JUnit-Test und in `reference/rtca_reference.py`.
- 300.000 Zufallsfälle gegen seine Formel: dasselbe N und dieselben eigenen Runs. Nur die übrigen Runs nennt er „frei“, hier zählen sie zu einer Klasse.
- 20.000 Zufallsfälle im JUnit-Test: N Runs reichen, einer weniger nicht.
- 300 Zufallsfälle gegen die Schritt-für-Schritt-Simulation von FishMod und Bot: nie schlechter, höchstens 1 Run besser.

## Anzeige `RTCA  H 56 (1900)`
- Buchstabe = **die Klasse, die du spielst** (A, B, H, M, T), dahinter ihre eigenen Runs `x[c]`, in Klammern N, also alle Klassen zusammen. Annahme: Party mit allen fünf Klassen.
- Gespielte Klasse: Tab-Liste (Dungeon und Hub), `You have selected the Healer Dungeon Class!` oder der letzte Endblock. Gespeichert in `classes.json`.
- Immer **ohne** Event und **ohne** Tagesbonus gerechnet. Kein Event dauert 1.900 Runs, die Zahl mit Event steht nur im Hover. Der Tagesbonus hängt davon ab, wie viele Runs du am Tag spielst.
- Eigene Klasse fertig: `H done → M 670 (1813)`. Hinter dem Pfeil steht die Klasse mit den meisten eigenen Runs, zu ihr sollte man wechseln (Wunsch aus der Datei des Nutzers). Alle fertig: `done`.
- Fertig ist auch eine Klasse unter 50, der bis zum Schluss der Team Bonus reicht. Der Hover sagt dann `team bonus only`.
- Hover: Class Average, Level und Runs je Klasse, `Switch to  Mage`, `All classes`, `XP per run (M7)  427k, others 106.8k (25%)` (gespielte Klasse, Team Bonus der anderen, Anteil), was noch geschätzt ist, `With maxed boosts, score 300 (420k)`, `With Holidays +30%`, `Daily bonus +40%  3 runs left`, Stunden bei deinem Runs/h.
- Bis 0.3.7 stand vorn die Klasse mit den meisten fehlenden Runs und dahinter N (`M 1251`). Der Nutzer las das als falsch erkannte Klasse.
