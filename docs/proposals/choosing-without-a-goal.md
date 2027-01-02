# What a player does when nobody tells it what to do

2027-01-02, Engineering. **A proposal for challenge, nothing built.** Tracker: E-73. Pillars: intrinsic motivation, autonomous goal formation.

## Why now

With nothing to fear and no goal, the player does nothing at all ([E-73, Peaceful arm](../evidence/E-73-peaceful.md)). It is admitted to work and asked for some 2,400 times per 12,000 ticks, and has no option to take. The skills exist: players with the dragon goal gather, craft, shelter and mine. Without a goal nearly all of them are out of reach.

**Giving it a standing goal would fill the time and answer nothing.** Faction worlds do that already (`StandingGoal`), and it is an assigned objective.

## Slice 1: survival skills whatever the objective

A repair, and no claim about autonomy.

- **The gap:** a player with no goal looks for food or its bed only if it has a build, a field or a ranch, or the server allows bases (`PlayerRuntime.lifeFirst`). Night shelter runs only under a goal.
- **The change:** food when hunger is low, and shelter or a bed by night, for every player admitted to work.
- **Its label:** authored needs.
- **Against it:** a goal player's games change in any way, or the player starves beside food it has seen.

## Slice 2: wants that come from what it noticed

The player keeps a short list of wants. Each one names what it saw, lost or promised, and when. No list of steps in a fixed order exists.

| Kind of want | Comes from | Example |
| --- | --- | --- |
| Need | Its own state | Hungry, night coming, hurt |
| Opportunity | Something it has seen and could use | Trees while it holds nothing; sheep and no bed |
| Loss | What it had | Its kit where it died, a broken tool |
| Unknown | A place it has seen the edge of | The far side of a hill |
| Promise | Another player | An agreed outing |

- **Choosing** is the existing path: `TaskDirector` and `TaskPreferences`, by need, cost, personality and, later, how such wants went before.
- **Means** are the existing skills: `gather`, `craft`, `huntFood`, `lookFor`. A tool is made because a want needs it, never because it is next on a list.
- **Its label:** *selected*. The kinds are authored; the instances come from the world. It is not *composed*, and must not be reported as that.
- **Every choice is recorded:** what was seen, the options, the one taken, its source, how it ended.

## How to tell it from a checklist in disguise

Three arms on one build and the same fresh worlds: today's player, a fixed-order player (wood, table, pickaxe, and so on) and the player with wants. The fixed-order arm exists only to be compared with and is never shipped.

1. **Hide what it saw.** The same start with the trees or the sheep taken out: the want must go, and another be taken.
2. **Change the place.** The order of its first five projects must differ more between worlds than between repeats of one world.
3. **Against the fixed order.** If its first five projects match the fixed-order player's in most worlds, it is a checklist, whatever the code looks like.

**What would count against the claim:** failing any of the three. Or activity that is one step repeated: time in distinct finished projects must rise, not only time with a skill running.

Bars, seeds and repeats are fixed in a separate commit before any run. The five held-out seeds stay unrun until then.

## What I am least sure of

- Whether a player that survives on Easy is needed first. On Easy 374 of 460 later deaths came within 600 ticks of a respawn. Slice 2 can be studied on Peaceful meanwhile, but Peaceful removes hunger and danger, two of the five kinds of want.
- Whether five authored kinds are already too much of an answer. A smaller start is opportunity and unknown alone.
- Whether repeats of one world vary enough by themselves to make test 2 hard to pass.
