# Merging into protected main

Verified 2026-12-30 against [merge access](https://github.com/Mathew-O/Kindred-MC/rules/30944295) and [PR and test requirements](https://github.com/Mathew-O/Kindred-MC/rules/30944212). Recheck [live rules](https://github.com/Mathew-O/Kindred-MC/rules?ref=refs%2Fheads%2Fmain) if GitHub reports a different requirement.

## Resume prompt for Claude and other agents

> Work on a branch and open a pull request against Mathew-O/Kindred-MC main. Inspect the full diff, confirm authorization and verify the authenticated GitHub account. Keep the branch current and monitor checks on the latest commit. Merge only the authorized PR through Mathew-O when the tests pass and GitHub permits it. Verify the resulting commit and report the PR link. If blocked, preserve the upstream work and record the exact blocker and next action.

## Who can merge?

- Only Mathew-O should merge to main. Claude can perform an authorized merge through the owner's connected account. Cursor, Antigravity and Codex follow the same rules. With a different account, leave the PR for Mathew-O. Never exchange credentials.
- GitHub requires a PR and **zero separate approving reviews**. No self-approval or second reviewer is needed for authorized owner work. Outside contributions still go to Mathew-O for a decision. Green checks alone give no permission to merge someone else's work.
- Keep main protected. Never push directly, delete or force-push main, use an admin override, relax rules or skip CI to get a merge through.

## Before pressing merge

1. Check that the PR is ready, targets main, matches the authorized scope and has no unresolved blockers. Review its latest diff, including any changes since handoff.
2. Keep the branch up to date with main. If behind, update the working branch, resolve conflicts carefully and check the new diff. If you cannot edit the fork, fetch the upstream PR ref as shown in the [Rust example](rust.md) using the actual PR number. Preserve attribution and owner review.
3. Check the four required GitHub Actions contexts on the current PR head — **changes**, **support**, **dashboard** and **build**. Wait for all applicable tests, including any extra suites for the change. A path-filtered job may be skipped when GitHub accepts it. Record it as skipped. Missing, pending, cancelled or failed checks are blockers. Investigate failures before rerunning.
4. Recheck the head SHA and mergeability immediately before merging. A new push invalidates earlier results. Use the normal PR merge with the tested head pinned. Merge commits, squash and rebase are allowed. Follow any requested method.
5. Confirm the merged state and commit on upstream main. Report the PR link, commit, checks and any remaining follow-up. A queued merge is still pending. Report deployment separately when applicable.

## Optional GitHub CLI checks

Run with the actual PR number. Inspect results before taking any merge action.

```sh
repo=Mathew-O/Kindred-MC
gh api user --jq .login
gh pr view "$PR" -R "$repo" --json baseRefName,headRefOid,isDraft,mergeStateStatus,reviewDecision
gh pr diff "$PR" -R "$repo"
gh pr checks "$PR" -R "$repo" --required --watch
gh pr checks "$PR" -R "$repo"
```

For an authorized squash merge only, set `TESTED_SHA` to the full SHA that you verified. Stop if the head or rules have changed.

```sh
gh pr merge "$PR" -R "$repo" --squash --match-head-commit "$TESTED_SHA"
gh pr view "$PR" -R "$repo" --json state,mergedAt,mergeCommit,url
```
