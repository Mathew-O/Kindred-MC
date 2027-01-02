import re,subprocess,sys
def rows(c):
    t=subprocess.run(['git','show',f'{c}:docs/feature-spec.md'],capture_output=True,text=True).stdout
    d={}
    for l in t.splitlines():
        m=re.match(r'^\| ([A-Z]+-[0-9A-Za-z]+) \| ([^|]*)\|',l)
        if m and m.group(1) not in d: d[m.group(1)]=m.group(2).strip()
    return d
rank=lambda s:3 if s.lower().startswith(('done','complete','closed')) else 2 if s.lower().startswith('in review') else 1 if s.lower().startswith(('in progress','parked')) else 0
a=rows(sys.argv[1]); b=rows(sys.argv[2])
for k in a:
    if k in b and rank(b[k])<rank(a[k]): print(f"REGRESS {k}: [{a[k][:50]}] -> [{b[k][:50]}]")
    if k not in b: print(f"GONE {k}")
