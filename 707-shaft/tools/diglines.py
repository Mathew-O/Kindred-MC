"""diglines.py NAME...: Sol's own lines (not goals, not plans) about the dig down, water, marks, farther starts and headway, with ticks; runs of the same line folded."""
import re,sys
for n in sys.argv[1:]:
    print('==',n);t=0;last=None;c=0
    for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k:t=max(t,int(k[1]))
        s=re.sub(r'^\[[^]]*\] \[[^]]*\]: ','',l.rstrip())
        if 'Sol' in s and not re.search(r'Sol goal at|COMPLETED|futile|planned a way|asked again|picked up|forgotten',s) and re.search(r'dig down|farther|F-25c6k(4|3|24|24d|20a|6a)\)|F-25c6k24d|headway|descent|died',s):
            print(' ',t,s[:300])
