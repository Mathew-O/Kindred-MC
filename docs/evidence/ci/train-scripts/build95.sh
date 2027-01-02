# build94.sh: train 95 anew on main
S=/tmp/claude-0/s/969527828572/scratchpad; cd $S/wt-t96; git fetch -q origin main; [ "$(git branch --show-current)" = claude/train-1228-97 ] || git checkout -q -b claude/train-1228-97 origin/main; git reset -q --hard origin/main; : > $S/m99.txt
for m in "$@"; do git fetch -q origin pull/${m%%:*}/head; bash $S/hand99.sh $m && echo $m >> $S/m99.txt || { echo STOP $m; git status --short | grep -E '^(UU|AA|DU|UD)'; exit 1; }; done
python3 tools/support-batch-01/support.py tracker >/dev/null; echo tracker $?; git log --oneline --first-parent -9
