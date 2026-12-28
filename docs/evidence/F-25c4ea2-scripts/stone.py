"""F-25c4ea8: stone, table and wood at the crossings with raw meat and fuel but no furnace. usage: stone.py DIR   (DIR/BATCH/SEED/SEED/{console.txt,replays}; the fourteen by cross.py)"""
import sys
import re,json,glob,os,collections,bisect
ROOT=os.path.abspath(sys.argv[1])
src=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'raw.py')).read().split('meals, check')[0]; exec(src.replace('import bisect','import bisect'))
C=[("c16a",101,"Echo",114572),("c16a",101,"Echo",279806),("c16a",101,"Kindred",150364),("c16a",101,"Kindred",150467),("c16a",202,"Kindred",282711),("c16a",303,"Kindred",167813),("c16a",303,"Sol",219397),("c16a",606,"Sol",272653),("c16b",202,"Kindred",234248),("c16b",303,"Echo",215106),("c16b",606,"Sol",140015),("c17",101,"Kindred",83562),("c17",303,"Echo",107706),("c17",505,"Kindred",122955)]
ST=("cobblestone","cobbled_deepslate","blackstone")
USE={"furnace":8,"stone pickaxe":3,"stone axe":3,"stone sword":2,"stone shovel":1,"stone hoe":2}
def inv(j):
    c=collections.Counter()
    for e in j["inventory"]: c[e["stack"]["id"][10:]]+=e["stack"].get("count",1)
    return c
for b,s,p,at in C:
    d=f"{ROOT}/{b}/{s}/{s}/"; L,tick=lines(d+"console.txt")
    snaps=[]
    for f in glob.glob(d+f"replays/world/{p}-*/replay.json"):
        j=json.load(open(f)); T=int(re.findall(r"-(\d+)/",f)[-1]); snaps.append((T,inv(j),j.get("dimension","")))
    snaps.sort(key=lambda x:x[0]); prev=[x for x in snaps if x[0]<=at]; nxt=[x for x in snaps if x[0]>at]
    T0,c0=(prev[-1][0],prev[-1][1]) if prev else (0,collections.Counter())
    hi=lo=sum(c0[k] for k in ST); table=c0["crafting_table"]; tl=None; picks=collections.Counter(); furn=c0["furnace"]; gone=[]
    for i,l in enumerate(L):
        if not l.startswith(p+" "): continue
        t=tick(i)
        if t<T0 or t>at: continue
        if (m:=re.match(p+r" picked up (\d+) minecraft:(\w+)",l)):
            if m[2] in ST: hi+=int(m[1]); lo+=int(m[1])
            if m[2]=="crafting_table": table+=int(m[1])
            if m[2]=="furnace": furn+=int(m[1]); gone.append(("+f",t))
        elif " died at " in l: hi=lo=table=0; furn=0; gone.append(("died",t))
        elif (m:=re.search(r"native_craft COMPLETED \[Craft ([^\]]*)\]",l)):
            n=m[1]; hi-=USE.get(n,0); lo-=USE.get(n,0)
            if n=="crafting table": table+=1
            if n=="furnace": furn+=1; gone.append(("made",t))
            hi=max(0,hi); lo=max(0,lo)
        elif (m:=re.search(r"native_(place|bridge\w*|pillar\w*|climb\w*)\w* COMPLETED \[([^\]]*)\]",l)):
            if "crafting table" in m[2]: table=max(0,table-1)
            elif "furnace" in m[2]: furn=max(0,furn-1); gone.append(("set down",t))
            else: lo=max(0,lo-1)
    print(b,s,p,at,"| snap",T0,"stone then",sum(c0[k] for k in ST),"| reckoned",lo,"to",hi,"| table",table,"| next snap",(nxt[0][0]-at,{k:nxt[0][1][k] for k in ST+("crafting_table","furnace") if nxt[0][1][k]}) if nxt else None,"| furnace",gone[-3:])
print()
for b,s,p,at in C:
    d=f"{ROOT}/{b}/{s}/{s}/"; L,tick=lines(d+"console.txt"); pos=(0,0,0); tabs=[]; fs=[]; cross=None; w=[]
    for i,l in enumerate(L):
        if not l.startswith(p+" "): continue
        t=tick(i)
        if t>at+5: break
        if (m:=re.search(r"goal at (-?\d+),? (-?\d+),? (-?\d+)",l)): pos=tuple(map(int,m.groups()))
        if (m:=re.search(r"native_place COMPLETED \[([^\]]*)\]",l)):
            if "crafting table" in m[1]: tabs.append((t,pos))
            if "furnace" in m[1]: fs.append((t,pos))
        if "steps through the portal from overworld" in l: cross=pos
    q=lambda xs:[(at-t,round(sum((a-b)**2 for a,b in zip(x,cross))**.5)) for t,x in xs[-3:]]
    print(b,s,p,at,"tables set (ticks ago, blocks off)",q(tabs),"furnaces",q(fs))
print("\n#")
for b,s,p,at in C:
    d=f"{ROOT}/{b}/{s}/{s}/"; L,tick=lines(d+"console.txt")
    line=min((l for i,l in enumerate(L) if l.startswith(p+" steps through the portal from overworld")and abs(tick(i)-at)<60),key=len,default="?")
    sn=sorted((int(re.findall(r"-(\d+)/",f)[-1]),f) for f in glob.glob(d+f"replays/world/{p}-*/replay.json"))
    f=next(((T,f) for T,f in sn if T>at),None); c=inv(json.load(open(f[1]))) if f else {}
    print(b,s,p,at,"| shield",re.search(r"shield (.*?)(\(|$)",line)[1] if "shield" in line else line[:80],"| bag",f and f[0]-at,{k:v for k,v in c.items() if re.search("planks|_log|table|stick|furnace|shield|stem",k)})
