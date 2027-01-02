import re,sys
f,ox,oy,oz=sys.argv[1],*map(int,sys.argv[2:5]); B={}
for l in open(f):
  m=re.match(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "([^"]*)"',l)
  if m: B[int(m[1])+ox,int(m[2])+oy,int(m[3])+oz]=m[4].replace('minecraft:','')
x0,x1,z0,z1=map(int,sys.argv[5:9]); ys=[int(y) for y in sys.argv[9].split(',')]
K={'magma_block':'M','lava':'L','cave_air':'.','air':'.','fire':'F'}
for y in ys:
  print('Y',y,'x',x0,'..',x1)
  for z in range(z0,z1+1): print(f'{z:4}',' '.join((lambda b:'?' if b is None else next((v for k,v in K.items() if b.split('{')[0]==k),'#' ))(B.get((x,y,z))) for x in range(x0,x1+1)))
