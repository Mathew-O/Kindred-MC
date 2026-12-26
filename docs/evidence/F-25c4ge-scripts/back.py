"""What one bed in one pack would have given back: the minutes waited in nights nobody slept, from the time a bed could have been had."""
import csv,re,collections
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309'); B=('c72','c73','c74')
N=list(csv.DictReader(open('nights.csv'))); W={}
for l in open('wool.out'):
    m=re.match(r'(\d+)\s*(c7\d) first sheep (None|\((\d+)).*?team had 3 (\w+), one had 3 (?:None|\((\d+)).*?bed (\w+), hunted',l)
    if m: W[m[2],m[1]]=dict(sheep=int(m[4]) if m[4] else None,team=int(m[5]) if m[5]!='None' else None,bed=int(m[7]) if m[7]!='None' else None)
print(len(W)); SL=[float(r['wait_min']) for r in N if r['slept']=='True']; per=sum(SL)/len(SL); print('a slept night waits',round(per,2),'player minutes; one not slept',round(sum(float(r['wait_min']) for r in N if r['slept']!='True')/sum(r['slept']!='True' for r in N),1))
def saved(b,s,x): return sum(max(0,float(r['wait_min'])-per) for r in N if r['batch']==b and r['seed']==s and r['slept']!='True' and x is not None and int(r['dusk'])>=x)
for b in B:
    tot=sum(float(r['wait_min']) for r in N if r['batch']==b)
    a=sum(saved(b,s,W[b,s]['sheep'] and W[b,s]['sheep']+2400) for s in SEEDS); t=sum(saved(b,s,W[b,s]['team']) for s in SEEDS); o=sum(saved(b,s,W[b,s]['bed']) for s in SEEDS)
    no=sum(float(r['wait_min']) for r in N if r['batch']==b and W[b,r['seed']]['sheep'] is None)
    print(b,'total',round(tot),'| a bed 2 min after the first sheep, kept',round(a),'| from the team\'s third wool of a colour',round(t),'| the first bed as made, never lost and always used',round(o),'| in games with no sheep met',round(no))
    print('   ',{s:(W[b,s]['sheep'],W[b,s]['bed'],round(sum(float(r['wait_min']) for r in N if r['batch']==b and r['seed']==s)),round(saved(b,s,W[b,s]['sheep'] and W[b,s]['sheep']+2400))) for s in SEEDS})
