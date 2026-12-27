# Survived twins: in the same consoles, an Overworld player's health went from 14+ down to 10 or less with a zombie,
# skeleton or spider among the mobs near, and it did not die within 1,200 ticks. Its first answer after the start, and the mobs.
import re,glob,collections,json
S='./'  # where the batches are unpacked (see the page)
TICK=re.compile(r"(?:again|thinking) at tick (\d+)")
H=re.compile(r"\]: (Kindred|Sol|Echo) .*?health ([\d.]+).*?mobs within 8 (none|\{[^}]*\})")
def n(m): return 0 if m=='none' else sum(int(x) for t,x in re.findall(r"(\w+)=(\d+)",m) if t in('zombie','skeleton','spider','creeper','husk','drowned','stray','witch','enderman','cave_spider','zombie_villager'))
tot=collections.Counter(); arm=collections.Counter(); course=collections.Counter(); deathsc=collections.Counter()
for base in ('e16a','gz2','e17'):
  for f in glob.glob(f"{S}{base}/e40-seed-*-1/*/console.txt"):
    L=open(f,errors='replace').read().split('\n'); t=None
    st={}  # name -> (start tick, line index, mobs at start) while in a drop
    deaths={}
    for l in L:
        m=re.search(r"\]: (Kindred|Sol|Echo) died at .*?\(tick (\d+),",l)
        if m: deaths.setdefault(m[1],[]).append(int(m[2]))
    lastgood={}
    for i,l in enumerate(L):
        m=TICK.search(l)
        if m: t=int(m[1])
        h=H.search(l)
        if not h or t is None or 'overworld' not in l and 'in the_nether' in l: continue
        nm,hp,mb=h[1],float(h[2]),h[3]
        if hp>=14:
            a=re.search(r'armour (\d+)',l); lastgood[nm]=(t,i,n(mb),int(a[1]) if a else -1); continue
        if hp<=10 and nm in lastgood and re.search('zombie|skeleton|spider',mb):
            t0,i0,m0,ar=lastgood.pop(nm)
            if any(t0<=d<=t+1200 for d in deaths.get(nm,[])): continue
            first=None
            for l2 in L[i0:i+1]:
                g=re.search(rf"\]: {nm} goal at -?\d+ -?\d+ -?\d+: (.*)",l2)
                if g:
                    lab=g[1].split(' - ')[-1]
                    if re.match(r"(Fight|Back off|Take cover|Run|Hold|Hole up|Dig in)",lab): first=lab.split(' ')[0]+(' off' if lab.startswith('Back') else ''); break
            many=max(m0,n(mb))>=2
            tot['all']+=1; course[(first,'many' if many else 'one')]+=1
            arm[('bare' if ar==0 else 'plate' if ar>=6 else 'some' if ar>0 else '?','many' if many else 'one')]+=1
print(tot); print(course.most_common())

print(sorted(arm.items()))
json.dump({'|'.join(k):v for k,v in arm.items()},open(S+'twins_armour.json','w'))
