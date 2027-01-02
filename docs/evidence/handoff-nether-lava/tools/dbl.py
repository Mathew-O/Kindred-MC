import re,sys
for f in sys.argv[1:]:
    print('==',f[-12:]); ev=[];at={}
    for l in open(f,errors='replace'):
        m=re.search(r'\(Kindred\) (AT|STEP Hogtoss|LOOK Hogtoss|BLOW Hogtoss|REACH Hogtoss|Toss \(Hogtoss\)) ?(.*)',l)
        if not m: continue
        k=m[1].split()[0]
        if k=='AT':
            t=int(re.search(r't(\d+)',m[2])[1]); at[t]=m[2]
        ev.append((k,m[2].strip()))
    # after each toss coming down under 6 from lava, what follows till next toss
    i=0; n=len(ev)
    for i,(k,v) in enumerate(ev):
        if k=='Toss':
            d=float(re.search(r'down (\S+)',v)[1])
            if d>=6: continue
            seg=[]
            for k2,v2 in ev[i+1:]:
                if k2=='Toss': nxt=v2; break
                seg.append((k2,v2))
            else: nxt='-'
            A=[v2 for k2,v2 in seg if k2=='AT']; st=[v2 for k2,v2 in seg if k2=='STEP']; lk=[v2 for k2,v2 in seg if k2=='LOOK']; rc=[v2 for k2,v2 in seg if k2=='REACH']
            off=[float(re.search(r'off (\S+)',a)[1]) for a in A]; gr=sum('ground true' in a for a in A)
            print('down %.2f'%d,'| ticks',len(A),'ground',gr,'in reach',len(rc),'| step ticks',sum(' on ' in x for x in st),'ends',[re.sub(r'.*t\d+ (.*?) left (\S+).*',r'\1 \2',x) for x in st if ' on ' not in x],'| looks',[re.sub(r'Hogtoss ','',x) for x in lk],'| most off %.2f'%max(off or [0]),'last %.2f'%(off[-1] if off else 0),'| next:',nxt[:75])
