import sys,xml.etree.ElementTree as ET,collections
def load(p):
    r={}
    for tc in ET.parse(p).getroot().iter('testcase'):
        n=tc.get('classname','')+'.'+tc.get('name','')
        f=tc.find('failure') is not None or tc.find('error') is not None
        r[n]=f
    return r
M=[load(p) for p in sys.argv[1:4]]; B=[load(p) for p in sys.argv[4:7]]
names=set().union(*M,*B)
flag=[];better=[]
for n in sorted(names):
    bf=sum(1 for b in B if b.get(n,True)); mp=sum(1 for m in M if n in m and not m[n])
    mf=sum(1 for m in M if m.get(n,True)); bp=sum(1 for b in B if n in b and not b[n])
    if bf>=2 and mp>=2: flag.append((n,bf,mp))
    if mf>=2 and bp>=2: better.append((n,mf,bp))
print("scenes",len(names)); print("FLAGGED (branch fails>=2, main passes>=2):",len(flag))
for x in flag: print("  ",x)
print("IMPROVED (main fails>=2, branch passes>=2):",len(better))
for x in better: print("  ",x)
