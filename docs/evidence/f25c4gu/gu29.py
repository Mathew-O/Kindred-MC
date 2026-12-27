import csv,sys,re,math,collections;sys.path[:0]=['tools/eval','docs/evidence/eval/e40c15']
import stuck_by_change as T, causes as C
from pathlib import Path
R=[r for r in csv.DictReader(open('deaths.csv')) if 'already under 10 health, nothing to eat, too hungry' in r['shape_if_not_reached']]
if __name__=='__main__':
    print(len(R),collections.Counter(r['batch'] for r in R)); pls={}
    for i,r in enumerate(R):
        run='t76' if r['batch']=='main-t76' else 'e15'; k=(run,r['seed'])
        if k not in pls: pls[k]=T.players(Path(run)/r['seed'])
        p=pls[k][r['player']]; t=int(r['tick'])
        d=[x for y,x in p.lines if re.search(rf'{r["player"]} died at .*tick {t}\b',x)]
        a=t-int(r['ticks_of_trouble'] or 0); g=[q for q in p.goals if q[0]<=a][-1:] 
        print(i,r['batch'][-3:],r['seed'],r['player'],t,'|',r['death'],'| h',r['health_as_it_began'],'food',r['food_at_death'],'trouble',r['ticks_of_trouble'],'Y',r['y'],'|',d[0].split('(',1)[1][:130] if d else 'NO LINE','| at',tuple(map(int,g[0][1])) if g else '',g[0][2][:110] if g else '')
