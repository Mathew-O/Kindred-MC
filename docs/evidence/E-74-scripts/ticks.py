"""Tick timing by game day from the "Kindred cost" lines of eight-player runs. Read-only, standard library only.
Usage: python3 -I ticks.py FOLDER, where FOLDER holds one unpacked e40-seed artifact each in dec101, on101, off101, dec2026, on2026, off2026."""
import glob,re,sys,json
base=sys.argv[1]
R=re.compile(r"Kindred cost: (?:world )?day (\d+): .*?heap in use (\d+) MB, high water (\d+) MB.*?server ticks (\d+): mean ([\d.]+) ms, p99 (over \d+|\d+) ms, (\d+) over 50 ms, longest ([\d.]+) ms")
for k in ('dec101','on101','off101','dec2026','on2026','off2026'):
    c=glob.glob(f'{base}/{k}/**/console.txt',recursive=True)[0]
    t=open(c,errors='replace').read()
    tot=ov=w=0
    for m in R.finditer(t):
        d,h,hw,n,mean,p,o,l=m.groups(); n=int(n);o=int(o); tot+=n;ov+=o;w+=n*float(mean)
        print(f"{k:8} day {d} ticks {n} mean {mean} p99 {p} over50 {o} ({100*o/n:.1f}%) longest {float(l):.0f} high {hw}MB")
    if tot: print(f"{k:8} ALL ticks {tot} mean {w/tot:.1f} over50 {ov} ({100*ov/tot:.2f}%)")
    b=json.load(open(glob.glob(f'{base}/{k}/**/build.json',recursive=True)[0])); print('   ', {x:b.get(x) for x in ('memory','extraMods','policy') if x in b})
