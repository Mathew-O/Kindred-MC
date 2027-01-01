# Handoffs for Claude and other agents

**Start here from the main Kindred repository.** Choose the topic that matches the assignment. Every topic includes a prompt you can use directly. The [feature tracker](../feature-spec.md) owns status and claims. Check the current branch, open PRs and evidence before acting on a dated note.

**Before merging** read the [protected main workflow](merge.md). It covers who may merge, the four required checks, branch updates and blocked PRs.

| Continue this work | Open this handoff |
| --- | --- |
| Research direction and first unassigned run | [Open-ended play · Codex → Claude](research.md) |
| Experience-driven learning, cost budgets and managed-player feasibility | [Experiential learning · Codex → Claude](experiential-learning.md) |
| Simulation accuracy, native comparisons and Rust tooling | [Rust · Antigravity and Cursor → Claude](rust.md) |
| Java and Rust runtime design | [Optional compute worker · design prompt](compute.md) |
| Public research page and experiment updates | [Dashboard · Codex → Claude](dashboard.md) |

### One prompt to resume

> Read AGENTS.md, docs/research.md and docs/handoffs/README.md on Mathew-O/Kindred-MC. Open the handoff for my assigned topic. Verify what landed, what is still in review and who owns the work. Continue from the first unblocked step in scope. Preserve unrelated work and follow the current review rules. Update the topic with evidence and the next action before handing back.

### Keeping the next session independent of a fork

- Use one short Markdown file per topic. Update it in the same PR, adding a row above only for a new topic. Keep older dated reports as historical evidence. Use [the template](TEMPLATE.md) for new work.
- Record the prompt itself, conclusions, failed approaches, reproducible commands and next action here. Include upstream PR numbers, commit IDs and paths. A link alone is insufficient. Keep secrets, private chats, credentials and personal paths out of this public repository.
- For unfinished code, push to an upstream branch when authorized or open an upstream PR from the fork. Include a handoff on an upstream docs PR if the implementation will stay unmerged. Verify the code can be fetched from upstream before calling it recoverable. Otherwise flag what remains local. Never require write access to a contributor's fork to resume.
- A handoff records context. It grants no permission to merge unrelated work, bypass checks, overwrite a branch or launch an expensive run. Follow the current task and [repository instructions](../../AGENTS.md).
