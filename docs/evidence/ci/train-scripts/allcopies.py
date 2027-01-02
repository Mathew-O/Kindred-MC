# allcopies.py <copy> <Class> <n> [only,methods lower]: n copies of every @GameTest (or only those), reach table too
import sys,re,json
c,cl,n=sys.argv[1],sys.argv[2],int(sys.argv[3]); only=sys.argv[4].lower().split(',') if len(sys.argv)>4 else None
G=c+'/companion-server-adapter/src/gametest/'; J=G+f'java/dev/kindred/fabric/{cl}.java'; t=open(J).read(); add=''; names=[]
for m in list(re.finditer(r'    (@GameTest\([^\n]*)\n    public void (\w+)\(.*?\n    \}\n',t,flags=re.S)):
    body,name=m[0],m[2]
    if only and not any(o in name.lower() for o in only): t=t.replace(m[1],'',1); continue
    names.append(name)
    for i in range(2,n+1): add+=re.sub(r'batchId = "(\w+)"',lambda b:f'batchId = "{b[1]}{i}"',body,count=1).replace(name,f'c{i:02d}{name}',1)
k=t.rindex('}'); open(J,'w').write(t[:k]+add+'}\n')
F=G+'resources/kindred_gametest/fixture-reach.json'; d=json.load(open(F)); L={x.lower() for x in names}; hit=0
def go(o):
    global hit
    if isinstance(o,dict):
        for q in list(o):
            b=q.rsplit('.',1)
            if b[-1] in L and b[0]==cl.lower():
                for i in range(2,n+1): o[f'{b[0]}.c{i:02d}{b[1]}']=o[q]; hit+=1
            else: go(o[q])
go(d); json.dump(d,open(F,'w'),indent=1); print(len(names),'cases x',n,'reach',hit)
