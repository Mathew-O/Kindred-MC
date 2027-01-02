import sys,re
S='/tmp/claude-0/s/972100221791/scratchpad'
def name(i):
    h=0
    for c in i: h=(h*31+ord(c))&0xffffffff
    return f"R{h&0xfffffff:x}_1"
v,ids,n=sys.argv[1],sys.argv[2].split(','),int(sys.argv[3])
for i in ids:
    r=name(i); print('#####',i,r)
    k=0
    for l in open(f'{S}/runs/zg{v}.log',errors='replace'):
        if r not in l: continue
        m=re.match(r'\[(\S+)\] \[[^\]]*\] \([^)]*\) (.*)',l); 
        if not m: continue
        t,x=m[1],m[2].replace(r+' ','').replace(r,'')
        if re.search(r'route toward|advancement|record written|food in the bag|netherite|found minecraft|memory|goal at|Allocated|joined|logged in|Native body|Beat the|made in',x) and 'goal at' not in x: continue
        x=re.sub(r'mobs within 8.*?; light \S+ at','light at',x); x=re.sub(r'-?622\d{4}, (\d+), -?1326?\d+|-?622\d{4} (\d+) -?\d+',lambda q:'Y'+(q[1] or q[2]),x)
        print(t,x[:175]); k+=1
        if k>=n: break
