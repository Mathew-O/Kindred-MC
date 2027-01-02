# the last fight's frames after / round each break-off: self and wither skeleton distances
import json,glob
Q=[('c18','303',182097,181970),('c18','505',77258,77225),('c19','202',275652,275380),('c20','202',122896,122800),('c20','8675309',160949,160690),('c20','606',116203,116050)]
P={'c18303':(109,-150),'c18505':(-98,-335),'c19202':(249,-264),'c20202':(92,110),'c208675309':(226,215),'c20606':(-107,215)}
for b,s,t,a in Q:
    x,z=P[b+s]; print('##',b,s,t)
    for f in glob.glob(f'z{b}x/{s}/**/*.jsonl',recursive=True):
        L=open(f).read().split('\n'); fr=[json.loads(l) for l in L[1:] if l.startswith('{"tick"')]
        fr=[r for r in fr if a<=r['tick']<=t and abs(r['self']['x']-x)<40 and abs(r['self']['z']-z)<45]
        if not fr: continue
        print(' rec',fr[0]['tick']-t,fr[-1]['tick']-t,json.loads(L[0])['outcome'])
        for r in (fr[::max(1,len(fr)//6)]+[fr[-1]]):
            q=r['self']; print('  ',r['tick']-t,'%.1f %.1f %.1f'%(q['x'],q['y'],q['z']),round(q['health'],1),[(m['type'][:12],round(m['distance'] or -1,1),m['visible'],round(m['dx'] or 0,1),round(m['dy'] or 0,1),round(m['dz'] or 0,1)) for m in r['seen'][:4]],r['decision'][:34])
