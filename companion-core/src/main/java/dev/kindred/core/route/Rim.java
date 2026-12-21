package dev.kindred.core.route;

import java.util.ArrayDeque;
import java.util.HashSet;

/**
 * F-25c6q2: enclosed below its rim. A pit, quarry or unfinished stair the player dug, open to the sky, from which no walk
 * gets out: every stand a walk reaches from the feet (a step of one up, level, one down, or a drop of up to three onto a
 * stand) lies inside a box {@link #SPAN} wide, deep and high. It is not "underground", so the last resort's climb was never
 * asked for and the goal waited at the bottom (F-25c6q's fixture, 3 of 20). Geometry alone: from level ground the walk
 * leaves the box at once, so a walk refused there (to a target across water, behind a cliff) is not a pit and starts no
 * climb.
 *
 * Stateless: read afresh each time. The climb's own cuts keep it enclosed (a landing with its head room cut, the step not
 * yet taken: the stair is reached and leads nowhere) until the last stair meets the lip, when the walk spreads over the
 * open ground and leaves the box, and the climb ends by itself. A step up needs the two cells over the step clear and the
 * head room over the feet (F-25c6q2's second attempt read a step cut only at y + 1 as a way off and stopped the climb).
 *
 * At most 729 stands, and only when the goal's last resort is reached, never each tick. A quarry wider than the box reads as
 * open: out of scope. A drop with no stand within three reads as open too: a cliff edge, a way off.
 */
public final class Rim {
    private Rim() { }

    /** The widest walk, along x, y or z, that is still judged enclosed: 9, so 729 stands at most. */
    public static final int SPAN = 9;

    /** The deepest drop the walk takes onto a stand; deeper, it is a way off. */
    public static final int DROP = 3;

    /**
     * F-25c6q5: whether a walk from {@code feet} still leads out and up, the sky not asked (a gather's pit is roofed): the
     * walk-fill's moves, a drop deeper than {@link #DROP} no way at all (down is not out), and out once the walk spans more
     * than {@link #SPAN} across or climbs more than half of it over the feet. Nothing under the feet further than half the
     * span is followed. At most 729 stands; read only for a gather's next target.
     */
    public static boolean wayOut(Cell feet, Ground ground) {
        int half = SPAN / 2;
        var seen = new HashSet<Long>();
        var open = new ArrayDeque<Cell>();
        open.add(feet);
        seen.add(feet.asLong());
        int minX = feet.x(), maxX = feet.x(), minZ = feet.z(), maxZ = feet.z();
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!open.isEmpty()) {
            Cell at = open.poll();
            for (int[] side : sides) {
                int x = at.x() + side[0], y = at.y(), z = at.z() + side[1];
                Cell next = null;
                if (ground.stand(x, y, z)) {
                    next = new Cell(x, y, z);
                } else if (ground.stand(x, y + 1, z)) {
                    if (!ground.wall(at.x(), y + 2, at.z())) next = new Cell(x, y + 1, z);
                } else if (!ground.wall(x, y, z) && !ground.wall(x, y + 1, z)) {
                    for (int d = 1; d <= DROP && next == null; d++) {
                        if (ground.stand(x, y - d, z)) next = new Cell(x, y - d, z);
                        else if (ground.wall(x, y - d, z)) break;
                    }
                }
                if (next == null || next.y() < feet.y() - half || !seen.add(next.asLong())) continue;
                if (next.y() > feet.y() + half) return true;
                minX = Math.min(minX, next.x()); maxX = Math.max(maxX, next.x());
                minZ = Math.min(minZ, next.z()); maxZ = Math.max(maxZ, next.z());
                if (maxX - minX + 1 > SPAN || maxZ - minZ + 1 > SPAN) return true;
                open.add(next);
            }
        }
        return false;
    }

    /**
     * {@code ground} with {@code gone} read as air: a block a gather would break, judged before it is broken. Its fluid is
     * not known, so a cell it opens reads clear.
     */
    public static Ground without(Ground ground, Cell gone) {
        return new Ground() {
            private boolean isGone(int x, int y, int z) { return x == gone.x() && y == gone.y() && z == gone.z(); }
            @Override public boolean wall(int x, int y, int z) { return !isGone(x, y, z) && ground.wall(x, y, z); }
            @Override public boolean stand(int x, int y, int z) {
                if (!isGone(x, y - 1, z) && !isGone(x, y, z) && !isGone(x, y + 1, z)) return ground.stand(x, y, z);
                if (isGone(x, y - 1, z)) return false;
                boolean feetClear = isGone(x, y, z) || !ground.wall(x, y, z);
                boolean headClear = isGone(x, y + 1, z) || !ground.wall(x, y + 1, z);
                return ground.wall(x, y - 1, z) && feetClear && headClear;
            }
        };
    }

    /** Whether {@code cell} lies in the box the fill judges round {@code feet}: four each way, nine by nine by nine. */
    public static boolean inBox(Cell feet, Cell cell) {
        int half = SPAN / 2;
        return Math.abs(cell.x() - feet.x()) <= half && Math.abs(cell.y() - feet.y()) <= half && Math.abs(cell.z() - feet.z()) <= half;
    }

    /** The blocks the fill reads, at a cell. */
    public interface Ground {
        /** Solid there: nothing walks or stands in it. */
        boolean wall(int x, int y, int z);

        /** A stand with its feet there: a floor under it, feet and head clear. */
        boolean stand(int x, int y, int z);
    }

    /**
     * Whether the player at {@code feet} stands enclosed below its rim.
     *
     * @param skyLight the dimension has a sky (the Nether has none, and no surface to climb to)
     * @param skyOpen open sky over its head
     */
    public static boolean enclosedBelowRim(boolean skyLight, boolean skyOpen, Cell feet, Ground ground) {
        return judge(skyLight, skyOpen, feet, ground) == Verdict.ENCLOSED;
    }

    /** What the fill found, for the last resort's diagnostic line (F-25c6q5): enclosed, or why not. */
    public enum Verdict { ENCLOSED, NO_SKY, SPAN, DROP }

    /** As {@link #enclosedBelowRim}, with the reason it is not. */
    public static Verdict judge(boolean skyLight, boolean skyOpen, Cell feet, Ground ground) {
        if (!skyLight || !skyOpen) return Verdict.NO_SKY;
        var seen = new HashSet<Long>();
        var open = new ArrayDeque<Cell>();
        open.add(feet);
        seen.add(feet.asLong());
        int minX = feet.x(), maxX = feet.x(), minY = feet.y(), maxY = feet.y(), minZ = feet.z(), maxZ = feet.z();
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!open.isEmpty()) {
            Cell at = open.poll();
            for (int[] side : sides) {
                int x = at.x() + side[0], y = at.y(), z = at.z() + side[1];
                Cell next = null;
                if (ground.stand(x, y, z)) {
                    next = new Cell(x, y, z);
                } else if (ground.stand(x, y + 1, z)) {
                    // A step up: the two cells over the step clear (the stand's feet and head), and the head room over its own.
                    if (!ground.wall(at.x(), y + 2, at.z())) next = new Cell(x, y + 1, z);
                } else if (!ground.wall(x, y, z) && !ground.wall(x, y + 1, z)) {
                    // Off an edge: down onto the first stand within the drop, else a way off.
                    for (int d = 1; d <= DROP && next == null; d++) {
                        if (ground.stand(x, y - d, z)) next = new Cell(x, y - d, z);
                        else if (ground.wall(x, y - d, z)) break;
                    }
                    if (next == null) return Verdict.DROP;
                }
                if (next == null || !seen.add(next.asLong())) continue;
                minX = Math.min(minX, next.x()); maxX = Math.max(maxX, next.x());
                minY = Math.min(minY, next.y()); maxY = Math.max(maxY, next.y());
                minZ = Math.min(minZ, next.z()); maxZ = Math.max(maxZ, next.z());
                if (maxX - minX + 1 > SPAN || maxY - minY + 1 > SPAN || maxZ - minZ + 1 > SPAN) return Verdict.SPAN;
                open.add(next);
            }
        }
        return Verdict.ENCLOSED;
    }
}
