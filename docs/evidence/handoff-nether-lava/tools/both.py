import re,sys
p=sys.argv[1]; t=open(p).read(); t,n=re.subn(r'<<<<<<< HEAD\n(.*?)=======\n(.*?)>>>>>>> [^\n]*\n',lambda m:m[1]+m[2],t,flags=re.S); open(p,'w').write(t); print(n)
