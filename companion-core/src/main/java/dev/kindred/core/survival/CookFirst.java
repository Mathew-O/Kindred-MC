package dev.kindred.core.survival;

/**
 * In plain terms: a player about to eat its meat raw, with a furnace and something to burn in its bag and nothing after it, cooks it first and eats it then. About
 * to go through its portal to the Nether, it cooks what raw meat it has before it goes.
 *
 * Technical: F-25c4ea2. The eating asks {@link #holds} before each raw meal; the plan carries out the cooking while {@link #on}. It begins only where nothing
 * is near, no blow came for {@value #QUIET} ticks, by day or in its shelter, in the Overworld and on dry ground. With the bar at {@value #HUNGRY} or less one
 * piece is eaten raw first. The raw meal waits {@value #PIECE} ticks a piece and {@value #OVER} more at most; a mob or a blow lets it eat as before, and it goes
 * back for its furnace and its meat after. It waits only while the cooking is being done: with other steps given for {@value #IDLE} ticks it eats. Not had back in {@value #BACK_BY} ticks, both are let go. Over, refused or let go, no other for {@value #REST} ticks.
 * Before a crossing ({@link #crosses}) it is up to {@value #MOST_CROSSING} pieces, of any kinds, whatever else it has, once a crossing; till it is over the player doesn't go through.
 */
public final class CookFirst {
    public static final int MOST = 4, MOST_CROSSING = 8, PIECE = 200, OVER = 200, QUIET = 200, HUNGRY = 6, REST = 1200, BACK_BY = 2400, IDLE = 60;

    /**
     * What the player sees of itself as it is about to eat: {@code raw} pieces of meat a furnace cooks, {@code other} better food in
     * its bag, {@code shutIn} walled in from a danger, or in its pit in the open: its next steps are that shelter's, not the cooking's. */
    public record Look(boolean overworld, boolean dry, boolean dark, boolean sheltered, boolean mob, int bar, int raw, boolean other, boolean furnace,
                       boolean fuel, boolean furnaceBusy, boolean pickaxe, boolean shutIn) { }

    /** Why it is over, for its line. */
    public enum End { COOKED, REFUSED, LET_GO, DIED }

    private long workedAt = Long.MIN_VALUE / 2;
    private long since = Long.MIN_VALUE, blowAt = Long.MIN_VALUE / 2, restsUntil = Long.MIN_VALUE;
    private int pieces;
    private boolean rawFirst, mob, crossing, crossed;

    /** A blow it took: no meal is begun so soon after. */
    public void blow(long tick) { blowAt = tick; }

    public boolean on() { return since != Long.MIN_VALUE; }

    public long since() { return since; }

    public int pieces() { return pieces; }

    /** Whether the raw meal waits: asked as it would eat one, and it begins the cooking where it may. */
    public boolean holds(Look look, long tick) {
        mob = look.mob();
        if (!on() && !begins(look, tick)) return false;
        // Better food in its bag, the cooked meat among it: eaten as ever.
        if (look.other() || pressed(tick) || tick - since > (long) pieces * PIECE + OVER || tick - workedAt > IDLE) return false;
        // Too hungry to run: one piece as it is, at once, and the rest cooked.
        if (rawFirst && look.bar() <= HUNGRY) return false;
        rawFirst = false;
        return true;
    }

    private boolean begins(Look look, long tick) {
        if (tick < restsUntil || pressed(tick) || look.shutIn() || !look.overworld() || !look.dry() || look.dark() && !look.sheltered()) return false;
        if (look.raw() <= 0 || look.other() || !look.furnace() || !look.fuel() || look.furnaceBusy() || !look.pickaxe()) return false;
        boolean one = look.bar() <= HUNGRY;
        // The one piece it has is the one it eats raw.
        if (one && look.raw() == 1) return false;
        since = workedAt = tick;
        pieces = Math.min(MOST, look.raw() - (one ? 1 : 0));
        rawFirst = one;
        crossing = false;
        return true;
    }

    /** Log only: the first thing {@link #holds} would refuse to begin for, in its own order; empty where it would begin. Asks and changes nothing else. */
    public String why(Look look, long tick) {
        if (tick < restsUntil) return "rests";
        if (look.mob()) return "a mob";
        if (tick - blowAt < QUIET) return "a blow";
        if (look.shutIn()) return "shut in";
        if (!look.overworld()) return "not the Overworld";
        if (!look.dry()) return "not on dry ground";
        if (look.dark() && !look.sheltered()) return "too late";
        if (look.raw() <= 0) return "no raw meat";
        if (look.other()) return "better food";
        if (!look.furnace()) return "no furnace";
        if (!look.fuel()) return "nothing to burn";
        if (look.furnaceBusy()) return "furnace in use";
        if (!look.pickaxe()) return "no pickaxe";
        return look.bar() <= HUNGRY && look.raw() == 1 ? "its only piece" : "";
    }

    /** Asked as its next step is through its lit portal to the Nether: whether it begins to cook first. A mob or a blow just now puts it off; anything else it lacks doesn't. */
    public boolean crosses(Look look, long tick) {
        mob = look.mob();
        if (on() || crossed || pressed(tick) || look.shutIn() || !look.overworld() || !look.dry() || look.dark() && !look.sheltered()) return false;
        if (look.raw() <= 0 || !look.furnace() || !look.fuel() || look.furnaceBusy() || !look.pickaxe()) return false;
        // Too hungry to run: one piece as it is first, as for a meal; its only one is eaten so.
        boolean one = look.bar() <= HUNGRY;
        if (one && look.raw() == 1) return false;
        since = workedAt = tick;
        pieces = Math.min(MOST_CROSSING, look.raw() - (one ? 1 : 0));
        rawFirst = one;
        crossing = true;
        crossed = true;
        return true;
    }

    /** Whether what it cooks is for a crossing. */
    public boolean crossing() { return on() && crossing; }

    /** Through, on the other side: the next crossing is another. */
    public void through() { crossed = false; }

    /** A step of the cooking given: it is being done. */
    public void worked(long tick) { workedAt = tick; }

    /** The one raw piece eaten: the rest waits. */
    public void ate() { rawFirst = false; }

    /** A mob near or a blow just now: nothing is begun, and it does not stand by its furnace. */
    public boolean pressed(long tick) { return mob || tick - blowAt < QUIET; }

    /** Told of a mob near where the eating is not asked. */
    public void mob(boolean near) { mob = near; }

    /** Its furnace and meat not had back in time. */
    public boolean overdue(long tick) { return on() && tick - since > BACK_BY; }

    public void over(End end, long tick) {
        since = Long.MIN_VALUE;
        rawFirst = false;
        restsUntil = end == End.DIED ? Long.MIN_VALUE : end == End.COOKED ? tick : tick + REST;
        if (end == End.DIED) {
            blowAt = Long.MIN_VALUE / 2;
            crossed = false;
        }
    }
}
