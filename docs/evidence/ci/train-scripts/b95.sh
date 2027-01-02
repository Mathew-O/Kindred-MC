S=/tmp/claude-0/s/969527828572/scratchpad; cd $S; bash build95.sh 1261:cea66156 1259:ab7ecc41 1260:bfa7f666 1262:b3af9c17 1263:45bb51da 1264:812e4d64 1255:b270585d "$@" || exit 1; cd wt-t96
python3 -I - <<'P'
p='docs/evidence/F-25c4ea2.md'; t=open(p).read(); a='([F-25c6n25](F-25c6n25.md), on its branch)'; assert t.count(a)==1; open(p,'w').write(t.replace(a,'(F-25c6n25, on its branch)'))
P
git add -A; printf "Train 95: a link to a page that is on its own branch only, taken off F-25c4ea2's page\n\nCo-Authored-By: Claude <noreply@anthropic.com>\nClaude-Session: https://claude.ai/code/session_01Jdb9QmfBM29H7e6t66R38q\n" > $S/cm.txt; git -c user.name=Claude -c user.email=noreply@anthropic.com commit -q -F $S/cm.txt; git log --oneline -1
