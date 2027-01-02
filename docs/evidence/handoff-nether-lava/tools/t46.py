import sys; sys.path.insert(0,'.')
from spans import spans
D={}
for t in 'GH':
    for i in range(1,7):
        try: r=spans(f'runs/k{t}{i}_1.log')
        except Exception as e: print('no',t,i,e); continue
        for n,v in r.items(): D.setdefault((i,n),{})[t]=v
import statistics as st
B=[(d['G']/max(d['H'],1),d['G'],d['H'],k) for k,d in D.items() if len(d)==2]
print(len(D),'players',len(B),'on both; median ratio',round(st.median(b[0] for b in B),3),'sum',round(sum(b[1] for b in B)),round(sum(b[2] for b in B)))
for b in sorted(B,reverse=True):
    if b[0]>2 and b[1]-b[2]>60: print('SLOWER',[round(x,1) if isinstance(x,float) else x for x in b])
for b in sorted(B):
    if b[0]<.5 and b[2]-b[1]>60: print('faster',[round(x,1) if isinstance(x,float) else x for x in b])
