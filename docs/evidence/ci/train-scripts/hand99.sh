# hand65.sh <n:sha>: hand.sh with train 65's own files (both sides kept; #812's and #907's one line by fix65.py)
S=/tmp/claude-0/s/969527828572/scratchpad; R=repos/mathew-o/kindred-mc; n=${1%%:*}; h=${1##*:}; full=$(gh api $R/pulls/$n --jq .head.sha); b=$(gh api $R/pulls/$n --jq .head.ref)
git rev-parse -q --verify MERGE_HEAD >/dev/null && { echo "A merge is under way here"; exit 1; }
case $full in $h*) ;; *) echo "MOVED #$n $full"; exit 1;; esac
G="git -c user.name=Claude -c user.email=noreply@anthropic.com -c merge.conflictStyle=diff3"
printf 'Train 95: merge #%s (%s) at %s\n\nCo-Authored-By: Claude <noreply@anthropic.com>\nClaude-Session: https://claude.ai/code/session_01Jdb9QmfBM29H7e6t66R38q\n' $n $b ${full:0:8} > $S/tm.txt
$G merge -q --no-ff -F $S/tm.txt $full >/dev/null 2>&1 && { echo "#$n clean"; exit; }
f=$(git diff --name-only --diff-filter=U | grep -E "docs/validation.md|StrongholdLeg.java|fabric/PlayerRuntime.java|PortalRunCampaign.java|NativeFightAction.java|scene-history.md")
[ "$n" = 1179 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fix1179.py || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1176 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fix1176.py || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1188 ] && { python3 -I $S/fix1188.py || exit 1; git add companion-server-adapter/src/gametest/java/dev/kindred/fabric/NativeHungryCrossingGameTests.java companion-server-adapter/src/main/java/dev/kindred/fabric/PlayerRuntime.java; f=$(echo "$f" | grep -v PlayerRuntime.java); }
[ "$n" = 1189 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fix1189.py || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1197 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fix1197.py || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1209 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fixrows.py F-25c6i34 || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1213 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fixtails.py F-25c6i33 ours:F-25c6k35 F-25c6k45 F-25c6k48 || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1220 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fixrows.py F-25c6n32 F-25c6n34 F-25c6n35 F-25c6n40 || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1226 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fixtails.py F-25c6n32 || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1241 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fix1241.py || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1240 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fix1240.py || exit 1; git add docs/feature-spec.md; }
git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/rows95.py || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1230 ] && git diff --name-only --diff-filter=U | grep -q feature-spec && { python3 -I $S/fix1230.py || exit 1; git add docs/feature-spec.md; }
[ "$n" = 1174 ] && git diff --name-only --diff-filter=U | grep -q FixtureGround && { python3 -I $S/fix1174.py || exit 1; git add companion-server-adapter/src/gametest/java/dev/kindred/fabric/FixtureGround.java; }
if false; then python3 -I $S/fix72.py || exit 1; elif false; then python3 -I $S/fix65.py $n || exit 1; o=$(echo "$f" | grep -v "\.java"); [ -z "$o" ] || python3 -I $S/both.py $o || exit 1; else python3 -I $S/both.py $f || exit 1; fi; [ -z "$f" ] || git add $f
if [ -n "$(git ls-files -u)" ]; then git diff --name-only --diff-filter=U | xargs git checkout -q --merge --; python3 -I $S/train73.py resolve > $S/res.txt || { cat $S/res.txt; exit 1; }; fi
git diff --cached | grep -qE '^\+(<<<<<<<|>>>>>>>|\|\|\|\|\|\|\|) ' && { echo "markers left"; exit 1; }
[ -z "$(git ls-files -u)" ] && $G commit -q -F $S/tm.txt && echo "#$n by hand: $f $(grep BOTH $S/res.txt)"
