# F-25c6p25's "fit": every fight with one hoglin alone ({hoglin=1} at its start) begun at 14 health or more, by what the player
# drew and its armour. A fight is the player's "fight starts with hoglin" lines within 5 seconds of each other (the console's
# clock); dead if it died within 5 seconds of its last line; "under 6" if any of its lines' health fell under 6.
# python3 hogfights.py <batch>=<run folder> ...
import re,glob,sys,collections
def secs(l):
    m=re.match(r"\[(\d\d):(\d\d):(\d\d)\]",l); return int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None
def tier(w):
    if re.search(r"netherite_(sword|axe)|diamond_(sword|axe)",w): return "diamond+"
    if re.search(r"iron_(sword|axe)",w): return "iron"
    if re.search(r"stone_(sword|axe)",w): return "stone"
    return "other"
T=collections.defaultdict(lambda:[0,0,0])
for arg in sys.argv[1:]:
    b,d=arg.split('=')
    for c in sorted(set(glob.glob(f"{d}/*/console.txt")+glob.glob(f"{d}/*/*/console.txt"))):
        if '/s505/' in c: continue
        F={}; done=[]
        for l in open(c,errors='replace'):
            t=secs(l)
            m=re.search(r"\]: (\w+) fight starts with hoglin: health ([\d.]+), .*?armour (\d+), weapon (\w+); mobs within 8 (\{[^}]*\})(?:.*?drawing (\w+))?",l)
            if m:
                p=m[1]; h=float(m[2]); a=int(m[3]); w=m[6] or m[4]
                f=F.get(p)
                if f and t-f['last']<=5: f['last']=t; f['min']=min(f['min'],h); continue
                if f: done.append(f)
                F[p]={'p':p,'start':h,'arm':a,'w':w,'alone':m[5]=='{hoglin=1}','last':t,'min':h,'dead':False}
                continue
            e=re.search(r"\]: (\w+) fight ends .*?health ([\d.]+)",l)
            if e and e[1] in F and t-F[e[1]]['last']<=5: F[e[1]]['min']=min(F[e[1]]['min'],float(e[2])); F[e[1]]['last']=t
            dd=re.search(r"\]: (\w+) died at ",l)
            if dd and dd[1] in F and t-F[dd[1]]['last']<=5: F[dd[1]]['dead']=True; done.append(F.pop(dd[1]))
        done+=F.values()
        for f in done:
            if not f['alone'] or f['start']<14: continue
            tr=tier(f['w']); k=(tr if tr!='iron' else ('iron, armour 7+' if f['arm']>=7 else 'iron, armour 5-6' if f['arm']>=5 else 'iron, armour <5'))
            if tr=='diamond+': k='diamond+, armour 7+' if f['arm']>=7 else 'diamond+, armour <7'
            if tr=='iron' and f['arm']>=7: k='iron+, armour 7+'
            T[k][0]+=1; T[k][1]+=f['dead']; T[k][2]+=(f['min']<6)
for k,(n,d,u) in sorted(T.items()): print(f"{k:22s} fights {n:3d} dead {d} under6 {u}")
