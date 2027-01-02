# keeps only the named cases of the class (a throwaway copy)
import re,sys
p=sys.argv[1]+'/companion-server-adapter/src/gametest/java/dev/kindred/fabric/NativeBringGameTests.java'; keep=set(sys.argv[2:]); L=open(p).read().split('\n'); n=0
for i,l in enumerate(L):
    m=re.search(r'public void (\w+)\(TestContext',l)
    if m and '@GameTest' in L[i-1]:
        if m[1] in keep: n+=1
        else: L[i-1]=''
open(p,'w').write('\n'.join(L)); print('kept',n)
