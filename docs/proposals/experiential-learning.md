# Experiential learning and hosted-player feasibility

**Status:** research initiative proposal, 2026-12-31. Direction endorsed by the maintainer; implementation, spending, deployment, account creation and commercial launch are **not** authorized by this document. Read the [research north star](../research.md), [product contract](../../minecraft_player_spec.md), [canonical tracker](../feature-spec.md) and [handoff](../handoffs/experiential-learning.md). Existing acceptance gates and priorities remain in force.

## Research question

Can a Kindred player become more capable through its own experiences, retain those gains across sessions, and apply them appropriately in unfamiliar circumstances, without an engineer rewriting its behavior after every run?

The goal is an autonomous player, not an optimization script that maximizes a single game objective. All players start with the same available skills; different observations, histories and relationships may shape decisions. Do not claim subjective experience, human equivalence or emergent intelligence from success at one task.

### Present foundations and honest gaps

Audit snapshot: main at `12241ce1818a052c327394bbab6ce02fd8ae8fcf`; code inspection is not a new run.

| Existing foundation | What it supports | What is missing |
| --- | --- | --- |
| [E-46 Lessons](../evidence/E-46.md), `Lessons`, `PlanPreferences`, `StrategistBridge`, `ModelContextStore` | Local experience-triggered, predefined habits (e.g. spare pickaxe after stranding); persistence, retirement; inference optional | Open-ended lesson induction, context-dependent confidence, measuring benefit against exposure, successes as evidence |
| `PlayerMemoryStore`, `KnowledgeWeb`, world record and peer ledgers | Observed places, facts, social relationships, provenance, persistence and visibility | A unified, bounded experience representation that links decision alternatives to verified outcomes |
| `PlayerDecisionLoop`, `TaskDirector`, `TaskPreferences`, `PlayerRuntime` | Local task choice, eligibility, existing skill dispatch and personality biases | Learned preferences/costs that can be queried, audited and reset without changing capabilities or policy |
| `LearnedMelee` (E-41e) | Versioned offline imitation policy, fixed features and fallback | Learning from the player's own live outcomes, rather than demonstration fitting |
| `DeathReplays`, `ActionLedgerView`, F-26 evaluation harness, Java/Rust simulation tooling | Replayable failures, action outcomes and reproducible comparisons | Success/near-miss evidence, credit assignment, complete trajectory evaluation and verified simulator-to-native transfer |
| F-11 / F-12 activity controls | Existing prepaid slice, renewal, budget and stop fences; useful accounting primitive | Unattended admission remains open; no billing, hosted tenancy, public-server connectivity or product entitlement established |

E-46 is an important caution: four native lesson fixtures passed in seven targeted runs, but its ten-seed, same-build E-49 comparison (not the final E-46 build) showed no clear difference. Median team deaths per game hour were 0.75 with lessons off and 1.5 with them on, with overlapping ranges; stuck game minutes were 48 and 28.5 respectively. The report explicitly does not establish a benefit. Do not treat a recorded lesson, a passing fixture or a favorable isolated number as proof of improvement.

## Proposed architecture: learn alongside the brain

The first implementation should be a narrow **experience-to-decision feedback loop**, not a second runtime, new neural controller or mandatory LLM. Retain Java as the authoritative native body path and Rust simulation as a validated research/compute tool. Keep local/offline operation supported.

1. **Observe:** immutable, bounded observations available to the player. Never ingest evaluator-only state, hidden resources, private chat or other players' inventories.
2. **Decide:** retain goal source, eligible alternatives, strategy/config version, selected skill and contextual features; record whether an urgent override or permission constrained choice.
3. **Execute and verify:** use the existing `ActionArbiter`, `SkillRunner`, action admission/receipts and stop barrier. A proposed action is not an outcome.
4. **Record:** close an experience at a meaningful skill/task boundary; link outcome, elapsed game/wall time, resource changes, risk, interruption and confidence to the observation/decision IDs. Record successes and near misses as well as failures. Unknown, cancelled, externally changed or unverified events are not positive or negative learning labels.
5. **Learn:** update a bounded contextual estimate of an already legal strategy's expected cost, effectiveness and uncertainty. Start with transparent counters, smoothed estimates or contextual bandits; no large model training required. Credit outcomes to relevant choices, not every preceding action; track confounders and exposure. Preserve a known-safe default. Decay stale evidence on actual context change or new counterevidence, not just because a prevention habit succeeded.
6. **Recall and apply:** feed learned estimates into existing proposal/ranking/checkpoint paths, with explicit attribution and a small capped influence. Survival, permissions, claims, skill support, resource budgets and match rules always outrank learned preference. Both memory-only and learning-off controls remain possible.
7. **Consolidate:** retain evidence, versioned summaries and reversible learned state independently of physical saves. A learned policy snapshot is data, not executable code. Later, compose and test candidate multi-skill strategies inside the same admission path.

### Memory design

| Memory | Contents | Boundary |
| --- | --- | --- |
| Episodic | Decision, observations, strategy, action receipt, outcome, costs, context and time | Compact bounded records; retain provenance and sampled successes/failures; no per-tick full snapshots |
| Semantic | Grounded facts and generalized hypotheses with supporting/counterevidence | A plausible inference is not a verified fact; expire or revise where warranted |
| Procedural | Versioned contextual outcome estimates, validated compositions of existing skills | Never grants capabilities, permits, items or authority |
| Social/world-specific | Existing graph, locations and commitments | Per-world and per-player scope; do not transfer coordinates, personal identifiers, promises or private data |

Proposed episode schema: `episode_id, player_scope, world_scope, ruleset, observation_ref, goal_source, strategy_id/version, eligible_options, decision_reason, start/end_game_tick, start/end_wall_time, receipt_refs, outcome_status, resource_delta, cost_vector, hazard_context, confidence, visibility, model_version`. Schema is illustrative; audit existing events and avoid duplicate storage before adding it. Persist via existing ordered writer, off the game thread; bounded queues shed noncritical telemetry with explicit drop counts, never critical action receipts.

Candidate ranking can add a bounded learned score to existing need/personality scores at a checkpoint. Use sample count and uncertainty (prefer baseline on sparse/extrapolated context), avoid unsafe blind exploration, and separate urgency from discretionary ranking. Inspect how actions, goals, leases and outcomes are currently joined before designing a new abstraction.

### Generalization test example

Repeated travel between a base and a useful location makes crossing a river costly. A player can compare a ford, a detour, swimming and a bridge only if it can actually observe and execute those options. It may decide *not* to build a bridge. Learn whether infrastructure repays its material/time cost when trips are frequent. Test on a different river and fresh seed, not the original coordinates. The evaluator records costs and decisions; it must not supply an objective called “build a bridge.” A prepared bridge-building rule alone tests authored behavior, not discovery.

A narrower first experiment should compare two existing eligible mining or travel approaches where time, tool wear, resource yield and damage are already verifiable. Select the domain after the audit, not after seeing favorable held-out outcomes.

## Sequencing and gates

This is an estimated effort range, not a schedule commitment or a new checklist. Claim existing applicable IDs in the tracker only when implementation is explicitly authorized; add scoped children with maintainer approval. E-73 remains open.

| Stage | Work | Exit evidence / decision |
| --- | --- | --- |
| Now: design and measurement | Audit E-46/E-73 and telemetry; map actual inputs, outcome receipts, persistence and runtime hotspots; record the unmodified E-73 baseline; define resource budgets and candidate comparison | Reproducible baseline, gaps and an approved one-domain proposal. No new behavior or costly sweep. |
| A: instrumentation (1–2 engineering weeks, rough) | Compact episode records at decision/checkpoint/outcome; local aggregation, schema/restart tests, observability | Trace joins are correct, no novel actions, negligible measured overhead within budget; record missing/unknown outcomes. |
| B: bounded learning (2–4 weeks) | Local estimates over existing legal strategies, uncertainty/fallback, replay deterministic updates, learned-state reset and feature switch | Reproducible same-build on/off improvement on predeclared domain, no safety/earned-progress regression; review before widening. |
| C: cross-domain and transfer (4–8+ weeks) | Extend after evidence; contextual abstraction and constrained skills composition; rule out world leakage; native confirmation | Repeat gains on unrelated fresh worlds and tasks; retention after restart; held-out harms reported. |
| D: longer-term research (months) | Self-directed exploration, curiosity/goal formation, optional sparse reflection, possible offline policy training | Demonstrated discovery and generalization, cost-benefit review, falsifiable results. No guarantee of broad competence. |

Do not divert the ongoing E-40 reliability, simulation-fidelity work, Rust acceleration or Kindred-50 benchmark work. Profile before changing architecture. Acceleration should increase simulation throughput without changing gameplay mechanics or observation/action integrity. Keep large sweep experiments separate from CI and human-participant servers. No public-server tick acceleration or artificial progression. A performant simulator is a candidate generator and evaluator only within established fidelity; validate meaningful learned changes on the pinned native game. A replay reproduces a state, not necessarily a full experience.

### Evaluation design

- Pin commit, game rules/version, player initial capabilities, model availability, seeds, time budget, memory schema and evaluation plan. Exclude E-40 reserved seeds and evaluation-only knowledge; separate discovery, validation and sealed held-out worlds. Use Kindred-50 as an additional regression/generalization surface when its protocol is available; do not redefine it or claim a result.
- Run matched, paired seeds. Compare same-build (1) learning disabled, existing world memory retained, (2) experience recording/retrieval only, (3) learning enabled with past state retained, (4) learned estimates cleared or shuffled appropriately at evaluation; independently reset ordinary world memory where the research question requires. E-46 on/off is an explicit further ablation. No code/strategy catalog changes between arms.
- Define a primary outcome per domain beforehand, e.g. verified resource yield per game minute subject to equal survival/permission gates. Report realized costs, deaths, stuck time, damage, resource loss, unfinished goals, coverage, action uncertainty, choices changed because of evidence, and distributions across seeds. Do not discard failed runs. Measure observations per strategy and time/exposure before claiming error avoidance.
- Freeze learned snapshots for held-out transfer comparisons and separately measure continuous adaptation. New worlds start with no locations or inventory carried over; only permitted generalized evidence may transfer. Report both positive and negative transfer. Avoid tuning on holdout.
- Begin with a small paired pilot (e.g. 10 development seeds, budget permitting) to estimate variance and power; sample size and acceptance thresholds fixed prospectively for confirmatory trials. Report confidence intervals/effect sizes and failures. A reasonable *proposed* first threshold is a meaningful primary improvement (e.g. ≥10% after baseline variance review) with uncertainty excluding no benefit, no meaningful safety/earned progression regression and a causal link to changed decisions. Never treat 10 seeds or any arbitrary threshold as scientific proof.
- Test deterministic replay/update, provenance, restart/resume, bounded memory, feature-off parity, corrupted state, permissions/urgency override, cancellations and stale observations. Test native fixture mechanism, live held-out games and overall regression separately. Report learning harms and negative/null results.
- Do not promote an offline snapshot automatically; version, compare and allow rollback. Independently verify any action outcome in native gameplay. Use a human comparison before asserting human-like competence.

## Resource economics: make frugality a design constraint

The existing local-first design is an advantage. Keep routine decisions local, including learning updates, retrieval and evaluation. Optional model reflection only at selected novel or ambiguous episodes; never one call per tick, never send full logs, never require paid inference for survival. Batch/aggregate cold-path analysis, cap tokens and costs independently from physical actions, cache by context/ruleset, and degrade to local behavior on budget exhaustion. Do not issue GPU workloads by default; small statistical policies may be CPU-cheap. Profile rather than assume Rust or a headless worker eliminates overhead.

Proposed telemetry: CPU-seconds, peak and steady RSS, storage bytes written/retained, queue depth/drop ratio, p50/p95/p99 decision latency, tick MSPT/TPS, inference count/tokens/cost, network/egress, active vs reserved player-hours, retries and crash/reconnect costs. Separate game time from wall time. Compare identical builds/settings on learning off/on and measure all overhead including serialization and persistence. No blocking network, disk or model calls on tick path. First provisional gate for discussion: ≤5% increase in p95 tick time and CPU/player-hour, bounded memory growth with declared cap, no missed tick/deadline or gameplay regression attributable to learning. Set absolute limits against real measured baseline, and fail closed on resource exhaustion.

### Illustrative cost model (not provider quotes or prices)

Let worker cost/hour = W, concurrent qualified slots = S, fraction of occupied billable slot-hours = U. Worker compute per used player-hour = W / (S × U). Add allocated control plane, storage/egress, optional inference, support, auth/licensing, payment fees, reserve capacity and measurement error. Do not bill unverified activity; define separately whether paused but connected time reserves capacity.

Example assumptions: $0.12 per worker hour, 4 qualified slots, 50% utilization; compute $0.06 per used player-hour; $0.01 storage/egress/management and $0.01 inference => $0.08 illustrative variable cost/player-hour before fixed costs, support and licensing. These are sensitivity assumptions, **not** measured Kindred costs. Test at 1/2/4/8 players, real idle and active workloads, and multiple time windows; stop before production tick/latency/memory budgets are exceeded. No paid infrastructure provisioning is authorized.

| Hypothetical use at $0.08/player-hour | Variable cost |
| --- | ---: |
| One free 5-hour monthly allowance | $0.40 |
| Three free players × 5 hours each | $1.20 |
| One player used for 20 hours | $1.60 |
| One continuously running player, 730 hours/month | $58.40 |
| 100 users × 100 hours | $800 |

Revenue model only after rights review: trial or limited included active hours for the first one/a few players, then clearly disclosed usage quotas or reserved capacity; queue and hard spending caps. Unlimited free always-online players are not economically assumed. A hypothetical $10 plan with 100 active hours at the above cost leaves $2 before fixed/support costs, while 20 hours costs $1.60. Price against observed p50/p95 cost, idle allocation, concurrency, churn and target contribution margin, not assumed cloud ratios. Measure demand via free research pilots; do not promise pricing.

## Longer-term deployment hypothesis: Kindred as a managed player service

The research project stays usable locally, with self-hosted Fabric as the current foundation. Service is optional, not a new mandatory brain, product mode, subscription check or substitute for research. A user might request a persistent Kindred player, schedule a session, ask it to join permitted activities or simply let it pursue its interests with quotas. Server owners might operate approved research populations or cooperative noncompetitive experiences. Do not market resource grinding, ranked advantage, spam or unattended production reliability as current features.

### Two deployment paths

| Path | What it entails | Feasibility and recommendation |
| --- | --- | --- |
| Partner Fabric server / managed research world | Server owner deliberately installs current compatible adapter; service handles optional fleet/session orchestration, health, budgets and monitoring. Current in-process players do not use external Minecraft accounts. | Closest to existing architecture; first candidate for a small free opt-in pilot once native qualification and operator controls suffice. Hosting is not itself commercial permission. |
| Approved ordinary network client | A separate, authenticated remote Java client body, joins like a normal player and sees only protocol-visible state. No partner mod required if the server explicitly allows the client and platform terms permit it. | Technically plausible but substantial new adapter/qualification. Current `NativePlayerBody` registers in-process, has no socket, and assumes server access. Not a configuration switch. |

Before authorizing the network path, inventory every native dependency: direct world queries vs client-visible chunk/entity updates, ray/visibility bounds, inventory window state and receipts, placement/mining progress, movement/collision, hunger, damage, death/respawn, portals, reconnect and delayed packet handling, supported protocol/version negotiation, server-specific restrictions and permissions. Remote servers are authoritative; no direct world writes, privileged knowledge, chunk forcing, admin commands by default, anti-cheat bypass, proxy/account rotation to evade restrictions, spoofed human identity, or retrying after a ban/kick/denial. Stop or disconnect on revocation, uncertainty, repeated kick or unsupported state. Do not implement a Minecraft client engine from scratch; investigate existing properly licensed/authorized client capabilities first.

The current contract SYS-01 says to reuse native mechanics and not build a new client engine; manifest D1 requires server installation. Even a separate protocol adapter would need an explicit, reviewed contract/manifest direction change and new acceptance gates. This proposal does not change them. Preserve one cognitive stack and one lease/admission path; extract a minimal observation/action port only after mapping dependencies. Estimate a bounded adapter feasibility spike (2–4 engineering weeks after authorization), then potentially several months of mechanics/parity, server-policy, reconnect, observability and production hardening; neither estimate is a guarantee. Do not promise vanilla/server/plugin compatibility.

### Service topology proposed for future design review

- Control plane: authenticated customers and server owners, approved-server registry, explicit allowlist and session request, bounded queue, quotas, endpoints for stop/revoke, fleet admission and health; no world/action authority.
- Tenant-isolated CPU worker pool: one exclusive session lease per body/account, strict network egress to approved endpoints, sandboxed workers, resource limits, crash/recovery fences. No arbitrary remote commands, code execution from chat, or credentials accessible to model/replay/logs. Continue local fallback where supported.
- Adapter: server-authoritative native or approved network path, verified inputs/outcomes and kill switch. Identity, account, renter/admin access, server owner and player memory are separate. No authority derived from billing or a model's text.
- Persistence: per-player/world/tenant state, versioned experiences and learned policies. Retain only necessary data, delete/export per policy; no pooled raw logs or shared secret coordinates. Cross-tenant model/knowledge contributions require separate opt-in, licensing/privacy review and de-identification; no covert learning from public-server chat, no reuse of private worlds or relationships. An independently learned player starts with the same base capabilities, not someone else's account or history.
- Observability: session health, qualified capacity, stop audit, idle vs active resource use, consent and data retention records. Public dashboard reports aggregate, redacted research evidence only. Private logs stay with authorized actors.

### Permission, accounts and commercialization are hard gates

Owner permission is necessary, not sufficient. Written server-owner authorization must cover named/disclosed autonomous identities, versions, allowed modes/areas/actions, concurrent seats, time and activity caps, resource/economy rules, research recording/consent, privacy and retention, moderation/reporting, abort/revocation and a contact. Use separate opt-in worlds or modes, no ranked/economic exploitation, no unconsented attacks (D7) or griefing. Clearly identify the autonomous player to participants. Human interaction/recording follows applicable consent and privacy requirements, including appropriate safeguards where minors may participate. Do not gather chat for generalized training by default. A server can revoke permission immediately.

Read current primary terms before applying or deploying:
- [Minecraft EULA](https://www.minecraft.net/en-us/eula): permits original mods within conditions but restricts selling or otherwise profiting from mods and redistribution of modified game binaries.
- [Minecraft Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines): conditional server monetization permissions are not a blanket right to monetize an external autonomous player. Mod functionality cannot be unlocked by verifying external purchases/services. Competitive advantages, privacy, transparency, branding and server policy matter.
- [Microsoft Services Agreement](https://www.microsoft.com/en-US/servicesagreement), account use and Xbox section: credential transfer is prohibited and Xbox services have personal/noncommercial use limitations; deceptive/fake activity is restricted. Verify applicability to Minecraft authentication and obtain appropriate written commercial/automation permissions before assuming any external account-operated service is permitted.

Reviewed 2026-12-31; applicability and terms may change. This is a technical risk assessment, not legal clearance. Obtain rights-holder clarification and qualified legal review for commercial hosting, account automation, data processing, contributor licensing and any paid in-game benefit before collecting payment or provisioning accounts. No account rental, credentials exchange, bought/borrowed third-party accounts, shared tokens, offline-auth shortcuts or bypass of access controls. If permitted in a future pilot, use valid licensed, disclosed, service-controlled identities through authorized authentication, one active session per account as applicable. The customer requests a service session, never takes possession of an account. Free/trial service is not an automatic exception to the rules. If approval is denied or unclear, do not launch the paid or remote-client model; continue local research and approved noncommercial pilots. Audit repository and dependency licenses/contributor rights separately. No claim of platform affiliation.

## Maintainer decisions requested at the next planning review

1. Approve or revise the measurement-first scope, initial learning domain, ceiling on overhead and experiment resources, and whether to assign a dedicated workstream after the E-73 baseline.
2. Approve or decline a separate, noncommercial partner-server feasibility outreach; do not create a remote-client implementation or contact operators without authorization.
3. Decide later whether to pursue optional managed hosting and rights-holder clarification. Commercial use, live multi-tenant infrastructure, public deployment and account provisioning are independent go/no-go decisions.
4. Keep the existing tracker and evidence rules authoritative. Record results and negative outcomes, then revise this design and handoff. No feature completed, runtime changed, paid service approved or new experiment launched by this proposal.
