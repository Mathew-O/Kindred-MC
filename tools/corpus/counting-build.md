# Clearing a flagged scene by a counting build

For a scene a gate confirmed against your branch, when you believe your change cannot act there. It shows whether any changed line gave a different answer from main's, which more runs cannot: a bigger sample after a failed bar can hold a change, never clear it.

First used for F-25c4ej's slice B (2026-12-22, [evidence](../../docs/evidence/F-25c4ej.md)); its build is `claude/movement-1222-food-audit` at `94bc3f54c`.

1. **List every changed line** from `git diff $(git merge-base HEAD origin/main) HEAD -- '*/src/main/*'`. Beside each, write what it can change: a choice, something remembered that a later choice reads, or only a print. Refactors count: show they give the same answer. A line you leave out is the gap the method exists to close.
2. **Make a throwaway branch,** never merged. At each line that can change a choice, count two things: that it was asked, and that its answer differs from main's, by asking main's question beside it. Where main's question is a value you have, compare the two. Where your line stands behind a guard main shares, count the guard's answer and why it said no.
   - Name the second kind so one search finds them all ("DIFFERS ...").
   - Count what a refusal leaves behind too: a step not given may still have changed what is remembered.
   - The counting must read only what is already read and change nothing the player uses.
3. **Print the counts once, as the scene ends** (in `PlayerRuntime.stop`, where each body leaves).
4. **Run each scene alone, 10 times:** `KINDRED_CORPUS_ONLY=<scene> ./gradlew :companion-server-adapter:runCorpus`, with `companion-server-adapter/build/corpus/world` and `.../kindred` removed before each. About a minute a run.
5. **Read it.** Every "differs" count 0 in every run, and every line on the list accounted for: the change does not act there. Any other number is where to look. An "asked" count of 0 is only as good as the reason you can give for it, so name the line of code that stops it.
6. **Say what the build was made from.** Code changed since then has to be argued for or run again.

Beside it, not instead of it:
- main and the branch 20 times each, alternating, at the merge base. If the branch is worse (one-sided Fisher p < 0.10) it is held whatever the counts say, because something unseen reaches the scene;
- `scene_history.py`: how often main fails the scene alone;
- the first step at which a failing branch run and a passing main run differ, and what decided it.
