import re,sys,os,collections
sys.argv=[sys.argv[0]]+sys.argv[1:]
exec(open(os.path.dirname(os.path.abspath(__file__))+'/leaves.py').read().split('tot=collections')[0])
n=lv=0
for f in sys.argv[1:]:
    L,A=load(f); ix=[a for a,_ in A]
    for i,l in enumerate(L):
        m=re.search(r'(\w+) died at .*?: \w+ (was shot by|withered|was slain by Wither|was doomed to fall by Skel)[^(]*\(tick (\d+)',l)
        if not m or not re.search('Skeleton|Stray',l): continue
        n+=1; p,T=m[1],int(m[3]); seq=[]
        for j in range(i-1,max(0,i-1500),-1):
            t=tick(A,ix,j)
            if t is None: tt=T
            else: tt=t[0]
            if tt<T-200: break
            q=L[j]
            if not re.search(r'\b'+p+r'\b',q): continue
            if re.search(r'native_place COMPLETED \[Take cover from',q): seq.append(('up',round(tt-T)))
            elif re.search(r'native_place BLOCKED.*\[Take cover',q): seq.append(('REFUSED',round(tt-T)))
            elif 'goal at' in q:
                g=q.split('goal at')[1].split(': ',1)[-1].strip()[-55:]; seq.append((g,round(tt-T)))
        seq.reverse()
        left=any(a[0]=='up' and any('Back off from' in b[0] and 0<=b[1]-a[1]<=40 for b in seq[k+1:]) for k,a in enumerate(seq)); lv+=left
        print('LEFT' if left else 'no  ',os.path.basename(f)[:14],p,T,m[2],seq[-11:])
print(n,'deaths,',lv,'with a cover up and left within 200 ticks before')
