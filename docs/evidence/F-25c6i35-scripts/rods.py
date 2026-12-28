"""F-25c6i35: every line on a blaze rod in whole games' consoles, repeats left out. python3 -I rods.py DIR c18 c19 c20   (DIR/c20/SEED/SEED/console.txt)"""
import re,sys
S=sys.argv[1].rstrip('/')+'/'
for b in sys.argv[2:]:
    for g in ('101','202','20261030','303','31102026','404','505','606','707','8675309'):
        tick=0; last={}
        for n,l in enumerate(open(f'{S}{b}/{g}/{g}/console.txt',errors='replace'),1):
            m=re.search(r'at tick (\d+), the answer|\(tick (\d+)[,)]',l)
            if m: tick=int(m[1] or m[2])
            m=re.search(r'\]: (\w+) (.*)',l)
            if not m: continue
            p,t=m[1],m[2]
            if re.search(r'goal at .*blaze rod$',t,re.I) or 'minecraft:blaze_rod' in t and 'picked up' in t or re.search(r'blaze_rod|to the drop: pick up blaze rod|\[Pick up blaze rod\]',t) and 'raft' not in t:
                k=(p,re.sub(r'-?\d+','#',t)[:60])
                if last.get(p)==k: continue
                last[p]=k; print(b,g,n,'~'+str(tick),p,t[:200])
