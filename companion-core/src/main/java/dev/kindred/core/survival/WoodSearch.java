package dev.kindred.core.survival;

/**
 * In plain terms: how long a player has looked for wood before a dig without finding any, and when to leave off and dig with
 * the pickaxe it has. In a desert there is none to find.
 *
 * Technical: F-25c6k6, the lead's bound. Asked on each pass of the search. Only the time between two passes close together
 * counts, as {@code WalkClock}'s: a night dug in, a fight or a meal is left out. More uses for the dig than at the last gain
 * start it afresh. Given up, it stays so for that portal until the uses or the wood held go up. With no pickaxe held it is
 * never given up: there is nothing to dig with.
 */
public final class WoodSearch {
    /** Ticks of looking with no more uses for the dig, after which it is given up. */
    public static final int AFTER = 6_000;
    /** Passes further apart than this had something else between them. */
    static final int PASS = 100;

    private long last = Long.MIN_VALUE / 2, spent;
    private int best = -1;
    private boolean over;
    private int overUses, overWood;

    /**
     * A pass at tick {@code now}, short of wood: {@code uses} for the dig (held and makeable), {@code wood} held in all by any
     * one measure, a {@code pickaxe} held or not. True where the search is given up and the dig is to begin.
     */
    public boolean givenUp(long now, int uses, int wood, boolean pickaxe) {
        if (over && (uses > overUses || wood > overWood)) reset();
        if (over) return pickaxe;
        long since = now - last;
        last = now;
        if (uses > best) {
            best = uses;
            spent = 0;
        } else if (since <= PASS) {
            spent += since;
        }
        if (!pickaxe || spent < AFTER) return false;
        over = true;
        overUses = uses;
        overWood = wood;
        return true;
    }

    public long spent() { return spent; }

    public void reset() {
        last = Long.MIN_VALUE / 2;
        spent = 0;
        best = -1;
        over = false;
    }
}
