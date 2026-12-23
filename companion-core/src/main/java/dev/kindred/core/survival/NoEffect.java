package dev.kindred.core.survival;

/**
 * In plain terms: tells when an AI player's steps to keep itself safe, a fight, a step back, a way out of the water, have come to
 * nothing several times running: it is where it was, nobody was hit, and it is no better off. From then on that time is time
 * stuck, as any other would be.
 *
 * Technical: F-25c4es. The watchdog counts no time in a safety step, however often it is given. In E-40's iteration 13 that hid
 * 605 of the ten games' minutes: a creeper across lava fought 771 times, walks out of the water refused by the hundred. A step
 * has an effect when the player is more than {@link #HERE} from where the row began, a hit landed either way, it placed or
 * broke or won something, or its health is up. {@link #IN_A_ROW} without one, and {@link #counts} holds until one has. Waiting and healing neither
 * count nor end a row, nor does work that came to nothing: that time is counted already.
 */
public final class NoEffect {
    /** How many safety steps with no effect make a row that counts. */
    public static final int IN_A_ROW = 5;
    /** Within this of where the row began, the player is where it was. */
    public static final double HERE = 2.0;

    /** What a step was: one to keep safe, a wait or a rest, or its work. */
    public enum Kind { SAFETY, WAIT, WORK }

    private double x, y, z;
    private float health;
    private boolean begun;
    private int row;

    /**
     * A step has ended, the player now at x, y, z with {@code health}. {@code made}: it placed, broke, took or won something, or a hit
     * landed either way. True when this step begins a row that counts.
     */
    public boolean ended(Kind kind, boolean made, double x, double y, double z, float health) {
        double dx = x - this.x, dy = y - this.y, dz = z - this.z;
        boolean effect = !begun || made || dx * dx + dy * dy + dz * dz > HERE * HERE || kind == Kind.SAFETY && health > this.health;
        if (effect) {
            row = 0;
            begun = true;
            this.x = x;
            this.y = y;
            this.z = z;
            this.health = health;
            return false;
        }
        // Worse off is no effect: what it has to better is the health it has now.
        this.health = health;
        return kind == Kind.SAFETY && ++row == IN_A_ROW;
    }

    /** Whether time in a safety step is time stuck. */
    public boolean counts() {
        return row >= IN_A_ROW;
    }

    public int row() {
        return row;
    }
}
