exec(open('more.py').read().split("print('--- no pickaxe")[0])
X=[r for r in rows if not r['pk'] and craft(r)[0]]; print('==A',len(X))
for r in X:
    L,tick=load('d',r['b'],r['s']); n=next(i for i,l in enumerate(L) if l.startswith(r['p']+' died at') and f"(tick {r['T']}," in l)
    pd=max([i for i,l in enumerate(L[:n]) if l.startswith(r['p']+' died at')],default=0)
    w=[];k=[]
    for i in range(pd,n):
        l=L[i]
        if not re.search(r'\b'+r['p']+r'\b',l[:60]): continue
        if re.search(r'picked up .*(_log|_planks|stick|cobble)|COMPLETED \[(Craft|Make|Ready).*(stick|plank)',l) : w.append((tick(i)-r['T'],l[:110]))
        if re.search(r'pickaxe',l) and not re.search('leaves the|no pickaxe yet',l): k.append((tick(i)-r['T'],l[:150]))
    ww=[x for x in w if not 'cobble' in x[1]]
    print('\n#',r['b'],r['s'],r['p'],r['T'],r['c0'],craft(r)[1],'since death',tick(n)-tick(pd) if pd else None,'errand',r['sets'][-1][0]-r['T'] if r['sets'] else None)
    print('  last wood/stick:',ww[-3:]); print('  last cobble:',[x for x in w if 'cobble' in x[1]][-1:]); print('  pickaxe:',k[-3:])
