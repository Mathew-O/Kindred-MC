import csv,re,glob,sys,math,json
from ep import load
D=[d for d in csv.DictReader(open('deaths.csv')) if d['life']=='1' and d['world']=='Nether']; C={}
arm={'A':'a16','B':'b16'}; W=int(sys.argv[1]); sel=set(sys.argv[2:])
for d in D:
    if sel and d['tick'] not in sel: continue
    k=(arm[d['batch']],d['seed'])
    if k not in C: C[k]=load(glob.glob(f'z{k[0]}/{k[1]}/*/console.txt')[0])
    L,tick=C[k]; p=d['player']; T=int(d['tick']); e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {T},' in l)
    cr=None;fort=None;portal=None;adv=None
    for i in range(e):
        l=L[i]
        if not l.startswith(p): continue
        if 'steps through the portal from overworld' in l:
            cr=tick(i); kit=re.search(r'health.*',l)[0][:130]
            for j in range(i,i+400):
                m=re.match(p+r' goal at (\S+) (\S+) (\S+):.*(Fortress|Blaze rods)',L[j])
                if m: portal=tuple(map(int,m.groups()[:3])); break
        if 'A Terrible Fortress' in l: adv=tick(i)
        if fort is None and re.search(r'goal at .*End: Blaze rods',l): fort=tick(i)
    at=tuple(int(d[c]) for c in 'xyz'); off=math.dist(at,portal) if portal else -1
    print(f"\n#### {d['batch']} {d['seed']} {p} {T} | {d['death']} | in {T-cr} ticks | {off:.0f} from where it came in {portal} | knew a fortress {'no' if fort is None else str(T-fort)+' before'} stood on {'no' if adv is None else T-adv} | trouble {d['ticks_of_trouble']} from hp {d['health_as_it_began']} | {kit}")
    if W:
        last=None;n=0
        for i in range(e+1):
            if tick(i)<T-W: continue
            l=L[i]
            if not re.match(r'(F-\S+:? )?'+p,l) or re.search('asked again|food floor|native_goto COMPL|route toward|record written|food in the bag|waypoint|native_swap|weapon held|does not go after|hunters sees|memory forgotten|native_(wait|break|bridge|stair|fight|retreat|attack|jump|place|eat) COMPL|replay|F-25c4er|lesson|light the way|leaves [0-9]|planned a way',l): continue
            k=re.sub(r'-?\d+(\.\d+)?','#',l)[:70]
            if k==last: n+=1; continue
            if n: print('     x',n)
            n=0; last=k; print('  ',tick(i)-T,l[len(p) if l.startswith(p) else 0:][:235])
