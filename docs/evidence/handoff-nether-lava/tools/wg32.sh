until [ "$(gh api repos/Mathew-O/Kindred-MC/actions/runs/52126708067 -q .status 2>/dev/null)" = completed ]; do sleep 180; done
gh api repos/Mathew-O/Kindred-MC/actions/runs/52126708067 -q '[.status,.conclusion]|@tsv'
