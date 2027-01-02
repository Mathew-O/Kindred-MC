# F-25c4ii: a player cuts the cave vine it hangs on, and falls

2027-01-02, Intelligence. A fixture that fails on main `7bb93b7e3`. **No repair here.** Found by F-25c4ig's hanging guard.

**No case in a game is shown.** It is a hazard found beside another count and shown in a staged case, not a measured loss. It ranks below the repairs of F-25c4ig and F-25c4ih (Engineering, 2027-01-02).

## What it does

After stone or the like, a player whose view of the block is covered takes the cover off first: "Clear the way to stone at ..." (`gatherFrom`, `obstruction`). It isn't asked whether the player hangs on that cover. A cave vine hangs from above, so all below a cut goes with it.

## The fixture, `NativeVineItHangsOnGameTests`, STAGED

A stone wall 24 blocks high, a plant down its face to the ground, a player with a stone pickaxe put on it 20 blocks up and left to its own goal. It is moved by nothing but itself. Good: no plant cut from its own two cells while in the air, and no harm.

| Case | Main, one play |
|---|---|
| Cave vine | **red:** cut 19.3 up, told "Clear the way to stone"; a fall of 18.6 blocks, health 20 to 4 |
| Vine on the wall | no cut, no harm. It asked for the cut all the way down, and slid past each before it was done; the rest of a wall's vine would have stayed |
| Control: cave vine, no goal | slides down, longest fall 0.2, no harm |

An earlier play of the same scene had the same cut and fall and no harm: a player just joined takes none for 60 ticks. The fixture now waits that out.

One play each shows that it can be staged. It is no count.

## In games

**None shown.** e40c22 has three deaths by a fall in ten games; none of the three had this step as its goal before. A fall that is survived prints no line, so how often that happens can't be told. By the harm in the case, a fall some four blocks longer kills.
