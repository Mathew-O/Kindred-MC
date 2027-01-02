# As rows2.py, and for the checklist's bullets too: rows of both sides, a row on both is main's.
import re
p='docs/feature-spec.md'; t=open(p).read()
fid=lambda l:re.search(r'\b[A-Z]+-[0-9]+[a-z0-9]*',l)[0]
key=lambda l:[(isinstance(x,str),x) for x in [int(x) if x.isdigit() else x for x in re.findall(r'\d+|[a-z]+',fid(l).split('-')[1])]]
def res(m):
    a=[l for l in m[1].split('\n') if l]; b=[l for l in m[2].split('\n') if l]; ids={fid(l) for l in b}
    return '\n'.join(sorted([l for l in a if fid(l) not in ids]+b,key=key))+'\n'
t,n=re.subn(r'<<<<<<< HEAD\n(.*?)=======\n(.*?)>>>>>>> [^\n]*\n',res,t,flags=re.S); open(p,'w').write(t); print(n,'settled')
