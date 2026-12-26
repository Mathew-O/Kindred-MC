from all import *
N=[('20261030','Echo',266679),('303','Echo',162759),('31102026','Sol',174882),('606','Kindred',80033),('606','Kindred',215385),('606','Echo',176656),('707','Kindred',274944),('707','Sol',29323),('8675309','Sol',196182)]
print('=9')
for r in R:
    if (r['s'],r['p'],r['T']) not in N: continue
    print('\n###',r['s'],r['p'],r['T'],r['pos'],r['cause'],'|',r['info'][:330]); o=[]; pos=None
    for t,l in r['sp']:
        if t<max(r['start']-160,-520): continue
        if re.search('memory|out of its sight|food floor|asked again|record written|heading turned|digs \(diag|picked up|sets no table|makings|lava checks|death replay|collection|advancement|kindred cost',l,re.I): continue
        x=short(l,r['p']); k=re.sub(r'-?\d+(\.\d+)?','#',x)
        if o and k in [q[2] for q in o[-3:]] and not x.startswith(('HURT','FIGHT')): continue
        o.append((t,x[:165],k))
    for t,x,_ in (o if len(o)<34 else o[:8]+[('..','',0)]+o[-25:]): print('  ',t,x)
