package dev.kindred.core.route;

/**
 * In plain terms: where a jump over a gap would take a player, from where it stands and how fast it is going, and whether it
 * would come down on the block it means to with its body clear of lava and fire all the way.
 *
 * Technical: F-25c6n9. Vanilla's own movement on plain ground, tick by tick: a jump's 0.42 up and, sprinting, 0.2 along the
 * way it faces; its input's push (0.98 of its speed on the ground, 0.02 in the air, 1.3 times each at a sprint); 0.546 of its
 * speed kept a tick on the ground and 0.91 in the air; gravity 0.08 and 0.98. Up and down come before across in a tick, so what
 * holds a body up is asked where it was before its last move; and a ceiling its head meets ends its rise there. A block its side
 * would touch on the way, or its feet come down on short of the landing, is no way to jump: what follows is not reckoned. It faces the landing's middle, turning as the
 * walk turns a body, and by it no longer turns. Its push may be let go in the air, as a player lets go of the key so as not to fly
 * past; landed, it is, and it slides. Pure: the caller says which cells harm.
 */
public final class GapJump {
    /** Half a player's width, and its height. */
    private static final double HALF = 0.3, TALL = 1.8;
    /** Spare room asked for beside what harms: the walk's body is followed to within a few hundredths of a block. */
    private static final double SPARE = 0.05;
    /** Nearer the landing's middle than this it keeps the way it faces, rather than turn about as it passes. */
    public static final double KEEPS_FACING = 0.4;
    /** Never let go: its push held to the landing. */
    public static final int HELD = 99;
    /** The ticks after which its push is let go that are tried, held first. */
    private static final int[] LET_GO = {HELD, 10, 8, 6, 5, 4, 3, 2, 1};
    /** A jump back to its own level is down again in 12 ticks. */
    private static final int LONGEST = 16;

    private GapJump() { }

    /** What is in a cell: something that harms a body, or something its head cannot pass. */
    @FunctionalInterface
    public interface Cells { boolean at(int x, int y, int z); }

    public enum Answer { LANDS, SHORT, PAST, HARMED, BLOCKED }

    /** What the jump comes to, and where its body is at rest, or is when it goes wrong. */
    public record Flight(Answer answer, double x, double z, int ticks) {
        public boolean lands() { return answer == Answer.LANDS; }
    }

    /** A jump that lands: at a sprint or a run, and after how many ticks its push is let go. */
    public record Jump(boolean sprint, int letGo) { }

    /**
     * The jump to make from here that lands, a run before a sprint and its push held before let go; null when none does.
     *
     * @param maySprint whether it has the food to
     */
    public static Jump choose(double x, double y, double z, double vx, double vz, float yaw, double tx, double tz, boolean maySprint, double speed, Cells harm, Cells solid) {
        for (int gait = 0; gait <= (maySprint ? 1 : 0); gait++) for (int letGo : LET_GO) {
            if (fly(x, y, z, vx, vz, yaw, tx, tz, gait == 1, letGo, speed, harm, solid).lands()) return new Jump(gait == 1, letGo);
        }
        return null;
    }

    /**
     * The jump from {@code x, y, z} at {@code vx, vz} a tick, facing {@code yaw}, onto the block whose middle is at
     * {@code tx, tz}, at the same level.
     *
     * @param letGo the ticks after which its push is let go, {@link #HELD} for never
     * @param speed its walking speed (0.1 for a player with nothing on it)
     */
    public static Flight fly(double x, double y, double z, double vx, double vz, float yaw, double tx, double tz, boolean sprint, int letGo, double speed, Cells harm, Cells solid) {
        double fromX = x, fromZ = z, vy = 0.42, level = y;
        double gait = sprint ? 1.3 : 1;
        float facing = yaw;
        int t = 0;
        while (true) {
            boolean first = t == 0;
            if (Math.hypot(tx - x, tz - z) > KEEPS_FACING) facing = turned(facing, (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z)));
            double sin = -Math.sin(Math.toRadians(facing)), cos = Math.cos(Math.toRadians(facing));
            if (first && sprint) {
                vx += sin * 0.2;
                vz += cos * 0.2;
            }
            double push = t >= letGo ? 0 : (first ? speed : 0.02) * gait * 0.98;
            vx += sin * push;
            vz += cos * push;
            double wasX = x, wasZ = z, roof = vy > 0 ? roof(x, z, y + TALL, y + vy + TALL, solid) : Double.NaN;
            if (Double.isNaN(roof)) {
                y += vy;
            } else {
                y = roof - TALL;
                vy = 0;
            }
            x += vx;
            z += vz;
            t++;
            boolean down = vy < 0 && y <= level;
            if (down) {
                y = level;
                // Held up where it was as it came down, or it is past that level before it moves on over the block.
                if (!over(wasX, wasZ, tx, tz)) return new Flight(missed(fromX, fromZ, x, z, tx, tz), x, z, t);
            }
            if (touches(x, y, z, harm)) return new Flight(Answer.HARMED, x, z, t);
            if (touches(x, y, z, solid)) return new Flight(Answer.BLOCKED, x, z, t);
            vy = (vy - 0.08) * 0.98;
            double kept = first ? 0.546 : 0.91;
            vx *= kept;
            vz *= kept;
            if (down) break;
            if (t >= LONGEST) return new Flight(Answer.SHORT, x, z, t);
        }
        if (!over(x, z, tx, tz)) return new Flight(missed(fromX, fromZ, x, z, tx, tz), x, z, t);
        while (Math.hypot(vx, vz) > 0.003) {
            x += vx;
            z += vz;
            t++;
            if (touches(x, level, z, harm)) return new Flight(Answer.HARMED, x, z, t);
            if (touches(x, level, z, solid)) return new Flight(Answer.BLOCKED, x, z, t);
            vx *= 0.546;
            vz *= 0.546;
        }
        // At rest with its middle over the block, not hung on its edge.
        if (Math.abs(x - tx) > 0.5 || Math.abs(z - tz) > 0.5) return new Flight(missed(fromX, fromZ, x, z, tx, tz), x, z, t);
        return new Flight(Answer.LANDS, x, z, t);
    }

    /** Whether enough of a body here is over the block it came for to hold it up. */
    private static boolean over(double x, double z, double tx, double tz) {
        return Math.abs(x - tx) < 0.5 + HALF - SPARE && Math.abs(z - tz) < 0.5 + HALF - SPARE;
    }

    /** The underside a head going up from {@code top} to {@code to} meets, or NaN. */
    private static double roof(double x, double z, double top, double to, Cells solid) {
        for (int cy = floor(top - 1e-6) + 1; cy <= floor(to); cy++) {
            for (int cx = floor(x - HALF); cx <= floor(x + HALF); cx++) for (int cz = floor(z - HALF); cz <= floor(z + HALF); cz++) {
                if (solid.at(cx, cy, cz)) return cy;
            }
        }
        return Double.NaN;
    }

    private static Answer missed(double fromX, double fromZ, double x, double z, double tx, double tz) {
        return Math.hypot(x - fromX, z - fromZ) < Math.hypot(tx - fromX, tz - fromZ) ? Answer.SHORT : Answer.PAST;
    }

    /** As the walk turns a body: half of what is left to turn, 6 to 45 degrees a tick. */
    private static float turned(float from, float to) {
        float turn = (to - from) % 360;
        if (turn >= 180) turn -= 360;
        if (turn < -180) turn += 360;
        float step = Math.min(Math.abs(turn), Math.min(45f, Math.max(6f, Math.abs(turn) * 0.5f)));
        return from + Math.signum(turn) * step;
    }

    private static boolean touches(double x, double y, double z, Cells cells) {
        double side = HALF + SPARE;
        for (int cx = floor(x - side); cx <= floor(x + side); cx++) for (int cz = floor(z - side); cz <= floor(z + side); cz++) {
            for (int cy = floor(y + 1e-3); cy <= floor(y + TALL - 1e-3); cy++) if (cells.at(cx, cy, cz)) return true;
        }
        return false;
    }

    private static int floor(double v) { return (int) Math.floor(v); }
}
