"""F-25c6n49: each time a player in the Nether has no pickaxe left. usage: spells.py [-v] BATCH=DIR ...   (DIR/SEED/SEED/{console.txt,replays})
Uses are told at each crossing, taken down by blocks dug and set right at each recording; table and wood are reckoned from pick-ups, crafts and placements, and set right there too."""
import re,sys,glob,json,bisect,os,collections,math
C=collections.Counter; NAMES=('Kindred','Sol','Echo'); USE={'wooden':59,'stone':131,'iron':250,'diamond':1561,'golden':32,'netherite':2031}
V='-v' in sys.argv; OUT=[]; TAB=C(); LEFT=[]
def inv(j):
    i=C(); u=0
    for e in j['inventory']:
        n=e['stack']['id'][10:]; c=e['stack'].get('count',1); i[n]+=c
        if n.endswith('_pickaxe'):
            d=str(e['stack']); m=re.search(r"minecraft:damage'?\"?: ?(\d+)",d); u+=USE[n.split('_')[0]]-(int(m[1]) if m else 0)
    return i,u
def wood(i): return sum(v for k,v in i.items() if k.endswith('_planks')),sum(v for k,v in i.items() if re.search('_(log|stem|wood|hyphae)$',k))
for a in [x for x in sys.argv[1:] if '=' in x]:
  b,d=a.split('=')
  for f in sorted(glob.glob(d+'/*/*/console.txt')):
    s=f.split('/')[-2]; L=[re.sub(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?','',l.rstrip('\n')) for l in open(f,errors='replace')]; at=[];tk=[]
    for i,l in enumerate(L):
        m=re.search(r'asked again at tick (\d+)',l) or re.search(r' died at .*\(tick (\d+)',l)
        if m and (not tk or int(m[1])>=tk[-1]): at.append(i); tk.append(int(m[1]))
    def tick(i):
        k=bisect.bisect(at,i)
        return tk[0] if k==0 else tk[-1] if k==len(at) else int(tk[k-1]+(tk[k]-tk[k-1])*(i-at[k-1])/max(1,at[k]-at[k-1]))
    for p in NAMES:
      sn=[]
      for r in glob.glob(os.path.dirname(f)+'/replays/*/%s-*/replay.json'%p):
        j=json.load(open(r))
        if j['kind']!='respawn' and j['inventory']: sn.append((j['tick'],)+inv(j)+(j['kind'],))
      sn.sort(key=lambda x:x[0]); own=[(tick(i),l) for i,l in enumerate(L) if re.search(r'\b%s\b'%p,l[:70])]
      uses=0; table=0; pl=lo=st=0; w='o'; pos=(0,0,0); sp=None; cross=None; tabs=[]; brk=None; got=-999
      def begin(t,how):
        global sp
      def close(t,how):
        nonlocal_=None
      for k,(t,l) in enumerate(own):
        while sn and sn[0][0]<=t:
          T,i,u,kind=sn.pop(0); uses=u; table=i['crafting_table']; pl,lo=wood(i); st=i['stick']
          if sp and u==0: sp['seen']=1; sp.setdefault('bag',(T,table,pl,lo,st,sum(i[x] for x in('cobblestone','blackstone','cobbled_deepslate'))))
          if sp and u>0: OUT.append(dict(sp,end=T,what='had one after all')); sp=None
          if not sp and u==0 and w=='n': sp=dict(b=b,s=s,p=p,t=T,how='a recording',at=pos,cross=cross,seen=1,bag=(T,table,pl,lo,st,sum(i[x] for x in('cobblestone','blackstone','cobbled_deepslate'))),track=[(T,pos)],rk=(table,pl,lo,st))
        if (m:=re.search(r'goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',l)):
          pos=tuple(map(int,m.groups()[:3]))
          if sp: sp['track'].append((t,pos)); sp['goals'][re.sub(r'-?\d+','N',re.sub(r' \(tried.*','',m[4])).split(' - ')[-1].split(':')[0]]+=1 if 'goals' in sp else 0
        if sp is not None and 'goals' not in sp: sp['goals']=C()
        new=None
        if (m:=re.match(p+r' steps through the portal from (\w+): .*?pickaxes ([^(]*?), shield|'+p+r' steps through the portal from (\w+)',l)):
          frm=m[1] or m[3]; ps=re.findall(r'(\w+) (\d+)',m[2] or ''); u=sum(int(x) for _,x in ps)
          if sp: OUT.append(dict(sp,end=t,what='home without')); sp=None
          w='n' if frm=='overworld' else 'o'
          if m[2] is not None: uses=u
          if w=='n':
            cross=dict(t=t,uses=uses,table=table,pl=pl,lo=lo,st=st,near=min([abs(x[0]-t) for x in sn[:1]] or [None],key=lambda q:q or 0))
            if uses==0: new='crossed without'
        elif re.match(p+r' died at ',l):
          if sp: OUT.append(dict(sp,end=t,what='died',line=l[:170])); sp=None
          uses=table=pl=lo=st=0; w='o'
        elif (m:=re.match(p+r' picked up (\d+) minecraft:(\w+)',l)):
          n=int(m[1]);x=m[2]
          if x=='crafting_table':
            table+=n
            got=t; brk=None
          elif x.endswith('_planks'): pl+=n
          elif re.search('_(log|stem|wood|hyphae)$',x): lo+=n
          elif x=='stick': st+=n
          elif x.endswith('_pickaxe'): uses+=USE[x.split('_')[0]]//2
        elif (m:=re.search(r'native_craft COMPLETED \[Craft ([^\]]*)\]',l)):
          x=m[1]
          if x.endswith('planks'):
            if lo>0: lo-=1
            pl+=4
          elif x=='stick': pl=max(0,pl-2); st+=4
          elif x=='crafting table': pl=max(0,pl-4); table+=1
          elif x.endswith('pickaxe'):
            st=max(0,st-2); pl=max(0,pl-3) if 'wood' in x else pl; uses+=USE[x.split()[0]]
            if sp: OUT.append(dict(sp,end=t,what='made one')); sp=None
          elif x.endswith('sword'): st=max(0,st-1); pl=max(0,pl-2) if 'wood' in x else pl
          elif x=='torch': st=max(0,st-1)
          elif x=='shield': pl=max(0,pl-6)
          elif x.endswith(' bed'): pl=max(0,pl-3)
          elif x.endswith(' boat'): pl=max(0,pl-5)
        elif 'native_place COMPLETED [Place a crafting table]' in l: table=max(0,table-1); TAB[b,'set down']+=1
        elif re.search(r'native_break COMPLETED \[(Pick up the crafting table|Take its table)',l): brk=(t,pos,w) if t-got>100 else None; TAB[b,'broken']+=1
        elif 'native_break COMPLETED' in l and 'by hand' not in l and uses>0 and 'log' not in l:
          uses-=1
          if uses<=0 and w=='n' and not sp: new='worn out, by reckoning'
          uses=max(uses,0)
        elif re.search(r'none held|, no pickaxe:|no pickaxe and no makings|in hand: no pickaxe',l) and w=='n':
          uses=0
          if sp: sp['seen']=1
          else: new='its own line'
        if brk and t-brk[0]>1200:
          TAB[b,'not picked up in 1,200 ticks']+=1; LEFT.append((b,s,p)+brk); brk=None
        if new and not sp and w=='n': sp=dict(b=b,s=s,p=p,t=t,how=new,at=pos,cross=cross,seen=int('line' in new or 'without' in new),track=[(t,pos)],goals=C(),rk=(table,pl,lo,st))
      if sp: OUT.append(dict(sp,end=own[-1][0],what='to the end of the game'))
def still(tr,end):
    best=(0,None); i=0
    for i,(t,q) in enumerate(tr):
        e=next((T for T,Q in tr[i+1:] if math.dist(Q,q)>8),end)
        if e-t>best[0]: best=(e-t,q,t)
    return best
json.dump([{k:(dict(v) if isinstance(v,C) else v) for k,v in o.items() if k!='track'}|dict(still=still(o['track'],o['end'])) for o in OUT],open('spells.json','w'))
real=[o for o in OUT if o['what']!='had one after all']
print('spells',len(OUT),'had one after all',len(OUT)-len(real),'left',len(real),'seen by a recording or a line',sum(o['seen'] for o in real))
print(TAB); print('left lying',len(LEFT),C((x[0],x[-1]) for x in LEFT)); json.dump(LEFT,open('left.json','w'))
