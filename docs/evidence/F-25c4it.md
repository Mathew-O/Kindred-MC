# F-25c4it: no way back to its own table, and ten seconds with nothing to do

2027-01-02, Intelligence, at Engineering's word. Read from logs. **Nothing is staged, built or counted.**

## How it was found

`NativeThroughWallGameTests.aGoalGoesOnWhileTheBuildStandsBack` was red in 1 of 40 servers of run [53312056889](https://github.com/Mathew-O/Kindred-MC/actions/runs/53312056889) (`ho-3/build-28`, `14b13600a`): "Stood 201 ticks with no task", where under 100 is asked. In the other 79 plays of it in that run and [53309828780](https://github.com/Mathew-O/Kindred-MC/actions/runs/53309828780) the longest stretch was 1 to 8 ticks.

The build that stood back didn't hold the player. It wanted a stone sword and its crafting table was three blocks off. "No walkable route", three times. The sword was set aside for a minute, no other step was feasible, and after 200 ticks F-25c4fp's early move set it going. It then made its sword.

## How much of it is the scene

**Most of it.** The case's floor is one block thick with an empty layer under it, one block high. The player digs stone out of the floor and drops into that layer: in 77 of the 80 plays it stood there at some time. It had set its table down there, went up, dug a second hole three blocks away and dropped in again. Between the two holes there is a gap one block high, which no player walks through, and nothing to climb onto. Its "unreachable 117" comes from the same.

**In ten real games it was not seen.** In e40c22's games of three players, 142 walks to its own table ended, 20 of them with no way there. None of the 20 was followed by F-25c4fp's early move for that reason. One early move came within 400 lines of such a refusal; read, that player was digging toward lava and its table had nothing to do with it. A wait shorter than 200 ticks writes no line and isn't counted.

## What a person does

It lays another table where it stands, if it has the wood, and it mostly has: this player had picked up five logs since it last made planks. Or it goes on with what needs no table. It doesn't stand still.

## What comes first

1. Whether main does the same from this moment: the same plot, the table three blocks off with no way to it, nothing else feasible. A staged case, STAGED, with the two holes as they were.
2. The same on open ground with a real reason for no way, say a table left behind a wall. Only if it is red there as well is a repair worth its risk.
3. Then, if so: a table that can't be reached counts as none for the next craft, so that a new one is laid. That touches every craft at a table, so its guards are the table cases, and it must not leave tables behind where the old one could be had.

**Its place in the queue is low,** by these numbers: behind the badly hurt player and the blaze, which cost lives.

The case's own mark stays at 100. It is a real idle stretch.
