"""Step 1's deaths within 1,200 ticks of the player's last brace, one line each: after_the_brace.py RUNS"""
import re,sys
from collections import Counter
from pathlib import Path
N='Kindred|Sol|Echo'; rows=[]
def said(s):
    m=re.match(r'goal at [-\d ]+: (.*)',s)
    if m:
        g=m[1].split(' - ')[-1]; g=re.sub(r'\(tried elsewhere.*?\)','',g).strip()
        if 'Fight' in g or 'Close on' in g: return 'fight'
        if re.search(r'[Ww]ithdraw|Back off|Run from|Out of the',g): return 'went back'
        if re.search(r'cover|Keep behind|sight: a moment',g): return 'cover'
        if re.search(r'portal',g): return 'to the portal'
        if re.search(r'feasible step|[Ww]ait|heal|Look round',g): return 'stood/waited'
        if re.search(r'\b[Ee]at',g): return 'ate'
        return 'way on'
    if s.startswith('fight starts with'): return 'fight: '+re.match(r'fight starts with (\w+)',s)[1]
    if s.startswith('native_eat COMPLETED'): return 'ate'
for c in sorted(Path(sys.argv[1]).glob('**/*-r[0-9]*/console.txt'),key=lambda c:(c.parent.name.rsplit('-r',1)[0],int(c.parent.name.rsplit('-r',1)[1]))):
    tick=0; br={}; do={}; see={}; held={}
    for l in open(c,errors='replace'):
        m=re.search(r'asked again at tick (\d+)',l)
        if m: tick=int(m[1]); continue
        m=re.search(r'F-25c6n19: (%s) (.*)'%N,l)
        if m:
            w,s=m.groups()
            if s.startswith('braces'): br[w]=tick; do[w]=[]; see[w]=0; held[w]=''
            elif w in br: held[w]='held on' if s.startswith('held on') else 'off its block' if s.startswith('is off its block') else held[w]; do[w].append('['+held[w]+']') if s.startswith(('held on','is off')) else None
            continue
        m=re.search(r'\]: (%s) (.*)'%N,l)
        if not m: continue
        w,s=m.groups()
        if w in br:
            b=re.search(r'(?<![a-z_])blaze=(\d+)',s)
            if b: see[w]=max(see[w],int(b[1]))
            x=said(s)
            if x and (not do[w] or do[w][-1]!=x): do[w].append(x)
        m=re.match(r'died at (\S+ \S+ \S+) \w+ (.*?) \(tick (\d+)',s)
        if m:
            if w in br:
                d=int(m[3])-br[w]
                if d<=1200: rows.append((c.parent.name.rsplit('-r',1)[0],'r'+c.parent.name.rsplit('-r',1)[1],w,br[w],int(m[3]),m[2],see[w],do[w]))
                br.pop(w)
short=lambda d:' > '.join(d) if len(d)<=9 else ' > '.join(d[:3]+['… %d more …'%(len(d)-7)]+d[-4:])
print('| World | Run | Player | Last brace | Dead | Ticks | Death | Most blazes in sight | In between, by its own lines |\n| --- | --- | --- | --- | --- | --- | --- | --- | --- |')
for r in rows: print('| %s | %s | %s | %d | %d | %d | %s | %s | %s |'%(r[0],r[1],r[2],r[3],r[4],r[4]-r[3],r[5],r[6] or 'none told',short(r[7]) or 'nothing said'))
print(len(rows)); c=Counter()
for r in rows:
    k=set(x.split(':')[0] for x in r[7]); c['fought']+= 'fight' in k; c['ate']+='ate' in k; c['cover or back']+=bool(k&{'cover','went back'}); c['[held on]']+='[held on]' in k; c['[off its block]']+='[off its block]' in k; c['last: '+(r[7][-1].split(':')[0] if r[7] else 'nothing')]+=1; c['a blaze fight begun']+='fight: blaze' in r[7]; c['never freed']+= not (k&{'[held on]','[off its block]'})
print(c.most_common())
