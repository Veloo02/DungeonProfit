import json,os,re
os.chdir(os.path.dirname(os.path.abspath(__file__)))
D='pack/data/t/function/'
os.makedirs(D,exist_ok=True)
open('pack/pack.mcmeta','w').write(json.dumps({"pack":{"description":"t","pack_format":101,"min_format":[1,0],"max_format":[999,0],"supported_formats":{"min_inclusive":1,"max_inclusive":999}}}))
t=lambda s,c=None:json.dumps({"text":s,**({"color":c} if c else {})},ensure_ascii=False)
def w(n,l): open(D+n+'.mcfunction','w').write('\n'.join(l)+'\n')
# Friedliche Testwelt: Sonst sprengt nachts ein Creeper die Figur, und alles Weitere läuft hinter „You Died!“
os.makedirs('pack/data/minecraft/tags/function',exist_ok=True)
open('pack/data/minecraft/tags/function/load.json','w').write(json.dumps({"values":["t:load"]}))
w('load',["difficulty peaceful"])
def tell(*ls): return ['tellraw @a '+(x if x.startswith(('{"','["','[{')) else t(x)) for x in ls]
side=["scoreboard objectives remove s","scoreboard objectives add s dummy "+t("SKYBLOCK")]
for i,(n,x) in enumerate([("a","12/22/26 m12AB 730,420"),("b"," ⏣ The Catacombs (M7)"),("c","Time Elapsed: 01m 17s")]):
    side+=[f"scoreboard players set {n} s {9-i}",f"scoreboard players display name {n} s "+t(x)]
side+=["scoreboard objectives setdisplay sidebar s"]
w('side',side)
# Jeder Start zählt hoch: der Endblock nennt je Run eine andere Zeit. Dieselbe Zeile mit unpassender Dauer gilt sonst als EXTRA STATS des letzten Runs
count=["scoreboard objectives add n dummy","scoreboard players add r n 1"]
w('start',count+tell("[NPC] Mort: Here, I found this map when I first entered the dungeon."))
end=["","                    Master Mode The Catacombs - Floor VII","",'["",{"text":"                          Team Score: ","color":"white"},{"text":"305","color":"green"},{"text":" (","color":"white"},{"text":"S+","color":"gold","bold":true},{"text":")","color":"white"}]',
 '["",{"text":"          ☠ ","color":"red"},{"text":"Defeated ","color":"yellow"},{"text":"Maxor, Storm, Goldor, Necron, and Wither King","color":"red"},{"text":" in ","color":"yellow"},{"text":"04m 41s","color":"green"}]',
 '["",{"text":"                              (NEW RECORD!)","color":"light_purple","bold":true}]', # bei langen Boss-Namen in einer eigenen Zeile
 "                              > EXTRA STATS <","                    +450,000 Catacombs Experience","                    +372,000 Healer Experience"]+["              +93,000 %s Experience (Team Bonus)"%c for c in("Archer","Berserk","Mage","Tank")]
# 372.000 = M7, Score 305, 22 % eigene Boni. Ein Event zählt zu den Boni dazu, bei den Catacombs-XP malnehmen. Die ersten fünf Runs des Tages geben auf alles 40 % mehr
def block(time,daily=1,event=0):
    def xp(m):
        n=int(m[1].replace(',','')); base=305_000 if n==372_000 else 76_250 if n==93_000 else n
        return f"+{(n+event*base)*daily:,.0f}"
    return tell(*[re.sub(r"\+([\d,]+)(?= \w+ Experience)",xp,l.replace("04m 41s",time)) for l in end])
RUNS=40
for k in range(RUNS): w(f'end_{k}',block("04m %02ds"%(41-k),1.4 if k<5 else 1))
w('end',[f"execute if score r n matches {k+1} run function t:end_{k}" for k in range(RUNS)])
# Run in einem angesagten Event: Hypixel nennt es nur beim Betreten von SkyBlock
w('event',tell("Welcome to Hypixel SkyBlock!",'["",{"text":"HOLIDAYS! ","color":"gold","bold":true},{"text":"Temporarily earn ","color":"aqua"},{"text":"30%","color":"green"},{"text":" more skill AND dungeon experience!","color":"aqua"}]'))
w('end_event',block("03m 59s",event=.3))
# Endblock des Nutzers vom 30.12.2026: Berserk, Score 302, alle Boni voll, Holidays, Tagesbonus schon verbraucht
w('end_user',tell(*[l.replace("305","302").replace("04m 41s","03m 58s") for l in end[:5]+end[6:7]],"                    +718,458 Catacombs Experience","                    +513,400 Berserk Experience",*["              +128,350 %s Experience (Team Bonus)"%c for c in("Mage","Healer","Tank","Archer")]))
# Andere Ansage (Wortlaut aus dem Wiki) und Klassenwahl
w('anniversary',tell("Welcome to Hypixel SkyBlock!",'["",{"text":"7TH ANNIVERSARY! ","color":"light_purple","bold":true},{"text":"Earn ","color":"yellow"},{"text":"+20%","color":"green"},{"text":" Dungeons and Skill EXP and ","color":"yellow"},{"text":"+10✯ Magic Find","color":"aqua"},{"text":"!","color":"yellow"}]'))
for c in("Healer","Mage"): w('pick_'+c.lower(),tell(f'["",{{"text":"You have selected the ","color":"green"}},{{"text":"{c}","color":"yellow"}},{{"text":" Dungeon Class!","color":"green"}}]'))
w('buy',tell("  BEDROCK CHEST REWARDS",'["    ",{"text":"Necron\'s Handle","color":"gold"}]',"    Wither Essence x90",""))
w('jackpot',tell('[{"text":"JACKPOT! ","color":"green","bold":true},{"text":"You just ","color":"yellow"},{"text":"DOUBLED","color":"green"},{"text":" a ","color":"yellow"},{"text":"Necron\'s Handle","color":"gold"},{"text":"!","color":"yellow"}]'))
def item(slot,name,lore,id="minecraft:chest"):
    L=",".join(x if x.startswith('[') else t(x) for x in lore)
    return '{Slot:%db,id:"%s",count:1,components:{"minecraft:custom_name":%s,"minecraft:lore":[%s]}}'%(slot,id,t(name),L)
def chest(title,items,below=None):
    """Doppeltruhe vor dem Spieler. Ohne below steht in beiden Hälften dasselbe, die rechte ist im Menü oben"""
    out=["forceload add 0 0","fill -2 197 -2 4 197 5 stone","fill -2 198 -2 4 201 5 air","tp @p 1.0 198 1.0 0 30"]
    for ty,x in(("left",0),("right",1)): out.append('setblock %d 198 3 chest[type=%s,facing=north]{CustomName:%s,Items:[%s]}'%(x,ty,t(title),",".join(items if below is None or ty=="right" else below)))
    return out
off=["Contents",'[{"text":"Necron\'s Handle","color":"gold"}]','[{"text":"Wither Essence ","color":"light_purple"},{"text":"x90","color":"dark_gray"}]',"","Cost","80,000,000 Coins","","Click to open!"]
w('chest',chest("Bedrock",[item(4,"Open Reward Chest",off),item(23,"Reroll Chest",["Click to reroll this chest!"])]))
w('chestr',chest("Bedrock",[item(4,"Open Reward Chest",off),item(23,"Reroll Chest",["You already rerolled a chest!"])]))
w('cls',chest("Dungeoneering",[item(2+i,f"{c} {l}",["bla","",f"Progress to Level L: {p}%","-------------------- 1,000/116.25M" if 0 else "--------------------"]) for i,(c,l,p) in enumerate([("Healer","XLIX","20.5"),("Mage","L","0"),("Berserk","L","0"),("Archer","L","0"),("Tank","XLIX","61")])]))
# Teil 2: Croesus, zweite Truhe mit Key, gescheiterter Run, Serverwechsel, Handle gelöscht
w('croesus',chest("Croesus",[item(1,"The Catacombs",["Floor VII","","No chests opened yet!"])]))
off2=["Contents",'[{"text":"Recombobulator 3000","color":"gold"}]','[{"text":"Undead Essence ","color":"light_purple"},{"text":"x40","color":"dark_gray"}]',"","Cost","6,000,000 Coins","Dungeon Chest Key","","Click to open!"]
w('chest2',chest("Obsidian",[item(4,"Open Reward Chest",off2),item(23,"Reroll Chest",["You already rerolled a chest!"])]))
w('buy2',tell("  OBSIDIAN CHEST REWARDS","    Recombobulator 3000","    Undead Essence x40",""))
w('womp',tell("WOMP WOMP! You just DELETED a Recombobulator 3000!"))
def sidebar(n,srv,area):
    w(n,[f"scoreboard players display name a s "+t(f"12/22/26 {srv} 730,420"),"scoreboard players display name b s "+t(area)])
sidebar('hub',"m99Z"," ⏣ Dungeon Hub")
sidebar('f7b',"m77CD"," ⏣ The Catacombs (M7)")
sidebar('m5',"m55EF"," ⏣ The Catacombs (M5)")
sidebar('dragons',"m12AB","No Alive Dragons") # letzte Phase in M7: die Ortszeile ist verdrängt, auch noch nach dem Run
w('fail',tell("","                    Master Mode The Catacombs - Floor V","","                          Team Score: 120 (D)","                    +20,000 Catacombs Experience","                    +10,000 Healer Experience"))
# Mitspieler in der Sidebar: „Anna“ aus Präfix + Emoji + Suffix wie bei Hypixel, „Ben“ als eine Zeile
w('mates',["scoreboard players set f s 5","scoreboard players set 🍫 s 4","team remove m1","team add m1","team join m1 🍫",'team modify m1 prefix "§e[M] §bAn"',"function t:hp_ok"])
hp=lambda anna,ben:['team modify m1 suffix "§bna %s§c❤"'%anna,"scoreboard players display name f s "+'["",{"text":"[T] ","color":"yellow"},{"text":"Ben ","color":"aqua"},{"text":"%s","color":"%s"},{"text":"❤","color":"red"}]'%ben]
w('hp_ok',hp("§a7,361",("19,504","green")))
for k in range(8): w(f'hp_low{k}',hp("§c§l%d"%(790-k),("9,504","yellow")))
w('hp_dead',hp("§cDEAD",("9,504","yellow")))
w('ult_used',tell('["",{"text":"Used ","color":"green"},{"text":"Wish","color":"gold"},{"text":"!","color":"green"}]'))
w('ult_ready',tell('["",{"text":"Wish","color":"gold"},{"text":" is ready to use! Press ","color":"green"},{"text":"DROP","color":"gold","bold":true},{"text":" to activate it!","color":"green"}]'))
w('queue',tell("Party Finder > Your party has been queued in the dungeon finder!"))
w('gift',["clear @a","kill @e[type=item]","give @p diamond"])
w('where',["execute as @p if items entity @s container.* minecraft:diamond run say ITEM NOCH DA",'execute if entity @e[type=item,nbt={Item:{id:"minecraft:diamond"}}] run say ITEM WEGGEWORFEN'])
# Croesus-Run mit drei Truhen: Gewinn je Truhe neben dem Menü
pre=lambda cost,*items:["Contents",*items,"","Cost",*cost,"","Click to view!"]
H='[{"text":"Necron\'s Handle","color":"gold"}]'
w('runmenu',chest("Master Catacombs - Floor VII",[item(12,"Bedrock",pre(["80,000,000 Coins"],H,"Wither Essence x90")),item(13,"Obsidian",pre(["6,000,000 Coins","Dungeon Chest Key"],"Recombobulator 3000","Undead Essence x40")),
 item(14,"Emerald",pre(["1,000,000 Coins"],"Undead Essence x20")),item(15,"Diamond",["Contents","Recombobulator 3000","","Cost","250,000 Coins","","Already opened!"])]))
# Croesus-Übersicht mit den letzten beiden Runs („Floor 7“ wie beim Nutzer), darunter Kuudra und ein M7 von gestern, den die Mod nicht sah. Dazu Mort › Catacombs Profile
def seen(slot,name,floor,ago,left="2d 23h"): return item(slot,name,[floor,"",f"Completed: {ago} ago",f"Chests expire in {left}!","","No chests opened yet!","","Click to view chests!"],"minecraft:player_head")
MM="Master Mode The Catacombs"
w('overview',chest("Croesus",[seen(10,MM,"Floor 7","1 min"),seen(11,MM,"Floor 7","1 min"),seen(12,"Kuudra - Infernal","Infernal Tier","1 hour"),seen(13,MM,"Floor VII","1 day","1d 23h")],[]))
def kills(slot,name,floor,*lore): return item(slot,f"{name} - Floor {floor}",["Fastest Time: 04:11","Best Score: 317",*lore,"","Rankings may take some time to refresh."],"minecraft:player_head")
w('profile',chest("Catacombs Profile",[kills(10,"The Catacombs","VI","Loading stats..."),kills(11,"The Catacombs","VII","Necron Kills: 412"),kills(12,MM,"VI","Play this floor once to unlock stats!"),kills(13,MM,"VII","Necron Kills: 1,337 (Top 0.5%)")],[]))
w('profile2',chest("Catacombs Profile",[kills(13,MM,"7","Necron Kills: 1,341 (Top 0.5%)")],[]))
# Ganzer M7-Run mit allen Boss-Zeilen, alle 2,5 s eine; danach Kismet, Key und seltener Drop so, wie sie im Chat stehen
boss=lambda who,text:'["",{"text":"[BOSS] %s: ","color":"dark_red"},{"text":%s,"color":"red"}]'%(who,json.dumps(text))
m7=["[NPC] Mort: Here, I found this map when I first entered the dungeon.",'{"text":"The BLOOD DOOR has been opened!","color":"red"}',boss("The Watcher","You have proven yourself. You may pass."),
 boss("Maxor","WELL! WELL! WELL! LOOK WHO'S HERE!"),boss("Storm","Pathetic Maxor, just like expected."),boss("Goldor","Who dares trespass into my domain?"),'{"text":"The Core entrance is opening!","color":"green"}',
 boss("Necron","You went further than any human before, congratulations."),boss("Necron","All this, for nothing..."),None]
for i,l in enumerate(m7):
    w('m7' if i==0 else f'm7_{i}',((count if i==0 else [])+tell(l)+[f'schedule function t:m7_{i+1} 50t']) if l else ['function t:end'])
w('real',tell('["",{"text":"You used a ","color":"green"},{"text":"Kismet Feather","color":"blue"},{"text":"!","color":"green"}]',"You used a Dungeon Chest Key to open another chest!","  BEDROCK CHEST REWARDS",
 '["    ",{"text":"RARE REWARD! ","color":"gold","bold":true},{"text":"Shadow Warp","color":"gold"}]','["    ",{"text":"Enchanted Book (","color":"white"},{"text":"Soul Eater I","color":"light_purple","bold":true},{"text":")","color":"white"}]',
 '["    ",{"text":"Wither Essence ","color":"light_purple"},{"text":"x44","color":"dark_gray"}]',"Party > [MVP] Someone: gg"))
