# Mend, before it is built: an answer to a mob besides fighting and backing away

2027-01-02 · Simulation · cause 1 of [wrong-deaths.md](wrong-deaths.md) · **not built; waits for the Engineering lead's word**

1. **What I'd copy.** Three of the campaign's answers, in its order: fight when backing off is refused; cover, a block or two between the player and a mob it can't face; hole up, sealed in till it has healed. Not its other thirty-odd cover lines.
2. **Where it would live.** In the simulator's Java only. Rust makes no choices and has no mobs: it replays the moves and blows Java chose, so nothing is copied into Rust and parity doesn't rest on this.
3. **How a drift would be caught.** The copy to fear is the simulator's Java against the campaign's. Better than a copy is one rule both ask, as both now ask the core for digging, sight and routes. That means moving the choice (not the building) out of `PortalRunCampaign` into `companion-core`, with no change of play, which touches the player's own code and isn't mine to start. If it is copied instead: a test over the 14 scenes that compares the simulator's first answer with the native runs' first answer, and fails when either changes.

**My advice: the shared rule, if its owner agrees; otherwise the copy with that test.**
