"""Rounds of the two shapes of F-25c4eo7 by player, ten games. A run: the same end again within 1,500 ticks, three rounds or more; its minutes from the first to the last."""
import re
from collections import defaultdict
S='runs/'  # the ten consoles of each card: c18/<seed>/latest.log, c19/e40-seed-<seed>-1/<seed>/latest.log
def logs(w):
    for s in '101 202 303 404 505 606 707 8675309 20261030 31102026'.split():
        yield s,(S+f'c19/e40-seed-{s}-1/{s}/latest.log' if w=='e40c19' else S+f'c18/{s}/latest.log')
one=re.compile(r'F-25c4eo: (\w+) at (.*?) turns back, no air seen ahead on its way under water to (-?\d+), (-?\d+), (-?\d+)')
two=re.compile(r'F-25c4eo: (\w+) at (.*?) dives, (\d+) blocks down on its way to its next air at (-?\d+), (-?\d+), (-?\d+).*does not get there')
tk=re.compile(r'\(tick (\d{3,6})\)|at tick (\d{3,6})')
for w in ('e40c18','e40c19'):
    for name,rx in(('first: turns back from the same air',one),('second: dives on an unfinished way',two)):
        tot=0;rows=[]
        for seed,f in logs(w):
            t=0;E=defaultdict(list)
            for l in open(f,errors='replace'):
                for m in tk.finditer(l):
                    v=int(m[1] or m[2])
                    if t<=v<t+20000:t=v
                m=rx.search(l)
                if m:E[m[1]].append((t,tuple(map(int,m.groups()[-3:]))))
            for who,ev in E.items():
                runs=[[]]
                for t0,c in ev:
                    r=runs[-1]
                    if r and (t0-r[-1][0]>1500 or max(abs(a-b) for a,b in zip(c,r[-1][1]))>3):runs.append([]);r=runs[-1]
                    r.append((t0,c))
                for r in runs:
                    if len(r)>=3:mins=(r[-1][0]-r[0][0])/1200;tot+=mins;rows.append((round(mins,1),seed,who,r[0][0],r[-1][0],len(r),r[0][1]))
        print('==',w,name,'| player-minutes',round(tot,1),'in',len(rows),'runs of',len({(r[1],r[2]) for r in rows}),'players')
        for r in sorted(rows,reverse=True)[:8]:print('   ',r)
