# F-25c4fi — A healthy player can't get at the blaze

Date: 2026-12-23
Agent / branch: Claude (NETHER LAVA), claude/f25c4fj-fight-records-1223, at the lead's word; from F-25c4fh's read
Status: in progress; the read from the code done; what the fight records lacked is F-25c4fj's; the runs to come

## The question

In the third fortress batch 35 blaze fights were begun with 16 or more health. 11 brought the blaze down. Of the other 23, **the player never landed a blow in 19:** 12 were lost from sight, 9 ran out of their 300 ticks, one was out of range as it began and one had an unsafe way. The full table is on F-25c4fh's page.

## What the fight does in those 300 ticks, from the code (main 3e5bfac1)

`NativeFightAction`, a blaze out of a blow's reach or out of sight:

1. **It walks in a straight line at the blaze and nothing else** (`closeIn`). It plans no route and looks for no better place to stand. The heading is only asked whether the next block or so is safe.
2. **A blaze above it:** it comes to stand under it and hops on the spot, for `closeIn` jumps at a target more than 0.6 up and within 1.5 across. A hop lifts it 1.25, and a blow needs 2.8 or less between their feet, so a blaze about 4 up can be struck at the top of a hop and a higher one never.
3. **Over a gap or lava:** the heading is not safe, so it steps back from the edge instead, and forward again, till 40 such ticks end the fight as unsafe. The count begins again whenever a heading is safe, so it can go on to the end of its time.
4. **Behind a rail or a wall:** it walks into it and jumps. A fence is 1.5 high and a jump 1.25.
5. **It ends** after 300 ticks, after 60 on end with no line to the blaze, or over 24 off.

**What lets such a fight begin:** the goal asks one of a blaze within 24 if it sees ground within two across of the blaze and at most four below it (`strikeGround`, F-25c6m2). It does not ask whether it can get to that ground. The defence, "fight back", asks for no ground at all.

**Not known from this:** which of 2, 3 and 4 it is, and how often. The console does not say where the blaze was, **and neither did the fight records:** they hold the distance to it and not its height or side.

## Remaining

The base runs of the fortress worlds with the records kept (F-27a16, #941), on a main that has F-25c4fj; then each lost fight by where the blaze was; then a proposal by how often each place comes up.
