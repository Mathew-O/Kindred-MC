"""Digs down to the portal dropped at 12 to 13 across within a block of their start, and what the player did next (F-25c6k25 section 6).
Run it from a checkout that has tools/eval/stuck_by_change.py (#1020), beside folders t72c, t73 and t74, one folder a seed in each."""
import sys,re,collections; sys.path[:0]=['tools/eval','docs/evidence/eval/e40c15']
import stuck_by_change as T, causes as C
from pathlib import Path
B=re.compile(r'^(\w+) dig down to the portal: begun at (-?\d+), (-?\d+), (-?\d+), the portal at .*?, (\d+) below and ([\d.]+) across'); E=re.compile(r'^(\w+) dig down to the portal: from Y (-?\d+) to Y (-?\d+), ended (.*?) \(F')
PG=re.compile(r'portal|find another way|no progress here')
rows=[]
for run in('t72c','t73','t74'):
  for d in sorted(Path(run).iterdir()):
    if not (d/'eval-result.json').exists(): continue
    for n,p in T.players(d).items():
        L=[(t,x) for t,x in p.lines if x.startswith(n+' dig down to the portal: ')]
        digs=[];cur=None
        for t,x in L:
            m=B.match(x)
            if m: cur=[t,None,int(m[3]),None,'',float(m[6]),int(m[5])]; digs.append(cur); continue
            m=E.match(x)
            if m and cur and cur[1] is None: cur[1]=t; cur[3]=int(m[3]); cur[4]=m[4]
        for i,g in enumerate(digs):
            if g[1] is None or not re.match(r'left the descent: 1[23]\.\d across',g[4]) or g[2]-g[3]>1: continue
            a=g[1]; ends=[(p.total,'run ends')]
            ends+=[(x,'died') for x in p.deaths if x>a][:1]
            for k in digs[i+1:]:
                kept=k[1] is None or k[2]-k[3]>=3
                if kept: ends.append((k[0],f'digs again, from Y {k[2]} to {k[3]} ({k[4][:40]})')); break
            G=[q for q in p.goals if q[0]>=a]; last=a
            for t,at,w in G:
                if not w.startswith('End: Nether') : 
                    ends.append((t,'stage: '+w[:50])); break
                if PG.search(w.split(' - ')[-1]) or 'no way on' in w or 'no progress' in w: last=t
                elif t-last>3600: ends.append((last,'left it for: '+w[:70])); break
            e,why=min(ends); q=C.Piece(p,a,e) if e>a else None
            top=collections.Counter()
            for w,v in (q.time.items() if q else []): top[re.sub(r'(clear|toward|at) -?\d.*','',re.sub(r'^End: Nether: ','',w)).split(' (tried')[0][:58]]+=v
            nt,tt=T.turns([z for z in p.goals if a<=z[0]<=e],r'- Walk to the portal|Climb to find another way',r'- Make a way to the portal|Climb to find another way:') if q else (0,0)
            n2,t2=T.turns([z for z in p.goals if a<=z[0]<=e],r'- Walk to the portal',r'- Make a way to the portal'); n3,t3=T.turns([z for z in p.goals if a<=z[0]<=e],r'Climb to find another way',r'Walk to the portal|Make a way to the portal')
            built=(n2>=6 or n3>=6)
            rows.append((run,d.name,n,round(a),(e-a)/1200,why,n2,n3,built,'',g[5],top.most_common(3)))
for r in rows: print(*r[:4],f'{r[4]:.1f}',r[5],'| walk/made',r[6],'climb',r[7],'BUILT' if r[8] else '-',r[9],'\n     ',' ; '.join(f'{k} {v/1200:.1f}' for k,v in r[11]))
print(len(rows),'sum',sum(r[4] for r in rows),'not built',sum(r[4] for r in rows if not r[8]),{(r[0],r[1],r[2]) for r in rows if not r[8] and r[4]>.2})
u=0
by=collections.defaultdict(list)
for r in rows: by[r[:3]].append((r[3],r[3]+r[4]*1200))
for v in by.values():
    last=-1
    for a,b in sorted(v): u+=max(0,b-max(a,last)); last=max(last,b)
print('union',u/1200,'players',len(by))
