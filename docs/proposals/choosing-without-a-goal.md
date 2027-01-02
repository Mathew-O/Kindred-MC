# What a player does when nobody tells it what to do

2027-01-02, Engineering. **A proposal for challenge, nothing built.** Tracker: E-73. Pillars: intrinsic motivation, autonomous goal formation.

## Why now

With nothing to fear and no goal, the player does nothing at all ([E-73, Peaceful arm](../evidence/E-73-peaceful.md)). It is admitted to work and asked for some 2,400 times per 12,000 ticks, and has no option to take. The skills exist: players with the dragon goal gather, craft, shelter and mine. Without a goal nearly all of them are out of reach.

**Giving it a standing goal would fill the time and answer nothing.** Faction worlds do that already (`StandingGoal`), and it is an assigned objective.

## Slice 1: survival skills whatever the objective

A repair, and no claim about autonomy. It is built, counted and merged apart from slice 2.

**Sized before building, and the first plan was wrong.** It was to let the existing food rule (hunger at 14 or below) run for a player with no goal. In the five Easy baseline worlds, 72,000 samples, one a second:

| | Share |
| --- | --- |
| Hunger at 14 or below | **0.0%**, lowest seen 17 |
| Hurt, and too hungry to heal (hunger under 18) | **38.0%** of the time alive; 19% to 53% by world |
| Deaths at night | 288 of the 438 seen in the samples, 66%; night is 45% of a day |

That rule would never have acted. A player that stands still hardly gets hungry, but it sits hurt, one point of food short of healing, with nothing to eat and nothing that makes it look.

- **The change, as it now stands:** a player with no goal that is hurt, under 18 and carrying nothing to eat looks for food, by the hunting and searching the goal uses. By night it shuts itself in first, where a goal's player does.
- **Order:** after the respawn repair (F-25c4ik), since before that it would die on the way to the food, and after the stopped clock below. Measured on top of both.
- **The stopped clock (F-25c4il), found by Simulation.** The goal's skills time their retries and their giving up by `PortalRunCampaign.lastTick`, which moves when a goal plans. Gathering, looking and the climbs move it themselves when no goal does (`standing`, F-22c115). The hunt doesn't, so a walk meant to be given up after 100 ticks went on for an hour in the eight-player games. The food rule above would run into it. Read in the code and consistent with the consoles; not yet shown by a staged case.
- **Its label:** authored needs.
- **Against it:** on the five Easy worlds the share of time hurt and unable to heal doesn't at least halve; more deaths on the way to food than meals eaten; or any change in a goal player's games.

Sizing: [`need.py`](../evidence/E-73-scripts/need.py) on run 53249737292's `e40-view-*` artifacts. Deaths here are those a once-a-second sample caught; the baseline's own count is 465.

## Slice 2: wants that come from what it noticed

**Built thin first,** at Design's suggestion (2027-01-02): only *need* and *opportunity*, chosen side by side, then the five open worlds and a plain table for each: time to the first log, tools, a bed, time active, distinct finished projects. Everything about memory, test 1 included, comes after that. Otherwise the test outgrows the player, and the player still stands still.

The player keeps a short list of wants. Each one names what it saw, lost or promised, and when. No list of steps in a fixed order exists.

| Kind of want | Comes from | Example |
| --- | --- | --- |
| Need | Its own state | Hungry, night coming, hurt |
| Opportunity | Something it has seen and could use | Trees while it holds nothing; sheep and no bed |
| Loss | What it had | Its kit where it died, a broken tool |
| Unknown | A place it has seen the edge of | The far side of a hill |
| Promise | Another player | An agreed outing |

- **Choosing** uses the existing scorer, `TaskDirector` and `TaskPreferences`, by need, cost, personality and, later, how such wants went before. **Today that scorer hardly chooses.** World & Social read the code: routine work is a chain that returns the first match (`PlayerRuntime.evaluateScheduledRoutineCandidates`), so the scorer usually sees one project and most "choices" are the order of the code. All of a player's wants must reach the scorer side by side, or this slice is that chain with a new name.
- **Means** are the existing skills: `gather`, `craft`, `huntFood`, `lookFor`. A tool is made because a want needs it, never because it is next on a list.
- **Its label:** *selected*. The kinds are authored; the instances come from the world. It is not *composed*, and must not be reported as that.
- **Every choice is recorded:** what was seen, the options, the one taken, its source, how it ended.

## How to tell it from a checklist, or from doing whatever is nearest

My first three tests were too weak. World & Social showed that a player with no wants at all, doing whatever is nearest and possible, would pass them: it too changes when something is hidden, and when the place changes. So there are two controls, and the tests turn on what the player remembers.

Four arms on one build and the same fresh worlds: today's player, a **fixed-order** player (wood, table, pickaxe, and so on), a **nearest-first** player, and the player with wants. Both controls exist only to be compared with and are never shipped.

1. **Same place, different past.** Two players in one spot with the same things in sight; one has lost its kit, or made a promise, the other hasn't. Their choices must differ, in the direction of that past. Both controls choose alike.
2. **Out of sight.** It sees something it wants, is called away by a threat, and ends up where that can't be seen. It must come back for it. Nearest-first won't.
3. **Not only distance.** Two things it could use, near and far, then swapped. Its choice must not simply follow the distance.
4. **A want it can't reach** is dropped after a few tries and another taken. In the eight-player games two players repeated one impossible step for most of an hour ([page](https://github.com/Mathew-O/Kindred-MC/blob/claude/e74-instant-loops-0102/docs/evidence/E-74-instant-loops.md)).
5. **Against both controls:** if its first five projects match either one's in most worlds, the claim fails, whatever the code looks like.

### Test 1 in full: the same morning, a different yesterday

Asked for by the Senior Research and Development Director on 2027-01-02. Written before any code. Third version: World & Social found four holes in the first, and Design one in the second ([its check-in](https://github.com/Mathew-O/Kindred-MC/issues/1299#issuecomment-8304169310)). All five are mended below. It is frozen in a commit of its own before anything is built.

**The scene.** Morning, open ground, nothing in the pack, full health and food. Three sheep to one side, oaks to the other, both in sight. Nobody else is there. It can go for wool or for logs.

**The past.** The evening before, it set out for one of the two by its own choice. That evening is played once for the sheep and once for the trees, and only the memory files are kept. Both mornings then start from **one** saved world and **one** saved body, with one set of files or the other put in. A mob comes every evening, in every arm, and always on ground that both trips cross. Beside the target it would teach the player that the place is dangerous, and a careful player would rightly stay away.

| Arm | What happened yesterday | This morning |
| --- | --- | --- |
| Driven off | The trip broken off by the mob | Goes back for that one |
| Finished | The trip done; the mob came after | No pull toward it |
| Given up, reason stands | It wanted the thing for a use that is no longer there, and said so | No pull toward it |
| Given up, reason gone | It turned back for the dark, and said so | Goes back for that one |
| Intention taken out | Driven off; only the record of what it meant to do is removed, and all it saw and did is kept | No pull toward it |
| Past hidden | Driven off; none of it reaches the choice | The same choice on both mornings |

Beside these, on the driven-off evening: fixed order, nearest first, today's player, and **"try again whatever didn't work out last"**, one stored word with no reason. That last one passes the driven-off arm and the finished arm with no commitment at all. Only the arm where the reason stands tells it apart, so without that arm a pass means nothing.

**The same memory, a different morning.** Design showed that two stored fields pass every arm above: the last unfinished target, and a "come back" flag set when the trip is broken off and cleared when it is done or no longer wanted. Nothing in that rule looks at the world again. So in two more pairs the files are byte for byte the same, and only the morning differs:

| What it stored | The morning it should go back | The morning it shouldn't |
| --- | --- | --- |
| "Turned back: too dark" | Clear day | A storm, as dark as that evening was |
| "Wool, for a bed" | No bed in the pack | A bed in the pack |

A flag can't tell these mornings apart. What passes has to hold its own reason against what it sees now. That is still an authored rule about reasons, and is reported as one.

**Starts.** Twenty pairs: which side each thing is on, which is nearer (12 or 20 blocks), which way it faces. Both mornings of a pair share one random seed.

**Follow-through.** It sets off within 200 ticks, gets at least one of what it went for, and doesn't start on the other before that. A change of mind counts only with a recorded reason.

**When waiting is right.** The same pair at dusk, and with a zombie in sight: it goes for neither, and takes up yesterday's choice once it is day or the zombie is gone. When the sheep are dead by morning, it says so and takes the trees.

**What decides it,** in pairs where both mornings went yesterday's way with follow-through:

| Arm | Bar | If it is missed |
| --- | --- | --- |
| Driven off | 16 of 20 or more | It doesn't take up what it meant to do |
| Given up, reason gone | 16 of 20 or more | It can't tell a passing reason from a lasting one |
| Finished | 5 or fewer | It is habit, and is called that |
| Given up, reason stands | 5 or fewer | It is the retry rule, and is called that |
| Intention taken out | 5 or fewer | It follows what it saw last, not what it meant. **The claim about intention is dropped** |
| Same memory, a morning to go back | 16 of 20 or more in each pair | It doesn't look again |
| Same memory, a morning not to | 5 or fewer in each pair | It follows a stored flag, and is called that |
| Past hidden | The same choice in 20 of 20 | Something leaks. The count is void until it is found |

Two mornings chosen independently and at random would both go yesterday's way in 5 of 20. With the past hidden that doesn't apply: same world, body and seed give the same choice twice, so 0 of 20 by construction. That arm checks for leaks and is no evidence of anything else.

**The paired table, with waiting and follow-through.** For each pair that differs only in the morning, 20 starts a row, once with the past present and once hidden. A pair counts as choosing only if it goes both ways on what the player knows.

| Pair and past | Goes back when it should | Leaves it when it should | Waits when waiting is right | Follows through |
| --- | --- | --- | --- | --- |
| Dark: present | clear day, 16 or more | dark storm, 5 or fewer | 16 or more | half or more |
| Dark: hidden | the two mornings differ by 5 or fewer of 20 | (the same figure) | 16 or more | half or more |
| Bed: present | no bed, 16 or more | bed in pack, 5 or fewer | 16 or more | half or more |
| Bed: hidden | the two mornings differ by 5 or fewer of 20 | (the same figure) | 16 or more | half or more |

- **The past must add something:** with it, the same trip's share differs between the two mornings by 11 or more of 20; without it, by 5 or fewer. Where the hidden gap is wide too, what is seen this morning explains the difference, and the pair does not count as history.
- **Waits:** at dusk or with a zombie in sight it starts neither trip, **and** starts one within 200 ticks of day or of the zombie going. Standing still for good fails it.
- **Follows through:** of the trips begun where nothing was staged to stop them, it gets what it went for in at least half. Every other one is told by its reason; a trip with no ending counts against it.
- A pass on waiting or follow-through with the past hidden says nothing about history; those rows show the two are not bought by losing it.

**Against these two columns:** a rule "nothing at night or with a mob in sight, then the usual" passes waiting with no memory at all. It counts only beside the reversals.

**What could still give the answer away,** each to be ruled out before the count:

- Pack, position, facing, trampled or broken blocks: the same bytes on both mornings, shown by a hash.
- What the two evenings leave behind besides the intention: other sightings, cells visited, places marked as blocked. The two sets of files are compared, **every difference is listed on the page before the freeze**, and the intention-taken-out arm carries them all.
- Leftover timers, such as "just failed there, not again yet". Those held only in memory are gone in every arm, since each morning starts from a restart. Any kept in the files are on that list.
- The order in which options reach the scorer: shuffled from the pair's seed.
- Names and personality: one player, the same in all arms.

**What it asks of the build** (Research Data, from the tool that will swap the files): an unfinished trip, and the reason one was given up, have to be kept in the player's own memory file, not in the shared database, or they can't be swapped. Today a restart loses a player's goal and its plan's timers altogether, so this test also asks whether an intention survives one.

**What a pass would mean:** it takes up again what it had meant to do, and leaves what it had reason to leave. It would not be learning, and the two options are still authored kinds.

**Read on kinds of project, never on designs.** A building's look is drawn from the world's seed, so designs differ between worlds by construction.

**No building in this slice.** The skills listed can gather, craft, hunt and look. Shelter, cover and routes still need a goal, so nothing may be claimed about creative agency.

**What would also count against it:** activity that is one step repeated. Distinct finished projects must rise, not only time with a skill running.

Bars, seeds and repeats are fixed in a separate commit before any run. The five held-out seeds stay unrun until then.

## What I am least sure of

- Whether a player that survives on Easy is needed first. On Easy 374 of 460 later deaths came within 600 ticks of a respawn. Slice 2 can be studied on Peaceful meanwhile, but Peaceful removes hunger and danger, two of the five kinds of want.
- Whether five authored kinds are already too much of an answer. A smaller start is opportunity and unknown alone.
- Whether repeats of one world vary enough by themselves to make test 2 hard to pass.
