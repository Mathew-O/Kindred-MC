# World 707 at the waterfall and at the pool: consoles and staging (data only, for F-25c4eo and F-25c4ep)

The world is e40c11r's seed 707 as that batch left it (its artifact `e40-world-707-1`; players Kindred, Sol, Echo). Every run: `tools/eval/run.py --from-stage`, scenario `starters=Kindred,Sol,Echo; goal=dragon; edits=on; sprint=on; strategist=off; voice=off; keep=none; lessons=on; atlas=on; rescue=on; advice=on`. A test-only mod beside the build notes late ticks. Ticks in the consoles are the "asked again at tick" lines.

## The staged start
Sol's saved player file changed, nothing else in the world, with the two scripts here:
- `movep.py <Sol's .dat> -14.5 71.0 63.5` (its motion set to none as well)
- `givep.py <Sol's .dat> minecraft:bread 32` (first free slot, which was 2; food level set to 20)

Sol's file is `playerdata/74fa1451-61ee-45ea-a84a-5986fa97f13b.dat`. Runs are 12,000 ticks.

## Consoles
| File | Build | Start |
|---|---|---|
| `mainT1-`, `mainT2-staged-console.txt.gz` | main `2803b8ce` | staged |
| `waterT1-`, `waterT2-staged-console.txt.gz` | `57fdfc22` | staged |
| `waterU1-`, `waterU2-staged-console.txt.gz` | `6be5926b` | staged; Sol drowns in U2 at tick 9234, at 7, 55, 77 |
| `waterV1-`, `waterV2-staged-console.txt.gz` | `84c59443` | staged |
| `waterP1-`, `mainP1-staged-console.txt.gz` | `84c59443`, main `2803b8ce` | Sol in the pool instead: `movep.py … 7.5 57.0 77.5`, bread as above |
| `mainW1-`, `mainW2-`, `waterW1-`, `waterW2-staged-console.txt.gz` | main `2803b8ce`; `84c59443` | Sol beside the pit: `movep.py … -12.5 59.0 61.5`, bread as above; 6,000 ticks |
| `water2-plain-console.txt.gz` | `57fdfc22` | the world as it was, 36,000 ticks |

## The pool in `water2`, about ticks 10,139 to 14,223, in six stays (3,647 ticks by the goal lines within x 20 to 27, z 69 to 75)
The ground as the run started (`.` open, `W` water, `#` solid), x 20 to 27:

| z | Y 64 | Y 63 | Y 62 | Y 61 | Y 60 |
|---|---|---|---|---|---|
| 69 | #####.## | #####.## | #####.## | ######## | ######## |
| 70 | #####.## | #####.## | ######## | ######## | ######## |
| 71 | ####.... | ####...# | ####WW## | ####W### | ######## |
| 72 | ##.....# | ##.....# | ##WWWWW# | ##WWWWW# | ##WWWW## |
| 73 | ###...## | ##....## | #WWWWW## | #WWWWW## | #WWWWW## |
| 74 | ######## | ###.#### | ##WW#### | #WWW#### | WWWW#### |

| Ticks | Goal while there |
|---|---|
| 1,694 | Through the portal to the Nether - Walk to the portal |
| 1,212 | Through the portal to the Nether - Make a way to the portal: walk on |
| 574 | Get out of the water: to dry ground |
| 93 | get out of the water |

The walks to the portal ran out of progress at 22, 61, 73, a block under the surface ("stuck count … at 22, 61, 73", some 40 times, toward -5, 61, 62 and others). The way toward them leaves the pool under water, west at Y 60, z 74. Read, not shown: the walk takes it down into the pool, and the way out of the water takes it up again.

## The flooded trench (F-35c2), runs `mainW1`, `mainW2`, `waterW1`, `waterW2`
"Round it" is x -14 to -10, y 54 to 61, z 54 to 66; "in the water" is y 56 to 58, z 62 or 63 there, both from Sol's goal lines.

| Run | Ticks round it, of 6,000 | Into the water | What took it out |
|---|---|---|---|
| main 1 | 5,434 | 19 | Make a way to the portal: walk on 11, Walk to the portal 8 |
| main 2 | 5,097 | 10 | Make a way … walk on 6, Walk to the portal 3 |
| branch 1 | 4,223 | 23 | Walk to the portal 14, Make a way … walk on 7, others 2 |
| branch 2 | 3,712 | 14 | Walk to the portal 8, Make a way … walk on 4, others 2 |

The ground as the run started (`.` open, `W` water, `#` solid), x -16 to -9:

| z | Y 60 | Y 59 | Y 58 | Y 57 | Y 56 | Y 55 |
|---|---|---|---|---|---|---|
| 58 | ###.#### | ###..### | ###..### | ####..## | ####W### | ######## |
| 59, 60 | ###.#### | ###..### | ###..### | ####.### | ####W### | ######## |
| 61 | ###..### | ###..### | ####.### | ####.### | ####W### | ######## |
| 62, 63 | ###W.### | ###WW### | ####W### | ####W### | ####W### | ######## |
| 64 | ###..### | ###..### | ####.### | ####.### | ####W### | ######## |
