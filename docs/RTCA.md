# RTCA – Runs till Class Average 50

Ziel: **alle fünf** Klassen auf 50. Level über 50 gleichen niedrigere Klassen nicht aus. ✅ (Bot und FishMod rechnen genauso)

## Grundlagen
- 0 → 50 braucht **569.809.640 XP** je Klasse (Tabelle in `reference/rtca_reference.py`, stimmt mit NEU-REPO überein). ✅
- Pro Run bekommt die gespielte Klasse volle XP. Jede andere Klasse, die **ein Mitspieler** spielt, gibt dir **25 %** davon (`Team Bonus`). Beleg: 671.543 Berserk → 4 × 167.885,8. ✅
- Fehlt eine Klasse in der Party, gibt es für sie nichts. Doppelte Klassen bringen keinen zweiten Bonus. ✅ (Forum)

## XP pro Run: messen statt schätzen
Andere Rechner schätzen aus Basis-XP × Boni (Hecatomb, Scarf-Accessory, Essence-Perks, Catacombs-Graduate-Attribut, Mayor). **Der Endblock nennt die echten Zahlen für jede Klasse**, also nehmen wir die (`XpRates`):
- Je Floor und Klasse getrennt „selbst gespielt“ und „Team Bonus“, je bis zu 40 Runs; Normalwert = Mittel der letzten 10 ohne Event. Sobald es einen S+-Run gibt, zählen nur S+-Runs.
- Fehlt eine der beiden Arten: aus der anderen mit 25 % umgerechnet. Fehlt die Klasse ganz: Mittel der übrigen.
- Floor noch nie gespielt → Tabellenwert mit `~`: F1 110, F2 220, F3 560, F4 1.420, F5 2.400, F6 4.880, F7 28.000, M1 15.000, M2 20.000, M3 35.000, M4 55.000, M5 70.000, M6 100.000, M7 300.000 (FishMod = Bot; Wiki nennt F7 30k). Dazu kommen die eigenen Boni, abgelesen am schwersten schon gemessenen Floor (begrenzt auf 0,8–2,5).
- Events: `docs/EVENTS.md`.

Ob dein eigener Essence-Perk auch auf den Team Bonus wirkt, ist egal, sobald beide Arten einer Klasse gemessen sind.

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
N per Verdoppeln + Binärsuche. `x[c]` sind die nötigen Runs je Klasse für den Hover.
Gegenprobe mit 300 Zufallsfällen: nie schlechter als die Schritt-für-Schritt-Simulation von FishMod und Bot, höchstens 1 Run besser.

## Anzeige `RTCA: H 320`
- Buchstabe = Klasse mit den meisten nötigen Runs `x[c]` (A, B, H, M, T); bei Gleichstand die zuletzt gespielte, sonst alphabetisch.
- Zahl = N. Annahme: Party mit allen fünf Klassen.
- Alle fertig: `RTCA: done`. 
- Hover: Class Average, Level + Runs je Klasse, XP pro Run, Stunden bei deinem Runs/h.
