import re,sys
p,name,n=sys.argv[1],sys.argv[2],int(sys.argv[3]); L=open(p).read().split('\n')
i=[k for k,l in enumerate(L) if f'public void {name}(' in l][0]; g=i-1
assert '@GameTest(' in L[g]
# the other cases are not played
for k,l in enumerate(L):
    if k!=g and l.strip().startswith('@GameTest('): L[k]=''
d=0; e=i
while True:
    d+=L[e].count('{')-L[e].count('}')
    if d==0: break
    e+=1
body=L[g:e+1]; out=[]
for c in range(2,n+1):
    b=[x for x in body]; b[0]=re.sub(r'batchId = "(\w+)"',lambda m:f'batchId = "{m[1]}{c}"',b[0]); b[1]=b[1].replace(name,f'c{c:02d}{name}'); out+=b
L[e+1:e+1]=out; open(p,'w').write('\n'.join(L)); print(name,len(body),'lines x',n)
