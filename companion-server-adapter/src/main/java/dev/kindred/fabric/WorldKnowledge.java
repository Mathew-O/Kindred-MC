package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.Sight;
import dev.kindred.core.route.SightWorld;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.chunk.ChunkSection;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * What one AI player has seen of the world near it. Blocks are remembered only when exposed to open air
 * within a bounded radius, and ores and fluids additionally only when a line of sight from the player's eyes
 * reaches them, so the player plans from what it could see rather than from hidden world data. Cave floor it
 * has seen (a dim, two-high space over stone) is remembered as places to explore, one per 4×4×4 block cell.
 */
final class WorldKnowledge {
    enum Kind {
        LOG, STONE, COAL_ORE, IRON_ORE, DIAMOND_ORE, GRAVEL, WATER, LAVA, CRAFTING_TABLE, FURNACE, OBSIDIAN, CAVE, LEAVES,
        /** A Nether fortress's bricks, fences or stairs. */
        NETHER_BRICK,
        /** A mob spawner (in a fortress, the blazes'). */
        SPAWNER,
        /** Warped nylium: a warped forest, where endermen gather. */
        WARPED,
        /** A lit portal's own block. */
        PORTAL,
        /** A stronghold's stone bricks (plain, mossy or cracked). */
        STONE_BRICK,
        /** An End portal frame. */
        END_PORTAL_FRAME,
        /** A cobweb (mineshafts, strongholds): string, broken with a sword. */
        COBWEB,
        /** Nether gold ore: gold nuggets, mined with any pickaxe (E-07e). */
        NETHER_GOLD_ORE,
        /** A chest, trapped chest or barrel: a structure's loot, if nobody has opened it (E-42). */
        CONTAINER,
        /** A block of gold, as ruined portals have: nine ingots, mined with an iron pickaxe (E-42). */
        GOLD_BLOCK,
        /**
         * Overworld gold ore, stone or deepslate: raw gold, mined with an iron pickaxe. Noticed as iron ore is, once a sight
         * line reaches an open face (F-25c6p8).
         */
        GOLD_ORE
    }

    static final int HORIZONTAL_RADIUS = Sight.HORIZONTAL_RADIUS;
    static final int VERTICAL_RADIUS = Sight.VERTICAL_RADIUS;
    private static final Kind[] KINDS = Kind.values();
    private static final Sight.Kind[] SIGHT_KINDS = new Sight.Kind[KINDS.length];
    static {
        for (Kind kind : KINDS) SIGHT_KINDS[kind.ordinal()] = Sight.Kind.valueOf(kind.name());
    }

    /** What it has seen and how it sees, the core's (F-35f); this class answers its world facts from the live world. */
    private final Sight sight = new Sight();
    /** The columns of still water it saw that it keeps, the core's (F-35j). */
    static final int WATER_COLUMNS = Sight.WATER_COLUMNS;
    private String dimension = "";

    /** Log only (F-22c215): how often it goes for a place never in its sight, by looks that lean on nothing of {@link #sight}'s own rule. */
    private final dev.kindred.core.route.SeenWatch watch = new dev.kindred.core.route.SeenWatch();
    private java.util.function.BiConsumer<Kind, BlockPos> firstSight;
    /** Its eyes as it last looked, null before; and whether what is remembered just now is by its own break or place. */
    private double[] watchedFrom;
    private boolean ownHand;

    WorldKnowledge() {
        sight.onFirstSight((kind, cell) -> {
            watch.noted(kind, cell, looking || ownHand ? watchedFrom : null, ownHand);
            if (firstSight != null) firstSight.accept(kind(kind), pos(cell));
        });
    }

    /** Whether it is looking just now: what is remembered at any other time was told it, or kept from before. */
    private boolean looking;

    private void looksFrom(ServerPlayerEntity player, Runnable look) {
        watchedFrom = eye(player);
        looking = true;
        try {
            look.run();
        } finally {
            looking = false;
        }
    }

    /** A step toward a place, or its break, begun (F-22c215, log only); nothing for any other label, and it changes nothing. */
    void watchBegun(ServerPlayerEntity player, String label) {
        var place = WATCHED.matcher(label);
        if (place.find()) {
            Kind kind = switch (place.group(1)) { case "gravel" -> Kind.GRAVEL; case "obsidian" -> Kind.OBSIDIAN; case "stone" -> Kind.STONE; default -> Kind.LOG; };
            watch.begun(sight(kind), new Cell(Integer.parseInt(place.group(2)), Integer.parseInt(place.group(3)), Integer.parseInt(place.group(4))), eye(player),
                    (eye, of, at) -> inPlainSight(player.getServerWorld(), player, new Vec3d(eye[0], eye[1], eye[2]), of, pos(at)));
        } else if (label.startsWith("Walk to the trees ")) {
            var told = TOLD.matcher(label);
            if (told.find()) watch.told(new Cell(Integer.parseInt(told.group(1)), Integer.parseInt(told.group(2)), Integer.parseInt(told.group(3))));
        }
    }

    /** The watch's sums as {@code goal} becomes what it is about, or empty (F-22c215). */
    Optional<String> watchSums(String goal) { return watch.sums(goal); }

    private static final java.util.regex.Pattern WATCHED = java.util.regex.Pattern.compile(
            "^(?:Walk to|Mine|Clear the way to|Walk under the|Walk to the foot of the trunk under the) (gravel|obsidian|stone|logs) at (-?\\d+), (-?\\d+), (-?\\d+)"),
            TOLD = java.util.regex.Pattern.compile(" found at (-?\\d+), (-?\\d+), (-?\\d+)");

    /** Whether a straight line from {@code eye} meets an open face of the block, at one of nine points, or for a log its tree. The watch's own look. */
    private static boolean inPlainSight(ServerWorld world, ServerPlayerEntity player, Vec3d eye, Sight.Kind kind, BlockPos at) {
        if (!Sight.loadedAlong(new WorldSight(world, player), eye.x, eye.z, at.getX() + 0.5, at.getZ() + 0.5)) return false;
        for (var side : net.minecraft.util.math.Direction.values()) {
            Vec3d out = Vec3d.of(side.getVector()), middle = Vec3d.ofCenter(at).add(out.multiply(0.49));
            if (eye.subtract(Vec3d.ofCenter(at)).dotProduct(out) <= 0.5 || world.getBlockState(at.offset(side)).isOpaqueFullCube(world, at.offset(side))) continue;
            for (double u : new double[] {0, -0.4, 0.4}) for (double v : new double[] {0, -0.4, 0.4}) {
                BlockHitResult hit = lineTo(world, player, eye, middle.add(switch (side.getAxis()) { case X -> new Vec3d(0, u, v); case Y -> new Vec3d(u, 0, v); case Z -> new Vec3d(u, v, 0); }));
                if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(at)) return true;
            }
        }
        if (kind != Sight.Kind.LOG) return false;
        // Its tree: the line to the log meets a log or leaves close by it, or one to its crown does, the top over the log or over a column within two of it.
        if (treeMet(world, player, eye, at)) return true;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (!world.isChunkLoaded(at.add(dx, 0, dz))) continue;
            BlockPos top = world.getTopPosition(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, at.add(dx, 0, dz)).down();
            if (top.getY() >= at.getY() && top.getY() - at.getY() <= 32 && treePart(world, top) && treeMet(world, player, eye, top)) return true;
        }
        return false;
    }

    private static boolean treeMet(ServerWorld world, ServerPlayerEntity player, Vec3d eye, BlockPos of) {
        BlockHitResult hit = lineTo(world, player, eye, Vec3d.ofCenter(of));
        return hit.getType() == HitResult.Type.MISS || treePart(world, hit.getBlockPos()) && hit.getBlockPos().getManhattanDistance(of) <= 4;
    }

    private static boolean treePart(ServerWorld world, BlockPos at) {
        var state = world.getBlockState(at);
        return state.isIn(BlockTags.LOGS) || state.isIn(BlockTags.LEAVES);
    }

    private static BlockHitResult lineTo(ServerWorld world, ServerPlayerEntity player, Vec3d eye, Vec3d to) {
        return world.raycast(new RaycastContext(eye, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
    }

    private static Sight.Kind sight(Kind kind) { return kind == null ? null : SIGHT_KINDS[kind.ordinal()]; }

    private static Kind kind(Sight.Kind kind) { return kind == null ? null : KINDS[kind.ordinal()]; }

    private static Cell cell(BlockPos pos) { return new Cell(pos.getX(), pos.getY(), pos.getZ()); }

    private static BlockPos pos(Cell cell) { return new BlockPos(cell.x(), cell.y(), cell.z()); }

    private static double[] eye(ServerPlayerEntity player) {
        Vec3d eye = player.getEyePos();
        return new double[] {eye.x, eye.y, eye.z};
    }

    static Kind classify(BlockState state) {
        if (state.isIn(BlockTags.LOGS)) return Kind.LOG;
        if (state.isIn(BlockTags.LEAVES)) return Kind.LEAVES;
        if (state.isOf(Blocks.STONE) || state.isOf(Blocks.COBBLESTONE) || state.isOf(Blocks.DEEPSLATE) || state.isOf(Blocks.COBBLED_DEEPSLATE)) return Kind.STONE;
        if (state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE)) return Kind.COAL_ORE;
        if (state.isOf(Blocks.IRON_ORE) || state.isOf(Blocks.DEEPSLATE_IRON_ORE)) return Kind.IRON_ORE;
        if (state.isOf(Blocks.DIAMOND_ORE) || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)) return Kind.DIAMOND_ORE;
        if (state.isOf(Blocks.GRAVEL)) return Kind.GRAVEL;
        if (state.isOf(Blocks.CRAFTING_TABLE)) return Kind.CRAFTING_TABLE;
        if (state.isOf(Blocks.FURNACE)) return Kind.FURNACE;
        if (state.isOf(Blocks.OBSIDIAN)) return Kind.OBSIDIAN;
        if (state.isOf(Blocks.NETHER_BRICKS) || state.isOf(Blocks.NETHER_BRICK_FENCE) || state.isOf(Blocks.NETHER_BRICK_STAIRS)) return Kind.NETHER_BRICK;
        if (state.isOf(Blocks.SPAWNER)) return Kind.SPAWNER;
        if (state.isOf(Blocks.WARPED_NYLIUM)) return Kind.WARPED;
        if (state.isOf(Blocks.NETHER_PORTAL)) return Kind.PORTAL;
        if (state.isOf(Blocks.STONE_BRICKS) || state.isOf(Blocks.MOSSY_STONE_BRICKS) || state.isOf(Blocks.CRACKED_STONE_BRICKS)) return Kind.STONE_BRICK;
        if (state.isOf(Blocks.END_PORTAL_FRAME)) return Kind.END_PORTAL_FRAME;
        if (state.isOf(Blocks.COBWEB)) return Kind.COBWEB;
        if (state.isOf(Blocks.NETHER_GOLD_ORE)) return Kind.NETHER_GOLD_ORE;
        if (state.isOf(Blocks.CHEST) || state.isOf(Blocks.TRAPPED_CHEST) || state.isOf(Blocks.BARREL)) return Kind.CONTAINER;
        if (state.isOf(Blocks.GOLD_BLOCK)) return Kind.GOLD_BLOCK;
        if (state.isOf(Blocks.GOLD_ORE) || state.isOf(Blocks.DEEPSLATE_GOLD_ORE)) return Kind.GOLD_ORE;
        var fluid = state.getFluidState();
        if (fluid.isStill() && fluid.isIn(FluidTags.WATER) && state.isOf(Blocks.WATER)) return Kind.WATER;
        if (fluid.isStill() && fluid.isIn(FluidTags.LAVA)) return Kind.LAVA;
        return null;
    }

    /**
     * A place a player could stand in a cave: two blocks of air over a stone floor, out of daylight (sky light
     * at most 7, so overhangs at a cave mouth count and open ground does not), or a ravine floor well below sea level.
     * Ground open to the sky, nothing above it in the heightmap, is never a cave floor, whatever its light says: sky light
     * reaches stone just set a few ticks late, more so on a busy server, and a wall's top read as a cave in the meantime
     * sent players on walks to it. The core's rule (F-35f).
     */
    static boolean caveFloor(ServerWorld world, BlockPos feet) {
        return Sight.caveFloor(new WorldSight(world, null), cell(feet));
    }

    /** Advances the incremental sweep around the player by a bounded amount of block reads (the core's, F-35f). */
    void scan(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        String dim = world.getRegistryKey().getValue().toString();
        if (!dim.equals(dimension)) {
            dimension = dim;
            sight.reset();
            watch.forgetPlaces();
        }
        looksFrom(player, () -> sight.scan(new WorldSight(world, player), eye(player), cell(player.getBlockPos())));
    }

    /**
     * A close look at one place, as a player looks over something it has come to: every block of {@code kind} within
     * {@code radius} (and {@code height} up and down) of {@code center} that the player can see from where it stands is
     * remembered now, wherever the sweep has got to. Bounded: a small box, and one sight line a block of the kind.
     */
    void look(ServerPlayerEntity player, BlockPos center, int radius, int height, Kind kind) {
        looksFrom(player, () -> sight.look(new WorldSight(player.getServerWorld(), player), eye(player), cell(center), radius, height, sight(kind)));
    }

    /**
     * Trees on the skyline: the nearest crown of leaves or top of a trunk the player can see from where it stands, over
     * loaded ground out to {@code radius} blocks, past its sweep's {@value #HORIZONTAL_RADIUS}, and a log of that tree,
     * which is remembered: as a player on open ground sees trees far off and makes for them (F-25c4ap). Bounded: every
     * third column, and one sight line a top for the eight nearest.
     */
    Optional<BlockPos> treeInView(ServerPlayerEntity player, int radius, Predicate<BlockPos> usable) {
        watchedFrom = eye(player);
        looking = true;
        try {
            return sight.treeInView(new WorldSight(player.getServerWorld(), player), eye(player), cell(player.getBlockPos()), radius,
                    c -> usable.test(pos(c))).map(WorldKnowledge::pos);
        } finally {
            looking = false;
        }
    }

    /** Where a player stands to chop {@code log}, the core's rule (F-35f): see {@link Sight#trunkFoot}. */
    static Optional<BlockPos> trunkFoot(ServerWorld world, BlockPos log) {
        return Sight.trunkFoot(new WorldSight(world, null), cell(log)).map(WorldKnowledge::pos);
    }

    /** A log beside something built, a cabin's post and not a tree: the core's rule (F-35f), see {@link Sight#builtIn}. */
    static boolean builtIn(ServerWorld world, BlockPos log) {
        return Sight.builtIn(new WorldSight(world, null), cell(log));
    }

    /** Completed sweeps of the surroundings so far; a new one starts around wherever the player then is. */
    int sweeps() { return sight.sweeps(); }

    /** Told of each block of a kind remembered for the first time (F-30's atlas), on the server thread; none by default. */
    void onFirstSight(java.util.function.BiConsumer<Kind, BlockPos> listener) {
        firstSight = listener;
    }

    /** Told of each memory forgotten, and why (F-22c135j1); none by default. */
    void onForgotten(ForgetListener listener) {
        sight.onForgotten(listener == null ? null : (kind, cell, why) -> listener.forgot(kind(kind), pos(cell), why));
    }

    /** Told of each chosen answer kept though changed out of its sight (F-22c135j1, log only); none by default. */
    void onKeptUnseen(java.util.function.BiConsumer<Kind, BlockPos> listener) {
        sight.onKeptUnseen(listener == null ? null : (kind, cell, why) -> listener.accept(kind(kind), pos(cell)));
    }

    interface ForgetListener {
        void forgot(Kind kind, BlockPos pos, Sight.Forgot why);
    }

    /** The player's own break or place at {@code pos} (F-22c135j1): what it remembered there, now changed, forgotten. */
    void edited(ServerWorld world, BlockPos pos) {
        ownHand = true;
        try {
            sight.edited(new WorldSight(world, null), cell(pos));
        } finally {
            ownHand = false;
        }
    }

    void remember(Kind kind, BlockPos pos) { sight.remember(sight(kind), cell(pos)); }

    /**
     * F-27a14: the world (a dimension's id) what is about to be remembered is of, told before any sweep, as {@link #recall} takes it:
     * the first sweep's change of world would otherwise forget it at once. Nothing once a sweep has been made.
     */
    void in(String world) { if (dimension.isEmpty()) dimension = world; }

    /**
     * F-30d: a block of a kind it saw before this start in {@code world} (a dimension's id), as its atlas kept it,
     * remembered again without telling the atlas (it has it already). Checked against the world before any use, as
     * everything remembered is; nothing for a world other than the one it is in.
     */
    void recall(String world, Kind kind, BlockPos pos) {
        // Of the world it is in: the first sweep's change of world would otherwise forget it at once.
        if (dimension.isEmpty()) dimension = world;
        if (!world.equals(dimension)) return;
        sight.recall(sight(kind), cell(pos));
        watch.noted(sight(kind), cell(pos), null, false);
    }

    void forget(BlockPos pos) { sight.forget(cell(pos)); }

    int count(Kind kind) { return sight.count(sight(kind)); }

    /** Whether it remembers a block of {@code kind} at {@code pos}: from memory alone (F-25c6n8). */
    boolean knows(Kind kind, BlockPos pos) { return sight.knows(sight(kind), cell(pos)); }

    /** For tests: where it last looked round from, as a scan sets it; the far ones go from here when a kind is full. */
    void centerAt(BlockPos at) { sight.centerAt(at == null ? null : cell(at)); }

    /** How many a full kind drops at once, the farthest first (the core's, {@link Sight#EVICT}). */
    static final int EVICT = Sight.EVICT;

    static int maxPerKind() { return Sight.maxPerKind(); }

    /** Nearest remembered block of a kind the caller's filter takes, answered from memory; the core's check of it by sight only (F-22c135j1). */
    Optional<BlockPos> nearest(ServerWorld world, Kind kind, BlockPos from, Predicate<BlockPos> filter) {
        return sight.nearest(new WorldSight(world, null), sight(kind), cell(from), c -> filter.test(pos(c))).map(WorldKnowledge::pos);
    }

    List<BlockPos> all(Kind kind) { return sight.all(sight(kind)).stream().map(WorldKnowledge::pos).toList(); }

    /**
     * Whether a walk from {@code from} to {@code to} would end in open water it saw (F-35j). Within its sight
     * ({@value #HORIZONTAL_RADIUS} blocks), every column within two of the end is still water open to the air that it saw;
     * beyond, the last {@code run} columns along the line out to the edge of its sight are. Nothing is read from the world:
     * a column it has not seen is not water to it, and land seen beyond a strait breaks the run, so a crossing to land it
     * can see is not open water.
     */
    boolean seenOpenWaterToward(BlockPos from, BlockPos to, int run) {
        return sight.seenOpenWaterToward(cell(from), cell(to), run);
    }

    /** Whether the column of {@code pos} is water it saw (F-25c4do1); nothing is read from the world. */
    boolean seenWaterColumn(BlockPos pos) { return sight.seenWaterColumn(pos.getX(), pos.getZ()); }

    /** Where {@link #seenOpenWaterToward} first meets a column not seen as water, {x, z}, or null (M-06m1, fixtures' logs). */
    int[] waterLookBreak(BlockPos from, BlockPos to, int run) {
        return sight.waterLookBreak(cell(from), cell(to), run);
    }

    /** Lowest-scoring remembered block of a kind the caller's filter takes, answered as {@link #nearest} is (F-22c135j1). */
    Optional<BlockPos> best(ServerWorld world, Kind kind, java.util.function.ToDoubleFunction<BlockPos> score, Predicate<BlockPos> filter) {
        return sight.best(new WorldSight(world, null), sight(kind), c -> score.applyAsDouble(pos(c)), c -> filter.test(pos(c))).map(WorldKnowledge::pos);
    }

    /** F-35m: far columns as {@code player} sees them from where it stands, for one decision, with at most {@code rays} sight lines. */
    static Looks looks(ServerPlayerEntity player, int rays) {
        return new Looks(player, eye(player), rays);
    }

    /** F-35m: far columns as {@code player} sees them with its eyes at {@code eye}, a point over its own floor ({@link #looksOverTheBrink}). */
    private static Looks looksFrom(ServerPlayerEntity player, Vec3d eye, int rays) {
        return new Looks(player, new double[] {eye.x, eye.y, eye.z}, rays);
    }

    /**
     * F-35m: far columns as {@code player} sees them from the brink of what it stands on, toward ({@code dx}, {@code dz}),
     * as a player on a perch steps to its edge to look down (from its middle the perch's own edge hides the ground near its
     * foot). The bound: its eyes over its own standing floor, walked out to it in tenths of a block over floor it stands
     * on, at most {@value #BRINK} blocks, stopping within a tenth of the edge; never past the brink, never over air.
     */
    static Looks looksOverTheBrink(ServerPlayerEntity player, double dx, double dz, int rays) {
        var world = player.getServerWorld();
        double length = Math.hypot(dx, dz);
        Vec3d at = player.getPos();
        if (length > 1e-6) {
            double ux = dx / length * 0.1, uz = dz / length * 0.1;
            for (int step = 1; step <= BRINK * 10; step++) {
                Vec3d next = player.getPos().add(ux * step, 0, uz * step);
                BlockPos feet = BlockPos.ofFloored(next.x, player.getY() + 0.01, next.z);
                if (!world.isChunkLoaded(feet) || world.getBlockState(feet.down()).getCollisionShape(world, feet.down()).isEmpty()
                        || !world.getBlockState(feet).getCollisionShape(world, feet).isEmpty()
                        || !world.getBlockState(feet.up()).getCollisionShape(world, feet.up()).isEmpty()) break;
                at = next;
            }
        }
        return looksFrom(player, at.add(0, player.getStandingEyeHeight(), 0), rays);
    }

    /** How far out over its own floor it walks to the brink to look down (F-35m). */
    static final int BRINK = 4;

    /**
     * F-35m: the tops of far columns as one player sees them from where it stands, for one decision. A top is known only
     * when a sight line from its eyes reaches it ({@link Sight#seenTop}); a column not loaded, or seen across ground not
     * loaded, is never asked its height; a column it cannot see gives nothing, and nothing of it is kept. Each column is
     * asked once a decision, and the sight lines are capped: past the cap, every column not already asked is unseen.
     */
    static final class Looks {
        private final ServerWorld world;
        private final WorldSight sight;
        private final double[] eye;
        private final int cap;
        private final java.util.HashMap<Long, Optional<BlockPos>> tops = new java.util.HashMap<>();
        private final java.util.HashMap<Long, Optional<BlockPos>> ground = new java.util.HashMap<>();
        /** For each column whose ground it looked at and did not see, the block its sight line met instead (M-06i2c5). */
        private final java.util.HashMap<Long, BlockPos> met = new java.util.HashMap<>();
        /** Every decision's sight lines and time, for the evidence's cost per call (F-35m). */
        static long calls, raysCast, nanos;

        private Looks(ServerPlayerEntity player, double[] eye, int cap) {
            this.world = player.getServerWorld();
            this.sight = new WorldSight(world, player);
            this.eye = eye;
            this.cap = cap;
        }

        /** The top block of the column, leaves not counted, if it can see it. */
        Optional<BlockPos> ground(int x, int z) {
            return top(ground, x, z, net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES);
        }

        /**
         * The block its sight line to the column's ground met, where {@link #ground} was asked and it did not see that
         * ground: what stood in the way, already seen by that one sight line; empty otherwise. No sight line is cast.
         */
        Optional<BlockPos> metToward(int x, int z) {
            return Optional.ofNullable(met.get(BlockPos.asLong(x, 0, z)));
        }

        /** Its eyes, for one decision. */
        Vec3d eye() { return new Vec3d(eye[0], eye[1], eye[2]); }

        /** The top block of the column, leaves and fluids counted (the sea's surface), if it can see it. */
        Optional<BlockPos> top(int x, int z) {
            return top(tops, x, z, net.minecraft.world.Heightmap.Type.MOTION_BLOCKING);
        }

        private Optional<BlockPos> top(java.util.HashMap<Long, Optional<BlockPos>> cache, int x, int z, net.minecraft.world.Heightmap.Type type) {
            long key = BlockPos.asLong(x, 0, z);
            Optional<BlockPos> known = cache.get(key);
            if (known != null) return known;
            if (sight.rays >= cap) return Optional.empty();
            long start = System.nanoTime();
            int before = sight.rays;
            sight.lastHit = null;
            Optional<BlockPos> seen = Sight.seenTop(sight, eye, x, z, (cx, cz) -> world.getTopY(type, cx, cz)).map(WorldKnowledge::pos);
            if (seen.isEmpty() && cache == ground && sight.rays > before && sight.lastHit != null) met.put(key, pos(sight.lastHit));
            nanos += System.nanoTime() - start;
            calls++;
            raysCast += sight.rays - before;
            cache.put(key, seen);
            return seen;
        }

        /**
         * The first of {@code places}, in order, that {@code answer} accepts and that its eyes reach ({@link Sight#firstSeen}).
         * {@code answer} is asked first only to spare sight lines, and must be a property of the place alone, one that rules
         * out a place that could never be the answer (water is not the land it looks for, a cell with no room is no walk's
         * end): so the answer is the one a sight line to every place would give, with fewer cast.
         */
        Optional<BlockPos> firstSeen(List<BlockPos> places, Predicate<BlockPos> answer) {
            long start = System.nanoTime();
            int[] left = {cap - sight.rays};
            int before = sight.rays;
            Optional<BlockPos> seen = Sight.firstSeen(sight, eye, places.stream().map(WorldKnowledge::cell).toList(), c -> answer.test(pos(c)), left)
                    .map(WorldKnowledge::pos);
            nanos += System.nanoTime() - start;
            calls++;
            raysCast += sight.rays - before;
            return seen;
        }

        /** Sight lines cast so far this decision. */
        int rays() { return sight.rays; }
    }

    /**
     * The live world as the core's sight reads it: each fact as this class read it before the port, the sight lines by the
     * game's own ray cast from the player (its shape context), and the blocks of the section a scan is reading taken from
     * that section, as the sweep read them.
     */
    static final class WorldSight implements SightWorld {
        private final ServerWorld world;
        private final ServerPlayerEntity player;
        private ChunkSection section;
        private int sectionX, sectionY, sectionZ;
        /** Sight lines cast through this view (F-35m's cap). */
        int rays;
        /** The block the last sight line cast met, null if it met none (M-06i2c5). */
        Cell lastHit;

        WorldSight(ServerWorld world, ServerPlayerEntity player) {
            this.world = world;
            this.player = player;
        }

        private BlockState state(int x, int y, int z) {
            if (section != null && x >> 4 == sectionX && y >> 4 == sectionY && z >> 4 == sectionZ) return section.getBlockState(x & 15, y & 15, z & 15);
            return world.getBlockState(new BlockPos(x, y, z));
        }

        @Override public boolean inLoadedChunk(int x, int y, int z) { return world.isChunkLoaded(new BlockPos(x, y, z)); }
        @Override public boolean columnLoaded(int chunkX, int chunkZ) { return world.isChunkLoaded(chunkX, chunkZ); }
        @Override public boolean sectionLoaded(int sx, int sy, int sz) {
            section = null;
            var chunk = world.getChunkManager().getWorldChunk(sx, sz);
            if (chunk == null || sy < world.getBottomSectionCoord() || sy >= world.getTopSectionCoord()) return false;
            ChunkSection at = chunk.getSection(chunk.sectionCoordToIndex(sy));
            section = at;
            sectionX = sx;
            sectionY = sy;
            sectionZ = sz;
            return true;
        }
        @Override public boolean sectionOfInterest(int sx, int sy, int sz) {
            if (section == null || sx != sectionX || sy != sectionY || sz != sectionZ) sectionLoaded(sx, sy, sz);
            return section != null && !(section.isEmpty() || !section.hasAny(state -> classify(state) != null));
        }
        @Override public Sight.Kind kind(int x, int y, int z) { return sight(classify(state(x, y, z))); }
        @Override public boolean air(int x, int y, int z) { return state(x, y, z).isAir(); }
        @Override public boolean fluidEmpty(int x, int y, int z) { return state(x, y, z).getFluidState().isEmpty(); }
        @Override public boolean water(int x, int y, int z) { return state(x, y, z).getFluidState().isIn(FluidTags.WATER); }
        @Override public boolean opaqueFullCube(int x, int y, int z) { return state(x, y, z).isOpaqueFullCube(world, new BlockPos(x, y, z)); }
        @Override public int face(int x, int y, int z) {
            // One read of the block for all four questions (M-06k10), each answered as its own method answers it.
            BlockState state = state(x, y, z);
            var fluid = state.getFluidState();
            if (!fluid.isEmpty()) return fluid.isIn(FluidTags.WATER) ? FACE_WATER : FACE_FLUID;
            if (state.isAir()) return FACE_AIR;
            return state.isOpaqueFullCube(world, new BlockPos(x, y, z)) ? FACE_OPAQUE : FACE_OPEN;
        }
        @Override public boolean log(int x, int y, int z) { return state(x, y, z).isIn(BlockTags.LOGS); }
        @Override public boolean leaves(int x, int y, int z) { return state(x, y, z).isIn(BlockTags.LEAVES); }
        @Override public boolean collisionEmpty(int x, int y, int z) {
            BlockPos pos = new BlockPos(x, y, z);
            return state(x, y, z).getCollisionShape(world, pos).isEmpty();
        }
        @Override public boolean built(int x, int y, int z) {
            BlockState state = state(x, y, z);
            return state.isIn(BlockTags.PLANKS) || state.isIn(BlockTags.STAIRS) || state.isIn(BlockTags.SLABS) || state.isIn(BlockTags.WALLS)
                    || state.isIn(BlockTags.DOORS) || state.isIn(BlockTags.TRAPDOORS) || state.isIn(BlockTags.FENCES)
                    || state.isIn(BlockTags.FENCE_GATES) || state.isIn(BlockTags.WOOL) || state.isIn(BlockTags.BEDS)
                    || state.isIn(BlockTags.IMPERMEABLE) || state.getBlock() instanceof net.minecraft.block.PaneBlock;
        }
        @Override public int seaLevel() { return world.getSeaLevel(); }
        @Override public int skyLight(int x, int y, int z) { return world.getLightLevel(net.minecraft.world.LightType.SKY, new BlockPos(x, y, z)); }
        @Override public int motionTop(int x, int z) { return world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, x, z); }
        @Override public float fluidHeight(int x, int y, int z) {
            BlockPos pos = new BlockPos(x, y, z);
            return world.getFluidState(pos).getHeight(world, pos);
        }
        @Override public Cell ray(double ax, double ay, double az, double bx, double by, double bz, boolean fluids) {
            rays++;
            BlockHitResult hit = world.raycast(new RaycastContext(new Vec3d(ax, ay, az), new Vec3d(bx, by, bz), RaycastContext.ShapeType.COLLIDER,
                    fluids ? RaycastContext.FluidHandling.ANY : RaycastContext.FluidHandling.NONE,
                    // A query's check of its chosen answer has no player at hand (F-22c135j1): no entity's shape is wanted there.
                    player != null ? net.minecraft.block.ShapeContext.of(player) : net.minecraft.block.ShapeContext.absent()));
            lastHit = hit.getType() == HitResult.Type.MISS ? null : cell(hit.getBlockPos());
            return lastHit;
        }
    }
}
