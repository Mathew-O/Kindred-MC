package dev.kindred.core.survival;

/**
 * F-25c6q5: the trip's stone gathered as a person mines it: down by its own staircase, taking what is level with its feet
 * and head, never opening the floor under its own feet. Under load its 48-block gather ate down round its feet into a
 * closed, roofed pit and shaft beside its table (Rearm red in 3 of 9 rounds of the classes), with no walk back up.
 */
public final class StairMining {
    private StairMining() { }

    /**
     * Whether a block at height {@code targetY} may be taken by a player whose feet are at {@code feetY}.
     * <ul>
     * <li>Two or more below its feet: never.</li>
     * <li>One below its feet, beside it (never its own support, which the gather refuses already): only when, with it gone,
     * that cell is a stand with its two cells over it open ({@code stepOut}), a one-deep hole with room to step back up. On a
     * thin or stony floor it takes the floor beside it one step down at a time, each hole a step from where it stands.</li>
     * <li>Level with its feet or over: taken, except, while below where this gather began ({@code belowStart}), the floor of
     * a stand ({@code stepOver}: the two cells over the block open), a step of its own stair (its second fix took the floor
     * of the step behind it at the stair's foot: 0 of 20, every one with no walk up). At or above where it began, an
     * outcrop's top is surface, not its stair.</li>
     * </ul>
     * "Below where this gather began" is the player's own memory of its start, not the world's heightmap: in an open pit it
     * dug itself the heightmap is the pit's floor.
     */
    public static boolean takes(int targetY, int feetY, boolean stepOver, boolean belowStart, boolean stepOut) {
        if (targetY < feetY - 1) return false;
        if (targetY == feetY - 1) return stepOut;
        return !(belowStart && stepOver);
    }
}
