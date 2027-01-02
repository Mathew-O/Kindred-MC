import re,sys
p='docs/feature-spec.md'; t=open(p).read()
key=lambda l:[int(x) if x.isdigit() else x for x in re.findall(r'\d+|[a-z]+',re.match(r'\| (\S+)',l)[1].split('-')[1])]
def res(m):
    a=[l for l in m[1].split('\n') if l]; b=[l for l in m[2].split('\n') if l]
    ids={re.match(r'\| (\S+)',l)[1] for l in b}; both=[l for l in a if re.match(r'\| (\S+)',l)[1] in ids]
    assert not both,both
    return '\n'.join(sorted(a+b,key=lambda l:[(isinstance(x,str),x) for x in key(l)]))+'\n'
t,n=re.subn(r'<<<<<<< HEAD\n(.*?)=======\n(.*?)>>>>>>> [^\n]*\n',res,t,flags=re.S); open(p,'w').write(t); print(n,'settled')
