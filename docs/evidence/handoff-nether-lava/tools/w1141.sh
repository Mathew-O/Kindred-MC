H=39b69843aef2a8884f6166ba75574bf26fab537e
while :; do r=$(gh api "repos/Mathew-O/Kindred-MC/commits/$H/check-runs?per_page=100" -q '[.check_runs[]|.status]|join(" ")' 2>/dev/null); [ -n "$r" ] && ! echo "$r" | grep -qE "queued|in_progress|waiting|pending" && break; sleep 180; done
gh api "repos/Mathew-O/Kindred-MC/commits/$H/check-runs?per_page=100" -q '.check_runs[]|[.name,.conclusion]|@tsv'
