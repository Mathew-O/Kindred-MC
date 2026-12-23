"""Iron since the last respawn, at each crossing after a death. gear.py <console>..."""
import sys
from rod import *
IR=re.compile(r'picked up (\d+) minecraft:(raw_iron|iron_ingot|iron_\w+|shield)\b')
for f in sys.argv[1:]:
    L=load(f)
    for v in visits(f):
        w=v['who'];tk=v['tkf']
        r=[i for i in range(v['line']) if L[i].startswith('[') and f'{w} respawned at' in L[i]]
        if not r: continue
        a=r[-1]; c=Counter(); made=Counter(); ore=None; stage=Counter(); prev=None
        for i in range(a,v['line']):
            l=L[i]
            if w not in l: continue
            m=IR.search(l)
            if m and f'{w} picked up' in l: c[m[2]]+=int(m[1])
            m=re.search(w+r' native_craft COMPLETED \[Craft (iron [a-z ]+|shield)',l)
            if m: made[m[1]]+=1
            m=re.search(w+r' native_(?:smelt|collect|take)\w* COMPLETED \[(.*?iron.*?)\]',l)
            if m: made['smelt: '+m[1][:30]]+=1
            m=re.search(w+r' goal at .*?: (.*)',l)
            if m:
                g=m[1]; s=re.match(r'(End: )?(\w+[a-z ]*):',g); s=s[0] if s else g[:12]
                if prev: stage[prev[1]]+=tk(i)-tk(prev[0])
                prev=(i,s)
        print(v['seed'],w,v['n'],'after',v['tick']-tk(a),'| iron',dict(c),'| made',dict(made),'|',stage.most_common(3))
