import re,sys
t=open(sys.argv[1]).read(); print(t[:200].replace('\n',' '))
d={}
for m in re.finditer(r'pos:\s*\[\s*(-?\d+)[^,]*,\s*(-?\d+)[^,]*,\s*(-?\d+)[^\]]*\],\s*state:\s*"([^"]+)"',t): d[tuple(map(int,m.group(1,2,3)))]=m[4]
if not d:
    for m in re.finditer(r'state:\s*"?([^",}]+(?:\{[^}]*\})?)"?,\s*pos:\s*\[\s*(-?\d+)[^,]*,\s*(-?\d+)[^,]*,\s*(-?\d+)',t): d[tuple(map(int,m.group(2,3,4)))]=m[1]
print(len(d))
for y in range(6,18): print(y,[str(d.get((16+dx,y,16+dz)))[:34] for dx,dz in ((0,0),(1,0),(-1,0),(0,1),(0,-1))])
