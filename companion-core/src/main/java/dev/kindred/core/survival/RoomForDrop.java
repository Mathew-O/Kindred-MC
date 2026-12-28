package dev.kindred.core.survival;

import dev.kindred.core.guide.Worth;
import java.util.Set;

/**
 * In plain terms: before it walks to something lying about, a player with a full bag asks whether it goes in. For what it needs it first
 * throws away a stack of something it has plenty of; with a mob about it waits with that; for the rest it doesn't bother.
 *
 * Technical: F-25c6i35a. In twenty whole games four of twelve blaze rods seen were left on the floor, the player in their own cell and
 * every slot of its bag taken. Pure: no Minecraft types, no state.
 */
public final class RoomForDrop {
    /** What to do about a drop before any walk to it. */
    public enum Step {
        /** It goes in: walked to as ever. */
        WALK,
        /** It doesn't go in and isn't needed: not walked to. */
        PASS_BY,
        /** It is needed and doesn't go in, with a mob about: nothing is thrown now, and it is asked again. */
        LATER,
        /** It is needed and doesn't go in: a stack is thrown for it, and with none to throw it is left. */
        MAKE_ROOM
    }

    /** What the goal ends on and can't be made: worth a slot even where nothing names it as wanted yet. */
    private static final Set<String> FOR_THE_END = Set.of("minecraft:blaze_rod", "minecraft:ender_pearl", "minecraft:ender_eye");

    /** Netherrack kept when the bag is full, as of cobblestone: a bridge and a wall take blocks. */
    public static final int NETHERRACK_KEPT = 64;

    /** Whether it is worth throwing a stack for: on the plan's own list, short for its run, better than its kit, or for the End. */
    public static boolean needed(String item, boolean onItsList, Worth.Keep keep) {
        return onItsList || keep == Worth.Keep.UPGRADE || keep == Worth.Keep.CARRY || FOR_THE_END.contains(item);
    }

    public static Step step(boolean fits, boolean needed, boolean mobAbout) {
        if (fits) return Step.WALK;
        if (!needed) return Step.PASS_BY;
        return mobAbout ? Step.LATER : Step.MAKE_ROOM;
    }

    /** Of {@code total} netherrack held, how many of a stack of {@code stack} may go. */
    public static int netherrackOver(int stack, int total) {
        return Math.max(0, Math.min(stack, total - NETHERRACK_KEPT));
    }

    private RoomForDrop() {}
}
