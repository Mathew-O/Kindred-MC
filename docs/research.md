# Can an autonomous player experience Minecraft the way a human would?

Kindred explores what it takes to create a player capable of independently setting goals, adapting to unfamiliar situations, developing strategies, and interacting meaningfully with others. From building a home to exploring distant landscapes, the research investigates how autonomy, creativity, and decision-making can emerge within an open-ended world.

We study observable decisions and their consequences. A trace can show that a player changed plans after losing a home. It cannot establish subjective experience. Claims about similarity to humans need an explicit human comparison.

## What would count as progress?

Consider a player who repeatedly crosses a river to reach a farm. It might move the farm, find a ford, build a bridge or decide the detour costs very little. Ask what the player noticed, which options it had and whether its response still makes sense when the terrain changes. A rule that always builds a bridge tests construction.

| Research pillar | Question to investigate | Evidence to look for |
| --- | --- | --- |
| Intrinsic motivation | What happens once food, equipment and shelter are plentiful? | Sustained, purposeful activity when urgent needs subside. Record idling and loops too. |
| Autonomous goal formation | Where did the project come from? | Trace the observation that led to a goal. Separate assigned goals, default routines, selection among authored tasks and newly composed projects. |
| Experiential learning | Does an earlier outcome change a later decision? | Repeat a comparable situation on the same build with relevant memory retained and cleared. Record harms as well as improvements. |
| Creative agency | How does the player adapt a design to local constraints? | Compare structures across sites and materials. Identify copied, selected, modified and newly composed elements. |
| Social intelligence | Can another player's response change a plan? | Trace an offer, refusal or agreement through subsequent action. Respect consent and privacy. |
| Long-term continuity | What survives an interruption or restart? | Link a prior commitment to later resumption, revision or justified abandonment. |

Give every player the same capabilities. Let differences arise from observations, preferences, relationships and history. Random variation alone establishes little. A fix an engineer writes after reviewing a run is engineering progress. Reserve claims of learning for changes attributable to the player's own experience.

## Experiential learning initiative

The [experiential learning and hosted-player feasibility proposal](proposals/experiential-learning.md) explores a bounded, local-first experience-to-decision feedback loop, measurement and cost budgets, and optional managed deployment. It is a roadmap for review, not a release commitment or permission to start implementation. Preserve the unmodified E-73 baseline and existing E-40 and simulation-fidelity work; a remote client or commercial service requires independent authorization and qualification.

## Two complementary experiments

The newest figures of both are on the [scoreboard](scoreboard.md).

**E-40 — Earned progression.** Preserve the [three-player qualification protocol](evidence/E-40.md), including reserved seeds and failure reporting. It tests whether players can carry out a demanding long-term objective together. Keep survival, navigation, combat, crafting and recovery useful across many goals.

**E-73 — Open-ended play.** Start by observing the current build. Before changing behavior, map each pillar to existing code, tests, live evidence, missing observations and dependencies. Use the [tracker](feature-spec.md) for work and the [evidence template](evidence/README.md) for results. This protocol describes planned research.

### First baseline

1. Pin the commit, runtime, configuration, inference availability, observation duration and multiple fresh survival seeds before running. Keep separate worlds for later held-out comparisons. Exclude E-40 reserved seeds. Do not tune on held-out runs.
2. Spawn one player with empty inventory and fresh memory. Use supported permissions and normal survival rules. Give no instructions, assigned goal, forced progression, grants, teleports or human repairs. Record any automatic defaults. If the runtime requires a goal, document the blocker and leave the unassigned baseline open.
3. Record time spent active, idle or repeating failed actions. For each project, capture its source, relevant observations, competing options when available, interruptions, outcomes and later revisions. Mark missing reasons unknown. Report what followed immediate survival needs, or that the player never reached that point.
4. Publish per-world results, including early deaths, failures and interventions. Report project counts by source, distinct activities, time spent pursuing goals and resumptions per interruption with observation time and denominators. Link traces or replay evidence. A run with no projects is a valid observation.
5. Close the baseline only when the audit, reproducible settings, results and limitations are recorded. This establishes a comparison point. It does not qualify any pillar. Repeat on matched conditions and fresh worlds to evaluate changes.

Follow up with abundance, loss of a home, a restart, repeated travel and encounters with consenting players. Change one condition at a time where feasible. A solo run cannot establish cooperation. Keep scenario names, expected solutions and evaluator-only world knowledge out of player inputs.

## Kindred-50

**Can 50 independent players share one Minecraft server for a full day without losing responsiveness or changing how they play?** E-74 is an open engineering goal supporting social interaction and long-term continuity. E-40 and E-73 keep their own criteria.

Start with 8 players, then test 12, 20, 32 and 50. The current server limit is 12. Record the highest population that passes and the first failure. Test both a shared settlement and players exploring separate regions. Report each workload separately so shared terrain cannot mask the cost of exploration.

For qualification, run each workload on one live Fabric server for **24 real hours** at normal speed with 50 active players. Use survival rules, no external model calls and no human intervention. Keep every player's capabilities equal and their observations, goals, memories and decisions independent. Count natural deaths and recovery. Never fill slots with parked players or disable skills to meet the timing target.

- **Server health.** Sustain 20 ticks per second. In each game day, at least 99% of ticks must finish within 50 ms. Record elapsed time, tick counts, stalls, memory and partial windows. Include chunk loading and saves.
- **Behavior.** Before scaling, set and publish acceptable variation using repeated eight-player runs. Compare individual activity, time stuck, progress, survival, recovery and social interactions per player-hour. Report the worst affected players. Reject improvements that depend on missed threats, leaked knowledge or degraded behavior.
- **Evidence.** Pin hardware, build, world seeds, settings, start conditions and measurement windows. Publish results for every attempt, including early stops and interventions. Separate native server results from simulated replays.

See the [runtime handoff](handoffs/compute.md) for the first experiment.

## How to choose work

For each substantial proposal and handoff, name the pillar or enabling dependency, the reusable capability, the comparison and a result that would weaken the claim. A navigation repair can be valuable on its own. Explain which other situations benefit and test for regressions there.

Label hypotheses, implemented mechanisms, fixture tests, simulation results and live demonstrations separately. Preserve local operation, policy checks, resource budgets and reproducible traces across Java and Rust. Prefer extending existing skills and decision paths. Discuss major architectural changes with the maintainer before starting a rewrite.
