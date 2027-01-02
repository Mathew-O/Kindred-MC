# Handoffs for Claude and other agents

**Start here from the main Kindred repository.** Choose the topic that matches the assignment. Every topic includes a prompt you can use directly. The [feature tracker](../feature-spec.md) owns status and claims. Check the current branch, open PRs and evidence before acting on a dated note.

**New session, or creating one?** [Joining the project](onboarding.md) comes first: who leads, what to read, the hourly report and the brief to send.

**Before merging** read the [protected main workflow](merge.md). It covers who may merge, the four required checks, branch updates and blocked PRs.

| Continue this work | Open this handoff |
| --- | --- |
| Who owns what: the five roles, retired sessions and who decides | [Team ownership](ownership.md) |
| Current engineering state, open PRs and next actions | [Lead state · Claude](lead.md) |
| Development operations: measured throughput, CI cost and the queue | [Operations · Claude](operations.md) |
| Lead role, the E-40 survival ladder and unfinished player fixes | [Lead transition · Claude → Claude](lead-transition.md) |
| Research direction and first unassigned run | [Open-ended play · Codex → Claude](research.md) |
| Training data archive, universal experience recorder and learning research | [Experiential learning · Codex → Claude](experiential-learning.md) |
| Universal experience recorder · F-26e | [Experience recorder · Claude](experience-recorder.md) |
| Simulation accuracy, native comparisons and Rust tooling | [Rust · Antigravity and Cursor → Claude](rust.md) |
| Kindred-50 · E-74 | [Claude · start live runtime optimization](compute.md) |
| Joining a server as an ordinary player · E-75 | [Client body](client-body.md) |
| Dedicated dashboard and training-data maintainer | [Dashboard · Codex → Claude](dashboard.md) |

### Claude Max usage guide

**Start a fresh lead session for each milestone.** Keep one measurable outcome in scope. Use the topic handoff for continuity. Resume the same thread for closely related work. If context grows, use `/compact` to preserve the hypothesis, SHA, failures and next test. Start fresh when changing topics.

- **Work solo by default.** Try Sonnet for bounded fixes and Opus for difficult design or unexplained cross-system failures. Use scripts for extraction or Haiku for simple summaries when available.
- **Delegate one independent question at a time.** Give a temporary worker the SHA, allowed files, deadline and stop condition. No further delegation. For example, while the lead traces oxygen handling in SimRun, a read-only worker can locate the first divergent tick in existing native captures. Return scene IDs, evidence and a conclusion in 150 words or fewer, then exit.
- **Keep CI independent.** Reuse matching results for the same SHA and configuration. Filter logs around the failing assertion. After two attempts without new evidence, record the blocker and change the investigation. Use notifications or a blocking wait instead of repeated model turns. Preserve every required check and gameplay comparison.
- **Measure privately.** For five comparable tasks, record the same usage meter before and after, model, worker count, outcome and rework. Flag resets and concurrent sessions. Compare usage per verified fix or resolved hypothesis. Where supported, inspect `/context` and `/usage`. Keep account data out of Git.

#### Retire an existing coordinator

> Pause new assignments. Inventory active workers, branches, worktrees, uncommitted changes, PRs and running jobs. Collect one short checkpoint from each active owner. Use existing records for idle threads. Consolidate unique findings into the relevant topic handoffs, including failed approaches, evidence and one restart step. Verify recoverability before releasing each worker. Flag local-only or unreachable work and retain its workspace. Leave running CI intact. Report outstanding owners and recommend one next milestone, then stop.

### One prompt to resume

> Read AGENTS.md, docs/handoffs/onboarding.md, docs/research.md and docs/handoffs/README.md on Mathew-O/Kindred-MC, and the newest comments on issue #1299. Open the handoff for my assigned topic. Verify what landed, what is still in review and who owns the work. Apply the Claude Max usage guide when using Claude. Continue from the first unblocked step in scope. Preserve unrelated work and follow the current review rules. Update the topic with evidence and the next action before handing back.

### Keeping the next session independent of a fork

- Use one short Markdown file per topic. Update it in the same PR, adding a row above only for a new topic. Keep older dated reports as historical evidence. Use [the template](TEMPLATE.md) for new work.
- Record the prompt itself, conclusions, failed approaches, reproducible commands and next action here. Include upstream PR numbers, commit IDs and paths. A link alone is insufficient. Keep secrets, private chats, credentials and personal paths out of this public repository.
- For unfinished code, push to an upstream branch when authorized or open an upstream PR from the fork. Include a handoff on an upstream docs PR if the implementation will stay unmerged. Verify the code can be fetched from upstream before calling it recoverable. Otherwise flag what remains local. Never require write access to a contributor's fork to resume.
- A handoff records context. It grants no permission to merge unrelated work, bypass checks, overwrite a branch or launch an expensive run. Follow the current task and [repository instructions](../../AGENTS.md).
