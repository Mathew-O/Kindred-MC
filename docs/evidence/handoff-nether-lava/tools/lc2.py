import sys, os, collections, glob
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dc_main as dc
root, scene = sys.argv[1], sys.argv[2]
for x in sorted(glob.glob(f"{root}/*/run-*/results-*.xml")):
    r = dc.actual(x)
    if r is None: continue
    for sc, rec, msg, n in r[1]:
        if sc == scene:
            print(x.split('/')[1], os.path.basename(x), dc.kind(msg) if msg else 'NONE', n, (msg or '')[:70])
