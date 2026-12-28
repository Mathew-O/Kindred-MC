"""Each turn of the fortress search for "no way on" (F-25c6v4): noway.py find ROWS.json WORKDIR RUN ... writes WORKDIR/SEED.nw; then `java NoWay SEED.bin SEED.nw SEED.nwo` for each seed (with Ground.java); then noway.py read WORKDIR."""
import glob,os,sys,re,json,collections
sys.dont_write_bytecode=True
sys.path[:0]=[os.path.dirname(os.path.abspath(__file__))]
import search as Q

def find(ROWS,W,RUNS):
  rows={(r['batch'],r['seed'],r['player'],r['began']):r for r in json.load(open(ROWS)) if not r['short']}
  N=[]; before=collections.Counter(); after=collections.Counter(); ex=collections.defaultdict(list)
  for run in RUNS:
    b=os.path.basename(run.rstrip('/'))
    for g in Q.games([run]):
      for t in g.trips:
        r=rows.get((b,g.seed,t['player'],t['began']))
        if not r: continue
        ev=[(u,x,i) for u,x,i in g.own[t['player']] if t['began']<=u<=t['began']+r['ticks']]
        for j,(u,x,i) in enumerate(ev):
          m=re.match(r' its way (\w+) ended, no way on, at (-?\d+), (-?\d+), (-?\d+): takes (\w+); (.*)',x)
          if not m: continue
          pre=[(u-v,re.sub(r'-?\d+(\.\d+)?','N',y)[:120],y) for v,y,_ in ev[max(0,j-14):j] if u-v<=40]
          nxt=next((y for v,y,_ in ev[j+1:j+12] if ' goal at' in y),'')
          lastgoal=next((y for v,y,_ in reversed(ev[:j]) if ' goal at' in y),'')
          fut=next((y for v,y,_ in reversed(ev[max(0,j-60):j]) if 'route toward' in y and 'futile' in y and u-v<=400),'')
          N.append(dict(trip='/'.join(map(str,(b,g.seed,t['player'],t['began']))),seed=g.seed,t=u-t['began'],way=m[1],p=[int(m[2]),int(m[3]),int(m[4])],takes=m[5],next=nxt[:200],last=lastgoal[:200],pre=[y[:260] for _,_,y in pre],fut=fut[:300]))
          for k in {z for _,z,_ in pre}: before[k]+=1
  json.dump(N,open(W+'nw.json','w')); print(len(N))

  T={'/'.join(map(str,(r['batch'],r['seed'],r['player'],r['began']))):r for r in json.load(open(ROWS)) if not r['short']}
  by=collections.defaultdict(list); out=collections.defaultdict(list)
  for i,n in enumerate(N): by[n['trip']].append((i,n))
  for k,v in by.items():
    p=sorted((u,q) for u,q in T[k]['path']); j=0; port=T[k]['portal'].split()
    for i,n in v:
      while j<len(p) and p[j][0]<=n['t']: out[n['seed']].append('P|%s|%d|%d|%d'%(k,*p[j][1])); j+=1
      out[n['seed']].append('N|%d|%d|%d|%d|%s|%s|%s'%(i,*n['p'],n['way'],port[0],port[2]))
  for s,l in out.items(): open(W+'%s.nw'%s,'w').write('\n'.join(l)+'\n')


def read(W):
  N=json.load(open(W+'nw.json'))
  O={}
  for f in glob.glob(W+'*.nwo'):
    for l in open(f):
      a=l.strip().split('|'); O[int(a[0])]=dict(foot=a[1]=='true',col=int(a[2]),tun=a[3],r64=a[4],r0=a[5],any=int(a[6]),new=int(a[7]),cost=int(a[8]),n=int(a[9]),unseen=int(a[10]))
  box=lambda n:'Look round' in n['next'] or any('Look round for a way on' in y for y in n['pre'])
  for nm,I in(('all',range(len(N))),('boxed',[i for i in range(len(N)) if box(N[i])]),('real turns',[i for i in range(len(N)) if not box(N[i])])):
    I=list(I); L=len(I); print('\n##',nm,L,'trips',len({N[i]['trip'] for i in I}))
    print(' columns have a stand',sum(O[i]['col'] for i in I)/L); 
    for k in('tun','r64','r0'): print(' ',k,[(a,b,round(b/L,2)) for a,b in collections.Counter(O[i][k] for i in I).most_common(12)])
    print('  in sight, farther by 16: any',round(sum(O[i]['any']>=16 for i in I)/L,3),'not walked',sum(O[i]['new']>=16 for i in I),round(sum(O[i]['new']>=16 for i in I)/L,3),'a walk there unseen or not',round(sum(O[i]['unseen']>=16 for i in I)/L,3),'flood<=30',round(sum(O[i]['n']<=30 for i in I)/L,3))
    print('  no floor under it',sum(not O[i]['foot'] for i in I))
    if nm=='real turns':
      print(collections.Counter((O[i]['tun'].split(':')[0] if 'gives' not in O[i]['tun'] else O[i]['tun'],O[i]['r64'].split(';')[0]) for i in I).most_common(24))
      for s in sorted({N[i]['seed'] for i in I}): J=[i for i in I if N[i]['seed']==s]; print(s,len(J),round(sum(O[i]['new']>=16 for i in J)/len(J),2))


if sys.argv[1]=='find': find(sys.argv[2],sys.argv[3].rstrip('/')+'/',sys.argv[4:])
else: read(sys.argv[2].rstrip('/')+'/')
