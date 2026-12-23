"""circle.py NAME...: ticks Sol spends in a circle: its goal lines keep to the same two cells (or one) for over 1,200 ticks (away from them under 200 at a time), with three or more different
steps, one of them come back to at least five times. Numbers in a step's name are dropped. Ticks from the console's tick marks."""
import re,sys,collections
def rounds(n):
    t=0; G=[]
    for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: t=max(t,int(k[1]))
        m=re.search(r'\]: Sol goal at (-?\d+ -?\d+ -?\d+): (.*)',l)
        if m: G.append((t,m[1],re.sub(r'-?\d+','#',re.sub(r' \(tried elsewhere.*?\)','',m[2])).strip()))
    out=[]; i=0
    while i<len(G):
        # The two cells of the next stretch; other cells are let by for under 200 ticks at a time.
        cells=[]; j=i; away=None
        for k in range(i,len(G)):
            if G[k][1] in cells: j=k; away=None
            elif len(cells)<2: cells.append(G[k][1]); j=k; away=None
            else:
                away=G[k][0] if away is None else away
                if G[k][0]-away>=200: break
        end=G[j+1][0] if j+1<len(G) else t
        steps=collections.Counter(g[2] for g in G[i:j+1] if g[1] in cells)
        if end-G[i][0]>1200 and len(steps)>=3 and steps.most_common(1)[0][1]>=5:
            out.append((G[i][0],end,sorted(cells),steps.most_common(3))); i=j+1
        else: i+=1
    return out
if __name__=='__main__':
    for n in sys.argv[1:]:
        r=rounds(n); print(n,'circle ticks',sum(b-a for a,b,_,_ in r),[(a,b,c,s[0]) for a,b,c,s in r])
