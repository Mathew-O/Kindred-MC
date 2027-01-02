import re,sys,math
for f in sys.argv[1:]:
    L=[l for l in open(f,errors='replace') if 'Undercroft' in l]; pos=[];cut=0;v=''
    k=max([i for i,l in enumerate(L) if 'Life look (Undercroft)' in l] or [len(L)]); a=max([i for i,l in enumerate(L[:k]) if 'Allocated Undercroft' in l] or [0]); L=L[a:k+1]
    for l in L:
        m=re.search(r'Undercroft goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if m: pos.append((int(m[1]),int(m[2]),int(m[3]),m[4]))
        if 'Cut through' in l and 'COMPLETED' in l: cut+=1
        m=re.search(r'Life look \(Undercroft\): (.*?), \d+ points, (\d+) blocks out',l)
        if m: v=m[0][:90]
    if not pos: continue
    x0,y0,z0=pos[0][:3]; surf=[p for p in pos if p[1]>=y0+10]
    print(f.split('/')[-1],'|',v,'| farthest across, any label',round(max(math.hypot(p[0]-x0,p[2]-z0) for p in pos)),'| up top',round(max([math.hypot(p[0]-x0,p[2]-z0) for p in surf] or [0])),'| cuts',cut)
