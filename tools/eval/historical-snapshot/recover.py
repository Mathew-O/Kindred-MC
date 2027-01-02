"""Stream approved evidence types from existing E-40 seed ZIPs into a private review pack."""
import hashlib, json, zipfile, pathlib, sys, collections
def recover(z, artifact, workflow, out):
    files=set(z.namelist())
    build=json.loads(z.read('build.json')) if 'build.json' in files else {}
    found=False
    for path in sorted(files):
        if not path.endswith('/run.json') or path.count('/')!=1: continue
        seed=path.split('/')[0]
        if not seed.replace('-','').replace('_','').isalnum(): raise ValueError('bad directory')
        found=True
        def read(name):
            return json.loads(z.read(seed+'/'+name)) if seed+'/'+name in files else {}
        r=read('run.json')
        a=read('eval-result.json')
        e=read('episode.jsonl')
        staged=build.get('stageBatch')
        world=a.get('seed')
        source=None
        for original,meta in (staged or {}).get('worlds',{}).items():
            if seed in meta['runs']:
                world=original
                source=meta['sha256']
        if world is None and seed.lstrip('-').isdigit(): world=seed
        row=dict(schema='kindred.recovery.v1',episodeId=e.get('episodeId') or f'gh-{artifact}-{seed}',artifactId=artifact,
                 workflowRun=workflow,run=seed,worldSeed=str(world) if world is not None else None,
                 build=build.get('build'),jarSha256=e.get('jarSha256'),scenario=build.get('scenario'),kind=a.get('kind'),
                 sourceWorldSha256=source,stageBatch=bool(staged),ticks=r.get('ticksRun'),complete=a.get('complete'),exit=r.get('exit'),
                 status='process_error' if r.get('exit')!=0 else 'missing_result' if not a else 'complete' if a.get('complete') is True else 'incomplete',
                 playerCount=len(a['players']) if isinstance(a.get('players'),dict) else None,
                 trainingApproved=False,evidence={})
        for f in sorted(files):
            if not f.startswith(seed+'/') and f!='build.json': continue
            name=f.split('/',1)[-1]
            if name not in ('run.json','eval-result.json','episode.jsonl','build.json','encounters.tar.gz','rescue-recipes.json') and not name.startswith('replays/'):continue
            if f.endswith('/') or '..' in f or '\\' in f or '//' in f:continue
            data=z.read(f)
            digest=hashlib.sha256(data).hexdigest()
            if digest not in out.NameToInfo: out.writestr(digest,data)
            row['evidence'][name]=digest
        yield row
    if not found: raise ValueError('no run metadata')
