package dev.kindred.core.route;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * In plain terms: how a player gets up, down and along through rock on its own, as a person with a pickaxe does: a
 * staircase dug up one step at a time, a staircase dug down, a two-high tunnel, and the ways out from under sand,
 * gravel or water over its head. It never digs where water or lava would pour in, nor steps into a drop too deep.
 *
 * Technical: The campaign's own dig skills' decisions (F-35e, ported unchanged from {@code PortalRunCampaign}'s
 * {@code climb}, {@code digDown}, {@code descendOrTunnel}, {@code tunnel} and their helpers). Decision only: each call
 * looks at the world through {@link DigTerrain} and at the player through {@link Body}, and returns the one next step,
 * made by the body's own step makers, so the server adapter's steps are its recorded tasks and a simulator's are its
 * own. It keeps the state those skills keep between calls: the heading it digs along, the floor and turns of a tunnel,
 * the cells it has dug and tunnelled, and where it last stepped aside, waited for sand to settle or found water over it.
 * Not thread-safe: one player's decisions use it, on one thread.
 */
public final class Digger {
    /**
     * The player digging, as it stands now, and the steps it can take: answered by whoever holds the body. The facts
     * are the campaign's own tests, each answered as the campaign answers it (reach, tools, edit policy, inventory).
     */
    public interface Body<T> {
        DigTerrain world();
        /** The cell its feet are in. */
        Cell feet();
        /** The game tick now. */
        long now();
        boolean onGround();
        /** In deep water: under it, or afloat on it with water under its feet. */
        boolean swimming();
        /** A floor at the bottom of the world under it: not over the void. */
        boolean groundBelow();
        /** The cell set aside for now (a cell given up on, or cover held from digs). */
        boolean blocked(Cell cell);
        /** The cell set aside until {@code until} at least. */
        void setAside(Cell cell, long until);
        /** A block it could break right now from where it stands. */
        boolean breakableNow(Cell cell);
        /** Rock a player with no pickaxe at all can still punch through. */
        boolean handClearable(Cell cell);
        /**
         * Rock a player with no pickaxe could punch through once beside it: as {@link #handClearable}, less the reach and the
         * line of sight, which hold only from there (F-25c4dp).
         */
        default boolean handClearableLater(Cell cell) { return handClearable(cell); }
        /** A block with nothing to collide with that a walk will not go through (a cobweb), cleared by hand. */
        boolean snareClearable(Cell cell);
        /** A block it may open from where it stands to show the lava under it: in reach, allowed, and one its tools break. */
        boolean opensOverLava(Cell cell);
        /** A block its tools can harvest. */
        boolean harvestable(Cell cell);
        /** Over the void, a cell of the island's edge, which is never dug. */
        boolean islandEdge(Cell cell);
        /** Near a place where mobs killed or cornered it, at or below this level. */
        boolean dangerBelow(Cell cell);
        /** The slot of a block to make a way with, or -1 for none; nine and over is off the hotbar. */
        int wayBlockSlot();
        /**
         * The slot of a block to pillar up on in a climb by hand, or -1 (F-25c4hg): with no pickaxe held, and only while it keeps
         * enough of them for a bridge, a wall and its next pickaxe. None by default.
         */
        default int handPillarSlot() { return -1; }
        /** No pillar at {@code feet} in a climb by hand, for {@code over}, the block it would have to dig next and may not: for its line. */
        default void handPillarHeld(Cell feet, Cell over, String label) { }

        /** A walk to within {@code range} of {@code to}; {@code partial}, as far as the way goes. */
        T go(Cell to, double range, boolean partial, String label);
        /** The block at {@code cell} broken, its drop left where it falls. */
        T clear(Cell cell, String label);
        /** The block at {@code cell} broken from where it stands, over the lava under it. */
        T openOverLava(Cell cell, String label);
        /** A moment's wait while what falls comes to rest. */
        T settle(String label);
        /** A block from {@code slot} put under its feet at {@code feet} at the top of a jump. */
        T pillar(Cell feet, int slot, String label);
        /**
         * {@link #blocked} for a refusal, and not only for having been climbed from (F-25c6k23): asked of a step up and of a wall to
         * walk to, neither of which steps back down.
         */
        default boolean refused(Cell cell) { return blocked(cell); }
        /** How many ticks ago {@code cell} was climbed from, when it is set aside for that alone; -1 otherwise (F-25c6k23, for the log). */
        default long leftBehindAgo(Cell cell) { return -1; }
        /** The block in {@code slot} brought onto the hotbar. */
        T swap(int slot, String label);
        /** A portal's own cell, at the feet or the head: no wall of a climb's (F-25c6k22). None by default. */
        default boolean portal(Cell cell) { return false; }
        /** Out of the portal it stands in, to climb from beside it; nothing by default (F-25c6k22). */
        default Optional<T> outOfPortal(String label) { return Optional.empty(); }
        /** One of its own blocks put into {@code cell}, or nothing when it cannot place one there. */
        Optional<T> fill(Cell cell, String label);
        /** A line for its log of what the dig found and why it stopped; nothing by default. */
        default void event(String line) {}
        /** A diagnostic line for the console only, never the strategist's events; nothing by default (F-22c130). */
        default void diagnostic(String line) {}
        /** Whether a climb with no step to give is to say why, by {@link #diagnostic} (F-25c4ib); not by default. */
        default boolean saysWhyNoClimb() { return false; }
        /** What it has to dig with, for that line. */
        default String climbsWith() { return ""; }
    }

    /** Branch mining: legs this long, side steps this wide (two solid blocks between legs, each wall seen). */
    public static final int BRANCH_LEG = 20, BRANCH_STEP = 3;
    /**
     * Branch mining for lava: the legs run long and far apart, as lakes are wide: dense legs find a small vein, not a
     * lake, and in the world saves of the live pair on a4df9b4 these found lava within 800 blocks mined five times as
     * often as the diamond legs at Y=-55 (F-25c4ac).
     */
    public static final int LAVA_BRANCH_LEG = 48, LAVA_BRANCH_STEP = 16;
    /** How far along under water over its head a climb goes, with no dry ground over it, before handing back (F-35g). */
    public static final int UNDER_WATER_REACH = BRANCH_LEG;
    /** Steps under the water with no farther along before the climb hands back, short of the reach (F-35n). */
    public static final int UNDER_WATER_STALLS = UNDER_WATER_REACH;
    /** How far from where it gave up under the water it must move before that place is tried again (F-35n). */
    public static final int MOVED_OFF = 8;

    /** The deepest drop a step down lands after: the navigator's safe drop. */
    private static final int MAX_SAFE_DROP = Navigator.MAX_SAFE_DROP;

    private Side heading = Side.NORTH;
    /**
     * The way {@link #toward} tunnels along its own level while its staircase is refused, and the lava it is for: kept from
     * one call to the next, turns and all, until a staircase step opens or the lava changes (F-25c4dj1).
     */
    private Side alongLevel;
    private Cell alongLevelFor;
    private int tunnelFloor = Integer.MIN_VALUE, tunnelTurns = 4;
    /** Whether a tunnel bridges any drop ahead with a block of its own, as one toward lava at its level does (F-25c4ak). */
    private boolean bridgeDrops;
    /** Whether the tunnel being dug may be dug by hand, with no pickaxe held (F-25c4bu). */
    private boolean tunnelByHand;
    /** Whether the step down being dug may be dug by hand, with no pickaxe held: out from under the water (F-25c4cq). */
    private boolean digDownByHand;
    /** Where the climb last stepped aside from and to, and when (F-25c4cq). */
    private Cell asideFrom, asideTo;
    private long asideTick;
    /**
     * Where the climb last walked "to the wall" from and to, and when; and the last wall it walked to and found no step up
     * from, and when (F-25c6j2).
     */
    private Cell wallFrom, wallTo;
    private long wallTick;
    /** The walls it found no step up at and when, each no way up for a while: all of them, or three were gone round for good (F-25c6k23). */
    private final java.util.Map<Cell, Long> deadWalls = new java.util.LinkedHashMap<>();

    /** When a step or a wall was last taken though climbed from before: said once a spell of them (F-25c6k23). */
    private long againTick = Long.MIN_VALUE / 2;
    private static final long AGAIN_SPELL = 600;

    /** Says that the climb takes {@code to}, set aside only for having been climbed from: what it refused before F-25c6k23. Log only. */
    private <T> void sayAgain(Body<T> body, Cell to, String what, long now) {
        long ago = body.leftBehindAgo(to);
        if (ago < 0) return;
        if (now - againTick > AGAIN_SPELL) {
            body.diagnostic("climb: " + what + to.x() + ", " + to.y() + ", " + to.z() + ", left behind " + ago + " ticks ago (F-25c6k23)");
        }
        againTick = now;
    }

    private boolean deadWall(Cell wall, long now) {
        Long at = deadWalls.get(wall);
        return at != null && now - at < 1200;
    }
    /** How the label of a climb's walk to its nearest wall ends. */
    public static final String TO_THE_WALL = ": to the wall";

    /** When its line for a walk back to the wall refused was last said: at most once a second (F-25c6j2). */
    private long wallRefusedSaid = Long.MIN_VALUE / 2;
    /** Where a climb last found water over its ceiling every way up, when, and the way it tunnels out (F-25c4ah). */
    private Cell underWaterAt;
    private long underWaterTick;
    private Side underWaterHeading;
    /** Where its way along under the water began, and where and when it last found the water too wide (F-35g). */
    private Cell underWaterFrom, underWaterGaveUpAt;
    private long underWaterGaveUpTick = Long.MIN_VALUE / 2;
    /**
     * The farthest it has got along under the water from {@link #underWaterFrom}, and its steps since it last got farther:
     * boxed in under it, it turns at each wall and never gets farther (F-35n).
     */
    private int underWaterFarthest, underWaterStalls;
    /** Where it stood at its last step under the water: a stall is a step to another cell, not a block dug where it stands. */
    private Cell underWaterLast;
    /** Whether the last staircase step down it chose was the step itself, not a block cleared for it. */
    private boolean steppedDown;
    /**
     * The steps a level lower this way out from under the water has dug on purpose or gone down by (F-25c4gv): no pit of its own for
     * the same way's tunnel to fill. Said once a spell.
     */
    private final Set<Long> lowerSteps = new HashSet<>();
    private long lowerSaidAt = Long.MIN_VALUE / 2;
    private Cell settleAt;
    private long settleSince;
    /** Cells it cleared on its way; a pit of its own is filled, not turned from. */
    private final Set<Long> dug = new HashSet<>();
    /**
     * F-22c130: the cells whose drop refusal has been said, once a cell at each site and at most {@link #DROP_REFUSED_LINES}
     * lines a site. A set of its own for each site, so a refusal at the face ahead is said even at a cell the tunnel's
     * refusal has already named: the face ahead's line is the change's whole marker.
     */
    private final Set<Long> dropRefusedSaid = new HashSet<>(), faceRefusedSaid = new HashSet<>();
    private static final int DROP_REFUSED_LINES = 64;
    /** Cells its tunnels advanced into. */
    private final Set<Long> tunnelled = new HashSet<>();
    /** Pillars beside the water refused where it stood, and until when they count (F-25c4bf). */
    private final Map<Long, Integer> pillarMisses = new HashMap<>();
    private final Map<Long, Long> pillarMissesUntil = new HashMap<>();
    private int branchRun;
    private boolean branchSide, branchStepping;
    /** When it last went on with a branch mine; one not gone on with for {@link #BRANCH_BEGINS_AFTER} ticks begins afresh. */
    private long lastBranchTick = -1;
    private static final long BRANCH_BEGINS_AFTER = 600;
    /** Its record of ground stood in, asked for when a branch mine begins, and where one was last laid elsewhere (F-25c4dq). */
    private java.util.function.Supplier<java.util.function.Predicate<Cell>> seenGround;
    private Cell branchLaid;

    // ------------------------------------------------------------------ state the campaign shares

    /** The heading it digs along. */
    public Side heading() { return heading; }

    public void heading(Side side) { heading = side; }

    /** The lowest level a tunnel steps down to; {@link Integer#MIN_VALUE} for none. */
    public int tunnelFloor() { return tunnelFloor; }

    public void tunnelFloor(int floor) { tunnelFloor = floor; }

    /** How many headings a tunnel tries before it gives up: four, or one for a straight one. */
    public int tunnelTurns() { return tunnelTurns; }

    public void tunnelTurns(int turns) { tunnelTurns = turns; }

    public void bridgeDrops(boolean bridge) { bridgeDrops = bridge; }

    /** Where a climb last found water over its ceiling every way up, or null; and when. */
    public Cell underWaterAt() { return underWaterAt; }

    public long underWaterTick() { return underWaterTick; }

    /** Where its climb last gave up getting out from under the water (F-35n), or null. */
    public Cell underWaterGaveUpAt() { return underWaterGaveUpAt; }

    /** A cell it cleared: counted as dug. */
    public void dug(Cell cell) {
        if (dug.size() > 20_000) dug.clear();
        dug.add(cell.asLong());
    }

    /** A cell its tunnel advanced into. */
    public void tunnelled(Cell cell) {
        if (tunnelled.size() > 20_000) tunnelled.clear();
        tunnelled.add(cell.asLong());
    }

    /** The cells it cleared, read-only: for a replay's copy of the goal's memory (F-27a). */
    public Set<Long> dugCells() { return java.util.Collections.unmodifiableSet(dug); }

    /** The cells its tunnels advanced into, read-only (F-27a). */
    public Set<Long> tunnelledCells() { return java.util.Collections.unmodifiableSet(tunnelled); }

    /**
     * The cells its tunnels advanced into, forgotten: a dead end paced once more is fine after a move elsewhere. So too the way
     * {@link #toward} was tunnelling along its level: a new dig sets out afresh (F-25c4dj1).
     */
    public void forgetTunnelled() {
        tunnelled.clear();
        alongLevel = null;
        alongLevelFor = null;
    }

    /**
     * A branch mine's leg a block on: after a leg of {@link #BRANCH_LEG} blocks, a quarter turn to step {@link #BRANCH_STEP}
     * to one side, and another to run the next leg back the other way, alternating sides so the legs zigzag across fresh
     * stone. For lava the legs are {@link #LAVA_BRANCH_LEG} long and {@link #LAVA_BRANCH_STEP} apart.
     */
    public void branchAdvanced(boolean lava) {
        if (++branchRun < (branchStepping ? (lava ? LAVA_BRANCH_STEP : BRANCH_STEP) : (lava ? LAVA_BRANCH_LEG : BRANCH_LEG))) return;
        branchRun = 0;
        heading = branchSide ? heading.counterclockwise() : heading.clockwise();
        if (branchStepping) branchSide = !branchSide;
        branchStepping = !branchStepping;
    }

    /** A pillar beside the water refused with its feet at {@code feet} at {@code tick} (F-25c4bf). */
    public void pillarMissed(Cell feet, long tick) {
        long cell = feet.asLong();
        if (pillarMissesUntil.getOrDefault(cell, Long.MIN_VALUE) < tick) pillarMisses.remove(cell);
        pillarMisses.merge(cell, 1, Integer::sum);
        pillarMissesUntil.put(cell, tick + 1200);
    }

    // ------------------------------------------------------------------ the cell facts it reads

    /** No collision box and no lava: a body moves into it. */
    public static boolean passable(DigTerrain world, Cell pos) {
        return world.empty(pos.x(), pos.y(), pos.z()) && fluid(world, pos) != Terrain.Fluid.LAVA;
    }

    private static Terrain.Fluid fluid(DigTerrain world, Cell pos) {
        return world.fluid(pos.x(), pos.y(), pos.z());
    }

    private static boolean falls(DigTerrain world, Cell pos) {
        return world.falls(pos.x(), pos.y(), pos.z());
    }

    /** Falling blocks in flight in the cell's column, from it to {@code above} cells over it. */
    private static boolean fallingOver(DigTerrain world, Cell cell, int above, int wide) {
        return world.falling(cell.x() - wide, cell.y(), cell.z() - wide, cell.x() + 1 + wide, cell.y() + 1 + above, cell.z() + 1 + wide);
    }

    /** The game's short form of a position: "x, y, z". */
    public static String at(Cell cell) {
        return cell.x() + ", " + cell.y() + ", " + cell.z();
    }

    /** Lava directly under {@code pos}, and no other liquid round it or in it: opened, nothing pours in (F-25c4ac). */
    private static boolean onlyLavaBelow(DigTerrain world, Cell pos) {
        if (fluid(world, pos.down()) != Terrain.Fluid.LAVA || fluid(world, pos) != Terrain.Fluid.NONE) return false;
        for (Side direction : Side.ARRAY) {
            if (direction != Side.DOWN && fluid(world, pos.offset(direction)) != Terrain.Fluid.NONE) return false;
        }
        return true;
    }

    /**
     * Lava on any side, or water above or beside, which would pour into the opening; or a liquid held up by sand or
     * gravel resting on it, which comes down after the column once the block under it is dug (F-25c4bg).
     */
    /**
     * Water above or beside the block and nothing worse: no lava on any side or in it, and no sand or gravel holding a
     * liquid up over it (F-25c4dz). What the climb for water may dig into, as its step's own cell; {@link #liquidNear} is
     * unchanged and refuses it for every other climb.
     */
    static boolean waterOnly(DigTerrain world, Cell pos) {
        if (fluid(world, pos) == Terrain.Fluid.LAVA) return false;
        for (Side direction : Side.ARRAY) if (fluid(world, pos.offset(direction)) == Terrain.Fluid.LAVA) return false;
        return !liquidOverColumn(world, pos);
    }

    /** The label's end for a step cell dug into the water over it, on the climb for water (F-25c4dz). */
    public static final String INTO_THE_WATER = " into the water over it";

    /**
     * Whether this climb is the water fetch's, its guards met (F-25c4dz): set by the caller around the one climb it asks
     * for, never left on. The climb for water does not turn away; it does not seek.
     */
    private boolean wantsWaterOver;

    /** Sets {@link #wantsWaterOver} for the climbs asked until it is set again (F-25c4dz). */
    public void wantsWaterOver(boolean wants) {
        this.wantsWaterOver = wants;
    }

    public static boolean liquidNear(DigTerrain world, Cell pos) {
        for (Side direction : Side.ARRAY) {
            var fluid = fluid(world, pos.offset(direction));
            if (fluid == Terrain.Fluid.LAVA || direction != Side.DOWN && fluid == Terrain.Fluid.WATER) return true;
        }
        return fluid(world, pos) == Terrain.Fluid.LAVA || liquidOverColumn(world, pos);
    }

    /**
     * Sand or gravel resting on the block, up to 16 high, with a liquid over the column or beside any of it: a lake's bed.
     * In E-40's iteration 4 (`e40a4-c237a6e`) climbs dug out the block under such a column, the sand came down and the
     * lake after it: Sol on 101 and 404, Kindred on 202, 404 and 606, 59 stuck spells in the water (F-25c4bg).
     */
    private static boolean liquidOverColumn(DigTerrain world, Cell pos) {
        Cell above = pos.up();
        for (int i = 0; i < 16 && falls(world, above); i++, above = above.up()) {
            for (Side direction : Side.ARRAY) {
                if (direction != Side.DOWN && fluid(world, above.offset(direction)) != Terrain.Fluid.NONE) return true;
            }
        }
        return false;
    }

    /**
     * Along under the water by hand, one way, till the ground over its head is dry; or a level lower. Empty where the climb ends there, the water too
     * wide; null where neither can be had, and the climb goes on to its next step.
     */
    private <T> Optional<T> alongUnderTheWater(Body<T> body, Cell feet, String label, long now) {
        // So far along under the water from where it began with still no dry ground over its head, or about where it
        // last found that so: the water is too wide to get out from under this way, and the climb ends there, handed
        // back to what the goal does next. On 606 in E-40's iteration 18 (`e40a18`) Kindred, in its tunnel under the
        // open sea, went to and fro under it through 12 stuck spells (F-35g).
        if (underWaterFrom == null || now - underWaterTick > 600) {
            underWaterFrom = feet;
            underWaterFarthest = 0;
            underWaterStalls = 0;
            underWaterLast = feet;
            lowerSteps.clear();
        }
        // Where it last gave up, not again soon, nor while it has not moved off (F-35n): with only the time, it came back
        // into the same box under the water once the wait was out, the way it had left it.
        boolean gaveUp = underWaterGaveUpAt != null && underWaterGaveUpAt.squaredDistance(feet) <= 24 * 24
                && (now - underWaterGaveUpTick < 2400 || underWaterGaveUpAt.squaredDistance(feet) <= MOVED_OFF * MOVED_OFF);
        int along = Math.max(Math.abs(feet.x() - underWaterFrom.x()), Math.abs(feet.z() - underWaterFrom.z()));
        if (along > underWaterFarthest) {
            underWaterFarthest = along;
            underWaterStalls = 0;
        } else if (!feet.equals(underWaterLast)) {
            // A step to another cell that got it no farther; blocks dug where it stands are not (by hand, a block takes
            // many: a climb out by hand from under a lake was handed back before it had moved at all, CI on #269).
            underWaterStalls++;
        }
        underWaterLast = feet;
        // Or {@value #UNDER_WATER_STALLS} steps under it with no farther along than before, short of the reach: boxed in
        // under it, it turned at each wall and never got far from where it began. On 505 in E-40's iteration 21
        // (`e40a21-2354e67`) Kindred, at Y -51 under an aquifer, went round within seven blocks for whole stuck spells, some
        // 520 to 570 of the climb's lines a spell, the reach never met (F-35n). A way under it that keeps getting farther,
        // however it winds, goes on to the reach as before.
        boolean boxed = underWaterStalls >= UNDER_WATER_STALLS;
        if (gaveUp || along >= UNDER_WATER_REACH || boxed) {
            if (!gaveUp) {
                underWaterGaveUpAt = feet;
                underWaterGaveUpTick = now;
                body.event("the water over its tunnel at " + feet.x() + ", " + feet.y() + ", " + feet.z() + " too wide to get out from under: "
                        + along + " blocks along under it" + (along < UNDER_WATER_REACH ? ", no farther in " + underWaterStalls + " steps" : "")
                        + " with no dry ground over its head; the climb handed back");
            }
            underWaterAt = feet;
            underWaterTick = now;
            return Optional.empty();
        }
        underWaterAt = feet;
        underWaterTick = now;
        if (underWaterHeading == null) underWaterHeading = heading;
        heading = underWaterHeading;
        // Along its own level, never a step down: stepped back down into the part below that it had climbed out of, it
        // climbed up again at the next step, and back down. And with no pickaxe, dug by hand, as the climb is: dug only
        // with a tool, the way on was nothing it could dig. In E-40's iteration 9 (`e40a9-dd9b037`) on 8675309 Kindred,
        // its pickaxe broken under a lake, stepped up and back down for 10 stuck spells (F-25c4bu).
        int floor = tunnelFloor;
        tunnelFloor = feet.y();
        tunnelByHand = true;
        Optional<T> out;
        try {
            out = tunnel(body, label + ": out from under the water");
        } finally {
            tunnelByHand = false;
            tunnelFloor = floor;
        }
        underWaterHeading = heading;
        if (out.isPresent()) return out;
        // Every way along its own level refused, the lake's water over the next cell or sand with the water on it: a
        // step down along its heading, by hand if it must, under a block more of cover, and along from there. The cell
        // it leaves is set aside, so that it is not stepped back up into at once. On 707 in E-40's iteration 15
        // (`e40a15-dbf4e5c`) Echo, its pickaxe worn out, climbed by hand to the bed of a frozen lake and went "step
        // aside" and "to the wall" between two cells under it through 10 stuck spells, 10,564 times (F-25c4cq).
        digDownByHand = true;
        Optional<T> lower;
        String lowerLabel = label + ": out from under the water, a level lower";
        try {
            lower = digDown(body, feet.y() - 1, lowerLabel);
        } finally {
            digDownByHand = false;
        }
        underWaterHeading = heading;
        if (lower.isPresent()) {
            // Dug, the step is the next to take: its tunnel, asked first, filled it as a pit of its own, and it was dug again, 260 times in
            // some 7,400 ticks (606 Kindred in e40c15, F-25c4gv). Kept while the step is given too: asked again before it had set off, the
            // tunnel filled it once more. One it can't take after all is let be, and the staircase turns.
            lowerSteps.add(feet.offset(heading).down().asLong());
            if (steppedDown) body.setAside(feet, now + 2400);
            return lower;
        }
        return null;
    }

    /** Water, and no lava, beside any of the sand or gravel resting on the block: under a lake's edge (F-25c4gp). */
    private static boolean waterBesideColumn(DigTerrain world, Cell pos) {
        boolean water = false;
        Cell above = pos.up();
        for (int i = 0; i < 16 && falls(world, above); i++, above = above.up()) {
            for (Side side : Side.HORIZONTAL) {
                var fluid = fluid(world, above.offset(side));
                if (fluid == Terrain.Fluid.LAVA) return false;
                water |= fluid == Terrain.Fluid.WATER;
            }
        }
        return water;
    }

    /** When it last went on along under a lake's edge, for its line said once a spell (F-25c4gp). */
    private long edgeSaidAt = Long.MIN_VALUE / 2;

    private void sayEdge(Body<?> body, Cell feet, long now) {
        if (now - edgeSaidAt > 600) body.diagnostic("climb: under the lake's edge at " + at(feet) + ", water beside the gravel over it and none on top: on along under it (F-25c4gp)");
        edgeSaidAt = now;
    }

    /** The first cell over it that is not sand or gravel resting on it: itself over a column, else the cell over it. */
    private static Cell columnTop(DigTerrain world, Cell pos) {
        Cell above = pos.up();
        for (int i = 0; i < 16 && falls(world, above); i++) above = above.up();
        return above;
    }

    // ------------------------------------------------------------------ down

    /** F-25c4do: why the last dig down or tunnel gave nothing, way by way; a diagnostic, read by the "waiting" line. */
    private String lastEmpty = "";

    public String lastEmpty() { return lastEmpty; }

    public void forgetLastEmpty() { lastEmpty = ""; }

    /**
     * Toward {@code target} height for {@code what}: over the void nothing; above {@code top} (or within three of the
     * target), a staircase down, or with water or lava under every way down, a tunnel on until the ground below is solid;
     * at the richest depth with no ore or cave in view, a branch mine, legs zigzagging through fresh stone.
     */
    public <T> Optional<T> descendOrTunnel(Body<T> body, int top, int target, String what) {
        // Over the void there is nothing below to reach: digging would only spend the island.
        if (!body.groundBelow()) { lastEmpty = "over the void"; return Optional.empty(); }
        int y = body.feet().y();
        // Looking for lava, a cell with lava under it is opened to see it (F-25c4ac).
        boolean lava = what.equals("lava");
        // Water or lava under every way down (an aquifer, a lava lake): tunnel on until the ground below is solid.
        if (y > Math.min(top, target + 3)) {
            return digDown(body, target, "Dig down toward " + what).or(() -> tunnel(body, "Tunnel past liquid toward " + what, lava));
        }
        // At the richest depth with no ore or cave in view: branch mine, legs zigzagging through fresh stone.
        branchBegins(body);
        return tunnel(body, "Branch mine for " + what, lava);
    }

    /**
     * A branch mine begun lays its legs where it has stood least (F-25c4dq). Where the first four legs of its heading would
     * run through {@value #BRANCH_SEEN_TURN} or more eight-block cells it has stood in (the cells its watchdog counts as new
     * ground once), it takes, of the four headings for its first leg and the two sides its steps between legs may go, the
     * one through the fewest; ties go to the heading and side it has. Below that, and where all round it is new ground, it
     * mines as before. Leg length, step and alternation are as they were.
     *
     * In main's holepit scene (`diag-holepit-079bdc2-8675309-kindred-111140`), a mine begun near where it had walked laid its
     * legs back across that ground: leg after leg swept through ground it had stood in, every step fresh rock and no iron
     * found, its watchdog's clock never set back. In E-40 iteration 29, 8 of 112 stuck spells were such a working mine.
     */
    private <T> void branchBegins(Body<T> body) {
        long now = body.now();
        boolean begins = lastBranchTick < 0 || now - lastBranchTick > BRANCH_BEGINS_AFTER;
        lastBranchTick = now;
        if (!begins || seenGround == null) return;
        var seen = seenGround.get();
        if (seen == null) return;
        Cell feet = body.feet();
        // Only where its heading runs back into ground it has stood in: the cell it stands in, and one beside it as the grid
        // falls, are no reason to turn, so where all round it is new it mines as before.
        int here = seenAhead(feet, heading, branchSide, seen);
        if (here < BRANCH_SEEN_TURN) return;
        Side bestLeg = heading;
        boolean bestSide = branchSide;
        int best = here;
        for (Side leg : Side.HORIZONTAL) {
            for (boolean side : new boolean[] {false, true}) {
                if (leg == heading && side == branchSide) continue;
                int score = seenAhead(feet, leg, side, seen);
                if (score < best) {
                    best = score;
                    bestLeg = leg;
                    bestSide = side;
                }
            }
        }
        if (bestLeg == heading && bestSide == branchSide) return;
        heading = bestLeg;
        branchSide = bestSide;
        branchRun = 0;
        branchStepping = false;
        branchLaid = feet;
    }

    /** Eight-block cells its heading must run into, stood in, before a branch mine begun turns its legs (F-25c4dq). */
    private static final int BRANCH_SEEN_TURN = 3;

    /** Eight-block cells stood in that the first four legs from {@code feet} along {@code leg} would cover (F-25c4dq). */
    private static int seenAhead(Cell feet, Side leg, boolean side, java.util.function.Predicate<Cell> seen) {
        Side step = side ? leg.counterclockwise() : leg.clockwise();
        var cells = new HashSet<Long>();
        int stoodIn = 0;
        for (int along = 0; along <= BRANCH_LEG; along++) {
            for (int over = 0; over <= 3 * BRANCH_STEP; over++) {
                Cell at = feet.add(leg.dx * along + step.dx * over, 0, leg.dz * along + step.dz * over);
                long key = (((long) (at.x() >> 3)) << 32) ^ ((at.z() >> 3) & 0xffffffffL);
                if (cells.add(key) && seen.test(at)) stoodIn++;
            }
        }
        return stoodIn;
    }

    /**
     * The player's own record of the eight-block cells it has stood in, as an observation: asked for once, when a branch mine
     * begins (F-25c4dq). Null for none.
     */
    public void branchSeen(java.util.function.Supplier<java.util.function.Predicate<Cell>> seen) {
        seenGround = seen;
    }

    /** Where a branch mine was last begun with its legs laid elsewhere than its heading, once; then null (F-25c4dq). */
    public Cell takeBranchLaid() {
        Cell laid = branchLaid;
        branchLaid = null;
        return laid;
    }

    /** What the last staircase down could not break, its heading's way first: what it was refused for on that side (F-25c6k24f). */
    private final List<Cell> unbroken = new ArrayList<>();

    /** The cells {@link #digDown} could not break when it was last asked, one a side at most, in the order it turned. */
    public List<Cell> unbroken() { return List.copyOf(unbroken); }

    /**
     * Staircase one step down along the heading: clear head, feet and step-down cells ahead, then step.
     * Every break is still a separate recorded action with the lava and support checks.
     */
    public <T> Optional<T> digDown(Body<T> body, int targetY, String label) {
        return digDown(body, targetY, label, p -> true);
    }

    /** As {@link #digDown(Body, int, String)}, digging only cells {@code allowed} lets it. */
    public <T> Optional<T> digDown(Body<T> body, int targetY, String label, Predicate<Cell> allowed) {
        steppedDown = false;
        unbroken.clear();
        Cell feet = body.feet();
        if (feet.y() <= targetY) return tunnel(body, label);
        var world = body.world();
        StringBuilder why = new StringBuilder("dig down:"); // F-25c4do: each way's refusal, for the "waiting" line.
        for (int turn = 0; turn < 4; turn++) {
            Cell ahead = feet.offset(heading);
            Cell step = ahead.down();
            String no = null;
            List<Cell> clear = List.of(ahead.up(), ahead, step);
            // Water or lava under the step: that way down ends in it, so turn before digging anything there. Nor is a
            // step dug that opens onto a drop deeper than the navigator allows, a cave's ceiling: that leaves only a
            // pit (live run 52 dug one on every side and stood stranded between them).
            // Over the void, the island's last layer stays under every step: nothing below it would catch a fall.
            boolean refused = fluid(world, step.down()) != Terrain.Fluid.NONE || !landingWithin(world, step, feet)
                    || !body.groundBelow() && passable(world, step.down())
                    // Nor down toward a place where mobs killed or cornered it: the staircase turns, or the tunnel
                    // fallback carries it off sideways to dig down elsewhere (live runs 52 and 56 dug back down into
                    // the cave under spawn they had died in).
                    || body.dangerBelow(step) || !allowed.test(step.down());
            if (refused) no = fluid(world, step.down()) != Terrain.Fluid.NONE ? "liquid under the step" : !landingWithin(world, step, feet) ? "a drop past the step"
                    : !body.groundBelow() && passable(world, step.down()) ? "the void" : body.dangerBelow(step) ? "danger below" : "below not allowed";
            // Nor a step it would not then take, its landing set aside or by liquid, checked as below once the step is
            // open: dug anyway, the step stood open over a drop, its tunnel filled it as a pit, and the staircase dug it
            // out again. On 505 in E-40's iteration 12 (`e40a12-66a7c0a`) Kindred did so hundreds of times, then waited
            // "for a feasible step" through 29 stuck spells (F-25c4ch).
            if (!refused) {
                Cell landing = step;
                while (passable(world, landing.down()) && landing.y() > feet.y() - MAX_SAFE_DROP) landing = landing.down();
                if (liquidNear(world, landing) || body.blocked(landing)) { refused = true; no = liquidNear(world, landing) ? "liquid by the landing" : "landing set aside"; }
            }
            Cell besideLava = null; // An open cell of this step with lava beside it: told, no rule reads it (F-25c6n43).
            for (Cell cell : clear) {
                if (!allowed.test(cell)) { refused = true; if (no == null) no = "cell not allowed"; }
                if (refused) break;
                if (passable(world, cell)) {
                    if (besideLava == null && lavaBeside(world, cell)) besideLava = cell;
                    continue;
                }
                if (body.blocked(cell) || liquidNear(world, cell) || body.islandEdge(cell)) {
                    refused = true;
                    no = (body.blocked(cell) ? "set aside " : liquidNear(world, cell) ? "liquid by " : "island edge ") + at(cell);
                    break;
                }
                if (body.breakableNow(cell)) {
                    tellOpenByLava(body, besideLava);
                    return Optional.of(body.clear(cell, label + ": clear " + at(cell)));
                }
                // A night shelter is dug by hand when there is no pickaxe: slow in rock, but better than waiting in the
                // open (live run 59 died four times at night on the surface just after respawning with nothing).
                if ((label.startsWith("Dig in for the night") || digDownByHand) && body.handClearable(cell)) {
                    tellOpenByLava(body, besideLava);
                    return Optional.of(body.clear(cell, label + ": clear " + at(cell) + " by hand"));
                }
                refused = true;
                no = "cannot break " + at(cell);
                unbroken.add(cell);
                break;
            }
            if (!refused) {
                // Never step into a drop deeper than the navigator allows; turn away from a pit instead.
                Cell landing = step;
                while (passable(world, landing.down()) && landing.y() > feet.y() - MAX_SAFE_DROP) landing = landing.down();
                if (!passable(world, landing.down()) && !liquidNear(world, landing) && !body.blocked(landing)) {
                    steppedDown = true;
                    tellOpenByLava(body, besideLava);
                    return Optional.of(body.go(landing, 0.4, false, label + ": step down"));
                }
                no = "landing unsafe";
            }
            why.append(' ').append(heading).append(' ').append(no).append(';');
            heading = heading.clockwise();
        }
        lastEmpty = why.toString();
        return Optional.empty();
    }

    private static boolean lavaBeside(DigTerrain world, Cell cell) {
        for (Side side : Side.ARRAY) if (fluid(world, cell.offset(side)) == Terrain.Fluid.LAVA) return true;
        return false;
    }

    /** The open cells by lava its stairs down went past, each said once (F-25c6n43). */
    private final Set<Long> openByLavaSaid = new HashSet<>();

    /** Log only (F-25c6n43): a stair looks for lava beside each block it digs, and not beside a cell that is open already. In forty full games no lava came in by one. */
    private <T> void tellOpenByLava(Body<T> body, Cell cell) {
        if (cell != null && openByLavaSaid.size() < DROP_REFUSED_LINES && openByLavaSaid.add(cell.asLong()))
            body.diagnostic("F-25c6n43 stair down past an open cell with lava beside it at " + cell.x() + ", " + cell.y() + ", " + cell.z() + " heading " + heading);
    }

    /**
     * Solid ground under {@code step}, or under the open cells below it, no deeper than the navigator will drop. Public for
     * the gather's own check of a block below its feet (F-35l), which uses it only to refuse a block, never to choose one.
     */
    public static boolean landingWithin(DigTerrain world, Cell step, Cell feet) {
        Cell landing = step;
        while (passable(world, landing.down()) && landing.y() > feet.y() - MAX_SAFE_DROP) landing = landing.down();
        return !passable(world, landing.down());
    }

    // ------------------------------------------------------------------ along

    /** A tunnel along {@code heading}, as {@link #tunnel(Body, String)} digs along its own. */
    public <T> Optional<T> tunnelAlong(Body<T> body, Side along, String label) {
        heading = along;
        return tunnel(body, label);
    }

    /**
     * Down and away by hand, its climb over under blocks it may not dig (F-25c4ip): its staircase down toward {@code targetY},
     * {@code ways}' first way asked first, and where no step down is to be had, along, each of {@code ways} in turn, its own
     * blocks over a drop. Every refusal of {@link #digDown(Body, int, String)} and {@link #tunnel(Body, String)} stands: no
     * cell by lava or water, no drop opened under a step, no step into what falls. It digs beside it, never the block it stands on.
     */
    public <T> Optional<T> downByHand(Body<T> body, int targetY, List<Side> ways, String label) {
        heading = ways.get(0);
        digDownByHand = true;
        try {
            Optional<T> down = body.feet().y() > targetY ? digDown(body, targetY, label) : Optional.empty();
            if (down.isPresent()) return down;
        } finally {
            digDownByHand = false;
        }
        boolean bridged = bridgeDrops;
        tunnelByHand = true;
        bridgeDrops = true;
        try {
            for (Side way : ways) {
                Optional<T> along = tunnelStraight(body, way, Integer.MIN_VALUE, label);
                if (along.isPresent()) return along;
            }
            return Optional.empty();
        } finally {
            tunnelByHand = false;
            bridgeDrops = bridged;
        }
    }

    /**
     * Straight on along {@code along} only, never stepping down below {@code floor}: an explorer's tunnel, which
     * must not turn and wander back along ground already crossed (staged run 6 walked 13 blocks back that way).
     */
    public <T> Optional<T> tunnelStraight(Body<T> body, Side along, int floor, String label) {
        heading = along;
        tunnelFloor = floor;
        tunnelTurns = 1;
        try {
            return tunnel(body, label);
        } finally {
            tunnelFloor = Integer.MIN_VALUE;
            tunnelTurns = 4;
            heading = along;
        }
    }

    /**
     * Toward {@code lava} by digging (F-35f, ported from the campaign's {@code digToward}): a staircase up or down until
     * its feet are a block above the lava, then a tunnel along that level, which opens a cell with lava under it to show
     * the lava (F-25c4ad). The staircases turn where a cell is refused. The tunnel goes only the two ways that close on
     * the lava, and bridges a drop on the way with a block of its own: turned aside by a cave's drop at every step,
     * Kindred, in the live pair on 64c298d, tunnelled 81 blocks west at the lava's level, past the lava it saw across the
     * cave (F-25c4ak). With neither way open it digs nothing. Its staircase refused every way, it tunnels along its own level
     * to ground it can stair down from (F-25c4dj).
     */
    public <T> Optional<T> toward(Body<T> body, Cell lava, String label) {
        Cell feet = body.feet();
        int dx = lava.x() - feet.x(), dz = lava.z() - feet.z(), rise = lava.y() + 1 - feet.y();
        if (dx == 0 && dz == 0) return vertical(body, lava.y() + 1, label);
        Side across = dx > 0 ? Side.EAST : Side.WEST, along = dz > 0 ? Side.SOUTH : Side.NORTH;
        boolean xFirst = Math.abs(dx) >= Math.abs(dz);
        Side major = xFirst ? across : along;
        heading = major;
        if (rise > 0) return climb(body, label);
        if (rise < 0) {
            Optional<T> down = digDown(body, lava.y() + 1, label);
            if (down.isPresent()) {
                alongLevel = null;
                return down;
            }
            // Its staircase refused every way, a drop under each step (it stands on a shelf over a cave): along its own level
            // instead, turning where a way is refused, to ground it can stair down from; the next call stairs down there.
            // Before, it dug nothing, and the cast's walk to the lava was offered every tick: in E-40's iteration 23
            // (`e40a23-3115b1c`) 505 Sol was refused 1,346 walks to one pool's sources in 47 s (F-25c4dj).
            // The way along is kept from call to call, as the tunnel turned it, not set again from where the lava lies: past
            // the lava's line the major way flipped back along the tunnel just dug, then over the drop and back, and the
            // tunnel advanced to and fro for the rest of its time. On #394's CI (run 43842018263) the cast set out for the
            // pool's source a block south of the alcove's line and advanced 295 times with no lava in 2,400 ticks (F-25c4dj1).
            if (alongLevel == null || !lava.equals(alongLevelFor)) {
                alongLevel = major;
                alongLevelFor = lava;
            }
            heading = alongLevel;
            Optional<T> onLevel = tunnel(body, label);
            alongLevel = heading;
            return onLevel;
        }
        List<Side> ways = (xFirst ? dz : dx) == 0 ? List.of(major) : List.of(major, xFirst ? along : across);
        int floor = tunnelFloor, turns = tunnelTurns;
        try {
            tunnelFloor = lava.y() + 1;
            tunnelTurns = 1;
            bridgeDrops = true;
            for (Side way : ways) {
                heading = way;
                Optional<T> step = tunnel(body, label, true);
                if (step.isPresent()) return step;
            }
            return Optional.empty();
        } finally {
            tunnelFloor = floor;
            tunnelTurns = turns;
            bridgeDrops = false;
            heading = major;
        }
    }

    /**
     * Straight up or down toward feet at {@code feetY}, from the column it is to be reached in: a staircase up along the
     * heading if it is above, one down if it is below, nothing at that level. No tunnel along when the staircase is
     * refused: the way to a place straight above or below is not along. {@link #toward} uses it in the lava's column, and
     * the watchdog's move elsewhere in or beside its new place's column (F-25c4do2).
     */
    public <T> Optional<T> vertical(Body<T> body, int feetY, String label) {
        int rise = feetY - body.feet().y();
        return rise > 0 ? climb(body, label) : rise < 0 ? digDown(body, feetY, label) : Optional.empty();
    }

    /** A two-high tunnel forward along the heading, turning where that way is refused. */
    public <T> Optional<T> tunnel(Body<T> body, String label) {
        return tunnel(body, label, false);
    }

    /**
     * As {@link #tunnel(Body, String)}; with {@code revealLava}, the cell ahead at its feet with lava directly
     * under it and no other liquid round it is opened, from where it stands, which shows the lava, as a player's next
     * block would. The lava stays where it is: lava never rises, and the cell is never walked onto (F-25c4ac).
     */
    public <T> Optional<T> tunnel(Body<T> body, String label, boolean revealLava) {
        var world = body.world();
        Cell feet = body.feet();
        StringBuilder why = new StringBuilder("tunnel:"); // F-25c4do: each way's refusal, for the "waiting" line.
        for (int turn = 0; turn < tunnelTurns; turn++) {
            Cell ahead = feet.offset(heading);
            // A drop under the way ahead, too deep to step down and not one it would bridge: that way is not dug into at
            // all. Dug, its cells were the steps a climb back would have stood on: in the ten seeds on `e9d33c0` Kindred's
            // branch mine on 505 came out on the crust over a cavern 34 deep, dug the crust out on three sides, found a drop
            // under each, and waited there for 97 minutes with no step left to climb (F-25c4bb).
            if (dropRefused(body, ahead, "tunnel")) {
                why.append(' ').append(heading).append(" a drop ahead;");
                heading = heading.clockwise();
                continue;
            }
            boolean refused = false;
            String no = null;
            for (Cell cell : List.of(ahead.up(), ahead)) {
                if (passable(world, cell)) continue;
                if (revealLava && cell.equals(ahead) && passable(world, ahead.up()) && !body.blocked(cell) && onlyLavaBelow(world, cell)
                        && body.opensOverLava(cell)) {
                    return Optional.of(body.openOverLava(cell, label + ": open " + at(cell) + " over lava"));
                }
                if (body.blocked(cell) || liquidNear(world, cell) || body.islandEdge(cell)) {
                    refused = true;
                    no = (body.blocked(cell) ? "set aside " : liquidNear(world, cell) ? "liquid by " : "island edge ") + at(cell);
                    break;
                }
                if (body.breakableNow(cell)) return Optional.of(body.clear(cell, label + ": clear " + at(cell)));
                // Its pickaxe gone, out from under the water by hand, as its climb goes up by hand (F-25c4bu).
                if (tunnelByHand && body.handClearable(cell)) return Optional.of(body.clear(cell, label + ": clear " + at(cell) + " by hand"));
                refused = true;
                no = "cannot break " + at(cell);
                break;
            }
            // Walking dug ground again is fine on the way to rock it can dig; pacing a dead-end corridor is not.
            if (!refused && !passable(world, ahead.down()) && !liquidNear(world, ahead) && fluid(world, ahead) == Terrain.Fluid.NONE && !body.blocked(ahead)
                    && (!tunnelled.contains(ahead.asLong()) || diggableFaceAhead(body, ahead))) {
                if (comingDown(world, ahead)) return Optional.of(body.settle(label + ": let what falls settle"));
                return Optional.of(body.go(ahead, 0.4, false, label + ": advance"));
            }
            // Never a step down into water: wading back out to here and stepping in again would go round for ever.
            if (!refused && passable(world, ahead.down()) && !passable(world, ahead.down(2)) && !body.blocked(ahead.down()) && ahead.y() > tunnelFloor
                    && fluid(world, ahead.down()) == Terrain.Fluid.NONE && !liquidNear(world, ahead.down())) {
                if (comingDown(world, ahead.down())) return Optional.of(body.settle(label + ": let what falls settle"));
                return Optional.of(body.go(ahead.down(), 0.4, false, label + ": step down"));
            }
            // A pit it dug itself over a drop (a staircase step that broke through a cave's ceiling): fill it and go on. Toward
            // lava at its level, any drop on the way, as a player bridges a cave to the lava it sees across it (F-25c4ak).
            // But not the step a level lower it has just dug on its way out from under the water (F-25c4gv).
            boolean pit = !refused && passable(world, ahead.down()) && (bridgeDrops || passable(world, ahead.down(2)) && dug.contains(ahead.down().asLong()))
                    && fluid(world, ahead.down()) == Terrain.Fluid.NONE;
            if (pit && tunnelByHand && lowerSteps.contains(ahead.down().asLong())) {
                if (body.now() - lowerSaidAt > 600) body.diagnostic("climb: its own step a level lower at " + at(ahead.down()) + " left open under the water, not filled (F-25c4gv)");
                lowerSaidAt = body.now();
                no = "its own step down " + at(ahead.down());
            } else if (pit) {
                Optional<T> fill = body.fill(ahead.down(), label + ": fill " + at(ahead.down()));
                if (fill.isPresent()) return fill;
            }
            if (no == null) {
                no = tunnelled.contains(ahead.asLong()) && !passable(world, ahead.down()) ? "dug corridor, no fresh face"
                        : fluid(world, ahead) != Terrain.Fluid.NONE || liquidNear(world, ahead) ? "liquid at or by " + at(ahead)
                        : body.blocked(ahead) ? "set aside " + at(ahead) : "no step " + at(ahead);
            }
            why.append(' ').append(heading).append(' ').append(no).append(';');
            heading = heading.clockwise();
        }
        lastEmpty = why.toString();
        return Optional.empty();
    }

    /**
     * Sand or gravel coming down into the cell a player would stand in, or onto its head there: falling now, or resting
     * over the open head cell, which it falls into within two ticks of being left with nothing under it. A tunnel that
     * cleared the head-level cell under such a column saw the cell open while what rested over it was still in the air,
     * walked in and was buried. In E-40's iteration 9 (`e40a9-dd9b037`) three players branch mining at Y=-54, through
     * pockets of gravel in the deepslate, suffocated so, digging out of the wall as the next block came down onto them:
     * Kindred on 20261030, Sol on 606 and Sol on 8675309; Echo on 8675309 the same at Y=19 (F-25c4bv).
     */
    private static boolean comingDown(DigTerrain world, Cell cell) {
        if (fallingOver(world, cell, 8, 0)) return true;
        Cell head = cell.up();
        return passable(world, head) && falls(world, head.up()) && world.fallsThrough(head.x(), head.y(), head.z());
    }

    /**
     * A drop under {@code cell}, too deep to step down and not one it would bridge: the tunnel never digs into it (F-25c4bb).
     * One test for both the tunnel's refusal and {@link #diggableFaceAhead}: the face beyond a dug cell was read as one it
     * could dig while the tunnel refused it for its drop, and the advance walked the dug cells round for ever. In E-40's
     * iteration 31 (`e40a31r-0f30534`, 8675309, Echo-12380) Echo, in a 2 by 2 pocket on a floor one block thick over a cave,
     * every wall over three blocks of air, stepped round its four cells about ten times a second for 38 seconds (F-22c130).
     */
    private boolean dropRefused(DigTerrain world, Cell cell) {
        return passable(world, cell.down()) && passable(world, cell.down(2)) && !bridgeDrops && !dug.contains(cell.down().asLong());
    }

    /**
     * {@link #dropRefused(DigTerrain, Cell)}, its refusal said to the console once a cell, at most
     * {@link #DROP_REFUSED_LINES} lines: the change's marker for the corpus gate, a diagnostic that acts on nothing
     * (F-22c130). {@code site} is "tunnel" (the refusal main already made) or "face ahead" (the one this row adds).
     */
    private <T> boolean dropRefused(Body<T> body, Cell cell, String site) {
        boolean refused = dropRefused(body.world(), cell);
        Set<Long> said = "face ahead".equals(site) ? faceRefusedSaid : dropRefusedSaid;
        if (refused && said.size() < DROP_REFUSED_LINES && said.add(cell.asLong()))
            body.diagnostic("F-22c130 drop refused (" + site + ") at " + cell.x() + ", " + cell.y() + ", " + cell.z() + " heading " + heading);
        return refused;
    }

    /**
     * Along the heading from {@code start}, over open floored ground for up to eight blocks, the first rock
     * face is one this player could dig: not set aside, no liquid at it, a block its tools can harvest, and not over a drop
     * the tunnel refuses (F-22c130).
     */
    private <T> boolean diggableFaceAhead(Body<T> body, Cell start) {
        var world = body.world();
        Cell at = start;
        for (int k = 0; k < 8; k++) {
            Cell next = at.offset(heading);
            boolean open = passable(world, next) && passable(world, next.up());
            if (!open) {
                if (dropRefused(body, next, "face ahead")) return false;
                for (Cell face : List.of(next, next.up())) {
                    if (passable(world, face)) continue;
                    if (body.blocked(face) || liquidNear(world, face) || !body.harvestable(face)) return false;
                }
                return true;
            }
            if (passable(world, next.down()) || liquidNear(world, next)) return false; // A drop or water on the way.
            at = next;
        }
        return false;
    }

    // ------------------------------------------------------------------ up

    /**
     * A staircase one step up along the heading: clear the head room above, then the two cells over the
     * block ahead, and step up onto it. The way out when the job needs the surface.
     */
    public <T> Optional<T> climb(Body<T> body, String label) {
        // Why it gives no step (F-25c4ib), written down as each rule refuses, and only where it wasn't said lately.
        climbNo = body.saysWhyNoClimb() && !noClimbSaid(body.feet(), body.now()) ? new StringBuilder() : null;
        Optional<T> step = climbStep(body, label);
        if (step.isEmpty() && climbNo != null) sayNoClimb(body, label);
        climbNo = null;
        return step;
    }

    /** What refused each way up of the climb being planned, in the order asked; null while nobody is to be told (F-25c4ib). Log only: nothing reads it. */
    private StringBuilder climbNo;
    /** The places where a climb's want of a step was said, and when (F-25c4ib). */
    private final java.util.Map<Cell, Long> noClimbSaid = new java.util.HashMap<>();
    /** How long before it is said again at the same place. */
    public static final int NO_CLIMB_AGAIN = 1200;

    private boolean noClimbSaid(Cell feet, long now) {
        Long at = noClimbSaid.get(feet);
        return at != null && now - at < NO_CLIMB_AGAIN;
    }

    private void no(String why) { if (climbNo != null) climbNo.append(why).append("; "); }

    private void no(String why, Cell cell) { if (climbNo != null) climbNo.append(why).append(' ').append(at(cell)).append("; "); }

    /** Which of the three a cell of the climb is refused by, in the order they are asked; null for none (F-25c4ib). */
    private static <T> String shut(Body<T> body, DigTerrain world, Cell cell) {
        return body.blocked(cell) ? "set aside" : liquidNear(world, cell) ? "liquid by" : body.islandEdge(cell) ? "the island's edge" : null;
    }

    private <T> void sayNoClimb(Body<T> body, String label) {
        Cell feet = body.feet();
        long now = body.now();
        noClimbSaid.values().removeIf(at -> now - at >= NO_CLIMB_AGAIN);
        noClimbSaid.put(feet, now);
        body.diagnostic("climb: no step from " + at(feet) + " [" + label + "], " + body.climbsWith() + ": " + climbNo.toString().strip() + " (F-25c4ib)");
    }

    private <T> Optional<T> climbStep(Body<T> body, String label) {
        var world = body.world();
        Cell feet = body.feet();
        long now = body.now();
        // Swimming, from the water's top cell: bobbing at the surface its feet go from one cell to the next, and the step
        // planned from each was another, none dug through before the next (the flooded pit fixture, F-25c4t).
        boolean swimming = body.swimming();
        while (swimming && fluid(world, feet.up()) == Terrain.Fluid.WATER) feet = feet.up();
        // Water over the ceiling, a lake's or a river's, refusing a step up: then every way up here meets the same water.
        boolean waterOver = false;
        // Water beside the sand or gravel on a cell, its own column dry on top: the lake's edge, still under the water (F-25c4gp).
        boolean waterBeside = false;
        // The block over its head refused, for sand or gravel resting on it or a liquid beside it: then so is every way up
        // from here (F-25c4bd).
        boolean headRoomRefused = false;
        // The block over its head one it may neither break with its tools nor clear by hand, iron ore over a climb by hand
        // (F-25c4dp): then so is every way up from here, and only a step aside goes on.
        boolean headRoomHard = false;
        // The ways whose step up was refused for a liquid beside the landing, not for the block over its head (F-25c4bf).
        var besideWater = new ArrayList<Side>();
        // A cell with nothing in it to collide with is room to climb through only if a walk will go through it too: a
        // cobweb is not. In E-40's iteration 14 (`e40a14-80b7150`) on 8675309 Sol, in a mineshaft's corridor with a cobweb
        // over its head, had every step up refused for "no walkable route", and walked "to the wall" 1,141 times (F-25c4cm).
        var walk = new Navigator(world);
        Optional<T> onItsBlock = swimming || wantsWaterOver ? Optional.empty() : handPillar(body, walk, feet, label, now);
        if (onItsBlock.isPresent()) return onItsBlock;
        for (int turn = 0; turn < 4; turn++) {
            Cell step = feet.offset(heading);
            Cell landing = step.up();
            // Nothing to climb onto this way, or a landing it already failed to reach (live run 49 tried one 232 times).
            // Nor a portal's foot, a step up from the ground before it: that is into the portal, not up (F-25c6k22).
            boolean open = passable(world, step);
            String none = open ? "nothing to climb onto at" : body.refused(landing) ? "its landing refused before," : body.portal(landing) ? "a portal at" : null;
            boolean refused = none != null;
            if (climbNo != null) climbNo.append(heading).append(' ');
            if (refused) no(none, open ? step : landing);
            for (Cell cell : List.of(feet.up(2), landing, landing.up())) {
                if (refused || passable(world, cell) && walk.passable(cell)) continue;
                // The climb for water (F-25c4dz): a cell of its own step refused only for water above or beside it is dug
                // as the climb would dig it, the same cell in the same order, nothing sought or steered toward. On e40c10's
                // 505 Echo, one stone under source water 25 deep, the climb for water turned "out from under the water"
                // along its own level, 1,567 such goal lines, and filled its bucket 40 minutes later elsewhere. The water
                // comes in once it is dug; the fill takes it as water in sight. Lava, sand and gravel as before.
                // Its head room only, the cell the climb digs first: the water over its own ceiling, as Echo's was. The
                // caller opens it, fills from the water behind it, and puts a block of its own back (F-35g's own steps).
                if (wantsWaterOver && cell.equals(feet.up(2)) && liquidNear(world, cell) && !body.blocked(cell) && !body.islandEdge(cell)
                        && waterOnly(world, cell) && !falls(world, cell.up())) {
                    if (body.breakableNow(cell)) return Optional.of(body.clear(cell, label + ": clear " + at(cell) + INTO_THE_WATER));
                    if (body.handClearable(cell)) return Optional.of(body.clear(cell, label + ": clear " + at(cell) + " by hand" + INTO_THE_WATER));
                }
                String shut = shut(body, world, cell);
                if (shut != null) {
                    // Over the sand or gravel resting on it, if any: a lake's bed over the ceiling (F-25c4bg).
                    boolean over = fluid(world, columnTop(world, cell)) == Terrain.Fluid.WATER;
                    boolean beside = waterBesideColumn(world, cell);
                    waterOver |= over;
                    waterBeside |= beside;
                    // Told from what was looked at anyway, no look of its own (F-25c4ib).
                    no("liquid by".equals(shut) && (over || beside) ? "water by" : shut, cell);
                    headRoomRefused |= cell.equals(feet.up(2)) && !body.blocked(cell) && liquidNear(world, cell);
                    if (!cell.equals(feet.up(2)) && !body.blocked(cell) && liquidNear(world, cell)) besideWater.add(heading);
                    refused = true;
                    break;
                }
                // Not the block over its head with sand or gravel resting on it: dug out, that falls onto the player, one
                // block after another as each is dug out of its head room (Kindred suffocated twice so in B7's second pairs).
                if (cell.equals(feet.up(2)) && falls(world, cell.up())) {
                    no("sand or gravel on", cell);
                    waterOver |= fluid(world, cell.up(2)) == Terrain.Fluid.WATER;
                    headRoomRefused = true;
                    refused = true;
                    break;
                }
                if (body.breakableNow(cell)) return Optional.of(body.clear(cell, label + ": clear " + at(cell)));
                // Its last pickaxe gone below ground: punch the way up, slowly, as a player would (live run 57 broke
                // its last one climbing out and stood at Y 54 for good).
                if (body.handClearable(cell)) return Optional.of(body.clear(cell, label + ": clear " + at(cell) + " by hand"));
                if (body.snareClearable(cell)) return Optional.of(body.clear(cell, label + ": clear " + at(cell) + " by hand"));
                headRoomHard |= cell.equals(feet.up(2));
                refused = true;
                no("can't be broken from here, by tool or hand,", cell);
            }
            // The block over its head once up there, sand or gravel resting on it, dug from here first: what rests on it
            // falls into the step's empty cells, not onto the player, and is dug in turn; and no step is taken while any
            // of it is still coming down, which buried it at its first try. Up there every way up was refused, that block
            // never dug from under it, and the walk over to a wall dropped it back down here: in the live pair on
            // `91c1290` Kindred, in a pocket under the desert's sandstone and sand, went between the two for minutes
            // (F-25c4ao).
            Cell over = landing.up(2);
            if (!refused && falls(world, over.up())) {
                if (!passable(world, over)) {
                    if (!body.blocked(over) && !liquidNear(world, over) && !body.islandEdge(over)) {
                        if (body.breakableNow(over)) return Optional.of(body.clear(over, label + ": clear " + at(over)));
                        if (body.handClearable(over)) return Optional.of(body.clear(over, label + ": clear " + at(over) + " by hand"));
                    }
                    waterOver |= fluid(world, columnTop(world, over)) == Terrain.Fluid.WATER;
                    waterBeside |= waterBesideColumn(world, over);
                    refused = true;
                    no("sand or gravel over its landing, on a block it may not dig,", over);
                } else if (settling(over, now)) {
                    return Optional.of(body.settle(label + ": let what falls settle"));
                }
            }
            if (!refused && fallingOver(world, landing, 6, 0)) {
                return Optional.of(body.settle(label + ": let what falls settle"));
            }
            if (!refused) {
                underWaterHeading = null;
                underWaterFrom = null;
                sayAgain(body, landing, "up again by ", now);
                return Optional.of(body.go(landing, 0.4, false, label + ": step up"));
            }
            heading = heading.clockwise();
        }
        // Under water: not over to a wall, whose steps the same water refuses, but along under it, one way, until the
        // ground over its head is dry. In the live pair on 41f9de9 Kindred, under a lake whose floor of gravel lay on its
        // corridor's ceiling, went round once a second for eighteen minutes between a step up with no way on, the wall
        // and the way back (F-25c4ah).
        if (waterOver && !swimming) {
            Optional<T> under = alongUnderTheWater(body, feet, label, now);
            if (under == null || under.isEmpty()) no(under == null ? "no way along under the water" : "the water too wide to go along under");
            if (under != null) return under;
        }
        if (headRoomRefused && !swimming) {
            Optional<T> aside = fromBeside(body, feet, label, now, false);
            if (aside.isPresent()) return aside;
            no("no pocket beside it");
        }
        // Under a block it may not dig at all, the same step aside, into a pocket whose own head room it may dig (F-25c4dp).
        // In E-40 iteration 29 (main `9a0921b5`), batch 2's 707 Kindred, its pickaxe gone, climbed by hand from y -23 to
        // y -13 in deepslate and came up under deepslate iron ore, iron ore also west of it and north of its head: no step
        // up was offered, and it stood there to its spell (its replay world, Kindred-78320).
        if (headRoomHard && !headRoomRefused && !swimming && body.onGround()) {
            Optional<T> aside = fromBeside(body, feet, label, now, true);
            if (aside.isPresent()) {
                // Said once a place: the way aside takes several steps, each asked for from here.
                if (!feet.equals(hardAsideFrom)) {
                    hardAsideFrom = feet;
                    body.event("the block over its head at " + feet.x() + ", " + (feet.y() + 2) + ", " + feet.z()
                            + " one it may not dig: a way aside round it");
                }
                return aside;
            }
            no("no pocket beside it");
        }
        // Under a hole up through the ceiling, nothing beside it to climb onto: up into the hole on blocks of its own, as a
        // player gets back up the way it fell or dug down (F-25c4be).
        if (!swimming && body.onGround()) {
            Optional<T> hole = intoTheHoleOverhead(body, feet, label);
            if (hole.isPresent()) return hole;
        }
        // Every step up beside the water, and a step up clear of it a few blocks higher by the same wall: up there on blocks
        // of its own, as a player gets back up off a ledge under a lake's wall (F-25c4bf).
        if (!besideWater.isEmpty() && !swimming && body.onGround()) {
            Optional<T> pillar = pillarBesideTheWater(body, feet, besideWater, label, now);
            if (pillar.isPresent()) return pillar;
            no("no pillar beside the water");
        }
        // At the lake's edge (F-25c4gp): a cell refused for the water beside the gravel on it, dry on top, wasn't taken for under the water. In
        // main-t76 202 Kindred, its pickaxe gone, dug by hand to such a cell and stood there to the end of the run. After what it could do there
        // before: a pocket beside it, a hole overhead, blocks of its own; but before a wall, which may lie back down its own tunnel.
        if (waterBeside && !waterOver && !swimming) {
            Optional<T> under = alongUnderTheWater(body, feet, label, now);
            if (under != null) {
                if (under.isPresent()) sayEdge(body, feet, now);
                else no("the water too wide to go along under");
                return under;
            }
            no("no way along under the lake's edge");
        }
        // In the open middle of a room, nothing beside it to climb onto: over to its nearest wall first, to dig the stair
        // up from there, as a player boxed into a chamber does (the stranded fixture's chamber, three square). Swimming,
        // across the water to it (F-25c4t).
        Side toWall = null;
        int nearest = Integer.MAX_VALUE;
        Cell setAside = null;
        for (Side side : Side.HORIZONTAL) {
            for (int n = 1; n <= 4 && n < nearest; n++) {
                Cell cell = feet.add(side.dx * n, 0, side.dz * n);
                // Never through a portal's cell nor to one (F-25c6k22): a walk there costs what going through the portal does, and its
                // search runs out first. In e40c12r's seed 202 two players, each in one cell of a lit portal, were refused the
                // walk to the other 2,331 times in six minutes of play.
                if (body.portal(cell)) break;
                if (!passable(world, cell)) {
                    // Not to one whose walk was just refused, set aside as any refused walk's end is: the next nearest, or none
                    // (F-25c6k23). In e40c13 two players asked for one such wall 1,625 times in 6.4 minutes of play, its foot
                    // open but no ground the walk would stand on.
                    if (n > 1 && body.refused(feet.add(side.dx * (n - 1), 0, side.dz * (n - 1)))) {
                        setAside = feet.add(side.dx * (n - 1), 0, side.dz * (n - 1));
                        break;
                    }
                    if (n > 1) {
                        nearest = n;
                        toWall = side;
                    }
                    break;
                }
                if (!passable(world, cell.up()) || passable(world, cell.down()) && !swimming) break;
            }
        }
        if (setAside != null && now - wallRefusedSaid >= 20) {
            wallRefusedSaid = now;
            body.diagnostic("climb: to the wall at " + setAside.x() + ", " + setAside.y() + ", " + setAside.z() + " was refused, set aside; "
                    + (toWall == null ? "no other within four" : "to the next") + " (F-25c6k23)");
        }
        // Come to the wall it walked to, nothing climbed from there: that wall is no way up for a while, from anywhere.
        // Whether or not there is another: looked at only with one, two spots a step apart were walked between for good (F-25c6k22).
        if (feet.equals(wallTo) && now - wallTick < 1200 && !deadWall(feet, now)) {
            deadWalls.values().removeIf(at -> now - at >= 1200);
            deadWalls.put(feet, now);
            if (toWall == null) {
                body.diagnostic("climb: the wall at " + feet.x() + ", " + feet.y() + ", " + feet.z() + " is no way up, no other within four (F-25c6k22)");
            }
        }
        // Standing in a portal with no wall to go to: out of it first, and the climb goes on from beside it (F-25c6k22).
        if (toWall == null) no(setAside != null ? "the walk to its wall refused before" : "no wall within four to go to");
        if (toWall == null) return body.portal(feet) ? body.outOfPortal(label) : Optional.empty();
        // Not over to the wall of the cell it has just stepped aside out of, whose head room it may not dig: there it
        // steps aside again, and back, for good (F-25c4cq).
        Cell wall = feet.add(toWall.dx * (nearest - 1), 0, toWall.dz * (nearest - 1));
        if (wall.equals(asideFrom) && feet.equals(asideTo) && now - asideTick < 1200) {
            no("just stepped aside from the wall at", wall);
            return Optional.empty();
        }
        // Nor over to the wall of the cell it has just gone out from under the water from: there the water over it sends it
        // out from under the water again, to here, and back, for good. On 606 in E-40's iteration 18 (`e40a18`) Kindred went
        // "out from under the water" to 196, 56, -126 and "to the wall" back to 195 some thirty times each a stuck spell,
        // through 12 of them (F-35g).
        if (wall.equals(underWaterAt) && now - underWaterTick < 1200) {
            no("just out from under the water by the wall at", wall);
            return Optional.empty();
        }
        // Nor straight back to the cell its last walk to a wall came from, standing where that walk took it, with no step up
        // there: between two walls it can dig no stair up from, it went from one to the other and back for good. In F-25c6j1's
        // sealed chamber (NativeClimbLoopGameTests) Shutin went "to the wall" east and west between the two cells of its
        // portal's opening 233 to 264 times a watch, never a block higher (F-25c6j2). The same window as the step aside's.
        if (wall.equals(wallFrom) && feet.equals(wallTo) && now - wallTick < 1200 || deadWall(wall, now)) {
            if (now - wallRefusedSaid >= 20) {
                wallRefusedSaid = now;
                body.diagnostic("climb: to the wall from " + feet.x() + ", " + feet.y() + ", " + feet.z() + " back to " + wall.x() + ", "
                        + wall.y() + ", " + wall.z() + " refused, " + (deadWall(wall, now) ? "it found no step up there" : "its last to the wall came from there with no step up") + " (F-25c6j2)");
            }
            no("no way up found before by the wall at", wall);
            return Optional.empty();
        }
        heading = toWall;
        wallFrom = feet;
        wallTo = wall;
        wallTick = now;
        sayAgain(body, wall, "to the wall again at ", now);
        return Optional.of(body.go(wall, 0.4, false, label + TO_THE_WALL));
    }

    /**
     * Out from under a block over its head it may not dig, as a player gets out: from the cell beside it. The block is
     * refused for sand or gravel resting on it, which would come down onto the player, or for a liquid beside it, which
     * would be let in.
     * <ul>
     * <li>It digs a pocket two high beside it, on solid ground, where the pocket's own head room has no liquid beside it.</li>
     * <li>Under sand, it opens the pocket's ceiling from where it stands, so what rested there comes down into the pocket
     * and not onto the player, and digs what came down out from beside it, the lowest first, until nothing rests over the
     * pocket.</li>
     * <li>Then it steps into the pocket, whose head room it may dig or is clear, and climbs from there.</li>
     * </ul>
     * In E-40's iteration 2 (`e40a2-143806e`) two players, out of sticks with no pickaxe, came up shafts of their own one
     * wide to such a block, and stood there to the end of the run (F-25c4bd). On 31102026 Sol had sandstone with four sand
     * on it over its head at Y=64, 6 stuck spells. On 101 Kindred had stone at Y=55 with a pocket of water beside it, 16.
     */
    private <T> Optional<T> fromBeside(Body<T> body, Cell feet, String label, long now, boolean hard) {
        var world = body.world();
        if (fallingOver(world, feet, 8, 1)) {
            return Optional.of(body.settle(label + ": let what falls settle"));
        }
        var ways = new ArrayList<Side>();
        for (Side way = heading; ways.size() < 4; way = way.clockwise()) ways.add(way);
        // A pocket beside it whose head room it may dig or is clear: into it, and up from there.
        for (Side way : ways) {
            Cell side = feet.offset(way);
            if (pocket(world, side) && !body.blocked(side) && !headRoomRefused(world, side) && (!hard || headRoomDiggable(body, side))) {
                heading = way;
                asideFrom = feet;
                asideTo = side;
                asideTick = now;
                return Optional.of(body.go(side, 0.4, false, label + ": step aside"));
            }
        }
        // What came down into a pocket, dug out from beside it, the lowest first: what rests above comes down after it.
        for (Side way : ways) {
            Cell side = feet.offset(way);
            if (passable(world, side.down())) continue;
            Cell fallen = passable(world, side) ? side.up() : side;
            if (passable(world, fallen) || !falls(world, fallen)) continue;
            Optional<T> dig = digBeside(body, fallen, label + ": dig out what came down");
            if (dig.isPresent()) return dig;
        }
        // A pocket beside it under what rests there: its ceiling opened from here, so that comes down into the pocket.
        for (Side way : ways) {
            Cell side = feet.offset(way);
            if (!pocket(world, side) || body.blocked(side) || !capped(world, side)) continue;
            Optional<T> dig = digBeside(body, side.up(2), label + ": open the ceiling beside it");
            if (dig.isPresent()) return dig;
        }
        // No pocket yet: one dug beside it, on solid ground, its head-level cell first; not where the pocket's own head room
        // would have a liquid beside it.
        for (Side way : ways) {
            Cell side = feet.offset(way);
            if (passable(world, side.down()) || body.blocked(side) || body.blocked(side.up())) continue;
            if (!passable(world, side.up(2)) && liquidNear(world, side.up(2))) continue;
            if (hard && !headRoomDiggable(body, side)) continue; // Not into another pocket under what it may not dig (F-25c4dp).
            Cell cell = !passable(world, side.up()) ? side.up() : side;
            if (passable(world, cell)) continue;
            Optional<T> dig = digBeside(body, cell, label + ": dig a pocket beside it");
            if (dig.isPresent()) {
                heading = way;
                return dig;
            }
        }
        return Optional.empty();
    }

    /**
     * Up into a hole one wide in the ceiling over it, or over a cell beside it on the same ground, on blocks of its own: a
     * player come down through a cave's ceiling gets back up the same way. On 20261030 in E-40's iteration 3
     * (`e40a3-05b58fd`) Echo's stair down for iron broke through the ceiling of a cave two high over a lava lake, and it
     * came down onto an island of two blocks in the lava. With nothing to climb onto and every walk to a wall across the
     * lava refused, it stood there from tick 4,500 to the end of the run, 38 stuck spells, the hole it came down through
     * over the island's other block (F-25c4be).
     */
    private <T> Optional<T> intoTheHoleOverhead(Body<T> body, Cell feet, String label) {
        var world = body.world();
        if (holeOver(world, feet)) {
            int slot = body.wayBlockSlot();
            if (slot < 0) {
                no("no block for a pillar up the hole over it");
                return Optional.empty();
            }
            if (slot >= 9) return Optional.of(body.swap(slot, "Ready a block"));
            return Optional.of(body.pillar(feet, slot, label + ": pillar up into the hole over it"));
        }
        for (Side side : Side.HORIZONTAL) {
            Cell next = feet.offset(side);
            if (pocket(world, next) && !body.blocked(next) && holeOver(world, next) && body.wayBlockSlot() >= 0) {
                return Optional.of(body.go(next, 0.4, false, label + ": under the hole beside it"));
            }
        }
        no("no hole over it");
        return Optional.empty();
    }

    /**
     * Up on blocks of its own beside a wall it may not climb for the water behind it, to the height where a step up onto
     * the wall is clear of the water: one to three blocks up, open over its head all the way. On 303 in E-40's iteration 4
     * (`e40a4-c237a6e`) Kindred swam the top of an aquifer's lake, came onto the stone wall between the lake and a cave, and
     * went down the cave's side onto a ledge. Every step back up was beside the lake's water. From then to the end of the
     * run, 27 stuck spells, it stepped aside from a cell it had dug into the wall and walked "to the wall" back into it,
     * 1,466 times each (F-25c4bf).
     */
    private <T> Optional<T> pillarBesideTheWater(Body<T> body, Cell feet, List<Side> ways, String label, long now) {
        var world = body.world();
        for (int h = 1; h <= 3; h++) {
            // Room over its head to rise h blocks and step up from there.
            if (!passable(world, feet.up(h + 1)) || !passable(world, feet.up(h + 2))) return Optional.empty();
            for (Side way : ways) {
                Cell step = feet.up(h).offset(way);
                Cell landing = step.up();
                if (passable(world, step) || body.blocked(landing)) continue;
                boolean clear = true;
                for (Cell cell : List.of(landing, landing.up())) {
                    if (!passable(world, cell) && (body.blocked(cell) || liquidNear(world, cell) || body.islandEdge(cell))) clear = false;
                }
                if (!clear) continue;
                int slot = body.wayBlockSlot();
                if (slot < 0) {
                    no("no block for a pillar");
                    return Optional.empty();
                }
                if (slot >= 9) return Optional.of(body.swap(slot, "Ready a block"));
                // Refused twice here within a minute: not from here again for now, not asked for again at once. In a
                // fixture of 303's ledge one cell by a wall refused 151 jumps in a row.
                int misses = pillarMissesUntil.getOrDefault(feet.asLong(), Long.MIN_VALUE) >= now ? pillarMisses.getOrDefault(feet.asLong(), 0) : 0;
                if (misses >= 2) return Optional.empty();
                heading = way;
                return Optional.of(body.pillar(feet, slot, label + ": pillar up beside the water"));
            }
        }
        return Optional.empty();
    }

    /** What a pillar of a climb by hand says, after the climb's own label (F-25c4hg). */
    public static final String HAND_PILLAR = ": pillar up by hand";

    /**
     * In a climb by hand, a block of its own under its feet once the block over its head is dug, in place of the two more a stair would have
     * it dig (F-25c4hg). 404 Sol dug 240 blocks by hand for 74 up, 442 in its bag: the pillar out of a hole asks for no side open, and
     * on its own stair the stair behind it is one. The block over its head stays the climb's own to dig or refuse. Not where a step up is to
     * be had with nothing dug by hand, nor in a cave, where the cell over its head is open to a side; nor refused twice here within a minute; nor
     * under a block it could not dig once up there.
     */
    private <T> Optional<T> handPillar(Body<T> body, Navigator walk, Cell feet, String label, long now) {
        var world = body.world();
        int slot = body.handPillarSlot();
        Cell head = feet.up(2);
        // Asked one by one, in the order they stand, for the word of the one that refuses (F-25c4ib).
        String none = slot < 0 ? "a pickaxe held or no block to spare" : !body.onGround() ? "off the ground"
                : !passable(world, head) || !walk.passable(head) ? "its head room shut" : liquidNear(world, head) ? "liquid by its head room"
                : !walledIn(world, head) ? "its head room open to a side" : fluid(world, feet) != Terrain.Fluid.NONE ? "in a liquid"
                : fallingOver(world, feet, 6, 0) ? "something falling over it"
                : pillarMissesUntil.getOrDefault(feet.asLong(), Long.MIN_VALUE) >= now && pillarMisses.getOrDefault(feet.asLong(), 0) >= 2 ? "refused twice here"
                : null;
        if (none != null) {
            no("no pillar by hand, " + none);
            return Optional.empty();
        }
        boolean byHand = false;
        for (Side side : Side.HORIZONTAL) {
            Cell step = feet.offset(side), landing = step.up();
            if (passable(world, step) || body.refused(landing) || body.portal(landing)) continue;
            boolean hand = false, shut = false;
            for (Cell cell : List.of(landing, landing.up())) {
                if (passable(world, cell) && walk.passable(cell)) continue;
                if (body.blocked(cell) || liquidNear(world, cell) || body.islandEdge(cell)) shut = true;
                else if (!body.breakableNow(cell)) {
                    if (body.handClearable(cell)) hand = true;
                    else shut = true;
                }
            }
            if (shut) continue;
            if (!hand) return Optional.empty();
            byHand = true;
        }
        if (!byHand) {
            no("no pillar by hand, no side to dig by hand");
            return Optional.empty();
        }
        // The block over its head once up there is one it must be able to dig. Not looked at, 8675309 Kindred put netherrack under itself below a block
        // with water beside it: that it may not dig, no side was left, and its way out from one lower was shut under its feet for 165 minutes.
        Cell next = feet.up(3);
        if (!passable(world, next) && (falls(world, next.up()) || body.islandEdge(next) || !headRoomDiggable(body, feet.up()))) {
            body.handPillarHeld(feet, next, label);
            no("no block under itself, the one over it can't be dug");
            return Optional.empty();
        }
        if (slot >= 9) return Optional.of(body.swap(slot, "Ready a block"));
        return Optional.of(body.pillar(feet, slot, label + HAND_PILLAR));
    }

    /**
     * A hole one wide up through the ceiling over a player standing there: its head room clear, and the cell over its head
     * walled in on every side, or the one over that walled in with room over it.
     */
    private static boolean holeOver(DigTerrain world, Cell feet) {
        if (!passable(world, feet.up()) || !passable(world, feet.up(2))) return false;
        return walledIn(world, feet.up()) || walledIn(world, feet.up(2)) && passable(world, feet.up(3));
    }

    /** Nothing open beside it on any side. */
    private static boolean walledIn(DigTerrain world, Cell cell) {
        for (Side side : Side.HORIZONTAL) if (passable(world, cell.offset(side))) return false;
        return true;
    }

    /** Open at its feet and head, on solid ground. */
    private static boolean pocket(DigTerrain world, Cell feet) {
        return passable(world, feet) && passable(world, feet.up()) && !passable(world, feet.down());
    }

    /** The block over a player's head there with sand or gravel resting on it, which would come down on it if dug out. */
    private static boolean capped(DigTerrain world, Cell feet) {
        return !passable(world, feet.up(2)) && falls(world, feet.up(3));
    }

    /** Where it last began a way aside from under a block it may not dig, for its line said once a place (F-25c4dp). */
    private Cell hardAsideFrom;

    /**
     * The block over a player's head there open, or one it may dig there with its tools or by hand (F-25c4dp): the head room
     * a step aside goes into, from under a block it may not dig.
     */
    private static <T> boolean headRoomDiggable(Body<T> body, Cell feet) {
        Cell over = feet.up(2);
        if (passable(body.world(), over)) return true;
        return !body.blocked(over) && !liquidNear(body.world(), over) && (body.harvestable(over) || body.handClearableLater(over));
    }

    /** The block over a player's head there not to be dug: sand or gravel resting on it, or a liquid beside it. */
    private static boolean headRoomRefused(DigTerrain world, Cell feet) {
        return capped(world, feet) || !passable(world, feet.up(2)) && liquidNear(world, feet.up(2));
    }

    /** A block beside the player dug out, with a tool if it has one fit for it, else by hand; never one by a liquid. */
    private static <T> Optional<T> digBeside(Body<T> body, Cell cell, String label) {
        if (body.blocked(cell) || liquidNear(body.world(), cell)) return Optional.empty();
        if (body.breakableNow(cell)) return Optional.of(body.clear(cell, label + ": clear " + at(cell)));
        if (body.handClearable(cell)) return Optional.of(body.clear(cell, label + ": clear " + at(cell) + " by hand"));
        return Optional.empty();
    }

    /**
     * Sand or gravel over a cell just opened under it comes down in a moment: waited for two seconds at most, as sand
     * left hanging over a cave by the world's making never comes down until something beside it changes (F-25c4ao).
     */
    private boolean settling(Cell at, long now) {
        if (!at.equals(settleAt)) {
            settleAt = at;
            settleSince = now;
        }
        return now - settleSince < 40;
    }
}
