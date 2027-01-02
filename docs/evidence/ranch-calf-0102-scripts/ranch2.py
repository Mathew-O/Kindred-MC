# The ranch repair's two counts: per arm and case passes; runs that ended with animals out; runs of the calf case by
# bring-backs used; crowd case; exit ticks (mean over every exit of every run, all cases). Run in the artifacts' folder.
import gzip,glob,re,collections,xml.etree.ElementTree as ET
for arm in ('base','change'):
    R=collections.defaultdict(collections.Counter); exits=[]; out=[]; runs=0; ret=collections.Counter(); msgs=[]; bycase=collections.defaultdict(list); draws=collections.Counter()
    for x in sorted(glob.glob(f'count-ranch-{arm}-*/run-*.xml')):
        runs+=1
        for t in ET.parse(x).getroot().iter('testcase'):
            n=t.get('name').split('.')[-1]; f=t.find('failure'); R[n]['fail' if f is not None else 'pass']+=1
            if f is not None: msgs.append((x,n,f.get('message')[:260]))
        batch=None; r=0
        for l in gzip.open(x[:-4]+'.log.gz','rt',errors='replace'):
            m=re.search(r"Running test batch '(\w+):",l)
            if m: batch=m[1]; continue
            e=re.search(r"Ranch left the pen at .* after (\d+) ticks",l)
            if e: exits.append(int(e[1])); bycase[batch].append(int(e[1]))
            d=re.search(r"Ranch done at .*?: (.*?got out.*?); standing",l)
            if d: out.append((x,batch,d[1]))
            if 'Draw the cows off the gate]' in l and 'COMPLETED' in l: draws[batch]+=1
            if batch=='ownRanchHerdCalfOut':
                if 'ranch: bringing a cow back' in l: r+=1
        ret[r]+=1
    crowd='acrowdatthegateasitleavesisdrawnoffandnonegetsout'
    print('==',arm,'runs',runs,'cases',len(R))
    for n,v in sorted(R.items()):
        if v['fail']: print('  ',n[:60],dict(v))
    print('  crowd case',dict(R[crowd]),'| all other cases: pass',sum(v['pass'] for n,v in R.items() if n!=crowd),'fail',sum(v['fail'] for n,v in R.items() if n!=crowd))
    print('  ended with animals out:',len(out),dict(collections.Counter(b for _,b,_ in out)))
    print('  calf case bring-backs per run',sorted(ret.items()))
    print('  exits',len(exits),'mean ticks',round(sum(exits)/len(exits),1),'max',max(exits),'draws',sum(draws.values()))
    nc=[v for b,l in bycase.items() if b!='ownRanchHerdCrowd' for v in l]; print('  exits without the crowd case',len(nc),'mean',round(sum(nc)/len(nc),1))
    for x,n,m in msgs:
        if n!=crowd: print('  FAIL',x,n[:40],m)
