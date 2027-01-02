"""How often an unassigned player was hungry or out at night in the Easy baseline (sizing only). Usage: need.py FOLDER with view-<seed>/."""
import glob,gzip,json,os,sys
T=[0]*6
for d in sorted(filter(os.path.isdir,glob.glob(sys.argv[1]+'/view-*'))):
    fr=[]
    for f in glob.glob(d+'/**/*.json.gz',recursive=True):
        for x in json.load(gzip.open(f,'rt'))['frames']:
            p=next((p for p in x['players'] if p['name']=='Kindred'),None)
            if p: fr.append((x['tick'],p['health'],p['food'],p['day']%24000))
    fr.sort()
    alive=[x for x in fr if x[1]>0]; hungry=[x for x in alive if x[2]<=14]; no_regen=[x for x in alive if x[2]<18 and x[1]<20]
    night=lambda t:12542<=t<=23460
    deaths=[b for a,b in zip(fr,fr[1:]) if a[1]>0 and b[1]<=0]
    spells=sum(1 for a,b in zip(alive,alive[1:]) if a[2]>14>=b[2])
    nd=sum(night(x[3]) for x in deaths)
    print(os.path.basename(d),'samples',len(fr),'food<=14 %.1f%%'%(100*len(hungry)/len(alive)),'spells',spells,'least food',min(x[2] for x in alive),'hurt and too hungry to heal %.1f%%'%(100*len(no_regen)/len(alive)),'| deaths seen',len(deaths),'at night',nd)
    for i,v in enumerate((len(alive),len(hungry),len(no_regen),len(deaths),nd,spells)): T[i]+=v
print('ALL food<=14 %.1f%%, hurt and too hungry to heal %.1f%%, deaths seen %d, at night %d (%.0f%%; night is 45%% of a day), hungry spells %d'%(100*T[1]/T[0],100*T[2]/T[0],T[3],T[4],100*T[4]/max(1,T[3]),T[5]))
