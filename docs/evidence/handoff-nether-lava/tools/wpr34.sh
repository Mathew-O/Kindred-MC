H=dbae4ad459db7a0a7642c2bcf919fe7af46a58eb
while :; do r=$(gh api "repos/Mathew-O/Kindred-MC/commits/$H/check-runs?per_page=100" -q '[.check_runs[]|.status]|join(" ")' 2>/dev/null); [ -n "$r" ] && ! echo "$r" | grep -qE "queued|in_progress|waiting|pending" && break; sleep 180; done
gh api "repos/Mathew-O/Kindred-MC/commits/$H/check-runs?per_page=100" -q '.check_runs[]|[.name,.conclusion]|@tsv'
