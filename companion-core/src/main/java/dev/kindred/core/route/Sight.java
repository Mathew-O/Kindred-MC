package dev.kindred.core.route;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * In plain terms: what one player has seen of the world near it, and how it comes to see it. A block is remembered only
 * when a face of it is open to the air, within a bounded distance; ores, fluids and the other things a player has to
 * look at are remembered only when a straight line from its eyes reaches them. Cave floors it has seen are remembered as
 * places to explore. Trees far off are seen on the skyline. Nothing it could not have seen is known.
 *
 * Technical: The game's perception (F-35f), ported line for line from the adapter's {@code WorldKnowledge}: its exposure
 * rule, its sight line (with the fluid surface's second look), its cave floor, its incremental sweep of the chunk
 * sections round the player (a bounded number of block reads and sight lines a scan, the cave floors whose sight lines
 * were spent kept for the next scans), its close look, its trees on the skyline and its memory (per kind, keyed as the
 * game keys block positions, capped, stale entries dropped when asked). Also the campaign's {@code trunkFoot}, which
 * decides whether a log is a tree's to be chopped from the ground. Every world read is a {@link SightWorld} fact. Not
 * thread-safe: one player's perception, on one thread.
 */
public final class Sight {
    /** The kinds of block it keeps, in the adapter's order. */
    public enum Kind {
        LOG, STONE, COAL_ORE, IRON_ORE, DIAMOND_ORE, GRAVEL, WATER, LAVA, CRAFTING_TABLE, FURNACE, OBSIDIAN, CAVE, LEAVES,
        NETHER_BRICK, SPAWNER, WARPED, PORTAL, STONE_BRICK, END_PORTAL_FRAME, COBWEB, NETHER_GOLD_ORE, CONTAINER, GOLD_BLOCK, GOLD_ORE
    }

    public static final int HORIZONTAL_RADIUS = 32;
    public static final int VERTICAL_RADIUS = 24;
    /** How far below a log the ground it is chopped from may be: the campaign's reach up a trunk. */
    public static final int TRUNK_REACH = 5;
    private static final int BLOCK_READS_PER_SCAN = 6_000;
    private static final int RAYCASTS_PER_SCAN = 24;
    /** Cave floors passed in a sweep while their sight lines were spent, looked at first in the scans after. */
    private static final int CAVE_BACKLOG = 1024;
    /** At most this many of a kind are remembered; past it the farthest go ({@link #remember}). */
    private static final int MAX_PER_KIND = 2_000;
    /** How many a full kind drops at once, the farthest first: one sort each so many, not a scan per block remembered. */
    public static final int EVICT = MAX_PER_KIND / 10;

    /** Sight lines a scan has for the kinds seen by an open face, of their own, so that a beach holds up nothing else (F-22c215). */
    private static final int FACE_LINES_PER_SCAN = 24;
    /** The lines a scan has for stone alone: there is more of it than of all the others, and it holds up none of them. */
    private static final int STONE_LINES_PER_SCAN = 48;
    /** Blocks of these kinds passed in a sweep while the lines were spent, looked at first in the scans after, the next sweep's too: no sweep waits for them. */
    private static final int FACE_BACKLOG = 1024;
    /** Stone or a log not seen is asked again once the eyes have moved so far, */
    private static final int REFUSED_UNTIL_MOVED = 4;
    /** or at each pass while it is as near the eyes as this. */
    private static final int ALWAYS_ASKED = 6;
    /** At most so many logs of one tree are remembered at one sight of it. */
    private static final int TREE_LOGS = 64;

    private final ArrayDeque<Cell> caveBacklog = new ArrayDeque<>();
    private final FaceQueue faces = new FaceQueue(FACE_LINES_PER_SCAN), stones = new FaceQueue(STONE_LINES_PER_SCAN);
    /** Stone and logs asked and not seen, each with where the eyes were then. */
    private final LongObjMap<double[]> refused = new LongObjMap<>();

    private record Passed(Cell at, long off) { }

    /** The lines a scan has for some kinds seen by an open face, and those that wait for them, the nearest to where its feet were first. */
    private static final class FaceQueue {
        private final int perScan;
        private final int[] left = {0};
        private final java.util.TreeSet<Passed> waiting = new java.util.TreeSet<>(Comparator.comparingLong(Passed::off).thenComparingLong(p -> p.at().asLong()));
        private final java.util.HashSet<Cell> passed = new java.util.HashSet<>();

        FaceQueue(int perScan) { this.perScan = perScan; }

        void add(Cell at, Cell feet) {
            if (!passed.add(at)) return;
            waiting.add(new Passed(at, distanceSquared(at, feet)));
            if (waiting.size() > FACE_BACKLOG) passed.remove(waiting.pollLast().at()); // Full: the farthest goes.
        }

        Cell next() {
            Cell at = waiting.pollFirst().at();
            passed.remove(at);
            return at;
        }

        void clear() {
            waiting.clear();
            passed.clear();
        }
    }
    private final Map<Kind, LongObjMap<Cell>> known = new EnumMap<>(Kind.class);
    /** The columns where it saw still water open to the air, the last {@value #WATER_COLUMNS} (F-35j). */
    private final java.util.LinkedHashSet<Long> waterColumns = new java.util.LinkedHashSet<>();
    public static final int WATER_COLUMNS = 16_384;
    private final List<int[]> sweep = new ArrayList<>();
    private int cursor;
    private int index;
    private int sweeps;
    /** Told of each block of a kind remembered for the first time; none by default. */
    private BiConsumer<Kind, Cell> firstSight;

    public Sight() {
        for (Kind kind : Kind.values()) known.put(kind, new LongObjMap<>());
    }

    /** Everything forgotten and the sweep begun again: a new dimension. */
    public void reset() {
        for (var map : known.values()) map.clear();
        waterColumns.clear();
        sweep.clear();
        caveBacklog.clear();
        faces.clear();
        stones.clear();
        refused.clear();
    }

    /** A column's key, as the game keys a chunk position: x in the low half, z in the high. */
    private static long column(int x, int z) {
        return (x & 0xFFFFFFFFL) | ((z & 0xFFFFFFFFL) << 32);
    }

    /** Whether a kind is remembered only once a sight line reaches it, not on its exposure alone. */
    public static boolean needsSight(Kind kind) {
        return kind == Kind.COAL_ORE || kind == Kind.IRON_ORE || kind == Kind.DIAMOND_ORE || kind == Kind.WATER || kind == Kind.LAVA
                || kind == Kind.CAVE || kind == Kind.SPAWNER || kind == Kind.STONE_BRICK || kind == Kind.END_PORTAL_FRAME
                || kind == Kind.NETHER_BRICK || kind == Kind.COBWEB || kind == Kind.NETHER_GOLD_ORE || kind == Kind.CONTAINER
                || kind == Kind.GOLD_BLOCK || kind == Kind.GOLD_ORE || kind == Kind.PORTAL;
    }

    /**
     * Whether a kind is remembered once a sight line reaches one of its open faces (F-22c215). Not by {@link #visible}, which aims at the block's
     * middle: on a floor or a beach that line meets the block before it, and gravel in plain view would go unseen.
     */
    public static boolean byOpenFace(Kind kind) { return kind == Kind.GRAVEL || kind == Kind.OBSIDIAN || restsRefused(kind); }

    /** Of those, the two there are most of: one not seen rests till the eyes have moved ({@link #resting}). */
    private static boolean restsRefused(Kind kind) { return kind == Kind.STONE || kind == Kind.LOG; }

    /**
     * A place a player could stand in a cave: two blocks of air over a stone floor, out of daylight (sky light at most 7,
     * so overhangs at a cave mouth count and open ground does not), or a ravine floor well below sea level. Ground open to
     * the sky, nothing above it in the heightmap, is never a cave floor, whatever its light says.
     */
    public static boolean caveFloor(SightWorld world, Cell feet) {
        if (!world.air(feet.x(), feet.y(), feet.z()) || !world.air(feet.x(), feet.y() + 1, feet.z())) return false;
        if (world.kind(feet.x(), feet.y() - 1, feet.z()) != Kind.STONE) return false;
        if (feet.y() < world.seaLevel() - 10) return true;
        return world.skyLight(feet.x(), feet.y(), feet.z()) <= 7 && world.motionTop(feet.x(), feet.z()) > feet.y();
    }

    private static long cell(Cell pos) {
        return Cell.asLong(pos.x() >> 2, pos.y() >> 2, pos.z() >> 2);
    }

    private static long cell(int x, int y, int z) {
        return Cell.asLong(x >> 2, y >> 2, z >> 2);
    }

    /** Whether the sweep under way has been read to its end, its cave floors' sight lines too: the next scan begins anew. */
    public boolean swept() { return cursor >= sweep.size() && caveBacklog.isEmpty(); }

    /**
     * Advances the incremental sweep round the player by a bounded amount of block reads: its eyes at {@code eye} (x, y,
     * z), its feet's cell {@code feet}.
     */
    public void scan(SightWorld world, double[] eye, Cell feet) {
        center = feet;
        lastEye = eye;
        reached(world, feet);
        // A sweep ends once the cave floors it passed over are looked at too: what was not seen in it is known not there.
        if (swept()) {
            rebuildSweep(feet);
            refused.removeIfValue(from -> apart(from, eye) >= REFUSED_UNTIL_MOVED * REFUSED_UNTIL_MOVED);
        }
        int reads = 0;
        int raycasts = 0, caveRaycasts = 0;
        LongObjMap<Cell> caves = known.get(Kind.CAVE);
        while (!caveBacklog.isEmpty() && caveRaycasts < RAYCASTS_PER_SCAN) {
            Cell floor = caveBacklog.poll();
            if (caves.containsKey(cell(floor)) || !world.inLoadedChunk(floor.x(), floor.y(), floor.z())) continue;
            caveRaycasts++;
            if (visible(world, eye, floor)) remember(Kind.CAVE, floor);
        }
        waitingLookedAt(world, eye, faces);
        waitingLookedAt(world, eye, stones);
        while (cursor < sweep.size() && reads < BLOCK_READS_PER_SCAN) {
            int[] section = sweep.get(cursor);
            if (!world.sectionLoaded(section[0], section[1], section[2])) {
                nextSection();
                continue;
            }
            if (!world.sectionOfInterest(section[0], section[1], section[2])) {
                nextSection();
                continue;
            }
            int minX = section[0] << 4, minY = section[1] << 4, minZ = section[2] << 4;
            while (index < 4096 && reads < BLOCK_READS_PER_SCAN) {
                int x = index & 15, z = (index >> 4) & 15, y = index >> 8;
                reads++;
                int bx = minX + x, by = minY + y, bz = minZ + z;
                Kind kind = world.kind(bx, by, bz);
                if (kind != null) {
                    // Cave floors have sight lines of their own to spend; check only for STONE in an unknown 4x4x4 cell.
                    if (kind == Kind.STONE && !caves.containsKey(cell(bx, by + 1, bz)) && world.air(bx, by + 1, bz)) {
                        Cell floor = new Cell(bx, by + 1, bz);
                        if (caveFloor(world, floor)) {
                            if (caveRaycasts < RAYCASTS_PER_SCAN) {
                                caveRaycasts++;
                                if (visible(world, eye, floor)) remember(Kind.CAVE, floor);
                            } else if (caveBacklog.size() < CAVE_BACKLOG) {
                                caveBacklog.add(floor);
                            }
                        }
                    }
                    if (byOpenFace(kind)) {
                        long posKey = Cell.asLong(bx, by, bz);
                        // Skip already-known or resting blocks BEFORE calling exposed() (6 neighbor reads) or allocating Cell.
                        if (known.get(kind).containsKey(posKey) || resting(posKey, bx, by, bz, eye)) {
                            index++;
                            continue;
                        }
                        if (exposed(world, bx, by, bz, kind)) {
                            Cell pos = new Cell(bx, by, bz);
                            FaceQueue queue = kind == Kind.STONE ? stones : faces;
                            if (queue.left[0] > 0) lookAt(world, eye, pos, kind, queue.left);
                            else queue.add(pos, feet);
                        }
                    } else if (exposed(world, bx, by, bz, kind)) {
                        Cell pos = new Cell(bx, by, bz);
                        if (needsSight(kind)) {
                            if (raycasts >= RAYCASTS_PER_SCAN) return; // Resume at this exact block next scan.
                            raycasts++;
                            if (visible(world, eye, pos)) remember(kind, pos);
                        } else {
                            remember(kind, pos);
                        }
                    }
                }
                index++;
            }
            if (index >= 4096) nextSection();
        }
    }

    /** A scan's lines for these kinds made new, and spent first on what waits for them. */
    private void waitingLookedAt(SightWorld world, double[] eye, FaceQueue queue) {
        queue.left[0] = queue.perScan;
        while (!queue.waiting.isEmpty() && queue.left[0] > 0) {
            Cell at = queue.next();
            if (!world.inLoadedChunk(at.x(), at.y(), at.z())) continue;
            Kind kind = world.kind(at.x(), at.y(), at.z());
            if (kind != null && byOpenFace(kind) && !known.get(kind).containsKey(at.asLong())) lookAt(world, eye, at, kind, queue.left);
        }
    }

    /** One block of these kinds looked at: seen, it is remembered, a log with the rest of its tree; stone or a log not seen rests. */
    private void lookAt(SightWorld world, double[] eye, Cell at, Kind kind, int[] lines) {
        if (faceSeen(world, eye, at, kind, lines) || kind == Kind.LOG && crownSeen(world, eye, at, lines)) {
            if (kind == Kind.LOG) treeSeen(world, at);
            else remember(kind, at);
            refused.remove(at.asLong());
        } else if (restsRefused(kind)) refused.put(at.asLong(), eye);
    }

    /** Whether it was asked and not seen from near where the eyes are, and isn't close by them (F-22c215). */
    private boolean resting(long posKey, int x, int y, int z, double[] eye) {
        double[] from = refused.get(posKey);
        if (from == null || apart(from, eye) >= REFUSED_UNTIL_MOVED * REFUSED_UNTIL_MOVED) return false;
        double dx = x + 0.5 - eye[0], dy = y + 0.5 - eye[1], dz = z + 0.5 - eye[2];
        return dx * dx + dy * dy + dz * dz > ALWAYS_ASKED * ALWAYS_ASKED;
    }

    /** How far apart two places of the eyes are, squared. */
    private static double apart(double[] a, double[] b) { return (a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]); }

    /** How far the eyes are from a block's middle, squared. */
    private static double fromMiddle(Cell at, double[] eye) {
        double x = at.x() + 0.5 - eye[0], y = at.y() + 0.5 - eye[1], z = at.z() + 0.5 - eye[2];
        return x * x + y * y + z * z;
    }

    /** Whether one line from its eyes meets the crown over a log, or the top of its trunk, as {@link #treeInView} looks at a tree far off. */
    private static boolean crownSeen(SightWorld world, double[] eye, Cell log, int[] lines) {
        Cell top = log;
        for (int up = 0; up < TREE_LOGS / 2; up++) {
            Cell over = top.up();
            if (!world.inLoadedChunk(over.x(), over.y(), over.z())) break;
            boolean leaves = world.leaves(over.x(), over.y(), over.z());
            if (!leaves && !world.log(over.x(), over.y(), over.z())) break;
            top = over;
        }
        if (top.equals(log)) return false; // A lone log, looked at by its faces already.
        double reach = HORIZONTAL_RADIUS + 8;
        if (fromMiddle(top, eye) > reach * reach) return false;
        lines[0]--;
        Cell hit = world.ray(eye[0], eye[1], eye[2], top.x() + 0.5, top.y() + 0.5, top.z() + 0.5, false);
        return hit == null || manhattan(hit, top) <= 3 && (world.leaves(hit.x(), hit.y(), hit.z()) || world.log(hit.x(), hit.y(), hit.z()));
    }

    /** A log seen, and with it the logs that touch it, on to the end of its tree: those with a face open, as the sweep keeps them. */
    private void treeSeen(SightWorld world, Cell log) {
        var reached = new java.util.LinkedHashSet<Cell>(List.of(log));
        var next = new ArrayDeque<Cell>(reached);
        remember(Kind.LOG, log);
        while (!next.isEmpty()) {
            Cell at = next.poll();
            for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                Cell near = at.add(dx, dy, dz);
                if (reached.size() >= TREE_LOGS || reached.contains(near) || !world.inLoadedChunk(near.x(), near.y(), near.z()) || !world.log(near.x(), near.y(), near.z())) continue;
                reached.add(near);
                next.add(near);
                if (exposed(world, near, Kind.LOG)) remember(Kind.LOG, near);
            }
        }
    }

    /**
     * A close look at one place, as a player looks over something it has come to: every block of {@code kind} within
     * {@code radius} (and {@code height} up and down) of {@code center} that the player can see from where it stands is
     * remembered now, wherever the sweep has got to. Bounded: a small box, and one sight line a block of the kind, or for one seen
     * {@link #byOpenFace} those of its faces.
     */
    public void look(SightWorld world, double[] eye, Cell center, int radius, int height, Kind kind) {
        for (int z = center.z() - radius; z <= center.z() + radius; z++) {
            for (int y = center.y() - height; y <= center.y() + height; y++) {
                for (int x = center.x() - radius; x <= center.x() + radius; x++) {
                    Cell pos = new Cell(x, y, z);
                    if (!world.inLoadedChunk(x, y, z) || world.kind(x, y, z) != kind || !exposed(world, pos, kind)) continue;
                    if (byOpenFace(kind) ? faceSeen(world, eye, pos, kind, new int[1]) : !needsSight(kind) || visible(world, eye, pos)) remember(kind, pos);
                }
            }
        }
    }

    /**
     * Trees on the skyline: the nearest crown of leaves or top of a trunk the player can see from where it stands, over
     * loaded ground out to {@code radius} blocks, past its sweep's {@value #HORIZONTAL_RADIUS}, and a log of that tree,
     * which is remembered. Bounded: every third column, and one sight line a top for the eight nearest.
     */
    public Optional<Cell> treeInView(SightWorld world, double[] eye, Cell feet, int radius, Predicate<Cell> usable) {
        var tops = new ArrayList<Cell>();
        for (int dx = -radius; dx <= radius; dx += 3) {
            for (int dz = -radius; dz <= radius; dz += 3) {
                int square = dx * dx + dz * dz;
                if (square > radius * radius || square <= HORIZONTAL_RADIUS * HORIZONTAL_RADIUS) continue;
                int x = feet.x() + dx, z = feet.z() + dz;
                if (!world.columnLoaded(x >> 4, z >> 4)) continue;
                Cell top = new Cell(x, world.motionTop(x, z) - 1, z);
                if (world.leaves(top.x(), top.y(), top.z()) || world.log(top.x(), top.y(), top.z())) tops.add(top);
            }
        }
        tops.sort(Comparator.comparingDouble(p -> p.squaredDistance(feet)));
        for (int i = 0; i < Math.min(8, tops.size()); i++) {
            Cell top = tops.get(i);
            // Never across ground that is not loaded, which is not there to see and which a sight line would load (F-35m).
            if (!loadedAlong(world, eye[0], eye[2], top.x() + 0.5, top.z() + 0.5)) continue;
            // Seen if the sight line meets the tree itself, a leaf or log of its crown short of the top block.
            Cell hit = world.ray(eye[0], eye[1], eye[2], top.x() + 0.5, top.y() + 0.5, top.z() + 0.5, false);
            if (hit != null && !(manhattan(hit, top) <= 3
                    && (world.leaves(hit.x(), hit.y(), hit.z()) || world.log(hit.x(), hit.y(), hit.z())))) continue;
            Optional<Cell> log = logUnder(world, top);
            if (log.isPresent() && usable.test(log.get())) {
                remember(Kind.LOG, log.get());
                return log;
            }
        }
        return Optional.empty();
    }

    private static int manhattan(Cell a, Cell b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y()) + Math.abs(a.z() - b.z());
    }

    /** A log of the tree whose crown or trunk top is {@code top}: down its own column or one within two of it, eight deep. */
    private static Optional<Cell> logUnder(SightWorld world, Cell top) {
        for (int dy = 0; dy <= 8; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    Cell at = top.add(dx, -dy, dz);
                    if (world.inLoadedChunk(at.x(), at.y(), at.z()) && world.log(at.x(), at.y(), at.z())) return Optional.of(at);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Where a player stands to chop {@code log}: on solid ground under its trunk, at most {@link #TRUNK_REACH} blocks
     * below it, through the trunk or the cells where its lower logs were cut. Nothing for logs held up by leaves, or
     * hanging higher, which would need a pillar, or for a column of logs built into something ({@link #builtIn}).
     */
    public static Optional<Cell> trunkFoot(SightWorld world, Cell log) {
        if (builtIn(world, log)) return Optional.empty();
        Cell below = log.down();
        for (int depth = 1; depth <= TRUNK_REACH + 1; depth++, below = below.down()) {
            // The rest of a trunk whose bottom logs were cut is still chopped from the ground beneath it.
            if (world.air(below.x(), below.y(), below.z())) continue;
            if (world.log(below.x(), below.y(), below.z())) {
                if (builtIn(world, below)) return Optional.empty();
                continue;
            }
            return !world.collisionEmpty(below.x(), below.y(), below.z()) && !world.leaves(below.x(), below.y(), below.z())
                    ? Optional.of(below.up()) : Optional.empty();
        }
        return Optional.empty();
    }

    /** A log beside something built: a cabin's post, not a tree. */
    public static boolean builtIn(SightWorld world, Cell log) {
        for (Side side : Side.ARRAY) {
            int nx = log.x() + side.dx, ny = log.y() + side.dy, nz = log.z() + side.dz;
            if (!world.columnLoaded(nx >> 4, nz >> 4)) continue;
            if (world.built(nx, ny, nz)) return true;
        }
        return false;
    }

    private void nextSection() {
        cursor++;
        index = 0;
    }

    /** Completed sweeps of the surroundings so far; a new one starts around wherever the player then is. */
    public int sweeps() { return sweeps; }

    private void rebuildSweep(Cell feet) {
        if (!sweep.isEmpty()) sweeps++;
        sweep.clear();
        cursor = 0;
        index = 0;
        int cx = feet.x() >> 4, cy = feet.y() >> 4, cz = feet.z() >> 4;
        int horizontal = HORIZONTAL_RADIUS >> 4;
        int vertical = Math.max(1, VERTICAL_RADIUS >> 4);
        for (int dy = -vertical; dy <= vertical; dy++) {
            for (int dx = -horizontal; dx <= horizontal; dx++) {
                for (int dz = -horizontal; dz <= horizontal; dz++) {
                    sweep.add(new int[] {cx + dx, cy + dy, cz + dz});
                }
            }
        }
        // Nearest sections first, so fresh surroundings are known quickly.
        sweep.sort((a, b) -> Integer.compare(distance(a, cx, cy, cz), distance(b, cx, cy, cz)));
    }

    private static int distance(int[] a, int cx, int cy, int cz) {
        int dx = a[0] - cx, dy = a[1] - cy, dz = a[2] - cz;
        return dx * dx + dy * dy * 2 + dz * dz;
    }

    /**
     * Whether a face of the block is one a player sees: beside air or a block that is not an opaque full cube, and not
     * under a fluid; for water and lava, only beside air. Obsidian under water shows, as it forms under the water poured.
     */
    public static boolean exposed(SightWorld world, Cell pos, Kind kind) {
        return exposed(world, pos.x(), pos.y(), pos.z(), kind);
    }

    private static boolean exposed(SightWorld world, int px, int py, int pz, Kind kind) {
        boolean fluidKind = kind == Kind.WATER || kind == Kind.LAVA;
        for (Side side : Side.ARRAY) {
            int x = px + side.dx, y = py + side.dy, z = pz + side.dz;
            if (!world.inLoadedChunk(x, y, z)) continue;
            if (fluidKind) {
                if (world.air(x, y, z)) return true;
                continue;
            }
            // A face under water is not a face a walking player can work from, except obsidian, which forms
            // under the water poured to make it. The side read once (M-06k10): in the shipped configuration's
            // spark read on main af18c3c6 the sweep's fluid checks here were 10.2% of the ticks over 50 ms.
            int face = world.face(x, y, z);
            if (face == SightWorld.FACE_WATER && kind == Kind.OBSIDIAN) return true;
            if (face == SightWorld.FACE_AIR || face == SightWorld.FACE_OPEN) return true;
        }
        return false;
    }

    /**
     * Whether its eyes reach the block at one of its open faces (F-22c215), within the sweep's reach and eight more: a face {@link #exposed} counts, turned
     * toward the eyes, a line to its middle and, met by something else, to four points near its corners. Water is seen through, as obsidian under the water
     * poured on it shows. {@code lines[0]} is counted down once a line; a block begun is looked at whole, so it can end a few below nothing.
     */
    public static boolean faceSeen(SightWorld world, double[] eye, Cell pos, Kind kind, int[] lines) {
        int px = pos.x(), py = pos.y(), pz = pos.z();
        double cx = px + 0.5, cy = py + 0.5, cz = pz + 0.5;
        double ex = eye[0] - cx, ey = eye[1] - cy, ez = eye[2] - cz, reach = HORIZONTAL_RADIUS + 8;
        if (ex * ex + ey * ey + ez * ez > reach * reach) return false;
        int open = 0;
        for (Side side : Side.ARRAY) {
            int ox = side.dx, oy = side.dy, oz = side.dz;
            int nx = px + ox, ny = py + oy, nz = pz + oz;
            if (ex * ox + ey * oy + ez * oz <= 0.5 || !world.inLoadedChunk(nx, ny, nz)) continue; // From behind that face, or not there.
            int face = world.face(nx, ny, nz);
            if (face == SightWorld.FACE_AIR || face == SightWorld.FACE_OPEN || face == SightWorld.FACE_WATER && kind == Kind.OBSIDIAN) open |= 1 << side.ordinal();
        }
        for (int point = 0; open != 0 && point < 5; point++) {
            double a = point == 0 ? 0 : point < 3 ? 0.4 : -0.4, b = point == 0 ? 0 : point % 2 == 0 ? 0.4 : -0.4;
            for (Side side : Side.ARRAY) {
                if ((open & 1 << side.ordinal()) == 0) continue;
                int ox = side.dx, oy = side.dy, oz = side.dz;
                lines[0]--;
                Cell hit = world.ray(eye[0], eye[1], eye[2], cx + (ox != 0 ? ox * 0.499 : a), cy + (oy != 0 ? oy * 0.499 : ox != 0 ? a : b), cz + (oz != 0 ? oz * 0.499 : b), false);
                if (hit == null || hit.equals(pos)) return true;
            }
        }
        return false;
    }

    /** Whether a sight line from the eyes reaches the block, within the sweep's reach and eight more. */
    public static boolean visible(SightWorld world, double[] eye, Cell pos) {
        double cx = pos.x() + 0.5, cy = pos.y() + 0.5, cz = pos.z() + 0.5;
        double dx = cx - eye[0], dy = cy - eye[1], dz = cz - eye[2];
        if (dx * dx + dy * dy + dz * dz > (HORIZONTAL_RADIUS + 8) * (HORIZONTAL_RADIUS + 8)) return false;
        if (sees(world, eye, cx, cy, cz, pos)) return true;
        // A pool set into the floor shows only its surface: from a few blocks away the ray to its centre meets the
        // floor's edge, while a player plainly sees the lava or water. Look at the surface too.
        if (world.fluidEmpty(pos.x(), pos.y(), pos.z())) return false;
        float height = world.fluidHeight(pos.x(), pos.y(), pos.z());
        return sees(world, eye, pos.x() + 0.5, pos.y() + Math.max(0.1, height - 0.05), pos.z() + 0.5, pos);
    }

    /**
     * In plain terms: whether its eyes reach a block, however far off, over ground that is there to look at. Every
     * stretch of ground the sight line crosses must be loaded; a stretch that is not was never seen, and nothing here
     * loads one.
     *
     * Technical: F-35m. Every chunk column the line's ground track crosses is checked loaded (a walk of the chunk grid
     * along it) before the one sight line, which aims at the block's top face, a thousandth inside it (so a line along
     * flat ground does not meet the ground before it), and counts only if it meets the block itself or nothing. Water is
     * seen through, as a swimmer with its eyes under the surface still sees, and a water top is seen when the line ends
     * at its surface unmet. No distance cap: the callers bound how many they ask.
     */
    public static boolean seenFrom(SightWorld world, double[] eye, Cell pos) {
        double px = pos.x() + 0.5, py = pos.y() + 0.999, pz = pos.z() + 0.5;
        if (!loadedAlong(world, eye[0], eye[2], px, pz)) return false;
        Cell hit = world.ray(eye[0], eye[1], eye[2], px, py, pz, false);
        return hit == null || hit.equals(pos);
    }

    /**
     * In plain terms: the top of a far column, if it can see that top from where it stands; nothing if it cannot, if the
     * column's ground is not there to look at, or if its sight line crosses ground that is not.
     *
     * Technical: F-35m. {@code aim} (the column's top as the world keys it, the first block over the top) is asked only of
     * a column whose ground and whose way from the eyes are loaded, and only to choose the one block the sight line goes
     * to: when {@link #seenFrom} fails, nothing from that column is returned or kept.
     */
    public static Optional<Cell> seenTop(SightWorld world, double[] eye, int x, int z, java.util.function.IntBinaryOperator aim) {
        if (!world.columnLoaded(x >> 4, z >> 4)) return Optional.empty();
        if (!loadedAlong(world, eye[0], eye[2], x + 0.5, z + 0.5)) return Optional.empty();
        Cell top = new Cell(x, aim.applyAsInt(x, z) - 1, z);
        Cell hit = world.ray(eye[0], eye[1], eye[2], top.x() + 0.5, top.y() + 0.999, top.z() + 0.5, false);
        return hit == null || hit.equals(top) ? Optional.of(top) : Optional.empty();
    }

    /**
     * In plain terms: the first of the places, in order, that is what it looks for and that it can see from where it
     * stands. Whether a place is what it looks for is asked first only to spare sight lines: a place that is not could
     * never be the answer, so the answer is the one a sight line to every place in turn would give.
     *
     * Technical: F-35m. Equal to the first {@code c} in {@code candidates} with {@code seenFrom(world, eye, c) &&
     * answer.test(c)} while the sight lines last: {@code answer} must be a property of the place alone (not of the order,
     * nor of other places), so testing it before the sight line only skips places that could not win. {@code rays[0]} is
     * the sight lines left, spent one a cast; when it runs out, nothing further is seen (fewer casts than the
     * unfiltered search, so it runs out no sooner).
     */
    public static Optional<Cell> firstSeen(SightWorld world, double[] eye, List<Cell> candidates, Predicate<Cell> answer, int[] rays) {
        for (Cell c : candidates) {
            if (rays[0] <= 0) return Optional.empty();
            if (!answer.test(c)) continue;
            double px = c.x() + 0.5, py = c.y() + 0.999, pz = c.z() + 0.5;
            if (!loadedAlong(world, eye[0], eye[2], px, pz)) continue;
            rays[0]--;
            Cell hit = world.ray(eye[0], eye[1], eye[2], px, py, pz, false);
            if (hit == null || hit.equals(c)) return Optional.of(c);
        }
        return Optional.empty();
    }

    /** Every chunk column the straight ground track from (ax, az) to (bx, bz) crosses is loaded: the chunk grid walked along it. */
    public static boolean loadedAlong(SightWorld world, double ax, double az, double bx, double bz) {
        return loadedPart(world, ax, az, bx, bz) >= 1;
    }

    /**
     * How much of that track is over loaded ground from its beginning on, 0 to 1: up to where it enters the first chunk column that is
     * not loaded (F-25c4eo2). A look along that part loads nothing, and what it meets there it sees.
     */
    public static double loadedPart(SightWorld world, double ax, double az, double bx, double bz) {
        int cx = (int) Math.floor(ax / 16), cz = (int) Math.floor(az / 16);
        int ex = (int) Math.floor(bx / 16), ez = (int) Math.floor(bz / 16);
        double dx = bx - ax, dz = bz - az;
        int sx = Integer.signum(ex - cx), sz = Integer.signum(ez - cz);
        double tx = sx == 0 ? Double.MAX_VALUE : ((sx > 0 ? (cx + 1) * 16.0 : cx * 16.0) - ax) / dx;
        double tz = sz == 0 ? Double.MAX_VALUE : ((sz > 0 ? (cz + 1) * 16.0 : cz * 16.0) - az) / dz;
        double stepX = sx == 0 ? 0 : 16.0 / Math.abs(dx), stepZ = sz == 0 ? 0 : 16.0 / Math.abs(dz);
        double entered = 0;
        for (int guard = 0; guard < 4096; guard++) {
            if (!world.columnLoaded(cx, cz)) return Math.min(entered, SHORT_OF_ALL); // Its end on that column's own edge is in it.
            if (cx == ex && cz == ez) return 1;
            entered = Math.min(tx, tz);
            if (tx == tz) {
                // Through a corner the line touches both neighbours: both must be loaded.
                if (!world.columnLoaded(cx + sx, cz) || !world.columnLoaded(cx, cz + sz)) return Math.min(entered, SHORT_OF_ALL);
                cx += sx; cz += sz; tx += stepX; tz += stepZ;
            } else if (tx < tz) {
                cx += sx; tx += stepX;
            } else {
                cz += sz; tz += stepZ;
            }
        }
        return Math.min(entered, SHORT_OF_ALL);
    }

    private static final double SHORT_OF_ALL = Math.nextDown(1.0);

    private static boolean sees(SightWorld world, double[] eye, double px, double py, double pz, Cell pos) {
        Cell hit = world.ray(eye[0], eye[1], eye[2], px, py, pz, true);
        return hit == null || hit.equals(pos);
    }

    /** Listens for each block of a kind remembered for the first time. */
    public void onFirstSight(BiConsumer<Kind, Cell> listener) { firstSight = listener; }

    /** Why a memory was let go (F-22c135j1): the only three ways a remembered block is forgotten. */
    public enum Forgot {
        /** The player broke or placed there itself: its own act, not a read from afar. */
        OWN_EDIT,
        /** A sight line from its eyes reached the cell and found it changed: a check of a chosen answer. */
        SEEN,
        /** It came within reach of the cell and found it changed: a walk that arrived on a ghost. */
        REACHED
    }

    /** Told of each memory forgotten, and why (F-22c135j1). */
    public interface ForgetListener {
        void forgot(Kind kind, Cell pos, Forgot why);
    }

    private ForgetListener forgotten;

    /** Listens for each memory forgotten, with its reason (F-22c135j1). */
    public void onForgotten(ForgetListener listener) { forgotten = listener; }

    /** How near its feet a changed memory is found on arrival: the box a scan checks round them, every scan. */
    public static final int REACH = 2;
    /** How many chosen answers one query checks by sight before it answers from memory unchecked. */
    private static final int ANSWER_CHECKS = 8;
    /** Its eyes as it last looked round: for the check of a chosen answer. */
    private double[] lastEye;

    /**
     * The player's own break or place at {@code pos} (F-22c135j1): what it remembered there, and any cave floor that cell
     * made or held, no longer as the world now has it, forgotten. Its own act, not a read from afar.
     */
    public void edited(SightWorld world, Cell pos) {
        for (Kind kind : Kind.values()) {
            if (kind == Kind.CAVE) continue;
            Cell at = known.get(kind).get(pos.asLong());
            if (at != null && !still(world, kind, at)) drop(kind, pos.asLong(), Forgot.OWN_EDIT);
        }
        for (int dy = -1; dy <= 2; dy++) caveGone(world, new Cell(pos.x(), pos.y() + dy, pos.z()), Forgot.OWN_EDIT);
        // What it put there itself, or laid bare beside the cell it opened, it has seen (F-22c215).
        ownSeen(world, pos);
        if (world.inLoadedChunk(pos.x(), pos.y(), pos.z()) && !world.opaqueFullCube(pos.x(), pos.y(), pos.z())) for (Side side : Side.ARRAY) ownSeen(world, pos.offset(side));
    }

    private void ownSeen(SightWorld world, Cell at) {
        if (!world.inLoadedChunk(at.x(), at.y(), at.z())) return;
        Kind kind = world.kind(at.x(), at.y(), at.z());
        if (kind != null && byOpenFace(kind) && exposed(world, at, kind)) remember(kind, at);
    }

    /** A remembered cave floor at {@code floor}, no longer one, forgotten. */
    private void caveGone(SightWorld world, Cell floor, Forgot why) {
        long key = cell(floor);
        Cell at = known.get(Kind.CAVE).get(key);
        if (at != null && at.equals(floor) && !still(world, Kind.CAVE, at)) drop(Kind.CAVE, key, why);
    }

    /** The kinds kept by block, not by cave cell: walked by arrival without an array a cell (F-22c135j1). */
    private static final Kind[] CELL_KINDS = java.util.Arrays.stream(Kind.values()).filter(k -> k != Kind.CAVE).toArray(Kind[]::new);

    /** The keys of the arrival box, reused each scan. */
    private final long[] boxKeys = new long[(2 * REACH + 1) * (2 * REACH + 2) * (2 * REACH + 1)];

    /**
     * Arrival (F-22c135j1): each remembered cell within {@value #REACH} of its feet (two more above), changed, forgotten.
     * The box's keys are made once a scan and each kind's memory looked up by them; a cave, kept one a cell of four, by the
     * few cells of four the box spans. Nothing outside the box is read.
     */
    private void reached(SightWorld world, Cell feet) {
        int x0 = feet.x() - REACH, x1 = feet.x() + REACH, y0 = feet.y() - REACH, y1 = feet.y() + REACH + 1, z0 = feet.z() - REACH, z1 = feet.z() + REACH;
        // The box's keys, once a scan, then each kind's memory looked up by them.
        int n = 0;
        for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) boxKeys[n++] = Cell.asLong(x, y, z);
        for (Kind kind : CELL_KINDS) {
            var map = known.get(kind);
            if (map.isEmpty()) continue;
            for (int i = 0; i < n; i++) {
                Cell at = map.get(boxKeys[i]);
                if (at != null && world.inLoadedChunk(at.x(), at.y(), at.z()) && !still(world, kind, at)) drop(kind, boxKeys[i], Forgot.REACHED);
            }
        }
        // Caves are kept one a cell of four: the few cells the box spans, each its one floor, if that floor is in the box.
        var caves = known.get(Kind.CAVE);
        if (caves.isEmpty()) return;
        for (int cy = y0 >> 2; cy <= y1 >> 2; cy++) for (int cz = z0 >> 2; cz <= z1 >> 2; cz++) for (int cx = x0 >> 2; cx <= x1 >> 2; cx++) {
            long key = Cell.asLong(cx, cy, cz);
            Cell floor = caves.get(key);
            if (floor == null || floor.x() < x0 || floor.x() > x1 || floor.y() < y0 || floor.y() > y1 || floor.z() < z0 || floor.z() > z1) continue;
            if (world.inLoadedChunk(floor.x(), floor.y(), floor.z()) && !still(world, Kind.CAVE, floor)) drop(Kind.CAVE, key, Forgot.REACHED);
        }
    }

    private void drop(Kind kind, long key, Forgot why) {
        Cell gone = known.get(kind).remove(key);
        if (gone != null && forgotten != null) forgotten.forgot(kind, gone, why);
    }

    /**
     * A chosen answer checked (F-22c135j1): in a sight line from its eyes as it last looked round, and changed, it is
     * forgotten and false returned; otherwise it stands as remembered, true. Nothing out of its sight is read; nearness
     * alone is not a sight of it (a wall between is a wall).
     */
    private boolean stands(SightWorld world, Kind kind, long key, Cell pos) {
        if (!world.inLoadedChunk(pos.x(), pos.y(), pos.z()) || still(world, kind, pos)) return true;
        if (lastEye != null && visible(world, lastEye, pos)) {
            drop(kind, key, Forgot.SEEN);
            return false;
        }
        // Changed out of its sight: kept, and answered. The rule before F-22c135j1 pruned it here, unseen.
        if (keptUnseen != null) keptUnseen.forgot(kind, pos, null);
        return true;
    }

    private ForgetListener keptUnseen;

    /**
     * Told of each chosen answer kept though it has changed, out of its sight (F-22c135j1, log only): the silent path, a
     * ghost answered where the rule before pruned it. The listener's reason is null. Reads nothing more than the check does.
     */
    public void onKeptUnseen(ForgetListener listener) { keptUnseen = listener; }

    public void remember(Kind kind, Cell pos) {
        // Water it saw, by column, past the cap on blocks of a kind: a sea fills that cap long before it has looked round.
        if (kind == Kind.WATER) {
            long column = column(pos.x(), pos.z());
            waterColumns.remove(column);
            waterColumns.add(column);
            if (waterColumns.size() > WATER_COLUMNS) waterColumns.remove(waterColumns.iterator().next());
        }
        var map = known.get(kind);
        long key = kind == Kind.CAVE ? cell(pos) : pos.asLong();
        // Full: the farthest of the kind from where it last looked round go, so what is beside it now is known. Refusing
        // the new one instead, a player who had walked through a jungle knew 2,000 logs it had left behind and none of
        // the trunks five blocks off ("0 known" with 42 to 82 logs within 8, recap-factions110-b663fb5).
        if (map.size() >= MAX_PER_KIND && !map.containsKey(key)) evictFarthest(map, center != null ? center : pos);
        if (map.put(key, pos) == null && firstSight != null) firstSight.accept(kind, pos);
    }

    /** Where it last looked round from: the far ones are measured from here when a kind is full. */
    private Cell center;

    /** For tests: where it last looked round from, as a scan sets it. */
    public void centerAt(Cell at) { center = at; }

    public static int maxPerKind() { return MAX_PER_KIND; }

    private static void evictFarthest(LongObjMap<Cell> map, Cell from) {
        long[] ks = map.keys();
        Object[] vs = map.values();
        boolean[] us = map.used();
        var entries = new ArrayList<long[]>(map.size());
        for (int i = 0; i < us.length; i++) {
            if (us[i]) entries.add(new long[] {ks[i], distanceSquared((Cell) vs[i], from)});
        }
        entries.sort((a, b) -> {
            int cmp = Long.compare(b[1], a[1]);
            return cmp != 0 ? cmp : Long.compare(a[0], b[0]);
        });
        for (int i = 0; i < EVICT && i < entries.size(); i++) map.remove(entries.get(i)[0]);
    }

    private static long distanceSquared(Cell a, Cell b) {
        long dx = a.x() - b.x(), dy = a.y() - b.y(), dz = a.z() - b.z();
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * F-30d: a block of a kind it saw before this start, as its atlas kept it, remembered again without telling the
     * listener (it has it already). Checked against the world before any use, as everything remembered is.
     */
    public void recall(Kind kind, Cell pos) {
        var map = known.get(kind);
        long key = kind == Kind.CAVE ? cell(pos) : pos.asLong();
        if (map.size() >= MAX_PER_KIND && !map.containsKey(key)) return;
        map.putIfAbsent(key, pos);
    }

    /**
     * Whether a walk from {@code from} to {@code to} would end in open water it saw (F-35j). Within its sight
     * ({@value #HORIZONTAL_RADIUS} blocks), every column within two of the end is still water open to the air that it saw;
     * beyond, the last {@code run} columns along the line out to the edge of its sight are. Nothing is read from the world:
     * a column it has not seen is not water to it, and land seen beyond a strait breaks the run, so a crossing to land it
     * can see is not open water.
     */
    public boolean seenOpenWaterToward(Cell from, Cell to, int run) {
        double dx = to.x() - from.x(), dz = to.z() - from.z();
        double far = Math.hypot(dx, dz);
        if (far <= HORIZONTAL_RADIUS) {
            for (int ox = -2; ox <= 2; ox++) for (int oz = -2; oz <= 2; oz++) {
                if (!waterColumns.contains(column(to.x() + ox, to.z() + oz))) return false;
            }
            return true;
        }
        for (int i = HORIZONTAL_RADIUS - run + 1; i <= HORIZONTAL_RADIUS; i++) {
            int x = (int) Math.floor(from.x() + 0.5 + dx * i / far), z = (int) Math.floor(from.z() + 0.5 + dz * i / far);
            if (!waterColumns.contains(column(x, z))) return false;
        }
        return true;
    }

    /** Whether the column at {@code x}, {@code z} is water it saw (F-25c4do1); nothing is read from the world. */
    public boolean seenWaterColumn(int x, int z) { return waterColumns.contains(column(x, z)); }

    /**
     * Where {@link #seenOpenWaterToward} first finds a column it has not seen as water, as {x, z}, or null when every
     * column it looks at is water it saw (M-06m1, for fixtures' logs): its memory keeps water columns only, so "not seen
     * as water" is all it can say of that column, seen as something else or not seen at all.
     */
    public int[] waterLookBreak(Cell from, Cell to, int run) {
        double dx = to.x() - from.x(), dz = to.z() - from.z();
        double far = Math.hypot(dx, dz);
        if (far <= HORIZONTAL_RADIUS) {
            for (int ox = -2; ox <= 2; ox++) for (int oz = -2; oz <= 2; oz++) {
                if (!waterColumns.contains(column(to.x() + ox, to.z() + oz))) return new int[] {to.x() + ox, to.z() + oz};
            }
            return null;
        }
        for (int i = HORIZONTAL_RADIUS - run + 1; i <= HORIZONTAL_RADIUS; i++) {
            int x = (int) Math.floor(from.x() + 0.5 + dx * i / far), z = (int) Math.floor(from.z() + 0.5 + dz * i / far);
            if (!waterColumns.contains(column(x, z))) return new int[] {x, z};
        }
        return null;
    }

    public void forget(Cell pos) {
        for (var map : known.values()) map.remove(pos.asLong());
        known.get(Kind.CAVE).remove(cell(pos));
    }

    /** Still what it was remembered as: the same kind of block, or for a cave, still a cave floor. */
    private static boolean still(SightWorld world, Kind kind, Cell pos) {
        return kind == Kind.CAVE ? caveFloor(world, pos) : world.kind(pos.x(), pos.y(), pos.z()) == kind;
    }

    public int count(Kind kind) { return known.get(kind).size(); }

    /** Whether it remembers a block of {@code kind} at {@code pos}: from memory alone, nothing read from the world (F-25c6n8). */
    public boolean knows(Kind kind, Cell pos) { return known.get(kind).containsKey(kind == Kind.CAVE ? cell(pos) : pos.asLong()); }

    /**
     * Nearest remembered block of a kind that the caller's filter takes, answered from memory (F-22c135j1): the chosen one
     * checked only by a sight line, and forgotten if seen changed; one changed out of its sight is still its answer, to be
     * found gone on arrival (within {@value #REACH} of its feet) or seen gone as it comes.
     */
    public Optional<Cell> nearest(SightWorld world, Kind kind, Cell from, Predicate<Cell> filter) {
        return best(world, kind, pos -> pos.squaredDistance(from), filter);
    }

    public List<Cell> all(Kind kind) { return known.get(kind).copyValues(); }

    /** Lowest-scoring remembered block of a kind that the caller's filter takes, answered as {@link #nearest} is. */
    public Optional<Cell> best(SightWorld world, Kind kind, ToDoubleFunction<Cell> score, Predicate<Cell> filter) {
        LongObjMap<Cell> map = known.get(kind);
        for (int check = 0; ; check++) {
            long bestKey = 0;
            Cell best = null;
            double bestScore = Double.MAX_VALUE;
            long[] ks = map.keys();
            Object[] vs = map.values();
            boolean[] us = map.used();
            for (int i = 0; i < us.length; i++) {
                if (!us[i]) continue;
                Cell pos = (Cell) vs[i];
                double value = score.applyAsDouble(pos);
                long key = ks[i];
                if ((value < bestScore || (value == bestScore && (best == null || Long.compare(key, bestKey) < 0))) && filter.test(pos)) {
                    bestScore = value;
                    best = pos;
                    bestKey = key;
                }
            }
            if (best != null && check >= ANSWER_CHECKS) {
                // Its checks spent: answered unchecked. Changed, it is a ghost answered, said as one (log only, F-22c135j1).
                if (keptUnseen != null && world.inLoadedChunk(best.x(), best.y(), best.z()) && !still(world, kind, best)) keptUnseen.forgot(kind, best, null);
                return Optional.of(best);
            }
            if (best == null || stands(world, kind, bestKey, best)) return Optional.ofNullable(best);
        }
    }

    /**
     * In plain terms: the tops of the columns a player has seen, kept as it saw them, so that it chooses where to build
     * only on ground it has looked at. A top is kept only when a sight line from its eyes reached it; seen again changed,
     * the new one replaces the old; when full, the columns farthest from where it last looked go first.
     *
     * Technical: F-35m1. Bounded per player ({@link #capacity}), immutable {@link Top} values, a version that grows with
     * every top added or changed (for a caller's cache), and a sweep that casts at most a given number of sight lines a call,
     * spiralling out from where the player stands so that the ground nearest it is seen first. Not persisted.
     */
    public static final class SeenColumns {
        /** A seen column's top: its block's height, and what the caller made of it when it was seen. */
        public record Top(int x, int y, int z, boolean firm, int open, boolean water) { }

        /** What a caller makes of a seen top block: its column as the caller's rules read it. */
        public interface Describe {
            Top at(Cell top);
        }

        private final int capacity;
        private final HashMap<Long, Top> tops = new HashMap<>();
        private int centerX, centerZ;
        private long version;
        /** Where the sweep's spiral is, from the cell it last started from. */
        private int cursor, fromX = Integer.MIN_VALUE, fromZ = Integer.MIN_VALUE;

        public SeenColumns(int capacity) {
            if (capacity < 1) throw new IllegalArgumentException("capacity");
            this.capacity = capacity;
        }

        public int capacity() { return capacity; }

        public int size() { return tops.size(); }

        /** Grows with every top added or changed: a caller's cache of what it chose from these tops is stale once it has. */
        public long version() { return version; }

        public Optional<Top> get(int x, int z) {
            return Optional.ofNullable(tops.get(key(x, z)));
        }

        /** Forgets every top: another dimension, another world. */
        public void reset() {
            tops.clear();
            cursor = 0;
            fromX = fromZ = Integer.MIN_VALUE;
            version++;
        }

        /** Keeps {@code top}, replacing what it held for that column if that differs; the farthest from the last look go when full. */
        public void put(Top top) {
            long k = key(top.x(), top.z());
            Top was = tops.put(k, top);
            if (top.equals(was)) return;
            version++;
            if (tops.size() > capacity) evict();
        }

        /**
         * Casts at most {@code rays} sight lines from {@code eye} to the columns round ({@code x}, {@code z}) within
         * {@code radius}, in a square spiral out from there, taken up where the last call left off; each column whose top it
         * sees is described and kept. Returns the sight lines cast.
         */
        public int sweep(SightWorld world, double[] eye, int x, int z, int radius, int rays, java.util.function.IntBinaryOperator aim, Describe describe) {
            if (x != fromX || z != fromZ) {
                // Moved: the spiral starts again from its new place, the nearest ground first.
                fromX = x;
                fromZ = z;
                cursor = 0;
            }
            centerX = x;
            centerZ = z;
            int side = 2 * radius + 1, cells = side * side, cast = 0;
            for (int n = 0; n < cells && cast < rays; n++) {
                int[] at = spiral(cursor);
                cursor = (cursor + 1) % cells;
                int cx = x + at[0], cz = z + at[1];
                if (!world.columnLoaded(cx >> 4, cz >> 4)) continue;
                cast++;
                seenTop(world, eye, cx, cz, aim).ifPresent(top -> put(describe.at(top)));
            }
            return cast;
        }

        private void evict() {
            int drop = Math.max(1, capacity / 10);
            var far = new ArrayList<>(tops.values());
            far.sort(Comparator.comparingLong((Top t) -> -((long) (t.x() - centerX) * (t.x() - centerX) + (long) (t.z() - centerZ) * (t.z() - centerZ))));
            for (int i = 0; i < drop && i < far.size(); i++) tops.remove(key(far.get(i).x(), far.get(i).z()));
        }

        private static long key(int x, int z) {
            return ((long) x << 32) ^ (z & 0xffffffffL);
        }

        /** The {@code n}th cell of a square spiral out from (0, 0): 0 is the centre, then ring after ring. */
        static int[] spiral(int n) {
            if (n == 0) return new int[] {0, 0};
            int ring = (int) Math.ceil((Math.sqrt(n + 1) - 1) / 2);
            int side = 2 * ring, start = (2 * ring - 1) * (2 * ring - 1);
            int k = n - start, leg = k / side, along = k % side;
            return switch (leg) {
                case 0 -> new int[] {ring, -ring + 1 + along};
                case 1 -> new int[] {ring - 1 - along, ring};
                case 2 -> new int[] {-ring, ring - 1 - along};
                default -> new int[] {-ring + 1 + along, -ring};
            };
        }
    }
}
