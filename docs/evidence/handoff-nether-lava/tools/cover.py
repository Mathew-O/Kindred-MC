import json,glob
P=[('zc19','31102026','Kindred',130755,(141,57,-188)),('zc19','202','Kindred',82533,(268,69,-301)),('zc19','707','Sol',227450,(80,61,44)),('zc19','101','Sol',254193,(-248,45,-52)),('zc19','505','Kindred',124613,(203,43,13)),('zc19','606','Sol',76368,(-106,54,239)),('zc19','303','Echo',194859,(11,66,-20)),
('zc18','303','Kindred',153988,(-8,59,14)),('zc18','303','Sol',136831,(-13,89,-33)),('zc18','505','Echo',153022,(-392,45,145)),('zc18','202','Echo',128677,(-20,60,46))]
for b,s,p,t,(x,y,z) in P:
    out=[]
    for f in glob.glob(f'{b}/{s}/{s}/replays/world/*/replay.json'):
        d=json.load(open(f)); o=d['origin']; w=d['size']
        if 'nether' in d['dimension'] and all(o[i]<=v<o[i]+w[i] for i,v in enumerate((x,y,z))): out.append((d['kind'],d['player'],d['tick'],[v-o[i] for i,v in enumerate((x,y,z))]))
    print(s,p,t,(x,y,z),sorted(out,key=lambda r:abs(r[2]-t)))
