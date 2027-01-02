import re,glob,sys
for w in sys.argv[1:]:
    n=0;held=0;loss=[];died=0;br=0;cut=0;deaths=[];zero=0;dists=[]
    for f in glob.glob(w+'/*/console.txt'):
        op={}
        for l in open(f,errors='replace'):
            m=re.search(r'F-25c6n19: (\w+) braces at .* a blaze alight (\d+) off.*\(([\d.]+) health',l)
            if m: br+=1; op[m[1]]=float(m[3]); dists.append(int(m[2])); continue
            m=re.search(r'F-25c6n19: (\w+) held on at .*, (\d+) blocks set, (-?[\d.]+) health lost',l)
            if m: held+=1; loss.append(float(m[3])); op.pop(m[1],None); continue
            m=re.search(r': (\w+) died at .*doing "([^"]*)"',l)
            if m:
                deaths.append(('BRACE' if 'Brace' in m[2] else 'other', 'blaze' if 'Blaze' in l.split('(tick')[0] else 'x'))
    from collections import Counter
    print(w,'braces',br,'held on',held,'lost: none',sum(x<=0.05 for x in loss),'mean %.2f'%(sum(loss)/max(1,len(loss))),'>=4:',sum(x>=4 for x in loss),'deaths',Counter(deaths),'dist median',sorted(dists)[len(dists)//2] if dists else None)
