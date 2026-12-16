"""E-40 consoles: each burst of "Badly hurt" break-offs (one player, one second apart at most), with the
back-off lines in the 6 s before, the next goal/death line after, and a death within 10 s.
Usage: python3 -I badly_hurt_bursts.py CONSOLE.txt [...]  (REFACTOR, 2026-12-16, iteration 31 vs 32 read)"""
import re,sys
def sec(l):
    m=re.match(r'\[(\d\d):(\d\d):(\d\d)\]',l); return int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None
for f in sys.argv[1:]:
    L=open(f,errors='replace').read().splitlines(); print('==',f.rsplit('/',1)[-1])
    i=0
    while i<len(L):
        m=re.search(r'\]: (\w+) native_fight CANCELLED: Badly hurt',L[i])
        if not m: i+=1; continue
        p=m[1]; t=sec(L[i]); j=i; n=0; last=i
        while j<len(L) and sec(L[j]) is not None and sec(L[j])-sec(L[last])<=1:
            if re.search(rf'\]: {p} native_fight CANCELLED: Badly hurt',L[j]): n+=1; last=j
            elif re.search(rf'\]: {p} goal at ',L[j]) and 'Fight' not in L[j]: break
            j+=1
        back=[l for l in L[max(0,i-300):i] if re.search(rf'\]: {p} (native_goto COMPLETED \[Back off|heading turned)',l) and t-sec(l)<=6]
        nxt=next((l for l in L[last+1:last+400] if re.search(rf'\]: {p} (goal at|died at|native_retreat)',l)),'')
        died=next((l for l in L[last+1:last+600] if re.search(rf'\]: {p} died at',l) and sec(l)-sec(L[last])<=10),'')
        hp=re.search(r'health ([\d.]+)',L[i+1]) 
        print(f"{L[i][1:9]} {p} x{n} hp {hp[1] if hp else '?'} | before: {'; '.join(re.sub(r'^.*?\]: \w+ ','',b)[:70] for b in back[-2:]) or '-'} | next: {re.sub(r'^.*?\]: \w+ ','',nxt)[:90]} {'| DIED '+re.sub(r'^.*?: ','',died)[:60] if died else ''}")
        i=last+1
