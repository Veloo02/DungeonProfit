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

**Obergrenze ohne Event (nur M7, dort ist der Tabellenwert sicher):** Eigene Boni auf die 300.000 sind Hecatomb 4 %, Scarf-Accessory 6 %, Scarf-Attribut 20 % und der Essence-Perk der Klasse bis 10 %, zusammen höchstens ×1,40. Gibt ein Run mehr als ×1,45, läuft ein Event, auch wenn es der erste gemessene Run ist. Fehlt ein Vergleichswert, wird der Faktor geschätzt: gemessen ÷ 1,36, gerundet auf 10 % (wer auf Class Average 50 spielt, liegt fast immer zwischen ×1,30 und ×1,40). Die Zahl trägt dann ein `~`, bis ein Run ohne Event da ist.
Beispiel (Nutzer, Dezember 2026): 620.000 XP als Healer ÷ 1,36 = Event +50 %, normal 413.333 → `H ~55 (1877)`. NoammAddons zeigte für denselben Spieler 1900. Bis 0.3.7 galten die 620.000 als normal, daher 1251.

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
N per Verdoppeln + Binärsuche. `x[c]` sind die eigenen Runs je Klasse. Durch das Aufrunden bleiben bis zu vier Runs übrig; sie zählen zur Klasse, die am meisten braucht, damit die Summe N ergibt.
Gegenprobe mit 300 Zufallsfällen: nie schlechter als die Schritt-für-Schritt-Simulation von FishMod und Bot, höchstens 1 Run besser.

## Anzeige `RTCA  H 56 (1900)`
- Buchstabe = **die Klasse, die du spielst** (A, B, H, M, T), dahinter ihre eigenen Runs `x[c]`, in Klammern N, also alle Klassen zusammen. Annahme: Party mit allen fünf Klassen.
- Gespielte Klasse: Tab-Liste (Dungeon und Hub), `You have selected the Healer Dungeon Class!` oder der letzte Endblock. Gespeichert in `classes.json`.
- Immer **ohne** Event gerechnet. Kein Event dauert 1.900 Runs, die Zahl mit Event steht nur im Hover.
- Eigene Klasse fertig: `T done (1368)`. Alle fertig: `done`.
- Hover: Class Average, Level und Runs je Klasse, `All classes`, XP pro Run, `With Holidays +50%`, Stunden bei deinem Runs/h.
- Bis 0.3.7 stand vorn die Klasse mit den meisten fehlenden Runs und dahinter N (`M 1251`). Der Nutzer las das als falsch erkannte Klasse.
