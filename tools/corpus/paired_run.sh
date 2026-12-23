#!/usr/bin/env bash
# One corpus run for the paired gate (F-27a12), from an empty corpus world, in the checkout it is started in.
# usage: paired_run.sh OUT LIMIT      OUT.xml and OUT.log.gz are written; LIMIT is a run's wall-clock limit (60m)
# With KINDRED_CORPUS_ONLY set, that scene alone. The results are whole once every scene has ended, so a server that hangs at
# its own stop after that (F-22c158) loses nothing. One that hangs or dies before it is made again, twice at most, and said so:
# it is never written as failures. Exit 1 when no whole run could be made.
set -u
out=$1 limit=$2 module=companion-server-adapter
mkdir -p "$(dirname "$out")"
for attempt in 1 2 3; do
  rm -rf "$module/build/corpus/world" "$module/build/corpus/kindred"
  rm -f "$module/build/corpus-results.xml"
  timeout --kill-after=30s "$limit" bash ./gradlew --no-daemon --max-workers=2 ":$module:runCorpus" > "$out.log" 2>&1
  code=$?
  # A server left behind by the limit, so the next attempt starts alone.
  if [ $code -eq 124 ] || [ $code -eq 137 ]; then pkill -9 -f "fabric-api.gametest.report-file" || true; pkill -9 -f "org.gradle.launcher.daemon" || true; sleep "${PAIRED_RUN_REST:-5}"; fi
  if [ -s "$module/build/corpus-results.xml" ] && grep -aq "GAME TESTS COMPLETE" "$out.log"; then
    cp "$module/build/corpus-results.xml" "$out.xml"
    [ $code -eq 124 ] && echo "$out: hung at its stop, its scenes all ended; kept"
    grep -a "GAME TESTS COMPLETE\|required tests failed" "$out.log" || true
    gzip -f "$out.log"
    exit 0
  fi
  echo "$out: attempt $attempt lost (exit $code), made again"
  tail -5 "$out.log"
  gzip -c "$out.log" > "$out.lost-$attempt.log.gz"
  grep -aq -E "429|Could not (GET|download|resolve)" "$out.log" && sleep $((attempt * 60))
done
rm -f "$out.log"
echo "$out: a whole run could not be made" >&2
exit 1
