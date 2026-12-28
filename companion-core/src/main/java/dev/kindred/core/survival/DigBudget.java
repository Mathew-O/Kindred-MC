package dev.kindred.core.survival;

/**
 * In plain terms: whether a player carries enough pickaxe to dig all the way down to its portal, counting the stone ones it
 * can make on the way.
 *
 * Technical: F-25c6k6. A staircase down took 2.3 breaks a level in the two clean cases on e40c12r (101 Sol, 66 over 29
 * levels; 202 Sol, 68 over 29), in the shaft two cells wide it dug then; stairs that can be climbed again take 2.9 (F-25c6k24a: 258
 * over 88 levels). The dig gives its own cobble, so a stone pickaxe on the way costs two sticks, and a table
 * once: carried, or four planks. Only its own inventory, as counts; nothing of the world.
 */
public final class DigBudget {
    /** Uses a level: what a dig needs to begin. */
    public static final double A_LEVEL = 3.0;
    /** This share of it or more is a near miss: wood is fetched only if a tree is near, else the dig begins at once. */
    public static final double NEAR = 0.75;
    /** How near a tree it sees or remembers must be for a near miss to fetch its wood. */
    public static final int TREE_NEAR = 64;
    /** The uses of a stone pickaxe. */
    public static final int STONE_USES = 131;
    /** This many uses or fewer left on its last pickaxe, the next is made. */
    public static final int LAST_USES = 8;

    /** What to do before a dig: begin it, fetch wood if some is near, or fetch wood first. */
    public enum Verdict { BEGIN, WOOD_IF_NEAR, WOOD_FIRST }

    private DigBudget() { }

    /** The uses a dig of {@code levels} needs. */
    public static int needed(int levels) {
        return (int) Math.ceil(A_LEVEL * Math.max(0, levels));
    }

    /**
     * The stone pickaxes its wood makes: two sticks each, sticks from planks two to four, planks from logs one to four, and
     * four planks for a table first with none carried.
     */
    public static int makeable(int sticks, int planks, int logs, boolean table) {
        int wood = Math.max(0, planks) + 4 * Math.max(0, logs) - (table ? 0 : 4);
        if (wood < 0) return 0;
        return (Math.max(0, sticks) + wood / 2 * 4) / 2;
    }

    /**
     * With no pickaxe held, whether its pack makes a stone one (F-25c4fz): three cobblestone, the wood for its sticks, and a table
     * carried, at hand, or four planks of what is left.
     */
    public static boolean makesOne(int cobble, int sticks, int planks, int logs, boolean table) {
        return cobble >= 3 && makeable(sticks, planks, logs, table) >= 1;
    }

    /** The uses it has for the dig: {@code uses} left on the pickaxes held, and those it can make; none with none held. */
    public static int has(int uses, int sticks, int planks, int logs, boolean table) {
        return uses <= 0 ? 0 : uses + STONE_USES * makeable(sticks, planks, logs, table);
    }

    /**
     * The planks' worth it must still hold after a chest is made for its rods (F-25c6i10), for a dig of {@code levels} it holds
     * {@code uses} for: a table, since the chest's own is left where it stands, and the sticks of the stone pickaxes it lacks. None
     * with enough uses, or with no pickaxe: then its tools come first.
     */
    public static int keeps(int levels, int uses) {
        if (uses <= 0 || uses >= needed(levels)) return 0;
        int planks = 4;
        while (has(uses, 0, planks, 0, false) < needed(levels)) planks++;
        return planks;
    }

    public static Verdict verdict(int levels, int has) {
        double needed = A_LEVEL * Math.max(0, levels);
        return has > 0 && has >= needed ? Verdict.BEGIN : has > 0 && has >= NEAR * needed ? Verdict.WOOD_IF_NEAR : Verdict.WOOD_FIRST;
    }
}
