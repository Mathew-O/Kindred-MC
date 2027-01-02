import json,sys
T,n=sys.argv[1],int(sys.argv[2]); low=[x.lower() for x in sys.argv[3:]]; d=json.load(open(T)); c0=0
def go(o):
    global c0
    if isinstance(o,dict):
        for k in list(o):
            if k.split('.')[-1] in low:
                a,b=k.rsplit('.',1)
                for c in range(2,n+1): o[f'{a}.c{c:02d}{b}']=o[k]; c0+=1
            else: go(o[k])
    elif isinstance(o,list):
        for x in list(o):
            if isinstance(x,str) and x.split('.')[-1] in low:
                a,b=x.rsplit('.',1); o+=[f'{a}.c{c:02d}{b}' for c in range(2,n+1)]
            elif not isinstance(x,str): go(x)
go(d); json.dump(d,open(T,'w'),indent=1); print(c0)
