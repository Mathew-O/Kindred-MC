import csv,sys,os
GR=tuple(os.environ.get('GR','slow work').split('|'))
from slow2 import *
W19=[(r['seed'],r['player'],int(r['tick']),float(r['minutes'])) for r in csv.DictReader(open('c19rows.csv')) if r['cause'].startswith(GR)]
def kind(g):
    a=g.split(' - ')[-1]
    if re.search(r'clear #|clear$|: clear|^Mine |Dig in|open the rock|Cut through.*clear|: open',a): return 'dig'
    if re.search(r'advance|step (up|down|closer|back)|walk|Walk|go |over to|Head|Explore|land|Explore|to the wall|way back|toward|Pick up|Look around|Jump|climb out',a): return 'walk'
    if re.search(r'bridge|pillar|Place|mould|corner|[Ss]eal|fill|Set ',a): return 'place'
    if re.search(r'[Cc]raft|Smelt|smelt|Ready|Take .*furnace|furnace',a): return 'craft/smelt'
    if re.search(r'[Ww]ait|Rest|[Ss]leep|let the',a): return 'wait'
    if re.search(r'[Ff]ight|Back off|Strike|shield|Retreat|Hold the',a): return 'fight'
    if re.search(r'Fish|fish',a): return 'fish'
    if re.search(r'[Ee]at|Hunt|hunt|Kill',a): return 'food'
    return 'other'
if __name__=='__main__':
  want=set(sys.argv[1:])
  for s,p,T,mi in W19:
    if want and s not in want: continue
    G=goals('c19',s,p); L,r=lines('c19',s); E=T+int(mi*1200); v,n=spend(G,T,E); P=[q for t,_,q,_ in G if T<=t<E]
    kk=collections.Counter()
    for g,x in v.items(): kk[kind(g)]+=x
    print(f"\n## {s} {p} {T} {mi} box",[max(q[k] for q in P)-min(q[k] for q in P) for k in range(3)] if P else '','at',P[0] if P else '','|',{k:round(x) for k,x in kk.most_common()})
    for g,x in v.most_common(6): print('   ',round(x),'x',n[g],g[:112])
    got=collections.Counter(re.sub(r'.*picked up \d+ (?:minecraft:)?','',x)[:22] for t,x in L if T<=t<E and x.startswith(p+' picked up')); casts=sum(1 for t,x in L if T<=t<E and x.startswith(p+' native_cast COMPLETED')); print('    got',dict(got.most_common(6)),'casts',casts)
    a=[]
    for t,g,q,_ in G:
      if E<=t<E+6000 and (not a or a[-1][1][:34]!=g[:34]): a.append((round(t-E),g[:64]))
    print('    then',a[:4])
