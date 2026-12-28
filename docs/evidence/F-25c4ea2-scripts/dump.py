"""Writes raw2.py (raw.py with each meal's bag, wood and coal kept) and dump.json, for why.py and rate.py. usage, in a directory of its own: dump.py DEATHS.csv BATCH=DIR ..."""
import json,os,sys
H=os.path.dirname(os.path.abspath(__file__)); s=open(H+"/raw.py").read(); a="raw_left=sum(bag[r] for r in RAW), y=pos[1], k=k)"; assert a in s
open("raw2.py","w").write(s.replace(a,"raw_left=sum(bag[r] for r in RAW), y=pos[1], k=k, have={n:c for n,c in bag.items() if c>0}, w=w, c=coal, pos=pos)"))
l=open(H+"/look.py").read().replace('open(HERE + "/raw.py")','open("raw2.py")').split("ms = [m for m in C if parts[4][1](m)]")[0].replace("for name, sel in parts:","for name, sel in []:")
exec(compile(l,"look","exec"))
json.dump(dict(could=[dict(m,where=where(m),quiet=quiet(m,300)) for m in C],all=[dict(m,where=where(m)) for m in meals],reads={"|".join(k):v for k,v in reads.items()},world={"|".join(k):v for k,v in world.items()}),open("dump.json","w"))
