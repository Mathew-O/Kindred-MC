# e40c17 against e40c18 (both.csv, made by main's deaths-reached/scripts/reach.py over both runs): the shapes, armour and shield
# at an Overworld death, later lives, second deaths, each with a one-sided Fisher p.
import csv,collections,sys
from math import comb
def fg(a,b,c,d):
    n=a+b+c+d; r1=a+b; k=a+c
    return sum(comb(k,x)*comb(n-k,r1-x) for x in range(a,min(r1,k)+1))/comb(n,r1)
R=list(csv.DictReader(open(sys.argv[1] if len(sys.argv)>1 else 'both.csv')))
B=('e40c17','e40c18')
al={b:[r for r in R if r['batch']==b] for b in B}; ow={b:[r for r in al[b] if r['world']=='Overworld'] for b in B}
sec=lambda r: bool(r['ticks_since_last_death']) and int(r['ticks_since_last_death'])<=12000
print('deaths',{b:len(al[b]) for b in B},'Overworld',{b:len(ow[b]) for b in B})
sh=collections.Counter((r['batch'],r['shape_if_not_reached'] or 'reached') for r in R if r['world']=='Overworld')
for s in sorted({k[1] for k in sh},key=lambda s:-sh['e40c18',s]): print(' ',sh['e40c17',s],sh['e40c18',s],s)
h={b:sum('too hungry' in r['shape_if_not_reached'] for r in ow[b]) for b in B}
print('hungry',h,'p',round(fg(h['e40c18'],len(al['e40c18'])-h['e40c18'],h['e40c17'],len(al['e40c17'])-h['e40c17']),3))
for b in B:
    q=ow[b]; print(b,'armour',dict(collections.Counter(('chestplate+' if int(r['armour'] or 0)>=6 else 'some' if int(r['armour'] or 0)>0 else 'none') for r in q)),
                   'shield',sum(r['shield']=='yes' for r in q),'later lives',sum(int(r['life'] or 1)>=2 for r in q),'second deaths',sum(sec(r) for r in q))
S={b:sum(sec(r) for r in al[b]) for b in B}; print('second deaths, all',S,'p',round(fg(S['e40c18'],len(al['e40c18'])-S['e40c18'],S['e40c17'],len(al['e40c17'])-S['e40c17']),3))
