import glob,re,json,collections,xml.etree.ElementTree as ET
runs={l.split('\t')[0]:l.rstrip('\n').split('\t') for l in open('runs.tsv')}
plays=collections.Counter(); reds=[]; seen=set(); bad=[]
jobs={}
for f in glob.glob('x/*/jobs.tsv'):
    for l in open(f):
        a=l.rstrip('\n').split('\t'); m=re.search(r'\((\d)\)',a[2])
        if m: jobs.setdefault((a[0],m[1],a[3]),a)
ok=0
for p in sorted(glob.glob('x/*/gametest-shard-*/gametest-results.xml')):
    _,run,n,_=p.split('/'); m=re.match(r'gametest-shard-(\d)-(\d+)-(\d+)$',n); sh,at=m[1],m[3]
    try: r=ET.parse(p).getroot()
    except Exception: bad.append(p); continue
    ok+=1
    for t in r.iter('testcase'):
        k=t.get('name'); f=t.find('failure'); plays[k]+=1
        if f is not None: reds.append(dict(test=k,run=run,shard=sh,attempt=int(at),branch=runs[run][1],event=runs[run][2],when=runs[run][6],sha=runs[run][7],msg=f.get('message') or ''))
json.dump(dict(plays=plays,reds=reds),open('all.json','w'))
print('results',ok,'bad',len(bad),'tests',len(plays),'reds',len(reds),'distinct',len({r['test'] for r in reds}))
# groups that ended red or cut off with no results kept
have={(p.split('/')[1],)+re.match(r'gametest-shard-(\d)-\d+-(\d+)$',p.split('/')[2]).groups() for p in glob.glob('x/*/gametest-shard-*/gametest-results.xml')}
miss=[(k,a[4],a[5],a[6]) for k,a in jobs.items() if a[4]=='failure' and k not in have]
print('failed jobs with no result kept',len(miss)); [print('  ',m,runs[m[0][0]][1]) for m in miss[:30]]
C=collections.Counter(r['test'] for r in reds)
for t,n in C.most_common(): print(n,plays[t],round(100*n/plays[t],1),t,len({r['branch'] for r in reds if r['test']==t}))
