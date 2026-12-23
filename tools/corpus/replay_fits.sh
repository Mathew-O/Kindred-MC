#!/usr/bin/env bash
# Whether last week's main builds with this week's replay code and scenes on it (F-27a12's weekly run), before any run is made.
# usage: replay_fits.sh THIS OTHER DIR      (commits; run in a checkout that has both. DIR is made, OTHER checked out in it)
# Exit 0 when it builds; 2 when it does not, saying so: nothing is judged; 1 when that could not be told (a download failed).
set -u
this=$(git rev-parse --verify "$1^{commit}") || exit 1
other=$(git rev-parse --verify "$2^{commit}") || exit 1
dir=$3 module=companion-server-adapter
git worktree add -q --detach "$dir" "$other" || exit 1
trap 'git worktree remove --force "$dir" 2>/dev/null' EXIT
rm -rf "$dir/$module/src/corpus"
git -C "$dir" checkout -q "$this" -- "$module/src/corpus" "$module/src/gametest/java/dev/kindred/fabric/ReplayGameTests.java" || exit 1
log=$(mktemp)
for attempt in 1 2 3; do
  if (cd "$dir" && bash ./gradlew --no-daemon --max-workers=2 ":$module:compileCorpusJava") > "$log" 2>&1; then
    echo "The other side, ${other:0:8}, builds with the replay code of ${this:0:8}"
    exit 0
  fi
  if grep -aq "error: " "$log"; then
    echo "**Not judged this week:** the replay's own code needs something last week's main hasn't got. No run was made, and the gates go on."
    echo
    echo "${other:0:8} with the replay code of ${this:0:8}:"
    grep -a -A1 "error: " "$log" | sed "s|$dir/||" | head -12 | sed 's/^/    /'
    exit 2
  fi
  grep -aq -E "429|Could not (GET|download|resolve)" "$log" || break
  sleep $((attempt * ${REPLAY_FITS_REST:-60}))
done
tail -20 "$log"
echo "Whether the other side builds could not be told" >&2
exit 1
