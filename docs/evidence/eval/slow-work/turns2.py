from turns import *
import re
HON=re.compile(r'Branch mine|Cut through|Fish|Wait|wait|clear$|by hand|: clear|let what fal|settle|Pick up|furnace|Drop|obsidian|fill a bucket|Explore the cave|dig toward the lava')
INMAIN={'c17':{'F-25c4fp','F-25c4bi2','F-25c4gz','F-22c233'},'c18':set()}
def undo(K): return sum(1 for k in K if not HON.search(k))>=2
tot=collections.Counter();save=collections.Counter();G_=collections.defaultdict(set);by=collections.defaultdict(list)
for b,f in(('c17','c17rows.csv'),('c18','c18rows.csv')):
    for r in csv.DictReader(open(f)):
        T=int(float(r['tick']));mi=float(r['minutes']); L=[x for x in loops(goals(b,r['seed'],r['player']),T,T+int(mi*1200)) if undo(x[4])]; s=sum(x[1] for x in L)
        if not s: continue
        row=(r.get('row') or '').strip(); done=row in INMAIN[b]
        k='in main since' if done else 'a row' if row else 'no row'
        sv=sum(max(0,x[1]-600) for x in L); tot[b,k]+=s; save[b,k]+=sv; G_[b,k].add(r['seed'])
        by[b,k].append((round(s/1200,1),round(sv/1200,1),r['seed'],r['player'],T,r['cause'][:44],row,[k_[:44] for k_ in max(L,key=lambda x:x[1])[4]]))
for k in sorted(tot): print(k,'loop',round(tot[k]/1200,1),'over 30 s',round(save[k]/1200,1),'games',len(G_[k]),'windows',len(by[k]))
for k in sorted(by):
    if k[1]!='in main since':
        print('--',k); [print('  ',*x) for x in sorted(by[k],reverse=True)]
