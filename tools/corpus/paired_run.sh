#!/usr/bin/env bash
# One corpus run for the paired gate (F-27a12), from an empty corpus world, in the checkout it is started in.
# usage: paired_run.sh OUT LIMIT      OUT.xml and OUT.log.gz are written; LIMIT is a run's wall-clock limit (60m)
# With KINDRED_CORPUS_ONLY set, that scene alone. The results are whole once every scene has ended, so a server that hangs at
# its own stop after that (F-22c158) loses nothing. One that hangs or dies before it is made again, twice at most, and said so:
# it is never written as failures. A download refused with 429 (Too Many Requests) uses up none of the three tries, as nothing was
# played: it is asked again after a wait, longer each time and partly by chance, so that the jobs do not all come back at once, for
# half an hour of waiting in all. Exit 1 when no whole run could be made.
set -u
out=$1 limit=$2 module=companion-server-adapter
mkdir -p "$(dirname "$out")"
attempt=1 refused=0 waited=0 patience=${PAIRED_RUN_PATIENCE:-1800} pause=${PAIRED_RUN_PAUSE:-60}
while [ $attempt -le 3 ]; do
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
  # Gradle's own words for a refused download, with no server started: in the game's log a 429 is a tick or a place.
  if ! grep -aq "\[Server thread/" "$out.log" && grep -aqE "status code 429|Too Many Requests" "$out.log"; then
    refused=$((refused + 1))
    gzip -c "$out.log" > "$out.refused-$refused.log.gz"
    if [ $waited -ge $patience ]; then
      echo "$out: a download refused, 429 Too Many Requests, $refused times over $waited s of waiting; given up"
      break
    fi
    wait=$((pause / 2 + RANDOM % (pause + 1)))
    [ $wait -gt $((patience - waited)) ] && wait=$((patience - waited))
    echo "$out: a download refused, 429 Too Many Requests; nothing played, no try used up; asked again in $wait s"
    sleep $wait
    waited=$((waited + wait)) pause=$((pause * 2))
    continue
  fi
  echo "$out: attempt $attempt lost (exit $code), made again"
  tail -5 "$out.log"
  gzip -c "$out.log" > "$out.lost-$attempt.log.gz"
  grep -aq -E "Could not (GET|download|resolve)" "$out.log" && sleep $((attempt * 60))
  attempt=$((attempt + 1))
done
rm -f "$out.log"
echo "$out: a whole run could not be made" >&2
exit 1
