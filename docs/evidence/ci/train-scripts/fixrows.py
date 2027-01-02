# fixrows.py ID...: the tracker in a stopped merge: theirs for the rows named, else the side that changed; new rows by ID order after their nearest smaller one of the same stem
import re,subprocess,sys
p='docs/feature-spec.md'; g=lambda s:subprocess.run(['git','show',s+':'+p],capture_output=True,text=True).stdout
P=re.compile(r'\| ([A-Z]+-[0-9][0-9a-z]*) \|'); I=lambda t:{m[1]:l for l in t.split('\n') if (m:=P.match(l))}
ours,theirs,base=g(':2'),g(':3'),g(':1'); o,t,b=I(ours),I(theirs),I(base); T=set(sys.argv[1:])
ch=[k for k in t if t[k]!=b.get(k)]; both=[k for k in ch if o.get(k)!=b.get(k) and o.get(k)!=t[k]]
assert set(both)==T,(both,T); assert not [k for k in b if k not in t]
rest=lambda s:[l for l in s.split('\n') if not P.match(l)]; assert rest(theirs)==rest(base),'words outside the rows'
L=[t[m[1]] if (m:=P.match(l)) and m[1] in ch else l for l in ours.split('\n')]
for k in ch:
    if k in o: continue
    s=re.match(r'(.*?)([0-9]+)([a-z]*)$',k); at=max(n for n,l in enumerate(L) if (m:=P.match(l)) and (q:=re.match(re.escape(s[1])+r'([0-9]+)[a-z0-9]*$',m[1])) and int(q[1])<=int(s[2]))
    L.insert(at+1,t[k])
open(p,'w').write('\n'.join(L)); print('rows',ch,'theirs over ours',both)
