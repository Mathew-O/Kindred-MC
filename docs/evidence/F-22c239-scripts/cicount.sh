#!/bin/bash
# F-22c239: every Build and test run since 11:00 UTC, every attempt; each gametests job's log grepped for the Unfed case's lines.
S=${S:-.}  # where its tables and logs go (see the page)
if [ ! -s $S/ci_jobs.tsv ]; then
awk -F'\t' '$4>="2026-12-27T11:00"' $S/ci_runs.tsv | while IFS=$'\t' read id br sha at att concl; do
  gh api "repos/mathew-o/kindred-mc/actions/runs/$id/jobs?filter=all&per_page=100" --jq ".jobs[]|select(.name|startswith(\"gametests\"))|select(.conclusion==\"success\" or .conclusion==\"failure\")|[\"$id\",\"$br\",\"$sha\",.id,.name,.conclusion,.run_attempt]|@tsv" >> $S/ci_jobs.tsv
done
fi
: > $S/ci_unfed.tsv; : > $S/ci_fetchfail.txt
while IFS=$'\t' read id br sha jid jn jc ja; do
  ok=0
  for try in 1 2 3; do
    if gh api repos/mathew-o/kindred-mc/actions/jobs/$jid/logs > $S/cilogs/cur.log 2>/dev/null && [ -s $S/cilogs/cur.log ]; then ok=1; break; fi
    sleep $((try*20))
  done
  [ $ok = 1 ] || { echo "$jid" >> $S/ci_fetchfail.txt; continue; }
  grep -aE "Trip kit fixture Unfed|Unfed sets out hurt and out of food" $S/cilogs/cur.log | head -2 | awk -v p="$id\t$br\t$sha\t$jid\t$jn\t$jc\t$ja\t" '{print p $0}' | cut -c1-600 >> $S/ci_unfed.tsv
done < $S/ci_jobs.tsv
echo done $(wc -l < $S/ci_jobs.tsv) jobs, $(wc -l < $S/ci_fetchfail.txt) not fetched
