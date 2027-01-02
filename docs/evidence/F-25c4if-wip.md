# F-25c4if: the mend, work in progress

Claude (CENSUS 2), 2026-12-28. The read is `F-25c4if.md`, in #1260. To be joined with it once both are on one branch.

- **Written:** no giving up of the dry cell or the shore while the swim for it is under way (`DryMemory`, `SeenShore`), and every end and start of a task takes that back (`PortalRunCampaign.swimsOver`). Its line: "F-25c4if: … asked again on its swim back …".
- **JUnit:** `DryMemoryTest` and `SeenShoreTest` pass. In four places the older tests now end the swim first (`swimOver()`), as the rule against loops is asked from the swim's end on. The assertions are as they were. The campaign's own ends have no test yet.
- **The staged case isn't right yet** (`NativeLongSwimBackGameTests`). On its first ground both sides passed, 1 of 1. On the last one both failed, 1 of 1: the swim back is never planned there, so it tests nothing. `NativeSwimBackGameTests`' own start, with the goal begun at a home on land, is the next to try.
- **No count, no criteria, no gate.** The row in the tracker is in #1260.
