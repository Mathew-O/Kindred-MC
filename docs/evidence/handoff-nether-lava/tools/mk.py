import sys, os, gzip
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dc_main as dc
scenes=open(sys.argv[1]).read().split()
for lg in sys.argv[2:]:
    lines=dc.read_lines(lg)
    pl=[(i,m.group(1),int(m.group(2)),int(m.group(4))) for i,l in enumerate(lines) for m in [dc.PLACED.search(l)] if m]
    lo=[(i,m.group(1),float(m.group(2)),float(m.group(4))) for i,l in enumerate(lines) for m in [dc.LOGIN.search(l)] if m]
    for n,(i,sc,x,z) in enumerate(pl):
        if sc not in scenes: continue
        later=[p for p in pl[n+1:] if abs(p[2]-x)<dc.NEAR and abs(p[3]-z)<dc.NEAR]
        until=later[0][0] if later else len(lines)
        names={nm for (j,nm,lx,lz) in lo if i<j<until and abs(lx-x)<dc.NEAR and abs(lz-z)<dc.NEAR}
        hits=[l for l in lines[i:until] if 'F-25c6h1' in l and any(nm in l for nm in names)]
        print(os.path.basename(lg), sc, sorted(names), len(hits))
