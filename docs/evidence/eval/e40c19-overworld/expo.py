# Run: python3 expo.py <e40c18 run> <e40c19 run>, each <run>/<seed>/console.txt.
# Overworld exposure by batch: player-ticks in the Overworld (by portal lines and deaths), fights begun there, and how fed.
import re,sys,glob,os,collections,json
TICK=re.compile(r"(\w+) (?:asked again|thinking) at tick (\d+)")
DIED=re.compile(r"\]: (\w+) died at .*\(tick (\d+),")
PORT=re.compile(r"\]: (\w+) steps through the portal from (overworld|the_nether|the_end)")
FIGHT=re.compile(r"\]: (\w+) fight starts with (\w+): health ([\d.]+), food (\d+).*mobs within 8 (none|\{[^}]*\})")
END=288000
def run(d):
    T=collections.Counter(); F=collections.Counter(); H=collections.Counter(); M=collections.Counter(); P=set()
    for c in glob.glob(f"{d}/*/console.txt"):
        dim={}; last={}
        for l in open(c,errors='replace'):
            m=TICK.search(l) or DIED.search(l)
            if m:
                p,t=m[1],int(m[2]); P.add(p)
                if dim.get(p,'overworld')=='overworld' and p in last: T['ow']+=t-last[p]
                last[p]=t
                if DIED.search(l): dim[p]='overworld'
                continue
            m=PORT.search(l)
            if m: dim[m[1]]='the_nether' if m[2]=='overworld' else 'overworld'; continue
            m=FIGHT.search(l)
            if m and dim.get(m[1],'overworld')=='overworld':
                F['all']+=1; F[m[2]]+=1
                if int(m[4])<=6: H['food<=6']+=1
                if float(m[3])<10: H['health<10']+=1
                if m[5]!='none' and sum(int(x) for x in re.findall(r'=(\d+)',m[5]))>=2: M['2+near']+=1
    return T,F,H,M
for b,d in (('e40c18',sys.argv[1]),('e40c19',sys.argv[2])):
    T,F,H,M=run(d); h=T['ow']/72000
    print(b,'Overworld player-hours',round(h,1),'fights',F['all'],'a hour',round(F['all']/h,1),'skeleton',F['skeleton'],'zombie',F['zombie'],'spider',F['spider'],'creeper',F['creeper'],
          'begun at food<=6',H['food<=6'],'health<10',H['health<10'],'2+ near',M['2+near'])
