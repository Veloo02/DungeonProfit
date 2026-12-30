# HUD und Fenster

![Im Spiel](screenshot-hud.png)

Screenshots aus dem Dev-Client mit Simulationsdaten (oben: Derpy-Event und Profit-Hover, unten: RTCA-Hover und Paul).

- Wunsch des Nutzers: Zeilen Time, Run Time, Runs, S+, Profit, RTCA; **Design wie der Blaze-Tracker**.
- Farben aus BlazeUtils `hud/Theme` (`hud/Theme.java`): Label #B4B4BC, Wert #F4F4F5, Zusätze #7C7C86, gut #4ADE80, schlecht #F87171, Gold (PB, Paul) #FACC15, Akzent (RTCA-Klasse) #FF6A1A, Haarlinie Weiß 14 %.
- Zeilen: `Time 50m (5:12 DT)`, `Run Time AVG 4:31 PB 3:55` (PB der Session), `Runs 10 (13.3/h)`, `S+ 90% (9/10)`, `Profit`, `RTCA H 56 (1900)` (gespielte Klasse, ihre Runs, alle Runs), mit fertiger Klasse `RTCA H done → M 670 (1813)`.
- Sichtbar laut `Show panel`: `After runs + hub` (Standard), `Dungeons + hub` (auch im Run) oder `Everywhere`. Bis 0.3.7 waren das zwei Schalter; wer einen davon ausschaltete, sah das Panel im Run trotzdem nicht.
- Titelzeile: `▼ Dungeons`, daneben nur `Paul` oder die Truhen-Warnung `57/60 chests`. XP-Event und Floor standen dort bis 0.5.0; dem Nutzer brachten sie nichts, das Event steht im RTCA-Hover. Klick klappt zu (nur im Inventar).
- Knöpfe Stop/Resume, Reset (zweimal), Total/Session nur im Inventar.
- Im Hover von Run Time, Runs und S+ steht die Bestzeit überhaupt: `All-time PB (M7)  3:41`. Mit `<` davor ist sie nur eine Obergrenze: Hypixel meldete für die schnellste Zeit seit der Installation keinen `(NEW RECORD!)`, die echte Bestzeit ist also schneller (in Dateien bis 0.4.0 fehlt die Meldung auf F7 und M7 immer). `/dgp pb M7 3:58` trägt sie ein, der nächste Rekord setzt sie von selbst.
- `?` hinter dem Profit = ein Drop hat keinen Preis, `est.` hinter RTCA = Schätzung. Sie wird genau, sobald ein Run mit allen Klassen gemessen ist, die noch auf 50 müssen; der Hover sagt, was fehlt (`docs/RTCA.md`).
- Bekannt: Bei kleinem Fenster (854 px, GUI 2) überlappt das Panel im Inventar mit dem Inventarfenster; ab 1280 px nicht.

## Durchlauf in 26.3 mit nachgebauten Hypixel-Texten

![26.3](screenshot-26.3.png)

## Statistik-Fenster
![Loot](screenshot-stats-loot.png)
![Runs](screenshot-stats-runs.png)
![Sessions](screenshot-stats-sessions.png)
![Drops](screenshot-stats-drops.png)
![Players](screenshot-stats-players.png)

Beispieldaten aus `/dgp sim`. Regeln:
- Feste Größe höchstens 600 × 332, zentriert. Passt es bei der GUI-Größe des Spielers nicht, wird die nächstkleinere **ganze** Vergrößerung benutzt, damit die Schrift scharf bleibt.
- Oben Reiter und zwei Filter (Klick weiter, Rechtsklick zurück), darunter fünf Karten, darunter zwei Spalten mit eigenem Mausrad-Scrollen.
- Hover erklärt alles Weitere: Karte mit „…“ → Aufschlüsselung, Drop → Stückpreis und Anteil, Truhe → Inhalt und Kosten, Run → Splits, Balken → Zeit gegen Median.
- Balken hinter den Drops = Anteil am Loot. Diagramm = Abstand zum Median, oben langsamer (grau), unten schneller (grün), Bestzeit golden.
- `gui/StatsScreen` zeichnet nur, gerechnet wird in `core/log/Report` und `core/log/Wall` (einmal pro Sekunde).
- **Drops** (`/dgp drops`): Wunsch des Nutzers vom 26.12.2026, Aussehen von ihm am 30.12.2026 aus 20 Entwürfen gewählt, Regeln in `ABLAUFPLAN.md`. Links eine Karte mit dem neuesten Drop der Auswahl, rechts oben Kästchen zum Filtern, darunter die früheren Drops. Dieser Reiter darf leuchten: Rahmen wie Leuchtröhren in der Farbe des Drops, Shiny golden (`gui/RngArt`). Item-Bilder kommen aus Minecraft, folgen also dem Texturenpaket. Wie viele Kästchen in eine Reihe passen, richtet sich nach dem breitesten Text.
- Rahmen um ein Bild (`g.blit`) immer als Fläche **darunter** zeichnen: Minecraft ordnet nach gerundeten Rechtecken, bei halber Größe lag ein 1 Pixel breiter Strich sonst manchmal unter dem Bild.

## Healer-Alarm
`Name is low` groß im oberen Fünftel, darunter das Leben. Nur als Healer im Dungeon, Schalter `Healer low HP alert`. Regeln: `docs/SIGNALE.md`.

## Meldung kurz vor S+
![290 Score, Trap left](screenshot-score.png)

An derselben Stelle, 3 s lang: `285 Score` (orange), `290 Score` (golden) oder `295 Score` (grün), darunter, was fehlt. Kommt gleichzeitig der Healer-Alarm, steht er oben und die Score-Meldung darunter. Ohne Ton, Schalter `Dungeon score alert`. Regeln: `docs/SCORE.md`.

## Gewinn je Truhe bei Croesus
Direkt im geöffneten Menü verschiebbar: ziehen, Mausrad = Größe, Rechtsklick = wieder automatisch neben dem Menü. Gespeichert wird der Abstand zur Bildschirmmitte (`core/Spot`), so bleibt der Abstand zum Menü auch bei anderer Fenster- oder GUI-Größe.
![Croesus](screenshot-croesus.png)
