# e40c6-6f26bec: runner notes (partial probe, 2 seeds; not a rung c result)

Date: 2026-12-15 (run 2026-11-28)
Agent / branch: Claude RUNNER 2 / `claude/e40c6-6f26bec-partial-1215`
Status: a partial rung c probe. No code change, no release gate. **Not a rung c result.**

## Why partial
- **Pairs 2 to 5 were lost to a container replacement and never ran.** e40c6 started 2026-11-28 at 09:25 UTC, detached
  from the runner session. Pair 1 (101, 202) finished, and its consoles were pushed at 10:47 and checked by sha256.
  The runner then stopped on a 403 (a billing error on the account's subscription, not the usage limit).
- **The container was replaced before the runner came back** on 2026-12-15. The chain, the jar, the scripts and the
  server folders were gone with it. Pairs 2 to 5 (20261030, 303, 31102026, 404, 505, 606, 707, 8675309) never ran.
- **At the lead's word, e40c6 is not finished on this build.** #526, #535 and #537 have merged since 6f26bec3, so rung c
  is re-run on iteration 32's build as e40c7. This filing is the one pair that ran.

## Setup
- **Build:** main 6f26bec3, 2026-11-28, one jar passed by `--jar` (sha256 9ac5446d…ddc3a0, in full
  9ac5446dc298208759753974768a92845dd1f453633607cde2fff2872fddc3a0). It carries #502 (the portal return) and #511 (the
  return after the rods), among 42 merges over e40c5's b6f2d4ba.
- **Protocol:** e40c4's: `goal=dragon; ticks=288000`, earned, strategist off, two at a time, replays on, run.py at
  174e0b3. No `--keep-world`, as for e40c5.
- **Completion:** 2 of 2 exit 0, 288000 ticks each, 09:25 to about 10:47 UTC.
- **Consoles:** on `claude/corpus-data-e40c6-consoles-1128` (3b066ea7). They were unpacked from there for these
  counts.

## The four criteria, per seed
The run is 4 game hours, so a tenth of it is 24 game minutes.

| | 101 | 202 |
| --- | --- | --- |
| Stuck game minutes (spells) | 75 (25): over a tenth | 36 (12): over a tenth |
| Deaths a game hour | 0.25 (1, Echo, a skeleton) | 0.5 (2: Kindred a skeleton; Sol a hoglin, in the Nether) |
| First iron pickaxe | 15.9 min (Echo) | 39.5 min (Sol) |
| Portal lit | yes, 48.9 min (Sol) | yes, 71.5 min (Sol) |

- **101's stuck minutes are Kindred's:** 25 spells, 21 of them "hole or pit" by score.py's kinds. Sol and Echo had
  none.
- **202's:** hole or pit 7, no walkable route 3, hemmed in 1, waiting 1.
- **Furthest stage:** on 101, portal lit, with no Nether entry. On 202, the Nether, by Sol.

## Rung c's stages, the two seeds

| Seeds reaching | e40c6, 2 seeds | e40c5, the same 2 | e40c4, the same 2 |
| --- | --- | --- | --- |
| A portal lit | 2 of 2 | 2 of 2 | 1 of 2 |
| The Nether | 1 of 2 (202 Sol) | 1 of 2 (202 Echo) | 0 of 2 |
| A fortress seen or reached | 1 of 2 (202 Sol saw one) | 1 of 2 (202 Echo reached one) | 0 of 2 |
| Blaze rods | 0 of 2 | 0 of 2 | 0 of 2 |
| A safe return | 0 of 2 | 0 (by construction) | 0 of 2 |

The e40c5 and e40c4 columns are their filings' figures for 101 and 202. Two seeds show what happened; they support no
comparison.

## What the lead asked for

### Nether crossings and time there
- **One crossing, one way:** 202 Sol, through the portal it lit. It entered at tick 86760 (eval-result's
  "nether_entered") and died there at tick 87547, 787 ticks (0.66 game minutes) later. The console's own death line gives
  tick 87709. The two clocks differ, so both are given.
- **Its 20 seconds of wall clock** (09:47:28 to 09:47:48): the Overworld advancement, then a way east through
  netherrack (6 bridge steps, digs and clears). It saw a fortress at 50, 66, 89 at 09:47:38.
- **No other player crossed.** After respawning in the Overworld (at -32, 69, -23), Sol never went back.
  - Its goal lines from there to the end are "End: Prepare": hurt and out of food 194, gather 48 blocks for the Nether
    trip 110, shelter 96, no way on 69, fight back 50.
  - From about tick 270600 it stood at -116, 65, -64 ("Climb to find another way", "waiting for a feasible step"), to
    the end.

### Damage taken in the Nether (#502)
Damage was taken: on e40c5's jar a crossed native body was invulnerable by construction (F-25b5), and here it is not.
From Sol's fight lines:
- **A piglin, 09:47:43:** health 16.0 at the fight's start; 3 hits, 1 critical; won with no damage taken (16.0 at its
  end).
- **A hoglin, 09:47:44:** health 16.0, food 5, saturation 0.0, armour 6, iron sword. 4 hits, 4 critical. Broken off at
  09:47:46, "Badly hurt; break off the fight", at health 3.0. So 13 health was lost in about 2 seconds.
- **Then 25 more "Fight hoglin" starts,** each cancelled at once with "Badly hurt; break off the fight", in about 2
  seconds. The fight started again and was broken off again, with no retreat or hazard-spell line between them.
  - The last line before the death: "treed spell at -11, 42, 52 in the_nether: hoglin 3.6 away (2.7 across), 2.3
    below, after it, out of strike reach".
  - Then "Sol was slain by Hoglin" (09:47:48), "doing 'Fight hoglin' in 'End: Blaze rods: fight back'", at hunger 4.
- **Replays:** the death replay `Sol-87709` and the respawn replay `Sol-87729` were written, but the server folders
  are lost (above), so they are not filed.

### Returns home with rods (#511)
None: no blaze rod was picked up on either seed, so #511's return could not come into play. There was no "Back through
the portal" line on either seed.

### Pearls
None picked up on either seed.

## Console
- **Scoring:** score.py (`--no-metrics`, on `claude/eval-blocked-1116`) on the two consoles.
- **ERROR lines:** 0.
- **Reconciliation:** one "Food changed during use" eat refusal (Kindred), with no blocked time; no other reconciliation
  line.

## Not claimed
- Not a rung c result, and not a comparison with e40c4 or e40c5: two seeds.
- The hoglin fight's restarts are one player's 2 seconds; no cause is named for them.
