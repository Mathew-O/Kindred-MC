# Feature completion evidence

Create `<feature-id>.md` here when implementing a tracked feature, or link another durable repository evidence document with equivalent detail. Preserve earlier results when adding new runs and identify which build each result applies to. Do not commit private chat, credentials, full player databases or bulky generated worlds; retain sanitized fixtures and give stable artifact locations/checksums for larger evidence.

The canonical checkbox lives in [the feature spec](../feature-spec.md). Completing this template does not itself prove the feature passes. A feature with an unmet acceptance criterion stays unchecked; report the remaining step in Active work. Product AT gates require the entire referenced scenario, not just a unit test with a similar name.

## Copyable record

```markdown
# F-XX — Feature name

Date:
Agent / branch:
Build: commit SHA if available; otherwise state uncommitted and identify the tested artifact/hash
Status: in progress / blocked / complete

## Scope and implementation

User-visible behavior:
Changed modules/files:
Dependencies satisfied:
Schema/configuration changes and migration coverage:
Requirements and AT portions covered:

## Acceptance evidence

| Criterion from feature card | Check or scenario | Result | Evidence / artifact |
| --- | --- | --- | --- |
| Copy each actual criterion | Exact reproduction or test | Pass / fail / not run | Retained reference |

Environment: OS, JDK, server/loader/mod versions, client variants, relevant settings and hardware
Commands executed:
Fixture/reset procedure and seed/layout IDs:
Expected result and observed result:
Report locations and artifact hashes:
For physical work: before/after native inventories, targets, action IDs and reconciled totals
For timing: sample count, measurement boundary, p50/p95/max, tick timing and transport treatment
For restart/crash: injection boundary, paired state evidence and reconciliation result

## Remaining limitations and handoff

Not tested / known failures:
Exact next action, if incomplete:
Updated operator/user documentation:
Manifest changes, if applicable:
Canonical checkbox updated only after all criteria pass:
```

## A new gametest case joins CI

The lead's rule (2026-12-23), for every case whose count begins after train 65 is on main. It is there because 39 of 147 full CI runs, about 27%, were red only for scenes their PR can't have touched: [the count and its causes](ci-intermittents-1223.md).

1. **40 of 40 to join.** A new case passes 40 of 40 on the code it lands with. The 20 that prove the change are the first half. A failure among the 40 is read and its cause mended, in the player or in the scene, and the count starts again from zero. A scene changed after a counted red is counted again from a bar written before the new plays, with the change and the red both said on the page; Engineering reads it and tells the owner after (the owner's word of 2027-01-02, [ownership](../handoffs/ownership.md); from 2026-12-26 until then it waited for his word). A mend in the player's code never waited. **A count is read from the plays:** a counting run shows green when its rounds ran, whatever they did. A change does not land without its case, and no case lands that fails now and then.
   On Actions, not on a session's own machine (CI SPEED's limits): all of a feature's new cases in one job, in the same workflow as the first 20 unless the code has changed since, and split where it would pass about 30 minutes.
2. **Counted again after its first 50 CI runs,** by CI GREEN. Over 1 in 50, it gets a row and is mended before its owner's next new piece of work.
   40 of 40 does not prove a case steady: one that fails 1 in 50 passes it almost half the time.
3. **Nothing already in CI is loosened, repeated or taken out for this.**
4. **The other bars stay:** main fails a staged case at least 7 of 10, and a guard passes on main at least 9 of 10.
5. **A limit asserted in a step the runner tries again keeps its first failure** (F-22c181). "Done within 600 ticks", asserted plainly there, passes for a player done at tick 2,000: the step fails from 601 on and passes once it is done. Use `KeptLimit`, or a verdict set once and only repeated. The same for "it never does X": asserted plainly, it fails at the one try X happens at, and the next passes (F-22c182).
6. **A hook that notes a tick does so at the server's tick, or after the campaign's first turn** (`lastTickForTest() > 0`). Before it the campaign's own clock is 0, and on a server older than the hook's time what was staged has run out at once; the case may pass all the same ([F-22c263](F-22c263.md)). So count such a case on an old server too.
7. **Putting other classes first does not age the server for a case.** Batches run in the order of a Java `HashMap` of their batch names (32 buckets), not in fabric.mod.json's order. In F-25c6p24's count the baby case's batch ran second behind three long classes, at tick 308 to 382 in all 30 plays. To run a case last, give its batch, in the count's job only, a name in the last bucket. Then read each play's own tick from its log ([F-25c6p24](F-25c6p24.md)).

For pure policy features, use deterministic boundary/failure fixtures. For native features, include GameTests and the live scenarios required by the card. For docs-only work, record link/ID/consistency checks and explicitly state that runtime tests were not rerun. Historical evidence is in [validation.md](../validation.md); do not present it as a new run.

## Counting a guard before a merge

A guard is a case where the change must do no harm. From 2027-01-02, on Intelligence's challenge:

1. **A guard against death, lost items or a broken promise is judged on 40 plays.** Twenty clean plays leave room for a fault in one play of seven (95%, one-sided); forty, in one of fourteen. Other guards keep 20.
2. **Every failure is read before a merge,** whether or not its start was one of those judged. In F-25c4ij's first count four plays failed, all at starts that weren't judged, and they held three faults of the repair.
3. **Starts used to mend a repair are not the ones that judge it.** After a mend the count begins again from zero, and the old one stays on the page with the reason it was stopped. Two counts are never added together.
4. It holds for counts begun after this rule. A bar already fixed isn't changed while its count runs.

A clean guard still isn't proof. The games after the merge are read for the harm it guarded against.

## A scene with a threat waits out the join

The game lets nothing hurt a player for 60 ticks after it joins. **A scene with a threat waits 80 ticks after the join before the threat can act, unless it stages a join or a respawn.** Assert it (`age > 80`, or a replay's `dryTicks`), so that a pass can't rest on those three seconds. Why, and which older cases may: [the join shield](../simulation-fidelity/join-shield.md).
