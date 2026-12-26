package dev.kindred.core.survival;

/**
 * In plain terms: how far from where it began a player goes to look for animals, so that look after look does not carry it off
 * across the country; and that the way back in is always open to it.
 *
 * Technical: F-25c4ej, slice E. The look was held to 192 blocks of home, and past that every way was refused, the way home
 * too: 52 of the 69 headings that ended where they began in e40c14. Its ring is round where the look began, {@link #REACH}
 * across the ground; a look that begins within {@link #KEPT} ticks of the last keeps that one's centre, unless the player has
 * worked elsewhere since, or lives again. Pure: places and ticks in.
 */
public final class LookRing {
    public static final int REACH = FoodStock.LOOK_REACH, KEPT = 12_000;
    /** How far from the centre work done is work elsewhere. */
    public static final int ELSEWHERE = 96;

    private boolean set;
    private int x, z;
    private long last;

    /** A look begins or goes on at {@code (atX, atZ)}: its centre is the last look's, or here. True when it is here. */
    public boolean looks(int atX, int atZ, long tick) {
        boolean fresh = !set || tick - last > KEPT;
        if (fresh) {
            set = true;
            x = atX;
            z = atZ;
        }
        last = tick;
        return fresh;
    }

    /** Work done at {@code (atX, atZ)}: far from the centre, the next look has a centre of its own. */
    public void worked(int atX, int atZ) { if (set && Math.hypot(atX - x, atZ - z) > ELSEWHERE) set = false; }

    /** A new life. */
    public void forget() { set = false; }

    public int x() { return x; }

    public int z() { return z; }

    /** Whether a walk from {@code from} to {@code to} keeps within {@code reach} of a centre, or outside it comes nearer. */
    public static boolean allows(int centreX, int centreZ, double reach, int fromX, int fromZ, int toX, int toZ) {
        double to = Math.hypot(toX - centreX, toZ - centreZ);
        return to <= reach || to < Math.hypot(fromX - centreX, fromZ - centreZ);
    }
}
