# RTCA – Runs till Class Average 50

Ziel: **alle fünf** Klassen auf 50. Level über 50 gleichen niedrigere Klassen nicht aus. ✅ (Bot und FishMod rechnen genauso)

## Grundlagen
- 0 → 50 braucht **569.809.640 XP** je Klasse (Tabelle in `reference/rtca_reference.py`, stimmt mit NEU-REPO überein). ✅
- Pro Run bekommt die gespielte Klasse volle XP. Jede andere Klasse, die **ein Mitspieler** spielt, gibt dir **25 %** davon (`Team Bonus`). Beleg: 671.543 Berserk → 4 × 167.885,8. ✅
- Fehlt eine Klasse in der Party, gibt es für sie nichts. Doppelte Klassen bringen keinen zweiten Bonus. ✅ (Forum)

## So rechnet Hypixel
`XP = Tabellenwert × Score/300 × (1 + Boni) × Tagesbonus × Event` ✅ geprüft an 32 Zeilen aus einem öffentlichen Chat-Log auf GitHub (November 2024, F3, F4 und F7), stimmt auf vier Stellen.

| Teil | Wert |
|---|---|
| Tabellenwert | F1 110, F2 220, F3 560, F4 1.420, F5 2.400, F6 4.880, F7 28.000, M1 15.000, M2 20.000, M3 35.000, M4 55.000, M5 70.000, M6 100.000, M7 300.000 (FishMod = Bot; Wiki nennt F7 30k) |
| Boni, werden addiert | Hecatomb bis 4 % (2 %, bei S+ doppelt), Scarf-Accessory 2/4/6 %, Shard „Catacombs Graduate“ bis 20 %, Essence-Perk der Klasse 2 % je Stufe bis 10 % |
| Tagesbonus | ×1,4 für die ersten fünf geschafften Runs des Tages (`docs/EVENTS.md`) |
| Event | ×1,3 in den Holidays, ×1,5 bei Derpy |

- **Der Essence-Perk zählt nur für die Klasse, die du selbst spielst**, nicht im Team Bonus. Er heißt Toxophilite (Archer), Unbridled Rage (Berserk), Heart of Gold (Healer), Cold Efficiency (Mage) und Diamond in the Rough (Tank).
- Der Team Bonus ist deshalb für alle Klassen gleich: ein Viertel des Werts ohne Perk.
- Auf F1–F6 geben auch die Secrets Bonus-XP (0,5 % je Prozentpunkt über der Vorgabe), dort schwankt der Wert.

## XP pro Run: messen statt schätzen
Andere Rechner schätzen die Boni. **Der Endblock nennt die echten Zahlen**, also nehmen wir die (`XpRates`):
- Ein Wert je Run und Floor (Team Bonus × 4), höchstens 40. Normalwert = Mittel der letzten 10 ohne Event, der Tagesbonus ist immer herausgerechnet. Sobald es einen S+-Run gibt, zählen nur S+-Runs.
- Dazu ein Faktor je Klasse für den Essence-Perk: selbst gespielt ÷ (Team Bonus × 4), sobald du die Klasse einmal gespielt hast.
- Muss eine Klasse noch auf 50 und du hast sie nie selbst gespielt, rechnet die Mod ohne Perk. Die Zahl trägt dann ein `~`, der Hover nennt die Klassen: `Not measured yet  Archer, Mage`. Ein Run mit jeder davon genügt.
- Floor noch nie gespielt → Tabellenwert mit `~`, dazu die eigenen Boni, abgelesen am schwersten schon gemessenen Floor (begrenzt auf 0,8–2,5).
- Events: `docs/EVENTS.md`.

**Obergrenze ohne Event (F7 und M1–M7):** Ohne Perk sind es höchstens ×1,30. Gibt ein Run mehr als ×1,36, umgerechnet auf Score 300 und ohne Tagesbonus, läuft ein Event, auch wenn es der erste gemessene Run ist. Fehlt ein Vergleichswert, wird sein Faktor geschätzt: gemessen ÷ 1,28, gerundet auf 10 %. Die Zahl trägt ein `~`, bis ein Run ohne Event oder in einem angesagten Event da ist.

Beispiel (Nutzer, Dezember 2026, Holidays +30 %): normal 399.550 XP, mit Event 519.415, in den ersten fünf Runs des Tages 727.181, also +82 %. Bis 0.3.7 galt das Mittel aus zehn solchen Runs (rund 620.000) als normal, daher `RTCA 1251`. 0.4.0 hielt den Tagesbonus für einen Teil des Events und zeigte `XP +82%`. Seit 0.4.1 sind es `+30%`, seit 0.5.1 nur noch im Hover der RTCA-Zeile.

### Warum NoammAddons weniger Runs zeigt
NoammAddons bekommt die Zahl von einem eigenen Server, dessen Code nicht offen ist. Zurückgerechnet passt sie genau zu festen 420.000 XP pro eigenem M7-Run und 105.000 Team Bonus: alle Boni und Perks voll, Score 300. Beim Nutzer sind es 399.550 und 99.888, sein Berserk-Perk steht auf 0 % (beides aus seinen Bildern gerechnet). Derselbe Stand ergibt dort 1842 Runs und hier 1937. Die Zahl mit vollen Boni steht zum Vergleich im Hover: `With maxed boosts (420k)  1842 runs`.
Mit vollen Essence-Perks für Archer, Berserk und Mage wären es auch bei ihm 1843 Runs.

Rechen-Floor: M7 (Wunsch des Nutzers, einstellbar).

## Aktuelle Klassen-XP
Reihenfolge nach Genauigkeit:
1. Menü `Dungeoneering` mit Fortschritt in der Lore (G30/G31 ❓)
2. `/dungeonprofit class healer 43.7`
3. Ganze Level aus `Dungeon Classes`, `Ready Up` oder Tab-Liste → untere Grenze, Anzeige mit `~`

Danach nach jedem Run die XP aus dem Chat addieren. Neue genaue Menüwerte überschreiben immer; ungenaue nur, wenn sie dem gespeicherten Level widersprechen. Ohne Daten: `open Dungeoneering`.

Kein API-Key: Hypixels Profil-API verlangt einen. Fremde Proxys (Skyblocker, Odin) gehören den jeweiligen Mods, nicht mitbenutzen.

## Rechnung (exakt, ohne Schleife über alle Runs)
`Rest[c] = max(0, 569809640 − xp[c])`. Gesucht: kleinstes N mit
`Σ x[c] ≤ N`, wobei `x[c] = max(0, aufrunden((Rest[c] − N·off[c]) / (main[c] − off[c])))`.
N per Verdoppeln + Binärsuche. `x[c]` sind die eigenen Runs je Klasse. Durch das Aufrunden bleiben bis zu vier Runs übrig; sie zählen zur Klasse, die am meisten braucht, damit die Summe N ergibt.
Gegenprobe mit 300 Zufallsfällen: nie schlechter als die Schritt-für-Schritt-Simulation von FishMod und Bot, höchstens 1 Run besser.

## Anzeige `RTCA  H 56 (1900)`
- Buchstabe = **die Klasse, die du spielst** (A, B, H, M, T), dahinter ihre eigenen Runs `x[c]`, in Klammern N, also alle Klassen zusammen. Annahme: Party mit allen fünf Klassen.
- Gespielte Klasse: Tab-Liste (Dungeon und Hub), `You have selected the Healer Dungeon Class!` oder der letzte Endblock. Gespeichert in `classes.json`.
- Immer **ohne** Event und **ohne** Tagesbonus gerechnet. Kein Event dauert 1.900 Runs, die Zahl mit Event steht nur im Hover. Der Tagesbonus hängt davon ab, wie viele Runs du am Tag spielst.
- Eigene Klasse fertig: `T done (1368)`. Alle fertig: `done`.
- Hover: Class Average, Level und Runs je Klasse, `All classes`, `XP per run (M7)  399.6k, others 99.89k` (gespielte Klasse, Team Bonus), `Not measured yet`, `With maxed boosts (420k)`, `With Holidays +30%`, `Daily bonus +40%  3 runs left`, Stunden bei deinem Runs/h.
- Bis 0.3.7 stand vorn die Klasse mit den meisten fehlenden Runs und dahinter N (`M 1251`). Der Nutzer las das als falsch erkannte Klasse.
