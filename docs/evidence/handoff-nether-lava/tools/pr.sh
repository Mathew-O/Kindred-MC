#!/bin/bash
# pr.sh LOG... : each play of the 606 portal trial in a line
python3 - "$@" <<'P'
import re,sys
for f in sys.argv[1:]:
    L=[l.split('(Kindred) ',1)[1] for l in open(f,errors='replace') if '(Kindred) ' in l]; n='R9e56b4c_1'
    P=[l for l in L if n in l[:60]]
    fs=[l for l in P if 'fight starts with enderman' in l]; lava=[l for l in P if re.search(r'hazard spell at.*(in lava at|lava at its feet|feet lava)|hurt fast.*by [^;]*lava|alight out of the lava',l)]
    un=sum('leaves the enderman alone' in l for l in P); held=sum('F-25c6n41' in l for l in P); nh=sum('F-25c6n40' in l for l in P)
    died=[l for l in P if ' died at' in l]; seen=[l for l in L if 'the enderman put at' in l]
    out=[l for l in P if 'over the block in the lava' in l]; g=[l for l in P if ' goal at' in l]; home=[l for l in P if 'steps through the portal' in l]
    print(f.split('/')[-1][:-4],'seen',seen[-1].split('seen ')[-1].strip() if seen else '-','fights',len(fs),'givenup',un,'LAVA' if lava else 'dry','n40',nh,'n41',held,'out' if out else 'stays','home' if home else '-','pearl' if any('ender_pearl' in l or 'ender pearl' in l.lower() for l in P if 'icked up' in l) else '-','DIED '+died[0].split(n)[2].strip()[:40] if died else 'alive','|',g[-1].split(': ',1)[1][:70].strip() if g else '')
P
