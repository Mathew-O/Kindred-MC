package dev.kindred.core.survival;

/**
 * F-25c6q5: the trip's stone gathered as a person mines it: down by its own staircase, taking what is level with its feet
 * and head, never opening the floor under its own feet. Under load its 48-block gather ate down round its feet into a
 * closed, roofed pit and shaft beside its table (Rearm red in 3 of 9 rounds of the classes), with no walk back up.
 */
public final class StairMining {
    private StairMining() { }

    /**
     * Whether a block at height {@code targetY} may be taken by a player whose feet are at {@code feetY}: never below them,
     * and never the floor of a stand ({@code stepOver}: the two cells over the block open), which
     * is a step of its own stair (its second fix took the floor of the step behind it at the stair's foot: 0 of 20, every one
     * with no walk up).
     */
    public static boolean takes(int targetY, int feetY, boolean stepOver) {
        if (targetY < feetY) return false;
        return !stepOver;
    }
}
