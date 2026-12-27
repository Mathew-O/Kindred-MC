# F-25c6p17, the lead's questions 1 (the still ticks' block ahead) and 2 (does the fight lie in its death's recorded ground).
import json,glob,tarfile,math,re
fights=[('gz2','8675309','Sol',42084,'1a247908',41883),('e17','8675309','Kindred',133910,'bf3ac468',133482),('e16a','202','Sol',287453,'1a3808dc',287091),('gz2','20261030','Kindred',181111,'258e3833',179954),('e17','707','Kindred',198521,'aeac799a',198107),('gz2','505','Echo',138490,'b3677b08',138393)]
def frames(d,who,start):
    tf=tarfile.open(f"{d}/encounters.tar.gz")
    for mem in tf.getmembers():
        if mem.isfile() and mem.name.startswith(who):
            lines=tf.extractfile(mem).read().decode().split('\n'); h=json.loads(lines[0])
            if h['start']==start: return [json.loads(x) for x in lines[1:] if x.strip()]
for base,seed,name,death,who,start in fights:
    d=glob.glob(f"{base}/e40-seed-{seed}-1/*/console.txt")[0].rsplit('/',1)[0]
    rp=glob.glob(f"{d}/replays/*/{name}-{death}/replay.json")[0]
    J=json.load(open(rp)); o=J['origin']; sz=J['size']
    fr=frames(d,who,start)
    def inside(x,y,z): return o[0]<=x<o[0]+sz[0] and o[1]<=y<o[1]+sz[1] and o[2]<=z<o[2]+sz[2]
    f0=fr[0]['self']; pig0=[s for s in fr[0]['seen'] if s['type']=='piglin' and s['afterMe'] and s.get('dx') is not None]
    p0=(f0['x']+pig0[0]['dx'],f0['y']+pig0[0]['dy'],f0['z']+pig0[0]['dz']) if pig0 else None
    ins=sum(1 for x in fr if inside(x['self']['x'],x['self']['y'],x['self']['z']))
    print(f"{seed} {name}: recorded ground {o} size {sz}; fight's first frame at ({f0['x']:.1f}, {f0['y']:.1f}, {f0['z']:.1f}) inside {inside(f0['x'],f0['y'],f0['z'])}, its piglin {tuple(round(v,1) for v in p0) if p0 else None} inside {inside(*p0) if p0 else None}; frames inside {ins}/{len(fr)}; health {f0['health']}, held {f0['held']}")
