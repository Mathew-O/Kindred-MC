from cube import *
M=int(sys.argv[2]) if len(sys.argv)>2 else 50
W={}
rows=[]; surv=[]; sur=[]
for b in('c16a','c16b','c17'):
  for s in SEEDS:
    W=world(b,s)
    for p in PL:
      ev=W[p]; X=[x for x in ev if x[1]=='X']; cube=[x[0] for x in ev if x[1]=='C' or x[1]=='K' and x[2]<=16]
      # deaths
      prev=0
      for x in X:
        T=x[0]; l=x[2]; c=[t for t,k,v,_ in ev if k=='C' and T-600<=t<=T]; oth=[t for t,k,v,g in ev if k=='P' and T-600<=t<=T and re.search('(Fight|Back off from|Take cover from|Run from) (?!magma|slime)',g)]
        if re.search('Magma Cube',l) or c and c[-1]>=T-200 and len(c)>=len(oth):
          life=[e for e in ev if prev<e[0]<=T]; H=[(t,v) for t,k,v,_ in life if k=='H']; a=t10(H,T); r=dict(b=b,s=s,p=p,T=T,l=l,a=a)
          if a is None: r.update(up=(0,T,T),sh=(0,T,T))
          else: r['up'],r['sh']=stretch(life,a,T)
          r['hup']=at(life,'H',r['up'][1]); r['hsh']=at(life,'H',r['sh'][1]); r['pack']=pack(b,s,p,T); r['ground']=at(life,'G',r['sh'][1])
          q=(a or T); r['lava']=[t-T for t,k,v,_ in life if k=='L' and t>=q-5][:4]; r['oth']=collections.Counter(o for t,k,v,_ in life if k=='O' and t>=q for o,_ in v).most_common(3)
          r['first']=max([t for t in [0]+[y for y,z in zip(cube,cube[1:]) if False]]); rows.append(r)
        prev=T
      # survived fights
      ep=[]
      for t in cube:
        if ep and t-ep[-1][1]<=300: ep[-1][1]=t
        else: ep.append([t,t])
      for t0,t1 in ep:
        H=[(t,v) for t,k,v,_ in ev if k=='H' and t0<=t<=t1+20]; low=[t for t,h in H if h<=10]; nr=[x for x in ev if x[1]=='K' and t0<=x[0]<=t1]
        if not low or not nr or any(t0<=x[0]<=t1+600 for x in X): continue
        a=low[0]; up,sh=stretch(ev,a,t1); surv.append(dict(b=b,s=s,p=p,t0=t0,t1=t1,a=a,up=up,sh=sh,hmin=min(h for _,h in H),hsh=at(ev,'H',sh[1])))
if __name__=='__main__':
  print(len(rows),'deaths')
  for r in rows: print(r['b'],r['s'],r['p'],r['T'],re.sub(r'^.*?: \w+ ','',r['l'])[:42],'| a',(r['T']-r['a']) if r['a'] else None,'| shown',r['sh'][0],'at',r['sh'][1]-r['T'],'h',r['hsh'],'| most',r['up'][0],'at',r['up'][1]-r['T'],'h',r['hup'],'| blocks',r['pack'],'ground',r['ground'],'| lava',r['lava'][:2],'|',r['oth'])
  print('survived',len(surv),'under 10 at start of shown',sum((r['hsh'] or 20)<=10 for r in surv)); json.dump([[r['b'],r['s'],r['p'],r['t0'],r['t1'],r['a'],r['up'],r['sh'],r['hmin']] for r in surv],open('surv.json','w'))

  for q in (40,50,60,80,100): print(q,'deaths shown',sum(r['sh'][0]>=q for r in rows),'most',sum(r['up'][0]>=q for r in rows),'| survived shown',sum(r['sh'][0]>=q for r in surv),'most',sum(r['up'][0]>=q for r in surv))
