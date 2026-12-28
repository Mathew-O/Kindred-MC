"""F-25c6i35: every blaze a player's blow killed, from the fights' recordings. python3 -I kills.py DIR   (DIR/c18/SEED/... and DIR/c19/SEED/... : each run's
e40-seed artifact unpacked, its encounters.tar.gz into a folder enc beside it). A recording ends at the kill, so no drop is in it."""
import json,glob,re,sys,collections as C
S=sys.argv[1].rstrip('/')+'/'
names={}
out=[]; ends=C.Counter(); nb=0
for b in ('c18','c19'):
    for g in ('101','202','20261030','303','31102026','404','505','606','707','8675309'):
        uc={}
        for u in glob.glob(S+f'{b}/{g}/**/usercache.json',recursive=True): uc.update({x['uuid']:x['name'] for x in json.load(open(u))})
        con=[l for c in glob.glob(S+f'{b}/{g}/**/console.txt',recursive=True) for l in open(c,errors='replace') if 'Allocated ' in l]
        for l in con:
            m=re.search(r'Allocated (\w+) \(([0-9a-f-]{36})\)',l)
            if m: uc[m[2]]=m[1]
        for f in glob.glob(S+f'{b}/{g}/**/enc/**/*.jsonl',recursive=True):
            L=open(f).read().split('\n'); h=json.loads(L[0]); fr=[json.loads(x) for x in L[1:] if x.strip()]
            if not any(s['type']=='blaze' for x in fr for s in x['seen']): continue
            ids={s['id'] for x in fr for s in x['seen'] if s['type']=='blaze'}
            hit=any(re.search(r'(hit-landed|swing|killed) target=(\w+)',e) and re.search(r'target=(\w+)',e)[1] in ids for x in fr for e in x['events'])
            nb+=1
            for k,x in enumerate(fr):
                for e in x['events']:
                    m=re.match(r'killed target=(\w+)',e)
                    if m and m[1] in ids:
                        s=[q for y in fr[:k+1] for q in y['seen'] if q['id']==m[1]][-1]
                        me=x['self']; out.append(dict(b=b,g=g,p=uc.get(h['player'],h['player'][:8]),t=x['tick'],end=fr[-1]['tick'],at=[round(me['x']+s['dx'],1),round(me['y']+s['dy'],1),round(me['z']+s['dz'],1)],me=[round(me[c],1) for c in 'xyz'],d=s['distance'],hp=me['health'],o=h['outcome'],ground=me['onGround'],fire=me['fireTicks']))
            ends[(b,h['outcome'],any('killed' in e for x in fr for e in x['events']))]+=1
print('recordings with a blaze',nb); [print(v,k) for k,v in ends.most_common(20)]
for x in sorted(out,key=lambda x:(x['b'],x['g'],x['p'],x['t'])): print(x['b'],x['g'],x['p'],x['t'],'rec to +%d'%(x['end']-x['t']),'blaze',x['at'],'me',x['me'],'d %.1f'%x['d'],'hp',x['hp'],'fire',x['fire'],x['o'])
print(len(out))
