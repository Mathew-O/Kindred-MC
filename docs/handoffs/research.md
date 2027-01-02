# Open-ended play · Codex → Claude

2026-12-30 · E-73 · all six [research pillars](../research.md)

[PR #1276](https://github.com/Mathew-O/Kindred-MC/pull/1276) defines the direction and baseline. It changes no player behavior. No E-73 run is claimed. The full protocol lives in [research.md](../research.md).

## Resume prompt

> Claim E-73 if available. Audit the current Java runtime and available Rust tooling against each pillar. For each one cite code, observed gameplay, reusable foundations, gaps, dependencies, risks and a test that could disprove improvement. Start at PlayerDecisionLoop, TaskDirector, TaskPreferences and PlayerRuntime. Trace how proposed goals enter the candidate list. Determine whether a player with no assignment can originate a project or only select supplied tasks.
>
> Before changing behavior, follow the first baseline protocol. Pin settings, preserve held-out worlds and exclude E-40 reserved seeds. Record default goals, interruptions, time spent idle and what happens once basic needs are met. If unsupported, document the blocker. Never inject an objective to make the run look productive.
>
> Save the evidence and propose a phased roadmap for review before any major cognitive rewrite. Preserve E-40, shared capabilities, local operation and server authority. Track learning within a run separately from engineering changes between builds. Update this handoff and the tracker.

The tracker syntax check uses `python3 tools/support-batch-01/support.py tracker`. It cannot establish gameplay outcomes. Use the [evidence format](../evidence/README.md) for the audit and baseline.

## Audit and pinned baseline · 2027-01-02

[The E-73 evidence page](../evidence/E-73.md) holds the audit of the six pillars, the pinned settings, five baseline seeds, five held-out seeds and the dispatch command. No baseline world was run and no decision code changed.

- **Found:** an unassigned player selects among authored tasks. No code composes a project of its own. Its nearest thing to one, a base in three authored stages, needs the operator's `bases` leave and a stone pickaxe.
- **Blocker, lifted:** with `goal=none` in survival a created player only looked on and was never admitted to work. By the lead's decision the scenario key `resume=on` now calls the operator's own resume, which sets no goal. It gives the playstyle `OPTIMAL_SURVIVAL`, whose quotas and doctrine are authored defaults: record them as such.
- **Prediction, read in code and for the run to test:** even then nothing gathers a first log without an assigned patch.
- **Gaps in what a run records:** the source of a project, the options refused, time spent on repeated failures, restarts. `tools/eval/open_play.py` gives time with and without a skill from a `view=events` recording.

**Next action:** after PR #1292 merges, write its merge commit on the page and dispatch the five baseline seeds with the command there. Leave the held-out five alone. A player that does nothing is a valid result: record it, and do not inject an objective.
