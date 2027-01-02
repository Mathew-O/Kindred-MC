import re,glob,json,collections,statistics as st
from ep import load
W={'dirt','cobblestone','cobbled_deepslate','stone','andesite','diorite','granite','tuff','coarse_dirt','netherrack'}; HARD=W-{'dirt','coarse_dirt','netherrack'}
N=0; stops=collections.Counter(); ends=collections.Counter(); B=[]; carr=[]; tot=0
for a in('za16','zb16','zc17r'):
  for f in sorted(glob.glob(a+'/*/*/console.txt')):
    s=f.split('/')[1]; L,tick=load(f)
    inv={}
    for g in glob.glob(f'{a}/{s}/*/replays/*/*/replay.json'):
        d=json.load(open(g))
        if 'nether' not in d['dimension']: continue
        inv.setdefault(d['player'],[]).append((d['tick'],sum(i['stack'].get('count',1) for i in d['inventory'] if i['stack']['id'][10:] in W),sum(i['stack'].get('count',1) for i in d['inventory'] if i['stack']['id'][10:] in HARD)))
    cur={}
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) (.*)',l)
        if not m: continue
        p,x=m[1],m[2]
        q=re.match(r'goal at (-?\d+) (-?\d+) (-?\d+): .* - (.*): bridge (\d+)',x)
        if q:
            key=q[4]; T=tick(i); c=cur.get(p)
            if c and c['key']==key and T-c['last']<200: c['n']=max(c['n'],int(q[5])); c['last']=T; c['asks']+=1
            else:
                c=cur[p]=dict(game=a[1:4]+s,p=p,t=T,last=T,key=key,n=int(q[5]),y=int(q[2]),drop=False,hit=0,fell='',asks=1); B.append(c)
        c=cur.get(p); T=tick(i)
        if c and T-c['last']<200:
            if 'keeps its crouch on its bridge' in x: c['drop']=True
            if 'hurt fast' in x: c['hit']+=1
            r=re.match(r'bridge stopped \((\w+)\): (\d+) placed.*ground (\w+)',x)
            if r: stops[r[1]]+=1; c['fell']=c['fell'] or (r[1] if r[1] in('hit','fell') else '')
            if x.startswith('died at'): c['died']=x[:90]
        # in Nether only
for c in B: pass
import pickle; pickle.dump(B,open('br37.pkl','wb'))
D=[c for c in B if c['drop']]
print('all bridge ways',len(B),'over an unsaved drop (line)',len(D)); print('stops',stops)
n=[c['n'] for c in D]; print('length asked: median',st.median(n),'max',max(n),'dist',sorted(collections.Counter(n).items()))
print('hit/fell',[ (c['game'],c['p'],c['t'],c['n'],c['fell'],c['hit'],c.get('died')) for c in D if c['fell'] or c['hit'] or c.get('died')])
print('hit/fell others',[ (c['game'],c['p'],c['t'],c['y'],c['n'],c['fell'],c['hit'],c.get('died')) for c in B if not c['drop'] and (c['fell'] or c.get('died'))])
