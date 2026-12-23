"""Breaks and levels of the dig to the portal, and the pickaxe uses said along it."""
import re,sys
for n in sys.argv[1:]:
    tick=0;digs=[];cur=None;bud=[];level=None;after=[]
    for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: tick=int(k[1])
        if 'Sol' not in l: continue
        b=re.search(r'Sol dig budget: (\d+) uses for (\d+) levels',l)
        if b: bud.append((tick,int(b[1]),int(b[2])))
        if 'Sol dig down to the portal: begun' in l: cur=[tick,0,0]
        if cur and re.search(r'Sol native_break COMPLETED',l):
            cur[1]+=1
            if 'Dig down to the portal' in l or 'Aside from' in l: cur[2]+=1
        e=re.search(r'Sol dig down to the portal: from Y (-?\d+) to Y (-?\d+), ended (.{0,60})',l)
        if e and cur: digs.append((cur[0],tick,int(e[1]),int(e[2]),cur[1],cur[2],e[3])); cur=None
        if "at the portal's level" in l and 'ended' in l: level=tick
        if level and re.search(r'F-25c6k24b|with \d+ pickaxe|uses',l) and tick-level<1500: after.append(l.split('INFO]: ')[-1][:190].strip())
    lv=sum(d[2]-d[3] for d in digs if d[2]>d[3]); br=sum(d[4] for d in digs if d[2]>d[3])
    print(n,'digs',[(d[0],d[1],f'Y{d[2]}..{d[3]}',f'{d[4]} breaks') for d in digs],'| breaks a level %.2f'%(br/max(1,lv)),'| last budget',bud[-1] if bud else None,'|',list(dict.fromkeys(after))[:3])
