import subprocess,os,re,shutil,time,sys
J='/root/.gradle/caches/fabric-loom/1.21.1/minecraft-server.jar'
P={'31102026':[(141,-188)],'202':[(268,-301),(-20,46)],'707':[(80,44)],'101':[(-248,-52)],'505':[(203,13),(-392,145)],'606':[(-106,239)],'303':[(11,-20),(-8,14),(-13,-33)]}
for seed,pts in P.items():
    d=f'SCRATCH/gen/{seed}'
    if os.path.exists(d+'/DONE'): continue
    shutil.rmtree(d,ignore_errors=True); os.makedirs(d)
    open(d+'/eula.txt','w').write('eula=true\n')
    open(d+'/server.properties','w').write(f'level-seed={seed}\nonline-mode=false\nserver-port=25611\nserver-ip=127.0.0.1\nview-distance=3\nsimulation-distance=3\ngenerate-structures=true\nspawn-monsters=false\nmax-tick-time=-1\ndifficulty=peaceful\n')
    t=time.time()
    p=subprocess.Popen(['java','-Xmx3G','-jar',J,'nogui'],cwd=d,stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
    def say(c): p.stdin.write(c+'\n'); p.stdin.flush()
    def wait(rx,n=1):
        k=0
        for l in p.stdout:
            if re.search(rx,l):
                k+=1
                if k==n: return l
        raise SystemExit('server ended: '+rx)
    wait(r'Done \(')
    say('tick freeze')
    for x,z in pts: say(f'execute in minecraft:the_nether run forceload add {x-72} {z-72} {x+72} {z+72}')
    wait('Marked|forced',len(pts))
    time.sleep(25)
    say('save-all flush'); wait('Saved the game')
    say('stop'); p.wait()
    open(d+'/DONE','w').write('')
    print(seed,round(time.time()-t),'s',sum(os.path.getsize(d+'/world/DIM-1/region/'+f) for f in os.listdir(d+'/world/DIM-1/region')),flush=True)
