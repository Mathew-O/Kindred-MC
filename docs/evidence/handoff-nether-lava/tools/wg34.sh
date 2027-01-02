until [ "$(gh api repos/Mathew-O/Kindred-MC/actions/runs/52145903491 -q .status 2>/dev/null)" = completed ]; do sleep 180; done
gh api repos/Mathew-O/Kindred-MC/actions/runs/52145903491 -q '[.status,.conclusion]|@tsv'
