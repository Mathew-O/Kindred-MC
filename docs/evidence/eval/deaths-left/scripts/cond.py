from ow import *
EDI=re.compile('beef|porkchop|mutton|chicken|rabbit|bread|apple|cod|salmon|potato|carrot|melon|berries|cookie|stew|kelp')
P={(r['seed'],r['player'],int(r['tick'])) for r in csv.DictReader(open('dbc.csv')) if r['plan']}
WAT={(r['seed'],r['player'],int(r['tick'])) for r in csv.DictReader(open('dbc.csv')) if r['water']}
def key(r): return r['s'],r['p'],r['T']
def nears(r,a=None):
    return max([sum(map(int,re.findall(r'=(\d+)',x))) for t,l in r['sp'] if t>=(r['start'] if a is None else a) for x in re.findall(r'(?:mobs within 8|sees) \{(.*?)\}',l)],default=0)
def cnt(r,p): 
    it=[e['stack'] for e in r['inv']]; return sum(e.get('count',1) for e in it if re.search(p,e['id'][10:]))
def conds(r):
    c={}; neth=r['dim']=='the_nether' or (r['trip'] and r['dim']!='overworld'); last=[l for t,l in r['sp'] if t>=-1200]; doing=re.search(r'doing "(.*?)"',r['info']); doing=doing[1] if doing else ''
    k=key(r); arm=int(re.search(r'armour (\d+)',r['info'])[1]); shield='a shield' in r['info']; cover='under cover' in r['info']
    edible=cnt(r,EDI.pattern) if r['inv'] else None
    if k in P: c['k30']='x'
    if neth:
        tr=r['trip']
        if tr:
            if 'food held none' in tr['line']: c['ea1']='door'
            elif edible==0 and r['food'] is not None and r['food']<18: c['ea1']='inside'
            if 'armour 0 piece' in tr['line'] and r['life']>0: c['k7c']='bare'
        nopick=not cnt(r,'pickaxe'); 
        if nopick and cnt(r,'cobble|blackstone')>=3 and (cnt(r,'planks')+4*cnt(r,'log|stem')>=(2 if cnt(r,'crafting_table') else 6) or cnt(r,'stick')>=2 and (cnt(r,'crafting_table') or cnt(r,'planks')+4*cnt(r,'log|stem')>=4)): c['n24']='makings'
        ref=sum('No walkable route' in l and re.search('portal for food|Walk to the portal|to the portal',l) is not None for t,l in r['sp'] if t>=-2400)
        if ref>=5: c['n24']=c.get('n24','')+' refused %d'%ref
        if re.search('floor was lava',r['cause']): c['n27']='magma'
        bl=[float(m[1]) for t,l in r['sp'] if t>=min(r['start'],-600) for m in [re.search(r'fight starts with blaze: health ([\d.]+)',l)] if m]
        if bl: c['blaze']=bl
        fl=[l for l in last if re.search('steps back|on fire|burning|for a fire',l)]
        if bl: c['fire lines']=len(fl)
    if re.search('shot by',r['cause']) and shield and re.search('Back off|[Tt]ake cover',re.sub(r'; stage.*','',r['info'])): c['p11']='shield'
    if not neth and cover and nears(r)>=2 and re.search('Zombie|Spider|Slime',r['cause']) and not re.search('swim|fall',r['cause']): c['k35']=nears(r)
    if 'Enderman' in r['cause']: c['i17a']=1
    if k in WAT: c['water']=1
    if k in H:
        if not H[k]['pickaxes_uses_left'] and k in {('20261030','Kindred',199754),('20261030','Echo',241710),('404','Sol',219432),('606','Sol',56320)}: c['rule a']=1
        c['hungry']=H[k]['group']
    return c
if __name__=='__main__':
    print('=C')
    for r in R: print(*key(r),re.sub(r'^\w+ (was )?','',r['cause'])[:26],'| arm',re.search(r'armour (\d+)',r['info'])[1],'|',conds(r))
