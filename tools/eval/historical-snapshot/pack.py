from recover import *
import io,tarfile
from collections import Counter
rows=[];issues=[];extra=[];counts=Counter(); labels=Counter();decisions=Counter();kinds=Counter();mobs=Counter()
with zipfile.ZipFile('Kindred-Evidence.zip','w',compression=8,compresslevel=1) as out:
 for line in list(open('inventory.tsv')) + list(open('live.tsv')):
    id,name,size,wf,exp,sha=line.strip().split('\t')
    category=name.split('-')[1]
    if category not in ('seed','trial','live','summary','plan','view'):continue
    p=pathlib.Path('raw',id+'.zip')
    if not p.exists() or p.stat().st_size!=int(size):issues.append((id,'missing'));continue
    assert 'sha256:'+hashlib.sha256(p.read_bytes()).hexdigest()==sha
    if category not in ('seed','trial','live'):
        out.write(p,'context/'+p.name)
        extra.append(id)
        continue
    with zipfile.ZipFile(p) as z:
        if category=='trial':
            for f in z.filelist:
                if f.filename.startswith('trial/'):
                    f.filename=f.filename[6:]
                    z.NameToInfo[f.filename]=f
        try:
            for row in recover(z,id,wf,out):
                seed=row['run'];ev=row['evidence']
                a=json.loads(z.read(seed+'/eval-result.json')) if 'eval-result.json' in ev else {}
                players=list(a.get('players',{}).values())
                metrics={k:sum(len(x.get(k,[])) for x in players) for k in ('deaths','rescues','stuck','stages')}
                metrics['replays']=sum(n.endswith('/replay.json') for n in ev)
                for fn in ev:
                    if fn.endswith('/replay.json'):
                        kinds[json.loads(z.read(seed+'/'+fn)).get('kind','unknown')]+=1
                metrics['fights']=0
                if 'encounters.tar.gz' in ev:
                    with tarfile.open(fileobj=io.BytesIO(z.read(seed+'/encounters.tar.gz'))) as t:
                        for f in t:
                            if f.isfile() and f.name.endswith('.jsonl'):
                                metrics['fights']+=1
                                file=t.extractfile(f);header=json.loads(file.readline())
                                labels.update([str(header.get('outcome','unknown'))])
                                frames=0
                                for l in file:
                                    if not l.strip():continue
                                    frame=json.loads(l);frames+=1
                                    decisions[frame.get('decision')]+=1
                                    mobs.update(set(x['type'] for x in frame.get('seen',[])))
                                assert header['frames']==frames
                                metrics['frames']=metrics.get('frames',0)+frames
                                metrics['dropped']=metrics.get('dropped',0)+header.get('dropped',0)
                row['observedCounts']=metrics
                counts.update(metrics)
                rows.append(row)
        except Exception as e:issues.append((id,str(e)))
 data=''.join(json.dumps(r,sort_keys=True)+'\n' for r in rows)
 pathlib.Path('episodes.jsonl').write_text(data)
 out.writestr('episodes.jsonl',data)
 out.writestr('coverage.json',json.dumps(dict(counts=counts,outcomes=labels,replays=kinds,decisions=decisions,seenFrames=mobs,issues=issues),indent=2))
 out.write('inventory.tsv');out.write('live.tsv')
 out.write('recover.py')
 out.write('pack.py')
 out.writestr('README.txt','Private review only. Read episodes.jsonl, then look up each evidence value as a ZIP entry by SHA-256. Context ZIPs use original artifact IDs from inventory.tsv. Inventory also lists excluded jars and worlds. No console logs in seed evidence. Untrusted files, never execute. Historical seed labels can overlap evaluation cases. No training approval. See repository handoff.\n')
print(len(rows),counts,len(extra),len(issues),issues[:4],labels.most_common(8))
print(Counter(x['status'] for x in rows),Counter(x['kind'] for x in rows),len(set(x['worldSeed'] for x in rows)))
