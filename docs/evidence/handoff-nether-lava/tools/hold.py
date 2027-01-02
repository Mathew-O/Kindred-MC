import re,glob,sys,json,collections
SE='101 202 303 404 505 606 707 8675309 20261030 31102026'.split()
def load(a,s):
    f=glob.glob(f'z{a}/{s}/*/console.txt')[0]
    return [re.sub(r'^\[[^]]*\] \[[^]]*\]:? (\(\w+\) )?','',l) if l.startswith('[') else l for l in open(f,errors='replace').read().split('\n')]
if __name__=='__main__':
  for a in ('a16','b16'):
    c=collections.Counter()
    for s in SE:
      L=load(a,s)
      for l in L:
        for k in ('crossing held: given up','; ended: ','steps through the portal from overworld','goes home for food','F-25c4ea3'):
          if k in l: c[k]+=1
        m=re.search(r'; ended: ([^;]*);',l)
        if m: c['END '+m[1]]+=1
    print(a); [print('  ',v,k) for k,v in c.most_common()]
