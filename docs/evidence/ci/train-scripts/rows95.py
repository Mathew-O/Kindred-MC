# rows95.py: the tracker in a stopped merge of train 95: a row both sides changed takes its final form below; else the side that changed; new rows in ID order
import re,subprocess
p='docs/feature-spec.md'; g=lambda s:subprocess.run(['git','show',s+':'+p],capture_output=True,text=True).stdout
P=re.compile(r'\| ([A-Z]+-[0-9][0-9a-z]*) \|'); I=lambda t:{m[1]:l for l in t.split('\n') if (m:=P.match(l))}
H={'1259':'ab7ecc41','1260':'bfa7f666','1261':'0d8919ec','1262':'b3af9c17','1263':'45bb51da','1264':'812e4d64','1255':'b270585d','94':'0aa6ee9e'}; C={}
def row(k,r):
    if k not in C: C[k]=I(g(H[k]))
    return C[k][r]
def status(k,r): return row(k,r).split(' | ')[1]
def tail(r):
    s=status('1261',r); i=s.rindex('; e40c21'); return s[i:]
def withtail(k,r):
    c=row(k,r).split(' | '); assert c[1].endswith(')') and 'e40c21' not in c[1]; c[1]=c[1][:-1]+tail(r); return ' | '.join(c)
F={'F-25c4ea2':'1263','F-25c4ea9':'1264','F-25c4eh':'1263','F-25c4hz':'1263','F-22c266':'1263','F-25c6i35a':'1264','F-25c4hx':'1259','F-25c6k52':'1259','F-25c4ib':'1259','F-25c4ia':'1255','F-25c6n36':'1262','F-25c6p24':'1255','F-25c6i17i':'1264'}
T={'F-22c242':'1260','F-25c4eo7':'94','F-25c6n31':'1260','F-25c6n32':'94'}
final=lambda r: row(F[r],r) if r in F else withtail(T[r],r)
ours,theirs,base=g(':2'),g(':3'),g(':1'); o,t,b=I(ours),I(theirs),I(base)
ch=[k for k in t if t[k]!=b.get(k)]; both=[k for k in ch if o.get(k)!=b.get(k) and o.get(k)!=t[k]]
bad=[k for k in both if k not in F and k not in T]; assert not bad,bad; assert not [k for k in b if k not in t]
rest=lambda s:[l for l in s.split('\n') if not P.match(l)]; assert rest(theirs)==rest(base),'words outside the rows'
new={k:(final(k) if k in both else t[k]) for k in ch}
L=[new[m[1]] if (m:=P.match(l)) and m[1] in new else l for l in ours.split('\n')]
K=lambda k:[(int(x),'') if x.isdigit() else (-1,x) for x in re.findall(r'\d+|[a-z]+|[A-Z]+-',k)]
for k in ch:
    if k in o: continue
    s=re.match(r'([A-Z]+-\d+)',k)[1]; at=[n for n,l in enumerate(L) if (m:=P.match(l)) and m[1].startswith(s) and not m[1][len(s):len(s)+1].isdigit() and K(m[1])<K(k)]
    L.insert(max(at)+1,new[k])
open(p,'w').write('\n'.join(L)); print('changed',len(ch),'both',both,'new',[k for k in ch if k not in o])
