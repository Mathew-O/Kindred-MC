for r in 52179831656 52200204451; do :; done
until [ "$(gh api repos/Mathew-O/Kindred-MC/actions/runs/$1 -q .status 2>/dev/null)" = completed ]; do sleep 120; done
gh api repos/Mathew-O/Kindred-MC/actions/runs/$1 -q '[.id,.status,.conclusion]|@tsv'
