#!/usr/bin/env python3
"""api.py: nachgebaute Preis- und Wahl-API für Rechner ohne Zugang zu Hypixel. Aufruf: eval "$(python3 tools/e2e/api.py)", danach drive.sh, alle.sh ...
Nur Java sieht sie (eigene hosts-Datei, eigener Zertifikatsspeicher). Braucht root (Port 443), openssl und keytool. Zugriffe stehen in /tmp/e2e-api/log.
api.py check <session.json> ...: stimmt jeder gebuchte Drop, Key und jedes Kismet mit den Preisen hier überein?"""
import gzip, json, os, shutil, ssl, subprocess, sys, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

D = "/tmp/e2e-api"
HOSTS = ["api.hypixel.net", "hysky.de", "lb.tricked.dev"]
# ID: (bestes Kaufgebot = Instant Sell, so zählen auch Kismet und Key; bestes Angebot = Sell Offer)
BAZAAR = {"ESSENCE_WITHER": (2000, 2100), "ESSENCE_UNDEAD": (900, 1000), "RECOMBOBULATOR_3000": (9700000, 9800000), "KISMET_FEATHER": (1400000, 1500000),
          "DUNGEON_CHEST_KEY": (400000, 430000), "ENCHANTMENT_ULTIMATE_SOUL_EATER_1": (3000000, 3100000), "IMPLOSION_SCROLL": (172000000, 179000000),
          "WITHER_SHIELD_SCROLL": (166000000, 173000000), "FIFTH_MASTER_STAR": (100000000, 105000000)}
BIN = {"NECRON_HANDLE": 409000000, "SHADOW_WARP_SCROLL": 250000000, "SHINY_NECRON_HANDLE": 520000000, "DARK_CLAYMORE": 189000000, "DYE_NECRON": 20100000, "MASTER_SKULL_TIER_5": 30900000}
NAMES = {"NECRON_HANDLE": "Necron's Handle", "SHADOW_WARP_SCROLL": "Shadow Warp", "RECOMBOBULATOR_3000": "Recombobulator 3000", "KISMET_FEATHER": "Kismet Feather", "DUNGEON_CHEST_KEY": "Dungeon Chest Key",
         "IMPLOSION_SCROLL": "Implosion", "WITHER_SHIELD_SCROLL": "Wither Shield", "FIFTH_MASTER_STAR": "Fifth Master Star", "DARK_CLAYMORE": "Dark Claymore", "MASTER_SKULL_TIER_5": "Master Skull - Tier 5"}
# Namen, die auch Hypixels Items-API nicht kennt
UNLISTED = {"Shiny Necron's Handle": "SHINY_NECRON_HANDLE", "Necron Dye": "DYE_NECRON"}


def product(pid, sell, buy):
    side = lambda first, step: [{"amount": 100 + k, "pricePerUnit": round(first * (1 + step * k), 1), "orders": 1 + k % 5} for k in range(16)]
    # quick_status weicht absichtlich ab: gerechnet werden muss mit der besten Order
    quick = {"productId": pid, "sellPrice": sell * 0.97, "sellVolume": 12345, "sellMovingWeek": 234567, "sellOrders": 30, "buyPrice": buy * 1.03, "buyVolume": 23456, "buyMovingWeek": 345678, "buyOrders": 30}
    return {"product_id": pid, "sell_summary": side(sell, -0.001), "buy_summary": side(buy, 0.001), "quick_status": quick}


def answers():
    """Größe wie das Original: 1.850 Produkte, 7.200 Auktionen, 5.200 Items"""
    bazaar = {f"FILLER_{i}": product(f"FILLER_{i}", 100 + i, 110 + i) for i in range(1850 - len(BAZAAR))} | {k: product(k, *v) for k, v in BAZAAR.items()}
    items = [{"material": "SKULL_ITEM", "skin": {"value": "x" * 380}, "name": f"Filler {i}", "tier": "EPIC", "npc_sell_price": i, "id": f"FILLER_{i}"} for i in range(5200)]
    items += [{"material": "PAPER", "name": n, "tier": "LEGENDARY", "id": k} for k, n in NAMES.items()]
    paul = {"key": "dungeons", "name": "Paul", "perks": [{"name": "Marauder", "description": "Dungeon Reward Chests are §620% §7cheaper."}, {"name": "EZPZ", "description": "Gain §a10 §7bonus score on dungeon runs."},
            {"name": "Benediction", "description": "Blessings are §d25% §7stronger."}], "election": {"year": int((time.time() - 1560275700) // 446400)}}
    lowest = {f"FILLER_AH_{i}": 1000 + i for i in range(7200)} | BIN
    return {"/v2/skyblock/bazaar": {"success": True, "lastUpdated": int(time.time() * 1000), "products": bazaar}, "/v2/resources/skyblock/items": {"success": True, "lastUpdated": 1, "items": items},
            "/v2/resources/skyblock/election": {"success": True, "lastUpdated": 1, "mayor": paul}, "/api/auctions/lowestbins": lowest, "/lowestbins": lowest}


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        body = json.dumps(self.server.answers.get(self.path), ensure_ascii=False).encode()
        zipped = "gzip" in self.headers.get("Accept-Encoding", "")
        if zipped: body = gzip.compress(body)
        self.send_response(200 if self.path in self.server.answers else 404)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        if zipped: self.send_header("Content-Encoding", "gzip")
        self.end_headers()
        self.wfile.write(body)


def serve():
    s = ThreadingHTTPServer(("127.0.0.1", 443), Handler)
    s.answers = answers()
    c = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    c.load_cert_chain(D + "/cert.pem", D + "/key.pem")
    s.socket = c.wrap_socket(s.socket, server_side=True)
    print("bereit", flush=True)
    s.serve_forever()


def start():
    java = os.environ["JAVA_HOME"]
    shutil.rmtree(D, ignore_errors=True)
    os.makedirs(D)
    run = lambda *a: subprocess.run(a, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    run("openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "30", "-subj", "/CN=e2e-api", "-addext", "subjectAltName=" + ",".join("DNS:" + h for h in HOSTS), "-keyout", D + "/key.pem", "-out", D + "/cert.pem")
    old = os.environ.get("JAVA_TOOL_OPTIONS", "")
    store = next((o.split("=", 1)[1] for o in old.split() if o.startswith("-Djavax.net.ssl.trustStore=")), java + "/lib/security/cacerts")
    shutil.copyfile(store, D + "/trust")
    run(java + "/bin/keytool", "-importcert", "-noprompt", "-alias", "e2e-api", "-file", D + "/cert.pem", "-keystore", D + "/trust", "-storepass", "changeit")
    open(D + "/hosts", "w").write("127.0.0.1 localhost " + os.uname().nodename + " " + " ".join(HOSTS) + "\n")
    subprocess.Popen([sys.executable, os.path.abspath(__file__), "serve"], stdout=open(D + "/log", "w"), stderr=subprocess.STDOUT, start_new_session=True)
    for _ in range(50):
        if "bereit" in open(D + "/log").read(): break
        time.sleep(0.1)
    else: sys.exit("api.py startet nicht: " + open(D + "/log").read())
    print(f'export JAVA_TOOL_OPTIONS="{old} -Djdk.net.hosts.file={D}/hosts -Djavax.net.ssl.trustStore={D}/trust -Dhttp.nonProxyHosts=localhost|127.0.0.1|{"|".join(HOSTS)}"')


def income(name):
    """Einnahme je Stück mit Standardeinstellungen: Instant Sell minus 1 % oder Lowest BIN minus AH-Gebühren (docs/PREISE.md)"""
    pid = {n: k for k, n in NAMES.items()}.get(name) or UNLISTED.get(name) or {"Wither Essence": "ESSENCE_WITHER", "Undead Essence": "ESSENCE_UNDEAD", "Enchanted Book (Soul Eater I)": "ENCHANTMENT_ULTIMATE_SOUL_EATER_1"}[name]
    if pid in BAZAAR: return BAZAAR[pid][0] * 0.99
    p = BIN[pid]
    return p - p * (0.01 if p < 1e7 else 0.02 if p < 1e8 else 0.025) - 55200 - min(p * 0.01, p - 1e6)


def check(files):
    wrong = drops = 0
    for f in files:
        try: log = json.load(open(f))["chestLog"]
        except (ValueError, KeyError): log = None
        if log is None or any(not d.get("name") for e in log for d in e.get("drops") or []): print("übersprungen, absichtlich kaputt (play8):", f); continue
        for e in log:
            want = [(d["name"], d["coins"], income(d["name"]) * d["amount"]) for d in e["drops"]] + [("Key", e["keyCost"], BAZAAR["DUNGEON_CHEST_KEY"][0] * e["key"])]
            if e["kismetCost"]: want.append(("Kismet", e["kismetCost"], BAZAAR["KISMET_FEATHER"][0]))
            for name, got, right in want:
                drops += 1
                if abs(got - right) > 1: wrong += 1; print(f"FALSCH {f}: {name} {got:,.0f} statt {right:,.0f}")
    print(f"Preise: {drops} Buchungen geprüft, {wrong} falsch")


{"serve": serve, "check": lambda: check(sys.argv[2:])}.get("".join(sys.argv[1:2]), start)()
