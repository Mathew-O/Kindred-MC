import sys,re,gzip,glob,collections
g,pat=sys.argv[1],re.compile(sys.argv[2])
for side in('branch','main'):
    for kind in ('run','alone'):
        lines=0;plays=set();floor=0;blaze=0
        for f in sorted(glob.glob(f'{g}/paired-{kind}-{side}-*/*.log.gz')):
            for l in gzip.open(f,'rt',errors='replace'):
                if pat.search(l):
                    lines+=1; m=re.search(r'\(Kindred\) (\S+)',l); plays.add((f,m and m.group(1)))
                d=re.search(r'(\S+) died at [^:]*: (.*?) \(tick',l)
                if d:
                    floor+='floor was lava' in d.group(2); blaze+='Blaze' in d.group(2)
        print(side,kind,'lines',lines,'plays',len(plays),'floor deaths',floor,'blaze deaths',blaze)
