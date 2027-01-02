# pushguard.sh <members file> <main sha> <branch> <pj file>: pushes and opens the train only if main and every head stand where they stood
set -e; S=/tmp/claude-0/s/969527828572/scratchpad; R=repos/mathew-o/kindred-mc
git fetch -q origin main; case $(git rev-parse origin/main) in $2*) ;; *) echo MAIN MOVED; exit 1;; esac
for m in $(cat $1); do h=$(gh api $R/pulls/${m%%:*} --jq .head.sha); case $h in ${m##*:}*) ;; *) echo MOVED $m $h; exit 1;; esac; done
[ -z "$(git status --short)" ]; git push -q -u origin $3 2>&1 | grep -v remote || true; gh api -X POST $R/pulls --input $4 --jq '[.number,.head.sha]|@tsv'
