"""Diagnosis-only block dump from a region folder: x,y,z=block for a box, as the 707 portal box. No dependencies."""
import sys, struct, zlib, io, math, os
def rd(f, n): return f.read(n)
def tag(f, t):
    if t == 1: return struct.unpack('>b', rd(f,1))[0]
    if t == 2: return struct.unpack('>h', rd(f,2))[0]
    if t == 3: return struct.unpack('>i', rd(f,4))[0]
    if t == 4: return struct.unpack('>q', rd(f,8))[0]
    if t == 5: return struct.unpack('>f', rd(f,4))[0]
    if t == 6: return struct.unpack('>d', rd(f,8))[0]
    if t == 7: n = struct.unpack('>i', rd(f,4))[0]; return rd(f, n)
    if t == 8: n = struct.unpack('>H', rd(f,2))[0]; return rd(f, n).decode('utf-8', 'replace')
    if t == 9:
        et = rd(f,1)[0]; n = struct.unpack('>i', rd(f,4))[0]; return [tag(f, et) for _ in range(n)]
    if t == 10:
        d = {}
        while True:
            et = rd(f,1)[0]
            if et == 0: return d
            name = rd(f, struct.unpack('>H', rd(f,2))[0]).decode('utf-8','replace'); d[name] = tag(f, et)
    if t == 11: n = struct.unpack('>i', rd(f,4))[0]; return list(struct.unpack('>%di' % n, rd(f, 4*n)))
    if t == 12: n = struct.unpack('>i', rd(f,4))[0]; return list(struct.unpack('>%dq' % n, rd(f, 8*n)))
    raise ValueError(t)
def chunk(region_dir, cx, cz):
    p = os.path.join(region_dir, 'r.%d.%d.mca' % (cx >> 5, cz >> 5))
    with open(p, 'rb') as f:
        f.seek(4 * ((cx & 31) + (cz & 31) * 32)); off = int.from_bytes(f.read(3), 'big'); 
        if off == 0: return None
        f.seek(off * 4096); length, comp = struct.unpack('>ib', f.read(5)); data = f.read(length - 1)
    raw = zlib.decompress(data) if comp == 2 else data
    b = io.BytesIO(raw); t = b.read(1)[0]; b.read(struct.unpack('>H', b.read(2))[0]); return tag(b, t)
cache = {}
def block(region_dir, x, y, z):
    key = (x >> 4, z >> 4)
    if key not in cache: cache[key] = chunk(region_dir, *key)
    c = cache[key]
    if c is None: return 'ungenerated'
    for s in c.get('sections', []):
        if s['Y'] != (y >> 4): continue
        bs = s.get('block_states')
        if not bs: return 'air'
        pal = bs['palette']; data = bs.get('data')
        if not data: return pal[0]['Name'].split(':')[-1]
        bits = max(4, math.ceil(math.log2(len(pal)))); per = 64 // bits
        i = (y & 15) * 256 + (z & 15) * 16 + (x & 15)
        v = (data[i // per] & ((1 << 64) - 1)) >> ((i % per) * bits) & ((1 << bits) - 1)
        return pal[v]['Name'].split(':')[-1]
    return 'air'
if __name__ == '__main__':
    d, x0, x1, y0, y1, z0, z1 = sys.argv[1], *map(int, sys.argv[2:8])
    for y in range(y0, y1 + 1):
        for z in range(z0, z1 + 1):
            for x in range(x0, x1 + 1): print('%d,%d,%d=%s' % (x, y, z, block(d, x, y, z)))
