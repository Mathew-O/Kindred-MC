import re,glob,bisect,collections,os
C=collections.Counter; D={'c18':'../a/c18','c19':'../a/c19','c20':'../t20','c21':'../t21'}; R=C(); ex=[]; txt=C()
for b in D:
  for f in sorted(glob.glob(D[b]+'/*/*/console.txt')):
    s=f.split('/')[-2]; L=[re.sub(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?','',l.rstrip('\n')) for l in open(f,errors='replace')];at=[];tk=[]
    for i,l in enumerate(L):
        m=re.search(r'asked again at tick (\d+)',l) or re.search(r' died at .*\(tick (\d+)',l)
        if m and (not tk or int(m[1])>=tk[-1]): at.append(i);tk.append(int(m[1]))
        m=re.search(r'crafting_table lying at .*?: in sight (.*)',l)
        if m: txt[re.sub(r'-?\d+(\.\d+)?','N',m[1])[:170]]+=1
    def tick(i):
        k=bisect.bisect(at,i); return tk[0] if k==0 else tk[-1] if k==len(at) else int(tk[k-1]+(tk[k]-tk[k-1])*(i-at[k-1])/max(1,at[k]-at[k-1]))
    for p in('Kindred','Sol','Echo'):
      own=[(tick(i),l) for i,l in enumerate(L) if re.search(r'\b%s\b'%p,l[:70])]; w='Overworld'; open_=None
      def done(t,how):
        global open_
      for t,l in own:
        m=re.match(p+r' steps through the portal from (\w+)',l)
        end=None
        if m: end='left standing'; nw='Nether' if m[1]=='overworld' else 'Overworld'
        elif re.match(p+r' died at ',l): end='dead'; nw='Overworld'
        elif 'native_place COMPLETED [Place a crafting table]' in l: end='left standing'; nw=w
        elif 'picked up 1 minecraft:crafting_table' in l: end='had back'; nw=w
        if open_ and (end or t-open_[0]>2400):
          e=end or 'left standing'; k='gold' if open_[2] and all('gold' in c for c in open_[2]) else 'pickaxe' if any('pickaxe' in c for c in open_[2]) else 'nothing made' if not open_[2] else 'other'
          R[open_[1],k,e,b]+=1
          if open_[1]=='Nether' and k=='gold' and e=='left standing': ex.append((b,s,p,open_[0],open_[3][:3]))
          open_=None
        if end: w=nw
        if 'native_place COMPLETED [Place a crafting table]' in l: open_=(t,w,[],[])
        elif open_:
          m=re.search(r'native_craft COMPLETED \[Craft ([^\]]*)\]',l)
          if m: open_[2].append(m[1])
          elif open_[2] and ' goal at ' in l: open_[3].append(re.sub(r'.*goal at [-0-9 ]+: ','',l)[:90])
for w in('Nether','Overworld'):
  for k in('gold','pickaxe','other','nothing made'):
    print(w,k,{e:(sum(R[w,k,e,b] for b in D),[R[w,k,e,b] for b in D]) for e in('had back','left standing','dead')})
for x in ex[:14]: print(*x)
for k,v in txt.most_common(6): print(v,k)
