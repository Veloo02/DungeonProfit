"""RTCA-Referenz: exakte Rechnung + Gegenprobe durch Simulation. Start: python3 rtca_reference.py"""
import math, random
STEP=[50,75,110,160,230,330,470,670,950,1340,1890,2665,3760,5260,7380,10300,14400,20000,27600,38000,52500,71500,97000,
132000,180000,243000,328000,445000,600000,800000,1065000,1410000,1900000,2500000,3300000,4300000,5600000,7200000,9200000,
12000000,15000000,19000000,24000000,30000000,38000000,48000000,60000000,75000000,93000000,116250000]
XP50=sum(STEP)
def xp_at(level):
    i=int(level); return sum(STEP[:i])+(STEP[i]*(level-i) if i<50 else 0)
def rtca(xp, main, off):
    """xp/main/off je Klasse. Kleinstes N mit Summe(x_i) <= N, x_i*main_i+(N-x_i)*off_i >= Rest_i. Ganze Zahlen, in Hundertsteln XP."""
    z=lambda v:math.floor(v*100+.5)
    need={c:max(0,z(XP50-xp[c])) for c in xp}; o={c:z(off[c]) for c in xp}; more={c:z(main[c])-o[c] for c in xp}
    if not any(need.values()): return 0,{c:0 for c in xp}
    def plays(N): return {c:max(0,-((N*o[c]-need[c])//more[c])) for c in xp} # -(-a//b) = aufgerundet
    lo,hi=0,1
    while sum(plays(hi).values())>hi: hi*=2
    while lo<hi:
        m=(lo+hi)//2
        if sum(plays(m).values())<=m: hi=m
        else: lo=m+1
    p=plays(lo); most=max(p,key=lambda c:(p[c],need[c])); p[most]+=lo-sum(p.values()) # Rest vom Aufrunden: Klasse, die am meisten braucht
    return lo,p
def greedy(xp,main,off):
    left={c:XP50-xp[c] for c in xp}; n=0
    while max(left.values())>1e-6:
        b=max(left,key=left.get); n+=1
        for c in left: left[c]-=main[c] if c==b else off[c]
    return n
C="archer berserk healer mage tank".split()
if __name__=="__main__":
    print("XP bis Level 50:",f"{XP50:,}")
    def show(name,lv,main,off=None):
        main={c:main for c in C} if not isinstance(main,dict) else main
        off=off or {c:main[c]/4 for c in C}
        xp={c:xp_at(l) for c,l in zip(C,lv)}
        n,p=rtca(xp,main,off); print(name,lv,"->",n,p,"| Simulation wie FishMod/Bot:",greedy(xp,main,off))
    show("A nur Healer fehlt",(50,50,45,50,50),350000)
    show("B gemischt",(42,45,38.5,47,40),350000)
    show("C alle 0",(0,0,0,0,0),350000)
    show("D fertig",(50,51,50,55,50),350000)
    show("E ungleiche Boni",(44,44,44,44,44),dict(archer=385000,berserk=385000,healer=350000,mage=385000,tank=350000))
    show("F F7",(30,30,30,30,30),36000)
    # Tabelle aus der RTCA-Datei des Nutzers (30.12.2026), die letzte Zeile mit den XP aus seinem Endblock
    m=1e6
    for soll,main,xp in ((4750,3e5,(0,)*5),(3083,3e5,(300*m,250*m,200*m,150*m,100*m)),(4343,3e5,(XP50,0,0,0,0)),(1900,3e5,(500*m,500*m,500*m,500*m,0)),
            (0,3e5,(XP50,)*5),(3959,3.6e5,(0,)*5),(3655,3.9e5,(0,)*5),(2775,513400,(0,)*5)):
        n,p=rtca(dict(zip(C,xp)),dict.fromkeys(C,main),dict.fromkeys(C,main/4)); print("Datei des Nutzers:",soll,"->",n,list(p.values()),"" if n==soll else "FALSCH")
    random.seed(1);worse=0;diff=0
    for _ in range(300):
        lv=[random.uniform(30,50) for _ in C]; m={c:random.uniform(3e5,4.5e5) for c in C}; o={c:m[c]/4 for c in C}
        xp={c:xp_at(l) for c,l in zip(C,lv)}; a=rtca(xp,m,o)[0]; g=greedy(xp,m,o); worse+=a>g; diff=max(diff,g-a)
    print("300 Zufallsfälle: exakt schlechter als Simulation:",worse,"| max. Ersparnis:",diff,"Runs")
