id=$1; R=repos/mathew-o/kindred-mc; mkdir -p x/$id
gh api "$R/actions/runs/$id/artifacts?per_page=100" --jq '.artifacts[]|select(.name|startswith("gametest-shard"))|[.id,.name,.expired]|@tsv' > x/$id/a.tsv 2>/dev/null
while IFS=$'\t' read a n e; do [ "$e" = true ] && continue; [ -f x/$id/$n/gametest-results.xml ] && continue; mkdir -p x/$id/$n; gh api $R/actions/artifacts/$a/zip > x/$id/$n.zip 2>/dev/null && unzip -q -o x/$id/$n.zip -d x/$id/$n; rm -f x/$id/$n.zip; done < x/$id/a.tsv
gh api "$R/actions/runs/$id/jobs?per_page=100&filter=all" --jq ".jobs[]|select(.name|test(\"gametests\"))|[$id,.id,.name,.run_attempt,.conclusion,.started_at,.completed_at]|@tsv" > x/$id/jobs.tsv
