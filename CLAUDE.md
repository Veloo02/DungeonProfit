# DungeonProfit – Anweisungen für Claude Code

Clientseitiger Fabric-Mod für **Hypixel SkyBlock**: **ein** kompaktes HUD für Dungeons (F1–M7): Zeit + Downtime, Run-Zeiten, Runs/h, S+-Quote, Profit, RTCA (Runs bis Class Average 50) samt Event-Erkennung, eine Meldung kurz vor S+, dazu **ein** Statistik-Fenster (Loot, Runs, Sessions, Drops, Players); der Reiter Drops ist die Drop-Wand.
Eigenes Repo, Mod-ID `dungeonprofit`, Paket `dev.dungeonprofit`. `Veloo02/GardenProfit` und `Veloo02/BlazeUtils` sind Vorlagen: **nur lesen**, dort nie etwas ändern oder pushen.

## Stand 0.7.1 (31.12.2026) – ZUERST LESEN
- **Der Code läuft auf Minecraft 26.2 und 26.3 mit derselben Jar.** Gegen beide gebaut: Klassen bytegleich. 317 JUnit-Tests grün.
- **In beiden Versionen im echten Client durchgespielt** (`tools/e2e`): nachgebaute Sidebar, Endblock (zweimal), Klassen-Menü, Truhe, Kismet, Kauf, Jackpot, Hover, HUD-Editor, dazu Croesus, Truhe mit Key, gelöschtes Item, ganzer M7-Run mit Splits, Statistik-Fenster, abgebrochener und gescheiterter Run, Serverwechsel, Tab-Liste mit Profilwechsel, kaputte Speicherdateien, Healer-Alarm (Ambossschläge gezählt), Truhen-Fenster ziehen, Downtime im Hub, XP-Events und Klassenwechsel, Drop-Wand mit Run-Nummern aus dem `Catacombs Profile`, Panel nach den Drachen ohne Ortszeile, Truhen, die bei Croesus erst später geöffnet werden, und die Score-Meldung mit nachgestellter Karte. Ganzer Ablauf zuletzt mit 0.7.1 in 26.2 und 26.3, dazu ein Update mit Daten wie beim Nutzer. Preise aus der nachgebauten API (`tools/e2e/api.py`).
- Live geprüft (24.12.2026, 0.4.0): Bazaar-, Items-, BIN- und Wahl-API. Paul erkannt, Amtszeit bis 26.12.2026 20:15 MEZ; danach meldet die API Aatrox, wie gerechnet.
- **Der Nutzer spielt die Mod seit Dezember 2026 auf Hypixel.** Seine Bilder bestätigen Run-Erkennung, Zeiten, S+, gespielte Klasse und Truhen (auf den Coin gleich mit Skyblocker). Was ihm falsch vorkam, ist bis 0.6.2 behoben oder erklärt (`FEATURES.md`, `docs/RTCA.md`). Ein Dump fehlt weiter; was unbelegt ist, trägt ❓ in `docs/SIGNALE.md`.
- **Drop-Wand:** Aussehen vom Nutzer am 30.12.2026 aus 20 Entwürfen gewählt, was er wo haben will steht in `ABLAUFPLAN.md`. Seine Rückmeldung zur fertigen Wand vom selben Tag: „sonst gut“, sie soll nur nicht schätzen und kein `estimated` zeigen (0.6.1).
- **RTCA:** Der Nutzer hat am 30.12.2026 aufgeschrieben, wie es rechnen soll, mit einem echten Endblock (`docs/RTCA.md`). Seine Testfälle stehen in `RtcaTest`. Hypixel **addiert** ein Event zu den Boni, nie wieder herausteilen. Team Bonus = 25 % der eigenen XP.
- **Score-Meldung:** sein Wunsch vom 30.12.2026: ab 285, wenn ein Puzzle fehlt, ab 290, wenn Trap oder Gelb fehlt, ab 295, wenn nur noch Secrets fehlen. Die Zahl in der Sidebar taugt dafür nicht, gerechnet wird aus Tab-Liste, Karte und den Ansagen im Party-Chat (`docs/SCORE.md`). Zu 0.7.0 schrieb er am 31.12.: „Der 295 reminder kommt immer erst bei 300“. Von 295 bis 300 sind es oft nur 4 s, hier also keine Wartezeiten einbauen. Rückmeldung zu 0.7.1 fehlt.
- Bis ein Dump kommt: Ein öffentliches Chat-Log vom November 2024 (F3, F4, F7) lief durch den echten `Tracker`, alle 28 Runs und 37 Truhen stimmen. Echte Zeilen daraus stehen in `RealLinesTest`.
- Nicht neu anfangen: auf diesem Stand weiterbauen. Reihenfolge in `ABLAUFPLAN.md`.

| Datei | Inhalt |
|---|---|
| `UEBERGABE.md` | alles in einer Datei (Stand 23.12.2026): Wünsche im Wortlaut, Entscheidungen, Regeln, frühere Fehler, Technik |
| `ABLAUFPLAN.md` | Phasen, Fertig-Kriterien, offene Fragen |
| `FEATURES.md` | Was es gibt, was fehlt |
| `docs/SIGNALE.md` | Chat-/Menütexte, Quelle, Status, Dump-Plan |
| `docs/DATENMODELL.md` | Regeln für Zeit, Runs, Profit |
| `docs/RTCA.md` | Formel + XP-Messung |
| `docs/SCORE.md` | Score-Meldung: Regeln, Formel, Karte in Slot 9 |
| `docs/EVENTS.md` | Tagesbonus, Paul, Derpy, Century, Calvin |
| `docs/PREISE.md` | Preisquellen, ID-Fallen |
| `docs/ENTWICKELN.md` | Bauen, Dev-Client ohne Bildschirm, Code-Karte |
| `reference/rtca_reference.py` | zweite, unabhängige RTCA-Rechnung |

## Wichtigste Regel: klein bleiben
Ein HUD, eine Einstellungsseite, ein Statistik-Fenster, wenige Befehle. Keine Solver, keine eigene Karte, keine Webhooks. Einziger Ton ist der Amboss im Healer-Alarm (Wunsch des Nutzers, Dezember 2026). Neue Ideen erst den Nutzer fragen.

Das Statistik-Fenster hat der Nutzer am 22.12. mit drei Bildern einer anderen Mod bestellt (Reiter Loot, Runs, Sessions, Rare, Players; zu sehen waren nur die ersten drei, der Inhalt von „Players“ ist unsere Auslegung → Rückmeldung abwarten). „Rare“ ist seit 0.5.0 die Drop-Wand, sein Wunsch vom 26.12. nach seiner früheren „RNG Wall“. Seit 0.6.0 ohne Minecraft-Schilder: links groß der neueste Drop, oben Kästchen zum Filtern, darunter die Liste. Sie darf bunter sein als der Rest. Die Mod auf den Bildern ist unbekannt, vielleicht System22 („All rights reserved“): nur die Idee, **nichts von Code oder Aussehen übernehmen**. Unser Fenster hat eigenes Aussehen („Obsidian“).

## Nutzer
- Azubi Fachinformatiker Systemintegration. **Deutsch**, kurz, praktisch. Liefert Dumps. Spielt M7, oft als Healer, und vergleicht mit SkyHanni, Skyblocker und NoammAddons: Weichen Zahlen ab, den Grund nachrechnen und nennen.
- Nach jedem Update: Version in `gradle.properties` erhöhen, Jar als `download/dungeonprofit-<version>.jar` (alte entfernen), pushen, Download-Link nennen.
- Texte im Spiel **Englisch**, Code Englisch, Kommentare/Doku Deutsch.
- Design: **wie der Blaze-Tracker** (BlazeUtils, „Obsidian“ minimal): kein Kasten, Textschatten, Haarlinie, Label links, Wert rechtsbündig, Knöpfe nur im Inventar.

## Technik
Minecraft **26.2 und 26.3** (eine Jar, siehe `docs/ENTWICKELN.md`) · **Java 25** · Fabric Loader 0.20.1 · Loom 1.19 · Fabric API 0.161.2+26.2 / 0.170.0+26.3 · nur Fabric API + JUnit 5. Logik in `core/` ohne Minecraft-Import. Keine Mixins nötig, bitte so lassen.

## Hypixel-Regeln (hart)
1. Nie klicken, tippen, Befehle senden oder Menüs bedienen. Auch nicht `/showextrastats` (Odin und Devonian tun das, wir nicht).
2. Keine Pakete senden, ändern, verzögern.
3. Nichts Unsichtbares anzeigen, keinen Chat ausblenden.
4. Erlaubt: Chat, Sidebar, Tab-Liste, offene Menüs und die Karte in Slot 9 lesen und zusammenrechnen. Unentdeckte Räume nicht in der Welt suchen (NoammAddons tut das, wir nicht).

## Lizenzen der Vorbilder
SkyHanni (LGPL-2.1), Skyblocker (LGPL-3.0), NoammAddons und Devonian (GPL-3.0), Odin (BSD-3), FishMod (CC0, Klassen-XP-Teil MPL-2.0), rtca-bot-hypixel (MIT). Spieltexte und Verhalten nachbauen, **keinen Code kopieren**. Der Code hier ist eigener bzw. aus GardenProfit.
