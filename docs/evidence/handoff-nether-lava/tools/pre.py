# for each stretch of End:Nether waits: length, last non-wait lines before, and refusal lines within
import re,collections,sys
from ep import load,SEEDS
ref=collections.Counter()
for b in ('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load(f'{b}/{s}/{s}/console.txt'); st={};last={}
    for i,l in enumerate(L):
      m=re.match(r'(Kindred|Sol|Echo) goal at (\S+) (\S+) (\S+): (.*)',l)
      if m: st[m[1]]=m[5]
      m=re.match(r'(Kindred|Sol|Echo) native_wait COMPLETED \[Wait for daylight',l)
      if m: last[m[1]]=tick(i)
      m=re.match(r'(?:F-\S+ )?(Kindred|Sol|Echo) (.*)',l)
      if m and st.get(m[1],'').startswith('End: Nether') and m[1] in last and tick(i)-last[m[1]]<200:
        x=re.sub(r'-?\d+(\.\d+)?','#',m[2])[:150]; ref[x]+=1
for k,v in ref.most_common(70): print(v,k)
