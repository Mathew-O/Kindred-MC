# Does the walk round find a way on real ground (F-25c6i34)?

What asked `LedgeWalk.find` on the 16 kept grounds; the answer is on [F-25c6i34's page](../../F-25c6i34.md). Kept for new ground.

1. `ledge.py` finds the fights at a ledge in the unpacked fight records; `grounds.py` puts the nearest kept replay's ground to each.
2. In a throwaway tree: `probe.patch` (switches for each rule of the search) and `NativeLedgeProbeGameTests.java.txt` as a GameTest class. It reads `$PROBE/i33/grounds.json`, lays each ground in the Nether and prints `PROBE` lines.
