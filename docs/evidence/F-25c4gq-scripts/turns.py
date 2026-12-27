"""Players going "up for air" and "waiting" by turns at one place for three minutes or more (F-25c4gq).

    python3 -I turns.py SCRIPTS NAME=DIR [NAME=DIR ...]     SCRIPTS is nether-deaths/scripts; DIR holds SEED/console.txt or SEED.txt
"""
import sys,re,os,glob,csv
sys.dont_write_bytecode=True; sys.path.insert(0,sys.argv[1]); import figures
AIR=re.compile(r'up for air'); WAIT=re.compile(r'waiting for a feasible|in deep water with no way out|no way out yet, head out')
OUT=re.compile(r'[Gg]et out of the water|[Cc]limb out of the water|no progress here|no way on from here')
rows=[]
for a in sys.argv[2:]:
    name,d=a.split('=')
    fs=sorted(glob.glob(d+'/*/console.txt')) or sorted(glob.glob(d+'/*.txt'))
    for f in fs:
        seed=os.path.basename(os.path.dirname(f)) if f.endswith('console.txt') else os.path.basename(f)[:-4]
        L,tick=figures.load(f); cur={}
        def end(p,t):
            s=cur.pop(p,None)
            if s and s['last']-s['t0']>=3600 and s['air']>=10 and s['wait']>=5: rows.append((name,seed,p,s['t0'],s['last'],round((s['last']-s['t0'])/1200,1),*s['at'],s['air'],s['wait'],s['n'],s['ledge'],t))
        for i,l in enumerate(L):
            m=re.match(r'(Kindred|Sol|Echo) (goal at (-?\d+) (-?\d+) (-?\d+): (.*)|died at|steps through)',l)
            if not m:
                q=re.match(r'F-25c4fl: (Kindred|Sol|Echo) at .*? (a ledge|nothing to stand|no further)',l)
                if q and q[1] in cur: cur[q[1]]['ledge']+=q[2][:9]+';'
                continue
            p=m[1]; t=tick(i)
            if not m[3]: end(p,m[2]); continue
            at=tuple(map(int,m.groups()[2:5])); g=m[6]; s=cur.get(p); k='air' if AIR.search(g) else 'wait' if WAIT.search(g) else 'out' if OUT.search(g) else None
            if s and (abs(at[0]-s['at'][0])>8 or abs(at[2]-s['at'][2])>8 or abs(at[1]-s['at'][1])>8 or t-s['last']>1200): end(p,'away'); s=None
            if k is None: 
                continue
            if s is None:
                if k!='air': continue
                s=cur[p]=dict(t0=t,last=t,at=at,air=0,wait=0,n=0,ledge='')
            s['last']=t; s['n']+=1
            if k in s and k!='at': s[k]+=1
        for p in list(cur): end(p,"game's end")
w=csv.writer(sys.stdout,lineterminator='\n'); w.writerow('batch seed player from to minutes x y z up_for_air waiting steps ledge_line ended'.split()); w.writerows(rows)
