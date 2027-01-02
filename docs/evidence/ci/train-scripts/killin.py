import os,sys,signal,time
d=os.path.realpath(sys.argv[1]); me={os.getpid(),os.getppid()}
def inside():
    o=[]
    for p in os.listdir('/proc'):
        if p.isdigit() and int(p) not in me:
            try: c=os.readlink(f'/proc/{p}/cwd')
            except OSError: continue
            if c==d or c.startswith(d+'/'): o.append(int(p))
    return o
for p in inside(): print('ends',p); os.kill(p,signal.SIGTERM)
time.sleep(6)
for p in inside(): os.kill(p,signal.SIGKILL)
