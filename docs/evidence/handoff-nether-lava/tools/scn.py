import re,gzip,sys,glob
# scene id of a body: nearest "Corpus scene X placed at" to its login
def scenes(p):
    o=gzip.open if p.endswith('gz') else open
    pl=[];lg={}
    for l in o(p,'rt',errors='replace'):
        m=re.search(r'Corpus scene (\S+) placed at (-?\d+), (-?\d+), (-?\d+)',l)
        if m: pl.append((m[1],int(m[2]),int(m[4])))
        m=re.search(r'(R\w{7}_1)\[.*logged in.*at \((\S+), \S+, (\S+?)\)',l)
        if m:
            x,z=float(m[2]),float(m[3]); lg[m[1]]=min(pl[-400:],key=lambda s:abs(s[1]-x)+abs(s[2]-z))[0]
    return lg
if __name__=='__main__':
    lg=scenes(sys.argv[1]); print({k:lg.get(k) for k in sys.argv[2:]})
