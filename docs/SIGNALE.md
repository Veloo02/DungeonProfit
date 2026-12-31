# Hypixel-Signale

Alle Texte nach `Text.clean` (Farbcodes weg, Leerzeichen zusammengefasst, getrimmt). ChatHook in der frühen Phase registrieren wie in GardenProfit: Odin & Co. blenden den Endblock aus, wir müssen ihn vorher sehen.

## Run
| ID | Signal | Muster | Status |
|---|---|---|---|
| G1 | Run startet | `[NPC] Mort: Here, I found this map when I first entered the dungeon.` | ✅ SkyHanni, Odin, FishMod |
| G2 | Floor (Sidebar) | `The Catacombs \((E|[FM][1-7])\)`, davor ein Gebietssymbol (`⏣` oder U+E067). Fehlt bei den Drachen in M7 und danach, weil die Sidebar voll ist: Man gilt trotzdem bis zum Weltwechsel als im Dungeon (`core/run/Area`). Im Hub nennt die Warteschlange den Floor schon (`Queued: The Catacombs (M7)`), das zählt nicht | ✅ SkyHanni; Drachen: andere Mods, passt zum Bericht des Nutzers vom 29.12.2026 |
| G3 | Endblock, Floor | `^(Master Mode )?(?:The )?Catacombs - (Entrance|Floor (?:[IV]+|[1-7]))$` | ✅ SkyHanni, Odin; mit arabischer Zahl nur zur Sicherheit (G24) |
| G4 | Score + Rang | `^Team Score: (\d+) \((.{1,2})\)( \(NEW RECORD!\))?$`, Rang `S+`, `S`, `A` … | ✅ Odin |
| G5 | Boss besiegt + offizielle Zeit | `^☠ Defeated (.+) in 0?([\dhms ]+?)\s*(\(NEW RECORD!\))?$`; auf F7 steht `(NEW RECORD!)` allein in der Zeile darunter | ✅ Odin, Skyblocker; eigene Zeile: Chat-Log vom November 2024 |
| G6 | XP | `^\+([\d,.]+) (Catacombs|Archer|Berserk|Healer|Mage|Tank) Experience( \(Team Bonus\))?$` | ✅ Zeilen vom Oktober 2026 (`+42,783.3 Berserk Experience (Team Bonus)`) und Endblock des Nutzers vom 30.12.2026 (M7: `+718,458 Catacombs Experience`, `+513,400 Berserk Experience`, viermal `+128,350 … (Team Bonus)`). In den ersten fünf geschafften Runs des Tages stecken 40 % mehr drin, im Endblock steht keine eigene Zeile dafür (`docs/EVENTS.md`) |
| G7 | Trenner | `> EXTRA STATS <` | ✅, auch beim Nutzer (30.12.2026) |
| G8 | Eigene Klasse, Mitspieler | Tab-Liste `[393] Name (Mage XL)`, evtl. Rang davor; tot: `(DEAD)`, leer: `(EMPTY)` | ✅ SkyHanni |
| G9 | Team-Zahlen | Tab-Liste ` Secrets Found: 45`, ` Crypts: 5`, `Team Deaths: 1`; dazu ` Secrets Found: 87.5%`, das braucht nur die Score-Meldung (G46) | ✅ FishMod, Devonian, NoammAddons, Skyblocker |

Beispiel (Forum, gekürzt):
```
Team Score: 301 (S+)
☠ Defeated Maxor, Storm, Goldor and Necron in 10m 08s
> EXTRA STATS <
+1,021,979.3 Catacombs Experience
+671,543 Berserk Experience
+167,885.8 Archer Experience (Team Bonus)
```
**Fallen**
- Klickt der Spieler (oder Odin) auf EXTRA STATS, kommt ein **zweiter** Block mit Score, Zeit und XP. Pro Run nur einmal zählen: nach dem ersten Abschluss sperren, bis G1 oder ein Weltwechsel kommt.
- Reihenfolge der Zeilen nicht voraussetzen. Die XP-Zeilen können Sekunden nach G5 kommen: der Run wird 1 s nach der letzten XP-Zeile gebucht, ohne XP nach 15 s.
- `(NEW RECORD!)` rutscht bei langen Boss-Namen in eine eigene Zeile: auf F7 belegt, auf M7 ist der Name noch länger. Es zählt nur direkt unter G5, denn Score, Schaden und Gegner haben im selben Block eigene Rekorde.
- Dieselbe Mort-Zeile noch einmal auf demselben Server ist kein neuer Run.
- Kein G5 = Run gescheitert.

## Truhen
| ID | Signal | Muster | Status |
|---|---|---|---|
| G10 | Croesus-Übersicht | Titel `^(?:\(\d+/\d+\) )?Croesus$`; Runs in Slots 10–16, 19–25, 28–34, 37–43 | ✅ SkyHanni |
| G11 | Status je Run | Lore `No chests opened yet!` / `Opened Chest: …` / `No more chests to open!` | ✅ SkyHanni |
| G12 | Run-Menü | Titel `^(?:Master )?Catacombs - Flo.*`; Truhen heißen `Wood`, `Gold`, `Diamond`, `Emerald`, `Obsidian`, `Bedrock` | ✅ SkyHanni, Skyblocker, Odin |
| G13 | Vorschau-Lore | `Contents` → Items bis Leerzeile → Kosten: `1,000,000 Coins` oder `FREE`, evtl. `Dungeon Chest Key`; geöffnet: `Already opened!` | ✅ SkyHanni, Odin |
| G14 | Truhen-Menü | Titel `^(Wood|Gold|Diamond|Emerald|Obsidian|Bedrock)(?: Chest)?$` | ✅ Skyblocker, Odin |
| G15 | Kaufknopf | Slot 31 `Open Reward Chest`, Kosten in der Lore | ✅ Skyblocker, SkyHanni |
| G16 | Reroll | Slot 50 `Reroll Chest`; danach Lore `You already rerolled a chest!` | ✅ Skyblocker, SkyHanni |
| G17 | **Kauf** | `^\s*(WOOD|GOLD|DIAMOND|EMERALD|OBSIDIAN|BEDROCK) CHEST REWARDS$`, danach Items, **genau 4 Leerzeichen eingerückt**; jede nicht eingerückte Zeile beendet den Block. Manchmal nur `CHEST REWARDS` ohne Truhennamen | ✅ Devonian (21.12.2026), echter Block vom 12.10.2026 (unten) |
| G18 | Seltener Drop im Chat | `RARE REWARD! <Name> found a <Item> in their <Typ> Chest!`; im Block selbst steht `RARE REWARD! ` vor dem Item | ✅ SkyHanni; nur Bestätigung, nie extra buchen |
| G19 | Essence im Chat | `<Name> unlocked <Typ> Essence x<N>!` | ✅ SkyHanni; nie extra buchen |
| G20 | **High Class Archfiend Helmet** (seit 1.12.2026) | `WOMP WOMP! You just DELETED a <Item>!` / `JACKPOT! You just DOUBLED a <Item>!` | ✅ Wiki, genauer Wortlaut im Dump prüfen |
| G21 | Kismet benutzt | `You used a Kismet Feather!` | ✅ aktuelle Mods; zählt zusammen mit G16 nur einmal je Run |
| G22 | Key benutzt | `You used a Dungeon Chest Key to open another chest!` | ✅ aktuelle Mods; bucht den Key nur, wenn das Menü ihn nicht nannte |
| G23 | Kauf abgelehnt | `You cannot afford this!`, `You need a Dungeon Chest Key to open another chest!` | ✅; bucht nichts |
| G24 | Eintrag in der Croesus-Übersicht | Name `The Catacombs` / `Master Mode The Catacombs`, Lore `Floor VII` oder `Floor 7`, `Players:` mit Zeilen wie `Anna: Archer (45)`, `Completed: 12 mins ago` (auch `20 hours ago`, `2 days ago`), `Chests expire in 2d 23h!`, `No chests opened yet!` / `Opened Chest: Diamond` / `No more chests to open!`; neueste zuerst, 28 je Seite | ✅ SkyBlockZH-Mitschnitt, Bild des Nutzers vom 29.12.2026 (dort `Floor 7`; ob das Hypixel oder eine andere Mod schreibt ❓); ob auf- oder abgerundet wird ❓. Auf seiner Wand vom 30.12.2026 haben zwei später geöffnete Truhen ihren älteren Run |
| G25 | **Geschaffte Runs je Floor** | Mort (`Catacombs Gate`) → Menü `Catacombs Profile`, Items `The Catacombs - Floor VII` / `Master Mode The Catacombs - Floor VII` (oder `7`), Lore `Necron Kills: 1,234 (Top 0.5%)`, auch ohne Rang. Noch nicht geladen: `Loading stats...`, nie gespielt: `Play this floor once to unlock stats` | ✅ SkyBlockZH-Mitschnitt; dass „Kills“ die geschafften Runs sind, passt zur Zählung des Nutzers (Fifth Star in Run 1,289, 30.12.2026) |

Echter Block (F5, 12.10.2026):
```
  WOOD CHEST REWARDS
    Enchanted Book (Rejuvenate I)
    Enchanted Book (Feather Falling VI)
    Undead Essence x19
    Wither Essence x10

      Click HERE to re-queue into The Catacombs!
```

Item-Zeilen: `Enchanted Book (Legion I)`, `Wither Essence x30` (bei 1 Stück fehlt `x1` in der Vorschau), `Wither Shard x1`, `[Lvl 1] Spirit` (Farbe: lila = Epic, sonst Legendary).

**Kauf:** Auslöser ist nur G17. Inhalt und Kosten kommen aus dem zuletzt offenen Truhen-Menü (Slot 31). Ohne Menü liest `ChestTracker` die Items aus dem Chatblock, dann ohne Kosten. Ansehen allein bucht nichts, `You cannot afford this!` und `Whoa! Slow down there!` ebenso wenig.
**Kismet:** Chatzeile G21 oder Wechsel von `Click to reroll this chest!` zu `You already rerolled a chest!`, je nachdem, was zuerst kommt. Die Croesus-Übersicht setzt das zurück, damit ein früher gerollter Run nicht zählt. ❓ ob nach dem Reroll die Übersicht aufgeht.
**Archfiend Helmet:** löscht/verdoppelt den ganzen Eintrag; bei Stapeln wie Essence ❓.
**Welcher Run?** Der Titel des Run-Menüs nennt nur den Floor; ob man ihm den Master Mode ansieht, ist ❓. Die Mod schaut deshalb zu, welcher Eintrag der Übersicht angeklickt wird (`MenuReader.onClick`, der Klick geht unverändert ans Menü), und sucht den passenden Run im Protokoll (`core/chest/Croesus`). Fehlt er dort, weil er ohne Mod lief, merkt sie sich sein spätestmögliches Ende aus dem Eintrag. Nennt der Titel danach einen anderen Floor, ging ein anderer Run auf (zwei schnelle Klicks): Dann gilt der Titel, der Run ist unbekannt. Ähnliche Titel haben die Verlaufs-Menüs bei Mort (`Master Mode The Catacombs - Flo`, vom Spiel abgeschnitten); sie zählen nicht mehr, sobald danach ein Run endet.

## Splits (`core/run/Splits`)
Ende eines Abschnitts = Anfang des nächsten. Client-Zeit, Lag inklusive. Texte in vier aktuellen Mods gleich.
| Abschnitt | endet mit |
|---|---|
| Blood rush (ab G1) | `The BLOOD DOOR has been opened!` oder erste Zeile von `[BOSS] The Watcher:` |
| Camp | `[BOSS] The Watcher: You have proven yourself. You may pass.` |
| Portal | erste Zeile des Floor-Bosses (Bonzo, Scarf, The Professor, Thorn, Livid, Sadan, Maxor) |
| Boss entry | G1 bis Boss, läuft über die drei davor |
| Maxor | `[BOSS] Storm: Pathetic Maxor, just like expected.` |
| Storm | `[BOSS] Goldor: Who dares trespass into my domain?` |
| Terminals | `The Core entrance is opening!` |
| Goldor | `[BOSS] Necron: You went further than any human before, congratulations.` |
| Necron | F7: Endblock. M7: `[BOSS] Necron: All this, for nothing...` oder erste Zeile von `[BOSS] Wither King:` |
| Dragons (M7) | Endblock |
| Terracottas (F6/M6) | `[BOSS] Sadan: ENOUGH!` |
| Giants | `[BOSS] Sadan: You did it. I understand now, you have earned my respect.` |
| Sadan, sonst der Boss von F1–F5 | Endblock |

Fehlt der bekannte Satz (Hypixel ändert Texte), zählt bei Storm, Goldor und Necron die erste Zeile des Bosses. Ein Abschnitt ohne gesehenen Anfang oder Ende wird weggelassen, nie geschätzt.

## Klassen-XP
| ID | Signal | Status |
|---|---|---|
| G30 | Menü `Dungeoneering`: Klassen in Slots 29–33, Level im Namen (arabisch oder römisch) | ✅ Skyblocker |
| G31 | Fortschritt in der Lore dort. Annahme wie im Skills-Menü: `Progress to Level XLIV: 12.3%`, nächste Zeile `1,234,567/24M` | ❓ **wichtigster Punkt im Dump** |
| G32 | Menüs `Dungeon Classes` (Slots 11–15) und `Ready Up` (29–33): `[Lvl 43] Healer`, nur ganze Level | ✅ Skyblocker, Wiki |
| G33 | Tab-Widget `Dungeons:` im Dungeon Hub: `Healer 26: 81.4%`, vermutlich `Healer 50: MAX` (`TabLines.classProgress`). Damit kennt RTCA das Level der gewählten Klasse ohne geöffnetes Menü | ✅ SkyBlockZH-Mitschnitt; `MAX` ❓ |
| G34 | Klasse gewählt: `You have selected the Healer Dungeon Class!` | ✅ SkyBlockZH-Mitschnitt |

## Event, Party Finder
| ID | Signal | Status |
|---|---|---|
| G35 | `HOLIDAYS! Temporarily earn 30% more skill AND dungeon experience!`, nur beim Betreten von SkyBlock nach `Welcome to Hypixel SkyBlock!`; Name und Prozent wechseln (`docs/EVENTS.md`) | ✅ SkyBlockZH-Mitschnitt vom 26.11.2026 |
| G37 | `7TH ANNIVERSARY! Earn +20% Dungeons and Skill EXP and +10✯ Magic Find!`, an derselben Stelle wie G35 | ❓ Wiki, nächstes Mal vermutlich im Juni 2027 |
| G36 | `Party Finder > …`, z. B. `Your party has been queued in the dungeon finder!` oder `Name joined the dungeon group! (Healer Level 45)`: Lebenszeichen für die Downtime | ✅ mehrere Mods |

## Healer-Alarm (`core/HealerAlert`)
Wunsch des Nutzers: wie der `Low Health Alert` von SkyHanni, der Amboss aber nur bei bereiter Ult. Nachgebaut, kein Code übernommen.
| ID | Signal | Status |
|---|---|---|
| G40 | Mitspieler in der Sidebar: `[M] Name 7,361❤`, tot `[H] Name DEAD`, vor dem Start `[H] Name [Lv48]`. Steht die Zahl in Rot (`§c`), ist das Leben niedrig | ✅ SkyHanni, SkyBlockZH |
| G41 | Eigene Ult in der Tab-Liste, Zeile unter dem eigenen Namen: ` Ultimate: Ready`, vor dem Start `N/A`, sonst die Restzeit (genaue Form ❓, nur `Ready` zählt) | ✅ zwei Mitschnitte |
| G42 | Ult bereit: `Wish is ready to use! Press DROP to activate it!` und `Your Healer ULTIMATE Wish is now available!` | ✅ SkyBlockZH; dieselben Sätze mit `Rapid Fire` im Chat-Log vom November 2024, mit `Wish` ❓ |
| G43 | Ult benutzt: `Used Wish!` | ✅ wie G42, mit `Wish` ❓ |

Meldung bei jeder neuen roten Zahl, 1 s lang, wie bei SkyHanni; der Amboss schlägt fünfmal alle 100 ms und beginnt höchstens einmal pro Sekunde neu. Die Tab-Liste hinkt hinterher, darum gilt 5 s nach einer Chatzeile nur der Chat. Selbst tot = Ult nicht bereit.

## Score-Meldung (`core/ScoreAlert`)
Wunsch des Nutzers vom 30.12.2026, Rechnung und Belege in `docs/SCORE.md`.
| ID | Signal | Status |
|---|---|---|
| G44 | Sidebar `Cleared: 92% (214)`: geschaffte Räume, dahinter der Score. Nur alle 10 s neu und vor dem Boss rund 30 zu klein | ✅ 1.589 Messpunkte aus echten Runs |
| G45 | Tab-Liste ` Completed Rooms: 33`, in Feldern der Karte: ein großer Raum zählt mehrfach, der Eingang nicht, der Boss zählt mit | ✅ wie G44 |
| G46 | Tab-Liste ` Secrets Found: 87.5%` neben der Anzahl aus G9 | ✅ Mitschnitt vom 20.10.2026 |
| G47 | Tab-Liste `Puzzles: (3)`, darunter ` Ice Fill: [✦]`: `✦` offen, `✔` gelöst, `✖` gescheitert, dahinter manchmal der Spieler. Noch nicht entdeckt: ` ???: [✦]` | ✅ Mitschnitt vom 20.10.2026 (`???`, `✦`), übrige Zeichen aus drei Mods |
| G48 | Karte in Hotbar-Slot 9 (`Magical Map`), 128 × 128 Farbwerte: Eingang 30, Trap 62, Gelb 74, Blood 18, Haken weiß 34 oder grün 30 | ✅ NoammAddons, Skyblocker, Odin; Anordnung aus echten Runs |
| G49 | `A Prince falls. +1 Bonus Score`, `A Bat has been slain. +1 Bonus Score`: eigener Bonus, zählt sofort statt erst mit G44. Gefangener Mimic: `CHARM You charmed a Mimic and captured its Shard.` Stirbt er, sagt Hypixel nichts | ✅ drei Mods; ❓ gefangener Mimic nur aus NoammAddons |
| G50 | Party-Chat `Party > [MVP+] Ben: Mimic Killed!`, ebenso `Prince` und `Bat`; statt `Killed` auch `dead` oder `slain`, mit und ohne `!`. Skytils schickt `$skytils-dungeon-score-mimic$`. Im Dump steht nur, dass es angesagt wurde, nicht von wem | ✅ Code von NoammAddons, Odin, Devonian, Skyblocker, SkyHanni und Skytils; ❓ auf Hypixel |

## Dump-Plan für den Nutzer
Die Mod merkt sich die letzten 12 Menüs, du musst also nur **einmal am Ende** `/dgp dump` tippen.
1. SkyBlock-Menü → Skills → **Dungeoneering** öffnen, 2 s offen lassen. Dann steht bei RTCA eine Zahl statt `open Dungeoneering`.
   Danach bei **Mort** das `Catacombs Profile` öffnen. Im Chat steht dann `Run numbers read: M7 1,337, …`. Fehlten der Mod Runs, steht dahinter, wie viele: `M7 1,291 (+2)`.
2. **Zwei Runs** spielen. Nach dem ersten auf `EXTRA STATS` klicken.
3. Bei **Croesus** Übersicht, Run-Menü und Truhe öffnen, eine Truhe **kaufen**.
4. Wenn ohnehin geplant: eine mit Kismet, eine mit Chest Key.
   Kurz `/dgp stats` ansehen: Stimmen Zeit, Score, Splits, Secrets, Tode und der Truheninhalt? Was fehlt oder falsch ist, dazuschreiben.
   Für die Score-Meldung ein zweiter Dump **mitten im Run**, am besten kurz vor S+: Er enthält Tab-Liste, Karte und die eigene Rechnung.
5. `/dgp dump` **im Dungeon Hub** tippen und die Datei aus `config/dungeonprofit/dumps/` schicken. Dazu dein Klassenlevel laut Spiel, zum Vergleichen.

## Muster ohne Update ändern
`config/dungeonprofit/config.json` → `"patterns": {"run.score": "…"}`, wirkt nach Neustart. IDs: `run.start`, `run.header`, `run.score`, `run.defeated`, `run.record`, `run.xp`, `run.cata`, `sidebar.floor`, `sidebar.server`, `chest.title`, `chest.runMenu`, `chest.croesus` (Gruppe 1 = Seite), `croesus.floor`, `croesus.completed`, `croesus.expires`, `croesus.unopened`, `profile.floor`, `profile.kills`, `chest.bought`, `chest.helmet`, `chest.kismet`, `chest.key`, `class.percent`, `class.fraction`, `tab.profile`, `tab.unclaimed`, `tab.class`, `tab.classProgress`, `tab.team`, `tab.state`, `tab.ultimate`, `tab.rooms`, `tab.secrets`, `tab.puzzles`, `tab.puzzle`, `sidebar.cleared`, `sidebar.mate`, `ult.ready`, `ult.used`, `chat.class`, `chat.bonusScore`, `event.bonus`, `event.join`. Gruppenreihenfolge beibehalten; Fehlerhaftes wird ignoriert.
