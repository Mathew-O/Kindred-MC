import re,sys
exec(compile(open('tools/corridor.py').read().split("G={")[0],'c','exec'))
def pr(n):
    tick=0;dig=None;first=None;low=None;clock=[];cross=None;lasty=None;ends=[]
    for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: tick=int(k[1])
        if 'Sol' not in l: continue
        if 'Sol dig down to the portal: begun' in l:
            dig=tick; first=first or tick
        e=re.search(r'Sol dig down to the portal: from (Y -?\d+ to Y -?\d+), ended (.{0,70})',l)
        if e: ends.append((tick,e[1],e[2])); dig=None
        h=re.search(r'made no headway.*?best (-?[\d.]+) off',l)
        if h and 'goal at' not in l: clock.append((tick,h[1],'dig open' if dig is not None else 'no dig'))
        if 'We Need to Go Deeper' in l and cross is None: cross=tick
        g=re.search(r'INFO\]: Sol goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if g: lasty=tuple(map(int,g.groups()[:3]))+(g[4][:80],)
    return dict(n=n,first=first,cross=cross,corridor=read(n)['ticks'],clock=clock,last=lasty,ends=ends[-3:],died=[d for d in read(n)['died'] if d.startswith('Sol')])
if __name__=='__main__':
    for n in sys.argv[1:]:
        r=pr(n); print(n,'| corridor',r['corridor'],'| first dig',r['first'],'| crossed',r['cross'],'| end',r['last'],'| clock',r['clock'],'| Sol died',len(r['died'])); 
        for e in r['ends'][:2]: print('      ',e)
