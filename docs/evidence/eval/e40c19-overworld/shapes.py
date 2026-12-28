# e40c18 against e40c19, Overworld deaths: shapes, a Poisson split by Overworld player-hours (expo.py), the hungry ones'
# rows (F-25c4gc rule a, F-25c4gh), and the deaths no row reaches. Run in this folder.
import csv,collections,re
from math import comb
A=list(csv.DictReader(open('e40c18-deaths.csv')))+list(csv.DictReader(open('e40c19-deaths.csv')))
ow=[r for r in A if r['world']=='Overworld']; B=('e40c18','e40c19'); HOURS={'e40c18':113.2,'e40c19':109.7}
print({b:sum(r['batch']==b for r in A) for b in B},{b:sum(r['batch']==b for r in ow) for b in B})
sh=collections.Counter((r['batch'],r['shape_if_not_reached'] or 'reached: '+r['reached_by']) for r in ow)
for s in sorted({k[1] for k in sh},key=lambda s:-(sh['e40c18',s]+sh['e40c19',s])): print(sh['e40c18',s],sh['e40c19',s],s)
def low(a,b):  # one-sided: b this low or lower, given a+b and the hours
    n=a+b; q=HOURS['e40c19']/sum(HOURS.values()); return sum(comb(n,k)*q**k*(1-q)**(n-k) for k in range(b+1))
hun=lambda r:'too hungry' in r['shape_if_not_reached']
c={b:(sum(r['batch']==b for r in ow),sum(r['batch']==b and hun(r) for r in ow)) for b in B}
print('p all',round(low(c['e40c18'][0],c['e40c19'][0]),3),'hungry',round(low(c['e40c18'][1],c['e40c19'][1]),3),
      'others',round(low(c['e40c18'][0]-c['e40c18'][1],c['e40c19'][0]-c['e40c19'][1]),3))
for b in B:
    H=[r for r in ow if r['batch']==b and hun(r)]; gc={id(r) for r in H if 'F-25c4gc' in r['planned']}; gh={id(r) for r in H if 'F-25c4gh' in r['planned']}
    print(b,'hungry',len(H),'gc',len(gc),'gh',len(gh),'either',len(gc|gh),'p11 only',sum('F-25c6p11' in r['planned'] and id(r) not in gc|gh for r in H),'none',sum(not r['planned'].strip() for r in H))
    print(b,'no row (not reached, none planned)',sum(not r['reached_by'] and not r['planned'].strip() for r in ow if r['batch']==b))
