import re
# As rows.py, but a row on both sides is main's.
p='docs/feature-spec.md'; t=open(p).read()
id=lambda l:re.match(r'\| (\S+)',l)[1]
key=lambda l:[(isinstance(x,str),x) for x in [int(x) if x.isdigit() else x for x in re.findall(r'\d+|[a-z]+',id(l).split('-')[1])]]
def res(m):
    a=[l for l in m[1].split('\n') if l]; b=[l for l in m[2].split('\n') if l]; ids={id(l) for l in b}
    return '\n'.join(sorted([l for l in a if id(l) not in ids]+b,key=key))+'\n'
t,n=re.subn(r'<<<<<<< HEAD\n(.*?)=======\n(.*?)>>>>>>> [^\n]*\n',res,t,flags=re.S); open(p,'w').write(t); print(n,'settled')
