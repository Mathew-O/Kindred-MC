import sys, os, collections, glob, re
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dc_main as dc
root=sys.argv[1]; scenes={sys.argv[i]:sys.argv[i+1] for i in range(2,len(sys.argv),2)}
meta={l.split('\t')[0]:l.rstrip().split('\t') for l in open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'gates.tsv'))}
meta['50699725093']=['','2026-12-21T00:16:19Z']
tab=collections.defaultdict(collections.Counter)
for lg in sorted(glob.glob(f"{root}/*/run-*/results-*.log.gz")):
    g=lg.split('/')[-3]; t=meta[g][1]
    era='A' if t<'2026-12-21T06' else 'B' if t<'2026-12-21T18' else 'C' if t<'2026-12-22T00:5' else 'D'
    lines=dc.read_lines(lg)
    for sc,pl in scenes.items():
        idx=[i for i,l in enumerate(lines) if f"Corpus scene {sc} placed" in l]
        if not idx: continue
        i0=idx[0]; died=None; h1=False
        for l in lines[i0:i0+20000]:
            if pl not in l: continue
            if "fights it where it stands (F-25c6h1)" in l: h1=True
            m=dc.DIED.search(l)
            if m and m.group(1)==pl: died=dc.kind(m.group(2)); break
            if "Corpus scene" in l and "placed" in l and sc not in l: pass
        tab[(sc[-5:],era)][(('h1' if h1 else '--'),died or 'none')]+=1
for k in sorted(tab): print(k, dict(tab[k]))
