from night import *
import csv
W={(r['batch'],r['seed'],r['player'],int(r['tick'])):r for r in csv.DictReader(open('deaths.csv'))}
BR={'r76':'main-t76','e15':'e40c15'}
mins=collections.Counter(); every=collections.Counter(); dl=[]; wrong=collections.Counter(); morn=[]; who=collections.defaultdict(set); spells=[]
unkn=0
for root in('r76','e15'):
    for d,pl,V,off in run(root):
        rp={}
        for f in d.glob('replays/*/*/replay.json'):
            j=json.loads(f.read_text()); rp.setdefault(j['player'],[]).append((j['tick'],j['health'],j['food'],j['dimension'][10:]))
        for n,p in pl.items():
            ev=[]  # (tick, kind, value)
            DD=sorted({int(m[1]) for a,x in p.lines for m in [re.match(rf'{n} died at .*\(tick (\d+), ',x)] if m})
            for t,x in p.lines:
                if not re.search(rf'\b{n}\b',x[:70]): continue
                m=HP.search(x); 
                if m: ev.append((t,1,float(m[1] or m[2] or m[3])))
                m=FD.search(x)
                if m: ev.append((t,2,int(m[1])))
                if 'native_eat COMPLETED' in x: ev.append((t,3,0))
                m=re.search(r'steps through the portal from (\w+)',x)
                if m: ev.append((t,5,'the_nether' if m[1]=='overworld' else 'overworld'))
            for t,h,f,dim in rp.get(n,[]): ev+= [(t,1,h),(t,2,f),(t,5,dim)]
            for t,g,w in p.goals: ev.append((t,4,(g,w)))
            for t in DD: ev.append((t,0,0))
            ev.sort(key=lambda e:(e[0],e[1]!=0 and e[1]))
            h=20.;f=20;dim='overworld';g=None;at=0;last='';eat=-9999
            hurtnight=None
            for t,k,v in ev+[(p.total,9,0)]:
                if g and t>at and h<10 and f<18 and dim=='overworld' and t-at<24000:
                    o=off(at)
                    if o is None: unkn+=t-at
                    else:
                        q=at
                        while q<t:
                            e=min(t,q+100); tod=(q+o)%24000
                            if 12542<=tod<23460:
                                hurtnight=e
                                c=kind(g[1]); every[root,c]+=e-q
                                if g[0][1]<62: mins[root,c]+=e-q; who[c].add((root,d.name,n))
                            q=e
                at=max(at,t)
                if k==0:
                    r=W.get((BR[root],d.name,n,round(t))) or next((z for q,z in W.items() if q[:3]==(BR[root],d.name,n) and abs(q[3]-t)<=2),None)
                    o=off(t); tod=None if o is None else (t+o)%24000
                    info=next((re.search(r'\(tick \d+, (day|night), ([\w ]+),',x) for a,x in p.lines if abs(a-t)<=3000 and re.search(r'\(tick %d,'%round(t),x) and ' died at ' in x and x.startswith(n)),None)
                    dl.append(dict(root=root,seed=d.name,who=n,t=round(t),tod=None if tod is None else round(tod),h=h,f=f,dim=dim,line=info and info[1],cover=info and info[2],row=r,since=None if hurtnight is None else round(t-hurtnight)))
                    if tod is not None and info and r:
                        nn='night' if 12542<=tod<23460 else 'day'; wrong[r['world'],nn==info[1]]+=1
                    h=20.;f=20;dim='overworld';hurtnight=None
                elif k==1: h=v; hurtnight=None if v>=10 else hurtnight
                elif k==2: f=v
                elif k==3: f=max(f,18); hurtnight=None
                elif k==5: dim=v
                elif k==4: g=v
if __name__=='__main__':
    print('deaths',len(dl),'matched',sum(x['row'] is not None for x in dl)); print('clock against the death lines',dict(wrong),'unknown clock min',round(unkn/1200))
    for c in('working','climbing','shut in','standing','fighting','water or wall'):
        print(c,'below Y62:',{r:round(mins[r,c]/1200,1) for r in('r76','e15')},'anywhere',{r:round(every[r,c]/1200,1) for r in('r76','e15')},len(who[c]),'players')
    import pickle; pickle.dump(dl,open('dl.pkl','wb'))
    k=0
    for x in dl:
        r=x['row']
        if not r or r['world']!='Overworld': continue
        a=x['t']-int(r['ticks_of_trouble'] or 0)
        hb=float(r['health_as_it_began'] or 99)
        miss=0; nightstart=x['line']=='night' or x['tod'] is not None and 12542<=x['tod']<23460
        if hb<10 and int(r['food_at_death'])<18 and (nightstart or x['tod'] is not None and (x['tod']<2000 or x['tod']-int(r['ticks_of_trouble'] or 0)<0)):
            k+=1; print(k,x['root'],x['seed'],x['who'],x['t'],x['line'],'tod',x['tod'],x['cover'],'| h',hb,'food',r['food_at_death'],'eats',r['eats_in_bag'],'trouble',r['ticks_of_trouble'],'Y',r['y'],r['death'],'|',kind(r['what_it_was_at']),'|',r['what_it_was_at'][:80],'|',r['shape_if_not_reached'][:50] or r['reached_by'])
