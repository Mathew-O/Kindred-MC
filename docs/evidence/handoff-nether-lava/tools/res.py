import re
p='docs/feature-spec.md';s=open(p).read()
N='[e40c19](evidence/eval/e40c19/notes.md)'
def rows(b): return {re.match(r'\| (\S+) ',l).group(1):l for l in b.splitlines() if l}
def f(m):
    a,b=rows(m[1]),rows(m[2]);out=[]
    for k,l in a.items():
        if k=='F-25c6n31': l=b[k]
        def rep(x,y):
            nonlocal l
            assert l.count(x)==1,(k,x,l.count(x)); l=l.replace(x,y)
        if k=='F-25c6n32': rep("21 in e40c19's and e40c20's twenty games)","21 in e40c19's and e40c20's twenty games; the batch's own table has 11 in e40c19's first ten, "+N+")")
        if k in('F-25c6n34','F-25c6n35'): rep("0 in e40c19's ten games)","0 in e40c19's ten games, "+N+")")
        if k=='F-25c6n40': rep("0 in e40c19's ten games)","0 in e40c19's ten games by a hop of stepping back; the batch's own table counts one, a hop of closing in, which is F-25c6n44's, "+N+")")
        out.append(l)
    assert set(b)<=set(a)
    return '\n'.join(out)+'\n'
s,n=re.subn(r'<<<<<<< HEAD\n(.*?)=======\n(.*?)>>>>>>> origin/main\n',f,s,flags=re.S);print(n)
open(p,'w').write(s)
