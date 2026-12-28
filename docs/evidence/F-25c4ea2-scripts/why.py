"""F-25c4ea2 in e40c21: why CookFirst let each raw meal of its kind go, reckoned from consoles and recordings (it logs no refusal). usage: why.py BATCH... (dump.json from dump.py; DIRs c19 c20 c21)"""
import json,re,glob,sys,bisect,collections,io,contextlib
src=open('raw2.py').read().split('meals, check, drops')[0]; exec(src)
d=json.load(open('dump.json')); RAWS={'beef','porkchop','mutton','chicken','rabbit','cod','salmon'}
for b in sys.argv[1:]:
  M=[m for m in d['could'] if m['batch']==b and m['where']=='overworld' and m['quiet']]; T=collections.Counter(); rows=[]
  for s in sorted({m['seed'] for m in M}):
    L,tick=lines(f'{b}/{s}/{s}/console.txt'); clock=[]; sn=collections.defaultdict(list)
    for r in glob.glob(f'{b}/{s}/{s}/replays/*/*/replay.json'):
      j=json.load(open(r)); clock.append((j['tick'],j.get('timeOfDay')))
      sn[j['player']].append((j['tick'],{e['stack']['id'][10:]:0 for e in j['inventory']},j))
    clock=sorted(c for c in clock if c[1] is not None)
    for p in {m['player'] for m in M if m['seed']==s}:
      own=[(tick(i),l) for i,l in enumerate(L) if re.search(r'\b%s\b'%p,l[:70])]; ts=[t for t,_ in own]
      ck=[(int(re.search(r'\(tick (\d+)\)',l)[1]),l) for t,l in own if 'F-25c4ea2:' in l and '(tick ' in l]
      for m in [m for m in M if m['seed']==s and m['player']==p]:
        t=m['tick']; i=bisect.bisect(ts,t+2)
        goal=next((l for _,l in reversed(own[max(0,i-60):i]) if ' goal at ' in l),''); goal=re.sub(r'.*goal at [-0-9 ]+: ','',goal)
        last=[l for T_,l in ck if T_<=t+15]; on=bool(last) and ' cooks ' in last[-1]; lt=[T_ for T_,l in ck if T_<=t+15]; rest=bool(last) and re.search("can't cook|lets go",last[-1]) and t-lt[-1]<1200
        k=bisect.bisect([c[0] for c in clock],t); a=clock[k-1] if k else None; z=clock[k] if k<len(clock) else None
        ha=(a[1]+t-a[0])%24000 if a else None; hz=(z[1]-(z[0]-t))%24000 if z else None
        sure=ha is not None and hz is not None and abs(ha-hz)<200; h=ha if ha is not None else hz
        night=h is not None and (h>=12542 and h<23460); late=h is not None and h<12500 and h+min(4,m['raw_left']+1)*200+400>=12500
        shut=bool(re.search(r'[Hh]ole up|behind the wall|in its pit|outmatched',goal)); shel=m['pos'][1]<58 or 'shelter' in goal or 'Dig in' in goal or 'daylight' in goal
        wet='water' in goal and 'bucket' not in goal and 'lava and water' not in goal
        food=m['food_before']; other=[n for n in m['have'] if n not in RAWS and n not in('rotten_flesh','spider_eye')]
        shield=any('shield' in l for l in [])
        n=next((x for x in sorted(sn[p],key=lambda x:abs(x[0]-t)) if abs(x[0]-t)<=6000),None)
        if on: w='cooking under way: one piece first, or its time out'
        elif rest: w='resting after a cooking let go'
        elif other: w='other food held'
        elif not m['c'] and m['w']<3: w='fuel: no coal, under 3 planks of wood'
        elif not m['c'] and m['w']<13: w='fuel: no coal, wood 3 to 12, under what may be kept and 3 more'
        elif shut: w='shut in'
        elif wet: w='in water'
        elif (night or late) and not shel: w='night or too late, no shelter'
        elif food is not None and food<=6 and m['raw_left']==0: w='its one piece, bar 6 or less'
        elif m['furnace']!='held': w='furnace only within 16, by reckoning'
        elif not m['c']: w='wood 13 or more, no reason found'
        else: w='coal and furnace held, no reason found'
        T[w]+=1; rows.append((w,s,p,t,m['item'],m['how'],'left',m['raw_left'],'c',m['c'],'w',m['w'],'h',h,'sure' if sure else '?','y',m['pos'][1],'food',food,goal[:70]))
  print('==',b,len(M)); [print('%4d'%v,k) for k,v in T.most_common()]
  if b==sys.argv[1] and '-v' in sys.argv or b=='c21':
    for r in sorted(rows,key=str):
      if 'no reason' in r[0] or 'night' in r[0] or 'shut' in r[0] or 'under way' in r[0]: print(*r)
