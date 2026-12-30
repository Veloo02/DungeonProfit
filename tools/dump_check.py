#!/usr/bin/env python3
"""dump_check.py <dump.txt>: prüft einen Dump von Hypixel gegen die Muster der Mod (aus dem Java-Code gelesen).

Zeigt je Muster, wie oft es trifft, dazu Zeilen, die fast passen, die Splits aus den Zeitstempeln und die Menüs mit Klassenleveln.
"""
import json
import pathlib
import re
import sys
from datetime import datetime

ROOT = pathlib.Path(__file__).resolve().parent.parent
FORMAT = re.compile(r"§#[0-9A-Fa-f]{6}|§.", re.S)


def clean(s):
    s = re.sub("[\u200b-\u200f\ufeff\u2060]", "", FORMAT.sub("", s))
    return re.sub("[ \t\u00a0\u2007\u202f]+", " ", s).strip()


def patterns():
    out = {}
    for f in (ROOT / "src/main/java").rglob("*.java"):
        for key, rx in re.findall(r'Patterns\.of\("([\w.]+)",\s*"((?:[^"\\]|\\.)*)"\)', f.read_text(encoding="utf-8")):
            out[key] = re.compile(rx.replace('\\"', '"').replace("\\\\", "\\"))
    return out


def sections(text):
    out, name = {}, "Kopf"
    for line in text.split("\n"):
        m = re.match(r"^== (.+) ==$", line)
        if m:
            name = clean(m.group(1))
            out[name] = []
        else:
            out.setdefault(name, []).append(line)
    return out


def chat(lines):
    for line in lines:
        m = re.match(r"^(\d\d:\d\d:\d\d(?:\.\d+)?)  (.*)$", line)
        if m:
            t = datetime.strptime(m.group(1)[:15].ljust(15, "0") if "." in m.group(1) else m.group(1) + ".000000", "%H:%M:%S.%f")
            yield t, m.group(2), clean(m.group(2))


# Wort im Chat → Muster, von denen eines passen sollte
NEAR = {"Experience": ["run.xp", "run.cata"], "Team Score": ["run.score"], "☠ Defeated": ["run.defeated"], "CHEST REWARDS": ["chest.bought"],
        "Kismet Feather": ["chest.kismet"], "Chest Key": ["chest.key"], "WOMP WOMP": ["chest.helmet"], "JACKPOT": ["chest.helmet"], "Mort: Here, I found": ["run.start"], "Wish is": ["ult.ready"], "ULTIMATE": ["ult.ready"], "Used Wish": ["ult.used"],
        "dungeon experience": ["event.bonus"], "Skill EXP": ["event.bonus"], "Dungeon Class!": ["chat.class"]}
# Ende je Abschnitt eines M7-Runs, wie in core/run/Splits
SPLITS = [("Blood rush", "The BLOOD DOOR has been opened!"), ("Camp", "[BOSS] The Watcher: You have proven yourself"), ("Portal", "[BOSS] Maxor:"),
          ("Maxor", "[BOSS] Storm: Pathetic Maxor"), ("Storm", "[BOSS] Goldor: Who dares trespass"), ("Terminals", "The Core entrance is opening"),
          ("Goldor", "[BOSS] Necron: You went further than any human"), ("Necron", "[BOSS] Necron: All this, for nothing"), ("Dragons", "☠ Defeated")]


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    pat, sec = patterns(), sections(pathlib.Path(sys.argv[1]).read_text(encoding="utf-8"))
    log = list(chat(sec.get("Chat", [])))
    sidebar, tab = [clean(x) for x in sec.get("Sidebar", [])], [clean(x) for x in sec.get("Tab list", [])]
    titles = [k[6:] for k in sec if k.startswith("Menu: ")]
    print(sec["Kopf"][0], "–", len(log), "Chatzeilen,", len(titles), "Menüs")
    print("\n## Panel und Hover der RTCA-Zeile", *[x for x in sec.get("Panel", []) if x], sep="\n  ")
    print("\n## Muster")
    for key, rx in sorted(pat.items()):
        where = sidebar if key.startswith("sidebar") else tab if key.startswith("tab") else titles if key in ("chest.title", "chest.runMenu", "chest.croesus") else \
            [clean(x) for k in sec if k.startswith("Menu: ") for x in sec[k]] if key.startswith("class") else [c for _, _, c in log]
        hits = [x for x in where if rx.search(x)]
        print(f"{'✅' if hits else '–'} {key:18} {len(hits):4}  {hits[0][:110] if hits else ''}")

    print("\n## Fast passend, aber nicht erkannt")
    odd = [c for _, _, c in log if any(w in c and not any(pat[k].search(c) for k in ks) for w, ks in NEAR.items())]
    print("\n".join(dict.fromkeys(odd)) or "nichts")

    print("\n## Healer-Alarm")
    print("Mitspieler in der Sidebar:", *[x for x in sec.get("Sidebar", []) if re.search(r"\[[AMBHT]] ", clean(x))] or ["keine"], sep="\n  ")
    print("Ult-Zeilen der Tab-Liste:", *[f"{a}  →  {b}" for a, b in zip(tab, tab[1:]) if b.startswith("Ultimate:")] or ["keine"], sep="\n  ")

    print("\n## Score-Meldung", *[x for x in sec.get("Score", []) if x] or ["keine"], sep="\n  ")
    print("Zeilen der Tab-Liste:", *[repr(x) for x in sec.get("Tab list", []) if re.search(r"Rooms: |Secrets Found: |Puzzles: |: \[[✦✔✖]", clean(x))] or ["keine"], sep="\n  ")

    print("\n## Truhenblöcke")
    for i, (_, _, c) in enumerate(log):
        if pat["chest.bought"].match(c):
            print(c)
            for _, raw, item in log[i + 1:i + 12]:
                if not FORMAT.sub("", raw).startswith("  ") or not item:
                    break
                print("   ", repr(raw))

    print("\n## Splits")
    start, last, done = None, None, 0
    for t, _, c in log:
        if pat["run.start"].match(c):
            start = last = t
            done = 0
            print("Start", t.time())
        elif start:
            for i in range(done, len(SPLITS)):
                if c.startswith(SPLITS[i][1]):
                    print(f"  {SPLITS[i][0]:11}{(t - last).total_seconds():7.1f} s" + ("" if i == done else "   (davor fehlt: " + ", ".join(s[0] for s in SPLITS[done:i]) + ")"))
                    last, done = t, i + 1
                    if done == len(SPLITS):
                        start = None
                    break
    bosses = [c for _, _, c in log if c.startswith("[BOSS]")]
    unknown = [c for c in dict.fromkeys(bosses) if not any(c.startswith(s[1]) for s in SPLITS)]
    if unknown:
        print("Andere Boss-Zeilen:", *unknown[:25], sep="\n  ")

    session = json.loads("\n".join(sec.get("Session", ["{}"])))
    print("\n## Gebucht")
    for r in session.get("runLog", []):
        print(f"Run {r['floor']} {'geschafft' if r['ok'] else 'gescheitert'} {r['ms'] / 1000:.0f} s, {r['score']} {r['rank']}, {len(r['splits'])} Splits, "
              f"Secrets {r['secrets']}, Crypts {r['crypts']}, Tode {r['deaths']}, Mitspieler {len(r['party'])}")
    for c in session.get("chestLog", []):
        print(f"Truhe {c['type']} {c['floor']} für {c['coins']:,} Coins" + (" + Key" if c["key"] else "") + (" + Kismet" if c["kismetCost"] else "") + ":",
              ", ".join(f"{d['amount']}x {d['name']} = {d['coins']:,.0f}" for d in c["drops"]))
    print("Ohne Preis:", ", ".join(session.get("unpriced", {})) or "nichts")

    print("\n## Klassen-XP je Run, neueste zuletzt (Team Bonus ist sonst genau 25 %)")
    for floor, runs in json.loads("\n".join(sec.get("XP samples", ["{}"]))).get("samples", {}).items():
        for r in runs[-10:]:
            shares = [f"{c} {x / r['xp']:.2%}" for c, x in r.get("team", {}).items() if r["xp"] > 0 and abs(x / r["xp"] - .25) > .0005]
            print(f"{floor} Score {r['score']} {r.get('played', '?')} {r['xp']:,.1f}, {len(r.get('team', {}))}x Team Bonus, Event {r['factor'] - 1:+.0%}, Tagesbonus {r['daily'] - 1:+.0%}"
                  + (", ACHTUNG anderer Perk? " + ", ".join(shares) if shares else ""))

    print("\n## Klassenlevel: Menüs und Tab-Liste")
    for k in sec:
        if re.search("Dungeoneering|Dungeon Classes|Ready Up", k):
            print(k, *[clean(x) for x in sec[k] if re.search(r"Healer|Mage|Berserk|Archer|Tank|Progress|\d/\d", x)], sep="\n  ")
    for i, x in enumerate(tab):
        if x.startswith("Dungeons:"):
            print("Tab-Widget", *tab[i:i + 8], sep="\n  ")


main()
