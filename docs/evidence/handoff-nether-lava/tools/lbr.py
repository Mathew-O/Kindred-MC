import sys,re
S='/tmp/claude-0/s/972100221791/scratchpad'
exec(open(S+'/lbt.py').read().split("IDS=")[0].split("import re,sys,collections")[1])
f,i,n=sys.argv[1],sys.argv[2],int(sys.argv[3]); r=name('f25c6n36-'+i); print('##',f,i,r)
for l in open(f'{S}/runs/{f}.log',errors='replace'):
    if r in l and re.search(r'n36|n34|hazard spell|hurt fast|alight|died at|CANCELLED|BLOCKED|COMPLETED|goal at|lava escape|goes on|fight|TMP',l) and not re.search('threats sees|sees magma',l):
        l=re.sub(r'^\[(\S+)\] \[[^\]]*\] \(\w+\) ',lambda m:m[1]+' ',l.strip()).replace(r,'X')
        l=re.sub(r'-?\d{7}, (\d+), -?\d{7}',r'Y\1',l); print(l[:235]); n-=1
        if n==0: break
