# both.py <file>...: keeps both sides of each conflict, ours first; only where the base part is empty
import sys,re
for p in sys.argv[1:]:
    t=open(p).read()
    def f(m):
        assert m[2]=='' , 'base not empty in '+p
        return m[1]+m[3]
    t,n=re.subn(r'<<<<<<< [^\n]*\n(.*?)\|\|\|\|\|\|\| [^\n]*\n(.*?)=======\n(.*?)>>>>>>> [^\n]*\n',f,t,flags=re.S); print(p,n); open(p,'w').write(t)
