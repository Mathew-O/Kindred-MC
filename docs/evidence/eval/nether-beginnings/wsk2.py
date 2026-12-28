# every recorded fight of thirty games: blows taken from a wither skeleton, by whether it was the fight's own foe
import json,glob,collections,re
C=collections.Counter(); F=collections.Counter(); hp=collections.Counter(); multi=collections.Counter()
for b in('zc18x','zc19x','zc20x'):
    for f in glob.glob(f'{b}/**/*.jsonl',recursive=True):
        L=open(f).read().split('\n'); fr=[json.loads(l) for l in L[1:] if l.startswith('{"tick"')]
        if not fr or not fr[0]['seen']: continue
        foe=fr[0]['seen'][0]['type']; n=0; prev=None
        for r in fr:
            for e in r['events']:
                if 'hit-taken from=wither_skeleton' in e: n+=1; hp[foe]+=max(0,(prev or r['self']['health'])-r['self']['health'])
            prev=r['self']['health']
        F[foe]+=1; C[foe]+=n
        if n: multi[foe,min(n,4)]+=1
print('blows by the fight\'s foe',C.most_common(6)); print('health',{k:round(v) for k,v in hp.most_common(5)}); print('fights',{k:F[k] for k in('blaze','wither_skeleton')}); print('blaze fights with n blows (4=4+)',{k[1]:v for k,v in sorted(multi.items()) if k[0]=='blaze'}); print('own',{k[1]:v for k,v in sorted(multi.items()) if k[0]=='wither_skeleton'})
