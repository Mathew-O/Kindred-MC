#!/bin/bash
# usage: idscan.sh <repo-dir>   (lists IDs added to docs/feature-spec.md by each open PR; flags collisions)
cd "$1" || exit 1
git fetch -q origin main
out=$(mktemp -d)
for page in 1 2; do gh api "repos/Mathew-O/Kindred-MC/pulls?state=open&per_page=100&page=$page" --jq '.[] | select(.title | startswith("Merge train") | not) | "\(.number) \(.head.sha)"'; done > $out/prs
while read n sha; do
  git fetch -q origin $sha 2>/dev/null || continue
  mb=$(git merge-base origin/main $sha)
  git diff $mb $sha -- docs/feature-spec.md | grep -E '^\+\| [A-Z]+-[0-9A-Za-z-]+ \|' | sed -E 's/^\+\| ([A-Z]+-[0-9A-Za-z-]+) \|.*/\1/' | sort -u | while read id; do
    txt=$(git show $sha:docs/feature-spec.md | grep -F "| $id |" | head -1 | md5sum | cut -c1-8)
    base=$(git show $mb:docs/feature-spec.md | grep -cF "| $id |")
    echo "$id #$n $txt base=$base"
  done
done < $out/prs > $out/added
git show origin/main:docs/feature-spec.md > $out/main.md
python3 -I - "$out/added" "$out/main.md" <<'PY'
import sys,collections,re,hashlib
added=collections.defaultdict(list)
for l in open(sys.argv[1]):
    i,pr,h,b=l.split(); added[i].append((pr,h,b))
main={}
for l in open(sys.argv[2]):
    m=re.match(r'^\| ([A-Z]+-[0-9A-Za-z-]+) \|',l)
    if m and m.group(1) not in main: main[m.group(1)]=hashlib.md5(l.encode()).hexdigest()[:8]
new={i:v for i,v in added.items() if any(b=='base=0' for _,_,b in v)}
print('IDs new to their PR (not in its merge base):')
for i in sorted(new): print(' ',i,' '.join(p for p,_,_ in new[i]))
print('COLLISIONS:')
n=0
for i,v in sorted(new.items()):
    prs={p for p,_,b in v if b=='base=0'}
    if len(prs)>1: print(f'  {i}: added by {sorted(prs)}'); n+=1
    if i in main: print(f'  {i}: added by {sorted(prs)} and already on main'); n+=1
print(f'  {n} found' if n else '  none')
PY
