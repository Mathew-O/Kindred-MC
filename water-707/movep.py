"""python3 tools/movep.py PLAYER.dat [x y z] : prints a saved player's place, or moves it there, still (Pos and Motion patched in place)."""
import sys,gzip,struct
p=sys.argv[1]; b=bytearray(gzip.open(p).read())
def at(name):
    tag=b'\x09'+struct.pack('>H',len(name))+name.encode()+b'\x06'+struct.pack('>i',3); i=[k for k in range(len(b)) if b.startswith(tag,k)]; return [k+len(tag) for k in i]
P,M=at('Pos'),at('Motion'); print('Pos',[struct.unpack('>3d',b[k:k+24]) for k in P],'Motion',len(M))
if len(sys.argv)>2:
    assert len(P)==1 and len(M)==1
    b[P[0]:P[0]+24]=struct.pack('>3d',*map(float,sys.argv[2:5])); b[M[0]:M[0]+24]=bytes(24); gzip.open(p,'wb').write(bytes(b)); print('moved')
