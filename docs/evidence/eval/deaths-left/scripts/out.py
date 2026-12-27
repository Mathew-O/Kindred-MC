from cost import *
A={('202','Kindred',140123),('20261030','Kindred',102987),('20261030','Echo',131341),('20261030','Echo',266679),('303','Kindred',109241),('303','Sol',268220),('303','Echo',162759),('31102026','Sol',174882),('404','Kindred',193994),('606','Kindred',80033),('606','Kindred',215385),('606','Echo',176656),('707','Kindred',110703),('707','Kindred',246960),('707','Kindred',274944),('707','Sol',29323),('707','Sol',180680),('707','Sol',203997),('707','Sol',226232),('8675309','Sol',196182)}
GR={k:'badly hurt, nothing to eat' for k in A}
for g,ks in {'water, no way up to the air':[('202','Kindred',237282),('303','Kindred',127885),('303','Sol',275168),('303','Echo',240395)],'a magma cube that came to it':[('101','Kindred',137530),('606','Kindred',69584),('606','Echo',83288)],'a skeleton or witch, below ground':[('101','Sol',64955),('8675309','Echo',75580),('303','Kindred',23878)],'a creeper':[('101','Sol',45975),('20261030','Kindred',146974),('20261030','Echo',108204)],'knocked or fallen into lava':[('202','Sol',220508),('303','Sol',80933)],'out at night, a zombie':[('404','Kindred',228579),('505','Echo',225641)],'a piglin, in armour and well':[('8675309','Kindred',73230)],'a blaze fight':[('303','Echo',73291)]}.items():
    for k in ks: GR[k]=g
NM=dict(k30='F-25c6k30',k7c='F-25c6k7c',fv='F-25c4fv',k35='F-25c6k35',p11='F-25c6p11',ea1='F-25c4ea1',n24='F-25c6n24',n27='F-25c6n27',i17a='F-25c6i17a'); NM['rule a']='F-25c4gc'
MAIN={'F-25c6k30','F-25c6k7c','F-25c4fv'}
D='../dlw/docs/evidence/eval/deaths-left'; os.makedirs(D+'/scripts',exist_ok=True); cover=collections.Counter(); only=collections.Counter(); st=collections.Counter(); gc=collections.defaultdict(lambda:[0,0.0]); ch=0; rows=[]
for r in R:
    c=conds(r); k=key(r); ids=[]
    if k==('707','Kindred',154657): c['fv']=1
    for x in c:
        if x in NM and not(x=='n24' and 'refused' not in str(c[x]) and k in GR): ids.append(NM[x])
    if k in GR: assert not ids,(k,ids)
    else: assert ids,k
    status='none' if not ids else 'on main' if set(ids)<=MAIN else 'being built' if not set(ids)&MAIN else 'on main and being built'
    st[status]+=1
    for x in ids: cover[x]+=1
    if len(ids)==1: only[ids[0]]+=1
    h=C[k][0]/72000; g=gc[GR.get(k,'reached')]; g[0]+=1; g[1]+=h
    near=max([sum(map(int,re.findall(r'=(\d+)',x))) for t,l in r['sp'] if t>=r['start'] for x in re.findall(r'mobs within 8 \{(.*?)\}',l)],default=0)
    rows.append([*k,'Nether' if (r['dim']=='the_nether') or r['trip'] and r['dim']!='overworld' else 'Overworld',*r['pos'],re.sub(r'^\w+ (was )?','',r['cause']),-r['start'],r['hp'] if r['hp'] is not None else '',r['food'] if r['food'] is not None else '',re.search(r'armour (\d+)',r['info'])[1],near,r['work'][:110],' '.join(ids),status,GR.get(k,''),round(h,2),'yes' if C[k][1] else ''])
w=csv.writer(open(D+'/deaths.csv','w',newline=''),lineterminator='\n'); w.writerow('seed player tick world x y z death ticks_of_trouble health_as_it_began food_then armour most_within_8 doing reached_by status group_if_none hours_to_the_same_stage not_got_back'.split()); w.writerows(rows)
print('=O',st,'worlds',collections.Counter(x[3] for x in rows)); print('cover',cover.most_common()); print('only',only.most_common())
for g,(n,h) in sorted(gc.items(),key=lambda x:-x[1][0]): print(g,n,round(h,1))
