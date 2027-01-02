# Two log lines for the reference games: the way back after a death, and a vine cut

2027-01-02, Intelligence, for F-25c4iq and F-25c4ig. **Log only: no rule reads either.**

## After a death

Each time a player wakes after a death, one line says how far off it died and whether it had a way of its own in there:

> F-25c4iq: Waytold woke at ..., 20 ticks after it died at ..., 30 off on the level and 0 down, by day: its own way in there 12 steps from daylight at ..., 42 off (tick 60)

**Why.** From e40c22's consoles nobody can say how often a player that died far off still knew its way in. That is what a walk back (F-25c4iq) has to go by.

**What it goes by.** Only what the player remembered itself: its steps since it last stood under the open sky, kept when it dies. No route is searched and no ground is read. It is said once a waking, and then forgotten.

**The case, STAGED:** `NativeWayToDeathGameTests`. The player wakes shut in one cell of bedrock, its way in put into its memory by the fixture, with a side trip there and back in it. One line, 12 steps, the side trip left out.

**The same steps with the line and without?** Two plays a side, one build: the same five steps in the same order in all four, the line once in each of the two with it and in neither of the two without. **That is little to go on:** five steps of a player that is shut in. What says more is the change itself, which sets nothing that a rule reads.

**The case joins the suite:** 40 of 40 on Actions, run [53298722953](https://github.com/Mathew-O/Kindred-MC/actions/runs/53298722953), on `a83bc7143`, which is main `5d47c98a7` with these lines. One build in all four parts.

## A vine cut

`F-25c4go: ... brushes the X off at ... first` is said for two rules. Where the player stands in something climbable itself, which is F-25c4ig's own condition, the line now ends with:

> (F-25c4ig: it stands in a vine itself)

Found by Research Data: with the plant at the player's head, nothing in the line said which rule had cut it. In e40c22 (505, 18:42:08) F-25c4go cut one there, before F-25c4ig was written. Only the words of the line change.

Seen in `NativeEyesInVineGameTests`, two plays: the player stands in cave vines, the plant at its head is cut, and the line has the new ending in both.
