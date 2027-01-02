"""Whether a lone unassigned player did anything: steps, movement, items, health, and the chances it was given. Read-only, standard library.
Usage: python3 -I still.py OPEN_PLAY_PY FOLDER, where FOLDER holds seed-<seed>/ and view-<seed>/, the two unpacked artifacts of each world."""
import glob,gzip,json,os,re,subprocess,sys
tool,base=sys.argv[1:]
for d in sorted(filter(os.path.isdir,glob.glob(base+'/seed-*'))):
    s=d.rsplit('-',1)[1]; c=glob.glob(d+'/**/console.txt',recursive=True)[0]; seed=os.path.dirname(c)
    v=os.path.dirname(glob.glob(f'{base}/view-{s}/**/*.json.gz',recursive=True)[0])
    r=json.loads(subprocess.run([sys.executable,'-I',tool,seed,'--view',v],capture_output=True,text=True,check=True).stdout); t=r['time']
    at=[];items=0;hp=food=20
    for f in glob.glob(v+'/*.json.gz'):
        for fr in json.load(gzip.open(f,'rt'))['frames']:
            for p in fr['players']:
                at.append((p['x'],p['y'],p['z'])); items=max(items,len(p['inventory'])); hp=min(hp,p['health']); food=min(food,p['food'])
    text=open(c,errors='replace').read(); chances=sum(map(int,re.findall(r'ROUTINE_GOALS=(\d+)',text)))
    props=open(seed+'/server.properties').read(); run=json.load(open(seed+'/run.json'))
    print(f"{s}: complete {r['complete']}, deaths {r['deaths']}, skill {t['skillRunning']} of {t['ticks']}, unobserved {t['unobserved']}, ended {r['ended']}, notes {r['said']}, "
          f"reach x/y/z {[round(max(a)-min(a),1) for a in zip(*at)]}, items {items}, least health {hp:.0f}, least food {food}, routine looks {chances}, "
          f"resumed {'resume' in text and 'resume=on' in text}, {re.search(r'difficulty=.*',props).group(0)}, jar {str(run.get('jarSha256'))[:8]}")
