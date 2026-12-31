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
