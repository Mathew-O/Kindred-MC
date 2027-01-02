import re,glob,collections
S='/tmp/claude-0/s/972100221791/scratchpad/c14/con/'
RAW=('beef','porkchop','mutton','chicken','rabbit','cod','salmon')
T=collections.Counter(); hung=collections.Counter()
for f in sorted(glob.glob(S+'x-*.txt')):
    st={w:None for w in('Kindred','Echo','Sol')}
    def new(): return dict(f=0,coal=0,wood=0,raw=0,cook=0,bag=None)
    for w in st: st[w]=new()
    pend={}
    for l in open(f,errors='replace'):
        m=re.search(r'\]: (Kindred|Echo|Sol) (.*)',l)
        if not m: continue
        w,r=m.groups(); s=st[w]
        if r.startswith('died at'): st[w]=new(); pend.pop(w,None); continue
        p=re.match(r'picked up (\d+) minecraft:(\w+)',r)
        if p:
            n,i=int(p[1]),p[2]
            if i=='furnace': s['f']+=n
            elif i in('coal','charcoal'): s['coal']+=n
            elif i.endswith(('_log','_planks')): s['wood']+=n
            elif i in RAW: s['raw']+=n
            elif i.startswith('cooked_'): s['cook']+=n
        elif 'native_craft COMPLETED [Craft furnace]' in r: s['f']+=1
        elif 'native_craft COMPLETED [Craft' in r and 'planks]' in r: s['wood']+=4
        elif 'native_place COMPLETED [Place a furnace]' in r: s['f']=max(0,s['f']-1)
        elif r.startswith('native_eat COMPLETED'):
            T['meals']+=1; pend[w]=s['bag']
        b=re.match(r'food in the bag: (\d+) points, (\d+) items',r)
        if b:
            now=(int(b[1]),int(b[2])); was=s['bag']; s['bag']=now
            if w in pend:
                pend.pop(w)
                if was and was[1]>now[1]:
                    e=(was[0]-now[0])/(was[1]-now[1]); T['meals told']+=1
                    if e<=3 and s['raw']>0:
                        T['raw meals']+=1
                        if s['f']>0:
                            T['raw, furnace']+=1
                            if s['coal']>0: T['raw, furnace, coal picked up this life']+=1
                            if s['coal']>0 or s['wood']>0: T['raw, furnace, coal or wood this life']+=1
                    else: T['other meal %g'%round(e,1)]+=1
                else: T['meal with no drop told']+=1
for k,v in T.items(): print(v,k)
