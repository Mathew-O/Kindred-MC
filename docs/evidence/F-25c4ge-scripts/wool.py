"""Sheep and wool in each game: first met, struck, wool picked up, by colour and player, and the first bed."""
import re,sys,collections,csv
sys.path.insert(0,sys.argv[1]); from tl import load
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309'); NAMES=('Kindred','Sol','Echo'); B=('c72','c73','c74')
for s in SEEDS:
  for b in B:
    L,tick=load('../zom/d',b,s)
    first=None;firstw=None;hits=0;wool={p:collections.Counter() for p in NAMES};total=0;three=None;team3=None;bed=None;lost=0;kinds=collections.Counter();daylook=None;hasone=None;stage=''
    seq=[]
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo)\b(.*)',l)
        if not m: continue
        p,q=m[1],m[2]
        if 'heep' in q:
            if first is None and ('goal at' in q or 'strikes off' in q): first=(tick(i),p,re.sub(r'.*?: ','',q,1)[:60])
            if firstw is None and 'for wool' in q: firstw=tick(i)
            if 'native_attack COMPLETED [Hunt sheep' in q: hits+=1
            if 'strikes off' in q: kinds['gone herds']+=1
        g=re.search(r'goal at .*?: .*(Approach|Hunt) (cow|pig|chicken|rabbit|sheep|goat|horse)',q)
        if g: kinds[g[2]]+=1
        m=re.search(r'picked up (\d+) minecraft:(\w+)_wool',q)
        if m:
            wool[p][m[2]]+=int(m[1]); total+=int(m[1]); hasone=hasone or tick(i)
            if three is None and max(wool[p].values())>=3: three=(tick(i),p)
            if team3 is None and max(sum((wool[x] for x in NAMES),collections.Counter()).values())>=3: team3=tick(i)
        if re.search(r'native_craft COMPLETED \[Craft [\w ]*bed\]',q):
            c=max(wool[p],key=wool[p].get,default=None)
            if c: wool[p][c]=max(0,wool[p][c]-3)
            bed=bed or tick(i)
        if ' died at ' in q: lost+=sum(wool[p].values()); wool[p].clear()
    print(f'{s:9}{b} first sheep {first}, for wool {firstw}, blows {hits}, first wool {hasone}, wool picked {total}, lost at deaths {lost}, team had 3 {team3}, one had 3 {three}, bed {bed}, hunted {dict(kinds)}')
