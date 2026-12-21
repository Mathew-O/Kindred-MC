package dev.kindred.core.survival;

/**
 * F-25c6q5: the trip's stone gathered as a person mines it: down by its own staircase, taking what is level with its feet
 * and head, never opening the floor under its own feet. Under load its 48-block gather ate down round its feet into a
 * closed, roofed pit and shaft beside its table (Rearm red in 3 of 9 rounds of the classes), with no walk back up.
 */
public final class StairMining {
    private StairMining() { }

    /** Whether a block at height {@code targetY} may be taken by a player whose feet are at {@code feetY}: never below them. */
    public static boolean takes(int targetY, int feetY) {
        return targetY >= feetY;
    }
}
