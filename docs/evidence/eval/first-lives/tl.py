import re,csv,sys,bisect,collections
sys.path.insert(0,__file__.rsplit('/',1)[0]+'/../deaths-reached/scripts'); sys.dont_write_bytecode=True
from facts import read,hp,food
A=__import__('os').environ['FIRST']+'/'  # holds deaths.csv and con/A, con/B
D=[d for d in csv.DictReader(open(A+'deaths.csv')) if d['world']=='Overworld' and d['life']=='1']
C={}
def own(d):
    k=(d['batch'],d['seed'])
    if k not in C: C[k]=read(A+'con/%s/%s/console.txt'%k)
    L,tick=C[k]; p=d['player']; T=int(d['tick'])
    return [(tick(i),l) for i,l in enumerate(L) if re.search(r'\b%s\b'%p,l[:70]) and tick(i)<=T+5]
SKIP=re.compile(r'memory forgotten|asked again|digs \(diagnostic\)|F-22c131|F-22c135|food floor:|F-32b1|break at|knockback|F-25c6k3j|retreat .* ticks no nearer')
if __name__=='__main__':
    a,b=int(sys.argv[1]),int(sys.argv[2]); back=int(sys.argv[3]) if len(sys.argv)>3 else 0
    for n,d in list(enumerate(D))[a:b]:
        O=own(d); T=int(d['tick']); W=back or max(900,int(d['ticks_of_trouble'])+300)
        print('\n### %d'%n,d['batch'],d['seed'],d['player'],T,'day-tick',T%24000,'Y',d['y'],d['death'],'| hp',d['health_as_it_began'],'food',d['food_then'],'arm',d['armour'],'shield',d['shield'],'eats',d['eats_in_bag'])
        bag=[(T-t,re.search(r'bag: (\d+) points',l)[1]) for t,l in O if 'food in the bag' in l]; print('   bag, ticks before: ',bag[-6:])
        last=None;c=0;out=[]
        for t,l in O:
            if t<T-W or SKIP.search(l): continue
            s=re.sub(r'^(F-[\w-]+: )?%s '%d['player'],'',l); s=re.sub(r'\[from .*?\]','',s); s=re.sub(r' at (-?\d+),? (-?\d+),? (-?\d+)(:|,)',r' @\2:',s)
            q=re.sub(r'-?\d+(\.\d+)?','#',s)[:60]
            if q==last: c+=1; continue
            if c: out[-1]+=' (x%d)'%(c+1)
            c=0; last=q; out.append('%5d %s'%(t-T,s[:200]))
        print('\n'.join(out[-int(sys.argv[4]) if len(sys.argv)>4 else -60:]))
