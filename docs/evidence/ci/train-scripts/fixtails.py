# fixtails.py ID...: in a stopped merge, rows both changed: ours, with the tail their status cell adds to the base's put at the end of ours; the rest by side
import re,subprocess,sys
p='docs/feature-spec.md'; g=lambda s:subprocess.run(['git','show',s+':'+p],capture_output=True,text=True).stdout
P=re.compile(r'\| ([A-Z]+-[0-9][0-9a-z]*) \|'); I=lambda t:{m[1]:l for l in t.split('\n') if (m:=P.match(l))}
ours,theirs,base=g(':2'),g(':3'),g(':1'); o,t,b=I(ours),I(theirs),I(base)
ch=[k for k in t if t[k]!=b.get(k)]; both=[k for k in ch if o.get(k)!=b.get(k) and o.get(k)!=t[k]]; K={a[5:] for a in sys.argv[1:] if a.startswith('ours:')}; assert set(both)==K|{a for a in sys.argv[1:] if ':' not in a},both
assert not [k for k in ch if k not in b] and not [k for k in b if k not in t]
new={k:t[k] for k in ch}
for k in both:
    if k in K: new[k]=o[k]; print(k,'ours kept'); continue
    B,O,T=(x[k].split(' | ') for x in (b,o,t)); assert B[2:]==T[2:] and B[1].endswith(')') and T[1].startswith(B[1][:-1]) and T[1].endswith(')') and O[1].endswith(')'),k
    O[1]=O[1][:-1]+T[1][len(B[1])-1:]; new[k]=' | '.join(O); print(k,O[1][-260:])
open(p,'w').write('\n'.join(new[m[1]] if (m:=P.match(l)) and m[1] in new else l for l in ours.split('\n')))
