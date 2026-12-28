"""lip.py <folder with c18, c19, c20, c21>. Stays in the water with no way out taken, forty games. Every line of the water step that comes to nothing (a refused walk to dry ground, a wait 'no way out yet, head out and looking')
is put at the player's last goal place. One stay: the same place within 3 blocks, no more than 1,500 ticks between two such lines; 1,200 ticks or more from first to last."""
import re,glob,sys,collections
S=sys.argv[1]+'/'
def logs():
    for s in '101 202 303 404 505 606 707 8675309 20261030 31102026'.split():
        yield 'c18',s,S+f'c18/{s}/latest.log'
        for c in('c19','c20','c21'):yield c,s,S+f'{c}/e40-seed-{s}-1/{s}/latest.log'
tk=re.compile(r'\(tick (\d{3,6})|at tick (\d{3,6})|, tick (\d{3,6})\)')
goal=re.compile(r'INFO\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): ')
ends=re.compile(r'INFO\]: (\w+) native_(goto|wait) (\w+)(.*)\[Get out of the water: (to dry ground|no way out yet, head out and looking)')
stuck=re.compile(r'INFO\]: (\w+) walk toward .*stuck count \d+ at (-?\d+), (-?\d+), (-?\d+) \(no progress\)')
edge=re.compile(r'F-25c4eo: (\w+) at (-?\d+), (-?\d+), (-?\d+) is afloat beside a drop')
rows=[];n=0;last_tick={}
for c,seed,f in logs():
    try:fh=open(f,errors='replace')
    except FileNotFoundError:print('missing',f);continue
    n+=1;t=0;at={};E=collections.defaultdict(list);K=collections.defaultdict(list)
    for l in fh:
        for m in tk.finditer(l):
            v=int(m[1] or m[2] or m[3])
            if t<=v<t+20000:t=v
        m=goal.search(l)
        if m:at[m[1]]=tuple(map(int,m.group(2,3,4)));continue
        m=ends.search(l)
        if m and m[1] in at:
            k='wait' if m[2]=='wait' else 'blocked' if 'is blocked' in m[4] else 'none' if 'No walkable' in m[4] else 'under' if 'under water' in m[4] else None
            if k:E[m[1]].append((t,at[m[1]],k))
            continue
        m=stuck.search(l)
        if m:K[m[1]].append((t,tuple(map(int,m.group(2,3,4))),'still'));continue
        m=edge.search(l)
        if m:K[m[1]].append((t,tuple(map(int,m.group(2,3,4))),'drop'))
    for w,ev in E.items():
        runs=[]
        for e in ev:
            if runs and e[0]-runs[-1][-1][0]<=1500 and all(abs(a-b)<=3 for a,b in zip(e[1],runs[-1][0][1])):runs[-1].append(e)
            else:runs.append([e])
        for r in runs:
            a,b=r[0][0],r[-1][0]
            if b-a<1200:continue
            near=[k for k in K[w] if a-1500<=k[0]<=b and all(abs(x-y)<=3 for x,y in zip(k[1],r[0][1]))]
            cn=collections.Counter(e[2] for e in r);cn.update(k[2] for k in near)
            top=collections.Counter(k[1] for k in near if k[2]=='still').most_common(1)
            rows.append(((b-a)/1200,c,seed,w,r[0][1],a,dict(cn),top[0] if top else None))
print(n,'games;',len(rows),'stays,',round(sum(r[0] for r in rows),1),'player-minutes')
for c in('c18','c19','c20','c21'):print(c,round(sum(r[0] for r in rows if r[1]==c),1))
for r in sorted(rows,key=lambda r:-r[0]):print(round(r[0],1),*r[1:])
