import sys,glob,collections,xml.etree.ElementTree as E
R={'branch':collections.Counter(),'main':collections.Counter()}; msg=collections.defaultdict(list)
for side in R:
    for f in glob.glob(f'paired-run-{side}-*/results-?.xml'):
        for c in E.parse(f).getroot().iter('testcase'):
            x=c.find('failure'); x=x if x is not None else c.find('error')
            if x is not None:
                n=c.get('name') or c.get('classname'); R[side][n]+=1; msg[n].append((side,(x.get('message') or x.text or '')[:170]))
names=set(R['branch'])|set(R['main'])
print('fails',{k:sum(v.values()) for k,v in R.items()},'scenes',len(names))
for n in sorted(names,key=lambda n:R['main'][n]-R['branch'][n]):
    d=R['branch'][n]-R['main'][n]
    if abs(d)>=2: print(f"{d:+d} b{R['branch'][n]} m{R['main'][n]} {n}")
