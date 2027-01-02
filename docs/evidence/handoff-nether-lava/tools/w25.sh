q(){ gh api "repos/Mathew-O/Kindred-MC/commits/$1/check-runs?per_page=100" --jq '.check_runs[]|[.name,.status,.conclusion]|@tsv' 2>/dev/null; }
for h in 9d6f9cff758a4a100754011a4535644dc14863c4 8fadb8f758a1725ec4ef0430e4b2de6451c517a5; do until [ $(q $h | grep -c completed) -ge 7 ] && [ $(q $h | grep -vc completed) -eq 0 ]; do sleep 90; done; echo $h; q $h; done
