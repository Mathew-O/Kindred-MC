"""On each kept ground: which kind of step reaches 12 blocks away (level) or the top of the kept box. Offline, reads the whole kept box: an upper bound, not the player's knowledge."""
import sys,heapq,re,json,math
import show as H
FAR=12
def solve(j,B,mode,blocks):
    X,Y,Z=j['size']; a=tuple(math.floor(v) for v in j['at'])
    c=lambda p: H.cell(B[p]) if p in B else '.'
    ins=lambda p: 0<=p[0]<X and 0<=p[1]<Y and 0<=p[2]<Z
    N6=[(1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,1,0),(0,-1,0)]
    ad=lambda p,d:(p[0]+d[0],p[1]+d[1],p[2]+d[2])
    lava=lambda p: any(c(ad(p,d)) in 'Ll' for d in N6) or c(p) in 'Ll'
    wet=lambda p: any(c(ad(p,d)) in 'Ww~' for d in N6)
    water=lambda p: c(p) in 'Ww~'
    free=lambda p: c(p) in '.,Pw' or water(p)
    def opn(p):  # cost to have it open, or None
        if not ins(p): return None
        if c(p) in 'Ll': return None
        if water(p): return 0 if mode>=3 or c(p)=='w' else None
        if free(p): return 0
        if mode<2 or c(p) in 'B': return None
        if lava(p): return None
        if wet(p) and mode<3: return None
        return 1
    stand=lambda p: ins(ad(p,(0,-1,0))) and not free(ad(p,(0,-1,0))) and c(ad(p,(0,-1,0))) not in 'Ll'
    best={(a,0):(0,0)}; q=[(0,0,a,0,None)]; par={}
    while q:
        d,s,p,u,_=heapq.heappop(q)
        if best.get((p,u),(9e9,))[0]<d: continue
        head=ad(p,(0,1,0)); under=water(head)
        if max(abs(p[0]-a[0]),abs(p[2]-a[2]))>=FAR or p[1]>=Y-3 and p[1]-a[1]>=4:
            return dict(digs=d//10,steps=s,to=(p[0]-a[0],p[1]-a[1],p[2]-a[2]))
        def go(p2,cost,s2=1):
            u2=u+1 if water(ad(p2,(0,1,0))) else 0
            if u2>20: return
            k=(p2,u2)
            if k not in best or d+cost<best[k][0]: best[k]=(d+cost,); heapq.heappush(q,(d+cost,s+s2,p2,u2,None))
        inw=water(p)
        for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
            n=ad(p,(dx,0,dz)); o1,o2=opn(n),opn(ad(n,(0,1,0)))
            if o1 is not None and o2 is not None:
                cost=(o1+o2)*10+1
                m=n
                if water(n) and mode>=3 or stand(n): go(n,cost)
                else:
                    for k in range(1,4):
                        m=ad(n,(0,-k,0))
                        if not ins(m) or not free(m): break
                        if stand(m) or water(m) and (mode>=3 or c(m)=='w'): go(m,cost,1); break
                    if mode>=2 and blocks>4 and free(ad(n,(0,-1,0))) and ins(ad(n,(0,-1,0))) and not (c(ad(n,(0,-1,0))) in 'Ll') : go(n,cost+12)
            # step up
            n=ad(p,(dx,1,dz)); o=[opn(ad(p,(0,2,0))),opn(n),opn(ad(n,(0,1,0)))]
            if None not in o and stand(n): go(n,sum(o)*10+2)
        n=ad(p,(0,1,0)); o=opn(ad(p,(0,2,0)))
        if o is not None and (inw and mode>=3): go(n,o*10+1)
        elif o is not None and mode>=2 and blocks>4: go(n,o*10+12)
        n=ad(p,(0,-1,0)); o=opn(n)
        if o is not None and mode>=2 and (stand(n)): go(n,o*10+1)
        if inw and mode>=3 and o is not None and free(n): go(n,1)
    return None
if __name__=='__main__':
    for n,g in enumerate(H.G,1):
        K=H.kept(g)
        if not K: print(n,g[0]['batch'],g[0]['seed'],g[0]['who'],round(sum(x['m'] for x in g),1),'no kept moment'); continue
        for t,d in [K[0],K[len(K)//2],K[-1]] if len(K)>2 else K:
            j,B=H.load(d); bl=sum(i['stack']['count'] for i in j['inventory'] if re.search('cobble|dirt|netherrack|stone|andesite|granite|diorite',i['stack']['id']) and not re.search('pickaxe|sword|axe|hoe|shovel',i['stack']['id']))
            r=[solve(j,B,m,bl) for m in(1,2,3)]
            print(n,g[0]['batch'],g[0]['seed'],g[0]['who'],round(sum(x['m'] for x in g),1),'t',t,'hp',round(j['health'],1),'food',j['food'],'blocks',bl,'pick',any('pickaxe' in i['stack']['id'] for i in j['inventory']),'| walk',r[0] and (r[0]['steps'],r[0]['to']),'| dry dig',r[1] and (r[1]['digs'],r[1]['to']),'| water',r[2] and (r[2]['digs'],r[2]['to']))
