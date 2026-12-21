# e40c10 death boxes for REFACTOR (diagnosis and fixture staging only)

These are from e40c10 on main 5de0ed68, EARNED, goal=dragon. The source is each death's replay
(`replays/world/<name>-<tick>`), which holds a 33×17×33 block snapshot taken at the death tick, plus its state, its
last 20 log lines and its entities. Nothing was loaded in a server, and no kept world was touched or deleted.

| Row | Seed | Player-tick | Death (console) | Cause |
| --- | --- | --- | --- | --- |
| 3 | 101 | Echo-241653 | 09:00:26 at -276, 67, -121 | slain by zombie, "Fight zombie" |
| 12 | 31102026 | Sol-34580 | 10:40:06 at -1, 25, 83 | slain by zombie, "Fight zombie" |
| 13 | 404 | Echo-58526 | 10:45:01 at 24, 2, -13 | shot by skeleton, "Take cover from skeleton" |

Row 13's death is at y 2. Echo was climbing from y -3 to -1 in the seconds before. Its box covers y -4..7.

## Files
- `rowN-<seed>-<player>-<tick>-box.txt`: a 24×12×24 box centred on the death point, cut from the snapshot.
  - Each line is `x,y,z=block{props}` in absolute coordinates. Cells absent from the snapshot are air.
  - The header gives the feet position, health, food, the stage, and the snapshot's entities (block position, id,
    health; an item entity's health is its own 5).
- `rowN-…-positions.txt`: the player's last 40 "goal at X Y Z" console lines before the death, then the death line.
  Times are wall clock; the server ran faster than real time.
- `<seed>-<player>-<tick>/`: the replay itself (`replay.json`, `replay.snbt`), unchanged.
