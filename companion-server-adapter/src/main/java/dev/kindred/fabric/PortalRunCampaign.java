package dev.kindred.fabric;

import dev.kindred.core.EditPolicy;
import dev.kindred.core.guide.TaskQueue;
import dev.kindred.core.route.Cell;
import dev.kindred.core.route.DigTerrain;
import dev.kindred.core.route.Digger;
import dev.kindred.core.route.Side;
import dev.kindred.core.guide.Worth;
import dev.kindred.core.survival.PlanPreferences;
import dev.kindred.core.survival.FoodStock;
import dev.kindred.core.survival.PortalRunPlanner;
import dev.kindred.core.survival.PortalRunSnapshot;
import dev.kindred.core.tactics.WayOffHeading;
import dev.kindred.core.survival.StrategyAdvice;
import dev.kindred.core.survival.SurvivalGoal;
import dev.kindred.core.survival.WorldFacts;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Turns the local portal-run plan into one concrete, bounded skill at a time for one AI player. Everything it
 * proposes still goes through the runtime's normal admission, paid activity, durable ledger and body checks;
 * this class only reads the player's own inventory and what it has seen.
 */
final class PortalRunCampaign {
    record Task(String skill, Map<String, String> args, String label) { }

    private static final double REACH = 4.3;
    /** Standing where a cut trunk stood, a player reaches the log this many blocks over its feet (eye 1.62, reach 4.3). */
    private static final int TRUNK_REACH = dev.kindred.core.route.Sight.TRUNK_REACH;
    /** Iron is most common around Y=16; coal in caves well above deepslate, which has very little. */
    private static final int IRON_TOP = 56, IRON_TARGET = 16, COAL_TARGET = 48;
    /** Exploration stays within this many blocks of where the run started, so the player can find its way back. */
    private static final int EXPLORE_RADIUS = 192;
    /**
     * The steps that take it off to look for something, its own table and an emptied furnace taken along. The cast route's
     * too: on 303 in E-40's iteration 16 (`e40a16-922f4fd`) Kindred, its pickaxe worn out on the way to cast its frame,
     * made a stone one at a table it put down at Y=-54, branch-mined fifty blocks on for lava without it, wore that one
     * out as well and climbed for logs for another table (F-25c4cw).
     */
    private static final java.util.EnumSet<PortalRunPlanner.Action> TRAVEL = java.util.EnumSet.of(
            PortalRunPlanner.Action.GATHER_LOGS, PortalRunPlanner.Action.GATHER_STONE, PortalRunPlanner.Action.MINE_COAL,
            PortalRunPlanner.Action.MINE_IRON, PortalRunPlanner.Action.MINE_DIAMOND, PortalRunPlanner.Action.MAKE_OBSIDIAN,
            PortalRunPlanner.Action.FILL_WATER, PortalRunPlanner.Action.GATHER_FLINT, PortalRunPlanner.Action.CAST_PORTAL,
            PortalRunPlanner.Action.FILL_LAVA);
    private static final int DIAMOND_TOP = -52, DIAMOND_TARGET = -58;
    /**
     * Lava is looked for a block above the deep caves' lava level, which lies at Y=-55: there the lakes are under the
     * tunnel's floor, where a cell over them can be opened to see one without letting it in, rather than level with
     * it, where every cell beside one is refused and the tunnel turns away unseen. The legs run long and far apart,
     * as lakes are wide: dense legs find a small vein, not a lake, and in the world saves of the live pair on a4df9b4
     * these found lava within 800 blocks mined five times as often as the diamond legs at Y=-55 (F-25c4ac).
     */
    private static final int LAVA_TOP = -54, LAVA_TARGET = -57;

    private boolean huntersKit;
    private final WorldKnowledge knowledge = new WorldKnowledge();
    /** The player its forgotten memories are said for (F-22c135j1); set at its first look. */
    private String forgetsAs;
    /** When a ghost kept unseen was last said (F-22c135j1): at most once a second. */
    private long keptUnseenSaidAt = Long.MIN_VALUE / 2;
    /** Its map of this world from its own play (F-30), kept across goals by the runtime; none with the atlas off. */
    private dev.kindred.core.atlas.Atlas atlas;
    /** The server's customs (E-47): the depths the people who opted in mine their ores at, which its own lean on; none by default. */
    private dev.kindred.core.customs.ServerCustoms customs;
    /** The depths it last said in the log it mines toward, so that a change is said once (E-47). */
    private final java.util.EnumMap<dev.kindred.core.customs.ServerCustoms.Ore, Integer> depthsSaid =
            new java.util.EnumMap<>(dev.kindred.core.customs.ServerCustoms.Ore.class);
    /** The world it last planned in: the dimension and the time its sightings are kept with. */
    private ServerWorld atlasWorld;
    /** A walk back to a sighting that failed: no lead again until then. */
    private long leadFailedUntil;
    private final Set<Long> ownWorkstations = new HashSet<>();
    /** Cells and columns given up on for now (F-35e: the core's ledger). */
    private final dev.kindred.core.route.SetAside cellsAside = new dev.kindred.core.route.SetAside();
    /**
     * Who last set each cell aside, and until when (F-22c135i1, log only): the call into the set-aside and the campaign's
     * method and line that made it, the last 512 cells. Said where a drop is left lying in a cell set aside.
     */
    /** What happened at each drop's cell it went for, said once where the drop is set aside or left lying (F-22c135i1, log only). */
    private final DropHistory dropHistory = new DropHistory();
    private final java.util.LinkedHashMap<Long, String> asideBy = new java.util.LinkedHashMap<>(16, 0.75f, false) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<Long, String> eldest) { return size() > 512; }
    };
    {
        cellsAside.onWrite((key, until, how) -> asideBy.put(key, how + " by " + asideCaller() + " at tick " + this.lastTick + " until " + until));
    }

    /** The campaign's own method and line that set a cell aside, past the set-aside's wrappers (F-22c135i1, log only). */
    private static String asideCaller() {
        return StackWalker.getInstance().walk(frames -> frames
                .filter(f -> f.getClassName().equals(PortalRunCampaign.class.getName()) && !f.getMethodName().startsWith("lambda$")
                        && !f.getMethodName().equals("asideCaller") && !f.getMethodName().equals("setAside") && !f.getMethodName().equals("avoid"))
                .findFirst().map(f -> f.getMethodName() + ":" + f.getLineNumber()).orElse("unknown"));
    }
    /**
     * Walks to logs refused from under its own roof, held until it is up rather than set aside (F-25c4cr3); the name its
     * marker says, and the tick it was last said, at most once a second.
     */
    private final CoveredWalkHold logHold = new CoveredWalkHold();
    private NativePlayerBody logHoldBody;
    private long logHoldSaidAt = Long.MIN_VALUE;
    private BlockPos lastFeet = BlockPos.ORIGIN;
    private final Map<Long, Integer> approaches = new HashMap<>();
    private final Map<Task, Integer> repeatFailures = new HashMap<>();
    /**
     * Where its walks last found no way from, and how many in a row did, whatever they were for. After {@link
     * #STRANDED} it is the place, not the targets: from y=61 below its trees, live run 69 walked for one tree after
     * another, four a second, 974 in all, and for a way back up 293 times.
     */
    private BlockPos strandedAt;
    private int strandedWalks;
    private long strandedTick;
    static final int STRANDED = 3;
    private final Map<Task, Long> setAside = new HashMap<>();
    /** Its own ways up, down and along through rock, and the heading it digs along (F-35e: the core's). */
    private final dev.kindred.core.route.Digger digger = new dev.kindred.core.route.Digger();
    /** Where a spell hurt and out of food last had open sky over its head (F-25c4ag); none outside such a spell. */
    private BlockPos hungryUpAt;
    /**
     * Whether such a spell has had it on top: under the sky with no rim beside it. From then on its looks are its own for
     * the spell (F-22c65): on a hillside, a step up out from under a rim and the look down again, it climbed and looked
     * by turns (the corpus's kindred-48005).
     */
    private boolean hungryOnTop;
    /** In a spell of rests not taken, hurt with a mob on foot after it in the open (F-25c4dh1): its line said once a spell. */
    private boolean healSkipped;
    /**
     * The reserve turn's wood search (F-25c4cr1): daylight ticks spent on it with no wood gained, the tick last counted, and
     * whether it is set aside for this descent. On a seed with no trees in reach (31102026's open sand) the search would
     * otherwise go on while the last pickaxe could still be finding lava. Only where a search can happen is counted, not
     * the climb up to it (F-25c4cr2, {@link ReserveSearchClock}); the tick its counting last began was said, at most once a
     * second.
     */
    private final ReserveSearchClock reserveClock = new ReserveSearchClock();
    private long reserveCountedAt = Long.MIN_VALUE, reserveSaidAt = Long.MIN_VALUE;
    private boolean reserveAside;
    /** Daylight ticks a reserve wood search runs with no wood gained before it is set aside, as the other set-asides. */
    static final int RESERVE_SEARCH_TICKS = 2400;
    /** The steps of filling its bucket from the water over its head (F-35g), and the progress line's words for them. */
    private enum Overhead { OPEN, FILL, SEAL, DRAIN }
    static final String OVERHEAD = "Water over its head";
    /** How far over its ceiling water it saw may lie for it to open its ceiling to it: the sea's four blocks, and as many again. */
    static final int OVERHEAD_DEPTH = 8;
    /** Ticks a tunnel resealed under the water is given to drain before what is left in it is taken as something to reconcile. */
    static final int OVERHEAD_DRAIN = 400;
    private Overhead overhead;
    private BlockPos overheadOpening, overheadSource;
    private long overheadTick;
    private int overheadBuckets;
    private boolean overheadOpenFailed;
    /** Why it closed the opening with its bucket still empty, its own choice and nothing to reconcile; null once filled. */
    private String overheadLeft;
    /** Why its fill or its reseal did not go, if one did not; null while both have. */
    private String overheadFault;
    /**
     * An outcome it cannot settle for itself: its ceiling opened under the sea and the fill or the reseal not gone as
     * planned (F-35g). Set once and never cleared here: the runtime blocks the player for reconciliation on it.
     */
    private String reconcile;
    /**
     * When the water step last climbed toward the surface: the top of that staircase is still part of the climb. Long ago
     * at first as half the least long, as {@link #surfaceClimbTick}: the least long itself overflowed the hold's test.
     */
    private long waterClimbTick = Long.MIN_VALUE / 2;
    /**
     * The water fetch's hold (F-35o): the cells its search's tunnel for water went into, which its climb or way back for
     * water does not walk straight back out over; and where the hold began, with the water it knew of and the water it
     * carried then. A bucket filled, water newly seen or the player more than {@value #WATER_HOLD_OFF} blocks from where
     * the hold began ends it: nothing else, and nothing timed. The other way, its search does not undo its climb: on the
     * surface its tunnel keeps to its own floor ({@link #searchForWater}).
     */
    private final java.util.Set<Long> waterDug = new java.util.HashSet<>();
    private BlockPos waterHoldAt;
    private int waterHoldSeen = -1, waterHoldBuckets = -1;
    static final int WATER_HOLD_OFF = 8;
    private Direction exploreHeading;
    private int exploreFailures;
    private BlockPos exploredFrom;
    private int exploreStalls;
    private int cutAdvances;
    private ObsidianSite obsidianSite;
    private int pourWaits;
    private PortalSite portalSite;
    /** Its place in a team's run (E-40a), and whether its portal is a teammate's, taken as its own once lit. */
    private PortalRunPlanner.Team team = PortalRunPlanner.Team.ALONE;
    private boolean portalAdopted;
    private SurvivalGoal goal = SurvivalGoal.NETHER_PORTAL;
    /** When the climb out from below its own rim (F-25c6q2) was last logged: at most once a second. */
    private long rimSaid = Long.MIN_VALUE / 2;
    /**
     * Where its last climb from below its own rim (F-25c6q2) was asked for, and in which world; null when none is under way.
     * Read only at the last resort: found open there from within its box, the climb has opened the way, and the walks
     * refused from inside it are forgotten, once.
     */
    private Cell rimClimbFrom;
    private String rimClimbWorld;
    /** The progress line's stage name while the leg past the portal runs; null for the portal's own. */
    private String legLabel;
    private final StrongholdLeg stronghold = new StrongholdLeg(this);
    private BlockPos dropSite;
    private java.util.UUID foe;
    private final Map<java.util.UUID, Long> ignoredFoes = new HashMap<>();
    /** Foes fought to no effect, neither touching the other, left alone at any distance (F-25c4er). */
    private final dev.kindred.core.tactics.Standoffs standoffs = new dev.kindred.core.tactics.Standoffs();
    /** The last step of its work given out, set aside with the foe it would work beside; and when it last stepped away from one. */
    private Task workGiven;
    private long steppedAwayAt = Long.MIN_VALUE / 2;
    private long foeUntil;
    private BlockPos home;
    /** 4×4×4 cells of cave the player has already walked through; exploration heads for the rest. */
    private final Set<Long> visitedCaves = new HashSet<>();
    /** Cells the player has stood in, oldest first, this life: the way back out it knows is walkable. */
    private final java.util.ArrayDeque<BlockPos> trail = new java.util.ArrayDeque<>();
    private static final int TRAIL_LENGTH = 4096;

    /** The dimension it is in as {@link #trail} grows, and how many of its last cells were stood in since it came there (F-25c6k4). */
    private net.minecraft.registry.RegistryKey<net.minecraft.world.World> trailDimension;
    private int trailHere;

    /** The cells it has stood in this life since it last came into this dimension (F-25c6k4): its own memory, no block read. */
    List<Cell> stoodHere() {
        int skip = Math.max(0, trail.size() - trailHere);
        return trail.stream().skip(skip).map(PortalRunCampaign::cell).toList();
    }

    /** The columns here it has been in the water in, by its own body, not its eyes (F-25c6k21). */
    private final dev.kindred.core.route.WaterItWasIn waterItWasIn = new dev.kindred.core.route.WaterItWasIn();

    dev.kindred.core.route.WaterItWasIn waterItWasIn() { return waterItWasIn; }

    /** In the water, or bobbing: its feet a cell over it for a moment and on no ground (F-25c6k4, F-25c6k21). */
    static boolean afloat(ServerPlayerEntity player, BlockPos feet) {
        return player.isTouchingWater()
                || !player.isOnGround() && player.getServerWorld().getFluidState(feet.down()).isIn(net.minecraft.registry.tag.FluidTags.WATER);
    }

    /** The cells it has stood in this life, oldest first (fixtures only). */
    List<BlockPos> stoodForTest() { return List.copyOf(trail); }
    /** A run from a creeper found no way out: until then, wall it off or fight it instead. */
    private long runFailedUntil;
    private long backOffFailedUntil;
    /** When a back-off last ended as walked; and until when one that ended with a mob on foot still in reach holds (e40a22's A1). */
    private long backOffEndedAt = Long.MIN_VALUE, backOffGainlessUntil = Long.MIN_VALUE;
    /** How long a back-off that opened no distance keeps the player from backing off or holing up again, in ticks. */
    static final int GAINLESS_HOLD = 200;
    /**
     * How long after a back-off ends a mob on foot coming into reach still counts it as gainless, in ticks: a zombie a few
     * blocks behind when the walk ended is on the player again while it eats or rests (the fixture's second zombie).
     */
    static final int GAINLESS_CATCH = 100;
    /** Knowledge sweeps to wait for before digging: the first look at goal start, then one after each cave stride. */
    private int lookUntilSweep = 1;
    private long dropSiteUntil;
    /** Whether a mob killed it there: the drops are gone back for only once no hostile mob has them in sight. */
    private boolean dropsGuarded;
    /** Drops its walks back ended short of since it died, each passed over for the next nearest; and how many (F-25c4s). */
    private final java.util.Set<Long> unreachedDrops = new java.util.HashSet<>();
    private int recoverMisses;
    private static final int RECOVER_TRIES = 3;
    /**
     * A walk back for its kit at night, before the night's shelter (F-25c4di1f1): the most its kit's nearest piece may lie
     * from it; how far round it and its kit a hostile it sees, or one that sees the kit, keeps it in; an item's life on the
     * ground (vanilla's despawn); the ticks a block a walk is reckoned at (a walk is some 4.3 blocks a second, so under 5);
     * and how many such walks must fit in what is left of the kit's life on the ground.
     */
    static final int KIT_WALK_MOST = 40, KIT_HOSTILE_SIGHT = 24, DROP_LIFE = 6_000, KIT_TICKS_A_BLOCK = 5, KIT_WALKS_LEFT = 4;
    private String progress = "Starting";
    private PortalRunPlanner.Stage stage = PortalRunPlanner.Stage.WOOD;
    private long lastTick;
    // A walk back along its trail that ended where it began (a step up it cannot walk), or was refused: retracing waits a while.
    private BlockPos retraceFrom;
    private boolean retraceDone;
    private long retraceStalledUntil;
    /** Where it sealed its night shelter, by the tick it did: the way out in the morning when no other goes (F-25c4at). */
    private final Map<Long, Long> ownSeals = new HashMap<>();
    /** Its own cover from a mob, by the cell, and the tick it was put up (F-25c4cy). */
    private final Map<Long, Long> ownCover = new HashMap<>();
    /** Of that cover, the cells still standing with a hostile mob close by: held from every dig, as a cell set aside is (F-25c4cy). */
    private final Set<Long> coverHeld = new HashSet<>();
    /** Cover cells refused "no effect or obstructed", by the tick: passed over {@value #COVER_REFUSED_FOR} ticks (F-25c4eb). */
    private final Map<Long, Long> coverRefused = new HashMap<>();
    static final int COVER_REFUSED_FOR = 40;
    /** Cover is kept for at most two minutes, against a hostile mob within six blocks of it (F-25c4cy). */
    private static final int COVER_KEPT = 2400, COVER_MOB_NEAR = 6;
    /** Of that cover, the cells of a passage sealed from mobs after it, by the tick a mob was last within six of them (F-25c4dc). */
    private final Map<Long, Long> sealNear = new HashMap<>();
    /** A sealed passage is let go only once no hostile mob has been within six blocks of it for this long (F-25c4dc). */
    private static final int SEAL_RELEASE = 200;
    private static final String SEAL_LABEL = ": seal the passage";
    private EditPolicy.ServerPolicy policy = EditPolicy.ServerPolicy.deferredD4();

    /** Lava source L to convert, the air cell W to pour water into, and the stand cell S beyond it. */
    private record ObsidianSite(BlockPos lava, BlockPos water, BlockPos stand) { }

    /** The obsidian it last asked to mine, and how much obsidian it held then (F-22c135i); null with none pending. */
    private BlockPos obsidianMined;
    private int obsidianHeld;

    /** At most how many failed obsidian tasks a site is kept through, so a task that cannot go is not tried for ever (F-22c135i). */
    static final int OBSIDIAN_KEEPS = 3;

    /** Why the last obsidian task ended without going, its site kept for the next decision to look at again; null with none. */
    private String obsidianKeptFor;
    private int obsidianKeeps;
    private long obsidianKeptSaidAt = Long.MIN_VALUE / 2;

    /**
     * The site kept after an obsidian task did not go (F-22c135i), decided afresh now, never replayed: kept only while its
     * cell is obsidian now and in its sight or reach; anything else there, or out of sight and reach, and it is given up
     * as before. Said at most once a second, naming the cell and why the task ended.
     */
    private void obsidianKeptOrDropped(ServerPlayerEntity player) {
        String why = obsidianKeptFor;
        obsidianKeptFor = null;
        ObsidianSite site = obsidianSite;
        if (site == null) return;
        var world = player.getServerWorld();
        BlockPos cell = site.lava();
        boolean hardened = world.getBlockState(cell).isOf(Blocks.OBSIDIAN);
        boolean reach = hardened && player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(cell)) <= 4.5 * 4.5;
        boolean sight = hardened && !reach && WorldKnowledge.looks(player, 1).firstSeen(List.of(cell), c -> true).isPresent();
        if (!reach && !sight) {
            obsidianSite = null;
            return;
        }
        obsidianKeeps++;
        if (lastTick - obsidianKeptSaidAt >= 20) {
            obsidianKeptSaidAt = lastTick;
            KindredMod.LOGGER.info("{} obsidian site kept at {}: its task ended ({}), the cell obsidian and in its {} (F-22c135i)",
                    player.getName().getString(), cell.toShortString(), why, reach ? "reach" : "sight");
        }
    }

    /** Pools set aside after their obsidian's drop was lost, by a source of each, said once a pool (F-22c135i). */
    private final Set<Long> poolsSetAside = new HashSet<>();

    /**
     * Its obsidian mined and none gained (F-22c135i): the block gone from where it hardened, nothing new in hand, the drop
     * fallen where it would not follow it (under it more lava, or a drop it did not take). What it saw: the block gone
     * and its hands empty of it, never the cell below. That pool's sources it remembers, joined to the one it mined, are
     * set aside from the search for a site, so it casts elsewhere rather than waste another bucket there.
     */
    private void obsidianDropLost(ServerPlayerEntity player) {
        if (obsidianMined == null) return;
        var world = player.getServerWorld();
        BlockPos mined = obsidianMined;
        if (world.getBlockState(mined).isOf(Blocks.OBSIDIAN)) return; // Not mined yet: still to come.
        obsidianMined = null;
        if (ItemMoves.count(player.getInventory(), Items.OBSIDIAN) > obsidianHeld) return;
        // A drop still lying in reach to be picked up is not lost.
        if (!world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(mined).expand(2, 1, 2),
                item -> item.isAlive() && item.getStack().isOf(Items.OBSIDIAN)).isEmpty()) return;
        var pool = new java.util.ArrayList<BlockPos>();
        var remembered = new HashSet<Long>();
        for (BlockPos lava : knowledge.all(WorldKnowledge.Kind.LAVA)) remembered.add(lava.asLong());
        var queue = new java.util.ArrayDeque<BlockPos>(List.of(mined));
        var visited = new HashSet<Long>(List.of(mined.asLong()));
        while (!queue.isEmpty() && pool.size() < 256) {
            BlockPos at = queue.poll();
            pool.add(at);
            for (Direction d : Direction.values()) {
                BlockPos next = at.offset(d);
                if (remembered.contains(next.asLong()) && visited.add(next.asLong())) queue.add(next);
            }
        }
        for (BlockPos lava : pool) setAside(lava, lastTick + 72_000);
        if (poolsSetAside.add(mined.asLong())) {
            KindredMod.LOGGER.info("{} obsidian at {}: mined and none gained, its drop fallen where it would not follow; the pool's {} source(s) set aside (F-22c135i)",
                    player.getName().getString(), mined.toShortString(), pool.size());
        }
    }

    /** For fixtures only: the obsidian site it would choose from where it stands (F-22c135i). Package-private; called from no main source. */
    Optional<BlockPos[]> obsidianSiteForTest(ServerPlayerEntity player) {
        return findObsidianSite(player).map(site -> new BlockPos[] {site.lava(), site.water(), site.stand()});
    }

    /** Origin is the frame's bottom-left corner; the frame spans origin..origin+3 along {@code axis}, five tall. */
    record PortalSite(BlockPos origin, Direction along, Direction toward, BlockPos stand) {
        BlockPos at(int across, int up) { return origin.offset(along, across).up(up); }
        /** The cell between the player and the frame plane, which must be open to reach the frame. */
        BlockPos front(int across, int up) { return at(across, up).offset(toward.getOpposite()); }
    }

    String progress() { return progress; }

    /** Its last step's words when it had nothing it could do where it is: no step, none here for a while, or water it cannot leave. */
    static final String WAITING_FOR_A_STEP = ": waiting for a feasible step", NO_PROGRESS_HERE = ": no progress here for a while - ",
            DEEP_WATER_NO_WAY = ": in deep water with no way out it can reach";

    /** Whether its last step was one of having nothing it could do where it is (M-06i1a): a faction walk held for it goes on. */
    boolean stalled() {
        return progress != null && (progress.endsWith(WAITING_FOR_A_STEP) || progress.contains(NO_PROGRESS_HERE) || progress.endsWith(DEEP_WATER_NO_WAY));
    }
    PortalRunPlanner.Stage stage() { return stage; }

    // ------------------------------------------------------------------ strategist (F-19b)

    /** A death as the strategist and the player's memory see it, with what its lessons read of it (E-46), if known. */
    record Death(BlockPos pos, String cause, PortalRunPlanner.Stage stage, dev.kindred.core.survival.Lessons.Death facts) { }

    /** With the torch habit, a torch where the light at its feet has fallen to this: about eight blocks from the last. */
    static final int TORCH_AS_YOU_GO_LIGHT = 6;
    /** How long a strategist's stance holds without being renewed: five minutes of game time. */
    static final long ADVICE_TICKS = 6_000;
    private final java.util.ArrayDeque<String> events = new java.util.ArrayDeque<>();
    private final java.util.ArrayDeque<Death> deathsSeen = new java.util.ArrayDeque<>();
    private int deathCount, stuckSpells, eventCount, strandings, brokenSeen = -1;
    private long lastStranding;
    private Boolean reportedNight;
    private float reportedHealth = 20;
    private java.util.UUID reportedFoe;
    private PortalRunPlanner.Stage loggedStage;
    private StrategyAdvice advice;
    private long adviceUntil;
    /** Habits this player keeps in this world (F-19c), from its notes. */
    private final java.util.EnumSet<PlanPreferences.Habit> habits = java.util.EnumSet.noneOf(PlanPreferences.Habit.class);
    /** Game time from which a player that learned to shelter early digs in: the last of the afternoon. */
    static final long DUSK = 11_500;

    /** Something worth telling the strategist, in game seconds; the last sixteen are kept. */
    private void event(String text) {
        event(text, true);
    }

    /** As {@link #event(String)}; {@code news} false for what the strategist need not be asked about again. */
    private void event(String text, boolean news) {
        if (events.size() >= 16) events.removeFirst();
        events.addLast("at " + lastTick / 20 + "s: " + text);
        if (news) eventCount++;
    }

    /** How many events the player has reported: a strategist that follows play asks again when this moves on. */
    int eventCount() { return eventCount; }

    /** The last {@code count} events, oldest first, as logged: what the player can tell of its run lately (E-20a). */
    java.util.List<String> lastEvents(int count) {
        var all = new java.util.ArrayList<>(events);
        return java.util.List.copyOf(all.subList(Math.max(0, all.size() - count), all.size()));
    }

    /**
     * Report what is happening as it happens, for a strategist that follows play: a fight with a new foe, a heavy hit
     * since the last report, nightfall and daybreak.
     */
    private void noteHappenings(ServerPlayerEntity player) {
        boolean dark = player.getServerWorld().isNight() && player.getServerWorld().getDimension().hasSkyLight();
        if (reportedNight != null && dark != reportedNight) event(dark ? "night fell" : "day broke");
        reportedNight = dark;
        float health = player.getHealth();
        if (health <= reportedHealth - 6) {
            var source = player.getRecentDamageSource();
            String by = source == null ? "" : source.getAttacker() != null
                    ? " by a " + Registries.ENTITY_TYPE.getId(source.getAttacker().getType()).getPath() : " by " + source.getName();
            event("hurt to " + Math.round(health) + "/20" + by);
            reportedHealth = health;
        } else if (health > reportedHealth) {
            reportedHealth = health; // Healed: the next heavy hit counts from here.
        }
    }

    int deaths() { return deathCount; }
    int stuckSpells() { return stuckSpells; }

    /**
     * Game ticks worked at a leg step spent by its one spell a stall with still no headway (F-25c6k3, slice e): no second
     * spell or rescue, but stuck time all the same, for the run record's stuck minutes. Kept across a restart.
     */
    private long legLatchedTicks;

    long legLatchedTicks() { return legLatchedTicks; }

    /**
     * Passes on which the campaign gained something or stood on new ground, the watchdog's own progress (F-25c6k3, slice
     * f): the End leg's clock judges a pass with nothing of its own to do by this growing.
     */
    private long progressMarks;

    long progressMarks() { return progressMarks; }

    /**
     * The tick its goal last gained something (material progress, the watchdog's measure less new ground), 0 if none yet
     * (F-27a). New ground is left out: a replay's goal starts with no ground seen, so its first step anywhere would count.
     */
    long lastGain() { return lastGain; }
    private long lastGain;

    /** How many places in a row the watchdog has given up on, the latest included (0 once it gets on). */
    int stuckLevel() { return stuckLevel; }
    Optional<Death> lastDeath() { return Optional.ofNullable(deathsSeen.peekLast()); }

    /** The deaths after the first {@code seen} it had, oldest first, as many of them as it still holds (the last eight). */
    List<Death> deathsAfter(int seen) {
        int fresh = Math.min(deathCount - seen, deathsSeen.size());
        if (fresh <= 0) return List.of();
        var held = new java.util.ArrayList<>(deathsSeen);
        return List.copyOf(held.subList(held.size() - fresh, held.size()));
    }

    /** How many times its last pickaxe broke below ground (E-46), and the game time of the latest. */
    int strandings() { return strandings; }

    long lastStranding() { return lastStranding; }

    /** The stance in force: the strategist's while it holds, else pressing on. */
    StrategyAdvice.Stance stance() {
        return advice != null && lastTick < adviceUntil ? advice.stance() : StrategyAdvice.Stance.PRESS_ON;
    }

    /**
     * Take a strategist's advice: a stance and a focus for a while, the places it names marked as danger for a while
     * too, and a habit its note teaches kept from now on (or one it retires dropped).
     */
    void advise(StrategyAdvice advice, long tick) {
        advise(advice, tick, ADVICE_TICKS);
    }

    /** As {@link #advise(StrategyAdvice, long)}, holding for {@code holdTicks} of game time. */
    void advise(StrategyAdvice advice, long tick, long holdTicks) {
        this.advice = advice;
        adviceUntil = tick + holdTicks;
        for (StrategyAdvice.Place place : advice.avoid()) markDanger(new BlockPos(place.x(), place.y(), place.z()), tick + DANGER_TICKS / 4);
        if (advice.habit() != PlanPreferences.Habit.NONE) habits.add(advice.habit());
        habits.remove(advice.retire());
        if (!advice.queue().isEmpty()) queue = queue.advise(advice.queue());
        // The strategist's own answer is not news to it.
        event("strategist advised " + advice.stance() + (advice.focus() == PlanPreferences.Focus.NONE ? "" : ", " + advice.focus() + " first")
                + (advice.reason().isEmpty() ? "" : ": " + advice.reason())
                + (advice.queue().isEmpty() ? "" : "; queued " + String.join(", ", advice.queue().stream()
                        .map(w -> w.count() + " " + w.need().words(w.count())).toList()))
                + advice.advised().map(a -> "; advised " + a.words()).orElse(""), false);
    }

    /**
     * The follow-up queue (F-19e, F-25c7): what the strategist added for the tasks ahead, kept until met or until
     * its task is behind the player. The objectives' own requirements are assessed afresh on each pass and are not
     * kept here.
     */
    private TaskQueue queue = TaskQueue.EMPTY;

    TaskQueue queue() { return queue; }

    /** The queue as the player's memory holds it, or as the End leg settled it. */
    void queue(TaskQueue kept) { queue = java.util.Objects.requireNonNull(kept); }

    /** The queue in play for both goals: the tasks ahead assessed each pass, chunks taken on the way, gates. */
    private final FollowUps followUps = new FollowUps(this);
    /** When it last said it takes an errand it had left, in its own ticks (F-25c6k15a, log only). */
    private long heldErrandSaidAt = Long.MIN_VALUE / 2;

    FollowUps followUps() { return followUps; }

    /** The tasks ahead of the goal before its portal is lit: the portal itself, and for the End goal all the rest. */
    private java.util.Set<dev.kindred.core.guide.Objective> portalAhead() {
        return endGoal() ? java.util.EnumSet.allOf(dev.kindred.core.guide.Objective.class)
                : java.util.EnumSet.of(dev.kindred.core.guide.Objective.NETHER_PORTAL, dev.kindred.core.guide.Objective.SURVIVAL);
    }

    /** Items the queue still wants: never dropped to make room, and walked back for when they drop nearby. */
    private Set<Item> wanted = Set.of();

    void wanted(Set<Item> items) { wanted = Set.copyOf(items); }

    /** The habits kept in this world, as the player's memory holds them. */
    void habits(java.util.Set<PlanPreferences.Habit> kept) {
        habits.clear();
        habits.addAll(kept);
        habits.remove(PlanPreferences.Habit.NONE);
    }

    /** The focus in force: the strategist's while its advice holds. */
    PlanPreferences.Focus focus() {
        return advice != null && lastTick < adviceUntil ? advice.focus() : PlanPreferences.Focus.NONE;
    }

    /** What the planner keeps to beyond the route: the habits, and the focus in force. */
    PlanPreferences preferences() {
        return new PlanPreferences(habits, focus(), pace, advice != null && lastTick < adviceUntil ? advice.approach() : null);
    }

    /** The playbook's mode (F-25c8): speedrun when the player's playstyle is, else normal play. */
    private dev.kindred.core.guide.Playbook.Mode pace = dev.kindred.core.guide.Playbook.Mode.NORMAL;

    void pace(dev.kindred.core.guide.Playbook.Mode mode) { pace = java.util.Objects.requireNonNull(mode); }

    /** Places the player itself has reported: where it died, and the danger zones it marked. */
    List<StrategyAdvice.Place> reportedPlaces() {
        var places = new java.util.ArrayList<StrategyAdvice.Place>();
        for (Death death : deathsSeen) places.add(new StrategyAdvice.Place(death.pos().getX(), death.pos().getY(), death.pos().getZ()));
        for (DangerZone zone : dangerZones) places.add(new StrategyAdvice.Place(zone.center().getX(), zone.center().getY(), zone.center().getZ()));
        return places;
    }

    /** What the strategist is told: where the player is, what it has, where the route stands, and what happened. */
    String strategyReport(ServerPlayerEntity player, String name, List<String> memory) {
        return strategyReport(player, name, memory, List.of());
    }

    /**
     * As {@link #strategyReport(ServerPlayerEntity, String, List)}, what happened told from the player's latest Chronicle
     * page and only the events since it (F-33), when it has one; its whole list of events when not.
     */
    String strategyReport(ServerPlayerEntity player, String name, List<String> memory, List<dev.kindred.core.chronicle.Chronicle.Summary> chronicle) {
        var world = player.getServerWorld();
        var s = lastSnapshot;
        var out = new StringBuilder();
        long time = world.getTimeOfDay() % 24_000;
        out.append("Player ").append(name).append(", ").append(world.getRegistryKey().getValue().getPath())
                .append(", day ").append(world.getTimeOfDay() / 24_000 + 1).append(world.isNight() ? ", night" : ", daytime")
                .append(" (time ").append(time).append(").\n");
        BlockPos at = player.getBlockPos();
        out.append("Position ").append(at.getX()).append(' ').append(at.getY()).append(' ').append(at.getZ())
                .append(underground(player) ? ", below ground" : ", on the surface")
                .append(groundBelow(player) ? "" : ", on an island over the void").append(".\n");
        out.append("Health ").append(Math.round(player.getHealth())).append("/20, food ").append(player.getHungerManager().getFoodLevel()).append("/20");
        if (s != null) out.append(", food items carried ").append(s.edibleFood());
        out.append(".\n");
        out.append("Stage: ").append(stageLabel(stage)).append(". Doing: ").append(progress).append(".\n");
        if (s != null) {
            out.append("Gear: pickaxe tier ").append(s.pickaxeTier()).append(" (").append(s.pickaxes()).append(" carried), sword tier ").append(s.swordTier())
                    .append(s.shields() > 0 ? ", a shield" : ", no shield").append(s.chestArmorTier() > 0 ? ", a chestplate" : ", no armour").append(".\n");
            out.append("Materials: ").append(s.woodUnits()).append(" planks' worth of wood, ").append(s.sticks()).append(" sticks, ")
                    .append(s.cobble()).append(" cobblestone, ").append(s.coal()).append(" coal, ").append(s.rawIron()).append(" raw iron, ")
                    .append(s.ironIngots()).append(" iron ingots, ").append(s.emptyBuckets() + s.waterBuckets()).append(" buckets, ")
                    .append(s.diamonds()).append(" diamonds, ").append(s.obsidian()).append(" obsidian.\n");
        }
        out.append("Deaths so far: ").append(deathCount).append(". No-progress spells: ").append(stuckSpells).append(".\n");
        out.append("Stance in force: ").append(stance()).append(", focus ").append(focus())
                .append(preferences().recommended().map(a -> ", way advised " + a).orElse("")).append(".\n");
        out.append("Pace: ").append(pace == dev.kindred.core.guide.Playbook.Mode.SPEEDRUN ? "speedrun (the quickest way of each part)"
                : "normal play (a speedrunner's way only when the chance is at hand)").append(".\n");
        out.append("Habits kept in this world: ").append(habits.isEmpty() ? "none" : habits.toString()).append(".\n");
        if (atlas != null) {
            out.append("Its atlas: ").append(atlas.explored()).append(" chunks known");
            for (var resource : List.of(dev.kindred.core.atlas.Atlas.Resource.IRON, dev.kindred.core.atlas.Atlas.Resource.DIAMOND)) {
                atlas.lastSeen(resource).ifPresent(seen -> out.append("; ").append(resource == dev.kindred.core.atlas.Atlas.Resource.IRON ? "iron" : "diamonds")
                        .append(" last seen at ").append(seen.at().x()).append(" ").append(seen.at().y()).append(" ").append(seen.at().z()));
            }
            out.append(".\n");
        }
        out.append("Queue: ").append(followUps.describe(player)).append('\n');
        var history = dev.kindred.core.chronicle.Chronicle.reportHistory(chronicle, List.copyOf(events), 0, 1, 4);
        if (!history.isEmpty()) {
            out.append(chronicle.isEmpty() ? "Recent events, oldest first:\n" : "Its chronicle, then events since, oldest first:\n");
            for (String e : history) out.append("- ").append(e).append('\n');
        }
        if (!dangerZones.isEmpty()) {
            out.append("Danger zones:");
            for (DangerZone zone : dangerZones) {
                if (zone.until() > lastTick) out.append(' ').append(zone.center().toShortString().replace(",", "")).append(';');
            }
            out.append('\n');
        }
        if (!memory.isEmpty()) {
            out.append("Your notes from earlier in this world:\n");
            for (String note : memory) out.append("- ").append(note).append('\n');
        }
        return out.toString();
    }
    WorldKnowledge knowledge() { return knowledge; }

    /** Its own break or place at {@code pos} (F-22c135j1): its memory of the cell let go as the world now has it. */
    void edited(ServerWorld world, BlockPos pos) { knowledge.edited(world, pos); }

    /** The server's customs to lean on (E-47), or none. */
    void customs(dev.kindred.core.customs.ServerCustoms given) { customs = given; }

    /**
     * The height its steps for {@code ore} dig toward: its own, moved toward the height this server's people mine it
     * at, at most three tenths of the way and eight blocks (E-47); its own while no one who opted in has mined enough.
     */
    int depth(dev.kindred.core.customs.ServerCustoms.Ore ore) {
        return customs == null ? ownDepth(ore) : customs.blend(ore, ownDepth(ore));
    }

    private static int ownDepth(dev.kindred.core.customs.ServerCustoms.Ore ore) {
        return switch (ore) {
            case COAL -> COAL_TARGET;
            case IRON -> IRON_TARGET;
            case DIAMOND -> DIAMOND_TARGET;
        };
    }

    /** {@link #depth}, said in the log when it moves. */
    private int depth(ServerPlayerEntity player, dev.kindred.core.customs.ServerCustoms.Ore ore) {
        int depth = depth(ore), own = ownDepth(ore);
        Integer said = depthsSaid.put(ore, depth);
        if (said == null ? depth != own : said != depth) {
            KindredMod.LOGGER.info(depth == own ? "{} mines {} toward y {}, its own depth"
                            : "{} mines {} toward y {}, leaning toward the depth this server's people mine it at",
                    player.getName().getString(), ore.name().toLowerCase(java.util.Locale.ROOT), depth);
        }
        return depth;
    }

    /**
     * The player's atlas (F-30), or none. What it sees of iron, diamonds, coal, lava, water, trees and a fortress's or a
     * stronghold's blocks, as WorldKnowledge remembers them (in its line of sight, exposed to air), goes into it.
     */
    void atlas(dev.kindred.core.atlas.Atlas given) {
        if (given == atlas) return;
        atlas = given;
        knowledge.onFirstSight(given == null ? null : (kind, pos) -> {
            var resource = resource(kind);
            if (resource != null && atlasWorld != null) atlas.sighted(resource, place(atlasWorld, pos), atlasWorld.getTime(), null);
        });
        // What it saw before its atlas was read from its file goes in now: the file is read off the thread, after the
        // first looks round.
        if (given == null || atlasWorld == null) return;
        for (var kind : WorldKnowledge.Kind.values()) {
            var resource = resource(kind);
            if (resource == null) continue;
            for (BlockPos pos : knowledge.all(kind)) given.sighted(resource, place(atlasWorld, pos), atlasWorld.getTime(), null);
        }
    }

    dev.kindred.core.atlas.Atlas atlas() { return atlas; }

    /** An atlas read back from its file at this start, its sightings to be remembered again at the next look (F-30d). */
    private dev.kindred.core.atlas.Atlas recall;

    /**
     * F-30d: what the player saw before this start, as its atlas kept it, put back into what its plan remembers, once,
     * at its next look round: the ores, lava, water and trees it saw in the world it stands in. Only what it perceived
     * (the atlas holds nothing else), and each checked against the world before use; without a restart there is no
     * atlas read from a file, so nothing is recalled.
     */
    void recall(dev.kindred.core.atlas.Atlas from) { recall = from; }

    private void recallSightings(ServerPlayerEntity player) {
        var from = recall;
        recall = null;
        if (from == null) return;
        var key = player.getServerWorld().getRegistryKey().getValue();
        var recalled = AtlasRecall.recallable(from, key.getPath()); // As the atlas keeps it (place()).
        for (var r : recalled) knowledge.recall(key.toString(), r.kind(), new BlockPos(r.x(), r.y(), r.z()));
        if (!recalled.isEmpty()) KindredMod.LOGGER.info("{} recalls {} sighting(s) its atlas kept from before this start", player.getName().getString(), recalled.size());
    }

    /** The atlas's name for what WorldKnowledge has seen, or none for what it does not keep. */
    static dev.kindred.core.atlas.Atlas.Resource resource(WorldKnowledge.Kind kind) {
        return switch (kind) {
            case IRON_ORE -> dev.kindred.core.atlas.Atlas.Resource.IRON;
            case DIAMOND_ORE -> dev.kindred.core.atlas.Atlas.Resource.DIAMOND;
            case COAL_ORE -> dev.kindred.core.atlas.Atlas.Resource.COAL;
            case LAVA -> dev.kindred.core.atlas.Atlas.Resource.LAVA;
            case WATER -> dev.kindred.core.atlas.Atlas.Resource.WATER;
            case LOG -> dev.kindred.core.atlas.Atlas.Resource.TREES;
            case NETHER_BRICK -> dev.kindred.core.atlas.Atlas.Resource.FORTRESS;
            case STONE_BRICK, END_PORTAL_FRAME -> dev.kindred.core.atlas.Atlas.Resource.STRONGHOLD;
            default -> null;
        };
    }

    /** A block as the atlas keeps it: its dimension by name ({@code overworld}, {@code the_nether}, {@code the_end}). */
    static dev.kindred.core.atlas.Atlas.Place place(ServerWorld world, BlockPos pos) {
        return new dev.kindred.core.atlas.Atlas.Place(world.getRegistryKey().getValue().getPath(), pos.getX(), pos.getY(), pos.getZ());
    }

    /** Which goal this campaign serves: the portal alone, or on from it to the End portal. */
    void pursue(SurvivalGoal goal) {
        SurvivalGoal was = this.goal;
        this.goal = goal == SurvivalGoal.STRONGHOLD || goal == SurvivalGoal.DRAGON ? goal : SurvivalGoal.NETHER_PORTAL;
        if (this.goal != was) answers.bump(); // A new goal: a new decision due (F-25c6j8).
    }

    /** On past the portal toward the End: to its portal, or on to beat the dragon. */
    boolean endGoal() {
        return goal == SurvivalGoal.STRONGHOLD || goal == SurvivalGoal.DRAGON;
    }

    /** Whether the server allows the dragon fight now (E-39a): without it, the dragon goal stops at the End portal. */
    private boolean dragonAllowed;

    void dragonAllowed(boolean allowed) { dragonAllowed = allowed; }

    /** Into the End and on to the dragon: the goal asks for it and the server allows it. */
    boolean dragonFight() { return goal == SurvivalGoal.DRAGON && dragonAllowed; }

    SurvivalGoal goal() { return goal; }

    /** The leg past the portal, for the runtime's announcements and the eye throws' results. */
    StrongholdLeg stronghold() { return stronghold; }

    /** Its place in the team's run (E-40a): whether a teammate builds the team's portal. */
    void team(PortalRunPlanner.Team team) { this.team = team; }

    /** Whether a teammate in its sight holds under {@link FoodStock#LOW} food points (F-25c4ej): it leaves that one the herd. */
    void mateShort(boolean mateShort) { this.mateShort = mateShort; }

    /** Whether it has a portal of its own under way: a site chosen for one, not a teammate's (E-40a). */
    boolean portalBegun() { return portalSite != null && !portalAdopted; }

    /** Whether its portal is a teammate's, taken as its own once lit. */
    boolean portalAdopted() { return portalAdopted; }

    /** The site of its own portal, for a teammate to take up once it is lit. */
    Optional<PortalSite> portalSite() { return portalAdopted ? Optional.empty() : Optional.ofNullable(portalSite); }

    /**
     * A teammate's lit portal taken as its own (E-40a): the run's one portal, so its goal is done with it and its way
     * to the Nether goes through it. Not over a portal of its own already begun.
     */
    void adoptPortal(PortalSite site) {
        if (portalSite != null && !portalAdopted) return;
        portalSite = site;
        portalAdopted = true;
    }

    /** A portal block of the player's own lit portal, when it stands in the Overworld and is lit. */
    Optional<BlockPos> litPortal(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        if (portalSite == null || world.getRegistryKey() != net.minecraft.world.World.OVERWORLD) return Optional.empty();
        BlockPos inside = portalSite.at(1, 1);
        return world.isChunkLoaded(inside) && world.getBlockState(inside).isOf(Blocks.NETHER_PORTAL) ? Optional.of(inside) : Optional.empty();
    }

    /** Whether the player is a manhunt hunter still making its kit (M-02a): its follow-ups ask for the kit first. */
    boolean huntersKit() { return huntersKit; }

    void huntersKit(boolean gearing) { huntersKit = gearing; }

    long lastTick() { return lastTick; }

    /** The server's edit policy for work outside the goal's own passes, as a build's needs (E-08c). */
    void policy(EditPolicy.ServerPolicy policy) { this.policy = policy; }

    /**
     * The next step toward holding {@code wanted} iron ingots for work of the player's own beyond the run (E-45e: rails
     * and a minecart to bring a villager home), planned as the run plans its iron ({@link PortalRunPlanner#ironFor})
     * and carried out by the run's own steps: ore in sight, then the caves it knows, then down to where iron is; fuel,
     * a furnace and the smelt. Empty once it holds them, or where it cannot from here.
     */
    /**
     * Where the player stands and the server's tick, kept as {@code plan()} keeps them, for a caller that asks the run's
     * steps of it with no goal of its own (a build's gather, look, route or climb), whose plan never runs (F-22c115).
     * Left at the world's origin, every refused walk was counted as from one place, and its stranding never lapsed as
     * the player moved: a cabin's three refused walks to stone in its pit kept the field's twelve logs out as "stranded
     * from 0, 0, 0", its build turning between a walk out to look for logs and its way back up to the build.
     */
    private void standing(NativePlayerBody body) {
        var player = body.entity();
        lastFeet = player.getBlockPos().toImmutable();
        lastTick = Math.max(lastTick, player.getServerWorld().getServer().getTicks());
    }

    Optional<Task> ironFor(NativePlayerBody body, EditPolicy.ServerPolicy policy, int wanted) {
        this.policy = policy;
        lastFeet = body.entity().getBlockPos().toImmutable();
        var snapshot = snapshot(body);
        return PortalRunPlanner.ironFor(snapshot, facts(body.entity()), wanted).flatMap(step -> realize(step, snapshot, body, policy));
    }

    /**
     * The End trip's Prepare stage, a stone pickaxe or sword it has no makings or table for (F-25c6k3j): this run's own next
     * step toward it ({@link PortalRunPlanner#toward}), with its task, as {@link #ironFor} gives iron's. Empty when that
     * step has no task either.
     */
    Optional<Map.Entry<PortalRunPlanner.Step, Task>> makingsFor(NativePlayerBody body, EditPolicy.ServerPolicy policy, String item) {
        return makingsFor(body, policy, item, false, null);
    }

    /**
     * As {@link #makingsFor(NativePlayerBody, EditPolicy.ServerPolicy, String)}; for Prepare's spare pickaxe ({@code spareStone}
     * not null), {@link PortalRunPlanner#toward}'s spare rules, and its stone only by {@code spareStone} (F-25c6j5's, kept off
     * its portal and its floor), never the plain gather that dug below its floor.
     */
    Optional<Map.Entry<PortalRunPlanner.Step, Task>> makingsFor(NativePlayerBody body, EditPolicy.ServerPolicy policy, String item, boolean spare,
                                                                 java.util.function.Supplier<Optional<Task>> spareStone) {
        this.policy = policy;
        lastFeet = body.entity().getBlockPos().toImmutable();
        var snapshot = snapshot(body);
        return PortalRunPlanner.toward(snapshot, facts(body.entity()), item, spare)
                .flatMap(step -> (spare && step.action() == PortalRunPlanner.Action.GATHER_STONE ? spareStone.get() : realize(step, snapshot, body, policy))
                        .map(task -> Map.entry(step, task)));
    }

    /** Its clock and its reach for arming itself first after a death (F-25c6k11). */
    private final ArmFirst armFirst = new ArmFirst();
    private long armSaidAt = Long.MIN_VALUE / 2, armStepAt = Long.MIN_VALUE / 2;
    /** Why a walk on another errand is stopped for a weapon (F-25c6k11). */
    static final String WEAPON_FIRST = "No weapon held; one first";

    /** Its plan has a step toward a weapon now, and {@code running} is a walk out on another errand (F-25c6k11). */
    private boolean weaponFirstStops(Task running) {
        if (lastTick - armStepAt > 40) return false;
        String label = running.label();
        return label.startsWith("Explore ") && label.contains("animals") || label.startsWith("Walk to gravel") || label.startsWith("To where it last saw game");
    }
    private String armSaid = "";
    /** While it digs for the stone of its first weapon: dangers on its own level or over it are not below it (F-25c6k11). */
    private boolean armDig;
    /** For its line only: the last such danger that would have kept it from digging, and when it was last said. */
    private BlockPos armPassed;
    private long armPassedSaidAt = Long.MIN_VALUE / 2;

    /** A sword or an axe of stone or better held, as {@code StrongholdRunPlanner.armed} has it (F-25c6j6). */
    static boolean holdsWeapon(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) if (weapon(inventory.getStack(slot))) return true;
        return false;
    }

    private static boolean weapon(ItemStack stack) {
        return (stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES)) && tier(stack.getItem()) >= 2;
    }

    /**
     * The next step toward a weapon with none held after a death (F-25c6k11): game in sight first when hungry, then the run's
     * own chain to a stone sword. A tree farther from where it woke than {@link ArmFirst} allows gives nothing, and its plan
     * goes on. What it dropped at its death comes before this, as it did.
     */
    private Optional<Task> armStep(NativePlayerBody body, EditPolicy.ServerPolicy policy, long tick) {
        var player = body.entity();
        if (player.getHungerManager().getFoodLevel() <= 14) {
            Optional<Task> game = hunt(body).filter(task -> !task.label().contains("last saw") && !task.label().contains("where it saw"));
            if (game.isPresent() && setAside.getOrDefault(game.get(), Long.MIN_VALUE) <= tick) return armSaid(player, game.get());
        }
        Optional<Task> task = makingsFor(body, policy, "stone_sword").map(Map.Entry::getValue);
        // Stone lies under it: a mob met or its killer on the ground it stands on is no danger below, so it digs down there all
        // the same, never a walk out unarmed to look for stone. A danger truly lower down keeps it off, as before.
        if (task.isPresent() && task.get().label().endsWith(" for stone") && task.get().label().startsWith("Explore ") && groundBelow(player)) {
            Direction before = digDirection();
            armDig = true;
            armPassed = null;
            Optional<Task> dig = digDown(body, player.getBlockY() - 6, "Dig for stone");
            armDig = false;
            if (dig.isPresent() && armPassed != null && lastTick - armPassedSaidAt >= 20) {
                armPassedSaidAt = lastTick;
                KindredMod.LOGGER.info("{} digs for its first weapon's stone at {} with a danger marked at {}, not below it (F-25c6k11)",
                        player.getName().getString(), player.getBlockPos().toShortString(), armPassed.toShortString());
            }
            if (dig.isEmpty()) digDirection(before);
            else task = dig;
        }
        if (task.isEmpty() || setAside.getOrDefault(task.get(), Long.MIN_VALUE) > tick) return Optional.empty();
        BlockPos to = position(task.get().args());
        boolean look = task.get().label().startsWith("Explore ") || task.get().label().startsWith("Cut through ");
        if (to != null && !armFirst.near(to.getX(), to.getZ(), look)) return Optional.empty();
        armFirst.step(tick, look);
        return armSaid(player, task.get());
    }

    /** The step said when it changes, at most once a second. */
    private Optional<Task> armSaid(ServerPlayerEntity player, Task task) {
        if (!task.label().equals(armSaid) && lastTick - armSaidAt >= 20) {
            armSaid = task.label();
            armSaidAt = lastTick;
            KindredMod.LOGGER.info("{} has no weapon: one first, {} of {} ticks of daylight spent: {} (F-25c6k11)",
                    player.getName().getString(), armFirst.spent(), ArmFirst.BOUND_TICKS, task.label());
        }
        return Optional.of(task);
    }

    /** Logs for the pickaxes its dig down to the portal lacks (F-25c6k6), by this run's own step for them. */
    Optional<Task> logsFor(NativePlayerBody body, EditPolicy.ServerPolicy policy, String why) {
        this.policy = policy;
        lastFeet = body.entity().getBlockPos().toImmutable();
        return realize(new PortalRunPlanner.Step(PortalRunPlanner.Action.GATHER_LOGS, "", 2, PortalRunPlanner.Stage.WOOD, why), snapshot(body), body, policy);
    }

    /** A tree it remembers within {@code reach}, or sees from afar within it (F-25c6k6): its own knowledge only. */
    boolean treeWithin(ServerPlayerEntity player, int reach) {
        BlockPos feet = player.getBlockPos();
        return knowledge.nearest(player.getServerWorld(), WorldKnowledge.Kind.LOG, feet, p -> p.getSquaredDistance(feet) <= (double) reach * reach).isPresent()
                || treeSeen != null && treeSeen.isWithinDistance(feet, reach) || toldTrees != null && toldTrees.isWithinDistance(feet, reach);
    }

    /** Its own table, set down for a pickaxe on the way down, back in hand (F-25c6k6); empty with one carried, or none of its own in reach. */
    Optional<Task> tableBack(NativePlayerBody body) {
        return pickUpWorkstation(body, snapshot(body)).filter(task -> task.label().equals("Pick up the crafting table"));
    }

    /** Bounded perception each tick; cheap enough to run while other work proceeds. */
    void observe(ServerPlayerEntity player) {
        if (forgetsAs == null) {
            // A memory changes only by its own act, a sight line to the cell, or its arrival there (F-22c135j1).
            forgetsAs = player.getName().getString();
            knowledge.onForgotten((kind, pos, why) -> KindredMod.LOGGER.info("{} memory forgotten: {} at {}, {} (F-22c135j1)", forgetsAs, kind,
                    pos.toShortString(), switch (why) {
                        case OWN_EDIT -> "its own break or place";
                        case SEEN -> "seen changed";
                        case REACHED -> "reached and found changed";
                    }));
            // Log only: a ghost answered, kept unseen where the rule before pruned it from afar; at most once a second.
            knowledge.onKeptUnseen((kind, pos) -> {
                if (lastTick - keptUnseenSaidAt < 20) return;
                keptUnseenSaidAt = lastTick;
                KindredMod.LOGGER.info("{} memory kept unseen: {} at {}, changed out of its sight; answered from memory (F-22c135j1)", forgetsAs, kind, pos.toShortString());
            });
        }
        atlasWorld = player.getServerWorld();
        if (recall != null) recallSightings(player);
        knowledge.scan(player);
    }

    /** A task of its plan dispatched (M-06m3a): a swim back to the dry ground it stood on counts as set out from here. */
    void taskStarted(Task task, ServerPlayerEntity player) {
        answers.bump(); // A task started: a new decision due (F-25c6j8).
        stronghold.taskStarted(task); // The onward step running, if it is this one (F-25c6p1); what the leg's clocks count (F-25c6k5).
        // A walk but a leg of its own way back, which has dips of its own: noted where it set out (F-25c6k16).
        walkedDown.setOut(task != null && "native_goto".equals(task.skill()) && !task.label().endsWith(OWN_WAY_BACK) ? cell(player.getBlockPos()) : null);
        // A swim for the shore it sees, set out from here: the next for the same stand must set out nearer (F-25c4ec).
        if (task != null && TO_SEEN_SHORE_LABEL.equals(task.label()) && shoreOffered != null) {
            BlockPos at = player.getBlockPos();
            seenShore.setOut(new dev.kindred.core.route.Cell(shoreOffered.getX(), shoreOffered.getY(), shoreOffered.getZ()),
                    new dev.kindred.core.route.Cell(at.getX(), at.getY(), at.getZ()));
            return;
        }
        // Back to the dry ground its dig down to the portal is to begin from, set out from here (F-25c6k4).
        if (task != null && StrongholdLeg.TO_DRY_START.equals(task.label())) stronghold.dryStartSetOut(player.getBlockPos());
        if (task == null || !BACK_TO_DRY_LABEL.equals(task.label())) return;
        BlockPos feet = player.getBlockPos();
        String dim = player.getServerWorld().getRegistryKey().getValue().toString();
        dryMemory.setOut(dim, new dev.kindred.core.route.Cell(feet.getX(), feet.getY(), feet.getZ()));
        KindredMod.LOGGER.info("{} swim back set out: from {} to {}", player.getName().getString(), feet.toShortString(),
                dryMemory.cell().map(c -> c.x() + ", " + c.y() + ", " + c.z()).orElse("none"));
    }

    void taskFinished(Task task, boolean completed, long tick) {
        taskFinished(task, completed, tick, "");
    }

    /** As {@link #taskFinished(Task, boolean, long)}, with why a task that did not go did not: the runtime's word for it. */
    /**
     * Placements and beds refused with nothing placed because the player's inventory changed between their note of it and
     * their turn (a drop picked up meanwhile): tried again at once a couple of times a cell, then set aside as any other
     * refusal (F-25c4eg, which took in F-25c4ct's frame and F-25c6i3g's cover, each tried again without bound before).
     */
    private final StaleRetry staleRetry = new StaleRetry();

    void taskFinished(Task task, boolean completed, long tick, String why) {
        stronghold.taskEnded(task); // No longer running onward (F-25c6p1).
        if (task != null && task.equals(homeStep)) homeStep = null; // The next step home (F-25c6i7).
        answers.bump(); // Finished, whichever way (completed, failed, BLOCKED, refused at dispatch): a new decision due (F-25c6j8).
        StaleRetry.Verdict bedStale = bedTaskEnded(task, completed, why);
        // A dig in its pit in the open that did not go: the pit given up at once, not stood in open (F-25c4di1h, the lead's
        // ruling). In the gate one dig was refused "Nothing solid to break" and it stood in its open pit 388 ticks until shot.
        if (task != null && !completed && task.label().startsWith(PIT_DIG) && pitTop != null) {
            KindredMod.LOGGER.info("F-25c4di1h: {} gives up its pit at {}: its dig refused ({}), after {} ticks (tick {})", pitWho,
                    pitTop.toShortString(), why == null || why.isEmpty() ? "no reason given" : why, tick - pitSince, tick);
            pitTop = null;
            pitGivenUpUntil = tick + PIT_LIMIT;
        }
        // A swim back to the dry ground it last stood on that did not get there: that cell given up, and as before (M-06m3).
        if (task != null && !completed && BACK_TO_DRY_LABEL.equals(task.label())) dryMemory.swimFailed();
        // A swim for the shore it saw that did not get there: that stand given up until it stands dry again (F-25c4ec).
        if (task != null && !completed && TO_SEEN_SHORE_LABEL.equals(task.label())) seenShore.swimFailed();
        if (task != null && !completed && StrongholdLeg.TO_DRY_START.equals(task.label())) stronghold.dryStartMissed(); // F-25c6k4
        roomDropEnded(task, completed);
        if (task != null && completed) {
            completedForTest.add(task.label());
        }
        // The water fetch's halves (F-35o): a step of its search's tunnel for water, or of its walk to look cutting a way
        // through for water, and its climb or way back for water. In a staged pit the walk's cut went a block into the rock
        // and its way back walked it out again, by turns, as the search's tunnel had on 303 (NativeWaterCutGameTests).
        if (task != null && completed && waterDigLabel(task.label()) && position(task.args()) != null) {
            if (waterDug.size() < 4_096) waterDug.add(position(task.args()).asLong());
            waterHoldBegins();
        }
        // A bucket that could not be filled where it stood: not asked for again there for a minute, now that water in reach is
        // filled from whatever became of a walk to it (F-35o).
        if (task != null && !completed && fillingBucket(task) && position(task.args()) != null) cellsAside.until(position(task.args()).asLong(), tick + 1200);
        if (task != null && !completed) {
            if (blocked.size() >= 5) blocked.removeFirst();
            blocked.addLast("at " + tick / 20 + "s: " + task.label() + (why == null || why.isBlank() ? "" : " - " + why));
        }
        if (task != null && task.label().startsWith(OVERHEAD + ": ")) overheadFinished(task, completed, why);
        // The site's clearing walked there, or tried to: that place is tried, whether the walk got there or not (F-25c4aj).
        if (task != null && clearWalk != null && "native_goto".equals(task.skill()) && clearWalk.equals(position(task.args()))) {
            clearTriedFrom.add(clearWalk.asLong());
            clearWalk = null;
        }
        if (task != null && task.equals(rescueTask)) rescueTaskFinished(completed, why, tick);
        if (task != null) stronghold.taskFinished(task, completed, tick);
        if (task != null && task.equals(relocateWalk)) relocateWalk = null; // Ended, however: the next look judges it.
        // Logs cut at trees it has not told its team of: told once, for a teammate short of wood to walk to (F-25c4cc). Logs
        // cut where it was told of trees: it got there.
        if (task != null && completed && "native_break".equals(task.skill()) && task.label().startsWith("Mine logs at") && position(task.args()) != null) {
            BlockPos cut = position(task.args()).toImmutable();
            if (treesTold.stream().noneMatch(told -> told.isWithinDistance(cut, TREES_APART))) {
                if (treesTold.size() < 64) treesTold.add(cut);
                treesFound = cut;
            }
            if (toldTrees != null && toldTrees.isWithinDistance(cut, TREES_APART)) toldTrees = null;
        }
        if (task != null) lavaTaskFinished(task, completed, why);
        if (task != null) toldPortalTaskFinished(task, completed, why);
        // Its walks that found no way from about here. A walk that did go somewhere does not end it: a few steps across
        // the chamber it is shut in, or up its own stair, are no way out. Once it stands well off from there, or no walk
        // has failed for a minute, it is stranded no longer.
        // A walk to pick up a drop is not a way out: refused, it says the drop is out of reach, not the player shut in. In
        // NativeBaseGameTests' stone-tools cabin, three refused walks to its own cobblestone in the pit it mined stranded
        // the builder, and its trip for logs then found none, a tree twenty off usable (F-22c73).
        if (task != null && "native_goto".equals(task.skill()) && !completed && !task.label().startsWith("Pick up ")) {
            if (strandedAt != null && strandedAt.getSquaredDistance(lastFeet) <= 3 * 3 && tick - strandedTick <= STRANDED_FOR) {
                strandedWalks++;
            } else {
                strandedAt = lastFeet;
                strandedWalks = 1;
            }
            strandedTick = tick;
        }
        if (task != null && !completed && task.equals(lastRouteEdit) && position(task.args()) != null) {
            // A dig, bridge or pillar on a made way that did not happen (a jump capped by a ceiling, a block that would
            // not place): not there again for a minute, so the next plan goes another way. A flight of stairs that set
            // no step starts from the player's cell: its first step's cell is the one set aside.
            BlockPos aside = position(task.args());
            if ("native_stair".equals(task.skill())) {
                Direction first = Direction.byName(task.args().getOrDefault("dirs", "").split(",")[0]);
                if (first != null) aside = aside.offset(first);
            }
            // A bridge run sets aside the cell it stopped at, by its own report, and nothing when a hit stopped it.
            if ("native_bridge".equals(task.skill())) {
                aside = bridgeStop;
                bridgeStop = null;
            }
            if (aside != null) cellsAside.until(aside.asLong(), tick + 1200);
        }
        // A walk back to a drop: one that ends by it, one more look round and on. One that ends short of it, refused or
        // stopped at the nearest it could get to, passes that drop over for the next nearest, three times at most. A kit
        // scatters over a few blocks as it falls, and in the live pair on 03faab9 each of Sol's three walks back stopped
        // eight to fifteen blocks short of the one drop it went for, and gave up the rest with it (F-25c4s).
        if (task != null && task.label().startsWith("Recover") && dropSite != null) {
            BlockPos aimed = position(task.args());
            boolean reached = aimed != null && lastFeet != null && lastFeet.getSquaredDistance(aimed) <= 1.5 * 1.5;
            if (reached && completed) dropSiteUntil = Math.min(dropSiteUntil, tick + 600);
            else if (aimed != null && ++recoverMisses < RECOVER_TRIES) unreachedDrops.add(aimed.asLong());
            else dropSite = null;
        }
        // A walk to the lava with no route there: that pool is dug toward from now on (F-25c4ad); a fill ends it.
        if (task != null && !completed && "native_goto".equals(task.skill()) && task.label().equals("Cast: walk to the lava")
                && position(task.args()) != null) {
            lavaNoWalk = position(task.args()).toImmutable();
        }
        if (task != null && completed && "native_bucket".equals(task.skill()) && task.label().equals("Cast: fill a bucket with lava")) lavaNoWalk = null;
        // Where its bucket was filled: the lava flowing in there comes from the pocket round it, followed from there (F-25c4cz).
        if (task != null && completed && "native_bucket".equals(task.skill()) && task.label().equals("Cast: fill a bucket with lava")
                && position(task.args()) != null) {
            BlockPos hole = position(task.args()).toImmutable();
            lavaHoles.remove(hole);
            lavaHoles.addLast(hole);
            while (lavaHoles.size() > POCKET_HOLES) lavaHoles.removeFirst();
        }
        // A cell over the pocket it could not open, or a walk back to it that found no way: set aside, not tried again and again.
        if (task != null && !completed && position(task.args()) != null
                && task.label().startsWith(POCKET_OPEN)) {
            cellsAside.put(position(task.args()).asLong(), tick + 1200);
        }
        if (task != null && task.label().startsWith(LAVA_LEG_LABEL)) {
            boolean nearer = completed && lavaLegFrom != null && lavaLegFrom.getSquaredDistance(lastFeet) >= 8 * 8;
            lavaLegStalls = nearer ? 0 : lavaLegStalls + 1;
            lavaLegFrom = null;
            if (lavaLegStalls >= 2 && castLava != null) {
                avoid(castLava, false, tick);
                castLava = null;
                lavaLegStalls = 0;
            }
        }
        if (task != null && completed && "native_bucket".equals(task.skill()) && "pour".equals(task.args().get("mode"))) {
            BlockPos poured = position(task.args());
            if (poured != null) knowledge.remember(WorldKnowledge.Kind.WATER, poured); // It knows where it poured.
        }
        if (task != null && completed && task.label().startsWith("Cut through") && task.label().endsWith("advance") && ++cutAdvances >= 4) {
            exploreStalls = 0; // A few blocks on: try walking again.
            cutAdvances = 0;
        }
        if (task != null && task.label().endsWith(OWN_WAY_BACK) && !"native_wait".equals(task.skill())) wayBackLegEnded("native_break".equals(task.skill()));
        if (task != null && completed && "native_goto".equals(task.skill()) && task.label().endsWith(": back the way it came")) {
            retraceDone = true;
            retraceFrom = lastFeet; // Where it stood when the walk was chosen.
        }
        // Refused ("no walkable route"), the way it came is not asked for again from here for a while, so the climb has its
        // turn: sealed in for the night, every walk back along it was refused, another cell of it each time (F-25c4at).
        if (task != null && !completed && "native_goto".equals(task.skill()) && task.label().endsWith(": back the way it came")) {
            retraceFrom = lastFeet;
            retraceStalledUntil = tick + 600;
        }
        // Ended lower than its run of offers began, done or not (F-25c4at1, F-25c4at2): the climb's own rule, that the way back
        // up never leads down, applied to where the walk ended. Held from where it began, not only where it ended.
        // - F-25c4at1: in iteration 26 the walk back from the step ended a block lower, the stall there lifted as soon as the
        //   climb stepped it up again, and the walk back was offered again, three steps round, for 21 game minutes on batch
        //   1's 31102026 Sol.
        // - F-25c4at2: in iteration 29, batch 2's 31102026 Echo was offered the walk back at y 26 and again two lower, and it
        //   ended refused at y 7; its climb took it back up and the walk back was offered again, about every seven seconds
        //   (707 Sol so from y 65 to 43). A refused walk armed no hold, and the offer again moved where it began.
        if (task != null && "native_goto".equals(task.skill()) && task.label().endsWith(": back the way it came")) {
            // Said once at each walk back's end where this rule and F-25c4at1's would decide differently (F-25c4at2): how often
            // the run's start or a refused walk arms, or withholds, the hold.
            boolean at1 = completed && retraceLastOffer != null && lastFeet.getY() < retraceLastOffer.getY();
            boolean at2 = retraceChosenAt != null && lastFeet.getY() < retraceChosenAt.getY();
            if (at1 != at2 || at2 && !retraceChosenAt.equals(retraceLastOffer)) {
                KindredMod.LOGGER.info("F-25c4at2-marker: {} walk back ended {} at {}, its run began at {}, its last offer at {}: F-25c4at1 {}, F-25c4at2 {}",
                        who, completed ? "done" : "refused", lastFeet.toShortString(), retraceChosenAt == null ? "-" : retraceChosenAt.toShortString(),
                        retraceLastOffer == null ? "-" : retraceLastOffer.toShortString(), at1 ? "hold" : "none", at2 ? "hold" : "none");
            }
            retraceLastOffer = null;
            if (retraceChosenAt != null && lastFeet.getY() < retraceChosenAt.getY()) {
                retraceLowerFrom = retraceChosenAt;
                retraceLowerUntil = tick + 600;
            }
            retraceChosenAt = null; // The run of offers ends with the walk.
        }
        if (task != null && completed && "native_place".equals(task.skill()) && task.label().startsWith("Seal the shelter at")
                && position(task.args()) != null) {
            if (ownSeals.size() > 64) ownSeals.clear();
            ownSeals.put(position(task.args()).asLong(), tick);
            if (atlas != null && atlasWorld != null) atlas.shelter(place(atlasWorld, lastFeet), "seal");
        }
        // Cover refused "no effect or obstructed" (a living body's box in the cell): the cell is passed over a while, and the
        // cell said (F-25c4eb). The next decision built the same line to the same cell, refused 2 to 4 times in three
        // seconds while the mob closed (e40c10: 31102026 Sol, 404 Echo, 202 Kindred).
        if (task != null && !completed && "native_place".equals(task.skill()) && task.label().startsWith("Take cover from")
                && why != null && why.startsWith(NativePlaceAction.NO_EFFECT) && !why.contains("will not take") && position(task.args()) != null) {
            BlockPos refusedAt = position(task.args());
            if (coverRefused.size() > 32) coverRefused.clear();
            coverRefused.put(refusedAt.asLong(), tick);
            KindredMod.LOGGER.info("F-25c4eb: {} cover refused at {} ({}); passed over {} ticks", who, refusedAt.toShortString(), why, COVER_REFUSED_FOR);
        }
        // Its own cover from a mob: kept from its digs while a mob is about (F-25c4cy).
        if (task != null && completed && "native_place".equals(task.skill()) && task.label().startsWith("Take cover from")
                && position(task.args()) != null) {
            if (ownCover.size() > 32) ownCover.clear();
            ownCover.put(position(task.args()).asLong(), tick);
            if (task.label().endsWith(SEAL_LABEL)) sealNear.put(position(task.args()).asLong(), tick);
        }
        if (task != null && !completed && task.label().startsWith(LEAD_LABEL)) leadFailedUntil = tick + 1200;
        // A pillar beside the water refused where it stood (F-25c4bf).
        if (task != null && !completed && "native_pillar".equals(task.skill()) && task.label().endsWith(": pillar up beside the water")
                && position(task.args()) != null) {
            digger.pillarMissed(cell(position(task.args())), tick);
        }
        if (task != null && completed && task.label().contains(": open its shelter at ") && position(task.args()) != null) {
            ownSeals.remove(position(task.args()).asLong());
        }
        if (task != null && completed && "native_goto".equals(task.skill()) && task.label().startsWith("Explore")) {
            exploredFrom = lastFeet; // Compared with where the player stands at the next plan.
        }
        if (task != null && "native_loot".equals(task.skill())) {
            // Looted: not gone back to. Not, for whatever reason (it would not open, the inventory changed a moment
            // before, another task held it): tried again in a minute, and after three tries let be.
            String key = task.args().containsKey("cart") ? task.args().get("cart") : String.valueOf(position(task.args()));
            if (completed || lootTries.merge(key, 1, Integer::sum) >= 3) {
                if (task.args().containsKey("cart")) cartsLooted.add(java.util.UUID.fromString(task.args().get("cart")));
                else if (position(task.args()) != null) looted.add(position(task.args()).asLong());
            } else {
                setAside.put(task, tick + 1200);
            }
        }
        if (task != null && !completed && "native_goto".equals(task.skill()) && task.label().startsWith("Walk to the chest")
                && position(task.args()) != null) {
            cellsAside.until(position(task.args()).asLong(), tick + 2400);
        }
        if (task != null && completed && "native_goto".equals(task.skill()) && task.label().startsWith("Walk to")) {
            BlockPos reached = position(task.args());
            if (reached != null) dropHistory.approach(reached.asLong(), tick, "Walk to", approaches.merge(reached.asLong(), 1, Integer::sum));
        }
        if (task != null && "native_goto".equals(task.skill()) && task.label().startsWith("Pick up ")
                && !task.label().equals("Pick up food") && position(task.args()) != null) {
            BlockPos at = position(task.args());
            // Log only (F-22c135i1): where each pick-up walk to the drop's cell ended.
            if (lastFeet != null) dropHistory.walkEnded(at.asLong(), tick, completed, lastFeet.equals(at), lastFeet.toShortString());
            if (completed) {
                // A drop that keeps drifting off is let go after a few tries.
                int count = approaches.merge(at.asLong(), 1, Integer::sum);
                dropHistory.approach(at.asLong(), tick, "Pick up", count);
                if (count >= 3) {
                    cellsAside.put(at.asLong(), tick + 1200);
                    KindredMod.LOGGER.info("{} sets aside the drop's cell at {} after {} pick-up walks ended there, until {}: {} (F-22c135i1)",
                            forgetsAs == null ? "It" : forgetsAs, at.toShortString(), count, tick + 1200, dropHistory.take(at.asLong()));
                }
            }
        }
        if (task != null && completed && task.label().startsWith("Explore the cave") && position(task.args()) != null) {
            BlockPos at = position(task.args());
            visitedCaves.add(BlockPos.asLong(at.getX() >> 2, at.getY() >> 2, at.getZ() >> 2));
            lookUntilSweep = knowledge.sweeps() + 2; // Finish the sweep under way, then one full look from here.
        }
        if (task != null && completed && task.label().startsWith("Branch mine") && task.label().endsWith("advance")) {
            digger.branchAdvanced(task.label().startsWith("Branch mine for lava"));
        }
        // A cell over lava opened: the lava under it is in plain view from where it stands (F-25c4ac).
        if (task != null && completed && "native_break".equals(task.skill()) && "true".equals(task.args().get("over_lava"))) {
            BlockPos opened = position(task.args());
            if (opened != null) knowledge.remember(WorldKnowledge.Kind.LAVA, opened.down());
        }
        if (task != null && completed && task.label().startsWith("Plant a sapling at") && position(task.args()) != null) {
            planted.add(position(task.args()).asLong());
        }
        if (task != null && completed && "native_break".equals(task.skill()) && task.label().contains(": clear ") && position(task.args()) != null) {
            digger.dug(cell(position(task.args())));
        }
        if (task != null && completed && task.label().endsWith(": advance") && position(task.args()) != null) {
            digger.tunnelled(cell(position(task.args())));
        }
        if (task != null && completed && task.label().equals("Jump down from the ledge") && position(task.args()) != null) {
            // A last resort taken once: landing there again (bobbing in the same pool, say) would only loop.
            BlockPos landed = position(task.args());
            for (BlockPos near : BlockPos.iterate(landed.add(-2, -2, -2), landed.add(2, 2, 2))) {
                cellsAside.until(near.asLong(), tick + 1200);
            }
        }
        if (task != null && completed && task.label().startsWith("Hole up: seal") && position(task.args()) != null) {
            cellsAside.until(position(task.args()).asLong(), tick + CAVE_DANGER_TICKS); // Leave the wall standing.
        }
        if (task != null && completed) repeatFailures.remove(task);
        if (task != null && completed && ("native_place".equals(task.skill()) || "native_bed".equals(task.skill())) && position(task.args()) != null) {
            staleRetry.completed(position(task.args()).asLong());
        }
        if (task != null && completed && task.label().startsWith("Back off")) backOffEndedAt = tick;
        if (task != null && completed && ("native_cast".equals(task.skill()) || task.label().startsWith("Cast: fill"))) {
            castFailedFrom = null;
            castFailedStands.clear();
            walkUpsFrom.clear();
            walkUpBoundSaid.clear();
        }
        if (completed || task == null) return;
        // The same task failing again and again is set aside for a while, whatever it is, so the plan moves on.
        if (repeatFailures.merge(task, 1, Integer::sum) >= 3) {
            repeatFailures.remove(task);
            setAside.put(task, tick + 1200);
        }
        BlockPos pos = position(task.args());
        // A lava fill refused from where the player stood is first tried again from closer up; the source is set
        // aside only when that fails too, or a pool would run out of sources it will use.
        boolean firstRefusedFill = task.label().startsWith("Cast: fill") && pos != null && fillRefusals.merge(pos.asLong(), 1, Integer::sum) < 2;
        // An unreachable trunk or ore column usually stays unreachable; skip its neighbours too. A pool with no route to
        // it from here has no route to the next cell of it either: live run 61, below a lake, tried 1,200 of its cells.
        boolean walk = "native_goto".equals(task.skill()) && task.label().startsWith("Walk to");
        boolean pool = walk && (task.label().startsWith("Walk to water") || task.label().startsWith("Walk to lava"));
        // A placement refused with nothing placed, its inventory changed meanwhile, is tried again at once, not set aside:
        // a frame's mould or corner set aside was passed over for two minutes while the cast stepped from stand to stand for
        // it, 267 times, and its watchdog moved it off with no way back (F-25c4ct); cover set aside left the hold behind no
        // block, fireballed (F-25c6i3g); a seal, a bed or a build's block set aside left a pocket open, a night without its
        // bed, or a build waiting at its only stance (F-25c4eg). A cell refused so again and again is set aside after
        // StaleRetry's few, as any other refusal.
        StaleRetry.Verdict stale = bedStale != StaleRetry.Verdict.OTHER ? bedStale
                : "native_place".equals(task.skill()) && pos != null ? staleRetry.refused(pos.asLong(), why, tick) : StaleRetry.Verdict.OTHER;
        boolean staleRetried = stale == StaleRetry.Verdict.RETRY;
        if (stale != StaleRetry.Verdict.OTHER) {
            // Named by its player, so a read of a gate's deaths can tie it to the body that died (F-25c4ei).
            KindredMod.LOGGER.info("F-25c4eg: {} {} at {} refused with nothing placed, its inventory changed meanwhile; {}",
                    logHoldBody == null ? "-" : logHoldBody.entity().getName().getString(), task.label(),
                    pos == null ? "-" : pos.toShortString(), staleRetried ? "tried again, not set aside" : "refused so again, set aside");
        }
        // A walk to pick a drop up refused is not set aside at once: its next look first tries the leaves in the way, as a
        // player breaks a tree's leaves by hand to reach the log it cut (F-22c114); with none, the drop is set aside then.
        boolean pickupRefused = "native_goto".equals(task.skill()) && task.label().startsWith("Pick up ") && pos != null
                && leafClears.getOrDefault(pos.asLong(), 0) < LEAF_CLEARS;
        if (pickupRefused) refusedPickup = pos.toImmutable();
        // A walk to logs refused from under its own roof: held until it is up, not set aside (F-25c4cr3). From three below
        // the top, under its roof, the walks to all three trees it knew were refused in one tick, each set aside with its
        // column, and at the top it explored away from them (F-25c4cr2's fixture, 11 of 20 runs). Up, as before.
        boolean logWalk = walk && pos != null && logWalk(task.label());
        if (logWalk && !firstRefusedFill && !staleRetried && !pickupRefused) {
            var holder = logHoldBody == null ? null : logHoldBody.entity();
            boolean covered = holder != null && logCovered(holder);
            if (logHold.refused(cell(pos), covered, cellsAside, tick, cell(lastFeet)) == CoveredWalkHold.Outcome.HELD
                    && (logHoldSaidAt == Long.MIN_VALUE || tick - logHoldSaidAt >= 20)) {
                logHoldSaidAt = tick;
                KindredMod.LOGGER.info("F-25c4cr3: a walk to logs refused under cover at {}, held until it is up ({}: {})",
                        lastFeet.toShortString(), holder.getName().getString(), task.label());
            }
        } else if (pos != null && !firstRefusedFill && !staleRetried && !pickupRefused) avoid(pos, walk, pool, tick);
        if ("native_goto".equals(task.skill()) && task.label().startsWith("Explore")) {
            exploreFailures++;
            exploreHeading = null;
        }
        if (task.label().equals("Run from creeper")) runFailedUntil = tick + 200;
        if (task.label().startsWith("Back off")) backOffFailedUntil = tick + 100; // No way off: cover instead, for now.
        if (task.label().startsWith("Cut through")) exploreStalls = 0; // That way is closed too; walk and look again.
        // A foe in a hole or across a ravine cannot be reached; leave it be for a while rather than try forever.
        if ((task.label().startsWith("Close in") || task.label().startsWith("Fight")) && foe != null) {
            ignoredFoes.put(foe, tick + 600);
            foe = null;
        }
        if (task.label().startsWith("Dig") || task.label().startsWith("Tunnel") || task.label().startsWith("Climb")) digDirection(digDirection().rotateYClockwise());
        // An obsidian task that did not go: its site given up, as before, unless its lava has hardened (F-22c135i). Then the
        // site is kept for the next decision to look again, with why the task ended: on #646's CI a mine of hardened obsidian
        // was cancelled ("authority lost"), its site given up here, and the block, no longer lava, was never found again.
        if (task.label().startsWith("Obsidian")) {
            if (obsidianSite != null && obsidianKeeps < OBSIDIAN_KEEPS) obsidianKeptFor = why == null || why.isEmpty() ? "it did not go" : why;
            else obsidianSite = null;
        }
        if ("native_goto".equals(task.skill()) && task.label().startsWith("Portal")) {
            portalSite = null; // Its stand is out of reach: choose again, without that spot.
        }
        // The cast's walk to its stand refused: decided on its next cast step, where the world is at hand. A frame with its own
        // obsidian in it is kept; one with none is chosen again, as before (F-25c4du1).
        if ("native_goto".equals(task.skill()) && task.label().equals("Cast: stand in front of the frame site")) standRefused = portalSite;
        // Another spot may see the faces, or the lava, that this one could not.
        if ("native_cast".equals(task.skill()) || task.label().startsWith("Cast: fill")) castFailedFrom = lastFeet;
        if ("native_cast".equals(task.skill())) castFailedStands.add(lastFeet.asLong());
    }

    /** What it sees of mobs on the errand hurt and out of food: log only (F-25c4ey1). */
    private final ErrandLookout errandLookout = new ErrandLookout();

    ErrandLookout errandLookout() { return errandLookout; }

    void placedWorkstation(BlockPos pos) { ownWorkstations.add(pos.asLong()); }

    /** Remembers where the player died, like a person would, so it can try once to pick its things back up. */
    void died(BlockPos pos, ServerWorld world, long tick, boolean killedByMob) {
        died(pos, world, tick, killedByMob, killedByMob ? "killed by a mob" : "died");
    }

    void died(BlockPos pos, ServerWorld world, long tick, boolean killedByMob, String cause) {
        died(pos, world, tick, killedByMob, cause, null, null);
    }

    /**
     * As {@link #died(BlockPos, ServerWorld, long, boolean, String)}, with what its lessons read of the death (E-46) and
     * where the mob that killed it stood. Below ground, a mob standing where the player itself walked struck it in its own
     * tunnel, from behind: the trail is the way it came.
     */
    void died(BlockPos pos, ServerWorld world, long tick, boolean killedByMob, String cause, dev.kindred.core.survival.Lessons.Death facts,
              BlockPos killerAt) {
        errandLookout.died(tick);
        // Its pit in the open ended by its death (F-25c4di1h, the lead's per-pit report): said, and let go.
        if (pitTop != null) {
            KindredMod.LOGGER.info("F-25c4di1h: {} died in its pit at {}, {}, after {} ticks, {} (tick {})", pitWho, pitTop.toShortString(),
                    pitCapped ? "capped" : "not capped", tick - pitSince, cause, tick);
            pitTop = null;
        }
        pitEnded = null;
        futile.clear(); // A hopeless way is not served past a death (F-25c6k1).
        coverRefused.clear(); // Cells refused for cover are not carried past a death (F-25c4eb).
        if (facts != null && killedByMob && killerAt != null && !facts.underSky() && !killerAt.equals(pos) && trail.contains(killerAt)) {
            facts = new dev.kindred.core.survival.Lessons.Death(facts.time(), facts.y(), facts.night(), facts.underSky(), facts.overworld(),
                    facts.food(), facts.how(), true);
        }
        deathCount++;
        floorLookTrouble("a death", tick);
        // A dig down to its portal open ends with the death, its heading put back (F-25c6k; the lead's review).
        stronghold.leaveDescent(pos, "a death");
        // Dead with its own bed standing where it set it down: it wakes there, and takes the bed up first (F-25c4di1).
        seeCarriedBed(world);
        if (carriedBedAt != null) {
            wakeBedAt = carriedBedAt;
            wakeBedDeath = pos.toImmutable();
            wakeBedCause = cause;
            wakeBedUntil = tick + WAKE_BED_WINDOW;
            wakeBedSaid = false;
        }
        if (deathsSeen.size() >= 8) deathsSeen.removeFirst();
        deathsSeen.addLast(new Death(pos.toImmutable(), cause, stage, facts));
        event("died at " + pos.toShortString().replace(",", "") + ": " + cause + " (stage " + stageLabel(stage) + ")");
        // Counters start again from an empty inventory: progress is measured afresh.
        best.clear();
        stuckClock = 0;
        stuckLevel = 0;
        relocate = null;
        obsidianSite = null;
        exploreHeading = null;
        approaches.clear();
        snug = null; // A new life starts somewhere else, walled in nowhere.
        trail.clear();
        waysIn.clear();
        wayFooting.clear();
        endWayBack();
        walkedDown.forget();
        waterItWasIn.clear();
        logHold.clear(); // F-25c4cr3: nothing held into a new life.
        closeInOver(); // F-25c6k13: a new life has its own steps in.
        holedUpSince = -1;
        holdingSince = -1;
        fightHeldUntil = -1;
        retreatHeldUntil = -1;
        // Lava burns the drops; anything else stays on the ground for about five minutes. Whatever killed the
        // player is probably still standing over them: after a mob kill it goes back only once no hostile mob has them
        // in sight. In the live runs on fb02bc3 and 10a60d5 all fourteen deaths were to mobs, and each left its whole
        // kit on the ground.
        boolean burned = world.getFluidState(pos).isIn(FluidTags.LAVA) || world.getBlockState(pos).isOf(Blocks.FIRE);
        // Dead again before it had its things back from the last death, on the way back or by them: going back once more
        // ends the same way, so it leaves what it dropped this time too, as a player stops going back unarmed into the cave
        // that keeps killing it (F-25c4v: in the live pair on 458d192 Kindred died eight times in one cave, each time on its
        // way back for what it had dropped before).
        boolean again = dropSite != null && tick <= dropSiteUntil;
        if (again && !burned) event("leaves what it dropped at " + pos.toShortString().replace(",", "") + ": it died again before it had its things back");
        dropSite = burned || again ? null : pos.toImmutable();
        dropSiteUntil = tick + 5_000;
        dropsGuarded = killedByMob;
        unreachedDrops.clear();
        recoverMisses = 0;
        if (killedByMob) markDanger(pos, tick + DANGER_TICKS);
    }

    /**
     * Where mobs killed the player (for a day) or outmatched it underground (for a few minutes): it does not go back
     * to caves or ore there meanwhile, as a player would not.
     */
    private record DangerZone(BlockPos center, long until) { }
    private final java.util.ArrayList<DangerZone> dangerZones = new java.util.ArrayList<>();
    private static final int DANGER_RADIUS = 12;
    private static final long DANGER_TICKS = 24_000;
    private static final long CAVE_DANGER_TICKS = 6_000;

    private boolean dangerous(BlockPos pos) {
        for (DangerZone zone : dangerZones) {
            if (zone.until() > lastTick && zone.center().getSquaredDistance(pos) < DANGER_RADIUS * DANGER_RADIUS) return true;
        }
        return false;
    }

    /** Within two dozen blocks across of a danger zone at or below this level: no staircase goes down there. */
    private boolean dangerBelow(BlockPos pos) {
        for (DangerZone zone : dangerZones) {
            if (zone.until() <= lastTick || zone.center().getY() > pos.getY() + 4) continue;
            double dx = zone.center().getX() - pos.getX(), dz = zone.center().getZ() - pos.getZ();
            if (dx * dx + dz * dz >= 24 * 24) continue;
            if (!armDig || zone.center().getY() < pos.getY() - 2) return true;
            armPassed = zone.center();
        }
        return false;
    }

    private void markDanger(BlockPos pos, long until) {
        for (int i = 0; i < dangerZones.size(); i++) {
            DangerZone zone = dangerZones.get(i);
            if (zone.center().getSquaredDistance(pos) >= 6 * 6) continue;
            if (zone.until() < until) dangerZones.set(i, new DangerZone(zone.center(), until)); // The same place: extend it.
            return;
        }
        if (dangerZones.size() >= 8) dangerZones.removeFirst();
        dangerZones.add(new DangerZone(pos.toImmutable(), until));
        event("danger marked at " + pos.toShortString().replace(",", ""));
    }

    /**
     * Skips a target that failed. Repeat failures at the same place back off longer, so a fast-ticking server
     * cannot make the player cycle through the same few unreachable targets.
     */
    private void avoid(BlockPos pos, boolean column, long tick) {
        avoid(pos, column, false, tick);
    }

    /** As above; {@code pool} skips the part of a pool around it too (six blocks each way, two up and down). */
    private void avoid(BlockPos pos, boolean column, boolean pool, long tick) {
        cellsAside.avoid(cell(pos), column, pool, tick, cell(lastFeet));
    }

    /**
     * Walks in a row have found no way from about here: until it has moved, it takes what is in reach and digs its own
     * way on, as a player boxed in does, rather than set out for one target after another.
     */
    boolean stranded() {
        return strandedWalks >= STRANDED && strandedAt != null && strandedAt.getSquaredDistance(lastFeet) <= 3 * 3
                && lastTick - strandedTick <= STRANDED_FOR;
    }

    /**
     * Its fallback climb "to find another way" given again and again within a few blocks of where it began, nothing
     * gained: it paces a ledge, every way off it a drop or water, the plan's own steps leading back onto it. On e40a20's
     * 8675309 a shelf at the top of a cavern deeper than its scene held it for 63 minutes, the plan stepping down and the
     * climb stepping up, the watchdog's move elsewhere coming only at each spell's end (F-35k).
     */
    private BlockPos pacedAt;
    private int paced, pacedMoves;
    private long pacedTick;
    static final int PACED = 3;
    /**
     * Whole spells it must already have spent with nothing gained, each ended by a move elsewhere, before its climbs
     * count for an early move: a climb given look after look where it has only now stopped is not a stranding
     * (diag-holepit 202's branch mine ended in one, a block cleared overhead and the jump down refused, nothing tried
     * elsewhere yet; an early move took it back where it had been stuck, 3 of 3, where main waited and passed).
     */
    static final int PACED_AFTER = 2;

    private void paced(long tick) {
        if (pacedAt != null && pacedAt.getSquaredDistance(lastFeet) <= 3 * 3 && tick - pacedTick <= STRANDED_FOR) {
            paced++;
        } else {
            pacedAt = lastFeet;
            paced = 1;
        }
        pacedTick = tick;
    }

    private boolean pacing() {
        return paced >= PACED && pacedAt != null && pacedAt.getSquaredDistance(lastFeet) <= 3 * 3 && lastTick - pacedTick <= STRANDED_FOR
                && stuckLevel >= PACED_AFTER;
    }

    /** Where it paced, looked at once a look: left more than eight blocks behind, its count is gone, not kept for a return. */
    private void pacedWhere() {
        if (pacedAt != null && pacedAt.getSquaredDistance(lastFeet) > 8 * 8) {
            pacedAt = null;
            paced = 0;
        }
    }

    /** How long a stranding lasts with no walk failing again. */
    private static final long STRANDED_FOR = 1200;

    /** Skipped until its back-off ends and the player has moved well away from where the walk failed. */
    boolean unreachable(BlockPos pos) {
        return cellsAside.unreachable(cell(pos), lastTick, cell(lastFeet));
    }

    /** A task set aside for now after failing again and again: a leg offers another instead. */
    boolean setAside(Task task) {
        return setAside.getOrDefault(task, Long.MIN_VALUE) > lastTick;
    }

    /** A task set aside, to be asked again now: what refused it has been changed (F-25c6j7). */
    void takeUpAgain(Task task) {
        setAside.remove(task);
        repeatFailures.remove(task);
    }

    boolean blocked(BlockPos pos) {
        if (coverHeld.contains(pos.asLong())) return true;
        return cellsAside.blocked(pos.asLong(), lastTick);
    }

    /**
     * A spot another plan's placement here failed at (a ranch's or a wheat plot's table), set aside until {@code until},
     * as its own failed route edits are: the next table goes elsewhere (M-01a: one spot refused 1,890 times).
     */
    void setAside(BlockPos pos, long until) {
        cellsAside.until(pos.asLong(), until);
    }

    private static BlockPos position(Map<String, String> args) {
        try {
            if (!args.containsKey("x")) return null;
            return new BlockPos(Integer.parseInt(args.get("x")), Integer.parseInt(args.get("y")), Integer.parseInt(args.get("z")));
        } catch (NumberFormatException invalid) {
            return null;
        }
    }

    // ------------------------------------------------------------------ planning

    // ------------------------------------------------------------------ progress watchdog

    /** Game time with no progress, spent on active work or with nothing feasible, before trying somewhere else. */
    static final int STUCK_TICKS = 3_600;
    /** {@link #STUCK_TICKS}, or less for a fixture that cannot wait minutes for the watchdog. */
    private long stuckTicks = STUCK_TICKS;
    private long stuckClock;
    /**
     * The End leg's own clock (F-25c6k3), the watchdog's being off on the way to the End ({@link LegHeadwayClock}): the
     * step under way, its best distance off, the working time with no headway and the time in a wait that is no time
     * stuck; the wait's reason for its once-a-wait line, and a move elsewhere begun for the leg, in the dimension it was
     * begun in.
     */
    private final LegHeadwayClock leg = new LegHeadwayClock();
    private String legWaiting;
    private boolean legRelocate;
    private net.minecraft.registry.RegistryKey<net.minecraft.world.World> legRelocateWorld;
    /**
     * When the leg's move elsewhere began (F-25c6k3, slice f): a move that has not got there within {@code stuckTicks} is
     * ended, as a spell's move elsewhere never ran past its clock before. Walled in on the way home, a move's "make a way
     * elsewhere" and "dig toward elsewhere" ran by turns for 7,200 ticks with the leg's clock paused throughout.
     */
    private long legRelocateSince;
    /** The last pass's headway at a step of the leg's own, its stage and when (F-25c6k3, slice f): see {@link #legHeadway}. */
    private StrongholdLeg.Headway lastStepHeadway;
    private dev.kindred.core.survival.StrongholdRunPlanner.Stage lastStepStage;
    private long lastStepTick;
    /** How long after a step's last pass an empty pass is still that step's (F-25c6k3, slice f): longer than a walk's leg. */
    static final long STEP_GAP = 1200;
    private long waitingLoggedFor = Long.MIN_VALUE; // F-25c4do: the spell whose "waiting" line was logged.
    private boolean lastActive;
    private int stuckLevel;
    private BlockPos relocate;
    /**
     * The frame site its cast was stranded from, every stand refused beyond the dig's reach, and when (F-25c4bx4); and the site a
     * move elsewhere is going back to, if it is one, and the sites its marker was said for.
     */
    private PortalSite strandedSite, relocateSite;
    private long castStrandedAt = Long.MIN_VALUE / 2;
    private final Set<Long> strandedSaid = new java.util.HashSet<>();
    private boolean strandedGivenUp;
    private long relocateUntil;
    private double relocateBest;
    private boolean relocateDig;
    /** The move's walk given out and not yet ended, and when: judged by where it ended, not by a look before it ran (F-25c4ar). */
    private Task relocateWalk;
    private long relocateWalkSince;
    /** On a move elsewhere: past its climb, along at the new place's level; and the highest level it climbed to (F-25c4an). */
    private boolean relocateLevel;
    private int relocateFloor = Integer.MIN_VALUE;
    private PortalRunSnapshot lastSnapshot;

    /** What the player had on the last planning pass. */
    PortalRunSnapshot lastSnapshot() { return lastSnapshot; }
    private final Map<String, Integer> best = new HashMap<>();
    private final Set<Long> seenCells = new HashSet<>();

    /**
     * The next task, under a watchdog that catches any loop, whatever its cause (pacing a corridor, bouncing
     * between spots, a plan with nothing feasible): when the route makes no progress for {@link #STUCK_TICKS} of
     * game time spent working, the player leaves for somewhere else, as a player gives up on a spot. Progress is a
     * new stage, a new best in a counter the route needs, or ground it has never stood in. Fights, cover, the night
     * shelter, waiting for daylight and resting do not count as time stuck.
     */
    Optional<Task> next(NativePlayerBody body, EditPolicy.ServerPolicy policy, long tick) {
        Optional<Task> given = nextTask(body, policy, tick);
        toldAfterHoglinStop(body.entity(), given);
        // A step the deep-water stop would end on its first tick is not given out (F-25c4de): with no way out of the water
        // it can reach, the plan's own step was given, stopped "In deep water; up for air first" and given again, about
        // thirteen times a second in a sealed pool. Held instead, the spell's watchdog counts the time as it would any
        // spell with nothing feasible.
        if (given.isPresent() && DEEP_WATER_STOP.equals(stopFor(body.entity(), given.get()))) {
            progress = stageLabel(stage) + DEEP_WATER_NO_WAY;
            given = Optional.empty();
        }
        lastGiven = given.orElse(null);
        return given;
    }

    /**
     * The plan's answer for this tick (F-25c6j8): {@link #next} once per (tick, revision), the kept answer to any other
     * ask in the same tick. The runtime evaluates a player's candidates more than once a tick, and each ask of
     * {@code next} moved its state: a one-shot spent on a dropped call, a dig down given up on one refusal asked twice.
     */
    Optional<Task> decide(NativePlayerBody body, EditPolicy.ServerPolicy policy, long tick) {
        if (answers.kept(tick)) {
            if (tick - askedAgainSaid >= 20) {
                askedAgainSaid = tick;
                KindredMod.LOGGER.info("F-25c6j8: {} asked again at tick {}, the answer kept", body.entity().getName().getString(), tick);
            }
            return answers.decide(tick, Optional::empty);
        }
        return answers.decide(tick, () -> next(body, policy, tick));
    }

    /** The last answer the plan gave, without planning (F-25c6j8): what inspection sees; none before the first. */
    Optional<Task> peek() {
        return answers.last().flatMap(answer -> answer);
    }

    /** The kept answers' revision, for the fixtures (F-25c6j8). */
    long answerRevision() { return answers.revision(); }

    private final OnceATick<Optional<Task>> answers = new OnceATick<>();
    private long askedAgainSaid = Long.MIN_VALUE / 2;

    /** The task the plan last gave out: the walk a turn up for air or ashore cut short, say. */
    private Task lastGiven;

    /** How often a walk toward each place has been cut short in deep water, by the place it names (F-25c4az). */
    private final Map<Long, Integer> wetDips = new HashMap<>();
    /** Walks on into the caves that ended in deep water near {@code caveDipAt}, and the caves near {@code cavesHeldAt} left alone until {@code cavesHeldUntil} (F-25c4cf). */
    private BlockPos caveDipAt, cavesHeldAt;
    private int caveDips;
    private long caveDipTick, cavesHeldUntil;
    static final String CAVE_WALK = "Explore the cave toward ";

    private static final java.util.regex.Pattern NAMED_PLACE = java.util.regex.Pattern.compile(" at (-?\\d+), (-?\\d+), (-?\\d+)$");

    /**
     * The plan turned to getting out of deep water straight after it gave out {@code walk}: that walk went into the water.
     * A third such for one place sets the place aside, as a target out of reach is (and a sighting of it is let go): in
     * the ten seeds on `84b331c` Echo and Kindred on 505 walked back to iron ore seen across deep water, each walk ending
     * in the water and its swim to dry ground taking it back to the near bank, Echo for 24 minutes (F-25c4az). A walk
     * into deep water is turned up for air or ashore at once wherever it is bound (but on the way to the End), so no
     * crossing is lost by it.
     */
    private void wetDip(net.minecraft.world.World world, Task walk, long tick) {
        if (walk == null || !"native_goto".equals(walk.skill()) || surfacing(walk) || climbingOut(walk)) return;
        // Walks on into the caves that end in deep water, wherever each was bound: two from about here within a minute and
        // the caves round here are left alone for two minutes. Each such walk is to another cave floor, so counted by
        // where they were bound they never added up: on 606 in E-40's iteration 11 Kindred walked on into the cave toward
        // lava through a flowing channel two deep, and out of it again, for minutes (F-25c4cf).
        if (walk.label().startsWith(CAVE_WALK)) {
            if (caveDipAt != null && caveDipAt.isWithinDistance(lastFeet, 8) && tick - caveDipTick <= 1200) caveDips++;
            else {
                caveDipAt = lastFeet;
                caveDips = 1;
            }
            caveDipTick = tick;
            if (caveDips >= 2) {
                cavesHeldUntil = tick + 2400;
                cavesHeldAt = lastFeet;
                caveDips = 0;
                event("its walks into the caves from about " + lastFeet.toShortString() + " end in deep water; the caves round here left for now");
            }
        }
        var named = NAMED_PLACE.matcher(walk.label());
        BlockPos at = named.find() ? new BlockPos(Integer.parseInt(named.group(1)), Integer.parseInt(named.group(2)), Integer.parseInt(named.group(3)))
                : position(walk.args());
        if (at == null) return;
        // A swim out to a drop in the water is meant to end in the water: not a dip. Counted, the walk to a stump in a pool
        // and two swims to its log afloat set the stump's cell aside, and with it the log floating there, and the tree-in-water
        // fixture went ashore without it (CI on PR #25, both runs on b3f1590) (F-22c13).
        if (walk.label().startsWith("Pick up ") && world.getFluidState(at).isIn(net.minecraft.registry.tag.FluidTags.WATER)) return;
        if (wetDips.size() > 256) wetDips.clear();
        if (wetDips.merge(at.asLong(), 1, Integer::sum) < 3) return;
        wetDips.remove(at.asLong());
        avoid(at, true, tick);
        event("its walks toward " + at.toShortString() + " end in deep water; set aside for now");
    }

    private Optional<Task> nextTask(NativePlayerBody body, EditPolicy.ServerPolicy policy, long tick) {
        if (spellStart == 0) spellStart = tick;
        // An opening under the water whose fill or reseal did not go as planned: nothing more until it is reconciled (F-35g).
        if (reconcile != null) {
            progress = stageLabel(stage) + ": held for reconciliation - " + reconcile;
            lastActive = false;
            return Optional.empty();
        }
        // The dragon goal is won once it has seen the dragon die and is out of the End: nothing of the run is left to
        // do (staged dragon run 6, home after the credits, started over on iron with no portal of its own about).
        if (goal == SurvivalGoal.DRAGON && stronghold.endFight().dragonKilled() && body.entity().getWorld().getRegistryKey() != net.minecraft.world.World.END) {
            progress = "Dragon: beaten - the game is won";
            return Optional.empty();
        }
        if (lastActive && tick > lastTick) {
            stuckClock += tick - lastTick;
            quietClock += tick - lastTick;
        }
        // A dig down to its portal open (F-25c6k; the lead's review): the heading from before it for anything else this pass
        // digs, and the descent ended when the End leg is not what it is on.
        stronghold.descentHeadingBack();
        if (!endGoal() || !stronghold.active(body.entity())) stronghold.leaveDescent(body.entity().getBlockPos(), "the End leg not under way");
        if (tick > lastTick) legLatchedTicks += leg.elapsed(tick - lastTick);
        stronghold.clearHeadway();
        rescueBody = body;
        fightToNoEffect(body);
        // Under its own roof or up (F-25c4cr3): a pass up lets the logs it held go, to be asked for again from here. Judged
        // only while something is held; a refusal judges where it stands then.
        logHoldBody = body;
        if (logHold.size() > 0) {
            BlockPos holdFeet = body.entity().getBlockPos();
            int let = logHold.pass(logCovered(body.entity()));
            if (let > 0) KindredMod.LOGGER.info("F-25c4cr3: {} up at {}: {} held tree(s) asked for again", body.entity().getName().getString(),
                    holdFeet.toShortString(), let);
        }
        Optional<Task> planned = plan(body, policy, tick);
        // Dug in for the night, a walk that would take it back out under the sky is daylight work, as the night's own
        // steps already leave the surface's: it waits in its shelter, its way in sealed, and nothing moves it out before
        // morning, the watchdog's move elsewhere included. On 606 in E-40's iteration 11 (`e40a11-744c636`) Kindred, dug
        // in, was sent out by its cast's next steps (a cave open to the sky, coal in view) and dug in again, and on 707
        // Echo was stepped out by the watchdog's move and back in by the dig-in: 56 of the watchdog's lines (F-25c4cd).
        var dweller = body.entity();
        boolean nightIn = dugInForTheNight(dweller);
        // Its work only: a walk up for air, a back-off, a run from a creeper or any other safety step goes as before.
        if (nightIn && planned.isPresent() && !passive(planned.get()) && !surfacing(planned.get())
                && outUnderTheSky(dweller, planned.get(), tick)) {
            planned = daylightBelow(body);
            progress = stageLabel(stage) + ": nothing to do before daylight - " + planned.get().label();
        }
        // Its own shelter's seal from tonight is not its work's to break before daylight (F-25c4dl): it holds in it, its
        // way in closed, as above. The night in the bed it carries seals its pocket first and hands the night back when
        // the bed may not go down now (waiting to try again, given up tonight, or a way in left); below ground the iron's
        // branch mine goes on through the night, and its next cell was the seal. In E-40 step 8 (`e40a25s-0d3432b`) on
        // 303, four of the five "mining for a find" spells were one cell sealed and cleared by turns, no advance, and 101
        // Echo's with it off. Not a safety step, and not its way out by its own seal when it has no other ("open its
        // shelter"), which goes as before.
        if (planned.isPresent() && !passive(planned.get()) && !surfacing(planned.get()) && breaksTonightsSeal(dweller, planned.get(), tick)) {
            planned = daylightBelow(body);
            progress = stageLabel(stage) + ": its shelter sealed for the night - " + planned.get().label();
        }
        // New ground restarts the clock; only material progress ends a move elsewhere and the run of attempts.
        boolean newGround = seenCells.size() < 100_000
                && seenCells.add(BlockPos.asLong(lastFeet.getX() >> 3, lastFeet.getY() >> 3, lastFeet.getZ() >> 3));
        if (gainedSomething()) {
            lastGain = tick;
            progressMarks++;
            paced = 0;
            stuckClock = 0;
            stuckLevel = 0;
            relocate = null;
            relocateEarly = false;
            progressMade(tick);
        } else if (newGround) {
            // Ground stood on in the leg's own move elsewhere is the rescue's, not headway (F-25c6k3, slice f): walled in,
            // the move's steps onto the hall's other cells re-armed the empty plan's clock, and its stall earned a second spell.
            if (!legRelocate) progressMarks++;
            stuckClock = 0;
            progressMade(tick);
        }
        // A plan carried out to its end whose twenty seconds passed with no progress: the next round (F-29c).
        if (watchUntil != 0 && tick > watchUntil && rescuePlan == null) {
            watchUntil = 0;
            roundEnded(null, false);
        }
        // A rescue plan given it goes first, a step at a time, each step an ordinary task as any other (F-29).
        if (rescuePlan != null) {
            Optional<Task> step = rescueStep(body, tick);
            if (step.isPresent()) {
                progress = stageLabel(stage) + ": " + step.get().label();
                lastActive = false;
                leg.pass(null, 0, false);
                return step;
            }
        }
        // While a way out is asked for it gives out nothing, unless something about it is a danger (F-29): a walk would take it
        // from where it asked, and the plan is for there. In the first ten-seed arm on the compatible route 3 of 4 plans came
        // back refused, moved on or stale. The reply takes seconds, and its own tries had stopped getting it anywhere.
        if (holdingForRescue(body.entity())) {
            progress = stageLabel(stage) + ": asking for a way out";
            lastActive = false;
            leg.pass(null, 0, false);
            return Optional.empty();
        }
        boolean active = planned.isEmpty() || !passive(planned.get());
        if (nightIn) {
            if (relocate != null) endRelocating();
            stuckClock = 0;
            active = false;
        }
        // On the way to the End the leg keeps its own headway (its headings turn when they stop gaining ground): the
        // portal's watchdog counts only the portal's materials, which never change out there.
        if (endGoal() && stronghold.active(body.entity())) {
            // F-25c6t1: the watchdog is held only while the leg's own clock has its step's headway, or the leg is done and
            // standing by. A step that gives out none (the fortress search's explore, a walk to a seen spawner, the work
            // shared with the campaign) is the watchdog's to time, as anywhere else: holding both off left e40c10's 606 in
            // one place 44 minutes with no spell.
            if (stronghold.headway() != null || stronghold.stage() == dev.kindred.core.survival.StrongholdRunPlanner.Stage.DONE) {
                stuckClock = 0;
                active = false;
            }
            // Its step's own headway instead (F-25c6k3): a spell with none is counted and a move elsewhere begun, as the
            // watchdog's are, in this dimension.
            Optional<Task> away = legHeadway(body, planned, nightIn, tick);
            if (away.isPresent()) {
                progress = stageLabel(stage) + NO_PROGRESS_HERE + away.get().label();
                lastActive = false;
                return away;
            }
        } else {
            leg.reset();
            legWaiting = null;
            legRelocate = false;
        }
        // Nor once the goal is reached: there is no progress left to make (F-25c4al).
        if (!endGoal() && stage == PortalRunPlanner.Stage.DONE) {
            stuckClock = 0;
            relocate = null;
            active = false;
        }
        // A move elsewhere under way goes on through the plan's own slow work by hand, which is no time stuck: run by turns,
        // the plan's climb by hand and the move's dug two ways out of one pocket, neither finished (F-25c4an).
        boolean byHand = relocate != null && planned.isPresent() && planned.get().label().endsWith(" by hand");
        if (active || byHand) {
            // A rescue is wanted after a minute with no progress, its own move elsewhere begun alongside it (F-29b).
            if (rescueOn && rescueSpell == 0 && rescuePlan == null && quietClock > RESCUE_AFTER_TICKS) {
                openRescueSpell(groundBelow(body.entity()));
                tryRecipe(body.entity());
            }
            // The watchdog's spell is still three minutes: a move begun early for a rescue is counted as one only then.
            if (relocate != null && relocateEarly && stuckClock > stuckTicks) countSpell();
            else if (relocate == null && stuckClock > stuckTicks) {
                // On the End leg its move elsewhere is along where it is, never home, as the leg's own is (F-25c6t1): home is
                // in another world there, every third spell (relocateFor's level % 3).
                boolean endLeg = endGoal() && stronghold.active(body.entity());
                startRelocating(groundBelow(body.entity()), !endLeg);
                // On the End leg its move elsewhere is the leg's to carry on (legHeadway clears any other), in this world.
                if (endLeg && relocate != null) {
                    legRelocate = true;
                    legRelocateWorld = body.entity().getServerWorld().getRegistryKey();
                    legRelocateSince = tick;
                }
            }
            if (relocate == null && stuckClock <= stuckTicks && pacing()) {
                // Pacing a ledge: its move elsewhere begins now, not at the end of the spell (F-35k). It is counted as a spell
                // only then, as a move begun for a rescue is.
                relocateFor(stuckLevel + 1 + pacedMoves++);
                relocateEarly = true;
                paced = 0;
                KindredMod.LOGGER.info("{} paces a ledge at {} with every way off it a drop or water; trying {} now", body.entity().getName().getString(),
                        lastFeet.toShortString(), relocate.toShortString());
            }
            Optional<Task> away = relocateStep(body);
            // The frame site given up by its move back just now: the plan was made for that site, its fallback a climb away.
            // Nothing is given out this tick; the next plans the cast anew (F-25c4bx4).
            if (strandedGivenUp) {
                strandedGivenUp = false;
                progress = stageLabel(stage) + ": gives up its frame site, which it cannot get back to";
                lastActive = false;
                return Optional.empty();
            }
            // A step that keeps failing ends this move elsewhere, as it would end any plan step; the next stuck spell tries another heading.
            if (away.isPresent() && setAside.getOrDefault(away.get(), Long.MIN_VALUE) > tick) {
                endRelocating();
                away = Optional.empty();
            }
            if (away.isPresent()) {
                progress = stageLabel(stage) + NO_PROGRESS_HERE + away.get().label();
                lastActive = true;
                return away;
            }
        }
        lastActive = active;
        if (stuckLevel > 0) progress += " (tried elsewhere " + stuckLevel + (stuckLevel == 1 ? " time)" : " times)");
        if (planned.isPresent() && !passive(planned.get())) workGiven = planned.get();
        return planned;
    }

    /**
     * Safety, shelter and honest waiting: time spent on these is not time stuck. A sapling takes many minutes to
     * grow, and on a sky island nothing else gives wood (sky-island run 1's watchdog fired while it waited).
     */
    private static boolean passive(Task task) {
        String label = task.label();
        return label.equals("Wait for daylight") || label.equals("Rest to heal") || label.startsWith("Fight")
                || label.startsWith("Take cover") || label.startsWith("Run from") || label.startsWith("Back off")
                || label.startsWith("Close in") || label.startsWith("Seal the shelter") || label.startsWith("Dig in")
                || label.startsWith("Place a torch") || label.startsWith("Get out of the water") || label.startsWith("Hole up")
                || label.startsWith("Hold the passage") || label.endsWith(" by hand") || label.startsWith("Wait for the sapling");
    }

    /** A new stage, or a new best in a counter the route needs. */
    private boolean gainedSomething() {
        boolean better = false;
        PortalRunSnapshot s = lastSnapshot;
        if (s != null) {
            int[] values = {stage.ordinal(), s.pickaxeTier(), s.swordTier(), s.chestArmorTier(), Math.min(s.woodUnits(), 40),
                    Math.min(s.cobble(), PortalRunPlanner.COBBLE_TARGET), Math.min(s.coal(), 8), Math.min(s.rawIron() + s.ironIngots(), 24),
                    s.ironIngots(), s.diamonds(), s.obsidian(), s.flint(), s.flintAndSteel(), s.emptyBuckets() + s.waterBuckets()};
            for (int i = 0; i < values.length; i++) {
                Integer before = best.get("c" + i);
                if (before == null || values[i] > before) {
                    if (before != null) better = true;
                    best.put("c" + i, values[i]);
                }
            }
        }
        return better;
    }

    /**
     * Pick somewhere else to work from: a new heading two dozen blocks off, and every third time home. A sky island
     * has no somewhere else, and a tunnel across it only spends the ground it stands on (sky-island run 1 dug its
     * top layer away): there, everything set aside is looked at again from where the player stands. Without
     * {@code homeward} (the End leg, F-25c6t1) its move is along where it is, never home nor up, as the leg's own is.
     */
    private void startRelocating(boolean elsewhere, boolean homeward) {
        stuckSpells++;
        logHold.clear(); // F-25c4cr3: nothing held into a new spell.
        event("no progress for a while near " + lastFeet.toShortString().replace(",", "") + " (" + progress + ")");
        stuckLevel++;
        stuckClock = 0;
        digger.forgetTunnelled();
        if (!elsewhere) {
            cellsAside.clear();
            futile.clear(); // What was set aside is looked at again: so is every hopeless way (F-25c6k1).
            approaches.clear();
            repeatFailures.clear();
            setAside.clear();
            generatorTried.clear();
            exploreStalls = 0;
            KindredMod.LOGGER.info("Goal made no progress for {} ticks near {} with nowhere else to go; looking again at what was set aside (attempt {})",
                    stuckTicks, lastFeet.toShortString(), stuckLevel);
            return;
        }
        if (homeward) relocateFor(stuckLevel);
        else relocateFor(stuckLevel, false);
        KindredMod.LOGGER.info("Goal made no progress for {} ticks near {}; trying {} (attempt {})", stuckTicks,
                lastFeet.toShortString(), relocate.toShortString(), stuckLevel);
    }

    /**
     * The End leg's headway (F-25c6k3), under way to the End where the watchdog is off. The step the leg gave out names
     * what it is getting to and how far off it is ({@link StrongholdLeg#headway}); {@link #STUCK_TICKS} of working time
     * with that distance never {@link LegHeadwayClock#HEADWAY} below its best ({@link LegHeadwayClock}) is a spell, counted
     * and logged as the watchdog's are, and a move elsewhere is begun along where it stands, never home and never through a
     * portal: in another dimension it ends. Only time at the step itself counts: a step of the plan with no headway of its
     * own (gathering for the way, a follow-up gate), a passive step (a fight, cover, rest), a task of the runtime's own in
     * between ({@link #elsewhere()}: eating, a fight under the arbiter) and the move elsewhere pause the clock and never
     * reset it. A wait at the step (in the portal, dug in for the night) is not counted, and is logged once it passes the
     * same time. The walk to its portal, near (slice a) and far (slice b), had no other bound.
     */
    private Optional<Task> legHeadway(NativePlayerBody body, Optional<Task> planned, boolean nightIn, long tick) {
        var player = body.entity();
        var world = player.getServerWorld().getRegistryKey();
        if (legRelocate) {
            if (relocate != null && world.equals(legRelocateWorld) && !nightIn && tick - legRelocateSince > stuckTicks) {
                KindredMod.LOGGER.info("{} leg's move elsewhere to {} ends after {} ticks, not got there (F-25c6k3)", player.getName().getString(),
                        relocate.toShortString(), tick - legRelocateSince);
                endRelocating();
            }
            if (relocate != null && world.equals(legRelocateWorld) && !nightIn) {
                Optional<Task> away = relocateStep(body);
                if (away.isPresent() && setAside.getOrDefault(away.get(), Long.MIN_VALUE) > tick) {
                    endRelocating();
                    away = Optional.empty();
                }
                if (away.isPresent()) {
                    leg.pass(null, 0, false);
                    legWaiting = null;
                    return away;
                }
            } else if (relocate != null) {
                endRelocating();
            }
            legRelocate = false;
        }
        relocate = null;
        StrongholdLeg.Headway h = stronghold.headway();
        // Nothing to do between passes at a step of its own, at the same stage within a clock of the last: more of that
        // step's stall, not a clock of its own (F-25c6k3, slice f). The walk to a portal it could not reach and "waiting
        // for a feasible step" by turns had each start the other's clock afresh, so neither came to a spell.
        // Only a step that was work, not a wait at it (in the portal, dug in), and only between its passes: an empty pass
        // after a wait in the portal was put to the wait and its time went uncounted.
        if (h != null && h.target() == null && h.stage().startsWith(StrongholdLeg.WAITING_FOR_A_STEP) && lastStepHeadway != null
                && lastStepHeadway.waiting() == null && stronghold.stage() == lastStepStage && tick - lastStepTick <= STEP_GAP) {
            h = new StrongholdLeg.Headway(lastStepHeadway.stage(), lastStepHeadway.target(), leg.best(), lastStepHeadway.waiting(),
                    lastStepHeadway.label());
        } else if (h != null && !h.stage().startsWith(StrongholdLeg.WAITING_FOR_A_STEP)) {
            lastStepHeadway = h;
            lastStepStage = stronghold.stage();
            lastStepTick = tick;
        }
        // Another step of the plan (gathering for the way, a follow-up gate): the clock paused where it is, its step and
        // best kept.
        if (h == null) {
            leg.pass(null, 0, false);
            legWaiting = null;
            return Optional.empty();
        }
        // A safety step or honest wait of the campaign's own in its place (a fight, cover, rest) is a wait: timed for its
        // line, never counted.
        // The leg's own fight for a drop (slice d) is its work, though a fight of the campaign's own is a wait: told apart by
        // the task the leg gave out for it.
        boolean passiveStep = planned.isPresent() && passive(planned.get()) && !planned.get().label().equals(h.label());
        // One clock an item for the fight for a drop (slice d), and a pass with nothing of the leg's own to do (slice f): no
        // target, "-" for it.
        String at = h.target() == null ? "-" : h.target().toShortString();
        String key = h.stage() + " " + at + " " + world.getValue().getPath();
        boolean waiting = h.waiting() != null || nightIn || passiveStep;
        leg.pass(key, h.off(), waiting);
        legWaiting = !waiting ? null : h.waiting() != null ? h.waiting() : nightIn ? "dug in for the night" : planned.get().label();
        if (leg.waitToLog(stuckTicks)) {
            KindredMod.LOGGER.info("{} leg waiting {} ticks: {} ({}, {}) (F-25c6k3)", player.getName().getString(), leg.waited(), legWaiting,
                    h.stage(), at);
        }
        if (leg.spentToLog(stuckTicks)) {
            KindredMod.LOGGER.info("{} leg still without headway {} ticks after its spell: {}, {}, {}; one spell a stall, {} ticks latched in all, still stuck time (F-25c6k3)",
                    player.getName().getString(), leg.worked(), h.stage(), at, LegHeadwayClock.bestText(StrongholdLeg.fightStage(h.stage()), leg.best()),
                    legLatchedTicks);
        }
        if (leg.spell(stuckTicks)) {
            KindredMod.LOGGER.info("{} leg made no headway: {}, {}, {} ticks, {} (F-25c6k3)", player.getName().getString(), h.stage(),
                    at, leg.worked(), LegHeadwayClock.bestText(StrongholdLeg.fightStage(h.stage()), leg.best()));
            stuckSpells++;
            event("no progress for a while near " + lastFeet.toShortString().replace(",", "") + " (" + progress + ")");
            stuckLevel++;
            if (StrongholdLeg.oneSpellAStall(h.stage())) leg.spellCountedOnce(h.off());
            else leg.spellCounted(h.off());
            digger.forgetTunnelled();
            relocateFor(stuckLevel, false);
            legRelocate = true;
            legRelocateWorld = world;
            legRelocateSince = tick;
            String givenUp = stronghold.noHeadway(h.stage());
            if (givenUp != null) KindredMod.LOGGER.info("{} sets aside {} (F-25c6k3)", player.getName().getString(), givenUp);
            KindredMod.LOGGER.info("Goal made no progress for {} ticks near {} on its way to the End; trying {} (attempt {})", stuckTicks,
                    lastFeet.toShortString(), relocate.toShortString(), stuckLevel);
        }
        return Optional.empty();
    }

    /**
     * A task of the runtime's own was dispatched instead of the plan's (eating, a fight, a survival step under the
     * arbiter), or the plan's task was stopped for a fight: the time since the last pass is not the leg's step's
     * (F-25c6k3). Called from {@link PlayerRuntime} and {@link #taskInterrupted}.
     */
    void elsewhere() {
        answers.bump(); // A task of its own in the plan's place: a new decision due (F-25c6j8).
        leg.elsewhere();
    }

    /** The leg's clock, for the fixtures (F-25c6k3). */
    LegHeadwayClock legClockForTest() { return leg; }

    /** How far above its feet a move elsewhere goes when the plan's own step was a climb up (F-25c4do1). */
    static final int RELOCATE_RISE = 24;

    /** How far along a heading a move elsewhere looks for the end of the water it saw, every heading toward it (F-25c4do1a). */
    static final int RELOCATE_SHORE = 48;

    /**
     * The move elsewhere of attempt {@code level}: a heading turned once more for each, and every third home. When the
     * plan's own step was a climb up toward something (food, the surface, logs), the new place is up as well as along, not at
     * its own level: hurt and out of food at Y=-47 in E-40's iteration 30 (`e40a30-63b97ac`, 505 Kindred), its climb toward
     * the surface for food was put off by one sideways move after another at that depth. Nor is it a place it saw to be
     * open water: far out at sea, two moves 24 on along the sea's surface came before the one home that ended the spell
     * (FACTIONS A's shipped-configuration runs on 101; F-25c4do1), nor a cell of water it saw at a shore, where land within
     * two makes the water not open. Every heading toward water, it goes home if it has one; with no home, to the nearest
     * end of the water it saw along the four headings, the first column beyond 24 not seen as water, within
     * {@link #RELOCATE_SHORE}. Before, it went on 24 along its first heading at its own level, into that water: swimming far
     * out in the relocate fixture's pool, every move went to water it saw (CI on #572, #580, #585; main 1 in 10, F-25c4do1a).
     */
    private void relocateFor(int level) {
        // The stranded cast's move goes back to its frame site's stand, ahead of the turned heading and of the move home: its
        // frame half cast is the work it has, and nothing else gives it a task there (F-25c4bx4). Only the target changes; the
        // watchdog's clock, thresholds and timing are its own. The End leg's move along (F-25c6k3) is not a cast's, and is left be.
        PortalSite stranded = strandedSite;
        if (stranded != null && stranded == portalSite && lastTick - castStrandedAt <= STRANDED_FRESH) {
            goBackTo(stranded);
            return;
        }
        relocateFor(level, true);
    }

    /** As {@link #relocateFor(int)}; without {@code homeward} never home nor up, a move along where it is (F-25c6k3). */
    private void relocateFor(int level, boolean homeward) {
        Direction heading = digDirection();
        for (int i = 0; i < level; i++) heading = heading.rotateYClockwise();
        boolean homeFar = homeward && home != null && home.getSquaredDistance(lastFeet) > 16 * 16;
        if (level % 3 == 0 && homeFar) {
            relocateTo(home);
            return;
        }
        int rise = homeward && climbWanted() ? RELOCATE_RISE : 0;
        Direction first = heading;
        for (int turn = 0; turn < 4; turn++) {
            BlockPos to = lastFeet.offset(heading, 24).up(rise);
            if (!knowledge.seenWaterColumn(to) && !knowledge.seenOpenWaterToward(lastFeet, to, FactionsPlayer.OPEN_WATER)) {
                if (rise > 0 || turn > 0) KindredMod.LOGGER.info("F-25c4do1: the move elsewhere from {} goes to {}: {}{}", lastFeet.toShortString(),
                        to.toShortString(), rise > 0 ? "up " + rise + " for the plan's own climb (" + progress + ")" : "along",
                        turn > 0 ? ", " + turn + " heading(s) toward water it saw passed over" : "");
                relocateTo(to);
                return;
            }
            heading = heading.rotateYClockwise();
        }
        BlockPos shore = homeFar ? null : waterEnd(first, rise);
        KindredMod.LOGGER.info("F-25c4do1: the move elsewhere from {}: every heading toward water it saw; {}", lastFeet.toShortString(),
                homeFar ? "home, " + home.toShortString() : shore != null ? "to the nearest end of it, " + shore.toShortString() + " (F-25c4do1a)" : "on as before");
        relocateTo(homeFar ? home : shore != null ? shore : lastFeet.offset(first, 24).up(rise));
    }

    /**
     * The nearest end of the water it saw along the four headings from {@link #lastFeet}, starting with {@code first}: the
     * first column beyond 24 not seen as water, within {@link #RELOCATE_SHORE}, raised by {@code rise}; null when every
     * heading is water that far (F-25c4do1a).
     */
    private BlockPos waterEnd(Direction first, int rise) {
        BlockPos best = null;
        int nearest = Integer.MAX_VALUE;
        Direction heading = first;
        for (int turn = 0; turn < 4; turn++) {
            for (int along = 25; along <= RELOCATE_SHORE && along < nearest; along++) {
                BlockPos at = lastFeet.offset(heading, along);
                if (!knowledge.seenWaterColumn(at)) {
                    nearest = along;
                    best = at.up(rise);
                    break;
                }
            }
            heading = heading.rotateYClockwise();
        }
        return best;
    }

    /** Whether the plan's own step, when the spell came, was a climb up (F-25c4do1). */
    private boolean climbWanted() {
        // A climb toward something (food, the surface, logs), not the fallback "Climb to find another way", which is the
        // plan with no way on: there, a move up was a target it could not walk to, where one at its own level walked and
        // bridged it out of the spell (corpus e40a20-79a9aad-8675309-kindred-116320, in this change's gate).
        return progress != null && progress.contains(" - Climb toward");
    }

    /** The tick of its last turn, 0 before its first (fixtures only): a move begun before then has its clock from tick 0. */
    long lastTickForTest() { return lastTick; }

    /**
     * A back-off that just ended with a mob on foot in reach, as the goal itself marks one gainless (fixtures only,
     * F-25c4dh7): held from backing off or holing up for {@link #GAINLESS_HOLD} ticks from its last turn.
     */
    void backOffGainlessForTest() {
        backOffEndedAt = lastTick;
        backOffGainlessUntil = lastTick + GAINLESS_HOLD;
    }

    /**
     * A back-off that just failed, as a blocked walk marks one in {@link #taskFinished} (fixtures only, F-25c4ee): no way off
     * is tried again for 100 ticks from its last turn.
     */
    void backOffFailedForTest() {
        backOffFailedUntil = lastTick + 100;
    }

    /** The watchdog's move elsewhere chosen now as if its feet were at {@code feet}, attempt 1 (fixtures only, F-25c4do1a). */
    void relocateFromForTest(BlockPos feet) {
        lastFeet = feet.toImmutable();
        relocateFor(1);
    }

    /** Where the move elsewhere under way is going, or null (fixtures only). */
    BlockPos relocateTargetForTest() { return relocate; }

    /**
     * The watchdog's spell, three minutes with no progress, while a move elsewhere begun early for a rescue is under way
     * (F-29b): counted as every spell is, the move going on with the heading it has.
     */
    private void countSpell() {
        stuckSpells++;
        event("no progress for a while near " + lastFeet.toShortString().replace(",", "") + " (" + progress + ")");
        stuckLevel++;
        stuckClock = 0;
        relocateEarly = false;
        digger.forgetTunnelled();
        KindredMod.LOGGER.info("Goal made no progress for {} ticks near {}; its move elsewhere toward {} goes on (attempt {})", stuckTicks,
                lastFeet.toShortString(), relocate.toShortString(), stuckLevel);
    }

    /** Progress on its goal (F-29b): the rescue's clock starts again and the spell it was wanted for is over. */
    private void progressMade(long tick) {
        quietClock = 0;
        spellStart = tick;
        // Progress once a plan of this spell has run, while it runs or within its watch: the spell is out (F-29c).
        if (rescueSpell != 0 && spellPlanned && !spellOut && (rescuePlan != null || watchUntil >= tick || rescueRoundWanted != 0)) spellEnded(true);
        rescueSpell = 0;
        rescueRoundWanted = 0;
        watchUntil = 0;
    }

    /**
     * A minute with no progress (F-29b): a rescue is wanted for this spell, and its own move elsewhere is begun alongside it
     * if none is under way, the first try the adviser is told of. The move is not a watchdog's spell until three minutes
     * have passed with no progress, as every spell is.
     */
    /**
     * A recipe learned in this kind of scene is tried first, at no token cost, before any round is asked of the model
     * (F-29d): parsed and checked against the skills installed like any plan. The model is asked only if it fails.
     */
    private void tryRecipe(ServerPlayerEntity player) {
        spellSignature = signature(player);
        recipeTried = null;
        recipeRunning = false;
        if (recipes == null) return;
        var recipe = recipes.match(spellSignature);
        if (recipe.isEmpty()) return;
        var parsed = dev.kindred.core.rescue.RescuePlan.parse(recipe.get().steps(), "A recipe learned here before.");
        if (parsed.plan().isEmpty()) return;
        for (var step : parsed.plan().get().steps())
            for (String skill : dev.kindred.core.rescue.RescuePlan.uses(step.verb())) if (!rescueInstalled.contains(skill)) return;
        recipeTried = recipe.get();
        recipeRunning = true;
        rescueRoundWanted = 0;
        note("rescue recipe: spell " + rescueSpell + ", " + parsed.plan().get().text() + " (weight " + recipeTried.weight() + ")");
        KindredMod.LOGGER.info("{} rescue recipe tried first: {} for {}", rescueName, parsed.plan().get().text(), spellSignature.key());
        rescue(parsed.plan().get(), rescueSpell, rescueName);
    }

    private void openRescueSpell(boolean elsewhere) {
        rescueSpell = ++rescueSpells;
        recipeTried = null;
        recipeRunning = false;
        learnWhenDone = false;
        ranSteps.clear();
        spellRound = 0;
        rescueRoundWanted = 1;
        watchUntil = 0;
        spellPlanned = false;
        spellOut = false;
        spellLog.clear();
        lookWay = null;
        if (relocate == null && elsewhere) {
            relocateFor(stuckLevel + 1);
            relocateEarly = true;
        }
        event("no progress for a minute near " + lastFeet.toShortString().replace(",", "") + "; a way out wanted"
                + (relocate == null ? "" : ", its own move toward " + relocate.toShortString() + " under way"), false);
    }

    // ------------------------------------------------------------------ rescue plans (F-29)

    /** Tasks that failed or were refused lately, with why, oldest first: the last five, for a rescue's report. */
    private final java.util.ArrayDeque<String> blocked = new java.util.ArrayDeque<>();

    /** Its last few steps refused or failed, oldest first, as its stuck report gives them: for fixtures. */
    List<String> blockedForTest() {
        return List.copyOf(blocked);
    }
    /** The stuck spell a rescue is wanted for: a minute with no progress (F-29b); 0 for none. */
    private int rescueSpell;
    /** Rescue spells opened, for their numbers; whether rescues are on for this player (the bridge says, each look). */
    private int rescueSpells;
    private boolean rescueOn;
    /** A minute of no progress before a rescue is wanted (F-29b); F-29 waited for two of the watchdog's spells. */
    static final long RESCUE_AFTER_TICKS = 1_200;
    /** Active game time with no progress, not reset by a move elsewhere, and the tick the last progress was made. */
    private long quietClock, spellStart;
    /** A move elsewhere begun for a rescue before the watchdog's spell: counted as a spell when its three minutes pass. */
    private boolean relocateEarly;
    /** The body the goal last looked with, for what its tools can break in a rescue's report. */
    private NativePlayerBody rescueBody;
    /** Rounds a spell may have (F-29c), each its own plan, each told how the last one's steps went. */
    static final int RESCUE_ROUNDS = 3;
    /** After a plan carried out to its end: twenty seconds of game time for the goal to make progress (F-29c). */
    static final long RESCUE_WATCH_TICKS = 400;
    /** The round asked or being carried out this spell; the round wanted next (0 for none); when the watch ends. */
    private int spellRound, rescueRoundWanted;
    private long watchUntil;
    /** Whether this spell has had a plan carried out, and whether it is over (out, or its rounds spent). */
    private boolean spellPlanned, spellOut;
    /** What each round's steps came to, this spell, and the round being carried out's (F-29c). */
    private final List<String> spellLog = new java.util.ArrayList<>();
    private final List<String> roundOutcomes = new java.util.ArrayList<>();
    /** The server's rescue recipes and the skills installed for a plan (F-29d); none until the runtime gives them. */
    private dev.kindred.core.rescue.RescueRecipes recipes;
    private java.util.Set<String> rescueInstalled = java.util.Set.of();
    /** The spell's scene at its start, the recipe being tried first, and the steps of the last plan that ran, as far as each went. */
    private dev.kindred.core.rescue.RescueSignature spellSignature;
    private dev.kindred.core.rescue.RescueRecipes.Recipe recipeTried;
    private boolean recipeRunning;
    private final List<String> ranSteps = new java.util.ArrayList<>();
    private boolean learnWhenDone;
    /** A look the last round asked for: the next report shows the blocks four that way (F-29c). */
    private dev.kindred.core.rescue.RescuePlan.Way lookWay;
    /** The step's actions given out, the feet at the step's start, and before an executor's one-block move. */
    private int rescueActs, rescueRefusals;
    private boolean rescueSettle;
    private BlockPos rescueStepFrom, rescueMoveFrom;
    /** The plan being carried out, the step it is on, how many of that step's actions are done, and its task given out. */
    private dev.kindred.core.rescue.RescuePlan rescuePlan;
    private int rescueStep, rescueDone;
    private Task rescueTask;
    private long rescueTaskSince;
    /** The longest a plan's step may take before the plan is given up: a minute of game time. */
    static final long RESCUE_STEP_TICKS = 1_200;
    private BlockPos rescueFrom;
    private int rescueFor;
    private String rescueName = "";
    /** The rescues it has carried out, as the log says them: the last fifty. */
    private final java.util.ArrayDeque<String> rescues = new java.util.ArrayDeque<>();
    /** A way out asked for and not yet answered: the bridge sets it as it asks and clears it when the reply has come. */
    private boolean rescueAsked;

    static final String RESCUE_LABEL = "Rescue: ";

    /** The stuck spell a rescue is wanted for, or 0. */
    int rescueWanted() { return rescueSpell; }

    /** The round of this spell wanted next (F-29c): 1 for its first, 0 when none is (one under way, the spell out or spent). */
    int rescueRound() { return rescueSpell == 0 || spellOut ? 0 : rescueRoundWanted; }

    /** A reply with no plan in it, or none at all (F-29c): the spell's conversation is over, and the local rules go on. */
    void rescueUnanswered() {
        spellLog.add("round " + spellRound + ": no plan came back");
        spellEnded(false);
    }

    /** Whether a rescue plan is being carried out. */
    boolean rescuing() { return rescuePlan != null; }

    /** Told by the bridge as it asks for a way out, and again when the reply has come or failed (F-29). */
    void rescueAsked(boolean asked) {
        // The time from the spell's start to its ask, for the evaluation (F-29b).
        if (asked && !rescueAsked) {
            spellRound = Math.max(1, rescueRoundWanted);
            rescueRoundWanted = 0;
            note("rescue asked: spell " + rescueSpell + " round " + spellRound + ", " + (lastTick - spellStart) + " ticks after its last progress");
        }
        rescueAsked = asked;
    }

    /** Whether rescues are on for this player: the bridge says so each look (F-29b). */
    void rescueOn(boolean on) { rescueOn = on; }

    /** Whether rescues are asked for this goal's stuck spells: its rescue then keeps the spell's scene itself. */
    boolean rescueOn() { return rescueOn; }

    /** The server's rescue recipes, shared by every player, and the skills a plan may use (F-29d). */
    void recipes(dev.kindred.core.rescue.RescueRecipes book, java.util.Set<String> installed) {
        recipes = book;
        rescueInstalled = installed == null ? java.util.Set.of() : installed;
    }

    /** The scene's signature as the player sees it now (F-29d). */
    dev.kindred.core.rescue.RescueSignature signature(ServerPlayerEntity player) {
        int tier = lastSnapshot == null ? 0 : lastSnapshot.pickaxeTier();
        return dev.kindred.core.rescue.RescueSignature.of(slice(player), player.getServerWorld().getLightLevel(player.getBlockPos()),
                heldBlock(player) >= 0, tier);
    }

    /** A line among the rescues' that is no plan: an ask (F-29b). */
    private void note(String line) {
        if (rescues.size() >= 50) rescues.removeFirst();
        rescues.addLast(line);
    }

    /**
     * A way out asked for and nothing about it a danger: the goal gives out nothing, and a walk of its own under way stops
     * where it is, so the plan finds the player where it asked from (F-29).
     */
    boolean holdingForRescue(ServerPlayerEntity player) { return rescueAsked && calm(player); }

    /** The rescues carried out, oldest first: {@code rescue: <steps> -> unstuck} or {@code -> failed <why>}. */
    List<String> rescues() { return List.copyOf(rescues); }

    /** For fixtures (F-29b): whether a move elsewhere is under way, and whether it was begun early for a rescue. */
    /** Its last steps that completed, by label, oldest first, at most 64 (F-35n's fixture). */
    /** Test-only (F-22c150): indexed by a total that only grows; the last 4096 labels kept, far past any fixture's watch. */
    private final CompletedLog completedForTest = new CompletedLog(4096);

    java.util.List<String> completedForTest() { return completedForTest.list(); }

    /** The pickup's next step for a fixture (F-22c74): what {@code pickUpLoose} would do now. */
    Optional<Task> pickUpLooseForTest(NativePlayerBody body) { return pickUpLoose(body); }

    boolean relocatingForTest() { return relocate != null; }

    /** Where its next explore walk would go from where it stands (F-35m's fixtures), its heading kept as it turns. */
    Optional<BlockPos> exploreTargetForTest(ServerPlayerEntity player) {
        return explore(player, "a fixture").map(task -> position(task.args()));
    }

    /** Whether a walk to {@code to} would take it out under the sky, by the night's rule (F-35m's fixtures). */
    static boolean outUnderTheSkyForTest(ServerPlayerEntity player, BlockPos to) {
        Task walk = go(to, 1, true, "a fixture");
        var way = wayOutUnderTheSky(player, to);
        return outUnderTheSky(player, walk) || way.isPresent() && !way.get().equals(UNSEEN);
    }

    /** The census's reads as the campaign asks them, for F-22c135c and d's fixtures. */
    boolean belowRimForTest(ServerPlayerEntity player) { return belowRim(player); }

    boolean inPitForTest(ServerPlayerEntity player) { return inPit(player); }

    boolean underTrunkForTest(ServerPlayerEntity player) { return underTrunk(player); }
    /** Its End fight, for F-22c135h's fixture. */
    EndFightLeg endFightForTest() { return stronghold.endFight(); }

    /** The cell the goal's gather would go for first (its first {@code nearest}, with the one rule {@link #gatherable}). */
    Optional<BlockPos> gatherTargetForTest(NativePlayerBody body, WorldKnowledge.Kind kind, int radius, Predicate<BlockPos> also) {
        var player = body.entity();
        return knowledge.nearest(player.getServerWorld(), kind, player.getBlockPos(), gatherable(body, kind, radius, also));
    }

    boolean relocatingEarlyForTest() { return relocate != null && relocateEarly; }

    /** For fixtures: the watchdog gives a spot up after {@code ticks} of no progress rather than three minutes. */
    void stuckTicksForTest(long ticks) { stuckTicks = ticks; }

    /**
     * For fixtures only, a setter: the eight-block cells from {@code from} to {@code to} stood in, as its watchdog records
     * them when it walks there, and the heading its digs go along (F-25c4dq). Package-private; called from no main source.
     */
    void groundStoodInForTest(BlockPos from, BlockPos to, Direction heading) {
        for (BlockPos cell : BlockPos.iterate(from, to)) seenCells.add(BlockPos.asLong(cell.getX() >> 3, cell.getY() >> 3, cell.getZ() >> 3));
        digDirection(heading);
    }

    /**
     * What a rescue's adviser is told (F-29, F-29b), about a thousand tokens: where it is and how it is; the light, the time
     * and the hostile mobs it can see; the blocks round it nine by nine and five high as it sees them, each kind of block a
     * letter and what it cannot see a question mark; where it can walk each way and what stops it, how far it could climb
     * and what is under it, worked out from those blocks alone; what it can break, place and carry; the last five things
     * refused or failed; what the goal wants next; its stance and habits; and what its own tries did this spell. Only what
     * it can see from where it stands, as a player sees it.
     */
    String rescueReport(ServerPlayerEntity player, String name) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var slice = slice(player);
        var out = new StringBuilder();
        out.append(name).append(" is stuck at ").append(feet.getX()).append(' ').append(feet.getY()).append(' ').append(feet.getZ())
                .append(" in the ").append(world.getRegistryKey().getValue().getPath().replace('_', ' '))
                .append(player.isOnGround() ? ", standing" : player.isTouchingWater() ? ", in water" : ", not on the ground")
                .append(", health ").append(Math.round(player.getHealth())).append("/20, food ").append(player.getHungerManager().getFoodLevel())
                .append("/20.\n");
        long time = world.getTimeOfDay() % 24_000;
        int seen = Threats.in(world, player.getBoundingBox().expand(16, 8, 16),
                mob -> mob.isAlive() && player.canSee(mob)).size();
        out.append("Light at its feet ").append(world.getLightLevel(feet)).append(", sky over it ").append(world.isSkyVisible(feet.up()) ? "open" : "closed")
                .append("; ").append(world.isNight() ? "night" : "day").append(" (time ").append(time).append(" of 24000)")
                .append("; hostile mobs in sight within 16 blocks: ").append(seen).append(".\n");
        out.append("The blocks round it as it sees them, from two below its feet to two above; in each layer rows run north to south and "
                + "columns west to east; P is the player, . open, ~ water, ^ lava, ? not seen:\n");
        var key = new LinkedHashMap<String, Character>();
        out.append(slice.grid(key));
        var unbreakable = slice.unbreakableIds();
        out.append("Key: ");
        key.forEach((id, letter) -> out.append(letter).append(' ').append(id).append(unbreakable.contains(id) ? " (cannot break)" : "").append("; "));
        out.append("\n");
        out.append(slice.waysText(8));
        // The look the last round asked for (F-29c): the blocks four that way, only as far as it sees them from here.
        if (lookWay != null) {
            int ox = 0, oy = 0, oz = 0;
            switch (lookWay) {
                case NORTH -> oz = -4;
                case SOUTH -> oz = 4;
                case EAST -> ox = 4;
                case WEST -> ox = -4;
                case UP -> oy = 4;
                case DOWN -> oy = -4;
            }
            var look = sliceAt(player, ox, oy, oz);
            out.append("Its look ").append(lookWay.name().toLowerCase(java.util.Locale.ROOT))
                    .append(": the blocks centred four that way, only as far as it sees them from where it stands (P where it stands):\n");
            out.append(look.grid(key));
            out.append("Key now: ");
            key.forEach((id, letter) -> out.append(letter).append(' ').append(id).append("; "));
            out.append("\n");
            lookWay = null;
        }
        int tier = lastSnapshot == null ? 0 : lastSnapshot.pickaxeTier();
        var near = slice.unbreakableWithin(4.5);
        out.append("What it can break: its best pickaxe is ").append(switch (tier) {
                    case 0 -> "none"; case 1 -> "wooden or golden"; case 2 -> "stone"; case 3 -> "iron"; case 4 -> "diamond"; default -> "netherite";
                }).append(", so ").append(dev.kindred.core.rescue.RescueSlice.harvests(tier))
                .append(near.isEmpty() ? "; every block it sees within reach it can break" : "; within reach it cannot break " + String.join(", ", near))
                .append(".\n");
        var inventory = player.getInventory();
        int blocks = 0, torches = 0, ladders = 0, waterBuckets = 0, boats = 0;
        var carried = new LinkedHashMap<String, Integer>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            var stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            carried.merge(Registries.ITEM.getId(stack.getItem()).getPath() + (slot < 9 ? " (hotbar)" : ""), stack.getCount(), Integer::sum);
            var item = stack.getItem();
            if (item == net.minecraft.item.Items.TORCH) torches += stack.getCount();
            else if (item == net.minecraft.item.Items.LADDER) ladders += stack.getCount();
            else if (item == net.minecraft.item.Items.WATER_BUCKET) waterBuckets++;
            else if (item instanceof net.minecraft.item.BoatItem) boats += stack.getCount();
            else if (item instanceof net.minecraft.item.BlockItem block && !block.getBlock().getDefaultState().hasBlockEntity()
                    && block.getBlock().getDefaultState().isFullCube(world, BlockPos.ORIGIN)) blocks += stack.getCount();
        }
        out.append("What it can place: ").append(blocks).append(" full blocks, ").append(torches).append(" torches, ").append(ladders)
                .append(" ladders, ").append(waterBuckets).append(" water buckets, ").append(boats).append(" boats.\n");
        out.append("Carries: ");
        if (carried.isEmpty()) out.append("nothing");
        carried.forEach((item, count) -> out.append(count).append(' ').append(item).append("; "));
        out.append("\n");
        out.append("Refused or failed lately, oldest first:").append(blocked.isEmpty() ? " nothing\n" : "\n");
        for (String b : blocked) out.append("- ").append(b).append('\n');
        out.append("The goal: ").append(stageLabel(stage)).append("; doing: ").append(progress).append(".\n");
        out.append("Stance: ").append(stance()).append("; habits: ").append(habits.isEmpty() ? "none" : habits.toString()).append(".\n");
        out.append("Its own tries: no progress for ").append((lastTick - spellStart) / 20).append(" seconds of game time");
        if (relocate != null) {
            int dx = relocate.getX() - feet.getX(), dz = relocate.getZ() - feet.getZ();
            out.append("; its own move elsewhere is under way toward ").append(relocate.getX()).append(' ').append(relocate.getY()).append(' ')
                    .append(relocate.getZ()).append(" (").append(Math.abs(dz) >= Math.abs(dx) ? (dz < 0 ? "north" : "south") : (dx > 0 ? "east" : "west"))
                    .append(", ").append(Math.round(Math.sqrt(feet.getSquaredDistance(relocate)))).append(" blocks off), and stops while your plan runs:"
                            + " do not send it the same way");
        } else out.append("; no move elsewhere under way");
        out.append("; moves elsewhere given up before this: ").append(stuckLevel).append(".\n");
        // The spell so far (F-29c): each round's steps and how each went, so the next plan does not repeat them.
        if (!spellLog.isEmpty()) {
            out.append("This is round ").append(Math.max(1, rescueRoundWanted)).append(" of ").append(RESCUE_ROUNDS)
                    .append(" for this spell. The rounds before, each step as it went:\n");
            for (String round : spellLog) out.append("- ").append(round).append('\n');
        }
        return out.toString();
    }

    /** The blocks round the player as it sees them (F-29b): read from the world here, masked to its sight in core. */
    dev.kindred.core.rescue.RescueSlice slice(ServerPlayerEntity player) {
        return sliceAt(player, 0, 0, 0);
    }

    /**
     * The slice centred that far from its feet, masked to what it sees from where it stands (F-29c's look). A look up or
     * down moves the slice's centre that many blocks; sight still starts from its own feet and head.
     */
    dev.kindred.core.rescue.RescueSlice sliceAt(ServerPlayerEntity player, int ox, int oy, int oz) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos().add(ox, oy, oz);
        NativePlayerBody body = rescueBody;
        dev.kindred.core.rescue.RescueSlice.Reader reader = (dx, dy, dz) -> {
            BlockPos at = feet.add(dx, dy, dz);
            if (!world.isChunkLoaded(at) || world.isOutOfHeightLimit(at)) return null;
            var state = world.getBlockState(at);
            var fluid = state.getFluidState();
            boolean empty = state.getCollisionShape(world, at).isEmpty();
            if (empty && fluid.isIn(net.minecraft.registry.tag.FluidTags.LAVA)) return dev.kindred.core.rescue.RescueSlice.Cell.lava();
            if (empty && fluid.isIn(net.minecraft.registry.tag.FluidTags.WATER)) return dev.kindred.core.rescue.RescueSlice.Cell.water();
            if (empty) return dev.kindred.core.rescue.RescueSlice.Cell.OPEN;
            boolean breakable = state.getHardness(world, at) >= 0 && (body == null || NativeBreakAction.bestTool(body, state) != -2);
            return new dev.kindred.core.rescue.RescueSlice.Cell(dev.kindred.core.rescue.RescueSlice.Kind.SOLID,
                    Registries.BLOCK.getId(state.getBlock()).getPath(), !state.isOpaqueFullCube(world, at), breakable,
                    state.getBlock() instanceof net.minecraft.block.FallingBlock);
        };
        return oy == 0 ? dev.kindred.core.rescue.RescueSlice.perceive(reader, ox, oz)
                : dev.kindred.core.rescue.RescueSlice.perceiveAbove(reader, oy);
    }

    /**
     * Carry out {@code plan} (F-29, F-29c), parsed and checked, for the stuck spell {@code spell}: from the next look, a
     * step at a time before anything else of the goal's. A walk, a tunnel, a staircase and a bridge are local executors
     * that work a block at a time from the slice round the player as it sees it, each of their breaks, placements and
     * one-block moves an ordinary recorded task, dispatched and checked as every task is, never the route planner. The
     * first step that does not go, or stops short, ends the plan, and the round's outcome is kept for the next.
     */
    void rescue(dev.kindred.core.rescue.RescuePlan plan, int spell, String name) {
        // Each plan's steps that ran are its own: what a recipe keeps is the last plan's (F-29d).
        ranSteps.clear();
        rescuePlan = plan;
        rescueName = name;
        rescueStep = 0;
        rescueDone = 0;
        rescueActs = 0;
        rescueRefusals = 0;
        rescueSettle = false;
        rescueTask = null;
        rescueFrom = lastFeet;
        rescueStepFrom = lastFeet;
        rescueFor = spell;
        roundOutcomes.clear();
        spellPlanned = true;
        event("a rescue plan: " + plan.text());
    }

    /** A reply turned down before anything moved (F-29): recorded as the rescues carried out are, with why; the round is spent (F-29c). */
    void rescueRefused(List<String> steps, String why, String name) {
        String line = "rescue: " + String.join(", ", steps) + " -> refused: " + why;
        if (rescues.size() >= 50) rescues.removeFirst();
        rescues.addLast(line);
        event(line, false);
        KindredMod.LOGGER.info("{} {}; nothing moved", name, line);
        rescueName = name;
        roundEnded("round " + spellRound + ": " + String.join(", ", steps) + " was refused: " + why, true);
    }

    /** The plan's next task from where the player stands, or none once it is carried out (or cannot be). */
    private Optional<Task> rescueStep(NativePlayerBody body, long tick) {
        // A step given out goes on until it ends: worked out afresh mid-jump, a pillar was a new task each look, the one
        // that ended matched none, and it pillared on until its blocks ran out. One that never ends ends the plan.
        if (rescueTask != null) {
            if (tick - rescueTaskSince <= RESCUE_STEP_TICKS) return Optional.of(rescueTask);
            var step = rescuePlan.steps().get(rescueStep);
            stepOutcome(step, "did not end");
            endRescue("failed: '" + step.text() + "' did not end", tick);
            return Optional.empty();
        }
        var player = body.entity();
        BlockPos feet = player.getBlockPos();
        // A plan given before the goal's first look takes the feet it finds (fixtures hand one so).
        if (rescueFrom == null) rescueFrom = feet;
        if (rescueStepFrom == null) rescueStepFrom = feet;
        while (rescueStep < rescuePlan.steps().size()) {
            var step = rescuePlan.steps().get(rescueStep);
            String label = RESCUE_LABEL + step.text();
            Optional<Task> task;
            switch (step.verb()) {
                case WALK, TUNNEL, STAIRS, BRIDGE -> {
                    if (rescueDone >= step.count()) {
                        task = Optional.empty();
                        break;
                    }
                    // A bound on the step's own actions, so a break that changes nothing cannot go round for ever.
                    if (++rescueActs > 4 * step.count() + 6) return shortStep(step, "it made no headway", tick);
                    var slice = slice(player);
                    var next = switch (step.verb()) {
                        case WALK -> {
                            var move = slice.next(0, 0, 0, step.way());
                            yield move.moved() ? new dev.kindred.core.rescue.RescueSlice.Next(dev.kindred.core.rescue.RescueSlice.Next.Act.MOVE,
                                    move.dx(), move.dy(), move.dz(), "") : new dev.kindred.core.rescue.RescueSlice.Next(
                                    dev.kindred.core.rescue.RescueSlice.Next.Act.STOP, 0, 0, 0, move.stop());
                        }
                        case TUNNEL -> slice.tunnel(step.way());
                        case STAIRS -> slice.stairs(step.rise(), step.way());
                        default -> slice.bridge(step.way());
                    };
                    BlockPos cell = feet.add(next.dx(), next.dy(), next.dz());
                    switch (next.act()) {
                        case STOP -> {
                            return shortStep(step, next.stop(), tick);
                        }
                        // Its drops wait on the ground, as the goal's own staircases leave theirs: chased, they carried it on
                        // past the passage's end.
                        case BREAK -> task = Optional.of(clearAt(cell, label + ": break " + cell.toShortString()));
                        case PLACE -> {
                            int slot = heldBlock(player);
                            if (slot < 0) return shortStep(step, "no block in its hotbar to bridge with", tick);
                            // Against the side of the ground it stands on, as a player bridges: there is nothing under the cell.
                            task = Optional.of(new Task("native_place", coords(cell, Map.of("slot", String.valueOf(slot),
                                    "side", step.way().name().toLowerCase(java.util.Locale.ROOT))), label + ": place " + cell.toShortString()));
                        }
                        default -> {
                            // After a refused move, a second to settle first: a body still landing was refused as moving.
                            if (rescueSettle) {
                                rescueSettle = false;
                                task = Optional.of(new Task("native_wait", Map.of("seconds", "1"), label + ": settle"));
                                break;
                            }
                            rescueMoveFrom = feet;
                            // On the level a plain walk, which keeps to the floor; up or down a block a traverse.
                            String skill = next.dy() == 0 ? "native_walk" : "native_traverse";
                            task = Optional.of(new Task(skill, Map.of("direction", step.way().name().toLowerCase(java.util.Locale.ROOT),
                                    "blocks", "1"), label + ": a block " + step.way().name().toLowerCase(java.util.Locale.ROOT)));
                        }
                    }
                }
                case DIG -> {
                    task = Optional.empty();
                    var world = player.getServerWorld();
                    for (int k = 1; k <= step.count() && task.isEmpty(); k++) {
                        List<BlockPos> cells = switch (step.way()) {
                            case UP -> List.of(feet.up(1 + k));
                            case DOWN -> List.of(feet.down(k));
                            default -> List.of(feet.offset(direction(step.way()), k), feet.offset(direction(step.way()), k).up());
                        };
                        for (BlockPos cell : cells) {
                            if (task.isEmpty() && !world.getBlockState(cell).isAir() && world.getFluidState(cell).isEmpty()) {
                                task = Optional.of(breakAt(cell, label + ": " + cell.toShortString()));
                            }
                        }
                    }
                }
                case PILLAR, PLACE -> {
                    if (rescueDone >= step.count()) {
                        task = Optional.empty();
                        break;
                    }
                    int slot = heldBlock(player);
                    if (slot < 0) {
                        stepOutcome(step, "no block in its hotbar");
                        endRescue("failed: no block in its hotbar for '" + step.text() + "'", tick);
                        return Optional.empty();
                    }
                    task = Optional.of(step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.PILLAR
                            ? new Task("native_pillar", coords(feet, Map.of("slot", String.valueOf(slot))), label)
                            : new Task("native_place", coords(feet.offset(direction(step.way())), Map.of("slot", String.valueOf(slot))), label));
                }
                case TORCH -> {
                    if (rescueDone > 0) {
                        task = Optional.empty();
                        break;
                    }
                    int slot = -1;
                    for (int s = 0; s < 9 && slot < 0; s++) if (player.getInventory().getStack(s).isOf(net.minecraft.item.Items.TORCH)) slot = s;
                    if (slot < 0) return shortStep(step, "no torch in its hotbar", tick);
                    // Beside its feet on open floor, as its own torches go: placed in the cell it stands in, it was out of reach.
                    var world = player.getServerWorld();
                    BlockPos spot = null;
                    for (Direction side : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                        BlockPos at = feet.offset(side);
                        if (spot == null && world.getBlockState(at).isAir() && world.getFluidState(at).isEmpty()
                                && world.getBlockState(at.down()).isSideSolidFullSquare(world, at.down(), Direction.UP)) spot = at;
                    }
                    if (spot == null) return shortStep(step, "no open floor beside its feet for a torch", tick);
                    task = Optional.of(new Task("native_place", coords(spot, Map.of("side", "up", "slot", String.valueOf(slot))), label + " at " + spot.toShortString()));
                }
                case LOOK -> {
                    if (rescueDone > 0) {
                        task = Optional.empty();
                        break;
                    }
                    BlockPos toward = step.way() == dev.kindred.core.rescue.RescuePlan.Way.UP ? feet.up(5)
                            : step.way() == dev.kindred.core.rescue.RescuePlan.Way.DOWN ? feet.down(3) : feet.offset(direction(step.way()), 4).up();
                    task = Optional.of(new Task("native_wait", coords(toward, Map.of("seconds", "1")), label));
                }
                case WAIT -> task = rescueDone > 0 ? Optional.empty()
                        : Optional.of(new Task("native_wait", Map.of("seconds", String.valueOf(step.count())), label));
                case EAT -> {
                    if (rescueDone > 0) {
                        task = Optional.empty();
                        break;
                    }
                    int slot = -1;
                    for (int s = 0; s < 9 && slot < 0; s++) {
                        if (player.getInventory().getStack(s).contains(net.minecraft.component.DataComponentTypes.FOOD)) slot = s;
                    }
                    if (slot < 0) {
                        stepOutcome(step, "no food in its hotbar");
                        endRescue("failed: no food in its hotbar for 'eat'", tick);
                        return Optional.empty();
                    }
                    task = Optional.of(new Task("native_eat", Map.of("slot", String.valueOf(slot)), label));
                }
                case RETREAT -> task = rescueDone > 0 ? Optional.empty()
                        : Optional.of(new Task("native_retreat", Map.of("direction", step.way().name().toLowerCase(java.util.Locale.ROOT),
                        "blocks", String.valueOf(step.count())), label));
                default -> task = Optional.empty();
            }
            if (task.isPresent()) {
                rescueTask = task.get();
                rescueTaskSince = tick;
                return task;
            }
            stepOutcome(step, "done");
            if (step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.LOOK) lookWay = step.way();
            rescueStep++;
            rescueDone = 0;
            rescueActs = 0;
            rescueStepFrom = feet;
        }
        // Every step done: out, if it stands somewhere new; else the plan did not get it out.
        endRescue(rescueFrom != null && rescueFrom.getSquaredDistance(feet) >= 2 * 2 ? "unstuck" : "failed: it stands where it was", tick);
        return Optional.empty();
    }

    /** A step that stopped short of its count (F-29c): what it did and what stopped it, and the plan ends there. */
    private Optional<Task> shortStep(dev.kindred.core.rescue.RescuePlan.Step step, String stop, long tick) {
        String did = switch (step.verb()) {
            case WALK, TUNNEL, STAIRS, BRIDGE -> "went " + rescueDone + ", then " + stop;
            default -> stop;
        };
        stepOutcome(step, did);
        endRescue("failed: '" + step.text() + "' " + did, tick);
        return Optional.empty();
    }

    /** What a step came to, for the next round's report (F-29c): {@code walk north 4: went 2, then a two-high wall of stone}. */
    private void stepOutcome(dev.kindred.core.rescue.RescuePlan.Step step, String what) {
        if (step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.WALK || step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.TUNNEL
                || step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.STAIRS || step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.BRIDGE) {
            if (what.equals("done")) what = "went " + rescueDone;
        }
        roundOutcomes.add(step.text() + ": " + what);
        // What ran, as far as it went, for a recipe (F-29d).
        boolean executor = switch (step.verb()) { case WALK, TUNNEL, STAIRS, BRIDGE -> true; default -> false; };
        if (executor && rescueDone > 0) ranSteps.add(new dev.kindred.core.rescue.RescuePlan.Step(step.verb(), step.way(), rescueDone, step.rise()).text());
        else if (!executor && what.equals("done") && step.verb() != dev.kindred.core.rescue.RescuePlan.Verb.LOOK) ranSteps.add(step.text());
    }

    private void rescueTaskFinished(boolean completed, String why, long tick) {
        Task finished = rescueTask;
        rescueTask = null;
        var step = rescuePlan.steps().get(rescueStep);
        boolean executor = switch (step.verb()) { case WALK, TUNNEL, STAIRS, BRIDGE -> true; default -> false; };
        // An executor's action refused once is worked out again from the slice as it now is: given out while a task of the
        // goal's was still ending, a break found its cell already broken and a move found the body still moving. A second
        // refusal in a row ends the plan as any step's does.
        if (!completed && executor && rescueRefusals++ == 0) {
            rescueSettle = finished != null && ("native_traverse".equals(finished.skill()) || "native_walk".equals(finished.skill()));
            return;
        }
        if (completed) rescueRefusals = 0;
        if (!completed) {
            stepOutcome(step, (step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.WALK || step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.TUNNEL
                    || step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.STAIRS || step.verb() == dev.kindred.core.rescue.RescuePlan.Verb.BRIDGE
                    ? "went " + rescueDone + ", then " : "") + "a move did not go" + (why == null || why.isBlank() ? "" : " (" + why + ")"));
            endRescue("failed: '" + step.text() + "' did not go" + (why == null || why.isBlank() ? "" : " (" + why + ")"), tick);
            return;
        }
        // An executor's break or placement is part of its block: only its move counts one, and only if the body moved.
        if (finished != null && ("native_traverse".equals(finished.skill()) || "native_walk".equals(finished.skill()))) {
            if (rescueMoveFrom != null && rescueBody != null && rescueBody.entity().getBlockPos().equals(rescueMoveFrom)) {
                stepOutcome(step, "went " + rescueDone + ", then the move did not take it there");
                endRescue("failed: '" + step.text() + "' went " + rescueDone + ", then the move did not take it there", tick);
                return;
            }
            rescueDone++;
            return;
        }
        // An executor's break, placement or settling wait is part of its block: only a move counts one.
        if (executor) return;
        rescueDone++;
    }

    /** The last plan's steps that ran kept as a recipe for the spell's scene, if it got the player out (F-29d). */
    private void learn() {
        if (!learnWhenDone) return;
        learnWhenDone = false;
        if (recipes == null || spellSignature == null || ranSteps.isEmpty()
                || dev.kindred.core.rescue.RescuePlan.parse(List.copyOf(ranSteps), "").plan().isEmpty()) return;
        var learned = recipes.learned(spellSignature, List.copyOf(ranSteps), "server");
        note("rescue recipe kept: " + String.join(", ", ranSteps) + " (weight " + learned.weight() + ")");
        KindredMod.LOGGER.info("{} rescue recipe kept: {} for {} (weight {})", rescueName, String.join(", ", ranSteps), spellSignature.key(), learned.weight());
    }

    private void endRescue(String outcome, long tick) {
        String line = "rescue: " + rescuePlan.text() + " -> " + outcome;
        if (rescues.size() >= 50) rescues.removeFirst();
        rescues.addLast(line);
        event(line);
        KindredMod.LOGGER.info("{} {}", rescueName, line);
        boolean probe = rescuePlan.probeOnly();
        for (int i = roundOutcomes.size(); i < rescuePlan.steps().size(); i++) roundOutcomes.add(rescuePlan.steps().get(i).text() + ": not reached");
        rescuePlan = null;
        rescueTask = null;
        learn();
        // Out: the watchdog's run of spells ends with it (F-29).
        if (outcome.equals("unstuck")) {
            stuckClock = 0;
            stuckLevel = 0;
            relocate = null;
            relocateEarly = false;
        }
        String summary = "round " + spellRound + ": " + String.join("; ", roundOutcomes);
        // A plan carried out to its end is given twenty seconds for the goal to make progress; one that stopped, or a
        // look, is followed by the next round at once (F-29c).
        if (outcome.equals("unstuck") || outcome.startsWith("failed: it stands where it was")) {
            spellLog.add(summary);
            watchUntil = tick + RESCUE_WATCH_TICKS;
            if (probe) {
                watchUntil = 0;
                roundEnded(null, false);
            }
        } else roundEnded(summary, false);
    }

    /**
     * A round over without the player out (F-29c): the next is wanted at once, up to {@link #RESCUE_ROUNDS}; after the
     * last the spell has failed and the local rules go on as before. {@code summary} is added to the spell's log.
     */
    private void roundEnded(String summary, boolean refused) {
        // The recipe tried first did not get it out: a failure counted, and the model's first round asked (F-29d).
        if (recipeRunning) {
            recipeRunning = false;
            if (recipes != null && recipeTried != null) recipes.failed(recipeTried);
            if (summary != null) summary = summary.replaceFirst("^round 0", "a recipe tried first");
        }
        if (summary != null) spellLog.add(summary);
        if (rescueSpell == 0 || spellOut) return;
        if (spellRound < RESCUE_ROUNDS) rescueRoundWanted = spellRound + 1;
        else spellEnded(false);
    }

    /** The rescue spell over, out or not: its line, for the log and the evaluation (F-29c). */
    private void spellEnded(boolean out) {
        if (spellRound == 0 && !recipeRunning) return;
        if (recipeRunning && spellRound == 0) {
            // Out by its recipe, with no model asked: it gains weight (F-29d).
            recipeRunning = false;
            if (out && recipes != null && recipeTried != null) recipes.worked(recipeTried);
            note("rescue spell " + rescueSpell + ": " + (out ? "out" : "not out") + " by its recipe");
            KindredMod.LOGGER.info("{} rescue spell {}: {} by its recipe", rescueName, rescueSpell, out ? "out" : "not out");
            spellOut = true;
            rescueRoundWanted = 0;
            watchUntil = 0;
            return;
        }
        note("rescue spell " + rescueSpell + ": " + (out ? "out" : "not out") + " after " + spellRound + (spellRound == 1 ? " round" : " rounds"));
        KindredMod.LOGGER.info("{} rescue spell {}: {} after {} rounds", rescueName, rescueSpell, out ? "out" : "not out", spellRound);
        // Out by the model's plan: what ran of it is kept as a recipe for this kind of scene (F-29d), once the plan has
        // ended, so a spell out part-way through its walk keeps the whole of what ran.
        if (out) {
            learnWhenDone = true;
            if (rescuePlan == null) learn();
        }
        spellOut = true;
        rescueRoundWanted = 0;
        watchUntil = 0;
    }

    /**
     * Nothing about it to fear just now: out of water and lava, not burning, its breath full, its health and food above
     * half, and no hostile mob within 16 blocks.
     */
    private static boolean calm(ServerPlayerEntity player) {
        if (player.isTouchingWater() || player.isInLava() || player.isOnFire() || player.getAir() < player.getMaxAir()
                || player.getHealth() < player.getMaxHealth() / 2 || player.getHungerManager().getFoodLevel() < 10) return false;
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 8, 16), MobEntity::isAlive, player, "calm").isEmpty();
    }

    /** A hotbar slot holding a block it can place, a full block first; -1 for none. */
    private static int heldBlock(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        int any = -1;
        for (int slot = 0; slot < 9; slot++) {
            var stack = inventory.getStack(slot);
            if (!(stack.getItem() instanceof net.minecraft.item.BlockItem blockItem)) continue;
            var state = blockItem.getBlock().getDefaultState();
            if (state.isFullCube(player.getServerWorld(), BlockPos.ORIGIN) && !state.hasBlockEntity()) return slot;
            if (any < 0 && !state.hasBlockEntity()) any = slot;
        }
        return any;
    }

    private static Direction direction(dev.kindred.core.rescue.RescuePlan.Way way) {
        return switch (way) {
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case EAST -> Direction.EAST;
            case WEST -> Direction.WEST;
            case UP -> Direction.UP;
            case DOWN -> Direction.DOWN;
        };
    }

    private void relocateTo(BlockPos target) {
        relocateSite = null;
        relocate = target.toImmutable();
        relocateEarly = false;
        relocateUntil = lastTick + stuckTicks;
        relocateBest = Double.MAX_VALUE;
        relocateDig = false;
        relocateLevel = false;
        relocateFloor = Integer.MIN_VALUE;
        relocateWalk = null;
    }

    /** A frame standing at {@code site} taken as its own portal's, as if it had built it there (fixtures only). */
    void portalSiteForTest(PortalSite site) {
        portalSite = site;
        portalAdopted = false;
        held(site);
    }

    /** The frame site it is building at, or null (fixtures only). */
    PortalSite portalSiteForTest() {
        return portalSite;
    }

    /** A move elsewhere toward {@code target}, begun now as the watchdog begins one (fixtures only). */
    void relocateForTest(BlockPos target) {
        stuckSpells++;
        stuckLevel++;
        stuckClock = 0;
        digger.forgetTunnelled();
        relocateTo(target);
    }

    /**
     * F-25c6j6: the leg's move elsewhere for a weapon's makings, {@code n} of {@link WeaponHold#MOVES}: a move along where it
     * is (never home nor up), taken and bounded as the leg's own move after a spell (F-25c6k3), on its own heading.
     */
    void moveForWeapon(ServerPlayerEntity player, int n) {
        lastFeet = player.getBlockPos().toImmutable();
        relocateFor(stuckLevel + n, false);
        if (relocate == null) return;
        legRelocate = true;
        legRelocateWorld = player.getServerWorld().getRegistryKey();
        legRelocateSince = lastTick;
    }

    /**
     * The end of a move elsewhere, however it ends: the plan has a whole spell of its own before the next. Counted on
     * from the spell, the clock had always run out with it, and the next began at once: in the live pairs on `64c298d`
     * and `c432fba` Echo's and Sol's spells came back to back for 29 and 8 minutes, their plans' own steps never run
     * (F-25c4an).
     */
    private void endRelocating() {
        relocate = null;
        relocateWalk = null;
        // A move begun early for a rescue was never a spell: its end leaves the watchdog's clock running (F-29b).
        if (!relocateEarly) stuckClock = 0;
        relocateEarly = false;
    }

    /**
     * Walk toward the new place while that gets closer; once walking stalls, dig toward it: up to its level if it is
     * well above, then along the two ways that close on it, never stepping down below the new place nor below a level
     * it has climbed to. Turned any way, the tunnel went back the way it came and stepped down where the climb had
     * stepped up, and the climb stepped up again: in the live pair on `c432fba` Sol, its pickaxe worn out in a pocket at
     * Y=60, went between three cells for eight minutes, and in the one on `91c1290` Kindred did the same (F-25c4an).
     */
    private Optional<Task> relocateStep(NativePlayerBody body) {
        if (relocate == null) return Optional.empty();
        double distance = Math.sqrt(lastFeet.getSquaredDistance(relocate));
        if (lastTick > relocateUntil || distance < 4) {
            if (distance >= 4) giveUpStranded(body, "its move back to it ran out of time");
            endRelocating();
            return Optional.empty();
        }
        // Its walk given out and not yet ended is given out again, not judged: a look taken before it ran (another step
        // still had the turn) found it no closer, and the move dug instead, or ended, before it had walked a step (F-25c4ar).
        if (relocateWalk != null && lastTick - relocateWalkSince < 1200) return Optional.of(relocateWalk);
        relocateWalk = null;
        if (!relocateDig && !blocked(relocate) && distance < relocateBest - 1) {
            relocateBest = distance;
            // Farther than one route reaches, as home is from far off on every third spell: a leg at a time, as the plan's
            // walk home goes (F-25c4ae). Aimed at the place itself, the walk was refused as made and the spell lost: in the
            // live pair on `00e98f5` Echo's, toward home 200 blocks off, beside the water it could not tunnel by (F-25c4ar).
            BlockPos toward = distance > LAVA_LEG ? legToward(lastFeet, relocate, LAVA_LEG) : relocate;
            relocateWalk = go(toward, 3, true, "try elsewhere, toward " + relocate.toShortString());
            relocateWalkSince = lastTick;
            return Optional.of(relocateWalk);
        }
        relocateDig = true;
        // Back to a frame site well below it: its staircase down and along to the stand, the frame's cells kept, Digger.toward's
        // refusals of liquid and drops as they are. With no cell to dig, the way back is shut (F-25c4bx4). Ahead of the move's
        // own column rule (F-25c4do2), which keeps no frame cells: over its stand, the staircase goes on down to it.
        PortalSite back = relocateSite;
        if (back != null && back == portalSite && relocate.getY() < lastFeet.getY() - 2) {
            Optional<Task> down = digger.toward(new Dig(body, frameCells(back)), cell(back.stand().down()),
                    "Cast: dig back down toward the frame at " + back.origin().toShortString());
            if (down.isPresent()) return down;
            giveUpStranded(body, "no way dug down to it");
            endRelocating();
            return Optional.empty();
        }
        int dx = relocate.getX() - lastFeet.getX(), dz = relocate.getZ() - lastFeet.getZ();
        if (inOrBesideColumn(dx, dz)) return relocateInColumn(body, dx, dz);
        boolean alongX = Math.abs(dx) >= Math.abs(dz);
        Direction major = alongX ? (dx >= 0 ? Direction.EAST : Direction.WEST) : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
        Direction minor = alongX ? (dz >= 0 ? Direction.SOUTH : Direction.NORTH) : (dx >= 0 ? Direction.EAST : Direction.WEST);
        digDirection(major);
        // Up first, until it is within two of the new place's level; from there on along, whatever the steps of the way
        // do to its level: a step down off the climb was a climb again (P19's corridor beside water).
        if (!relocateLevel && relocate.getY() > lastFeet.getY() + 2) {
            Optional<Task> up = climb(body, "dig toward elsewhere");
            if (up.isPresent()) return climbed(up);
        }
        relocateLevel = true;
        int floor = Math.max(relocate.getY(), relocateFloor);
        for (Direction way : (alongX ? dz : dx) == 0 ? List.of(major) : List.of(major, minor)) {
            Optional<Task> along = tunnelStraight(body, way, floor, "dig toward elsewhere");
            if (along.isPresent()) return along;
        }
        // Neither tunnel goes, a drop or water each way: a way made toward it, bridged, stepped or dug, to somewhere at least
        // eight blocks nearer, as a player stranded on a ledge over a cavern makes one. Without it, on a shelf at the top of
        // a cavern deeper than the scene, its walk elsewhere was refused for no way (three positions searched), its tunnels
        // turned at every drop, and its climb away stepped it up onto the same shelf and back, spell after spell, ten in a
        // row (e40a20's 8675309, F-35k).
        // A way is planned from the ground: off it a moment (its own pillar's jump), the move waits to land, not ends.
        var self = body.entity();
        if (!self.isOnGround() && !self.isTouchingWater()) return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "make a way elsewhere: land first"));
        double nearer = Math.max(3, distance - 8);
        BlockPos elsewhere = relocate;
        // Not with a mob at hand, nor an archer that sees it: a bridge out over a cavern is no place to be shot at (a skeleton
        // knocked it off one at night). A cavern always has a mob somewhere in it, so only these hold the way: waiting for
        // every mob within 16 to go, it waited out the spell.
        boolean threatened = !Threats.in(self.getServerWorld(), self.getBoundingBox().expand(16, 8, 16),
                mob -> mob.isAlive() && (mob.squaredDistanceTo(self) <= 6 * 6
                        || mob instanceof net.minecraft.entity.mob.AbstractSkeletonEntity && mob.canSee(self)), self, "relocate").isEmpty();
        // The move is kept meanwhile: the plan's own steps (a fight, cover) have the turn until then.
        if (threatened) return Optional.empty();
        Optional<Task> made = buildRoute(body, elsewhere, cell -> cell.getSquaredDistance(elsewhere) <= nearer * nearer, true, "make a way elsewhere");
        if (made.isPresent()) return made;
        // Water or lava on either way (a flooded cave), or a block it cannot break: up and out instead (live run 54 tried
        // 18 times), but not over to a wall, which takes it back along the way for the tunnel to bring it here again.
        digDirection(major);
        Optional<Task> up = climb(body, "climb away from here");
        if (up.isPresent() && !up.get().label().endsWith(": to the wall")) return climbed(up);
        giveUpStranded(body, "no way made to it");
        endRelocating(); // Nothing works that way; the next stuck spell tries another.
        return Optional.empty();
    }

    /** A move back toward its frame site's stand, every stand refused from where it is: the marker once a site (F-25c4bx4). */
    private void goBackTo(PortalSite site) {
        relocateTo(site.stand());
        relocateSite = site;
        if (strandedSaid.add(siteKey(site))) {
            KindredMod.LOGGER.info("F-25c4bx4-marker: {} at {}, {} from its frame site at {}, every stand refused: walks back by legs",
                    rescueBody == null ? rescueName : rescueBody.entity().getName().getString(), lastFeet.toShortString(),
                    (int) Math.sqrt(lastFeet.getSquaredDistance(site.stand())), site.stand().toShortString());
        }
        event("every stand of its frame at " + site.origin().toShortString() + " refused from here; going back toward its stand at "
                + site.stand().toShortString());
    }

    /** How long a stranded cast's mark lasts for the watchdog's move to take it up (F-25c4bx4). */
    private static final long STRANDED_FRESH = 200;

    /**
     * A move back to its frame site that ended short of it (F-25c4bx4): the site is given up, as one it cannot clear, and the
     * next cast chooses another. What it leaves there is its own, and logged: the obsidian it cast stays where it stands, and
     * its buckets go on with it.
     */
    private void giveUpStranded(NativePlayerBody body, String why) {
        PortalSite site = relocateSite;
        relocateSite = null;
        if (site == null || site != portalSite) return;
        var player = body.entity();
        var world = player.getServerWorld();
        int cast = 0;
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 4; up++) if (world.getBlockState(site.at(across, up)).isOf(Blocks.OBSIDIAN)) cast++;
        var inventory = player.getInventory();
        KindredMod.LOGGER.info("F-25c4bx4: {} gives up the frame site at {} from {}: {}; it leaves {} obsidian cast there and holds {} lava and {} water buckets",
                player.getName().getString(), site.origin().toShortString(), player.getBlockPos().toShortString(), why, cast,
                ItemMoves.count(inventory, Items.LAVA_BUCKET), ItemMoves.count(inventory, Items.WATER_BUCKET));
        event("gives up the frame site at " + site.origin().toShortString() + ": " + why + "; " + cast + " obsidian left cast there");
        abandonedSites.add(siteKey(site));
        portalSite = null;
        strandedSite = null;
        strandedGivenUp = true;
    }

    /**
     * Cover it put up from a mob, still standing with a hostile mob within a few blocks of it, is held from every dig, as a
     * cell set aside is ({@link #blocked}). In ReplayGameTests' echo-73670 on #83's CI the player, at four health with no
     * food and its way off refused, took cover from a zombie; with the zombie out of sight the goal's next step was the
     * hungry climb, which dug that same block out at once, three times over, until the zombie killed it (F-25c4cy). Let go
     * once no such mob is near, the block is gone, or two minutes have passed.
     */
    private void holdCover(ServerWorld world) {
        coverHeld.clear();
        ownCover.entrySet().removeIf(e -> lastTick - e.getValue() > COVER_KEPT || world.getBlockState(BlockPos.fromLong(e.getKey())).isAir());
        sealNear.keySet().retainAll(ownCover.keySet());
        for (long key : ownCover.keySet()) {
            BlockPos cell = BlockPos.fromLong(key);
            boolean near = !Threats.in(world, new Box(cell).expand(COVER_MOB_NEAR), MobEntity::isAlive).isEmpty();
            if (near && sealNear.containsKey(key)) sealNear.put(key, lastTick);
            // A sealed passage is held a short while after the last mob went, as a player waits a moment before opening up
            // rather than dig out the instant a zombie steps back (F-25c4dc).
            if (near || sealNear.containsKey(key) && lastTick - sealNear.get(key) < SEAL_RELEASE) coverHeld.add(key);
        }
    }

    /**
     * Underground in the dark with two or more mobs after it and none in reach yet, the player seals the passage it stands
     * in on their side, feet and head both when it holds two blocks (feet only with one: a zombie cannot walk a gap one
     * high), and waits behind it while they are about. A zombie needs two cells of height, so in a tunnel one wide two
     * blocks stop it; fought one at a time as they came, three zombies killed the player in a dead end at 17.5 health in
     * the kept replay kindred-43985-707 (F-25c4dc). The seal is cover ({@link #holdCover}): held from every dig while a
     * hostile mob is within six of it and for {@link #SEAL_RELEASE} after, two minutes at most, and then the goal goes on.
     * In the open, with mobs on more than one side, or with one alone after it, nothing changes: it fights as before.
     */
    private Optional<Task> sealPassage(NativePlayerBody body, MobEntity close) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (close != null) return Optional.empty(); // One already in reach is past any seal: it is fought.
        BlockPos feet = player.getBlockPos();
        var hunters = Threats.in(world, player.getBoundingBox().expand(12, 6, 12),
                mob -> mob.isAlive() && mob.getTarget() == player && !(mob instanceof CreeperEntity) && !Threats.airborne(mob), player, "seal");
        int blocks = 0;
        var inventory = player.getInventory();
        for (int s = 0; s < 36; s++) if (SEALING.contains(inventory.getStack(s).getItem())) blocks += inventory.getStack(s).getCount();
        String name = hunters.isEmpty() ? "mob" : Registries.ENTITY_TYPE.getId(hunters.getFirst().getType()).getPath();
        // Behind a seal still held: its head put in if a block is left for it, and then a wait there.
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos foot = feet.offset(side), head = foot.up();
            if (sealNear.containsKey(foot.asLong()) && coverHeld.contains(foot.asLong()) || sealNear.containsKey(head.asLong()) && coverHeld.contains(head.asLong())) {
                for (BlockPos cell : List.of(foot, head)) {
                    if (blocks < 1 || !opening(world, cell) || occupied(world, cell)) continue;
                    Optional<Task> place = placeBlock(body, cell, "Take cover from " + name + SEAL_LABEL);
                    if (place.isPresent()) return place;
                }
                return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Take cover from " + name + ": wait behind the seal"));
            }
        }
        if (hunters.size() < 2 || !underground(player) || world.getLightLevel(feet.up()) >= 8) return Optional.empty();
        MobEntity nearest = hunters.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElseThrow();
        Vec3d to = nearest.getPos().subtract(player.getPos());
        Direction side = Direction.getFacing(to.x, 0, to.z);
        // All of them on that side, along the passage.
        Vec3d along = Vec3d.of(side.getVector());
        for (MobEntity mob : hunters) if (mob.getPos().subtract(player.getPos()).dotProduct(along) <= 0.5) return Optional.empty();
        // A passage one wide there: solid either side of the player's own cells, and of the cells to seal.
        BlockPos foot = feet.offset(side), head = foot.up();
        for (BlockPos cell : List.of(feet, feet.up(), foot, head)) {
            if (passable(world, cell.offset(side.rotateYClockwise())) || passable(world, cell.offset(side.rotateYCounterclockwise()))) return Optional.empty();
        }
        String label = "Take cover from " + Registries.ENTITY_TYPE.getId(nearest.getType()).getPath() + SEAL_LABEL;
        // The feet first, which stops the walk in; the head with a second block, which stops a baby zombie and an arrow.
        for (BlockPos cell : blocks >= 2 ? List.of(foot, head) : List.of(foot)) {
            if (!opening(world, cell) || occupied(world, cell)) continue;
            Optional<Task> place = placeBlock(body, cell, label);
            if (place.isPresent()) return place;
        }
        return Optional.empty();
    }

    /** A climb on a move elsewhere: its step up is a level the move never steps back down from. */
    /** In the new place's own column, or a cell from it either way (F-25c4do2). */
    static boolean inOrBesideColumn(int dx, int dz) {
        return Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
    }

    /**
     * In or beside its new place's column, the move goes straight up or down to it, a staircase across the column, and
     * never along: the dig along took EAST for dx = dz = 0, advanced to x+1, then WEST, and back, until it was within four
     * or out of time. In E-40's iteration 31 "dig toward elsewhere: advance" was 573 completions that each came at once,
     * the largest busy-work family (404 Sol, 5 below; 606 Kindred, 6 below; 8675309 Sol, 32 above, its climb refused once
     * and the move digging along after). Up or down is {@code Digger.vertical}, the lava cast's own way in its lava's
     * column. Its staircase refused, the move ends at once.
     */
    private Optional<Task> relocateInColumn(NativePlayerBody body, int dx, int dz) {
        relocateLevel = false; // A climb refused before: here, the way is up again.
        if (dx != 0 || dz != 0) digDirection(Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH));
        String way = relocate.getY() > lastFeet.getY() ? "up" : "down";
        if (!relocate.equals(relocateColumnLogged)) {
            relocateColumnLogged = relocate;
            KindredMod.LOGGER.info("F-25c4do2: the move elsewhere from {} toward {} goes {} in its column, not along", lastFeet.toShortString(),
                    relocate.toShortString(), way);
        }
        Optional<Task> step = digger.vertical(dig(body), relocate.getY(), "dig toward elsewhere");
        if (step.isEmpty()) {
            KindredMod.LOGGER.info("F-25c4do2: the move elsewhere from {} toward {}: no way {} in its column ({}); it ends", lastFeet.toShortString(),
                    relocate.toShortString(), way, digger.lastEmpty());
            endRelocating();
            return Optional.empty();
        }
        return step.get().label().endsWith(": step up") ? climbed(step) : step;
    }

    /** The new place whose column hand-off was last logged (F-25c4do2), so the marker is once a move. */
    private BlockPos relocateColumnLogged;

    /**
     * A climb up toward feet at {@code feetY}, heading {@code heading}, by the digger's own staircase up ({@code
     * Digger.vertical}, its checks: no liquid, no falling column, refusals turning): F-25c6r's way up to its own portal
     * above it in rock. Empty when the staircase is refused every way.
     */
    Optional<Task> climbUpToward(NativePlayerBody body, int feetY, Direction heading, String label) {
        if (heading != null) digDirection(heading);
        return digger.vertical(dig(body), feetY, label);
    }

    /** How many blocks it holds that a way of its own may be made of, as {@link #buildRoute} counts them (F-25c6n10). */
    int wayBlocks(ServerPlayerEntity player) {
        int blocks = 0;
        for (int s = 0; s < 36; s++) if (SEALING.contains(player.getInventory().getStack(s).getItem())) blocks += player.getInventory().getStack(s).getCount();
        return blocks;
    }

    private Optional<Task> climbed(Optional<Task> up) {
        if (up.get().label().endsWith(": step up")) relocateFloor = Math.max(relocateFloor, lastFeet.getY() + 1);
        return up;
    }

    private Optional<Task> plan(NativePlayerBody body, EditPolicy.ServerPolicy policy, long tick) {
        lastTick = tick;
        lastFeet = body.entity().getBlockPos().toImmutable();
        noteWorkableGround(body.entity(), lastFeet);
        notchClimbed(body.entity());
        pacedWhere();
        atlasWorld = body.entity().getServerWorld();
        holdCover(body.entity().getServerWorld());
        // A pickaxe broken below ground with none left (E-46's trouble), seen as a player sees a tool break: vanilla
        // counts each broken item in the player's statistics.
        int broken = brokenPickaxes(body.entity());
        if (brokenSeen >= 0 && broken > brokenSeen && underground(body.entity()) && !carriesPickaxe(body.entity())) {
            strandings++;
            lastStranding = body.entity().getServerWorld().getTime();
            event("stranded below ground: its last pickaxe broke");
        }
        brokenSeen = broken;
        if (trail.isEmpty() || !trail.peekLast().equals(lastFeet)) {
            if (trail.size() >= TRAIL_LENGTH) trail.removeFirst();
            trail.addLast(lastFeet);
            var here = body.entity().getServerWorld().getRegistryKey();
            trailHere = here == trailDimension ? Math.min(trailHere + 1, trail.size()) : 1;
            trailDimension = here;
        }
        noteWalkedDown(body.entity());
        noteWayIn(body.entity());
        waterItWasIn.note(body.entity().getServerWorld().getRegistryKey(), cell(lastFeet), afloat(body.entity(), lastFeet), body.entity().isOnGround());
        if (exploredFrom != null) {
            exploreStalls = exploredFrom.getSquaredDistance(lastFeet) < 4 * 4 ? exploreStalls + 1 : 0;
            exploredFrom = null;
        }
        this.policy = policy;
        ServerPlayerEntity player = body.entity();
        if (underground(player) && visitedCaves.size() < 50_000) {
            visitedCaves.add(BlockPos.asLong(lastFeet.getX() >> 2, lastFeet.getY() >> 2, lastFeet.getZ() >> 2));
        }
        PortalRunSnapshot snapshot = snapshot(body);
        lastSnapshot = snapshot;
        WorldFacts facts = facts(player);
        castRoute = PortalRunPlanner.frameMethod(snapshot, facts) == WorldFacts.Method.CAST_OBSIDIAN;
        stage = PortalRunPlanner.stage(snapshot, facts, team);
        if (loggedStage != stage) {
            if (loggedStage != null) event("stage " + stageLabel(loggedStage) + " -> " + stageLabel(stage));
            loggedStage = stage;
        }
        noteHappenings(player);
        foodFloorHeld(player, snapshot.edibleFood());
        foodHeldSaid(player, snapshot.edibleFood());
        var steps = new java.util.ArrayList<>(PortalRunPlanner.plan(snapshot, facts, preferences(), team));
        boundReserve(player, snapshot, facts, steps);
        // On the way to the End the portal's plan has nothing left to say, in the Nether least of all: none of the
        // upkeep below that follows its steps (workstations carried along, waiting for daylight to cut logs) applies.
        boolean legActive = endGoal() && stronghold.active(player);
        legLabel = legActive && stronghold.stage() != null ? "End: " + StrongholdLeg.label(stronghold.stage()) : null;
        if (legActive) {
            steps.clear();
            steps.add(new PortalRunPlanner.Step(PortalRunPlanner.Action.DONE, "", 0, PortalRunPlanner.Stage.DONE, "On toward the End portal"));
        }
        // Opportunistic upkeep the plan does not order: water while a source is close, a sword before going deep.
        // Not with a bucket that holds lava, nor while a generator is being built: its own water is not to be taken.
        // Close means close: a lake far overhead is a climb, not a detour (live run 53 tried one from 27 blocks below
        // for minutes).
        if (snapshot.emptyBuckets() > snapshot.lavaBuckets() && snapshot.waterBuckets() == 0 && obsidianSite == null && generatorPlan == null
                && knowledge.nearest(player.getServerWorld(), WorldKnowledge.Kind.WATER, player.getBlockPos(),
                        p -> !blocked(p) && !unreachable(p) && !generatorCell(p) && p.getSquaredDistance(player.getBlockPos()) < 24 * 24
                                && Math.abs(p.getY() - player.getBlockY()) <= 6).isPresent()) {
            steps.addFirst(new PortalRunPlanner.Step(PortalRunPlanner.Action.FILL_WATER, "", 1, stage, "Fill a bucket with water while it is close"));
        }
        // Coal in view is worth taking early, as players do: torches for the caves and fuel for the furnace.
        if (snapshot.coal() < 4 && stage.ordinal() <= PortalRunPlanner.Stage.DIAMOND.ordinal() && snapshot.pickaxeTier() >= 1
                && knowledge.nearest(player.getServerWorld(), WorldKnowledge.Kind.COAL_ORE, player.getBlockPos(),
                        p -> !blocked(p) && !unreachable(p) && p.getSquaredDistance(player.getBlockPos()) < 10 * 10).isPresent()) {
            steps.addFirst(new PortalRunPlanner.Step(PortalRunPlanner.Action.MINE_COAL, "", 1, stage, "Take the coal in view"));
        }
        if (home == null) home = player.getBlockPos().toImmutable();
        // Gravel or sand that fell into the head space suffocates within seconds: break it before anything else.
        Optional<Task> trapped = digOut(body);
        if (trapped.isPresent()) {
            progress = stageLabel(stage) + ": stuck in a wall - " + trapped.get().label();
            return trapped;
        }
        // Its ceiling opened under the water for the water over it: filled from, closed again and let drain before anything
        // else, the way up out of the water included, which only lets the water in for longer (F-35g).
        Optional<Task> opened = overhead(body);
        if (opened.isPresent()) {
            progress = stageLabel(stage) + ": " + opened.get().label();
            return opened;
        }
        if (reconcile != null) return Optional.empty();
        // In deep water nothing else matters until it can breathe and stand: but a log it wants that it can cut from where
        // it swims, with breath to spare, it cuts there, treading water (F-25c4as).
        Optional<Task> air = surface(body);
        if (air.isPresent()) {
            // A walk that took it into the water to a log it cuts from there went where it meant to: not a dip (F-22c13).
            Optional<Task> chop = chopFromTheWater(body);
            if (chop.isEmpty()) wetDip(body.entity().getServerWorld(), lastGiven, tick);
            if (chop.isPresent()) {
                progress = stageLabel(stage) + ": " + chop.get().label() + " from the water";
                return chop;
            }
            Optional<Task> pail = fillFromTheWater(body, steps);
            if (pail.isPresent()) {
                progress = stageLabel(stage) + ": " + pail.get().label() + " from the water";
                return pail;
            }
            Optional<Task> afloat = woodAfloat(body);
            if (afloat.isPresent()) {
                progress = stageLabel(stage) + ": " + afloat.get().label();
                return afloat;
            }
            progress = stageLabel(stage) + ": " + air.get().label();
            return air;
        }
        // Afloat in its boat: the crossing goes on, and nothing on land is done from it (a night shelter dug from a
        // boat, a fight chased off its seat). Out at sea a boat is beyond the reach of most of the night's mobs.
        if (body.boat().isPresent()) {
            if (legActive) {
                Optional<Task> crossing = stronghold.afloat(body);
                progress = stronghold.progress();
                return crossing;
            }
            progress = stageLabel(stage) + ": out of the boat";
            return Optional.of(new Task("native_boat", Map.of("mode", "land"), "Out of the boat and take it back"));
        }
        // Not while a mob attacks: the drop is refused until it has fought back, and asked for again and again it kept the
        // plan from the fight. On 404 in E-40's iteration 6 (`e40a6-cb4a545`) Echo's drop of surplus was refused 17 times
        // running while a zombie killed it, and Kindred died so too (F-25c4bk).
        Optional<Task> room = threats(player).isEmpty() && creeperAfter(player) == null ? makeRoom(player) : Optional.empty();
        // Nor with a hostile it sees within six, whatever it is after and however hurt (F-25c6y): threats() is empty below six
        // health and wants the mob after it, and on 20261030 in e40c11 Kindred ran twenty drops backing off at 3.2 health
        // beside the magma cube that killed it.
        if (room.isPresent() && distracted(player, "drop")) room = Optional.empty();
        if (room.isPresent()) {
            progress = stageLabel(stage) + ": inventory full - " + room.get().label();
            return room;
        }
        // Its sword or axe on the hotbar, where the goal's fights strike from and armed() looks for one: behind a hotbar of
        // odds and ends it was never fought with. On 707 in E-40's iteration 16 (`e40a16-922f4fd`) Kindred, its stone sword
        // in slot 15, backed off from three zombies as though it had none and struck them with its stone pickaxe, and they
        // killed it; four of the iteration's 23 deaths carried a sword off the hotbar (F-25c4cv).
        Optional<Task> weapon = weaponToHand(body);
        if (weapon.isPresent()) {
            progress = stageLabel(stage) + ": " + weapon.get().label();
            return weapon;
        }
        // A fight or a retreat, once chosen, is held for a few seconds, as a player commits to one: a zombie knocked a
        // step back by a hit is no reason to turn and wall off, nor a skeleton stepping out of view one to walk back
        // into its fire (live run 58's three deaths came as the goal switched between them every second). Only a
        // fall below six health ends a fight early; a retreat turns to fight only when there is nowhere to back off to.
        // A back-off that ended with a mob on foot still in reach gained nothing: a zombie walks as fast as a player. Then
        // it neither backs off again nor holes up for a while, but fights it, as below; in e40a22 five players switched
        // between backing off and holing up every second or two while a zombie kept pace and struck, and died with food
        // or a pickaxe in hand, the sword never drawn (A1).
        // Before the held choices are read (F-22c104): read after, the retreat it ends still held for this decision, and
        // the fight it falls through to was turned back into a back-off below, which held the retreat again. Caught so as it
        // backed off again, the player backed off with the zombie at its back until it was killed (CI on #385, #416, main).
        if (onFootInReach(player) != null && backOffEndedAt > Long.MIN_VALUE && lastTick - backOffEndedAt <= GAINLESS_CATCH) {
            backOffGainlessUntil = Math.max(backOffGainlessUntil, lastTick + GAINLESS_HOLD);
            retreatHeldUntil = Math.min(retreatHeldUntil, lastTick);
        }
        boolean fighting = lastTick < fightHeldUntil && player.getHealth() >= 6;
        boolean retreating = lastTick < retreatHeldUntil;
        // Only while a mob on foot after it is still close: a passage sealed behind it (F-25c4dc) and a hole-up once it is
        // gone are as before.
        boolean gainless = lastTick < backOffGainlessUntil && huntedOnFootWithin(player, 8);
        // Unarmed with nothing on it yet, its passage is still a way out, each step once a hold (F-25c4ee (a)).
        boolean unarmedHeld = gainless && !fighting && UnarmedHold.applies(true, armed(player), onFootInReach(player) != null);
        Optional<Task> hole = fighting || gainless && !unarmedHeld ? Optional.empty() : holeUp(body, snapshot);
        if (unarmedHeld) {
            unarmedEntered(player, "hole-up");
            hole = hole.filter(step -> unarmedWay(player, step, "hole-up"));
        }
        if (hole.isPresent()) {
            retreatHeldUntil = Math.max(retreatHeldUntil, lastTick + RETREAT_HOLD);
            progress = stageLabel(stage) + ": outmatched - " + hole.get().label();
            return hole;
        }
        // In a hurt spell with a blaze about: out of its fire, and kept out of it while it heals, before any back-off
        // (F-25c6i3). Not with a mob on foot in reach, which a block put up does not keep off (defend's own rule).
        // With only a blaze in reach, a cell out of its sight whose way keeps clear of it is walked to all the same (F-25c6i3f4):
        // the back-off took it out from behind its wall into the blaze's fire, in all three deaths of 200 runs after a first cover.
        Optional<Task> outOfFire = onFootInReach(player) == null ? coverFromBlaze(body, snapshot) : hideFromBlazeInReach(body, snapshot);
        if (outOfFire.isPresent()) {
            progress = stageLabel(stage) + ": " + outOfFire.get().label();
            return outOfFire;
        }
        Optional<Task> defense = defend(body);
        if (hoglinStopUntold) hoglinStopDefend = defense.map(Task::label).orElse("nothing");
        if (defense.isPresent() && retreating && defense.get().label().startsWith("Fight") && !creeperTask(defense.get())
                && finishable(player) == null) {
            Optional<Task> away = backOff(player);
            if (away.isPresent()) defense = away;
            if (hoglinStopUntold) hoglinStopRetreat = ", a retreat held " + (retreatHeldUntil - lastTick) + " ticks more"
                    + (away.isPresent() ? " turned it" : " kept it, no way off");
        }
        if (defense.isPresent()) {
            String label = defense.get().label();
            if (label.startsWith("Fight") || label.startsWith("Close in")) {
                fightHeldUntil = lastTick + FIGHT_HOLD;
                // F-25c6p5 (log only): a fight with a piglin, and whether the way it came gives a way back from it.
                if (label.equals("Fight piglin")) PiglinFightLog.started(player, () -> trailBackFromHunters(player));
                if (foe != null && !foe.equals(reportedFoe)) {
                    reportedFoe = foe;
                    event(label.toLowerCase(java.util.Locale.ROOT) + " at " + lastFeet.toShortString().replace(",", "") + ", health "
                            + Math.round(player.getHealth()) + "/20");
                }
            }
            else if (label.startsWith("Back off") || label.startsWith("Take cover") || label.startsWith("Run from")) {
                retreatHeldUntil = Math.max(retreatHeldUntil, lastTick + RETREAT_HOLD);
            }
            progress = stageLabel(stage) + ": fight back - " + label;
            return defense;
        }
        // Its bed taken along before it leaves the pocket it slept in (F-25c6k8): before the climb for food below, which left
        // it standing, and the player's every later death woke it there.
        Optional<Task> bedAlong = bedBeforeLeaving(body);
        if (bedAlong.isPresent()) {
            progress = stageLabel(stage) + ": " + bedAlong.get().label();
            return bedAlong;
        }
        // Hurt below ground with nothing to eat, so nothing to heal with: up to where the animals are, rather than on
        // with the work (live run 58 went back to exploring a cave, out of food and below six health, and was shot).
        // Up there it looks for them, rather than straight back down to its work: in the live pair on a4df9b4 the climb
        // ended where the ground opened over its head, and the goal's next step dug down again. Sol climbed for food from
        // Y=-2 to 107, 38 to 116 and 43 to 77 and never ate, and four players spent 12 to 16% of their time on such
        // climbs (F-25c4ab).
        // The Overworld only: in the Nether and the End there is no sky to climb to, and no animal to look for.
        boolean overworld = player.getServerWorld().getDimension().hasSkyLight();
        boolean dark = player.getServerWorld().isNight() && overworld;
        if (player.getHealth() < 10 && snapshot.edibleFood() == 0 && player.getHungerManager().getFoodLevel() < 18 && overworld && !dark) {
            // Once up, ground a few blocks below where it last had open sky over its head still counts as up: on a hillside
            // the sky opens and closes over its head cell by cell, and in the live pair on 41f9de9 Echo, at the top of its
            // climb, switched between the search and the climb several times a second for a minute (F-25c4ag).
            BlockPos feet = player.getBlockPos();
            boolean below = underground(player);
            if (!below) hungryUpAt = feet.toImmutable();
            else if (hungryUpAt != null && feet.getY() >= hungryUpAt.getY() - 3 && feet.getSquaredDistance(hungryUpAt) <= 32 * 32) below = false;
            boolean band = hungryUpAt != null && feet.getY() >= hungryUpAt.getY() - 3 && feet.getY() <= hungryUpAt.getY()
                    && feet.getSquaredDistance(hungryUpAt) <= 32 * 32;
            Optional<Task> food = below ? wayUp(body, "Climb toward the surface for food")
                    : hunt(body).or(() -> fish(body)).or(() -> groundBelow(player) ? explore(body, "animals") : Optional.empty());
            // Within a few blocks of where it last had the sky, and still below a rim beside it, a look for animals whose
            // walk would take it lower than there is not taken (on top, with no rim, it looks as before): it climbs on, the
            // climb held until it is above there or has no step left; with no step left, it looks as before. Two up in its
            // own climb's shaft out of a cut, the sky over it, its looks walked it back down to the cut's floor, still
            // counted as up, and looked again, north, south, the climb never taken again (F-22c65).
            boolean rim = belowRim(player);
            if (feet.equals(hungryUpAt) && !rim && !hungryOnTop) {
                hungryOnTop = true;
                KindredMod.LOGGER.info("{} hungry and on top at {}: its looks its own for the spell", player.getName().getString(), feet.toShortString());
            }
            if (band && hungryUpAt != null && rim && !hungryOnTop) {
                boolean look = food.isPresent() && food.get().label().startsWith("Explore ");
                if (climbHeld(player) || look && lookGoesDown(player, food.get(), hungryUpAt)) {
                    // A climbing step only: a walk back the way it came is no climb. Held, its way up chosen afresh each
                    // step, the walk back and the stair took turns, and with them the look, which walked it down again,
                    // until it fell (the corpus's kindred-48005 under the gate). Its stair instead; with no step of that
                    // either, it looks as before.
                    var up = wayUp(body, "Climb toward the surface for food");
                    if (up.isPresent() && up.get().label().endsWith(": back the way it came")) up = climb(body, "Climb toward the surface for food");
                    if (up.isPresent()) food = up.map(this::heldClimb);
                }
            }
            if (food.isPresent()) {
                errandLookout.given(player, food.get().label(), lastTick); // Log only (F-25c4ey1).
                hungryErrandSaid(player, snapshot, food.get().label());
                progress = stageLabel(stage) + ": hurt and out of food - " + food.get().label();
                return food;
            }
        } else {
            hungryUpAt = null;
            hungryOnTop = false;
        }
        // Advised to surface and recover: up out of the dark first, in daylight, then heal fully before going on.
        boolean recovering = stance() == StrategyAdvice.Stance.SURFACE_AND_RECOVER;
        if (recovering && underground(player) && !dark) {
            Optional<Task> up = wayUp(body, "Climb to the surface to recover");
            if (up.isPresent()) {
                progress = stageLabel(stage) + ": advised to recover - " + up.get().label();
                return up;
            }
        }
        // In the End, out of the dragon's breath before anything, and hurt, away from its perch to heal (E-39d).
        if (legActive && dragonFight() && player.getWorld().getRegistryKey() == net.minecraft.world.World.END) {
            boolean hurt = player.getHealth() < (recovering ? 18 : 10) && (player.getHungerManager().getFoodLevel() >= 18 || snapshot.edibleFood() > 0);
            Optional<Task> safe = hurt ? stronghold.endFight().rest(body) : stronghold.endFight().outOfBreath(body);
            if (safe.isPresent()) {
                progress = "Dragon: " + safe.get().label();
                return safe;
            }
        }
        // Hurt with nothing after it: heal before going on (food in hand is eaten by the survival tasks).
        // Not with a mob on foot after it within sixteen and no wall round it (F-25c4dh1): threats() wants sight and is empty
        // below six health by design, so "nothing after it" was read with a zombie walking up, and the rest was a pause for it
        // to close in, cut short by the fight (in main's corpus gate a fifth of the rests were followed within five seconds by
        // a fight or a back-off; F-22c104a's second-zombie deaths came so). It goes on with its work instead, as the hole-up
        // does in the open (F-25c4dh); the fight and the back-off are as before. Walled in, it rests as before.
        boolean healHere = player.getHealth() < (recovering ? 18 : 10) && (player.getHungerManager().getFoodLevel() >= 18 || snapshot.edibleFood() > 0);
        if (healHere && huntedOnFootWithin(player, 16) && (!underground(player) || openings(player.getServerWorld(), player.getBlockPos()).size() > 4)) {
            if (!healSkipped) {
                healSkipped = true;
                KindredMod.LOGGER.info("{} hurt with a mob on foot after it in the open: no rest to heal, on with its work (health {})",
                        player.getName().getString(), Math.round(player.getHealth()));
            }
        } else {
            healSkipped = false;
            // Not halfway through closing its night shelter, still open and nothing to eat (F-25c6k13): the rest was four
            // seconds in the open each, and the three of twenty stone digs that took one closed in lowest, at 0, 6 and 7.
            boolean digsFirst = healHere && dev.kindred.core.survival.DigOrRest.digsFirst(snapshot.edibleFood(),
                    !waysIn(player.getServerWorld(), List.of(player.getBlockPos()), java.util.Set.of()).isEmpty(), closeInGivenAt, lastTick);
            if (digsFirst && !closeInRestSaid) {
                closeInRestSaid = true;
                KindredMod.LOGGER.info("F-25c6k13: {} hurt with its shelter half dug: no rest until the step in is done (health {}) (tick {})",
                        player.getName().getString(), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), lastTick);
            }
            if (healHere && !digsFirst) {
                progress = stageLabel(stage) + ": heal before going on";
                return Optional.of(new Task("native_wait", Map.of("seconds", "4"), "Rest to heal"));
            }
        }
        // Up and healed: the advice is done with; the rest of its time is spent playing safe, not climbing out again.
        if (recovering && !underground(player) && player.getHealth() >= 18) {
            advice = advice.withStance(StrategyAdvice.Stance.PLAY_SAFE);
            event("recovered on the surface; playing safe for the rest of the advice");
        }
        // Taught by falls (E-46): the water bucket in the hotbar, where the clutch reaches for it as it falls.
        if (habits.contains(PlanPreferences.Habit.BUCKET_ON_HOTBAR) && hotbarSlot(body, Items.WATER_BUCKET) < 0) {
            int bucket = slotOf(body, Items.WATER_BUCKET);
            if (bucket >= 9 && bucket < 36) {
                progress = stageLabel(stage) + ": keep the water bucket to hand";
                return Optional.of(swapToHotbar(body, bucket, "Keep the water bucket to hand"));
            }
        }
        // Underground in the dark: light it, so nothing spawns beside the player while it works.
        Optional<Task> light = light(body, snapshot);
        if (light.isPresent()) {
            progress = stageLabel(stage) + ": light the way - " + light.get().label();
            return light;
        }
        // No weapon after a death, or its weapon gone: whether arming comes first now, its clock on daylight in the Overworld (F-25c6k11).
        ArmFirst.Verdict arming = armFirst.pass(tick, deathCount, holdsWeapon(player), !night(player.getServerWorld())
                && player.getServerWorld().getRegistryKey() == net.minecraft.world.World.OVERWORLD,
                player.getBlockX(), player.getBlockZ());
        if (arming == ArmFirst.Verdict.WITHOUT) {
            KindredMod.LOGGER.info("{}: no weapon in {} ticks of daylight without one; goes on without a weapon: {} (F-25c6k11)",
                    player.getName().getString(), ArmFirst.BOUND_TICKS, armFirst.cost(tick).orElse("-"));
        } else if (arming == ArmFirst.Verdict.NONE && holdsWeapon(player)) {
            armFirst.cost(tick).ifPresent(cost -> KindredMod.LOGGER.info("{} has a weapon again: {} (F-25c6k11)", player.getName().getString(), cost));
        }
        // Leaving to gather: take the table and an emptied furnace along, as a player would. Not while it is to make a
        // rod at the table to fish for food it has none of (E-05): picked up as it was put down, the rod was never made.
        // Nor while meat is to be cooked in its furnace first (F-25c4e). Nor with the stone for a sword in hand and none held, the
        // sword coming first (F-25c6k11): the table set down for it was picked up again for the stage's own next gathering.
        boolean swordDue = arming == ArmFirst.Verdict.FIRST && snapshot.cobble() >= 2;
        if (!swordDue && TRAVEL.contains(steps.getLast().action()) && !(snapshot.edibleFood() == 0 && rodMakings(player))
                && steps.stream().noneMatch(queued -> queued.action() == PortalRunPlanner.Action.COOK)) {
            Optional<Task> pickup = pickUpWorkstation(body, snapshot);
            if (pickup.isPresent()) {
                progress = stageLabel(stage) + ": take workstations along - " + pickup.get().label();
                return pickup;
            }
        }
        // Its night in the bed it carries, home out of reach (E-70a), and the bed back up in the morning: before the
        // night's other work, so it is asleep rather than mining on.
        // Not by its own lit portal, about to go through it: the crossing comes first (F-25c6j7a).
        boolean goingThrough = night(player.getServerWorld()) && stronghold.crossingComesFirst(player);
        Optional<Task> bedded = goingThrough ? Optional.empty() : carriedBedNight(body);
        if (bedded.isPresent()) {
            progress = stageLabel(stage) + ": " + bedded.get().label();
            return bedded;
        }
        // Nights on the surface belong to skeletons: get below ground, and leave surface jobs for daylight. A player that
        // learned to shelter early counts the last of the afternoon as night already.
        var here = player.getServerWorld();
        boolean night = night(here);
        if (!night) {
            nightShelterAt = null;
            closeInOver();
        }
        // Woken at night just after a death, its kit lying near and nothing hostile about: back for the kit first, then
        // the night's shelter. The shelter was decided before the walk back, and a night outlasts a drop: in E-40 iteration
        // 24 (#384) 8675309 Sol died at night and, woken, dug in at once (F-25c4di1f1).
        Optional<Task> kit = night ? kitBeforeNight(player, tick) : Optional.empty();
        if (kit.isPresent()) {
            progress = stageLabel(stage) + ": back for its kit before the night - " + kit.get().label();
            return kit;
        }
        if (night && !sheltered(player)) {
            Optional<Task> dig = digDown(body, player.getBlockY() - 3, "Dig in for the night");
            if (dig.isPresent()) {
                nightShelterAt = player.getBlockPos();
                progress = stageLabel(stage) + SHELTER_FOR_THE_NIGHT + dig.get().label();
                return dig;
            }
        }
        // A sky island's ground is a few blocks deep: its night shelter is a pit, sealed over, and waited in, rather
        // than one hole after another across the island (sky-island run 4 dug half a dozen, broke into its edge wall
        // and went over the side).
        if (night && !groundBelow(player) && sheltered(player)) {
            Optional<Task> seal = player.isOnGround() ? seal(body) : Optional.empty();
            if (seal.isPresent()) {
                progress = stageLabel(stage) + SHELTER_FOR_THE_NIGHT + seal.get().label();
                return seal;
            }
            progress = stageLabel(stage) + ": wait for daylight in the shelter";
            return Optional.of(new Task("native_wait", Map.of("seconds", "4"), "Wait for daylight"));
        }
        // Morning on an island: out of the night's pit first. Nothing is built or found from inside it, and the layer
        // it stands on there has the void under it (sky-island run 8 waited ten minutes in one).
        // Not in the End, where the main island has the void under it too and a cage's pillar or the fight's own
        // ground is no night shelter (staged dragon run 4 kept climbing out of the foot of a crystal's pillar).
        if (!night && !groundBelow(player) && inPit(player) && here.getRegistryKey() != net.minecraft.world.World.END) {
            Optional<Task> out = climb(body, "Climb out of the night shelter");
            if (out.isPresent()) {
                progress = stageLabel(stage) + ": morning - " + out.get().label();
                return out;
            }
        }
        // On an island the saplings its tree's leaves drop are picked up at night too: a night outlasts a drop.
        if (night && !groundBelow(player)) {
            Optional<Task> loose = heldNear(player, pickUpLoose(body));
            if (loose.isPresent()) {
                progress = stageLabel(stage) + ": " + loose.get().label();
                return loose;
            }
        }
        // Below ground the night changes nothing: the route's iron is mined meanwhile, and only the climb out to the trees
        // waits for morning (in B7's first paired run up to a tenth of a player's time was spent waiting below). Not from
        // the shelter it dug tonight: it is there for the night, sealed and waited in, and the iron's walk is no reason
        // to leave it. A walk on into a cave it had seen went up its own stair and over the ground, out of the shelter it
        // had just dug, and it dug in again twelve blocks off (NativeFactionShelterGameTests, five CI runs on 12
        // November); the hold on walks out under the sky (F-25c4cd) looks at where a walk ends, not where it goes
        // (F-22c72). Below ground at nightfall, it dug no shelter and mines on as before.
        boolean tonightsShelter = nightShelterAt != null && inNightShelter(player);
        Optional<PortalRunPlanner.Step> meanwhile = night && !tonightsShelter && steps.getLast().action() == PortalRunPlanner.Action.GATHER_LOGS
                && underground(player) ? PortalRunPlanner.withoutWood(snapshot, facts) : Optional.empty();
        if (meanwhile.isPresent()) steps.set(steps.size() - 1, meanwhile.get());
        if (night && steps.getLast().action() == PortalRunPlanner.Action.GATHER_LOGS) {
            // Waiting out the night: close the way in first, so nothing walks or shoots down the staircase.
            Optional<Task> seal = underground(player) && player.isOnGround() && !closingIn(player) ? seal(body) : Optional.empty();
            if (seal.isPresent()) {
                progress = stageLabel(stage) + SHELTER_FOR_THE_NIGHT + seal.get().label();
                return seal;
            }
            Optional<Task> in = underground(player) ? closeIn(body) : Optional.empty();
            if (in.isPresent()) {
                progress = stageLabel(stage) + SHELTER_FOR_THE_NIGHT + in.get().label();
                return in;
            }
            progress = stageLabel(stage) + ": wait for daylight before going up for logs - " + steps.getLast().why();
            return Optional.of(new Task("native_wait", Map.of("seconds", "4"), "Wait for daylight"));
        }
        Optional<Task> recover = recoverDrops(player, tick);
        if (recover.isPresent() && distracted(player, "pickup")) {
            heldFor(recover.get());
            recover = Optional.empty();
        }
        if (recover.isPresent()) {
            progress = stageLabel(stage) + ": pick up what was dropped at death - " + recover.get().label();
            return recover;
        }
        Optional<Task> loose = heldNear(player, pickUpLoose(body));
        if (loose.isPresent()) {
            progress = stageLabel(stage) + ": " + loose.get().label();
            return loose;
        }
        // No weapon after a death, or its weapon gone: one before every other errand (F-25c6k11), in every stage. Not before
        // what it dropped at its death, above as it was: its weapon and pickaxe are often in it, and it lies five minutes. Nor
        // before the night's shelter, or the climb and hunt for food when hurt and unfed, above.
        if (arming == ArmFirst.Verdict.FIRST) {
            Optional<Task> arm = armStep(body, policy, tick);
            if (arm.isPresent()) {
                armStepAt = tick;
                progress = stageLabel(stage) + ": a weapon first - " + arm.get().label();
                return arm;
            }
            armStepAt = Long.MIN_VALUE / 2; // No step toward one now: another errand's walk is not stopped for it.
        }
        // Food for the work ahead while animals are at hand (F-25c4ej), before anything takes it away from them.
        if (!night) {
            Optional<Task> stocking = stockFood(body, snapshot, tick);
            if (stocking.isPresent()) {
                progress = stageLabel(stage) + ": food for the work ahead - " + stocking.get().label();
                return stocking;
            }
        }
        // Valuables in sight, never walked past (E-42): by day, as the night's dangers come first.
        if (!night) {
            Optional<Task> loot = lootNearby(body);
            if (loot.isPresent() && setAside.getOrDefault(loot.get(), Long.MIN_VALUE) <= tick) {
                progress = stageLabel(stage) + ": valuables - " + loot.get().label();
                return loot;
            }
        }
        // What the tasks ahead need, taken as the chance comes on the way (F-25c7): a short detour before the route's step.
        if (!legActive && !night) {
            Optional<Task> followUp = followUps.onTheWay(body, snapshot, policy, portalAhead());
            if (followUp.isPresent() && setAside.getOrDefault(followUp.get(), Long.MIN_VALUE) <= tick) {
                progress = stageLabel(stage) + ": on the way, for what comes later - " + followUp.get().label();
                return followUp;
            }
        }
        // Past the lit portal, toward the End portal: the leg's own steps instead of the portal's.
        if (legActive) {
            Optional<Task> leg = stronghold.next(body, snapshot, policy);
            if (leg.isPresent() && setAside.getOrDefault(leg.get(), Long.MIN_VALUE) <= tick) {
                progress = stronghold.progress();
                return leg;
            }
            if (leg.isEmpty() && stronghold.stage() == dev.kindred.core.survival.StrongholdRunPlanner.Stage.DONE) {
                progress = stronghold.progress();
                return Optional.empty();
            }
            steps.clear(); // Nothing from the portal's plan: on to the fallbacks below.
        }
        // The goal reached, its portal lit: nothing left to do for it, and nothing to climb or dig for. In the live pair on
        // c432fba Kindred lit its portal at Y=-54, and the fallbacks below and the watchdog dug it away from it (F-25c4al).
        if (!legActive && !endGoal() && !steps.isEmpty() && steps.getFirst().action() == PortalRunPlanner.Action.DONE) {
            progress = stageLabel(stage) + ": " + steps.getFirst().why();
            return Optional.empty();
        }
        StringBuilder refusedSteps = new StringBuilder(); // F-25c4do: the stage's steps and why each gave nothing, for "waiting".
        for (PortalRunPlanner.Step step : steps) {
            if (night && step.action() == PortalRunPlanner.Action.HUNT && snapshot.edibleFood() > 0) { refused(refusedSteps, step, "night, food in hand"); continue; }
            if (night && step.action() == PortalRunPlanner.Action.SEEK_FOOD) { refused(refusedSteps, step, "night"); continue; } // Looking about for animals is daylight work.
            digger.forgetLastEmpty();
            Optional<Task> task = realize(step, snapshot, body, policy);
            if (task.isEmpty()) refused(refusedSteps, step, digger.lastEmpty().isEmpty() ? "no task" : "no task, " + digger.lastEmpty());
            if (task.isPresent() && setAside.getOrDefault(task.get(), Long.MIN_VALUE) > tick) {
                refused(refusedSteps, step, "set aside until " + setAside.get(task.get()) + " [" + task.get().label() + "]");
                continue;
            }
            if (task.isPresent()) {
                progress = stageLabel(stage) + ": " + step.why() + " - " + task.get().label();
                return task;
            }
        }
        // Nothing can be placed, dug or reached from standing water (a tunnel that flooded): wade out to dry ground.
        if (player.isTouchingWater()) {
            var dry = new NativeNavigator(player.getServerWorld()).nearestDryStand(player.getBlockPos(), 16, 4);
            if (dry.isPresent() && !blocked(dry.get())) {
                progress = stageLabel(stage) + ": get out of the water";
                return Optional.of(go(dry.get(), 0.8, false, "Get out of the water"));
            }
        }
        // Dug in for the night with nothing it can do from there before daylight: it stays in, its way in closed, and waits.
        // Climbing on "to find another way", it was out under the sky at night and dug in again, up and down a step a
        // second: in E-40's iteration 10 (`e40a10-eed2dc5`) 15 of 96 stuck spells, Kindred's on 202 and 8675309, and in
        // the first End-goal probe (`e40c1-eed2dc5`) Sol's on 101 for a whole night (F-25c4bx). Deeper down the climb
        // goes on as before.
        if (night && underground(player) && inNightShelter(player)) {
            Optional<Task> wait = daylightBelow(body);
            progress = stageLabel(stage) + ": nothing to do before daylight - " + wait.get().label();
            return wait;
        }
        // Underground with every way on refused (liquid below, holes all round): climb a step and look again. So too enclosed
        // below its own rim (F-25c6q2): a pit, quarry or stair it dug, open to the sky, no walk from its feet leaving nine by
        // nine by nine; there it is not "underground", and with every walk out refused it waited at the bottom.
        boolean rim = !underground(player) && enclosedBelowRim(player);
        String worldKey = player.getServerWorld().getRegistryKey().getValue().toString();
        Cell feetNow = cell(player.getBlockPos());
        if (rimClimbFrom != null && !rim) {
            // Its climb out from below its own rim has opened the way (the walk-fill turned open), or it is elsewhere now.
            // Opened: the walks refused from inside the pit were refused against ground its own cuts have since changed, and
            // would hold the way aside for as long as it stood within eight of where they failed. Forgotten once, their
            // failure counts kept; the next pass asks the walk again.
            if (rimClimbWorld.equals(worldKey) && dev.kindred.core.route.Rim.inBox(rimClimbFrom, feetNow) && !underground(player)) {
                int forgotten = cellsAside.forgetFrom(from -> dev.kindred.core.route.Rim.inBox(feetNow, from));
                KindredMod.LOGGER.info("{} F-25c6q2: refusals from inside its pit forgotten ({}), its own cuts changed the way, at {}",
                        player.getName().getString(), forgotten, player.getBlockPos().toShortString());
            }
            rimClimbFrom = null;
            rimClimbWorld = null;
        }
        if (underground(player) || rim) {
            Optional<Task> ownWay = rim ? Optional.empty() : wayBack(body, "Climb to find another way");
            if (ownWay.isPresent()) {
                paced(tick);
                progress = stageLabel(stage) + ": no way on from here - " + ownWay.get().label();
                return ownWay;
            }
            Optional<Task> up = climb(body, "Climb to find another way");
            if (up.isPresent()) {
                paced(tick);
                cellsAside.until(lastFeet.asLong(), lastTick + 2400); // A dead end: do not step back down into it.
                progress = stageLabel(stage) + ": no way on from here - " + up.get().label();
                if (rim && rimClimbFrom == null) {
                    rimClimbFrom = feetNow;
                    rimClimbWorld = worldKey;
                }
                if (rim && tick - rimSaid >= 20) {
                    rimSaid = tick;
                    KindredMod.LOGGER.info("{} F-25c6q2: below its own rim, climbing out at {} - {}", player.getName().getString(),
                            player.getBlockPos().toShortString(), up.get().label());
                }
                return up;
            }
        }
        // Stranded on a ledge or pillar with every way off a drop: take the shortest fall it can afford, as a player
        // jumps down rather than wait for ever.
        Optional<Task> drop = jumpDown(player);
        if (drop.isPresent()) {
            progress = stageLabel(stage) + ": no way on from here - " + drop.get().label();
            return drop;
        }
        // Nothing at all to do: the errand left for want of a pickaxe, rather than stand and wait (F-25c6k15a).
        if (legActive || !night) {
            Optional<Task> held = followUps.ratherThanWait(body, snapshot, policy);
            if (held.isPresent() && setAside.getOrDefault(held.get(), Long.MIN_VALUE) <= tick) {
                progress = stageLabel(stage) + ": on the way, for what comes later - " + held.get().label();
                if (tick - heldErrandSaidAt >= 1200) {
                    heldErrandSaidAt = tick;
                    KindredMod.LOGGER.info("{} nothing else to do: takes the errand it left for want of a pickaxe, {} (F-25c6k15a)",
                            player.getName().getString(), held.get().label());
                }
                return held;
            }
        }
        progress = stageLabel(stage) + WAITING_FOR_A_STEP;
        long spellStart = tick - stuckClock;
        if (stuckSpells != waitingLoggedFor) {
            waitingLoggedFor = stuckSpells; // Once a watchdog spell: the clock restarts on every small gain within one.
            KindredMod.LOGGER.info("WAITING {} at {} tick {}, spell {} (its clock from {}), {}, tried elsewhere {}, tasks set aside {}, cells blocked {}, unreachable {}; buckets lava {} water {} empty {}, obsidian {}, site {}, chosen lava {}; steps: {}",
                    player.getName().getString(), lastFeet.toShortString(), tick, stuckSpells, spellStart, stageLabel(stage), stuckLevel,
                    setAside.values().stream().filter(until -> until > tick).count(),
                    cellsAside.blockedUntil().values().stream().filter(until -> until > tick).count(),
                    cellsAside.unreachableUntil().values().stream().filter(until -> until > tick).count(),
                    ItemMoves.count(player.getInventory(), Items.LAVA_BUCKET), ItemMoves.count(player.getInventory(), Items.WATER_BUCKET),
                    ItemMoves.count(player.getInventory(), Items.BUCKET), ItemMoves.count(player.getInventory(), Items.OBSIDIAN),
                    portalSite == null ? "none" : portalSite.origin().toShortString(),
                    castLava == null ? "none" : castLava.toShortString(), (legActive ? "the End trip's: " + stronghold.refusedSteps() + "; the portal's: " : "")
                            + (refusedSteps.length() == 0 ? "none" : bounded(refusedSteps)));
        }
        return Optional.empty();
    }

    /** F-25c4do: the "waiting" line's steps, cut at 1,200 characters so no one line can flood a long console. */
    private static String bounded(CharSequence steps) {
        return steps.length() <= 1200 ? steps.toString() : steps.subSequence(0, 1200) + " ... (" + (steps.length() - 1200) + " more characters)";
    }

    /** F-25c4do: one of the stage's steps that gave nothing, and why, for the once-a-spell "waiting" line. */
    private static void refused(StringBuilder into, PortalRunPlanner.Step step, String why) {
        if (into.length() > 0) into.append("; ");
        into.append(step.action()).append(" (").append(step.why()).append("): ").append(why);
    }

    /**
     * How long a search for dry ground that found nothing, from one cell, is not asked again from it (M-06k9): dry ground
     * that comes within reach is found within this many ticks where it stands, and at once from another cell.
     */
    static final int DRY_MISS_TICKS = 20;

    /**
     * Since it was made, for the cost line and the fixtures (M-06k9): the plans its way out of the water was weighed on,
     * the dry-ground searches they asked, and the positions those searches expanded.
     */
    long surfacePlans, drySearches, drySearchNodes;

    /** The swim back's label: its failure gives that cell up (M-06m3). */
    static final String BACK_TO_DRY_LABEL = "Get out of the water: back to dry ground it stood on";
    /** Where it last stood on dry ground, on its own feet, in which dimension (M-06m3). */
    private final dev.kindred.core.route.DryMemory dryMemory = new dev.kindred.core.route.DryMemory();

    /**
     * Where it stands now, as the runtime's tick reads its body each second, whatever task drives it (M-06m3): remembered
     * if it is dry ground under its own feet, a solid top out of the water; a cell of another dimension forgotten. Read
     * of its own feet only. A faction walk had carried Eli out to sea from land about 220 blocks off its goal's last plan,
     * and the cell its plans had seen it stand on was out of the swim back's reach.
     */
    void noteDry(net.minecraft.server.network.ServerPlayerEntity player) {
        var world = player.getServerWorld();
        String dimension = world.getRegistryKey().getValue().toString();
        dryMemory.in(dimension);
        BlockPos here = player.getBlockPos();
        if (player.isOnGround() && !player.isTouchingWater() && world.getFluidState(here).isEmpty()
                && world.getBlockState(here.down()).isSideSolidFullSquare(world, here.down(), net.minecraft.util.math.Direction.UP)) {
            dryMemory.stoodDry(dimension, new dev.kindred.core.route.Cell(here.getX(), here.getY(), here.getZ()));
            seenShore.forget();
            shoreSaid = null;
        }
    }

    /**
     * The dry ground it last stood on, in the dimension it is in, if it remembers any (F-22c152), given up or not: its own
     * memory of its own feet, nothing read of what is there now.
     */
    Optional<BlockPos> dryRemembered(net.minecraft.server.network.ServerPlayerEntity player) {
        dryMemory.in(player.getServerWorld().getRegistryKey().getValue().toString());
        return dryMemory.cell().map(c -> new BlockPos(c.x(), c.y(), c.z()));
    }

    /** At its death or its respawn: no dry ground remembered to swim back to (M-06m3). */
    void forgetDry() {
        dryMemory.forget();
        seenShore.forget();
        shoreSaid = null;
        shoreOffered = null;
    }

    /**
     * Swimming or sunk: up to air and dry ground before anything else. Short of breath with the surface straight
     * above, it swims up first; otherwise it heads for the nearest dry ground within reach, through the water if it
     * must. Live run 69 drowned twice holed up in a flooded passage, sinking while it waited behind its wall, and each
     * wait was cut short by the runtime's drowning check without anything taking it up.
     */
    private Optional<Task> surface(NativePlayerBody body) {
        var player = body.entity();
        // Where it last stood on dry ground, on its own feet (M-06m3): what it swims back to with none in reach.
        noteDry(player);
        if (!PlayerRuntime.inDeepWater(player) && !wadingTwoDeep(player)) return Optional.empty();
        surfacePlans++;
        // Swimming across on the way somewhere, head above water with breath to spare: the crossing goes on (the
        // staged End run was turned back to the shore on every pass across a bay).
        if (!player.isSubmergedInWater() && player.getAir() >= player.getMaxAir() / 2 && endGoal()
                && stronghold.crossing()) return Optional.empty();
        // Through the water on its own way back, a stretch one breath swims, with half of it left: it goes on (F-25c6k16).
        if (swimsItsWayBack(player)) return Optional.empty();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        BlockPos above = null;
        // As far up as one breath swims (F-25c4dg: out of a shaft under the sea, the air was 17 over its feet).
        for (int dy = 1; dy <= SWIM_UP; dy++) {
            BlockPos cell = feet.up(dy);
            var state = world.getBlockState(cell);
            if (state.getFluidState().isIn(net.minecraft.registry.tag.FluidTags.WATER)) continue;
            if (state.getCollisionShape(world, cell).isEmpty() && state.getFluidState().isEmpty()) above = cell.down();
            break;
        }
        // Head under and breath short: straight up first. With the head out, breath comes back by itself.
        boolean shortOfBreath = player.isSubmergedInWater() && player.getAir() < player.getMaxAir() / 2;
        var navigator = new NativeNavigator(world);
        if (shortOfBreath && above != null && !above.equals(feet)) {
            // Its face at the surface already, a block below it at most, and dry ground a few steps off: it climbs out.
            // Bobbing under on the way out and sent up for air again, it cut short each climb out of a flooded shaft's
            // top, and drowned there.
            var ashore = above.getY() - feet.getY() <= 1 ? drySearch(0, world, navigator, feet, 400, 3, p -> !blocked(p)) : Optional.<BlockPos>empty();
            if (ashore.isPresent()) return Optional.of(go(ashore.get(), 0.8, true, "Get out of the water: to dry ground"));
            return Optional.of(go(above, 0.5, true, "Get out of the water: up for air"));
        }
        // Head under, rock straight above, and the way up through the water to air too low somewhere for its body: the
        // block that makes it so dug first, then up. In the ten seeds on `7c8febf` Kindred, its stair dug up into a lake's
        // floor, stood in its flooded pocket under rock with the lake's sand come down the shaft beside it: the one way to
        // air was a block high, every walk out found no route, and it went over "to the wall" 830 times in 19 minutes
        // (on the fixture, as there, it drowned) (F-25c4ax).
        if (player.isSubmergedInWater() && above == null) {
            var gap = lowGapToAir(world, feet);
            if (gap.isPresent() && !blocked(gap.get()) && !(world.getBlockState(gap.get().up()).getBlock() instanceof net.minecraft.block.FallingBlock)) {
                String label = "Get out of the water: open the way up at " + gap.get().toShortString();
                if (breakableNow(body, gap.get())) return Optional.of(clearAt(gap.get(), label));
                if (handClearable(body, gap.get())) return Optional.of(clearAt(gap.get(), label + " by hand"));
            }
        }
        // Head under, breath short, and rock straight above, as in a shaft that bends on its way up into a lake: up through
        // the water to the nearest air, round the bend, before anything is dug. Under water a pickaxe works at a fifth of
        // its pace, afloat at a twenty-fifth, and a step dug beside water floods. In F-27's capture run on seed 101 Echo,
        // two blocks below such a bend, dug at its shaft's wall until it drowned (F-27's drowning replay).
        if (shortOfBreath && above == null) {
            var round = airThroughTheWater(world, feet);
            if (round.isPresent()) return Optional.of(go(round.get(), 0.5, true, "Get out of the water: up for air"));
        }
        // Not dry ground a walk out has failed to get to: in a stream down a hillside the current carried Echo past it each
        // time, and it set out for the same spot 173 times in the live pair on a4df9b4, Sol 375 times on 458d192 (F-25c4aa).
        // Dry ground clear of the water first, no water round it at its feet or head: a stand at the edge of moving water
        // leaves the body over the water, and the current carries it back in. On 606 in E-40's iteration 11
        // (`e40a11-744c636`) Kindred, walked to the stand beside a flowing channel two deep, was carried back in each time
        // and sent out again 3,789 times, its dig toward lava stopped "In deep water" 1,782 times (F-25c4cf).
        var dry = drySearch(1, world, navigator, feet, 4000, 16, p -> !blocked(p) && !waterRound(world, p))
                .or(() -> drySearch(2, world, navigator, feet, 4000, 16, p -> !blocked(p)));
        if (dry.isPresent()) return Optional.of(go(dry.get(), 0.8, true, "Get out of the water: to dry ground"));
        // None in reach where it swims: back to the dry ground it last stood on, as a player swims back the way it came
        // (M-06m3). Its own memory only, the cell it stood on; no look at what is there now. A swim there that fails gives
        // it up until it stands dry again, and it does as before. In M-06k9's shipped runs a claim walk carried Kindred,
        // and Sol, out to sea; every plan was "up for air", 14,488 and 21,059 of them, the shore 24 to 75 blocks back.
        // Each swim back from nearer than the last (DryMemory): one that left it no nearer gives the cell up, so no new loop.
        var back = dryMemory.swimBack(world.getRegistryKey().getValue().toString(), new dev.kindred.core.route.Cell(feet.getX(), feet.getY(), feet.getZ()))
                .map(c -> new BlockPos(c.x(), c.y(), c.z())).filter(c -> !blocked(c));
        if (back.isPresent()) return Optional.of(go(back.get(), 1.0, true, BACK_TO_DRY_LABEL));
        // Afloat, its head out, nothing dry within its searches' 16 and nowhere it stood to swim back to: the shore it sees
        // over the water (F-25c4ec). In F-25c4dz's dzA1 run, afloat in a 49-wide basin's middle with the shore 24 off, its
        // home and last dry ground under the water, it went "up for air" and "waiting for a feasible step" by turns until
        // the limit; M-06k9's shipped runs, 14,488 and 21,059 "up for air" plans at sea.
        if (!player.isSubmergedInWater() && above != null) {
            var shore = shoreInSight(world, player, feet, above.getY());
            if (shore.isPresent()) {
                BlockPos stand = shore.get();
                // Once a shore: the stand its eyes reach on the same shore moves a block or two from one look to the next.
                if (shoreSaid == null || !dev.kindred.core.route.SeenShore.same(cell(stand), cell(shoreSaid))) {
                    shoreSaid = stand;
                    KindredMod.LOGGER.info("F-25c4ec: swims for the shore seen at {} ({} off) ({})", stand.toShortString(),
                            Math.round(Math.sqrt(stand.getSquaredDistance(feet))), player.getName().getString());
                }
                return Optional.of(go(stand, 1.0, true, TO_SEEN_SHORE_LABEL));
            }
        }
        if (player.isSubmergedInWater() && above != null && !above.equals(feet)) {
            return Optional.of(go(above, 0.5, true, "Get out of the water: up for air"));
        }
        // No dry ground it can swim to, as in a flooded pit, and its head above water: a step dug out of the side and
        // climbed onto, as a player gets out, before anything else is dug from the water (F-25c4t).
        return climb(body, "Climb out of the water");
    }

    /**
     * One of {@link #surface}'s searches for dry ground, {@code which} of its three (M-06k9). One that found nothing is
     * not asked again from the same cell for {@value #DRY_MISS_TICKS} ticks: dry ground that comes within reach is found
     * within that where it stands, and at once from another cell. Only what was not found is kept; a stand found is
     * searched for again as before. In M-06k's shipped-configuration read (2026-11-22) these searches were 67.7% of the
     * ticks over 200 ms, players going up for air hundreds of times from much the same cells, every search finding nothing.
     */
    private Optional<BlockPos> drySearch(int which, ServerWorld world, NativeNavigator navigator, BlockPos feet, int maxNodes, int radius,
                                         java.util.function.Predicate<BlockPos> allowed) {
        long now = world.getTime();
        if (dryMissCell[which] == feet.asLong() && now - dryMissAt[which] < DRY_MISS_TICKS && now >= dryMissAt[which]) return Optional.empty();
        drySearches++;
        var found = navigator.nearestReachableDryStand(feet, maxNodes, radius, allowed);
        drySearchNodes += navigator.lastDryStandExpanded();
        if (found.isEmpty()) {
            dryMissCell[which] = feet.asLong();
            dryMissAt[which] = now;
        } else dryMissCell[which] = Long.MIN_VALUE;
        return found;
    }

    /** Per search of {@link #surface}'s three, the cell its last search that found nothing was asked from, and when. */
    private final long[] dryMissCell = {Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE};
    private final long[] dryMissAt = new long[3];

    /** The swim for the shore it sees: its failure gives that stand up (F-25c4ec). */
    static final String TO_SEEN_SHORE_LABEL = "Get out of the water: to the shore it sees";
    /** Bearings it looks along over the water, all round (F-25c4ec). */
    static final int SHORE_BEARINGS = 32;
    /**
     * How far it looks over the water: two sight lines a bearing, dipping to the water's top cell at half its sight's reach
     * and at its full reach, {@link dev.kindred.core.route.Sight#HORIZONTAL_RADIUS} (32), the range it remembers blocks it
     * sees in (F-25c4ec). From eyes afloat, a line that dips only at the far end passes over a low shore nearer than about
     * two thirds of its length; the nearer line takes those.
     */
    static final int[] SHORE_REACH = {dev.kindred.core.route.Sight.HORIZONTAL_RADIUS / 2, dev.kindred.core.route.Sight.HORIZONTAL_RADIUS};
    /** The shore it has seen, the stand it swims for and those it gave up (F-25c4ec). */
    private final dev.kindred.core.route.SeenShore seenShore = new dev.kindred.core.route.SeenShore();
    /** The stand last offered, set out for when its swim is dispatched; the stand its marker last named. */
    private BlockPos shoreOffered, shoreSaid;
    /** The cell its last look over the water that saw no shore was taken from, and when: not taken again there for a while. */
    private long shoreMissCell = Long.MIN_VALUE, shoreMissAt;
    /** Sight lines cast over the water for a shore, all told (F-25c4ec; for the cost read). */
    long shoreRays;

    /**
     * The shore it sees from where it floats, as a stand to swim for (F-25c4ec). From its eyes, {@value #SHORE_BEARINGS}
     * bearings all round, a sight line on each to the water's top cell at each of {@link #SHORE_REACH}, through the water and
     * stopped by the first solid block: what its eyes reach, nothing behind it. A stand is the cell over a block so hit with a
     * full top, out of any fluid, its feet and head free, not set aside. Of those, {@link dev.kindred.core.route.SeenShore}
     * picks the nearest it can climb onto from a swim and has not given up. Asked only from this branch of {@link #surface},
     * once a plan: at most {@value #SHORE_BEARINGS} times two sight lines of at most 32 blocks; and a look that saw nothing is
     * not taken again from the same cell for {@value #DRY_MISS_TICKS} ticks, as the dry searches are not.
     */
    private Optional<BlockPos> shoreInSight(ServerWorld world, ServerPlayerEntity player, BlockPos feet, int waterTop) {
        long now = world.getTime();
        if (shoreMissCell == feet.asLong() && now - shoreMissAt < DRY_MISS_TICKS && now >= shoreMissAt) return Optional.empty();
        Vec3d eyes = player.getEyePos();
        double low = waterTop + 0.5;
        var stands = new java.util.LinkedHashSet<dev.kindred.core.route.Cell>();
        for (int i = 0; i < SHORE_BEARINGS; i++) {
            double bearing = 2 * Math.PI * i / SHORE_BEARINGS;
            for (int reach : SHORE_REACH) {
                Vec3d end = new Vec3d(eyes.x + Math.cos(bearing) * reach, low, eyes.z + Math.sin(bearing) * reach);
                shoreRays++;
                var hit = world.raycast(new RaycastContext(eyes, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
                if (hit.getType() != HitResult.Type.BLOCK) continue;
                BlockPos block = hit.getBlockPos();
                BlockPos stand = block.up();
                if (!world.getFluidState(block).isEmpty() || !world.getBlockState(block).isSideSolidFullSquare(world, block, Direction.UP)) continue;
                if (!world.getFluidState(stand).isEmpty() || !world.getFluidState(stand.up()).isEmpty()) continue;
                if (!world.getBlockState(stand).getCollisionShape(world, stand).isEmpty()
                        || !world.getBlockState(stand.up()).getCollisionShape(world, stand.up()).isEmpty()) continue;
                if (blocked(stand)) continue;
                stands.add(new dev.kindred.core.route.Cell(stand.getX(), stand.getY(), stand.getZ()));
            }
        }
        var chosen = seenShore.choose(stands, new dev.kindred.core.route.Cell(feet.getX(), feet.getY(), feet.getZ()), waterTop)
                .map(c -> new BlockPos(c.x(), c.y(), c.z()));
        if (chosen.isEmpty()) {
            shoreMissCell = feet.asLong();
            shoreMissAt = now;
        } else shoreMissCell = Long.MIN_VALUE;
        shoreOffered = chosen.orElse(null);
        return chosen;
    }

    /**
     * The water cell nearest to {@code feet} by swimming, through water alone, with open air straight above it: where its
     * head comes out. Searched outward from where it is, a shaft's bend and a lake above it included, at most 24 blocks
     * aside, 48 up and 4 down; none when the water it is in reaches no air within that.
     */
    static Optional<BlockPos> airThroughTheWater(ServerWorld world, BlockPos feet) {
        var seen = new java.util.HashSet<Long>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        queue.add(feet.toImmutable());
        seen.add(feet.asLong());
        while (!queue.isEmpty() && seen.size() < 4_000) {
            BlockPos cell = queue.poll();
            BlockPos up = cell.up();
            var overhead = world.getBlockState(up);
            if (!cell.equals(feet) && overhead.getFluidState().isEmpty() && overhead.getCollisionShape(world, up).isEmpty()) return Optional.of(cell);
            for (Direction way : List.of(Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN)) {
                BlockPos next = cell.offset(way);
                if (Math.abs(next.getX() - feet.getX()) > 24 || Math.abs(next.getZ() - feet.getZ()) > 24
                        || next.getY() > feet.getY() + 48 || next.getY() < feet.getY() - 4 || !seen.add(next.asLong())) continue;
                var state = world.getBlockState(next);
                if (state.getFluidState().isIn(FluidTags.WATER) && state.getCollisionShape(world, next).isEmpty()) queue.add(next);
            }
        }
        return Optional.empty();
    }

    /**
     * On the way through the water from {@code feet} to the nearest air ({@link #airThroughTheWater}), the first solid
     * block over a cell of the way: where the way is a block high, too low for a body two high to swim through. None
     * when the way fits it, or no air is reached.
     */
    static Optional<BlockPos> lowGapToAir(ServerWorld world, BlockPos feet) {
        var from = new java.util.HashMap<Long, BlockPos>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        queue.add(feet.toImmutable());
        from.put(feet.asLong(), feet.toImmutable());
        while (!queue.isEmpty() && from.size() < 4_000) {
            BlockPos cell = queue.poll();
            BlockPos up = cell.up();
            var overhead = world.getBlockState(up);
            if (!cell.equals(feet) && overhead.getFluidState().isEmpty() && overhead.getCollisionShape(world, up).isEmpty()) {
                var way = new java.util.ArrayList<BlockPos>();
                for (BlockPos at = cell; !at.equals(feet); at = from.get(at.asLong())) way.add(at);
                java.util.Collections.reverse(way);
                for (BlockPos at : way) {
                    BlockPos head = at.up();
                    var state = world.getBlockState(head);
                    if (state.getFluidState().isEmpty() && !state.getCollisionShape(world, head).isEmpty()) return Optional.of(head);
                }
                return Optional.empty();
            }
            for (Direction way : List.of(Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN)) {
                BlockPos next = cell.offset(way);
                if (Math.abs(next.getX() - feet.getX()) > 24 || Math.abs(next.getZ() - feet.getZ()) > 24
                        || next.getY() > feet.getY() + 48 || next.getY() < feet.getY() - 4 || from.containsKey(next.asLong())) continue;
                var state = world.getBlockState(next);
                if (state.getFluidState().isIn(FluidTags.WATER) && state.getCollisionShape(world, next).isEmpty()) {
                    from.put(next.asLong(), cell);
                    queue.add(next);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Wood wanted, breath to spare and a log in reach from where it swims: that log, cut from the water. Sent ashore first
     * each time, it was back in the water for the log at the next step: in the live pair on `00e98f5` Echo, the only tree
     * it knew of standing in a lake, swam to dry ground and back for twenty minutes (F-25c4as).
     */
    private Optional<Task> chopFromTheWater(NativePlayerBody body) {
        var player = body.entity();
        if (stage != PortalRunPlanner.Stage.WOOD || player.getAir() < player.getMaxAir() * 2 / 3) return Optional.empty();
        return gather(body, WorldKnowledge.Kind.LOG, 5, "logs", false).filter(PortalRunCampaign::gathering);
    }

    /**
     * A bucket the plan wants filled with water, breath to spare and a source in reach from where it swims: filled there,
     * treading water, as a player does. Sent ashore first each time, it was back in the water for the source at the next
     * step: in E-40's iteration 8 (`e40a8-aed3e82`) on 303 Sol, at a lake whose gravel beach dropped into deep water,
     * chose the fill 255 times in four game minutes, began it 13 and had each cancelled for air, and filled nothing
     * (F-25c4bq).
     */
    private Optional<Task> fillFromTheWater(NativePlayerBody body, List<PortalRunPlanner.Step> steps) {
        var player = body.entity();
        if (player.getAir() < player.getMaxAir() * 2 / 3 || obsidianSite != null || generatorPlan != null) return Optional.empty();
        if (player.getInventory().count(Items.BUCKET) == 0 || player.getInventory().count(Items.WATER_BUCKET) > 0) return Optional.empty();
        if (steps.stream().noneMatch(step -> step.action() == PortalRunPlanner.Action.FILL_WATER)) return Optional.empty();
        return fillWater(body).filter(PortalRunCampaign::fillingBucket);
    }

    /** A goal task taking the player up out of deep water, which the runtime's drowning check leaves to finish. */
    /**
     * A task that takes the player out of the water, or settles a boat: swimming up or ashore, into a boat, or out of
     * one at a shore and the boat broken to take back (staged End run 10's launch from the water was cancelled as a task
     * that would not take it out).
     */
    static boolean surfacing(Task task) {
        return task != null && (task.label().startsWith("Get out of the water") || "native_boat".equals(task.skill()));
    }

    /**
     * Standing on the bottom in water up to its head, its eyes over a current's low surface: not afloat, but in the water
     * all the same. Bobbing there between the bottom and afloat, it was given work on the bottom and sent ashore afloat by
     * turns: on 606 in E-40's iteration 11 Kindred, in a flowing channel two deep, took walks on into the cave from its
     * bottom and was sent out of the water at the next bob, again and again (F-25c4cf).
     */
    static boolean wadingTwoDeep(net.minecraft.server.network.ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        return player.isTouchingWater() && world.getFluidState(feet).isIn(net.minecraft.registry.tag.FluidTags.WATER)
                && world.getFluidState(feet.up()).isIn(net.minecraft.registry.tag.FluidTags.WATER);
    }

    /** Water in any of the eight cells round {@code feet}, at its feet or its head: where a body standing there can touch it. */
    static boolean waterRound(net.minecraft.world.World world, BlockPos feet) {
        for (int dy = 0; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if ((dx != 0 || dz != 0) && world.getFluidState(feet.add(dx, dy, dz)).isIn(net.minecraft.registry.tag.FluidTags.WATER)) return true;
        }
        return false;
    }

    /** A step of a climb: the cells cleared for a staircase step up, or the step itself. */
    static boolean climbingOut(Task task) {
        return task != null && task.label().toLowerCase(java.util.Locale.ROOT).startsWith("climb");
    }

    /** A block of what it gathers broken where it stands or swims: a log, an ore ({@link #gather}'s "Mine ... at"). */
    static boolean gathering(Task task) {
        return task != null && "native_break".equals(task.skill()) && task.label().startsWith("Mine ");
    }

    /** A bucket filled with water where it stands or swims ({@link #fillWater}'s "Fill a bucket at"). */
    static boolean fillingBucket(Task task) {
        return task != null && "native_bucket".equals(task.skill()) && task.label().startsWith("Fill a bucket at ");
    }

    /**
     * The shortest drop off the edge within two blocks, at most twelve blocks: onto solid ground if the player keeps
     * at least ten health after vanilla fall damage, or into water, which takes no fall damage; never onto lava or fire.
     */
    /** When its line for a jump down refused for the piglins it sees was last said: at most once a second (F-25c6p1). */
    private long piglinJumpSaid = Long.MIN_VALUE / 2;

    private Optional<Task> jumpDown(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        var navigator = new NativeNavigator(world);
        // With a water bucket ready the fall is broken (E-07d): deeper drops, and no health spent on them.
        boolean clutch = NativeNavigator.clutchReady(player);
        // Stranded through three spells of no progress, whole and fed, with every way off a fall too deep to take lightly
        // and no water to break it: the shortest fall onto clear ground that leaves it six health or more, rather than wait
        // for ever. On 505 in E-40's iteration 15 (`e40a15-dbf4e5c`) Echo's stair down for iron came out on a ledge high in
        // a cavern's wall, an aquifer behind the wall: every step down was over the drop, every step up into the water, no
        // walk back the way it came, and the cavern's floor fifteen below. It waited there "for a feasible step" through 20
        // stuck spells, until a zombie's blows put it down into the cavern at night, where it died (F-25c4cp).
        boolean longStranded = !clutch && stuckLevel >= 3 && player.getHealth() >= player.getMaxHealth()
                && player.getHungerManager().getFoodLevel() >= 18;
        int deepest = clutch ? NativeNavigator.MAX_CLUTCH_DROP : longStranded ? 17 : 12;
        BlockPos feet = player.getBlockPos();
        BlockPos best = null;
        int bestDrop = Integer.MAX_VALUE;
        // Never down within the follow range of a piglin it sees while it wears no gold, shield or no shield (F-25c6p1):
        // in e40c11's seed 202 Sol, held from the fortress by the piglins, planned its jump down toward them. Only piglins it
        // perceives; with gold worn, none, and today's rule stands.
        List<double[]> piglins = world.getRegistryKey() == net.minecraft.world.World.NETHER ? StrongholdLeg.piglinsPerceivedNoGold(player) : List.of();
        int byPiglin = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            BlockPos edge = feet.add(dx, 0, dz);
            if ((dx == 0 && dz == 0) || !navigator.clear(edge) || navigator.standable(edge)) continue;
            for (int k = 1; k <= Math.max(24, deepest); k++) {
                BlockPos landing = edge.down(k);
                if (navigator.swimmable(landing)) {
                    // Water level with the floor it stands on is no drop: it would only wade in off the shore, and the swim
                    // out of the water takes it straight back to where it stood (F-25c4w: Echo, in a pocket it dug beside an
                    // underground lake in the live pair on 458d192, did that 107 times in twelve minutes).
                    if (k >= 2 && k <= 12 && k < bestDrop && !blocked(landing)) { bestDrop = k; best = landing; }
                    break;
                }
                if (!navigator.passable(landing)) break; // Lava and fire are not passable either.
                if (navigator.standable(landing)) {
                    boolean affordable = k <= deepest && (clutch && k > 12 || player.getHealth() - Math.max(0, k - 3) >= (k > 12 ? 6 : 10));
                    // Never down beside lava, nor in the Nether below the shore of its lava sea: a knock or a slip on
                    // landing ends in it (staged End run 7 jumped down twice there and a hoglin knocked it in).
                    boolean safe = !lavaAround(world, landing, 3) && (world.getRegistryKey() != net.minecraft.world.World.NETHER || landing.getY() >= StrongholdLeg.NETHER_FLOOR);
                    boolean byOne = affordable && safe && k > NativeNavigator.MAX_SAFE_DROP && !piglins.isEmpty()
                            && StrongholdLeg.landingByPiglin(new double[] {landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5}, piglins);
                    if (byOne) byPiglin++;
                    if (affordable && safe && !byOne && k > NativeNavigator.MAX_SAFE_DROP && k < bestDrop && !blocked(landing)) { bestDrop = k; best = landing; }
                    break;
                }
            }
        }
        if (byPiglin > 0 && best == null && world.getTime() - piglinJumpSaid >= 20) {
            piglinJumpSaid = world.getTime();
            KindredMod.LOGGER.info("{} F-25c6p1: no jump down, {} landing(s) within the reach of a piglin it sees, no gold worn, at {}",
                    player.getName().getString(), byPiglin, feet.toShortString());
        }
        if (best == null) return Optional.empty();
        // Not down among mobs without a shield: a player listens before dropping into a cave (live run 52 jumped in
        // beside a creeper).
        BlockPos landing = best;
        // Stranded there through two spells of no progress, fit and armed, it goes down among mobs it can face rather
        // than wait for ever, though never with a creeper by the landing. On 505 in E-40's iteration 11 (`e40a11-744c636`)
        // Sol, its stair down for lava left on a single block over a spire in a cave 40 deep, every way off it a drop of 16
        // blocks or more, its water bucket at hand, waited there "for a feasible step" for the last 61 minutes of the run,
        // 21 stuck spells (F-25c4ca).
        boolean stranded = stuckLevel >= 2 && player.getHealth() >= 14 && armed(player);
        // A long fall with nothing to break it lands it hurt: never among mobs, shield or no shield (F-25c4cp).
        boolean hurtLanding = !clutch && bestDrop > 12;
        Vec3d landed = Vec3d.ofBottomCenter(landing);
        if ((hurtLanding || !shielded(player)) && !Threats.in(world, new Box(landing).expand(12, 6, 12),
                mob -> mob.isAlive() && !(mob instanceof EndermanEntity)
                        && (hurtLanding || !stranded || mob instanceof CreeperEntity && mob.squaredDistanceTo(landed) < 8 * 8), player, "jump down").isEmpty()) return Optional.empty();
        return Optional.of(new Task("native_goto", coords(best, Map.of("range", "0.8", "partial", "false",
                "drop", String.valueOf(Math.min(deepest, bestDrop)))), clutch && bestDrop > 12 ? "Jump down from the ledge and break the fall with water" : "Jump down from the ledge"));
    }

    /**
     * Lava within six blocks across and three down of {@code feet}, or level with it: where any frame site it could choose
     * would have lava within three blocks of it, which no site may ({@code lavaNear}). Loaded ground only.
     */
    private static boolean lavaAtOrBelow(ServerWorld world, BlockPos feet) {
        for (int dy = -3; dy <= 0; dy++) for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            BlockPos at = feet.add(dx, dy, dz);
            if (world.isChunkLoaded(at) && world.getFluidState(at).isIn(FluidTags.LAVA)) return true;
        }
        return false;
    }

    /** Lava within {@code radius} blocks across and two down of {@code feet}, loaded ground only. */
    private static boolean lavaAround(ServerWorld world, BlockPos feet, int radius) {
        for (int dy = -2; dy <= 1; dy++) for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            BlockPos at = feet.add(dx, dy, dz);
            if (world.isChunkLoaded(at) && world.getFluidState(at).isIn(FluidTags.LAVA)) return true;
        }
        return false;
    }

    /** Stone, dirt and odds and ends the route never needs, beyond a small keep; cobblestone-like blocks keep 64. */
    private static final Set<Item> JUNK = Set.of(Items.ANDESITE, Items.GRANITE, Items.DIORITE, Items.TUFF, Items.CALCITE,
            Items.DRIPSTONE_BLOCK, Items.DIRT, Items.COARSE_DIRT, Items.ROOTED_DIRT, Items.SAND, Items.RED_SAND, Items.SANDSTONE,
            Items.RAW_COPPER, Items.ROTTEN_FLESH, Items.BONE, Items.ARROW, Items.SPIDER_EYE, Items.POISONOUS_POTATO,
            Items.FEATHER, Items.SMOOTH_BASALT, Items.WHEAT_SEEDS);

    /**
     * Surplus dropped, by its item: where and when, and how many it held after (F-25c4bi). In a shelter a block wide the
     * toss falls back at its feet and is picked up again once its pickup delay is over.
     */
    private final Map<Item, long[]> droppedSurplus = new HashMap<>();

    /**
     * A full inventory cannot take crafted tools or a diamond; drop surplus where the player stands, as a person
     * would. Items dropped stay in the world. A drop that came straight back, picked up again where it fell, is not
     * thrown again from about there for a minute: in a sealed night shelter on 20261030 in E-40's iteration 6
     * (`e40a6-cb4a545`) Sol threw the same stack of cobbled deepslate at the wall and picked it up again 607 times,
     * nine stuck spells, where it had only to wait for daylight (F-25c4bi).
     */
    private Optional<Task> makeRoom(ServerPlayerEntity player) {
        return makeRoom(player, 3, 64, "");
    }

    /** Rotten flesh kept under the food floor (F-25c4ej). */
    private static final int FLESH_KEPT = 4;

    private long fleshSaidAt = Long.MIN_VALUE / 2;

    /** Rotten flesh kept that would have been surplus, said at most every 200 ticks (F-25c4ej). */
    private void fleshKeptSaid(ServerPlayerEntity player, int held, int surplus) {
        if (lastTick - fleshSaidAt < 200) return;
        fleshSaidAt = lastTick;
        KindredMod.LOGGER.info("{} keeps rotten flesh, short of food: {} of {} surplus (F-25c4ej)", player.getName().getString(), Math.max(0, surplus), held);
    }

    /** Stone-like blocks kept when room is made for a craft: a furnace's eight and a stone pickaxe's three, and to spare. */
    private static final int ROOM_STONE_KEEP = 16;

    /**
     * Room for a craft's result, the plan's step when the craft would find none (F-25c4dn): one drop of surplus, as
     * {@link #makeRoom(ServerPlayerEntity)} chooses it, with one slot wanted rather than three and stone kept down to
     * {@value #ROOM_STONE_KEEP}, enough for the stone crafts; the drop that came straight back is not thrown again, as
     * there. Nothing to drop, nothing offered: the plan's next step has its turn, and the craft is not offered meanwhile.
     * Its drop is remembered as thrown once it is done, not when it is offered: offered and not yet dispatched, it was
     * marked thrown, the next stack too on the next look, and with nothing left to offer the plan fell to its next step
     * and climbed (the fixture, 1 run of 3 before this). The inventory-full drop keeps its own rule.
     *
     * <p>For a craft, with none of that to throw, a whole stack of anything it holds {@value #ROOM_STACK_KEEP} more of goes,
     * but for food, what the queue wants and what is {@link #valuable} (F-25c4dn1). Only a whole one: part of a stack thrown
     * frees no slot. The list of junk named what had been seen to fill a pack: on e40c12r's 404 Sol held 17 stacks of clay
     * balls, not on it, and with wood for a crafting table in hand stood six spells without one.
     */
    private Optional<Task> makeRoomFor(ServerPlayerEntity player, String item) {
        return makeRoom(player, 1, ROOM_STONE_KEEP, " to make room for " + item.replace('_', ' '));
    }

    /** Of any one item, what room made for a craft leaves: a full stack (F-25c4dn1). */
    private static final int ROOM_STACK_KEEP = 64;

    /** Ores, ingots, gems and coal, redstone's parts, and the Nether's and the End's, as the chest sort has them (F-25c4dn1). */
    private static boolean valuable(ItemStack stack) {
        return switch (dev.kindred.core.logistics.ChestOrganizationPolicy.classifyItem(Registries.ITEM.getId(stack.getItem()).toString())) {
            case ORES_AND_VALUABLES, REDSTONE_AND_RAILS, NETHER_AND_END -> true;
            default -> false;
        };
    }

    /** The room drop offered last, and what it records as thrown once done (F-25c4dn): its task, its item, its record. */
    private Task roomDrop;
    /** When it last said it drops what is over a stack, in its own ticks (F-25c4dn1, log only). */
    private long overAStackSaidAt = Long.MIN_VALUE / 2;
    private Item roomDropItem;
    private long[] roomDropRecord;

    /** A room drop done: thrown now, for the rule against throwing again what came straight back. */
    private void roomDropEnded(Task task, boolean completed) {
        if (task == null || !task.equals(roomDrop)) return;
        if (completed) droppedSurplus.put(roomDropItem, new long[] {lastTick, roomDropRecord[1], roomDropRecord[2]});
        roomDrop = null;
    }

    private Optional<Task> makeRoom(ServerPlayerEntity player, int wantFree, int stoneKeep, String forWhat) {
        var inventory = player.getInventory();
        BlockPos feet = player.getBlockPos();
        droppedSurplus.values().removeIf(d -> lastTick - d[0] > 1200);
        int free = 0, stoneTotal = 0, gravelTotal = 0;
        for (int s = 0; s < 36; s++) {
            ItemStack stack = inventory.getStack(s);
            if (stack.isEmpty()) free++;
            else if (stoneLike(stack)) stoneTotal += stack.getCount();
            else if (stack.isOf(Items.GRAVEL)) gravelTotal += stack.getCount();
        }
        if (free >= wantFree) return Optional.empty();
        // The biggest surplus stack goes first, so a few drops clear real room.
        int bestSlot = -1, bestCount = 0, overSlot = -1, overCount = 0;
        for (int s = 0; s < 36; s++) {
            ItemStack stack = inventory.getStack(s);
            if (stack.isEmpty()) continue;
            // Under the food floor, a few pieces of rotten flesh are kept, to eat as a last resort (F-25c4ej).
            int surplus = stack.isOf(Items.ROTTEN_FLESH) && foodPoints(player) < FoodStock.LOW
                    ? Math.min(stack.getCount(), ItemMoves.count(inventory, Items.ROTTEN_FLESH) - FLESH_KEPT)
                    : JUNK.contains(stack.getItem()) && !wanted.contains(stack.getItem()) ? stack.getCount()
                    : stoneLike(stack) ? Math.min(stack.getCount(), stoneTotal - stoneKeep)
                    : stack.isOf(Items.GRAVEL) ? Math.min(stack.getCount(), gravelTotal - 8) : 0;
            boolean over = surplus <= 0 && !forWhat.isEmpty() && ItemMoves.count(inventory, stack.getItem()) - stack.getCount() >= ROOM_STACK_KEEP
                    && !wanted.contains(stack.getItem()) && !stack.contains(net.minecraft.component.DataComponentTypes.FOOD) && !valuable(stack);
            if (stack.isOf(Items.ROTTEN_FLESH) && !wanted.contains(Items.ROTTEN_FLESH) && surplus != stack.getCount()) fleshKeptSaid(player, stack.getCount(), surplus);
            long[] dropped = droppedSurplus.get(stack.getItem());
            // It came back; or it is not yet known whether it will: thrown a moment ago, it lies at its feet until its
            // pickup delay is over, and another stack of it thrown meanwhile came back too (F-25c4bi's first runs).
            if (dropped != null && BlockPos.fromLong(dropped[1]).getSquaredDistance(feet) <= 3 * 3
                    && (ItemMoves.count(inventory, stack.getItem()) > dropped[2] || lastTick - dropped[0] < 100)) {
                surplus = 0;
                over = false;
            }
            if (surplus > bestCount) { bestCount = surplus; bestSlot = s; }
            if (over && stack.getCount() > overCount) { overCount = stack.getCount(); overSlot = s; }
        }
        boolean bestOver = bestSlot < 0 && overSlot >= 0;
        if (bestOver) {
            bestSlot = overSlot;
            bestCount = overCount;
        }
        if (bestSlot < 0) return Optional.empty();
        if (bestOver && lastTick - overAStackSaidAt >= 200) {
            overAStackSaidAt = lastTick;
            KindredMod.LOGGER.info("{} drops {} of its {} {}{}: more than a stack of it (F-25c4dn1)", player.getName().getString(), bestCount,
                    ItemMoves.count(inventory, inventory.getStack(bestSlot).getItem()), Registries.ITEM.getId(inventory.getStack(bestSlot).getItem()).getPath(), forWhat);
        }
        Item item = inventory.getStack(bestSlot).getItem();
        long[] record = {lastTick, feet.asLong(), ItemMoves.count(inventory, item) - bestCount};
        var drop = new Task("native_discard", Map.of("slot", String.valueOf(bestSlot), "count", String.valueOf(bestCount)),
                "Drop surplus " + Registries.ITEM.getId(inventory.getStack(bestSlot).getItem()).getPath().replace('_', ' ') + forWhat);
        if (forWhat.isEmpty()) droppedSurplus.put(item, record);
        else {
            roomDrop = drop;
            roomDropItem = item;
            roomDropRecord = record;
        }
        return Optional.of(drop);
    }

    private static boolean stoneLike(ItemStack stack) {
        return stack.isIn(ItemTags.STONE_TOOL_MATERIALS) || stack.isOf(Items.COBBLESTONE);
    }

    private Optional<Task> pickUpWorkstation(NativePlayerBody body, PortalRunSnapshot s) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (s.craftingTables() == 0 && !tableHeldFor(body)) {
            // Its own table, just used: whatever was set aside around here, this is in reach (live run 57 left one in
            // a branch tunnel where an earlier target had failed, and later lost its last pickaxe with no table).
            BlockPos feet = player.getBlockPos();
            var table = knowledge.nearest(world, WorldKnowledge.Kind.CRAFTING_TABLE, feet,
                    p -> p.getSquaredDistance(feet) <= 36 && ownWorkstations.contains(p.asLong()));
            if (table.isPresent() && breakableNow(body, table.get())) return Optional.of(breakAt(table.get(), "Pick up the crafting table"));
        }
        if (s.furnaces() == 0 && ItemMoves.count(player.getInventory(), Items.RAW_IRON) == 0) {
            var furnace = nearestWorkstation(player, Blocks.FURNACE, 6);
            if (furnace.isPresent() && world.getBlockEntity(furnace.get()) instanceof AbstractFurnaceBlockEntity block && block.isEmpty()
                    && breakableNow(body, furnace.get())) {
                return Optional.of(breakAt(furnace.get(), "Pick up the furnace"));
            }
        }
        return Optional.empty();
    }

    private Optional<Task> recoverDrops(ServerPlayerEntity player, long tick) {
        if (dropSite == null) return Optional.empty();
        var world = player.getServerWorld();
        if (tick > dropSiteUntil || !world.isChunkLoaded(dropSite) || player.getBlockPos().getSquaredDistance(dropSite) > 140 * 140) {
            dropSite = null;
            return Optional.empty();
        }
        var drops = world.getEntitiesByClass(ItemEntity.class, new Box(dropSite).expand(8),
                drop -> drop.isAlive() && !drop.isInLava() && !unreachedDrops.contains(drop.getBlockPos().asLong()));
        if (drops.isEmpty()) {
            dropSite = null;
            return Optional.empty();
        }
        ItemEntity nearest = drops.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElseThrow();
        if (watched(world, nearest)) return Optional.empty(); // It waits for the mob to go, the site kept meanwhile.
        return Optional.of(go(nearest.getBlockPos(), 0.8, true, "Recover dropped items near " + dropSite.toShortString()));
    }

    /**
     * At night, a walk back to the nearest piece of its own kit (armour or a pickaxe) dropped at its last death, before the
     * night's shelter, only when that piece lies within {@value #KIT_WALK_MOST} blocks of it, {@value #KIT_WALKS_LEFT} such
     * walks fit in what is left of its life on the ground, and no hostile within {@value #KIT_HOSTILE_SIGHT} of it or of the
     * kit is in its sight or has the kit in sight. Its own: what lies round the spot the campaign marked at its own death,
     * as {@link #recoverDrops} goes back for. Otherwise empty, and the night goes on as before. Labelled "Recover", so a walk
     * that ends short passes that drop over, as {@link #recoverDrops}'s do.
     */
    private Optional<Task> kitBeforeNight(ServerPlayerEntity player, long tick) {
        if (dropSite == null || tick > dropSiteUntil) return Optional.empty();
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(dropSite)) return Optional.empty();
        var kit = world.getEntitiesByClass(ItemEntity.class, new Box(dropSite).expand(8), drop -> drop.isAlive() && !drop.isInLava()
                && !unreachedDrops.contains(drop.getBlockPos().asLong()) && kitPiece(drop.getStack()));
        if (kit.isEmpty()) return Optional.empty();
        ItemEntity nearest = kit.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElseThrow();
        double blocks = Math.sqrt(player.squaredDistanceTo(nearest));
        if (blocks > KIT_WALK_MOST) return Optional.empty();
        if ((DROP_LIFE - nearest.getItemAge()) < KIT_WALKS_LEFT * KIT_TICKS_A_BLOCK * Math.max(1, blocks)) return Optional.empty();
        Box round = player.getBoundingBox().union(nearest.getBoundingBox()).expand(KIT_HOSTILE_SIGHT, 8, KIT_HOSTILE_SIGHT);
        if (!Threats.in(world, round, mob -> mob.isAlive() && (player.canSee(mob) || mob.canSee(nearest)), player, "kit").isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(go(nearest.getBlockPos(), 0.8, true, "Recover its kit before the night near " + dropSite.toShortString()));
    }

    /** A piece of kit worth a walk at night: armour, or a pickaxe. */
    static boolean kitPiece(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.item.ArmorItem || stack.isIn(ItemTags.PICKAXES);
    }

    /**
     * After a mob kill, whether a hostile mob has this drop of its in sight, as whatever killed it stands over them:
     * neither it nor anything round it is gone back for meanwhile. Mobs in caves behind the rock do not count; a fixture
     * by caves at Y=-60 had two dozen within twelve blocks of its drops.
     */
    private boolean watched(ServerWorld world, ItemEntity drop) {
        return dropsGuarded && dropSite != null && drop.getBlockPos().getSquaredDistance(dropSite) <= 12 * 12
                && !Threats.in(world, new Box(dropSite).expand(16, 8, 16), mob -> mob.isAlive() && mob.canSee(drop)).isEmpty();
    }

    private String stageLabel(PortalRunPlanner.Stage stage) {
        // On the way to the End, every line names the leg's stage, not the portal's.
        if (legLabel != null) return legLabel;
        String name = stage.name().toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    PortalRunSnapshot snapshot(NativePlayerBody body) {
        var player = body.entity();
        var inventory = player.getInventory();
        int logs = 0, planks = 0, sticks = 0, cobble = 0, coal = 0, rawIron = 0, iron = 0, diamonds = 0, flint = 0, gravel = 0,
                obsidian = 0, buckets = 0, lavaBuckets = 0, water = 0, fns = 0, tables = 0, furnaces = 0, saplings = 0, food = 0, pick = 0, pickaxes = 0, sword = 0,
                chest = 0, shields = 0, rawMeat = 0;
        for (ItemStack worn : player.getArmorItems()) {
            if (!worn.isEmpty() && Registries.ITEM.getId(worn.getItem()).getPath().endsWith("_chestplate")) chest = Math.max(chest, tier(worn.getItem()));
        }
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            int n = stack.getCount();
            Item item = stack.getItem();
            if (stack.isIn(ItemTags.LOGS)) logs += n;
            else if (stack.isIn(ItemTags.PLANKS)) planks += n;
            else if (item == Items.STICK) sticks += n;
            else if (stack.isIn(ItemTags.STONE_TOOL_MATERIALS) || item == Items.COBBLESTONE) cobble += n;
            else if (item == Items.COAL || item == Items.CHARCOAL) coal += n;
            else if (item == Items.RAW_IRON) rawIron += n;
            else if (item == Items.IRON_INGOT) iron += n;
            else if (item == Items.DIAMOND) diamonds += n;
            else if (item == Items.FLINT) flint += n;
            else if (item == Items.GRAVEL) gravel += n;
            else if (item == Items.OBSIDIAN) obsidian += n;
            else if (item == Items.BUCKET) buckets += n;
            else if (item == Items.LAVA_BUCKET) {
                buckets += n; // Lava carried to a cast or a generator empties into it.
                lavaBuckets += n;
            }
            else if (item == Items.WATER_BUCKET) water += n;
            else if (item == Items.FLINT_AND_STEEL) fns += n;
            else if (item == Items.CRAFTING_TABLE) tables += n;
            else if (item == Items.FURNACE) furnaces += n;
            else if (item == Items.SHIELD) shields += n; // The inventory's last slot is the off hand.
            else if (stack.isIn(ItemTags.SAPLINGS)) saplings += n;
            if (stack.contains(DataComponentTypes.FOOD) && safeFood(stack)) food += n;
            if (RAW_MEAT.contains(item)) rawMeat += n;
            pick = Math.max(pick, stack.isIn(ItemTags.PICKAXES) ? tier(item) : 0);
            if (stack.isIn(ItemTags.PICKAXES) && tier(item) >= 2) pickaxes += n;
            sword = Math.max(sword, stack.isIn(ItemTags.SWORDS) ? tier(item) : 0);
            if (Registries.ITEM.getId(item).getPath().endsWith("_chestplate")) chest = Math.max(chest, tier(item));
        }
        BlockPos feet = player.getBlockPos();
        boolean tableNearby = nearestWorkstation(player, Blocks.CRAFTING_TABLE, 16).isPresent();
        Optional<BlockPos> furnacePos = nearestWorkstation(player, Blocks.FURNACE, 16);
        boolean furnaceSmelting = false, furnaceCooking = false;
        int furnaceOutput = 0;
        if (furnacePos.isPresent() && player.getServerWorld().getBlockEntity(furnacePos.get()) instanceof AbstractFurnaceBlockEntity furnace) {
            // Smelting only while it burns or has fuel waiting; input left in a cold, empty furnace needs fuel.
            boolean lit = player.getServerWorld().getBlockState(furnacePos.get()).get(net.minecraft.block.AbstractFurnaceBlock.LIT);
            furnaceSmelting = !furnace.getStack(0).isEmpty() && (lit || !furnace.getStack(1).isEmpty());
            furnaceOutput = furnace.getStack(2).getCount();
            if (furnace.getStack(0).isOf(Items.RAW_IRON)) rawIron += furnace.getStack(0).getCount();
            if (furnace.getStack(2).isOf(Items.IRON_INGOT)) iron += furnace.getStack(2).getCount();
            if (furnace.getStack(2).isOf(Items.CHARCOAL)) coal += furnace.getStack(2).getCount(); // As the planner counts it.
            furnaceCooking = furnaceSmelting && RAW_MEAT.contains(furnace.getStack(0).getItem());
        }
        // Obsidian already set into the frame still counts toward the ten. The site is in the Overworld: from another
        // dimension the same coordinates are somewhere else entirely.
        boolean siteHere = portalSite != null && player.getServerWorld().getRegistryKey() == net.minecraft.world.World.OVERWORLD;
        int cornersPlaced = 0;
        if (siteHere) {
            obsidian += frameObsidian(player.getServerWorld(), portalSite);
            // Placed corners count toward the four too, but apart from the cobblestone carried: they make no tool. Counted
            // in with it, a player back from a death with its frame begun set out to make a stone pickaxe from them, and
            // its table refused it (F-25c4ci: Kindred on 8675309, 52 times).
            cornersPlaced = frameCorners(player.getServerWorld(), portalSite);
        }
        boolean framed = siteHere && portalComplete(player.getServerWorld(), portalSite);
        boolean lit = siteHere && player.getServerWorld().getBlockState(portalSite.at(1, 1)).isOf(Blocks.NETHER_PORTAL);
        // Room for a craft's result (F-25c4dn): the empty slots of the main inventory, where the craft puts what it makes,
        // and the kinds of which a stack carried has room for more. The craft's own check (planCraft) refuses without it.
        int freeSlots = 0;
        var roomyStacks = new java.util.HashSet<String>();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) freeSlots++;
            else if (stack.getCount() < stack.getMaxCount()) {
                roomyStacks.add(Registries.ITEM.getId(stack.getItem()).getPath());
                if (stack.isIn(ItemTags.PLANKS)) roomyStacks.add("planks");
            }
        }
        return new PortalRunSnapshot(logs, planks, sticks, cobble, coal, rawIron, iron, diamonds, flint, gravel, obsidian, buckets, lavaBuckets,
                water, fns, tables, furnaces, saplings, food, pick, pickaxes, sword, chest, shields, tableNearby, furnacePos.isPresent(), furnaceSmelting, furnaceOutput,
                player.getHungerManager().getFoodLevel(), framed, lit, rawMeat, furnaceCooking, cornersPlaced, freeSlots, roomyStacks, foodPoints(player));
    }

    /** The furnace the snapshot reads holds finished iron: its output counts whatever is in the slot, charcoal too (F-25c6k7b). */
    boolean ironFinishedNear(ServerPlayerEntity player) {
        return nearestWorkstation(player, Blocks.FURNACE, 16).map(at -> player.getServerWorld().getBlockEntity(at))
                .filter(entity -> entity instanceof AbstractFurnaceBlockEntity furnace && furnace.getStack(2).isOf(Items.IRON_INGOT)).isPresent();
    }

    /** Raw meat and fish a furnace cooks into food that fills more than twice as much. */
    private static final java.util.Set<Item> RAW_MEAT = java.util.Set.of(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON,
            Items.RABBIT, Items.COD, Items.SALMON);

    /**
     * The first stack of raw meat carried into its own furnace, as much of it as the fuel it burns (the most-preferred
     * fuel carried, as the furnace is loaded with) will cook, so none is left in a cold furnace.
     */
    private Optional<Task> cook(NativePlayerBody body) {
        var inventory = body.entity().getInventory();
        ItemStack meat = ItemStack.EMPTY, fuel = ItemStack.EMPTY;
        int fuelScore = -1;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (meat.isEmpty() && RAW_MEAT.contains(stack.getItem())) meat = stack;
            if (NativePlayerBody.isSafeAutonomousFuel(stack) && !RAW_MEAT.contains(stack.getItem())
                    && NativePlayerBody.fuelPriorityScore(stack) > fuelScore) {
                fuelScore = NativePlayerBody.fuelPriorityScore(stack);
                fuel = stack;
            }
        }
        if (meat.isEmpty() || fuel.isEmpty()) return Optional.empty();
        int count = Math.min(meat.getCount(), NativePlayerBody.itemsSmelted(fuel));
        if (count <= 0) return Optional.empty();
        return smeltItem(body, meat.getItem(), count, "Cook " + count + " " + Registries.ITEM.getId(meat.getItem()).getPath().replace('_', ' '));
    }

    /** The food it holds, as the snapshot counts it ({@link #safeFood}), by item: "3 bread, 1 cooked beef", or "none" (F-25c6j). */
    static String foodHeld(ServerPlayerEntity player) {
        var counts = new java.util.LinkedHashMap<String, Integer>();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty() || !stack.contains(DataComponentTypes.FOOD) || !safeFood(stack)) continue;
            counts.merge(Registries.ITEM.getId(stack.getItem()).getPath().replace('_', ' '), stack.getCount(), Integer::sum);
        }
        if (counts.isEmpty()) return "none";
        return String.join(", ", counts.entrySet().stream().map(e -> e.getValue() + " " + e.getKey()).toList());
    }

    private static boolean safeFood(ItemStack stack) {
        return !stack.isOf(Items.ROTTEN_FLESH) && !stack.isOf(Items.SPIDER_EYE) && !stack.isOf(Items.POISONOUS_POTATO)
                && !stack.isOf(Items.PUFFERFISH) && !stack.isOf(Items.CHICKEN) && !stack.isOf(Items.CHORUS_FRUIT);
    }

    static int tier(Item item) {
        String id = Registries.ITEM.getId(item).getPath();
        if (id.startsWith("netherite_")) return 5;
        if (id.startsWith("diamond_")) return 4;
        if (id.startsWith("iron_")) return 3;
        if (id.startsWith("stone_")) return 2;
        if (id.startsWith("wooden_") || id.startsWith("golden_")) return 1;
        return 0;
    }

    /** A crafting table to work at: one of its own within 16 blocks, or any within reach. */
    boolean tableNear(NativePlayerBody body) {
        return nearestWorkstation(body.entity(), Blocks.CRAFTING_TABLE, 16).isPresent() || body.findNearbyBlock(Blocks.CRAFTING_TABLE, 4.5).isPresent();
    }

    /** Craft at a crafting table: one close by, else one it carries set down, else one made from four planks. */
    Optional<Task> craftAtTable(NativePlayerBody body, String item) {
        Optional<Task> made = craft(body, item);
        if (made.isPresent()) return made;
        // What it holds makes it, or would with its logs as planks, before a table is set down for it (F-25c7a): on seed
        // 303 Sol, with the wool for a bed and logs but no planks, set its table down for the bed, could not make it
        // there, and "take workstations along" picked the table straight back up, 35 times in one stuck spell.
        String recipe = item.equals("planks") ? planksRecipe(body) : item.equals("boat") ? boatRecipe(body) : item;
        var makings = recipe == null ? dev.kindred.core.guide.Makings.Choice.NONE : body.makings(recipe);
        if (makings == dev.kindred.core.guide.Makings.Choice.PLANKS_FIRST) return craft(body, "planks");
        if (tableNear(body)) return made;
        if (makings == dev.kindred.core.guide.Makings.Choice.NONE) {
            long now = body.entity().getServerWorld().getTime();
            Long said = unmakeable.get("table:" + item);
            if (said == null || now - said >= 1_200) {
                unmakeable.put("table:" + item, now);
                KindredMod.LOGGER.info("{} sets no table down for {}: not the makings", body.entity().getName().getString(), item);
            }
            return Optional.empty();
        }
        if (body.entity().getInventory().count(Items.CRAFTING_TABLE) > 0) {
            // Set down for this craft: kept down for it while what it holds still makes it (pickUpWorkstation).
            tableFor = recipe;
            tableForUntil = lastTick + TABLE_FOR_TICKS;
            return placeTable(body);
        }
        return craft(body, "crafting_table");
    }

    /**
     * The recipe its table was last set down for, and until when that table is kept down for it (F-25c7a). On e40a21's
     * 20261030 Sol (80040) the table went down for a white bed it had the makings of, and on the next pass "take
     * workstations along", which comes before what is taken on the way, picked it up before the bed was made: 37 times a
     * replay. Kept only while the makings are still held, so the hold ends with the craft, and never past
     * {@link #TABLE_FOR_TICKS}.
     */
    private String tableFor;
    private long tableForUntil;
    private static final long TABLE_FOR_TICKS = 400;

    /** Whether its table is still down for a craft it can make there now. */
    private boolean tableHeldFor(NativePlayerBody body) {
        if (tableFor == null) return false;
        if (lastTick > tableForUntil || body.makings(tableFor) != dev.kindred.core.guide.Makings.Choice.HELD) {
            tableFor = null;
            return false;
        }
        return true;
    }

    /** Set down a crafting table it carries. */
    Optional<Task> placeTable(NativePlayerBody body) {
        return placeTable(body, spot -> false);
    }

    /** As {@link #placeTable(NativePlayerBody)}, never at a spot {@code keepOff} names (its own wheat plot, M-01a1). */
    Optional<Task> placeTable(NativePlayerBody body, Predicate<BlockPos> keepOff) {
        return placeItem(body, Items.CRAFTING_TABLE, "Place a crafting table", keepOff);
    }

    private Optional<BlockPos> nearestWorkstation(ServerPlayerEntity player, net.minecraft.block.Block block, int radius) {
        var kind = block == Blocks.CRAFTING_TABLE ? WorldKnowledge.Kind.CRAFTING_TABLE : WorldKnowledge.Kind.FURNACE;
        BlockPos feet = player.getBlockPos();
        // One in reach is at hand, whatever walks failed round it: a table it had just put down inside the cells marked
        // after a walk beside it failed was not "nearby", so the plan sent it for logs to make another and the table was
        // picked straight back up, 113 times in one live run (B7's second pairs).
        return knowledge.nearest(player.getServerWorld(), kind, feet, p -> p.getSquaredDistance(feet) <= radius * radius
                && ownWorkstations.contains(p.asLong()) && (eyeDistance(player, p) <= 4.5 || !blocked(p) && !unreachable(p)));
    }

    // ------------------------------------------------------------------ steps

    Optional<Task> realize(PortalRunPlanner.Step step, PortalRunSnapshot s, NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        return switch (step.action()) {
            case DONE -> Optional.empty();
            case COLLECT_SMELTED -> nearestWorkstation(player, Blocks.FURNACE, 16).flatMap(f -> atWorkstation(player, f,
                    new Task("native_smelt", coords(f, Map.of("action", "extract")), "Take smelted iron")));
            // Out of food with no animal in sight, it fishes if it can (E-05); stocking up, it hunts only.
            case HUNT -> floorStep(step.why()) ? foodFloor(step, s, body)
                    : hunt(body).or(() -> s.edibleFood() == 0 ? fish(body) : Optional.empty());
            // Advised food first and none in sight: fish at water close by with its rod (E-05); else out to the surface by
            // day, then walk out and look. Not over the void: an island's animals are the ones on it. Not at night, when
            // the route's own steps leave it for daylight: for the End goal's food at its gate, it went up out of the
            // night's shelter to look and was dug in again (F-25c4bx).
            case SEEK_FOOD -> floorStep(step.why()) ? foodFloor(step, s, body) : fish(body).or(() -> !groundBelow(player) || night(player.getServerWorld()) ? Optional.<Task>empty()
                    : underground(player) || inPit(player) || climbHeld(player) ? wayUp(body, "Climb out to look for animals").map(this::heldClimb)
                    : explore(body, "animals"));
            // Advised wood first: a tree in sight, and nothing more; looking for one is the route's own step.
            case CUT_TREES -> gather(body, WorldKnowledge.Kind.LOG, 32, "logs");
            // Stocked for the run while a teammate builds the portal: it waits, looking about (E-40a, E-33a).
            case AWAIT_TEAM_PORTAL -> Optional.of(new Task("native_wait", Map.of("seconds", "4"), "Wait for the team's portal"));
            case GATHER_LOGS -> gather(body, WorldKnowledge.Kind.LOG, 64, "logs")
                    // In a hole it cannot step out of, open to the sky, climbing too, and on up to the top once begun: out from
                    // under the desert's sand by its own shaft, with sand still coming down beside it, it walked from the foot
                    // of the shaft into a pocket under the sand and stayed there (F-25c4ao).
                    .or(() -> underground(player) || stranded() || inPit(player) || climbHeld(player)
                            ? wayUp(body, "Climb toward the surface for logs").map(this::heldClimb)
                            // Not when already there: that walk ends where it starts, over and over. Home beyond one
                            // route's reach, a leg at a time: as one walk it was refused as it was made, and asked for
                            // again and again (in the live pair on 41f9de9 Echo's, nine times, with two stall lines;
                            // F-25c4ae).
                            .or(() -> home == null || home.getSquaredDistance(lastFeet) <= 4 * 4 ? Optional.empty()
                                    : Optional.of(go(home.getSquaredDistance(lastFeet) > LAVA_LEG * LAVA_LEG ? legToward(lastFeet, home, LAVA_LEG) : home,
                                            3, true, "Head back up toward home")))
                            : treesInView(body).or(() -> toldTrees(body)).or(() -> explore(body, "logs")));
            // Stone is everywhere below: take what is close, otherwise dig for it rather than walk to a far cave wall.
            // Over a sky island there is no stone below to dig for: only what is in sight, or the generator's.
            case GATHER_STONE -> mineGenerator(body).or(() -> generatorPlan != null ? buildGenerator(body) : Optional.<Task>empty())
                    .or(() -> gather(body, WorldKnowledge.Kind.STONE, groundBelow(player) ? 6 : PortalRunPlanner.ISLAND_REACH, "stone"))
                    .or(() -> groundBelow(player) ? digDown(body, player.getBlockY() - 6, "Dig for stone") : Optional.<Task>empty())
                    .or(() -> search(body, "stone"));
            case FILL_LAVA -> fillLava(body);
            case BUILD_GENERATOR -> buildGenerator(body);
            case PLANT_SAPLING -> plantSapling(body);
            case AWAIT_TREE -> awaitTree(body);
            case GATHER_SAPLINGS -> gatherSaplings(body);
            // Ore in view first, then caves it has seen, which show far more ore than a tunnel; digging comes last.
            case MINE_COAL -> gather(body, WorldKnowledge.Kind.COAL_ORE, oreRadius(player, 32), "coal ore").or(() -> gather(body, WorldKnowledge.Kind.LOG, 48, "logs for fuel"))
                    .or(() -> cave(body, "coal", depth(player, dev.kindred.core.customs.ServerCustoms.Ore.COAL))).or(this::lookAround)
                    // Coal is scarce deep down: climb toward where it is common before tunnelling for it.
                    .or(() -> player.getBlockY() < depth(player, dev.kindred.core.customs.ServerCustoms.Ore.COAL) - 12
                            ? climb(body, "Climb toward coal") : Optional.<Task>empty())
                    .or(() -> groundBelow(player) ? tunnel(body, "Tunnel for coal") : Optional.<Task>empty());
            // Ore it saw before, out of reach now, is gone back to before it is searched for again (F-30).
            case MINE_IRON -> gather(body, WorldKnowledge.Kind.IRON_ORE, oreRadius(player, 40), "iron ore")
                    .or(() -> lead(body, dev.kindred.core.atlas.Atlas.Resource.IRON, "iron ore"))
                    .or(() -> cave(body, "iron", depth(player, dev.kindred.core.customs.ServerCustoms.Ore.IRON))).or(this::lookAround)
                    .or(() -> descendOrTunnel(body, IRON_TOP, depth(player, dev.kindred.core.customs.ServerCustoms.Ore.IRON), "iron"));
            case MINE_DIAMOND -> gather(body, WorldKnowledge.Kind.DIAMOND_ORE, oreRadius(player, 40), "diamond ore")
                    .or(() -> gather(body, WorldKnowledge.Kind.IRON_ORE, 6, "iron ore on the way"))
                    .or(() -> lead(body, dev.kindred.core.atlas.Atlas.Resource.DIAMOND, "diamond ore"))
                    .or(() -> cave(body, "diamonds", depth(player, dev.kindred.core.customs.ServerCustoms.Ore.DIAMOND)))
                    .or(this::lookAround).or(() -> {
                        int depth = depth(player, dev.kindred.core.customs.ServerCustoms.Ore.DIAMOND);
                        return descendOrTunnel(body, Math.max(DIAMOND_TOP, depth), depth, "diamonds");
                    });
            case CRAFT -> craft(body, step.item());
            // Not while a mob attacks, as the inventory-full drop (F-25c4bk).
            case MAKE_ROOM -> threats(player).isEmpty() && creeperAfter(player) == null && !distracted(player, "drop") ? makeRoomFor(player, step.item()) : Optional.empty();
            case PLACE_TABLE -> placeItem(body, Items.CRAFTING_TABLE, "Place a crafting table");
            case PLACE_FURNACE -> placeItem(body, Items.FURNACE, "Place a furnace");
            case SMELT -> "log".equals(step.item()) ? charcoal(body) : smelt(body);
            // Looking at the furnace as it waits (E-33a).
            case AWAIT_SMELT -> Optional.of(new Task("native_wait", nearestWorkstation(player, Blocks.FURNACE, 16)
                    .map(f -> coords(f, Map.of("seconds", "3"))).orElse(Map.of("seconds", "3")), "Wait by the furnace"));
            // Water just poured for obsidian guards the mining: mine what it hardened before taking it back.
            case FILL_WATER -> (obsidianSite != null
                    ? obsidian(body).or(() -> gather(body, WorldKnowledge.Kind.OBSIDIAN, 8, "obsidian", true)) : Optional.<Task>empty())
                    // No water known down here: up to the surface, where lakes and rivers are, rather than tunnel about
                    // blind at depth (live run 55 met a skeleton doing that at Y=12).
                    // Out at the top of its staircase with the ground still two or more blocks over its feet, the climb goes
                    // on: there its head is in the open, and a walk to look about led back down the stair (F-25c4ah).
                    // The water it saw over its head first, one block of its own ceiling between: opened, filled from and
                    // closed again, rather than a climb that the same water refuses every step of (F-35g).
                    .or(() -> waterOverhead(body))
                    // Standing in its own search's tunnel for water, no climb or way back straight back out over it: the
                    // search goes on (F-35o). On 303 in E-40's iteration 21 (`e40a21-2354e67`) Kindred, at the mouth of its cut
                    // into a hill, stepped a block in for water and a block back out for the surface by turns, some 160 times
                    // a run of that spell's replay, and filled no bucket.
                    .or(() -> fillWater(body)).or(() -> waterUp(body))
                    .or(() -> searchForWater(body));
            // A portal a teammate lit, told as a heading, before any obsidian or frame of its own (F-25c4dy).
            case MAKE_OBSIDIAN -> toldPortal(body).or(() -> gather(body, WorldKnowledge.Kind.OBSIDIAN, 32, "obsidian", true)).or(() -> obsidian(body))
                    .or(() -> cave(body, "lava", DIAMOND_TARGET))
                    .or(this::lookAround).or(() -> descendOrTunnel(body, LAVA_TOP, LAVA_TARGET, "lava"));
            case GATHER_FLINT -> flint(body);
            case BUILD_PORTAL -> toldPortal(body).or(() -> buildPortal(body));
            case IGNITE_PORTAL -> ignite(body);
            case CAST_PORTAL -> toldPortal(body).or(() -> castPortal(body));
            case COOK -> cook(body);
        };
    }

    /**
     * Methods the campaign can carry out where the player is; the planner never chooses one outside this set. Stone
     * is dug where there is ground below; over the void of a sky island it comes from a cobblestone generator.
     */
    private static Set<WorldFacts.Method> methods(ServerPlayerEntity player) {
        var methods = java.util.EnumSet.of(WorldFacts.Method.MINE_OBSIDIAN, WorldFacts.Method.CAST_OBSIDIAN);
        if (groundBelow(player)) {
            methods.add(WorldFacts.Method.DIG_FOR_STONE);
        } else {
            // A sky island's trees are all there will be unless they are replanted.
            methods.add(WorldFacts.Method.COBBLE_GENERATOR);
            methods.add(WorldFacts.Method.REPLANT);
        }
        return methods;
    }

    /** A floor at the bottom of the world under the player: bedrock in an ordinary world, nothing under a sky island. */
    private static boolean groundBelow(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        return !world.getBlockState(new BlockPos(player.getBlockX(), world.getBottomY(), player.getBlockZ())).isAir();
    }
    private static final Map<WorldFacts.Source, WorldKnowledge.Kind> SOURCES = Map.of(
            WorldFacts.Source.TREE, WorldKnowledge.Kind.LOG, WorldFacts.Source.STONE, WorldKnowledge.Kind.STONE,
            WorldFacts.Source.COAL_ORE, WorldKnowledge.Kind.COAL_ORE, WorldFacts.Source.IRON_ORE, WorldKnowledge.Kind.IRON_ORE,
            WorldFacts.Source.DIAMOND_ORE, WorldKnowledge.Kind.DIAMOND_ORE, WorldFacts.Source.LAVA, WorldKnowledge.Kind.LAVA,
            WorldFacts.Source.WATER, WorldKnowledge.Kind.WATER, WorldFacts.Source.GRAVEL, WorldKnowledge.Kind.GRAVEL,
            WorldFacts.Source.CAVE, WorldKnowledge.Kind.CAVE, WorldFacts.Source.LEAVES, WorldKnowledge.Kind.LEAVES);
    private WorldFacts facts;
    private long factsTick = Long.MIN_VALUE;
    /** How far off a tree is still on the island it stands on, where nothing is under the player but the void. */
    static final int ISLAND_TREES = 12;

    /**
     * What the planner may choose from: the nearest source of each kind the player has seen (not set aside), and
     * the methods available. Rebuilt once a second, so the plan follows the world as the player learns it.
     */
    private WorldFacts facts(ServerPlayerEntity player) {
        // F-30d: what it saw before this start, back in its memory before its first plan is made from it.
        if (recall != null) {
            recallSightings(player);
            facts = null;
        }
        if (facts != null && lastTick - factsTick < 20) return facts;
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var nearest = new java.util.EnumMap<WorldFacts.Source, Integer>(WorldFacts.Source.class);
        // Under the logs left of a trunk it is cutting is not below ground: stepping in under them for a log it dropped,
        // its trees went out of its plan and back each time, and the trip's wood was left half packed (F-25c4i).
        boolean below = underground(player) && !underTrunk(player);
        // On an island (nothing under it but the void) a tree far off is on another island: across the void, not in reach.
        boolean island = !groundBelow(player);
        for (var source : SOURCES.entrySet()) {
            // Trees count only from up among them: from below ground, getting back up to them is a trip, not a detour.
            if (below && source.getKey() == WorldFacts.Source.TREE) continue;
            // Only sources it could still go to: a tree across water it failed to reach is not a tree in sight, and
            // nor are logs left hanging out of reach (sky-island run 12 explored the void for nine minutes for those).
            // Nor, in a faction world, a tree on land it may not work (a safe zone, another faction's claim): its gather
            // refuses those logs, and a plan that still counted them chose the gather again and again (M-06i, seed 110).
            // Outside a faction world the territory guard allows everything.
            boolean tree = source.getKey() == WorldFacts.Source.TREE;
            knowledge.nearest(world, source.getValue(), feet, p -> !blocked(p) && !unreachable(p) && !generatorCell(p)
                            && (!tree || trunkFoot(world, p).isPresent() && (!island || p.getSquaredDistance(feet) <= ISLAND_TREES * ISLAND_TREES)
                                && TerritoryGuard.mayChange(player, p)))
                    .ifPresent(pos -> nearest.put(source.getKey(), (int) Math.round(Math.sqrt(pos.getSquaredDistance(feet)))));
        }
        // A generator counts from the moment its water is in: the lava that finishes it is already in hand.
        Generator g = generator != null ? generator : generatorPlan;
        if (g != null && (generator != null || still(world, g.water(), FluidTags.WATER))) {
            nearest.put(WorldFacts.Source.GENERATOR, (int) Math.round(Math.sqrt(g.cobble().getSquaredDistance(feet))));
        }
        nearestSapling(player).ifPresent(sapling -> nearest.put(WorldFacts.Source.SAPLING, (int) Math.round(Math.sqrt(sapling.getSquaredDistance(feet)))));
        // A diamond lying in reach, one it has just mined, is a diamond in sight as its ore was: with the ore gone and
        // the diamond not yet picked up, the frame was weighed as if none were near, and the plan turned to the iron for
        // a second bucket until it was in hand (F-30d (b)'s fixture, once in 735).
        looseDiamond(player).ifPresent(d -> nearest.merge(WorldFacts.Source.DIAMOND_ORE, d, Math::min));
        facts = new WorldFacts(nearest, methods(player));
        factsTick = lastTick;
        return facts;
    }

    /**
     * How far off the nearest diamond lying loose is, within the reach it picks up what it keeps from (eight blocks
     * across, three up or down), in sight and not where it gave up going: as {@link #pickUpLoose} would go for it.
     */
    private Optional<Integer> looseDiamond(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        return world.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(8, 3, 8),
                        drop -> drop.getStack().isOf(Items.DIAMOND) && player.canSee(drop) && !blocked(drop.getBlockPos()))
                .stream().map(drop -> (int) Math.round(Math.sqrt(drop.getBlockPos().getSquaredDistance(player.getBlockPos()))))
                .min(Integer::compare);
    }

    /** Underground, sight lines are shorter and every walk is through the dark: ore within two dozen blocks. */
    private static int oreRadius(ServerPlayerEntity player, int surfaceRadius) {
        return underground(player) ? 24 : surfaceRadius;
    }

    /**
     * Ore it saw before and is out of its gathering reach now (F-30): back to where it saw it, a leg at a time, rather
     * than searching anew; once there, the ore in view is gathered. Stood where it saw it with none in view any more
     * (mined, or hidden from here), that sighting is let go. A walk back that fails leaves the leads alone for a minute.
     */
    private Optional<Task> lead(NativePlayerBody body, dev.kindred.core.atlas.Atlas.Resource resource, String what) {
        if (atlas == null || lastTick < leadFailedUntil) return Optional.empty();
        var world = body.entity().getServerWorld();
        var lead = atlas.whereToLookFor(resource, place(world, lastFeet)).filter(dev.kindred.core.atlas.Atlas.Lead::seen);
        if (lead.isEmpty()) return Optional.empty();
        var seen = lead.get().at();
        BlockPos at = new BlockPos(seen.x(), seen.y(), seen.z());
        // A sighting its walks back to could not reach is let go, and the next one looked to (F-25c4az).
        if (blocked(at) || unreachable(at)) {
            atlas.gone(resource, seen);
            return Optional.empty();
        }
        if (at.getSquaredDistance(lastFeet) <= 6 * 6) {
            atlas.gone(resource, seen);
            return Optional.empty();
        }
        BlockPos toward = at.getSquaredDistance(lastFeet) > LAVA_LEG * LAVA_LEG ? legToward(lastFeet, at, LAVA_LEG) : at;
        return Optional.of(go(toward, 3, true, LEAD_LABEL + what + " at " + at.toShortString()));
    }

    static final String LEAD_LABEL = "Back to where it saw ";

    /**
     * Walk on into a cave it has seen, toward the depth where {@code what} is common, as players go caving: the
     * walls show ore a tunnel never would, and the ore becomes known as it comes into view. Cave cells already
     * walked are left for new ones; a cave leading well away from the wanted depth is not followed.
     */
    private Optional<Task> cave(NativePlayerBody body, String what, int targetY) {
        var world = body.entity().getServerWorld();
        // Without a shield to raise, only where no mob can be heard: open caves are where skeletons ended most early
        // lives (live runs 39 to 51). A player hears zombies and skeletons through rock; the first iron otherwise
        // comes from its own tunnels, which a cave they break into is walled off from.
        boolean shield = shielded(body.entity());
        if (!shield && !quietAround(world, lastFeet)) return Optional.empty();
        // Not hurt, either: players heal before going into a cave, not after. Nor while advised to play safe.
        if (body.entity().getHealth() < 14 || stance() == StrategyAdvice.Stance.PLAY_SAFE || habits.contains(PlanPreferences.Habit.NO_CAVES)
                || stranded() || lastTick < cavesHeldUntil && cavesHeldAt != null && cavesHeldAt.isWithinDistance(lastFeet, 24)) {
            return Optional.empty();
        }
        BlockPos feet = lastFeet;
        // A cave pocket its last walk was refused on, up or down a cave wall (MOVEMENT): climbed to once with its own
        // blocks when near enough, or else the whole pocket let go, not cell by cell (e40a17: 972 such refusals).
        var climb = pocket(body, what, feet);
        if (climb != null) return climb;
        BlockPos anchor = exploreAnchor(body.entity(), feet);
        int gapNow = Math.abs(feet.getY() - targetY);
        // About eight blocks on is a good stride: far enough to open new views, near enough to stay on known ground.
        return knowledge.best(world, WorldKnowledge.Kind.CAVE,
                        pos -> Math.abs(Math.hypot(pos.getX() - feet.getX(), pos.getZ() - feet.getZ()) - 8) + 1.5 * Math.abs(pos.getY() - targetY),
                        pos -> !visitedCaves.contains(BlockPos.asLong(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2))
                                && !blocked(pos) && !pocketLetGo(pos) && !unreachable(pos) && !dangerous(pos) && pos.getSquaredDistance(feet) >= 4
                                && (shield || quietAround(world, pos))
                                && Math.hypot(pos.getX() - feet.getX(), pos.getZ() - feet.getZ()) <= 48
                                && Math.hypot(pos.getX() - anchor.getX(), pos.getZ() - anchor.getZ()) <= EXPLORE_RADIUS
                                && Math.abs(pos.getY() - targetY) < gapNow + 8)
                // A full route only: a cave floor seen below a ledge is reached by digging down, not by standing at the edge.
                .map(pos -> {
                    caveWalkedTo = pos.toImmutable();
                    return go(pos, 0.8, false, CAVE_WALK + what);
                });
    }

    /** Pocket-level (MOVEMENT): how high and far a refused cave pocket may be to be climbed to, and how big a pocket is. */
    private static final int POCKET_UP = 6, POCKET_ACROSS = 12, POCKET_RADIUS = 3;
    /** A climb's steps at most before the pocket is let go. */
    private static final int POCKET_STEPS = 40, POCKET_FALL = 3;
    static final String POCKET_CLIMB = "Climb to the cave toward ";

    /** The cave floor its last cave walk was bound for; the pocket it is climbing to; the pockets it has climbed for. */
    private BlockPos caveWalkedTo, climbingTo;
    private int climbSteps, climbFromY;
    private final java.util.Set<Long> pocketsTried = new java.util.HashSet<>();
    /** Cave floors let go with a pocket, to the tick they are let go until: for {@link #cave}'s choice alone. */
    private final java.util.Map<Long, Long> pocketsLetGo = new java.util.HashMap<>();

    /**
     * Its last cave walk refused, the cave floor it was bound for set aside (MOVEMENT, pocket-level; the run's global
     * set-aside of a refused target is LOOPS'): a pocket at most {@link #POCKET_UP} up or down and {@link #POCKET_ACROSS}
     * across is climbed to once by a route that may pillar, stair, bridge and dig with its own blocks, under the edit
     * policy; any other, or one it cannot climb to, is let go with the cells round it. Null to walk on as before.
     */
    private Optional<Task> pocket(NativePlayerBody body, String what, BlockPos feet) {
        if (climbingTo != null) {
            if (inPocket(feet, climbingTo) || ++climbSteps > POCKET_STEPS) {
                if (!inPocket(feet, climbingTo)) letPocketGo(climbingTo, "its climb ran long");
                climbingTo = null;
                return null;
            }
            // Fallen from its climb: the pocket is let go, not climbed to again from wherever it landed.
            if (feet.getY() < climbFromY - POCKET_FALL) {
                letPocketGo(climbingTo, "it fell from its climb");
                climbingTo = null;
                return null;
            }
            // Mid-jump on a pillar or a stair: the route is planned again on landing, not given up.
            var player = body.entity();
            if (!player.isOnGround() && !player.isTouchingWater()) return Optional.of(new Task("native_wait", Map.of("seconds", "1"), POCKET_CLIMB + what + ": land"));
            BlockPos to = climbingTo;
            var step = buildRoute(body, to, cell -> inPocket(cell, to), false, POCKET_CLIMB + what);
            if (step.isPresent() && !bridgesOverADrop(body, step.get())) return step;
            letPocketGo(climbingTo, step.isPresent() ? "its climb would bridge out over a drop" : "no way up to it");
            climbingTo = null;
            return null;
        }
        BlockPos refused = caveWalkedTo;
        if (refused == null || !blocked(refused)) return null;
        caveWalkedTo = null;
        long key = BlockPos.asLong(refused.getX() >> 3, refused.getY() >> 3, refused.getZ() >> 3);
        int up = Math.abs(refused.getY() - feet.getY());
        boolean near = up <= POCKET_UP && Math.hypot(refused.getX() - feet.getX(), refused.getZ() - feet.getZ()) <= POCKET_ACROSS;
        if (near && pocketsTried.add(key) && policy != null && policy.autonomousEditsEnabled()) {
            var step = buildRoute(body, refused, cell -> inPocket(cell, refused), true, POCKET_CLIMB + what);
            if (step.isPresent() && bridgesOverADrop(body, step.get())) {
                letPocketGo(refused, "its climb would bridge out over a drop");
                return null;
            }
            if (step.isPresent()) {
                climbingTo = refused;
                climbSteps = 0;
                climbFromY = feet.getY();
                event("a cave seen " + up + " " + (refused.getY() > feet.getY() ? "up" : "down") + " the wall at " + refused.toShortString()
                        + ": climbed to with its own blocks");
                return step;
            }
        }
        letPocketGo(refused, near ? "no way to it with its own blocks" : "too far up or down a cave wall");
        return null;
    }

    /**
     * Standing in the pocket: at its floor's height and a block across at most. Within a block and a half was arrived a
     * step short, diagonally below it on the stair up, and the climb was let end there.
     */
    private static boolean inPocket(BlockPos feet, BlockPos pocket) {
        return feet.getY() == pocket.getY() && Math.abs(feet.getX() - pocket.getX()) <= 1 && Math.abs(feet.getZ() - pocket.getZ()) <= 1;
    }

    private boolean pocketLetGo(BlockPos pos) {
        Long until = pocketsLetGo.get(pos.asLong());
        return until != null && until > lastTick;
    }

    /**
     * A climb's step that bridges out over a drop deeper than {@link #POCKET_FALL}: on a cavern's rim the climb to a pocket
     * across it put its block out over the cavern, missed the stair on it and fell twenty blocks
     * (`NativeBranchMineGameTests`' rim of a cavern, 3 of 3 with F-35b). A pocket climbed to is one up a wall, not across a void.
     */
    private boolean bridgesOverADrop(NativePlayerBody body, Task step) {
        if (!step.skill().equals("native_place") || !step.label().contains(": bridge ")) return false;
        var world = body.entity().getServerWorld();
        BlockPos cell = new BlockPos(Integer.parseInt(step.args().get("x")), Integer.parseInt(step.args().get("y")), Integer.parseInt(step.args().get("z")));
        for (int d = 1; d <= POCKET_FALL; d++) if (!passable(world, cell.down(d))) return false;
        return true;
    }

    /**
     * A refused cave pocket let go: the cave floors round it are passed over by the next cave walk's choice, so it goes
     * elsewhere. Only that choice: set aside for every route and edit, the cells round a pocket three across took in the
     * player's own cell and the rock beside it, and on a cavern's rim it waited rather than dig on (the branch mine's rim
     * of a cavern, with F-35b).
     */
    private void letPocketGo(BlockPos pocket, String why) {
        long until = lastTick + 2400;
        if (pocketsLetGo.size() > 20_000) pocketsLetGo.values().removeIf(t -> t <= lastTick);
        for (BlockPos near : BlockPos.iterate(pocket.add(-POCKET_RADIUS, -2, -POCKET_RADIUS), pocket.add(POCKET_RADIUS, 2, POCKET_RADIUS))) {
            pocketsLetGo.merge(near.asLong(), until, Math::max);
        }
        event("the cave at " + pocket.toShortString() + " let go: " + why);
    }

    /** Arrived somewhere new: look around (one full knowledge sweep) before deciding there is nothing but digging. */
    private Optional<Task> lookAround() {
        if (knowledge.sweeps() >= lookUntilSweep) return Optional.empty();
        return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Look around"));
    }

    /**
     * In the dark underground (no block light where it stands), place an owned torch, crafting four from its own
     * coal and a stick when it has none and coal to spare. Hostile mobs spawn only in darkness, so a torch every
     * dozen blocks keeps the way it works and walks clear of new spawns.
     */
    private Optional<Task> light(NativePlayerBody body, PortalRunSnapshot snapshot) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (!underground(player) || !player.isOnGround()) return Optional.empty();
        BlockPos feet = player.getBlockPos();
        // Taught by a death to a mob in its own tunnel (E-46), it lights the way as it goes, a torch about every eight
        // blocks: one's light falls by a level a block, from fourteen.
        int dark = habits.contains(PlanPreferences.Habit.TORCH_AS_YOU_GO) ? TORCH_AS_YOU_GO_LIGHT : 1;
        if (world.getLightLevel(net.minecraft.world.LightType.BLOCK, feet) > dark) return Optional.empty();
        var inventory = player.getInventory();
        int torch = slotOf(body, Items.TORCH);
        if (torch < 0) {
            // Fuel for smelting and the sticks kept for pickaxes still to make, with four spare pairs, come first; not
            // the whole trip's spares, which left its tunnels dark (F-25c4cj).
            int coal = ItemMoves.count(inventory, Items.COAL) + ItemMoves.count(inventory, Items.CHARCOAL);
            WorldFacts known = facts(player);
            int keptSticks = PortalRunPlanner.sticksKeptFromTorches(snapshot, PortalRunPlanner.frameMethod(snapshot, known),
                    known.can(WorldFacts.Method.DIG_FOR_STONE));
            // About fifteen iron to smelt through the iron stage: two coal stay for the furnace until then.
            int keptCoal = stage.ordinal() <= PortalRunPlanner.Stage.IRON.ordinal() ? 2 : 0;
            if (coal <= keptCoal) return Optional.empty();
            if (snapshot.sticks() > keptSticks) return craft(body, "torch");
            // Not from the planks held back for a shield or a spare table.
            return snapshot.planks() >= 2 + PortalRunPlanner.woodKept(snapshot, known) ? craft(body, "stick") : Optional.empty();
        }
        if (torch >= 9) return Optional.of(swapToHotbar(body, torch, "Ready a torch"));
        // Never in the cell ahead, whose floor the next step digs away (live run 56 placed 28 torches that way, each
        // dropping off as the staircase went on); in a one-wide staircase, on the step behind and above.
        var spots = new java.util.ArrayList<BlockPos>();
        for (Direction direction : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            if (direction != digDirection()) spots.add(feet.offset(direction));
        }
        spots.add(feet.up().offset(digDirection().getOpposite()));
        boolean castSkipped = false;
        for (BlockPos spot : spots) {
            if (!world.getBlockState(spot).isAir() || !world.getFluidState(spot).isEmpty() || blocked(spot)) continue;
            if (onTheWay(spot, feet)) continue;
            // Never in the room kept for the bed it carries (F-22c127): the bed's room is cleared of whatever stands in it,
            // the torch too, and the pocket dark again, the next torch went back in, lap after lap (iteration 30's 303
            // Kindred, 541 times in under three minutes; 303 Echo, 547).
            if (inBedRoom(spot)) continue;
            // Never in a cell its frame's cast will clear (F-22c127a): cleared, the torch dropped, it was picked up and lit there
            // again, lap after lap (iteration 31's 20261030, Kindred at 24, 63, 88: 181 laps in 27 seconds, 263 on the seed).
            if (inCastClear(spot)) {
                castSkipped = true;
                continue;
            }
            if (!world.getBlockState(spot.down()).isSideSolidFullSquare(world, spot.down(), Direction.UP) || !mayWork(body.entity(), spot)) continue;
            return Optional.of(new Task("native_place", coords(spot, Map.of("side", "up", "slot", String.valueOf(torch))),
                    "Place a torch at " + spot.toShortString()));
        }
        // Every open spot it tries in the cast's clear-set (beside a frame's corner, rock on its other sides): the nearest open
        // cell clear of it within reach and two blocks, rather than the dark for good with torches in hand; with none, said
        // once for the site.
        if (castSkipped) {
            BlockPos best = null;
            double nearest = Double.MAX_VALUE;
            for (BlockPos spot : BlockPos.iterate(feet.add(-2, 0, -2), feet.add(2, 1, 2))) {
                if (spot.equals(feet) || spot.equals(feet.up()) || spots.contains(spot)) continue;
                if (!world.getBlockState(spot).isAir() || !world.getFluidState(spot).isEmpty() || blocked(spot) || onTheWay(spot, feet) || inCastClear(spot)) continue;
                if (!world.getBlockState(spot.down()).isSideSolidFullSquare(world, spot.down(), Direction.UP) || !mayWork(body.entity(), spot)) continue;
                double away = eyeDistance(player, spot);
                if (away > REACH || away >= nearest) continue;
                nearest = away;
                best = spot.toImmutable();
            }
            if (best != null) return Optional.of(new Task("native_place", coords(best, Map.of("side", "up", "slot", String.valueOf(torch))),
                    "Place a torch at " + best.toShortString()));
            PortalSite site = portalSite;
            if (site != null && castLightSiteTold != siteKey(site)) {
                castLightSiteTold = siteKey(site);
                KindredMod.LOGGER.info("{} light: no spot clear of the cast of its frame at {} within reach of {}", player.getName().getString(),
                        site.origin().toShortString(), feet.toShortString());
            }
        }
        return Optional.empty();
    }

    /**
     * A cell of the way it is making (F-22c70): no torch there while that way is its plan. The way is its plan until the
     * next one is made, or until the player stands more than {@link #WAY_LEFT} blocks from every cell of it.
     */
    boolean onTheWay(BlockPos cell, BlockPos feet) {
        if (wayCells.isEmpty()) return false;
        boolean near = false;
        for (long key : wayCells) {
            if (BlockPos.fromLong(key).getSquaredDistance(feet) <= WAY_LEFT * WAY_LEFT) {
                near = true;
                break;
            }
        }
        if (!near) {
            wayCells.clear();
            return false;
        }
        return wayCells.contains(cell.asLong());
    }

    private static Map<String, String> coords(BlockPos pos, Map<String, String> extra) {
        var args = new LinkedHashMap<String, String>();
        args.put("x", String.valueOf(pos.getX()));
        args.put("y", String.valueOf(pos.getY()));
        args.put("z", String.valueOf(pos.getZ()));
        args.putAll(extra);
        return Map.copyOf(args);
    }

    /** Labels of the steps that go through a Nether portal on purpose. */
    static final String INTO_PORTAL = "Walk into the portal", IN_PORTAL = "Wait in the portal";

    /** A step that goes through a portal on purpose: into a Nether portal and waiting in it, or the step into an End portal. */
    static boolean throughPortal(Task task) {
        return task != null && ("native_step_in".equals(task.skill()) || INTO_PORTAL.equals(task.label()) || IN_PORTAL.equals(task.label()));
    }

    static Task go(BlockPos target, double range, boolean partial, String label) {
        return new Task("native_goto", coords(target, Map.of("range", String.valueOf(range), "partial", String.valueOf(partial))), label);
    }

    /** A walk that means to go through the portal at {@code portal}: its stand there free of the portal cost (F-25c6q1). */
    static Task goInto(BlockPos portal, double range, String label) {
        return new Task("native_goto", coords(portal, Map.of("range", String.valueOf(range), "partial", "false", "enter", "true")), label);
    }

    /** The point {@code leg} blocks from {@code from} on the straight line to {@code to}. */
    static BlockPos legToward(BlockPos from, BlockPos to, int leg) {
        double dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ();
        double scale = leg / Math.sqrt(dx * dx + dy * dy + dz * dz);
        return BlockPos.ofFloored(from.getX() + 0.5 + dx * scale, from.getY() + dy * scale, from.getZ() + 0.5 + dz * scale);
    }

    /** As {@link #go}, keeping out of the notice of hostile mobs other than the {@code engage} kinds (F-10g). */
    static Task goWary(BlockPos target, double range, boolean partial, String label, String engage) {
        return new Task("native_goto", coords(target, Map.of("range", String.valueOf(range), "partial", String.valueOf(partial),
                "avoid", "true", "engage", engage)), label);
    }

    /** The hurt spell's walk home (F-25c6i3a), by its label. */
    static final String HOME_FOR_FOOD = "Back through the portal for food";

    /** {@code walk} said as {@code label}, and keeping out of the notice of hostile mobs, as {@link #goWary} does. */
    private static Task wary(Task walk, String label) {
        var args = new HashMap<>(walk.args());
        args.put("avoid", "true");
        args.put("engage", "");
        return new Task(walk.skill(), Map.copyOf(args), label);
    }

    private static Task breakAt(BlockPos pos, String label) {
        return new Task("native_break", coords(pos, Map.of()), label);
    }

    /**
     * A break whose drops wait on the ground: cells opened for a passage are walked through next anyway, and
     * chasing each drop would carry the player off the staircase or out of its working spot.
     */
    private static Task clearAt(BlockPos pos, String label) {
        return new Task("native_break", coords(pos, Map.of("collect", "false")), label);
    }

    private static double eyeDistance(ServerPlayerEntity player, BlockPos pos) {
        return player.getEyePos().distanceTo(Vec3d.ofCenter(pos));
    }

    /** Break the block the player's head (or feet) is stuck in, as a player digs out of gravel that fell on it. */
    private Optional<Task> digOut(NativePlayerBody body) {
        var player = body.entity();
        if (!player.isInsideWall()) return digOutFeet(body);
        var world = player.getServerWorld();
        // The same thin slab around the eyes that suffocation tests, which reaches into the next cell when the player
        // stands near its edge; then the feet.
        float width = player.getWidth() * 0.8F;
        var cells = new java.util.ArrayList<BlockPos>();
        BlockPos.stream(Box.of(player.getEyePos(), width, 1.0E-6, width)).forEach(cell -> cells.add(cell.toImmutable()));
        cells.sort(java.util.Comparator.comparingDouble(cell -> player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(cell))));
        cells.add(player.getBlockPos());
        for (BlockPos cell : cells) {
            if (world.getBlockState(cell).getCollisionShape(world, cell).isEmpty() || !breakableNow(body, cell)) continue;
            // Under a column of gravel or sand, each block dug out of its head room brings the next one down into it, and
            // it suffocates a block at a time: out from under the column first, where there is room to stand clear of it.
            // In E-40's iteration 14 (`e40a14-80b7150`) three of the first fifteen deaths came so, each within a second or
            // two of digging at the first block (F-25c4ck).
            if (fallingColumn(world, cell)) {
                Optional<BlockPos> clear = clearOfTheColumn(player, cell);
                if (clear.isPresent()) {
                    String block = net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(cell).getBlock()).getPath();
                    // Its own cell: to its middle, near enough that the slab about its eyes is clear of the next. A walk to
                    // the cell it stands in ended where it began, its eyes still in the column beside it, 60 to 72 times
                    // till it died: three of E-40 iteration 22's four suffocations (`e40a22-d2389c9`) (F-22c79).
                    if (clear.get().equals(player.getBlockPos())) {
                        return Optional.of(new Task("native_goto", coords(clear.get(), Map.of("range", "0", "partial", "false",
                                "centre_within", String.valueOf(EYES_CLEAR_WITHIN))), "Dig out of the wall: to the middle of its cell, clear of the falling "
                                + block + " beside it"));
                    }
                    return Optional.of(go(clear.get(), 0.3, false, "Dig out of the wall: out from under the falling " + block + " to " + clear.get().toShortString()));
                }
            }
            // In deep water, the wall beside its own cell, not in it: the break under water and afloat is far slower than
            // suffocation, so a step to the middle of its own cell clears its eyes of it (F-25c4ed). The falling column's way
            // out above stands; a wall in its own cell still takes the break.
            BlockPos own = player.getBlockPos();
            boolean ownCell = cell.getX() == own.getX() && cell.getZ() == own.getZ();
            if (dev.kindred.core.survival.WallEscape.stepToMiddle(PlayerRuntime.inDeepWater(player), ownCell, fallingColumn(world, cell))) {
                String block = net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(cell).getBlock()).getPath();
                if (!own.equals(wallStepSaidAt)) {
                    wallStepSaidAt = own;
                    KindredMod.LOGGER.info("{} F-25c4ed: steps to the middle of its cell out of the wall beside it ({} at {}), at {}",
                            player.getName().getString(), block, cell.toShortString(), own.toShortString());
                }
                return Optional.of(new Task("native_goto", coords(own, Map.of("range", "0", "partial", "false",
                        "centre_within", String.valueOf(EYES_CLEAR_WITHIN))), "Dig out of the wall: to the middle of its cell, clear of the "
                        + block + " beside it"));
            }
            return Optional.of(clearAt(cell, "Dig out of the wall at " + cell.toShortString()));
        }
        return Optional.empty();
    }

    /**
     * Its feet in a solid block and its eyes clear, one block of gravel come down round them: that block, dug (F-25c4ew). It
     * does not suffocate, so {@link #digOut} asked nothing of it, and no walk leaves such a cell: on 8675309 Sol stood 3,601
     * ticks in one and 2,431 in the next, each walk refused.
     */
    private Optional<Task> digOutFeet(NativePlayerBody body) {
        var player = body.entity();
        if (!player.isOnGround()) return Optional.empty();
        var world = player.getServerWorld();
        BlockPos feet = BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ());
        if (!world.getBlockState(feet).isFullCube(world, feet) || !breakableNow(body, feet)) return Optional.empty();
        return Optional.of(clearAt(feet, "Dig its feet out at " + feet.toShortString()));
    }

    /** Where it last said it stepped to its cell's middle out of a wall beside it under water (F-25c4ed): once a stay. */
    private BlockPos wallStepSaidAt;

    /** A falling block with more over it, at rest on it or on its way down onto it: a column that digging brings down. */
    private static boolean fallingColumn(net.minecraft.server.world.ServerWorld world, BlockPos cell) {
        if (!(world.getBlockState(cell).getBlock() instanceof net.minecraft.block.FallingBlock)) return false;
        if (world.getBlockState(cell.up()).getBlock() instanceof net.minecraft.block.FallingBlock) return true;
        return !world.getEntitiesByClass(net.minecraft.entity.FallingBlockEntity.class, new Box(cell.up()).stretch(0, 8, 0), e -> true).isEmpty();
    }

    /**
     * Where it stands clear of the column at {@code cell}: the middle of its own cell when the column only reaches into its
     * eyes from beside it, else a cell beside its own with room for its body, a floor under it and no falling block over.
     */
    private Optional<BlockPos> clearOfTheColumn(ServerPlayerEntity player, BlockPos cell) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // Its own cell only while it is off its middle: centred, its eyes are clear of every cell beside, so a column it is
        // still in is over it, and it steps out from under that as from any.
        boolean offMiddle = Math.abs(player.getX() - (feet.getX() + 0.5)) > EYES_CLEAR_WITHIN || Math.abs(player.getZ() - (feet.getZ() + 0.5)) > EYES_CLEAR_WITHIN;
        if ((cell.getX() != feet.getX() || cell.getZ() != feet.getZ()) && offMiddle && roomToStand(world, feet)) return Optional.of(feet);
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos beside = feet.offset(direction);
            if (beside.getX() == cell.getX() && beside.getZ() == cell.getZ()) continue;
            if (blocked(beside) || !roomToStand(world, beside)) continue;
            if (world.getBlockState(beside.up(2)).getBlock() instanceof net.minecraft.block.FallingBlock) continue;
            return Optional.of(beside);
        }
        return Optional.empty();
    }

    /**
     * How near its cell's middle a body's eyes are clear of the cells beside: the slab about the eyes that suffocation
     * tests is 0.8 of its width (0.48) across, so within 0.15 of the middle it reaches 0.39 from it, short of the next cell.
     */
    static final double EYES_CLEAR_WITHIN = 0.15;

    /** Feet and head room clear of blocks and fluids, over a full floor. */
    private static boolean roomToStand(net.minecraft.server.world.ServerWorld world, BlockPos feet) {
        for (BlockPos cell : List.of(feet, feet.up())) {
            if (!world.getBlockState(cell).getCollisionShape(world, cell).isEmpty() || !world.getFluidState(cell).isEmpty()) return false;
        }
        return world.getBlockState(feet.down()).isSideSolidFullSquare(world, feet.down(), Direction.UP);
    }

    /** Room to stand at {@code feet}: feet and head clear of blocks and fluids, over a full floor (F-25c6r1). */
    static boolean roomToStandAt(net.minecraft.server.world.ServerWorld world, BlockPos feet) {
        return roomToStand(world, feet);
    }

    /**
     * The cell over the player's head cleared, for a step up it has no room to jump (F-25c6r1): only one it sees (the line
     * from its eyes to the cell's middle meets that cell first), that it may break now ({@link #breakableNow}: reach, the
     * policy, no liquid released), with nothing that falls resting on it, and never obsidian or a portal's block.
     */
    Optional<Task> clearHeadRoom(NativePlayerBody body, BlockPos cell, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        var state = world.getBlockState(cell);
        if (state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.CRYING_OBSIDIAN) || state.isOf(Blocks.NETHER_PORTAL)) return Optional.empty();
        if (world.getBlockState(cell.up()).getBlock() instanceof net.minecraft.block.FallingBlock) return Optional.empty();
        var hit = world.raycast(new net.minecraft.world.RaycastContext(player.getEyePos(), Vec3d.ofCenter(cell),
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.ANY, player));
        if (hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK || !((net.minecraft.util.hit.BlockHitResult) hit).getBlockPos().equals(cell)) return Optional.empty();
        if (!breakableNow(body, cell)) return Optional.empty();
        return Optional.of(clearAt(cell, label));
    }

    /**
     * A block beside the portal it stands in cleared to step out (F-25c6k3m): by {@link #clearHeadRoom}'s checks (seen, no
     * liquid released, nothing that falls on it, never obsidian or the portal), or by hand with no pickaxe left.
     */
    Optional<Task> clearBeside(NativePlayerBody body, BlockPos cell, String label) {
        Optional<Task> clear = clearHeadRoom(body, cell, label);
        if (clear.isPresent()) return clear;
        var world = body.entity().getServerWorld();
        var state = world.getBlockState(cell);
        if (state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.CRYING_OBSIDIAN) || state.isOf(Blocks.NETHER_PORTAL) || state.getHardness(world, cell) < 0
                || world.getBlockState(cell.up()).getBlock() instanceof net.minecraft.block.FallingBlock || !handClearable(body, cell)) return Optional.empty();
        return Optional.of(clearAt(cell, label + " by hand"));
    }

    /** One block laid beside the block it stands on and stepped onto, as a bridge of one (F-25c6k3m); none without a block. */
    Optional<Task> layFloor(NativePlayerBody body, BlockPos feet, Direction side, String label) {
        int slot = wayBlockSlot(body.entity().getInventory());
        if (slot < 0) return Optional.empty();
        if (slot >= 9) return Optional.of(swapToHotbar(body, slot, "Ready a block"));
        return Optional.of(new Task("native_bridge", coords(feet, Map.of("dir", side.asString(), "n", "1", "slot", String.valueOf(slot))), label));
    }

    /** A block this player could break right now from where it stands. */
    private boolean breakableNow(NativePlayerBody body, BlockPos pos) {
        return breakableNow(body, pos, false);
    }

    private boolean breakableNow(NativePlayerBody body, BlockPos pos, boolean guarded) {
        var player = body.entity();
        if (eyeDistance(player, pos) > REACH || !body.miningEligible(pos)) return false;
        if (RoamingEdits.breakDenial(player, pos, policy, guarded) != null) return false;
        return NativeBreakAction.bestTool(body, player.getServerWorld().getBlockState(pos)) != -2;
    }

    /**
     * A block this player could clear right now from where it stands, keeping nothing: one it could break, or one a bare
     * hand brushes away at once, a layer of snow or a plant. Snow needs a shovel to drop anything, so no tool it carries
     * harvests it and {@link #breakableNow} refuses it; a player clears it by hand all the same. In E-40's iteration 11
     * (`e40a11-744c636`) Sol on 707 gave its cast frame's site up for a layer of snow in one of its cells, chose it again
     * and gave it up again, until the night, and never cast its frame (F-25c4bz).
     */
    /**
     * A cover between its eyes and {@code cell}, out of its sight only for it, that a bare hand clears at once (F-25c4di1k):
     * no collision, no fluid, hardness at most 0.2, and {@link #clearableNow}. Null when {@code cell} is in sight, or what is in
     * the way is anything else; not a looser sight check, as the cell itself is dug only once it is seen.
     */
    private BlockPos bedCoverSaid;

    private BlockPos coverOnLine(NativePlayerBody body, BlockPos cell) {
        if (body.miningEligible(cell)) return null;
        BlockPos first = body.firstOnLine(cell);
        if (first == null) return null;
        var world = body.entity().getServerWorld();
        BlockState state = world.getBlockState(first);
        // No collision, rather than replaceable: a sculk vein, the very cover p11's 303 Echo met, is not replaceable in
        // 1.21.1 (its settings: solid, no collision, strength 0.2), as glow lichen, a vine or a fern is.
        if (!state.getCollisionShape(world, first).isEmpty() || !state.getFluidState().isEmpty() || state.getHardness(world, first) < 0
                || state.getHardness(world, first) > 0.2f) return null;
        return clearableNow(body, first) ? first : null;
    }

    private boolean clearableNow(NativePlayerBody body, BlockPos pos) {
        if (breakableNow(body, pos)) return true;
        var player = body.entity();
        var world = player.getServerWorld();
        BlockState state = world.getBlockState(pos);
        if (!state.isReplaceable() || !state.getFluidState().isEmpty() || state.getHardness(world, pos) > 0.2f) return false;
        if (eyeDistance(player, pos) > REACH || !body.miningEligible(pos)) return false;
        return RoamingEdits.breakDenial(player, pos, policy, false) == null;
    }

    /**
     * The hardest block a player with no pickaxe punches through: cobbled deepslate, the hardest of the blocks it seals its
     * shelter and builds its ways with ({@link #SEALING}), about eighteen seconds by hand. At 3.0 its own night seal of
     * cobbled deepslate shuts it in for good. On 20261030 in E-40's iteration 2 (`e40a2-143806e`) Sol's last pickaxe wore
     * out on its stair down for lava at Y=35; sealed in for the night, carrying the cobbled deepslate it had dug at Y=-54,
     * it stood there with every way up refused for the last 41 game minutes of the run, 7 stuck spells (F-25c4bc).
     */
    private static final float HAND_HARDNESS = 3.5f;

    /**
     * A block with nothing to collide with that a walk will not go through, a cobweb, a bush or powder snow, when nothing
     * it carries cuts it faster: by hand, as a player with no sword clears a cobweb from its way (F-25c4cm). A pickaxe
     * is no faster at it than a hand.
     */
    private boolean snareClearable(NativePlayerBody body, BlockPos pos) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockState state = world.getBlockState(pos);
        if (!state.getCollisionShape(world, pos).isEmpty() || !state.getFluidState().isEmpty() || state.isIn(BlockTags.FIRE)
                || state.getHardness(world, pos) < 0 || new NativeNavigator(world).passable(pos)) return false;
        if (eyeDistance(player, pos) > REACH || !body.miningEligible(pos)) return false;
        return RoamingEdits.breakDenial(player, pos, policy, false) == null;
    }

    /** Rock a player with no pickaxe at all can still punch through: no drop, but a way out. */
    /**
     * As {@link #handClearable}, less the reach and the line of sight, which hold only once it is beside the block: a cell it
     * may punch through when it gets there (F-25c4dp).
     */
    private boolean handClearableLater(NativePlayerBody body, BlockPos pos) {
        var player = body.entity();
        var world = player.getServerWorld();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) if (inventory.getStack(slot).isIn(ItemTags.PICKAXES)) return false;
        BlockState state = world.getBlockState(pos);
        float hardness = state.getHardness(world, pos);
        if (state.isAir() || hardness < 0 || hardness > HAND_HARDNESS || blocked(pos)) return false;
        return RoamingEdits.breakDenial(player, pos, policy, false) == null;
    }

    private boolean handClearable(NativePlayerBody body, BlockPos pos) {
        var player = body.entity();
        var world = player.getServerWorld();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) if (inventory.getStack(slot).isIn(ItemTags.PICKAXES)) return false;
        BlockState state = world.getBlockState(pos);
        if (state.getHardness(world, pos) > HAND_HARDNESS || eyeDistance(player, pos) > REACH || !body.miningEligible(pos)) return false;
        return RoamingEdits.breakDenial(player, pos, policy, false) == null;
    }

    /**
     * A block a route may plan to dig from wherever it will stand when it gets there: the same rules as
     * {@link #breakableNow}, less the reach and line of sight, which hold only once it is beside the block.
     */
    private boolean diggableLater(NativePlayerBody body, BlockPos pos) {
        var player = body.entity();
        if (blocked(pos) || liquidNear(player.getServerWorld(), pos)) return false;
        return RoamingEdits.breakDenial(player, pos, policy, false) == null && harvestable(body, pos);
    }

    private boolean harvestable(NativePlayerBody body, BlockPos pos) {
        var state = body.entity().getServerWorld().getBlockState(pos);
        return NativeBreakAction.bestTool(body, state) != -2;
    }

    private Optional<Task> atWorkstation(ServerPlayerEntity player, BlockPos station, Task use) {
        if (eyeDistance(player, station) <= 4.0) return Optional.of(use);
        return Optional.of(go(station, 2.5, false, "Walk to the workstation"));
    }

    /**
     * Break the nearest seen block of a kind, walking into reach first and clearing whatever blocks the view
     * (leaves around a trunk, a dirt lip over an ore). A target that stays out of reach after two approaches
     * is skipped along with its column.
     */
    /** When the spare's stone last said it skipped a block, at most once a second (F-25c6j5). */
    private long spareSkipSaidAt = -1;

    /**
     * Stone for a spare pickaxe (F-25c6j5): stone in reach mined, else a search for some, as the portal goal's stone is
     * gathered; never a block within 2 of its portal (its frame, its inside and the floor under them) nor the block under
     * its feet, nor below the floor it stood on when this gather began ({@code floorY} less 1, held for the whole gather),
     * and no dig straight down. Mining the floor round its own portal for its spare, it dug itself a pit beside the portal
     * and its walk in found no route (NativePrepareSpareGameTests' control, 2 of 3); mining the stone two under the floor
     * beside it, a trench it stood in, two below the floor (5 and 9 of 9). Nothing left, the spare's own give-up has the
     * turn.
     */
    Optional<Task> spareStone(NativePlayerBody body, BlockPos portal, int floorY) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos under = player.getBlockPos().down();
        net.minecraft.util.math.BlockBox keepOff = portal == null ? null : portalSurround(world, portal);
        Predicate<BlockPos> keep = b -> {
            boolean nearPortal = keepOff != null && keepOff.contains(b);
            boolean belowFloor = b.getY() < floorY - 1;
            if (!nearPortal && !belowFloor && !b.equals(under)) return true;
            if (spareSkipSaidAt < 0 || lastTick - spareSkipSaidAt >= 20) {
                spareSkipSaidAt = lastTick;
                KindredMod.LOGGER.info("{} spare's stone: skips {}, {} (F-25c6j5)", player.getName().getString(), b.toShortString(),
                        nearPortal ? "within 2 of its portal" : belowFloor ? "below its gather's floor (Y " + (floorY - 1) + ")" : "under its feet");
            }
            return false;
        };
        int reach = groundBelow(player) ? 6 : PortalRunPlanner.ISLAND_REACH;
        // Stone no lower than the floor under the walk into its portal, when there is any in reach (F-25c6j5b): its feet held at
        // a floor already lowered let #733's Quarry dig two below the plot's and wait out its watch below the portal. A
        // preference, not a wall: with none at that level, the gather as before, so the spare is never starved of stone.
        int level = Integer.MIN_VALUE;
        if (portal != null) {
            BlockPos foot = portal;
            while (world.getBlockState(foot.down()).isOf(Blocks.NETHER_PORTAL)) foot = foot.down();
            level = foot.getY() - 2;
        }
        int preferred = Math.max(floorY - 1, level);
        Predicate<BlockPos> high = b -> b.getY() >= preferred && (keepOff == null || !keepOff.contains(b)) && !b.equals(under);
        return gather(body, WorldKnowledge.Kind.STONE, reach, "stone", high)
                .or(() -> gather(body, WorldKnowledge.Kind.STONE, reach, "stone", keep))
                .or(() -> search(body, "stone"));
    }

    /** Its portal's blocks, their frame and the floor under them, and 2 more each way (F-25c6j5). */
    private static net.minecraft.util.math.BlockBox portalSurround(ServerWorld world, BlockPos portal) {
        int minX = portal.getX(), maxX = minX, minY = portal.getY(), maxY = minY, minZ = portal.getZ(), maxZ = minZ;
        var seen = new HashSet<BlockPos>();
        var todo = new java.util.ArrayDeque<BlockPos>();
        todo.add(portal.toImmutable());
        while (!todo.isEmpty() && seen.size() < 64) {
            BlockPos at = todo.poll();
            if (!seen.add(at) || !world.getBlockState(at).isOf(Blocks.NETHER_PORTAL)) continue;
            minX = Math.min(minX, at.getX()); maxX = Math.max(maxX, at.getX());
            minY = Math.min(minY, at.getY()); maxY = Math.max(maxY, at.getY());
            minZ = Math.min(minZ, at.getZ()); maxZ = Math.max(maxZ, at.getZ());
            for (Direction d : Direction.values()) todo.add(at.offset(d));
        }
        // The frame, one round the portal's blocks, and the floor under it: then 2 more.
        return new net.minecraft.util.math.BlockBox(minX - 3, minY - 4, minZ - 3, maxX + 3, maxY + 3, maxZ + 3);
    }

    Optional<Task> gather(NativePlayerBody body, WorldKnowledge.Kind kind, int radius, String what) {
        return gather(body, kind, radius, what, false, p -> true);
    }

    /** As {@link #gather(NativePlayerBody, WorldKnowledge.Kind, int, String)}, only from blocks that pass {@code also}. */
    Optional<Task> gather(NativePlayerBody body, WorldKnowledge.Kind kind, int radius, String what, Predicate<BlockPos> also) {
        return gather(body, kind, radius, what, false, also);
    }

    private Optional<Task> gather(NativePlayerBody body, WorldKnowledge.Kind kind, int radius, String what, boolean guarded) {
        return gather(body, kind, radius, what, guarded, p -> true);
    }

    private Optional<Task> gather(NativePlayerBody body, WorldKnowledge.Kind kind, int radius, String what, boolean guarded,
                                  Predicate<BlockPos> also) {
        standing(body);
        Optional<Task> task = gatherFrom(body, kind, radius, what, guarded, also);
        if (task.isEmpty() && kind == WorldKnowledge.Kind.LOG && stuckSpells > 0 && lastTick - spellStart >= stuckTicks && logsSpell != stuckSpells) {
            // The spell counts as logged only once a line is written (F-27a9): a first empty gather with no log within
            // 8 blocks (worked from a pen's far wall) used to spend the spell's one line, so the later gathers of that
            // spell beside the tree said nothing.
            if (logsMissSpell != stuckSpells) { logsMissSpell = stuckSpells; logsMissed = 0; }
            if (logsKeptOut(body, radius, also, logsMissed)) logsSpell = stuckSpells;
            else logsMissed++;
        }
        return task;
    }

    /**
     * The stuck spell ({@link #stuckSpells}) whose logs kept out were last logged: once a spell. Diagnostic only: read
     * by nothing but this once-a-spell check. {@code logsMissed}: this spell's empty gathers so far with no log in reach.
     */
    private int logsSpell, logsKeptOutLines, logsMissSpell, logsMissed;
    private String logsKeptOutLast;

    /** For fixtures: how many logs-kept-out lines it has logged, and the last. */
    int logsKeptOutLinesForTest() { return logsKeptOutLines; }
    String logsKeptOutLastForTest() { return logsKeptOutLast; }

    /** For fixtures: what its plan is made from, worked out afresh where the player stands. */
    WorldFacts factsForTest(ServerPlayerEntity player) {
        facts = null;
        return facts(player);
    }

    /**
     * Diagnostic only, no decision reads it: stuck, short of logs and its gather finding none, while logs stand within
     * eight blocks, a line saying what kept each out (known to it or not, set aside, given up, unreachable, and the
     * gather's own first failing rule). In seed 110's Factions run on d5057a4 Kindred circled a bamboo thicket by a tree
     * for 4 hours with no "Mine logs" step; a replay starts its goal's memory fresh and passes, so only a live run says.
     * True when it wrote the line; false, and nothing written, when no log stands within eight blocks.
     */
    private boolean logsKeptOut(NativePlayerBody body, int radius, Predicate<BlockPos> also, int missedBefore) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var known = new HashSet<>(knowledge.all(WorldKnowledge.Kind.LOG));
        int logs = 0, isKnown = 0, setAsideCount = 0, givenUp = 0, unreachableCount = 0;
        var why = new java.util.ArrayList<String>();
        for (BlockPos pos : BlockPos.iterate(feet.add(-8, -8, -8), feet.add(8, 8, 8))) {
            if (!world.getBlockState(pos).isIn(BlockTags.LOGS)) continue;
            BlockPos log = pos.toImmutable();
            logs++;
            boolean knows = known.contains(log), aside = blocked(log), gone = treesGivenUp.contains(BlockPos.asLong(log.getX() >> 2, 0, log.getZ() >> 2)),
                    out = unreachable(log);
            if (knows) isKnown++;
            if (aside) setAsideCount++;
            if (gone) givenUp++;
            if (out) unreachableCount++;
            if (why.size() >= 8) continue;
            String reason = !knows ? "not known" : keptOut(body, log, radius, p -> also.test(p) ? null : "the step's own filter").text();
            why.add(log.toShortString() + " " + reason + (gone ? ", tree given up" : ""));
        }
        if (logs == 0) return false;
        logsKeptOutLines++;
        logsKeptOutLast = "Stuck " + (lastTick - spellStart) + " ticks and its gather found no logs, with " + logs + " within 8 blocks of "
                + feet.toShortString() + ": " + isKnown + " known, " + setAsideCount + " set aside, " + givenUp + " given up, "
                + unreachableCount + " unreachable; " + String.join("; ", why);
        KindredMod.LOGGER.info("{} (spell {}){}", logsKeptOutLast, stuckSpells,
                missedBefore > 0 ? "; F-27a9: logged after " + missedBefore + " empty gather(s) this spell with no log within 8 blocks" : "");
        return true;
    }

    /** The first of the gather's rules that keeps a log out, and what it says of it ("until 123 after 2 failures"). */
    record KeptOut(String rule, String detail) {
        String text() { return detail.isEmpty() ? rule : rule + " " + detail; }
    }

    /**
     * Which of {@link #gatherable}'s rules first keeps {@code log} out of a gather of logs within {@code radius} from where
     * the player stands, in its order, with {@code filtered} naming the caller's own rule for a log it keeps out (null for
     * one it lets in). Diagnostic only: the gather itself asks {@link #gatherable}.
     */
    private KeptOut keptOut(NativePlayerBody body, BlockPos log, int radius, java.util.function.Function<BlockPos, String> filtered) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        long at = log.asLong();
        if (!world.isChunkLoaded(log)) return new KeptOut("not loaded", "");
        if (!world.getBlockState(log).isIn(BlockTags.LOGS)) return new KeptOut("no longer a log", "");
        if (blocked(log)) {
            return coverHeld.contains(at) ? new KeptOut("set aside: cover held", "")
                    : new KeptOut("set aside", "until " + cellsAside.blockedUntil().get(at) + " after " + cellsAside.failures().getOrDefault(at, 0) + " failures");
        }
        if (unreachable(log)) {
            var from = cellsAside.unreachableFrom(at);
            return new KeptOut("unreachable", "until " + cellsAside.unreachableUntil().get(at) + " from " + (from == null ? "-" : pos(from).toShortString()));
        }
        if (dangerous(log)) return new KeptOut("dangerous", "");
        if (log.equals(feet.down())) return new KeptOut("its own support", "");
        if (log.getSquaredDistance(feet) > radius * radius) return new KeptOut("beyond " + radius, "");
        if (log.getY() < feet.getY() && !Digger.landingWithin(new WorldDig(world), cell(log), cell(feet))) return new KeptOut("no landing under it", "");
        String own = filtered.apply(log);
        if (own != null) return new KeptOut(own, "");
        if (!mayWork(player, log)) return new KeptOut("may not work here", "");
        if (!harvestable(body, log)) return new KeptOut("not harvestable", "");
        if (log.getY() > feet.getY() + TRUNK_REACH) return new KeptOut("above its trunk reach", "");
        if (trunkFoot(world, log).isEmpty()) return new KeptOut(WorldKnowledge.builtIn(world, log) ? "built in" : "no trunk foot", "");
        // Stranded, its gather offers no walk at all, whichever log (F-22c73): said, so a usable log is not reported usable.
        if (stranded()) return new KeptOut("stranded", "from " + strandedAt.toShortString() + " after " + strandedWalks + " refused walks");
        return new KeptOut("usable", approaches.getOrDefault(at, 0) + " approaches");
    }

    /** For fixtures: how many known-logs-kept-out lines it has logged, and the last. */
    private int knownLogsLines;
    private String knownLogsLast;
    int knownLogsLinesForTest() { return knownLogsLines; }
    String knownLogsLastForTest() { return knownLogsLast; }

    /**
     * Diagnostic only, no decision reads it: a gather of logs within {@code radius} came back empty while it knows
     * logs, so a line, after {@code prefix}, of how many it knows, how many each rule kept out ({@link #keptOut}, the
     * caller's own named by {@code filtered}), and the nearest eight with theirs; false, with no line, when it knows no logs. For the
     * cabin fixture on #219's CI (capM-2): its build went "Explore west for logs" with a tree 21 blocks east, and
     * nothing said why the build's gather had passed it over. The caller logs it once a trip.
     */
    boolean knownLogsKeptOut(NativePlayerBody body, int radius, java.util.function.Function<BlockPos, String> filtered, String prefix) {
        standing(body);
        BlockPos feet = body.entity().getBlockPos();
        var known = new java.util.ArrayList<>(knowledge.all(WorldKnowledge.Kind.LOG));
        if (known.isEmpty()) return false;
        known.sort(java.util.Comparator.comparingDouble(p -> p.getSquaredDistance(feet)));
        var rules = new java.util.TreeMap<String, Integer>();
        var nearest = new java.util.ArrayList<String>();
        for (BlockPos log : known) {
            var kept = keptOut(body, log, radius, filtered);
            rules.merge(kept.rule(), 1, Integer::sum);
            if (nearest.size() < 8) {
                nearest.add(log.toShortString() + " (" + Math.round(Math.sqrt(log.getSquaredDistance(feet))) + " off) " + kept.text()
                        + (treesGivenUp.contains(BlockPos.asLong(log.getX() >> 2, 0, log.getZ() >> 2)) ? ", tree given up" : ""));
            }
        }
        knownLogsLines++;
        knownLogsLast = prefix + ": its gather within " + radius + " found no logs, with " + known.size() + " known from " + feet.toShortString()
                + ", kept out by " + rules + "; nearest: " + String.join("; ", nearest);
        KindredMod.LOGGER.info("{}", knownLogsLast);
        return true;
    }

    private Optional<Task> gatherFrom(NativePlayerBody body, WorldKnowledge.Kind kind, int radius, String what, boolean guarded,
                                      Predicate<BlockPos> also) {
        var player = body.entity();
        BlockPos feet = player.getBlockPos();
        Predicate<BlockPos> usable = gatherable(body, kind, radius, also);
        for (int candidate = 0; candidate < 4; candidate++) {
            var target = knowledge.nearest(player.getServerWorld(), kind, feet, usable);
            if (target.isEmpty()) return Optional.empty();
            BlockPos pos = target.get();
            if (breakableNow(body, pos, guarded)) {
                return Optional.of(new Task("native_break", coords(pos, Map.of("guarded", String.valueOf(guarded))),
                        "Mine " + what + " at " + pos.toShortString()));
            }
            var cover = obstruction(body, pos);
            if (cover.isPresent()) return Optional.of(breakAt(cover.get(), "Clear the way to " + what + " at " + pos.toShortString()));
            // Stranded, nothing it would have to walk to: the plan digs its own way on instead.
            if (stranded()) return Optional.empty();
            // Plans are re-evaluated often; only finished walks count as approaches. A walk that ended in reach without
            // a view of it (ore it cannot harvest yet in the way) closes in square beside it the second time.
            int tries = approaches.getOrDefault(pos.asLong(), 0);
            if (tries < 2) {
                // A log high over a cut trunk is further from any feet than a walk's reach: walk to where the trunk stood.
                var world = player.getServerWorld();
                BlockPos foot = kind == WorldKnowledge.Kind.LOG ? trunkFoot(world, pos).orElse(pos) : pos;
                if (pos.getY() - foot.getY() > 3 && world.getBlockState(foot).getCollisionShape(world, foot).isEmpty()) {
                    return Optional.of(go(foot, tries == 0 ? 1.5 : 0.0, false, "Walk under the " + what + " at " + pos.toShortString()));
                }
                // Over a trunk still standing, as the top log a tree seen far off is known by (F-25c4ap): no stand on the
                // ground is within a walk's reach of it, so walk to the trunk's foot, where the rest of the tree shows.
                if (pos.getY() - foot.getY() > 3) {
                    return Optional.of(go(foot, 1.5, false, "Walk to the foot of the trunk under the " + what + " at " + pos.toShortString()));
                }
                double range = tries == 0 ? 3.5 : pos.getY() > feet.getY() ? 1.5 : 1.0;
                return Optional.of(go(pos, range, false, "Walk to " + what + " at " + pos.toShortString()));
            }
            approaches.remove(pos.asLong());
            avoid(pos, true, lastTick);
        }
        return Optional.empty();
    }

    /**
     * Whether the player may work the block at {@code pos}: the world's own rule (spawn protection, the border) and, in a
     * faction world, its land's ({@link TerritoryGuard#mayChange}: a safe zone or another faction's land takes no edit).
     * The goal chooses what to gather and where to put things down by the rule the edit itself is checked by, so it does
     * not walk to logs it may not cut (M-06i). Outside a faction world the second part is always true.
     */
    static boolean mayWork(ServerPlayerEntity player, BlockPos pos) {
        return player.getServerWorld().canPlayerModifyAt(player, pos) && TerritoryGuard.mayChange(player, pos);
    }

    /**
     * A block of {@code kind} the goal would go and gather from where the player stands now: the one rule for both.
     * Whether an owned tool harvests a block depends on the kind of block and the inventory alone, so it is asked once
     * per kind of block for the predicate's life: one gather's search, or one stop's, within a tick, the inventory
     * unchanged through it. On seed 110 Factions the searches it filters were 9.4% of the server thread's samples, the
     * best-tool question 2.8% (M-06k); the answers are the same.
     */
    private Predicate<BlockPos> gatherable(NativePlayerBody body, WorldKnowledge.Kind kind, int radius, Predicate<BlockPos> also) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        BlockPos support = feet.down();
        var dig = new WorldDig(world);
        var harvest = new java.util.HashMap<BlockState, Boolean>();
        // Nor a block below its feet whose breaking would leave no ground within a safe drop under it, the dig-down's own
        // landing rule (landingWithin): on a floor one block thick over a drop, mined from round where it stood, it
        // stepped into the hole and fell thirty blocks (#224's CI, the back-off fixture's sky island; F-35l).
        return p -> !blocked(p) && !unreachable(p) && !dangerous(p) && !p.equals(support) && p.getSquaredDistance(feet) <= radius * radius
                && (p.getY() >= feet.getY() || Digger.landingWithin(dig, cell(p), cell(feet)))
                && also.test(p)
                && (kind != WorldKnowledge.Kind.OBSIDIAN || madeFromLava(world, p))
                && mayWork(player, p)
                && harvest.computeIfAbsent(world.getBlockState(p), state -> NativeBreakAction.bestTool(body, state) != -2)
                && (kind != WorldKnowledge.Kind.LOG || p.getY() <= feet.getY() + TRUNK_REACH && trunkFoot(world, p).isPresent()
                        // Held from under its roof: passed over until it is up, the climb next (F-25c4cr3).
                        && !logHold.held(p.getX(), p.getZ()));
    }

    /**
     * Under cover where it stands (F-25c4cr3): below ground, or in a pit or shaft of its own, its rim on three sides as it
     * sees them, and not just under where it last stood up.
     */
    private boolean logCovered(ServerPlayerEntity player) {
        BlockPos feet = player.getBlockPos();
        boolean below = underground(player);
        return logHold.covered(below, !below && inPit(player), feet.getX(), feet.getY(), feet.getZ());
    }

    /** A walk to logs, as {@link #gatherFrom} names its walks for {@code "logs"} (F-25c4cr3). */
    static boolean logWalk(String label) {
        return (label.startsWith("Walk to logs at ") || label.startsWith("Walk under the logs at ")
                || label.startsWith("Walk to the foot of the trunk under the logs at "));
    }

    /**
     * Where a player stands to chop {@code log}: on solid ground under its trunk, at most {@link #TRUNK_REACH} blocks
     * below it, through the trunk or the cells where its lower logs were cut. Nothing for logs held up by leaves, or
     * hanging higher, which would need a pillar, or for a column of logs built into something (touching planks, stairs,
     * slabs, a wall, a door, a fence, glass, a pane, wool or a bed, as a hut's corner post does; never cobblestone, dirt or
     * stone): a player short of logs cut the corner posts out of its own cabin (E-08d). Planning and gathering both use
     * it, so a log the player would not go for is never a tree in sight either. The core's rule (F-35f: {@code Sight}).
     */
    private static Optional<BlockPos> trunkFoot(ServerWorld world, BlockPos log) {
        return WorldKnowledge.trunkFoot(world, log);
    }

    /**
     * Obsidian that water and lava just made, still touching one of them, as opposed to somebody's build (or this
     * player's own portal frame), which is never mined for material.
     */
    private boolean madeFromLava(ServerWorld world, BlockPos pos) {
        if (portalSite != null) {
            for (int up = 0; up <= 4; up++) for (int across = 0; across <= 3; across++) if (portalSite.at(across, up).equals(pos)) return false;
        }
        for (Direction direction : Direction.values()) {
            var fluid = world.getFluidState(pos.offset(direction));
            if (fluid.isIn(FluidTags.LAVA) || direction != Direction.DOWN && fluid.isIn(FluidTags.WATER)) return true;
        }
        return false;
    }

    /** The first block between the player's eyes and an in-reach target, when the player could break it now. */
    private Optional<BlockPos> obstruction(NativePlayerBody body, BlockPos pos) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (eyeDistance(player, pos) > REACH) return Optional.empty();
        var hit = world.raycast(new RaycastContext(player.getEyePos(), Vec3d.ofCenter(pos), RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getBlockPos().equals(pos)) return Optional.empty();
        BlockPos first = hit.getBlockPos().toImmutable();
        if (blocked(first) || liquidNear(world, first) || !breakableNow(body, first)) return Optional.empty();
        return Optional.of(first);
    }

    /**
     * Underground, search by tunnelling along the current level; on the surface, walk out and look. Over the void
     * there is nothing to tunnel toward: a cut through a sky island only spends it.
     */
    /**
     * The search for water (F-35o). Under cover, as {@link #search}: its tunnel, then a walk to look. On the surface, with
     * no water it knows of, a walk to look, then a wider one (the eight ways round, farther), and only then its tunnel,
     * on its own floor, never a step down: from the surface its tunnel found water about one time in six, after hundreds
     * of steps (F-35o's count over E-40's iterations 20 and 21), and a step down there was back under the cover its climb
     * for water had just brought it out of.
     */
    private Optional<Task> searchForWater(NativePlayerBody body) {
        var player = body.entity();
        if (!groundBelow(player)) return search(body, "water");
        // Under cover the climb to the surface came first ({@link #waterUp}); here only when it had no way up, said why.
        if (underground(player)) {
            // Each tunnel says why it is not the climb, for the count: the night, its own tunnel held, or no way up.
            String why = night(player.getServerWorld()) ? "at night" : waterHeld() && waterDug.contains(lastFeet.asLong()) ? "on along its own"
                    : knowledge.nearest(player.getServerWorld(), WorldKnowledge.Kind.WATER, lastFeet,
                            water -> water.getSquaredDistance(lastFeet) <= WATER_NEAR * WATER_NEAR).isPresent() ? "toward water seen" : "no way up";
            return tunnel(body, "Tunnel for water (" + why + ")").or(() -> explore(body, "water"));
        }
        Optional<Task> look = explore(body, "water").or(() -> exploreWider(player, "water"));
        if (look.isPresent()) return look;
        int floor = digger.tunnelFloor();
        digger.tunnelFloor(player.getBlockY());
        try {
            return tunnel(body, "Tunnel for water (on the surface)");
        } finally {
            digger.tunnelFloor(floor);
        }
    }

    /**
     * A wider walk to look than {@link #explore(ServerPlayerEntity, String)}: the eight ways round, {@value #EXPLORE_WIDER}
     * blocks out, then the four between the ways it looks at first, its own distance out (F-35o). Bounded by ground, not
     * time: within the explore radius of home, and never to a place it has set aside or found no way to.
     */
    private Optional<Task> exploreWider(ServerPlayerEntity player, String what) {
        var world = player.getServerWorld();
        BlockPos anchor = home == null ? player.getBlockPos() : home;
        BlockPos feet = player.getBlockPos();
        // The ground there as it sees it from where it stands, as explore's (F-35m): a top out of its sight gives the walk
        // its own height, and the heightmap of a column it cannot see is never used. A sight line for each of its twelve.
        var looks = WorldKnowledge.looks(player, 12);
        for (int out : new int[] {EXPLORE_WIDER, 28}) {
            for (int way = 0; way < 8; way++) {
                if (out == 28 && way % 2 == 0) continue; // The four straight ways at 28 are explore's own.
                double angle = Math.toRadians(way * 45);
                int dx = (int) Math.round(-Math.sin(angle) * out), dz = (int) Math.round(-Math.cos(angle) * out);
                BlockPos ahead = feet.add(dx, 0, dz);
                if (!world.isChunkLoaded(ahead)) continue;
                if (Math.hypot(ahead.getX() - anchor.getX(), ahead.getZ() - anchor.getZ()) > EXPLORE_RADIUS) continue;
                Optional<BlockPos> top = looks.ground(ahead.getX(), ahead.getZ());
                if (top.isPresent() && NativeNavigator.unseen(world.getBlockState(top.get()))) continue;
                boolean onSurface = top.isPresent() && player.getBlockY() > top.get().getY() + 1 - 8;
                // Water it sees there is water it knows of, fetched before any walk to look; water it does not see is not read.
                if (onSurface && !world.getFluidState(top.get()).isEmpty()) continue;
                BlockPos target = new BlockPos(ahead.getX(), onSurface ? top.get().getY() + 1 : player.getBlockY(), ahead.getZ());
                if (blocked(target) || unreachable(target)) continue;
                return Optional.of(go(target, 3, true, "Explore wider for " + what));
            }
        }
        return Optional.empty();
    }

    /**
     * Under cover with no water it knows of, up to the surface first (F-35o's option 1), where {@link #searchForWater}
     * looks, the wider walk too, rather than its search's tunnel at depth: on 303, 707 and 505 in E-40's iteration 21
     * (`e40a21-2354e67`) that tunnel and the climb undid each other by turns, and filled no bucket. Its tunnel for water
     * comes only when the climb has no way up at all, said once for where it stands and why; and at night, as before,
     * lava or the daylight below it meanwhile. Not under cover, nothing here. In its own search's tunnel for water (the
     * hold, {@link #waterHeld}) nothing either: the search goes on rather than the climb undoing it.
     */
    private Optional<Task> waterUp(NativePlayerBody body) {
        var player = body.entity();
        if (!underground(player) && !(lastTick - waterClimbTick <= 200 && belowRim(player))) return Optional.empty();
        if (waterHeld() && waterDug.contains(lastFeet.asLong())) return Optional.empty();
        // Water it has seen close by, not yet reached: no climb away from it, its search digs on toward it. In a staged pit
        // its tunnel opened a cave's pool a block ahead before its floor there was dug, the walk to it found no way yet,
        // and its climb took it back out (NativeWaterCutGameTests, one run in six). The climb is for no water seen.
        if (knowledge.nearest(player.getServerWorld(), WorldKnowledge.Kind.WATER, lastFeet,
                water -> water.getSquaredDistance(lastFeet) <= WATER_NEAR * WATER_NEAR).isPresent()) return Optional.empty();
        if (night(player.getServerWorld())) return lavaMeanwhile(body).or(() -> daylightBelow(body));
        // Not back the way it came while its own dig for water lies within reach of the walk back: past the hold's eight
        // blocks the way back walked it into that dig again, its dig went on, and the two undid each other at that scale,
        // 76 to 149 walks back a run of 505's replay against 6 to 9 on main (F-35o).
        retraceBarred = waterDug.stream().anyMatch(cell -> BlockPos.fromLong(cell).getSquaredDistance(lastFeet) <= 20 * 20);
        // Water over its own ceiling on this climb is no reason to turn away (F-25c4dz). With an empty bucket, a block of its
        // own to put back, full air and half its health or more, the climb's own first step, its head room, is let through
        // for the water over it; that step is then taken as F-35g takes the water it saw over its head: the ceiling opened,
        // the bucket filled from the source behind it in plain sight, a block of its own put back, the tunnel let drain. It
        // does not turn away; it does not seek: the cell is the climb's own, and nothing of the water is read before it is
        // opened but the climb's own refusal of it. If that cannot be begun from here, the climb is as before.
        boolean emptyBucket = false;
        for (int slot = 0; slot < player.getInventory().size() && !emptyBucket; slot++) emptyBucket = player.getInventory().getStack(slot).isOf(Items.BUCKET);
        boolean guards = WaterOverGuard.met(emptyBucket, wayBlockSlot(player.getInventory()) >= 0, player.getAir(), player.getMaxAir(),
                player.getHealth(), player.getMaxHealth());
        digger.wantsWaterOver(guards);
        Optional<Task> up;
        try {
            up = wayUp(body, "Climb toward the surface for water");
        } finally {
            digger.wantsWaterOver(false);
        }
        if (up.isPresent() && up.get().label().endsWith(dev.kindred.core.route.Digger.INTO_THE_WATER)) {
            Optional<Task> open = openOverheadIf(body, true);
            if (open.isPresent()) {
                if (waterOverSaidAt != lastFeet.asLong() && (waterOverSaidTick == Long.MIN_VALUE || lastTick - waterOverSaidTick >= 20)) {
                    waterOverSaidAt = lastFeet.asLong();
                    waterOverSaidTick = lastTick;
                    KindredMod.LOGGER.info("F-25c4dz: water over its head on the climb for water at {}: the cover broken for the fill ({}: {})",
                            lastFeet.toShortString(), player.getName().getString(), open.get().label());
                }
                retraceBarred = false;
                waterClimbTick = lastTick;
                return open;
            }
            // Not begun from here (a mob in sight, not on its feet, its bucket with no room): the climb as before.
            try {
                up = wayUp(body, "Climb toward the surface for water");
            } finally {
                retraceBarred = false;
            }
        }
        retraceBarred = false;
        if (up.isPresent()) {
            waterClimbTick = lastTick;
            return up;
        }
        if (waterNoWayUpAt != lastFeet.asLong()) {
            waterNoWayUpAt = lastFeet.asLong();
            String why = noWayUpWhy(player);
            KindredMod.LOGGER.info("{} no way up for water at {}: {}", player.getName().getString(), lastFeet.toShortString(), why);
            event("No way up to the surface for water from " + lastFeet.toShortString() + ": " + why + "; its search tunnels instead");
        }
        return Optional.empty();
    }

    /** Where and when its marker was last said (F-25c4dz): once a place, at most once a second; and its seal's. */
    private long waterOverSaidAt = Long.MIN_VALUE, waterOverSaidTick = Long.MIN_VALUE, waterOverSealSaid = Long.MIN_VALUE;
    /** Whether the opening under way was the climb for water's own step (F-25c4dz), not water it saw (F-35g). */
    private boolean overheadFromClimb;

    /** How near seen water keeps the water fetch from climbing away from it (F-35o). */
    static final int WATER_NEAR = 16;

    /** While the water fetch asks for a way up with its own dig for water near: no walk back the way it came (F-35o). */
    private boolean retraceBarred;

    /** Where it last said it had no way up for water (F-35o), so that it says so once for each place. */
    private long waterNoWayUpAt = Long.MIN_VALUE;

    /** Why every way up was refused, as {@link #wayUpBy} tries them (F-35o). */
    private String noWayUpWhy(ServerPlayerEntity player) {
        var why = new java.util.ArrayList<String>();
        BlockPos gaveUpAt = digger.underWaterGaveUpAt() == null ? null : pos(digger.underWaterGaveUpAt());
        if (gaveUpAt != null && gaveUpAt.getSquaredDistance(lastFeet) <= 24 * 24) why.add("its climb gave up under the water at " + gaveUpAt.toShortString());
        else why.add("its climb found no step up");
        boolean dugNear = waterDug.stream().anyMatch(cell -> BlockPos.fromLong(cell).getSquaredDistance(lastFeet) <= 20 * 20);
        why.add(dugNear ? "its way back runs into its own dig for water" : trail.size() < 2 ? "no way back it came"
                : lastTick < retraceStalledUntil ? "its way back stalled" : "no way back higher than here");
        if (ownSeals.isEmpty()) why.add("no shelter of its own to open");
        else why.add("its shelter not to be opened");
        return String.join(", ", why);
    }

    /** How far out the wider walk to look goes first (F-35o). */
    static final int EXPLORE_WIDER = 56;

    /** Whether a step is one of the water fetch's own digs on along the ground for water (F-35o). */
    static boolean waterDigLabel(String label) {
        return label.startsWith("Tunnel for water") || label.startsWith("Cut through ") && label.contains(" for water");
    }

    /** The water fetch's hold begins here, if it has not already (F-35o). */
    private void waterHoldBegins() {
        if (waterHoldAt != null) return;
        waterHoldAt = lastFeet;
        waterHoldSeen = knowledge.count(WorldKnowledge.Kind.WATER);
        waterHoldBuckets = rescueBody == null ? -1 : ItemMoves.count(rescueBody.entity().getInventory(), Items.WATER_BUCKET);
    }

    /**
     * Whether the water fetch's hold is on (F-35o); ended, and forgotten, by a bucket filled, water newly seen, or the
     * player more than {@value #WATER_HOLD_OFF} blocks from where it began.
     */
    private boolean waterHeld() {
        if (waterHoldAt == null) return false;
        int buckets = rescueBody == null ? -1 : ItemMoves.count(rescueBody.entity().getInventory(), Items.WATER_BUCKET);
        boolean found = buckets > waterHoldBuckets && waterHoldBuckets >= 0 || knowledge.count(WorldKnowledge.Kind.WATER) > waterHoldSeen;
        if (!found && waterHoldAt.getSquaredDistance(lastFeet) <= WATER_HOLD_OFF * WATER_HOLD_OFF) return true;
        waterHoldAt = null;
        waterHoldSeen = -1;
        waterHoldBuckets = -1;
        // Moved off, the dig it made is still remembered: its way back is not walked into it again ({@link #waterUp}).
        if (found) waterDug.clear();
        return false;
    }

    private Optional<Task> search(NativePlayerBody body, String what) {
        var player = body.entity();
        if (!groundBelow(player)) return explore(player, what);
        if (underground(player)) return tunnel(body, "Tunnel for " + what).or(() -> explore(body, what));
        return explore(body, what).or(() -> tunnel(body, "Tunnel for " + what));
    }

    /** A walk out over the surface to look for {@code what}, as the goal looks for a tree it has not seen (E-08c). */
    Optional<Task> lookFor(NativePlayerBody body, String what) {
        standing(body);
        return groundBelow(body.entity()) && !underground(body.entity()) ? explore(body.entity(), what) : Optional.empty();
    }

    /**
     * Walk out to look, and when walking keeps ending where it started (hemmed in by leaves, trunks or a drop the
     * routes cannot cross), cut a two-high way through along the heading, as a person would.
     */
    /** F-25c4ea: health under which the food floor offers nothing; hurt, food at hand and healing come first. */
    static final float FLOOR_HEALTH = 12;
    /** F-25c4ea: the one look for animals of this floor spell, its target; whether it was walked and found none. */
    private BlockPos floorLook;
    /** The way that look goes, from where it was taken; and the ways that have just led one to a fight or a death (F-25c6k10). */
    private FoodLook.Way floorLookWay;
    private final FoodLook floorLooks = new FoodLook();
    /** For fixtures: the food floor's look now, null with none (F-25c6k10). */
    BlockPos floorLookForTest() { return floorLook; }
    /** F-25c4ej: where that look's heading began, the ways it has been or cannot go, how many it has walked out; when it was spent. */
    private BlockPos floorLookFrom;
    private final java.util.EnumSet<FoodLook.Way> floorLookTried = java.util.EnumSet.noneOf(FoodLook.Way.class);
    private int floorLookHeadings;
    private long floorSpentAt;
    private boolean floorSpentIron;
    private boolean floorSpent, floorOn;
    private int floorHeld = -1;
    private long floorToldAt = Long.MIN_VALUE / 2;

    /** Whether a plan's step is the food floor's (F-25c4ea), by its words. */
    static boolean floorStep(String why) {
        return why.equals(PortalRunPlanner.FLOOR_BELOW) || why.equals(dev.kindred.core.survival.StrongholdRunPlanner.FLOOR_THROUGH)
                || why.equals(dev.kindred.core.survival.StrongholdRunPlanner.FLOOR_THROUGH_HUNT);
    }

    /**
     * The food floor's step (F-25c4ea): under {@link PortalRunPlanner#FOOD_FLOOR} edible items, before going below or
     * through. Only in the Overworld, out of the ground, by day, not while its frame is cast, and at {@link #FLOOR_HEALTH} or more: hurt, the eating,
     * healing and the climb for food that come before it are as they were, and it gives nothing. Then game in sight or
     * lately seen, fish at water close by, and for the look step one look for animals a spell ({@link #floorLook}); none
     * found, the floor is spent until it holds more food, has its first iron pickaxe, or {@link FoodStock#LOOK_EVERY} on,
     * and the work goes on. Its time is {@link FoodStock}'s (F-25c4ej).
     */
    private Optional<Task> foodFloor(PortalRunPlanner.Step step, PortalRunSnapshot s, NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        String not = player.getHealth() < FLOOR_HEALTH ? "hurt" : !world.getDimension().hasSkyLight() ? "no sky here" : night(world) ? "night"
                : underground(player) ? "below ground" : inPit(player) ? "in a pit"
                // Not in the middle of its frame's cast or generator: a fish at the cast's own water, then the cast,
                // left it in the cast's standing-water loop for a whole spell (corpus e40a20 404 kindred-127500, gate
                // 50857168234, 3 of 3 against main's 0).
                : obsidianSite != null || generator != null || generatorPlan != null ? "casting its frame"
                // Hungry with nothing to eat, at its crossing the trip's own hold for food has it (F-25c6j1): its look and
                // the hold's climb out took turns, each walking it back from the other's, until the hold gave up and it
                // went through hungry (#723's CI, NativeHungryCrossingGameTests Forager, job 157180318673).
                : !step.why().equals(PortalRunPlanner.FLOOR_BELOW) && s.edibleFood() == 0
                        && player.getHungerManager().getFoodLevel() <= StrongholdLeg.HUNGRY_CROSSING ? "its crossing held for food (F-25c6j1)"
                : null;
        if (not != null) {
            if (lastTick - floorToldAt >= 20) {
                floorToldAt = lastTick;
                KindredMod.LOGGER.info("{} food floor: {} of {} edible, not offered ({}) (F-25c4ea)", player.getName().getString(), s.edibleFood(),
                        PortalRunPlanner.FOOD_FLOOR, not);
            }
            return Optional.empty();
        }
        boolean iron = s.pickaxeTier() >= 3;
        if (s.edibleFood() > floorHeld && floorHeld >= 0
                || floorSpent && (lastTick - floorSpentAt >= FoodStock.LOOK_EVERY || iron && !floorSpentIron)) floorLookAfresh();
        floorHeld = s.edibleFood();
        who = player.getName().getString();
        floorOn = true;
        boolean look = !step.why().equals(dev.kindred.core.survival.StrongholdRunPlanner.FLOOR_THROUGH_HUNT);
        String before = step.why().equals(PortalRunPlanner.FLOOR_BELOW) ? "going below" : "going through";
        Optional<Task> task = hunt(body);
        if (task.isEmpty() && look) task = fish(body);
        if (task.isEmpty() && look && !floorSpent && groundBelow(player)) {
            task = floorLook(player, s, before, iron);
        }
        if (lastTick - floorToldAt >= 20) {
            floorToldAt = lastTick;
            // Every act said, at most once a second: the step it gives, or that it gives none (nothing in sight, no water,
            // its one look spent), so a run with the floor in it and no line has none of its acts.
            String what = task.map(Task::label).orElse(floorSpent ? "nothing: its one look spent" : look ? "nothing: no game, water or ground to look on" : "nothing: no game in sight");
            KindredMod.LOGGER.info("{} food floor: {} of {} edible, before {}; {}; holds {} of {} points (F-25c4ea)", player.getName().getString(), s.edibleFood(),
                    PortalRunPlanner.FOOD_FLOOR, before, what, s.foodPoints(), FoodStock.LOW);
        }
        return task;
    }

    /**
     * The food floor's look for animals out of sight (F-25c4ej, slice B): leg after leg along one heading, up to
     * {@link FoodStock#LOOK_REACH} from where it began, then along one other, each the way it has stood least and none that
     * has just led to a fight or a death (F-25c6k10). A way it cannot get {@link FoodStock#LOOK_LEAST} out along is no
     * heading walked: it tries another. Game seen on the way is hunted before the next leg. Empty once the look is spent.
     */
    private Optional<Task> floorLook(ServerPlayerEntity player, PortalRunSnapshot s, String before, boolean iron) {
        BlockPos feet = player.getBlockPos();
        if (!foodStock.mayLook(lastTick, iron)) return floorLookSpent(player, s, before, iron, "its time up");
        if (floorLook != null) {
            boolean there = feet.getSquaredDistance(floorLook) <= 4 * 4;
            if (!there && !blocked(floorLook) && !unreachable(floorLook)) {
                foodStock.looked(lastTick, iron);
                return Optional.of(go(floorLook, 3, true, "Explore for animals, food before " + before));
            }
            floorLook = null;
            if (!there || out(feet) >= FoodStock.LOOK_REACH) floorHeadingOver(player, feet);
        }
        while (floorLookHeadings < FoodStock.LOOK_HEADINGS) {
            if (floorLookWay == null) {
                if (floorLooks.spent(lastTick)) {
                    KindredMod.LOGGER.info("{} food floor: every way it looked led to a fight; no look, on with {} on {} of {} (F-25c6k10)",
                            player.getName().getString(), before, s.edibleFood(), PortalRunPlanner.FOOD_FLOOR);
                    floorSpend(iron);
                    return Optional.empty();
                }
                var not = java.util.EnumSet.copyOf(floorLookTried);
                not.addAll(floorLooks.passedOver(lastTick));
                floorLookWay = FoodLook.freshest(not, way -> stoodAlong(feet, way));
                if (floorLookWay == null) break;
                floorLookFrom = feet.toImmutable();
            }
            Optional<Task> leg = explore(player, "animals", java.util.EnumSet.complementOf(java.util.EnumSet.of(floorLookWay)));
            if (leg.isPresent()) {
                floorLook = position(leg.get().args());
                foodStock.looked(lastTick, iron);
                return leg;
            }
            floorHeadingOver(player, feet);
        }
        return floorLookSpent(player, s, before, iron, "none found");
    }

    /** How far {@code feet} is from where its look's heading began, across the ground. */
    private double out(BlockPos feet) {
        return floorLookFrom == null ? 0 : Math.hypot(feet.getX() - floorLookFrom.getX(), feet.getZ() - floorLookFrom.getZ());
    }

    /** One heading of its look over: walked out, it counts, and the way back is no other; else only passed over (F-25c4ej). */
    private void floorHeadingOver(ServerPlayerEntity player, BlockPos feet) {
        if (floorLookWay == null) return;
        boolean walked = out(feet) >= FoodStock.LOOK_LEAST;
        KindredMod.LOGGER.info("{} food floor: its look {} ended at {}, {} blocks out{} (F-25c4ej)", player.getName().getString(),
                floorLookWay.name().toLowerCase(java.util.Locale.ROOT), feet.toShortString(), (int) out(feet), walked ? "" : ", no heading");
        floorLookTried.add(floorLookWay);
        if (walked) {
            floorLookTried.add(FoodLook.back(floorLookWay));
            floorLookHeadings++;
        }
        floorLookWay = null;
    }

    private Optional<Task> floorLookSpent(ServerPlayerEntity player, PortalRunSnapshot s, String before, boolean iron, String why) {
        KindredMod.LOGGER.info("{} food floor: its one look for animals ended at {}, {}; on with {} on {} of {} (F-25c4ea)",
                player.getName().getString(), player.getBlockPos().toShortString(), why, before, s.edibleFood(), PortalRunPlanner.FOOD_FLOOR);
        floorSpend(iron);
        return Optional.empty();
    }

    private void floorSpend(boolean iron) {
        floorLookAfresh();
        floorSpent = true;
        floorSpentAt = lastTick;
        floorSpentIron = iron;
    }

    /** Its look forgotten, and a new one to take. */
    private void floorLookAfresh() {
        floorSpent = false;
        floorLook = null;
        floorLookWay = null;
        floorLookTried.clear();
        floorLookHeadings = 0;
    }

    /** How many places it has stood along {@code way} from {@code feet}, three across, as far as a look goes: its own record. */
    private int stoodAlong(BlockPos feet, FoodLook.Way way) {
        var heading = Direction.valueOf(way.name());
        var side = heading.rotateYClockwise();
        int stood = 0;
        for (int along = 16; along <= FoodStock.LOOK_REACH; along += 8) for (int across = -8; across <= 8; across += 8) for (int dy = -8; dy <= 8; dy += 8) {
            BlockPos at = feet.offset(heading, along).offset(side, across).up(dy);
            if (seenCells.contains(BlockPos.asLong(at.getX() >> 3, at.getY() >> 3, at.getZ() >> 3))) stood++;
        }
        return stood;
    }

    /** F-25c4ej: its stops at herds, whether a teammate in sight is short, and what was last said of them. */
    private final FoodStock foodStock = new FoodStock();
    private boolean mateShort, stocking;
    private long stockNoneToldAt = Long.MIN_VALUE / 2, stockToldAt = Long.MIN_VALUE / 2, pointsToldAt = Long.MIN_VALUE / 2;
    private int pointsTold = -1;

    /** The food points it holds: what each piece it would eat gives, as it is (F-25c4ej). */
    static int foodPoints(ServerPlayerEntity player) {
        int points = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            var food = stack.isEmpty() ? null : stack.get(DataComponentTypes.FOOD);
            if (food != null && safeFood(stack)) points += stack.getCount() * food.nutrition();
        }
        return points;
    }

    /** When it was last on the errand hurt and out of food, and how long off it makes the next one a new one (F-25c4ey, log only). */
    private long hungryErrandAt = Long.MIN_VALUE / 2;
    private static final int HUNGRY_ERRAND_APART = 1200;

    /**
     * As a player sets out hurt and out of food (F-25c4ey, log only), once an errand: its health, food and armour, and what it
     * knows of that could feed it, with how far that is: an animal in sight or seen in the last minute, water it has seen, a
     * rod or the makings of one. Read from its own memory and sight; nothing is asked of the world beyond that.
     */
    private void hungryErrandSaid(ServerPlayerEntity player, PortalRunSnapshot s, String first) {
        boolean on = lastTick - hungryErrandAt <= HUNGRY_ERRAND_APART;
        hungryErrandAt = lastTick;
        if (on) return;
        BlockPos feet = player.getBlockPos();
        var inSight = gameInSight(player, animal -> false).stream().mapToDouble(animal -> animal.getBlockPos().getSquaredDistance(feet)).min();
        var seen = gameSeen.values().stream().filter(game -> lastTick - game.tick() <= GAME_MEMORY)
                .mapToDouble(game -> game.at().getSquaredDistance(feet)).min();
        var water = knowledge.all(WorldKnowledge.Kind.WATER).stream().mapToDouble(at -> at.getSquaredDistance(feet)).min();
        String rod = player.getInventory().count(Items.FISHING_ROD) > 0 ? "held" : rodMakings(player) ? "could be made" : "none";
        KindredMod.LOGGER.info("{} sets out hurt and out of food at {}: health {}, food {}, armour {}, sword tier {}; an animal in sight {}, seen lately {}; water {}; a rod {}; {} (F-25c4ey)",
                player.getName().getString(), feet.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()),
                player.getHungerManager().getFoodLevel(), player.getArmor(), s.swordTier(), off(inSight), off(seen), off(water), rod, first);
    }

    /** A squared distance in words: how many blocks off, or none. */
    private static String off(java.util.OptionalDouble squared) {
        return squared.isEmpty() ? "none" : Math.round(Math.sqrt(squared.getAsDouble())) + " off";
    }

    /** What its bag holds in points, said when it changes, at most once a second (F-25c4ej's live measure). */
    private void foodHeldSaid(ServerPlayerEntity player, int items) {
        int points = foodPoints(player);
        if (points == pointsTold || lastTick - pointsToldAt < 20) return;
        pointsTold = points;
        pointsToldAt = lastTick;
        KindredMod.LOGGER.info("{} food in the bag: {} points, {} items, at Y {} (F-25c4ej)", player.getName().getString(), points, items, player.getBlockY());
    }

    /**
     * Food for the work ahead, taken while animals are at hand (F-25c4ej, slice A): on the surface, by day, armed, not hurt
     * and not casting, with game or its meat in sight, it hunts on until {@link FoodStock#FULL} points, within
     * {@link FoodStock}'s times. With a teammate in sight who is short it stops at {@link FoodStock#LOW}; from there it
     * leaves the last two of a kind. The plan's own small stock (3 items, 6 for work below) is as it was where this gives
     * nothing.
     */
    private Optional<Task> stockFood(NativePlayerBody body, PortalRunSnapshot s, long tick) {
        var player = body.entity();
        boolean iron = s.pickaxeTier() >= 3;
        int points = foodPoints(player);
        var verdict = foodStock.verdict(tick, points, mateShort, iron);
        if (verdict == FoodStock.Verdict.STOP_OVER) foodStock.rest(tick);
        if (verdict != FoodStock.Verdict.ON) return stockEnds(player, points, verdict.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '));
        if (!armed(player) || player.getHealth() < FLOOR_HEALTH || !player.getServerWorld().getDimension().hasSkyLight() || !groundBelow(player)
                || underground(player) || inPit(player) || obsidianSite != null || generator != null || generatorPlan != null
                || s.portalLit() && !endGoal() || crossingHolds(player, s)) {
            return stockEnds(player, points, "not here");
        }
        // The last two of a kind left, by what is in sight now.
        var kinds = kindsInSight(player);
        java.util.function.Predicate<PassiveEntity> spare = animal -> FoodStock.spared(points, kinds.getOrDefault(animal.getType(), 0));
        // Only what is in sight: a walk back to where game was last seen is the plan's own, for the food it needs.
        if (foodDrops(player).isEmpty() && gameInSight(player, spare).isEmpty()) return stockEnds(player, points, kinds.isEmpty() ? "no game in sight" : "the last two left");
        Optional<Task> task = hunt(body, spare).filter(t -> setAside.getOrDefault(t, Long.MIN_VALUE) <= tick);
        if (task.isEmpty() && !stocking && tick - stockNoneToldAt >= 20) {
            stockNoneToldAt = tick;
            KindredMod.LOGGER.info("{} food stock: asked for a hunt at {} points, its step set aside, none given (F-25c4ej)", player.getName().getString(), points);
        }
        if (task.isEmpty()) return stockEnds(player, points, "no way to it");
        foodStock.took(tick, iron);
        stocking = true;
        if (tick - stockToldAt >= 20) {
            stockToldAt = tick;
            KindredMod.LOGGER.info("{} food stock: {} of {} points{}; {} (F-25c4ej)", player.getName().getString(), points, FoodStock.target(mateShort),
                    mateShort ? ", a teammate short" : "", task.get().label());
        }
        return task;
    }

    /**
     * At its crossing, hungry with nothing to eat: the trip's own hold for food has it (F-25c6j1), its hunt, its way back to
     * game it saw and its clock. Stocking up took the hunt over there, and let it go once the cow was out of sight. So hungry
     * the trip's own steps get food first at every stage, so the stage is not asked: here it is still the last plan's.
     */
    private boolean crossingHolds(ServerPlayerEntity player, PortalRunSnapshot s) {
        return endGoal() && stronghold.active(player) && s.edibleFood() == 0 && player.getHungerManager().getFoodLevel() <= StrongholdLeg.HUNGRY_CROSSING;
    }

    /** Its stop at a herd over, said once (F-25c4ej). */
    private Optional<Task> stockEnds(ServerPlayerEntity player, int points, String why) {
        if (stocking) KindredMod.LOGGER.info("{} food stock: ends at {} points: {} (F-25c4ej)", player.getName().getString(), points, why);
        stocking = false;
        return Optional.empty();
    }

    /**
     * Its look for animals ended by {@code what}, a fight or a death (F-25c6k10): forgotten, and that way passed over by the
     * next, from where it then stands. Kept, it was taken up again after every fight and in every life.
     */
    private void floorLookTrouble(String what, long tick) {
        if (floorLook == null) return;
        floorLooks.trouble(floorLookWay, tick);
        KindredMod.LOGGER.info("{} food floor: its look {} to {} ended by {}; the next goes another way (F-25c6k10)", who,
                floorLookWay.name().toLowerCase(java.util.Locale.ROOT), floorLook.toShortString(), what);
        floorLook = null;
        floorLookWay = null;
    }

    /** The food floor held again (F-25c4ea): said once, and its look forgotten. */
    private void foodFloorHeld(ServerPlayerEntity player, int edible) {
        if (!floorOn || foodPoints(player) < FoodStock.LOW) return;
        KindredMod.LOGGER.info("{} food floor: holds {} edible, the floor met (F-25c4ea)", player.getName().getString(), edible);
        floorOn = false;
        floorLookAfresh();
        floorHeld = -1;
    }

    private Optional<Task> explore(NativePlayerBody body, String what) {
        var player = body.entity();
        // Over the void a cut leads nowhere and spends the island.
        if (exploreStalls >= 2 && exploreHeading != null && groundBelow(player)) {
            digDirection(exploreHeading);
            // Along the ground it stands on, never a step down: from the rim of a pit it had climbed, the step down was
            // back into the pit, and its climb out again, by turns (F-25c4an).
            int floor = digger.tunnelFloor();
            digger.tunnelFloor(player.getBlockY());
            try {
                Optional<Task> cut = tunnel(body, "Cut through " + exploreHeading.asString() + " for " + what);
                if (cut.isPresent()) return cut;
            } finally {
                digger.tunnelFloor(floor);
            }
        }
        return explore(player, what);
    }

    /**
     * The last look for animals planned, by (feet, where it last had the sky, the look's target): searched once for them.
     * The target too: a look west refused there, the look north from the same spot took the west one's answer and
     * walked down unplanned (F-22c65).
     */
    private long lookPlannedFrom = Long.MIN_VALUE, lookPlannedAnchor = Long.MIN_VALUE, lookPlannedTarget = Long.MIN_VALUE;
    private boolean lookPlannedDown;

    /**
     * Whether a look for animals, planned from where it stands, ends lower than {@code anchor}: one search of the
     * navigator's, kept for that spot, that anchor and that look (F-22c65).
     */
    private boolean lookGoesDown(ServerPlayerEntity player, Task look, BlockPos anchor) {
        BlockPos feet = player.getBlockPos();
        BlockPos target = new BlockPos(Integer.parseInt(look.args().get("x")), Integer.parseInt(look.args().get("y")), Integer.parseInt(look.args().get("z")));
        if (feet.asLong() == lookPlannedFrom && anchor.asLong() == lookPlannedAnchor && target.asLong() == lookPlannedTarget) return lookPlannedDown;
        // As the walk itself searches: its node budget and reach, to within its range of the target.
        var path = new NativeNavigator(player.getServerWorld(), NativeNavigator.MAX_SAFE_DROP).throughDoors()
                .find(feet, target, at -> at.getSquaredDistance(target) <= 9, NativeNavigator.DEFAULT_MAX_NODES, 96);
        BlockPos end = path.nodes().isEmpty() ? feet : path.nodes().getLast();
        // Lower than there: a step down off its own stair's step onto a ledge of the cut, and back, came down past it to the
        // cut's floor (F-22c65). A walk that goes nowhere, against a wall it cannot get past, ends level with it and is the
        // look's own to give up (its stalls cut a way through), as on a cave's floor under a roof (F-25c4ag).
        boolean down = end.getY() < anchor.getY();
        lookPlannedFrom = feet.asLong();
        lookPlannedAnchor = anchor.asLong();
        lookPlannedTarget = target.asLong();
        lookPlannedDown = down;
        KindredMod.LOGGER.info("{} hungry look planned from {} ({} of {} nodes, ends {}{}), the sky last at {}: {}", player.getName().getString(),
                feet.toShortString(), path.nodes().size(), path.expanded(), end.toShortString(), path.complete() ? "" : ", incomplete",
                anchor.toShortString(), down ? "climbs on" : "looks");
        return down;
    }

    /**
     * Enclosed below its rim (F-25c6q2, {@link dev.kindred.core.route.Rim}): open sky over its head, and every stand a walk
     * reaches from its feet inside nine by nine by nine. Read only when the goal's last resort is reached, never each tick:
     * at most 729 stands and the blocks round them. Stateless, so its own climb's cuts keep it enclosed until the lip.
     */
    private static boolean enclosedBelowRim(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        return dev.kindred.core.route.Rim.enclosedBelowRim(world.getDimension().hasSkyLight(), world.isSkyVisible(feet.up()),
                NativeNavigator.cell(feet), new dev.kindred.core.route.Rim.Ground() {
                    private boolean solid(int x, int y, int z) {
                        BlockState state = world.getBlockState(new BlockPos(x, y, z));
                        return state.blocksMovement();
                    }
                    private boolean clear(int x, int y, int z) {
                        BlockState state = world.getBlockState(new BlockPos(x, y, z));
                        return !state.blocksMovement() && state.getFluidState().isEmpty();
                    }
                    @Override public boolean wall(int x, int y, int z) { return solid(x, y, z); }
                    @Override public boolean stand(int x, int y, int z) { return solid(x, y - 1, z) && clear(x, y, z) && clear(x, y + 1, z); }
                });
    }

    static boolean underground(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        // The Nether has a roof everywhere and no surface to climb to: none of the Overworld's below-ground rules apply.
        if (!world.getDimension().hasSkyLight()) return false;
        BlockPos feet = player.getBlockPos();
        // Below the ground surface (leaves do not count as cover) with no open sky: a shaft or a cave, not a forest floor.
        return !world.isSkyVisible(feet.up()) && feet.getY() < world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ()) - 2;
    }

    /** How far off a player on open ground sees trees on the skyline, past its sweep's 32 blocks (F-25c4ap). */
    static final int TREE_SIGHT = 96;
    private long treeLookTick = Long.MIN_VALUE / 2, treeSince;
    private BlockPos treeSeen;
    /** Trees given up, by four-block column, after a minute's walking did not get to them. */
    private final Set<Long> treesGivenUp = new HashSet<>();
    /** Trees as far apart as this are told of apart: a stand of trees is told of once (F-25c4cc). */
    static final int TREES_APART = 48;
    /** Where it has cut logs and told its team of trees, and the trees cut at not yet told of (F-25c4cc). */
    private final List<BlockPos> treesTold = new java.util.ArrayList<>();
    private BlockPos treesFound;
    /** Trees a teammate told it it found and cut at, walked to when it needs logs and sees none (F-25c4cc). */
    private BlockPos toldTrees;
    private String toldTreesBy;
    private long toldTreesSince;
    private double toldTreesBest;

    /** Trees it has cut logs at and not yet told its team of, taken once by the runtime, which tells them (F-25c4cc). */
    Optional<BlockPos> takeTreesFound() {
        BlockPos found = treesFound;
        treesFound = null;
        return Optional.ofNullable(found);
    }

    /** A teammate's word of trees it found and cut logs at: the nearer of those it is told of is kept (F-25c4cc). */
    void toldOfTrees(BlockPos at, String by, long tick) {
        if (at == null || treesGivenUp.contains(BlockPos.asLong(at.getX() >> 2, 0, at.getZ() >> 2))) return;
        if (toldTrees != null && (toldTrees.isWithinDistance(at, TREES_APART)
                || lastFeet != null && toldTrees.getSquaredDistance(lastFeet) <= at.getSquaredDistance(lastFeet))) return;
        toldTrees = at.toImmutable();
        toldTreesBy = by;
        toldTreesSince = tick;
        toldTreesBest = Double.MAX_VALUE;
    }

    /**
     * Short of logs with no tree in view, to the trees a teammate told it of, a leg at a time, as a player goes where a
     * friend says the trees are: no farther on its own than its explore round home goes, where in a desert there may be
     * none. Given up once it comes within its sweep of them and the gather finds no log there, or after two minutes with no
     * ground gained. In E-40's iteration 12 (`e40a12-66a7c0a`) on the desert seed 31102026 Echo cut its first logs 150
     * blocks from spawn in the first minute; Kindred looked for trees all run and never made a table (F-25c4cc).
     */
    private Optional<Task> toldTrees(NativePlayerBody body) {
        if (toldTrees == null || body.entity().getServerWorld().getRegistryKey() != net.minecraft.world.World.OVERWORLD) return Optional.empty();
        double off = Math.hypot(toldTrees.getX() - lastFeet.getX(), toldTrees.getZ() - lastFeet.getZ());
        if (off < toldTreesBest - 2) {
            toldTreesBest = off;
            toldTreesSince = lastTick;
        }
        if (off <= WorldKnowledge.HORIZONTAL_RADIUS / 2.0 || lastTick - toldTreesSince > 2400) {
            treesGivenUp.add(BlockPos.asLong(toldTrees.getX() >> 2, 0, toldTrees.getZ() >> 2));
            toldTrees = null;
            return Optional.empty();
        }
        BlockPos to = off > 40 ? legToward(lastFeet, toldTrees, 40) : toldTrees;
        Task walk = go(to, 3, true, "Walk to the trees " + toldTreesBy + " found at " + toldTrees.toShortString());
        return setAside(walk) ? Optional.empty() : Optional.of(walk);
    }

    /** Lava it filled its cast's bucket at and has told its team of, and the one not yet told of, taken once by the runtime (F-25c4dm). */
    private final List<BlockPos> lavaTold = new java.util.ArrayList<>();
    private BlockPos lavaFound;
    /** Sites this close together are one: a pool is told of once, however many of its sources are filled at. */
    static final int LAVA_APART = 16;
    /** Lava a teammate told it it filled a bucket at: walked toward, short of lava with none seen, before the blind hunt (F-25c4dm). */
    private BlockPos toldLava;
    private String toldLavaBy = "";
    private long toldLavaSince, toldLavaNear = -1;
    private double toldLavaBest, toldLavaWalkFrom = -1;
    private String toldLavaRefused;
    private boolean toldLavaWalkEnded, toldLavaLogged;
    /**
     * Near the told place, its walk onto the told cell itself ended (F-25c4dm2). Known by that walk's own label: asked for
     * while the walk toward it was still going, the walk that then ended was the earlier one, and staged it was taken for
     * this, and nothing walked it on round the corner.
     */
    private boolean toldLavaOntoEnded;
    /** Told walks cut short for its safety, this told place (F-25c4dm2). */
    private int toldLavaRetreats;
    /** The task the runtime last cut short for the body's safety, a hazard's retreat or a fall to break (F-25c4dm2). */
    private Task cutForSafety;

    /** The runtime's word that {@code task} was cut short for the body's own safety: told before the task's end (F-25c4dm2). */
    void cutForSafety(Task task) {
        cutForSafety = task;
    }
    /** Told sites set aside for the rest of the run, by the four-block column of each. */
    private final Set<Long> toldLavaAside = new HashSet<>();
    private String who = "";
    private static final String TOLD_LAVA_WALK = "Cast: walk to the lava ", TOLD_LAVA_LOOK = "Cast: look for the lava ", TOLD_LAVA_ONTO = ", onto the place told";

    /** Lava it filled its cast's bucket at and has not yet told its team of, taken once by the runtime, which tells them (F-25c4dm). */
    Optional<BlockPos> takeLavaFound() {
        BlockPos found = lavaFound;
        lavaFound = null;
        return Optional.ofNullable(found);
    }

    /**
     * A teammate's word of lava it filled a bucket at, for a cast: the nearer of those it is told of is kept, never one it
     * has set aside. A heading, not a sighting: nothing is known of the lava until it sees it for itself (F-25c4dm).
     */
    void toldOfLava(BlockPos at, String by, long tick) {
        if (at == null || toldLavaAside.contains(BlockPos.asLong(at.getX() >> 2, 0, at.getZ() >> 2))) return;
        if (toldLava != null && (toldLava.isWithinDistance(at, LAVA_APART)
                || lastFeet != null && toldLava.getSquaredDistance(lastFeet) <= at.getSquaredDistance(lastFeet))) return;
        toldLava = at.toImmutable();
        toldLavaBy = by;
        toldLavaSince = tick;
        toldLavaBest = Double.MAX_VALUE;
        toldLavaNear = -1;
        toldLavaWalkFrom = -1;
        toldLavaRefused = null;
        toldLavaWalkEnded = false;
        toldLavaLogged = false;
        toldLavaOntoEnded = false;
        toldLavaRetreats = 0;
        event("told of lava at " + at.toShortString() + " by " + by, false);
    }

    /** The lava a teammate told it of, for fixtures: none once it got there or set it aside. */
    BlockPos toldLavaForTest() { return toldLava; }

    /** Its own bucket filled at lava, told of once a pool; filled at lava it was told of, it got there; a walk there that ended, judged. */
    private void lavaTaskFinished(Task task, boolean completed, String why) {
        if (completed && "native_bucket".equals(task.skill()) && task.label().equals("Cast: fill a bucket with lava") && position(task.args()) != null) {
            BlockPos filled = position(task.args()).toImmutable();
            if (lavaTold.stream().noneMatch(told -> told.isWithinDistance(filled, LAVA_APART))) {
                if (lavaTold.size() < 64) lavaTold.add(filled);
                lavaFound = filled;
            }
            if (toldLava != null && toldLava.isWithinDistance(filled, LAVA_APART)) {
                KindredMod.LOGGER.info("{} reached the lava {} told it of at {}: its bucket filled at {}", who, toldLavaBy, toldLava.toShortString(), filled.toShortString());
                toldLava = null;
            }
        }
        if (toldLava != null && "native_goto".equals(task.skill()) && task.label().startsWith(TOLD_LAVA_WALK)) {
            // Cut short by the body's own retreat from a hazard (the runtime's own word, cutForSafety, not its message), the
            // walk ended where it got to; it was not refused. Staged, the walk onto the told cell was cancelled so beside the
            // pool, the told place was set aside as refused, and the hunt dug down before its sight had the pool. Once a told
            // place: cut short so again, a place it cannot safely go to is refused and set aside, never walked into again
            // and again (F-25c4dm2).
            boolean retreated = !completed && task.equals(cutForSafety) && toldLavaRetreats++ < 1;
            if (!completed && task.equals(cutForSafety) && !retreated) why = "cut short for its safety twice on the way";
            if ((completed || retreated) && task.label().endsWith(TOLD_LAVA_ONTO)) toldLavaOntoEnded = true;
            if (completed || retreated) toldLavaWalkEnded = true;
            else toldLavaRefused = why == null || why.isBlank() ? "its walk there did not go" : why;
        }
        if (task.equals(cutForSafety)) cutForSafety = null;
    }

    private void setToldLavaAside(String reason) {
        toldLavaAside.add(BlockPos.asLong(toldLava.getX() >> 2, 0, toldLava.getZ() >> 2));
        KindredMod.LOGGER.info("{} sets aside the lava {} told it of at {}: {}", who, toldLavaBy, toldLava.toShortString(), reason);
        event("set aside the lava " + toldLavaBy + " told of at " + toldLava.toShortString() + ": " + reason);
        toldLava = null;
    }

    /**
     * Short of lava for its cast with none seen and no cave to look in, to the lava a teammate told it it filled a bucket
     * at, a walk at a time, as a player goes where a friend says the lava is, before it mines blind for its own. Walks only:
     * no dig toward it. Set aside, and the hunt goes on as before, on a refused walk, a walk that got it no nearer, standing
     * within six of it a while with no lava seen, or two minutes with no ground gained. Arrived, its own sight finds the pool
     * and the cast's fill goes on from there; the told place is never read for lava. In E-40's iteration 25 (`e40a25s-0d3432b`)
     * on 404 with the atlas off, Echo branch-mined for lava at Y=-54 for three stuck spells after Kindred had filled its
     * bucket 138 to 158 blocks off; on 101 off and 606 on, the same (F-25c4dm).
     */
    private Optional<Task> toldLava(NativePlayerBody body) {
        if (toldLava == null) return Optional.empty();
        who = body.entity().getName().getString();
        if (body.entity().getServerWorld().getRegistryKey() != net.minecraft.world.World.OVERWORLD) return Optional.empty();
        double off = Math.sqrt(lastFeet.getSquaredDistance(toldLava));
        if (toldLavaRefused != null) {
            setToldLavaAside("its walk there was refused (" + toldLavaRefused + ")");
            return Optional.empty();
        }
        // The walk it last took there ended; judged by where it stands now.
        if (toldLavaWalkEnded) {
            toldLavaWalkEnded = false;
            if (toldLavaWalkFrom >= 0 && off > toldLavaWalkFrom - 2 && off > 6) {
                setToldLavaAside("its walk there got it no nearer (" + Math.round(off) + " blocks off)");
                return Optional.empty();
            }
            toldLavaWalkFrom = -1;
        }
        if (off < toldLavaBest - 2) {
            toldLavaBest = off;
            toldLavaSince = lastTick;
        }
        if (lastTick - toldLavaSince > 2400) {
            setToldLavaAside("no ground gained toward it in two minutes");
            return Optional.empty();
        }
        // Near the told place and no lava in sight yet: on to the told cell itself, then a look there, until the 200 ticks
        // set it aside; never the chain's next step meanwhile. Returned empty, the chain went on to the blind mine: on
        // #457's CI (run 45063245649) its walk there, partial within three, ended in the passage round the corner from the
        // pool, and the next plan, five off, dug down for lava at the pool's own level ("Dig down toward lava") before
        // the pool came into sight (F-25c4dm2).
        if (off <= 6) {
            if (toldLavaNear < 0) toldLavaNear = lastTick;
            if (lastTick - toldLavaNear > 200) {
                setToldLavaAside("there, and no lava in sight");
                return Optional.empty();
            }
            if (off > 1.5 && !toldLavaOntoEnded) {
                Task onto = go(toldLava, 1.5, true, TOLD_LAVA_WALK + toldLavaBy + " found at " + toldLava.toShortString() + TOLD_LAVA_ONTO);
                if (!setAside(onto)) return Optional.of(onto);
            }
            return Optional.of(new Task("native_wait", Map.of("seconds", "1"), TOLD_LAVA_LOOK + toldLavaBy + " told it of at " + toldLava.toShortString()));
        }
        BlockPos to = off > LAVA_LEG ? legToward(lastFeet, toldLava, LAVA_LEG) : toldLava;
        Task walk = go(to, 3, true, TOLD_LAVA_WALK + toldLavaBy + " found at " + toldLava.toShortString());
        if (setAside(walk)) {
            setToldLavaAside("its walk there was set aside");
            return Optional.empty();
        }
        if (!toldLavaLogged) {
            KindredMod.LOGGER.info("{} walks to the lava {} told it of at {}, {} blocks off", who, toldLavaBy, toldLava.toShortString(), Math.round(off));
            toldLavaLogged = true;
        }
        if (toldLavaWalkFrom < 0) toldLavaWalkFrom = off;
        return Optional.of(walk);
    }

    // ------------------------------------------------------------------ a portal a teammate lit (F-25c4dy)

    /** How far off, across, a portal a teammate lit is still walked to rather than its own made: past it, its own. */
    static final int TOLD_PORTAL_REACH = 256;
    /** How near it must stand, and see, the lit portal to take it up: as a player sees the purple of a portal it walks to. */
    private static final double TOLD_PORTAL_SIGHT = 24;
    private static final String TOLD_PORTAL_WALK = "Portal: walk to the portal ", TOLD_PORTAL_LOOK = "Portal: look for the portal ";
    private PortalSite toldPortal;
    private String toldPortalBy = "";
    private long toldPortalSince = -1, toldPortalNear = -1, toldPortalMarked = -1;
    private double toldPortalBest = Double.MAX_VALUE, toldPortalWalkFrom = -1;
    private String toldPortalRefused;
    private boolean toldPortalWalkEnded;
    /** Portals it set aside, and those it was told of past its reach (told once), by their lit cell. */
    private final Set<Long> toldPortalAside = new HashSet<>(), toldPortalFar = new HashSet<>();
    /** A told portal it came to and found unlit, taken once by the runtime, which drops the team's word of it. */
    private BlockPos toldPortalUnlit;

    /**
     * A teammate's word of the portal it lit (F-25c4dy): a heading, never a sighting. Taken only with no portal of its own
     * begun and none taken up, so never over obsidian of its own in a frame; one past {@link #TOLD_PORTAL_REACH} across is
     * its own to make, as before, said once. Nothing is known of the portal until it sees it lit for itself.
     */
    void toldOfPortal(PortalSite site, String by, long tick) {
        if (site == null || portalSite != null) return;
        long key = site.at(1, 1).asLong();
        if (toldPortalAside.contains(key) || toldPortal != null && toldPortal.at(1, 1).equals(site.at(1, 1))) return;
        if (lastFeet != null) {
            double across = Math.hypot(site.stand().getX() - lastFeet.getX(), site.stand().getZ() - lastFeet.getZ());
            if (across > TOLD_PORTAL_REACH) {
                if (toldPortalFar.add(key)) KindredMod.LOGGER.info("{} makes its own portal: the one {} lit at {} is {} blocks off, past {} (F-25c4dy)",
                        who, by, site.at(1, 1).toShortString(), Math.round(across), TOLD_PORTAL_REACH);
                return;
            }
        }
        toldPortal = site;
        toldPortalBy = by;
        toldPortalSince = tick;
        toldPortalBest = Double.MAX_VALUE;
        toldPortalNear = -1;
        toldPortalWalkFrom = -1;
        toldPortalRefused = null;
        toldPortalWalkEnded = false;
        event("told of a portal at " + site.at(1, 1).toShortString() + " by " + by, false);
    }

    /** The portal a teammate told it of, for fixtures: none once taken up or set aside. */
    BlockPos toldPortalForTest() { return toldPortal == null ? null : toldPortal.at(1, 1); }

    /** A told portal it found unlit on arrival, once, for the runtime to drop the team's word of it. */
    Optional<BlockPos> takeToldPortalUnlit() {
        BlockPos unlit = toldPortalUnlit;
        toldPortalUnlit = null;
        return Optional.ofNullable(unlit);
    }

    private void toldPortalTaskFinished(Task task, boolean completed, String why) {
        if (toldPortal == null || !"native_goto".equals(task.skill()) || !task.label().startsWith(TOLD_PORTAL_WALK)) return;
        if (completed) toldPortalWalkEnded = true;
        else toldPortalRefused = why == null || why.isBlank() ? "its walk there did not go" : why;
    }

    private void setToldPortalAside(String reason) {
        toldPortalAside.add(toldPortal.at(1, 1).asLong());
        KindredMod.LOGGER.info("{} sets aside the portal {} told it of at {}: {} (F-25c4dy)", who, toldPortalBy, toldPortal.at(1, 1).toShortString(), reason);
        event("set aside the portal " + toldPortalBy + " told of at " + toldPortal.at(1, 1).toShortString() + ": " + reason);
        toldPortal = null;
    }

    /**
     * Its own sight of the told portal lit: the portal cell within {@link #TOLD_PORTAL_SIGHT}, loaded, a portal block, and
     * the first thing a line from its eyes to it meets. Never the portal's state read from afar or through rock.
     */
    private static boolean seesLitPortal(ServerPlayerEntity player, PortalSite site) {
        var world = player.getServerWorld();
        BlockPos inside = site.at(1, 1);
        if (!world.isChunkLoaded(inside) || player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(inside)) > TOLD_PORTAL_SIGHT * TOLD_PORTAL_SIGHT) return false;
        if (!world.getBlockState(inside).isOf(Blocks.NETHER_PORTAL)) return false;
        var hit = world.raycast(new net.minecraft.world.RaycastContext(player.getEyePos(), Vec3d.ofCenter(inside),
                net.minecraft.world.RaycastContext.ShapeType.OUTLINE, net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK && world.getBlockState(hit.getBlockPos()).isOf(Blocks.NETHER_PORTAL);
    }

    /** Whether the told portal's cell, in its own sight, holds no portal now: it came, it looked, it is out. */
    private static boolean seesUnlitPortal(ServerPlayerEntity player, PortalSite site) {
        var world = player.getServerWorld();
        BlockPos inside = site.at(1, 1);
        if (!world.isChunkLoaded(inside) || player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(inside)) > 8 * 8) return false;
        if (world.getBlockState(inside).isOf(Blocks.NETHER_PORTAL)) return false;
        var hit = world.raycast(new net.minecraft.world.RaycastContext(player.getEyePos(), Vec3d.ofCenter(inside),
                net.minecraft.world.RaycastContext.ShapeType.OUTLINE, net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS || hit.getBlockPos().equals(inside);
    }

    /**
     * With no portal of its own begun, to the portal a teammate told it it lit, a leg at a time, as a player goes to the
     * portal a friend lit rather than make another; taken up as the team's only once it sees it lit (F-25c4dy). Set aside,
     * and its own portal goes on as before, on a refused walk, a walk that got it no nearer, there with it in sight and
     * out, there with no portal seen a while, or two minutes with no ground gained. In E-40's e40c10 on 101 Sol mined
     * obsidian and lit a second portal 12 minutes after Echo lit one about 180 blocks off and died in the Nether.
     */
    private Optional<Task> toldPortal(NativePlayerBody body) {
        if (toldPortal == null) return Optional.empty();
        var player = body.entity();
        who = player.getName().getString();
        if (portalSite != null) {
            toldPortal = null;
            return Optional.empty();
        }
        if (player.getServerWorld().getRegistryKey() != net.minecraft.world.World.OVERWORLD) return Optional.empty();
        if (seesLitPortal(player, toldPortal)) {
            KindredMod.LOGGER.info("{} sees the portal {} lit at {}: the team's portal (F-25c4dy)", who, toldPortalBy, toldPortal.at(1, 1).toShortString());
            event("took up the portal " + toldPortalBy + " lit at " + toldPortal.at(1, 1).toShortString());
            adoptPortal(toldPortal);
            toldPortal = null;
            return Optional.empty();
        }
        if (seesUnlitPortal(player, toldPortal)) {
            toldPortalUnlit = toldPortal.at(1, 1);
            setToldPortalAside("there, and it is not lit");
            return Optional.empty();
        }
        double off = Math.sqrt(lastFeet.getSquaredDistance(toldPortal.stand()));
        if (toldPortalRefused != null) {
            setToldPortalAside("its walk there was refused (" + toldPortalRefused + ")");
            return Optional.empty();
        }
        if (toldPortalWalkEnded) {
            toldPortalWalkEnded = false;
            if (toldPortalWalkFrom >= 0 && off > toldPortalWalkFrom - 2 && off > 6) {
                setToldPortalAside("its walk there got it no nearer (" + Math.round(off) + " blocks off)");
                return Optional.empty();
            }
            toldPortalWalkFrom = -1;
        }
        if (off < toldPortalBest - 2) {
            toldPortalBest = off;
            toldPortalSince = lastTick;
        }
        if (lastTick - toldPortalSince > 2400) {
            setToldPortalAside("no ground gained toward it in two minutes");
            return Optional.empty();
        }
        if (off <= 6) {
            if (toldPortalNear < 0) toldPortalNear = lastTick;
            if (lastTick - toldPortalNear > 200) {
                // There a while and no lit portal seen: as good as seen out, so the team's word of it is dropped too.
                toldPortalUnlit = toldPortal.at(1, 1);
                setToldPortalAside("there, and no portal in sight");
                return Optional.empty();
            }
            return Optional.of(new Task("native_wait", Map.of("seconds", "1"), TOLD_PORTAL_LOOK + toldPortalBy + " lit at " + toldPortal.at(1, 1).toShortString()));
        }
        BlockPos to = off > LAVA_LEG ? legToward(lastFeet, toldPortal.stand(), LAVA_LEG) : toldPortal.stand();
        Task walk = go(to, 3, true, TOLD_PORTAL_WALK + toldPortalBy + " lit at " + toldPortal.at(1, 1).toShortString());
        if (setAside(walk)) {
            setToldPortalAside("its walk there was set aside");
            return Optional.empty();
        }
        // The marker on the act, at most once a second.
        if (toldPortalMarked < 0 || lastTick - toldPortalMarked >= 20) {
            toldPortalMarked = lastTick;
            KindredMod.LOGGER.info("{} walks to the portal {} told it of at {}, {} blocks off (F-25c4dy)", who, toldPortalBy, toldPortal.at(1, 1).toShortString(), Math.round(off));
        }
        if (toldPortalWalkFrom < 0) toldPortalWalkFrom = off;
        return Optional.of(walk);
    }

    /**
     * Trees seen on the skyline from open ground, beyond its sweep's reach, walked toward a leg at a time, as a player in a
     * desert makes for the trees it sees far off. Looked for every five seconds of game time; one it has not got to in a
     * minute (across water, up a cliff) is let be. In the live pair on `91c1290`, on a desert seed, no player had wood
     * 175,000 ticks in: its sweep sees logs 32 blocks round, and the two trees Sol found it came on chasing rabbits
     * (F-25c4ap).
     */
    private Optional<Task> treesInView(NativePlayerBody body) {
        var player = body.entity();
        if (!player.getServerWorld().isSkyVisible(player.getBlockPos().up())) return Optional.empty();
        if (lastTick - treeLookTick >= 100) {
            treeLookTick = lastTick;
            // Come within its sweep of the tree it walked toward and still no log it can take there (the gather goes before
            // this): that tree is given up, not walked back to from afar. Its look sees past the sweep only, so at a tree
            // it could not take it saw the next, and each switch began the minute after which a tree is let be over
            // again: in E-40's iteration 8 (`e40a8-aed3e82`) on 101 Kindred walked between two oaks whose lower trunks
            // were gone, 60 blocks apart, for nine stuck spells (F-25c4br).
            if (treeSeen != null && Math.hypot(treeSeen.getX() - lastFeet.getX(), treeSeen.getZ() - lastFeet.getZ()) <= WorldKnowledge.HORIZONTAL_RADIUS) {
                treesGivenUp.add(BlockPos.asLong(treeSeen.getX() >> 2, 0, treeSeen.getZ() >> 2));
                treeSeen = null;
            }
            // Not a tree on land it may not work (M-06i1): in a faction world a spawn in the hub's safe zone saw the hub's trees,
            // walked to each and gave each up, then walked on to trees far out over the skyline; on Factions seeds-10 every
            // one of the 71 Wood-stage waits came 222 to 559 blocks out. The territory guard's rule only, as the gather's
            // own (#220): outside a faction world it allows everything, so nothing changes there.
            BlockPos seen = knowledge.treeInView(player, TREE_SIGHT, p -> !blocked(p) && !unreachable(p)
                    && !treesGivenUp.contains(BlockPos.asLong(p.getX() >> 2, 0, p.getZ() >> 2))
                    && TerritoryGuard.mayChange(player, p)).orElse(null);
            if (seen != null && (treeSeen == null || !seen.isWithinDistance(treeSeen, 8))) treeSince = lastTick;
            treeSeen = seen;
        }
        if (treeSeen == null) return Optional.empty();
        if (lastTick - treeSince > 1200) {
            treesGivenUp.add(BlockPos.asLong(treeSeen.getX() >> 2, 0, treeSeen.getZ() >> 2));
            treeSeen = null;
            return Optional.empty();
        }
        BlockPos to = treeSeen.getSquaredDistance(lastFeet) > 40 * 40 ? legToward(lastFeet, treeSeen, 40) : treeSeen;
        Task walk = go(to, 3, true, "Walk toward the trees seen at " + treeSeen.toShortString());
        return setAside(walk) ? Optional.empty() : Optional.of(walk);
    }

    // Long ago as half the least long: a tick less the least long itself overflows, and "within ten seconds of a climb"
    // held before any climb was made, so a player at the foot of a step on open ground climbed instead of looking about.
    private long surfaceClimbTick = Long.MIN_VALUE / 2;

    /** A climb for the surface held on while it is still below the rim of where it climbs, ten seconds at most (F-25c4ao). */
    private boolean climbHeld(ServerPlayerEntity player) {
        return lastTick - surfaceClimbTick <= 200 && belowRim(player);
    }

    private Task heldClimb(Task climb) {
        surfaceClimbTick = lastTick;
        return climb;
    }

    /** The ground beside it, on some side, two or more blocks over its feet: a step it could not walk up. */
    private boolean belowRim(ServerPlayerEntity player) {
        return rimSides(player, 1) >= 1;
    }

    /**
     * How many of its four sides are a rim, as it sees them (F-22c135c), counted until {@code enough}: the ground beside
     * it two or more over its feet. On main each side was the heightmap's top over the column beside it, and in a cave
     * that was the surface far over the roof; and a block high over a column beside it, out of its sight, made a rim. Now,
     * in order: the cell beside its head solid (a wall it sees); the top of the column beside, if a sight line reaches it,
     * by main's rule; otherwise the sky light in the cell beside its head, which it sees: not the open sky's, a rim (under a
     * cave's roof), the open sky's, none. Never a column's top out of its sight. Said only when the sighted answer where it
     * stands changes; no heightmap is read for the line.
     */
    private int rimSides(ServerPlayerEntity player, int enough) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        WorldKnowledge.Looks looks = null;
        int rims = 0;
        var sources = new StringBuilder();
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos head = feet.offset(side).up();
            BlockState state = world.getBlockState(head);
            String source;
            boolean rim;
            if ((state.blocksMovement() || !state.getFluidState().isEmpty()) && !state.isIn(BlockTags.LEAVES)) {
                source = "wall";
                rim = true;
            } else {
                if (looks == null) looks = WorldKnowledge.looks(player, 4);
                var top = looks.ground(head.getX(), head.getZ());
                if (top.isPresent()) {
                    source = "top seen";
                    rim = top.get().getY() >= feet.getY() + 1;
                } else {
                    source = "sky light";
                    rim = !world.isSkyVisible(head);
                }
            }
            sources.append(sources.isEmpty() ? "" : ", ").append(side.asString()).append(' ').append(source).append(rim ? " rim" : " open");
            if (rim && ++rims >= enough) break;
        }
        boolean answer = rims >= enough;
        var last = rimLast.put(enough, java.util.Map.entry(feet.toImmutable(), answer));
        if (last != null && last.getKey().equals(feet) && last.getValue() != answer) {
            KindredMod.LOGGER.info("{} at {}: {} of its sides a rim, wanting {} ({}), where it was {} (F-22c135c)",
                    player.getName().getString(), feet.toShortString(), rims, enough, sources, last.getValue());
        }
        return rims;
    }

    /** Each count's place and answer last asked, so a line is said only when the answer where it stands changes (F-22c135c). */
    private final java.util.Map<Integer, java.util.Map.Entry<BlockPos, Boolean>> rimLast = new java.util.HashMap<>();

    /**
     * Under the logs of a trunk it is cutting from below (F-22c135d): the first block over its head, seen through air and
     * leaves, a log, and its own feet in the sky's light (more than 7, the line {@code Sight.caveFloor} draws for a cave),
     * out in the open beside it. Nothing over that first log is read. On main every block from its head up to its column's
     * heightmap top was read, unseen over the first log: a log with stone over it was no trunk, the same log with logs
     * over it one. Said once a place and answer.
     */
    private boolean underTrunk(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        BlockPos log = null;
        for (BlockPos at = feet.up(); at.getY() <= feet.getY() + TRUNK_LOOK && at.getY() < world.getTopY(); at = at.up()) {
            BlockState state = world.getBlockState(at);
            if (state.isAir() || state.isIn(BlockTags.LEAVES)) continue;
            if (state.isIn(BlockTags.LOGS)) log = at.toImmutable();
            break;
        }
        int light = world.getLightLevel(net.minecraft.world.LightType.SKY, feet);
        boolean under = log != null && light > 7;
        if (log != null) {
            String said = feet.toShortString() + " " + under;
            if (!said.equals(trunkSaid)) {
                trunkSaid = said;
                KindredMod.LOGGER.info("{} at {}: a log over its head at {}, sky light {}: {} (F-22c135d)", player.getName().getString(),
                        feet.toShortString(), log.toShortString(), light, under ? "under a trunk" : "not out in the open");
            }
        }
        return under;
    }

    /** How far over its head it looks for the trunk's first log (F-22c135d). */
    private static final int TRUNK_LOOK = 8;
    /** The last trunk line said (F-22c135d). */
    private String trunkSaid;

    /**
     * Where exploring is reckoned from, {@link #EXPLORE_RADIUS} round: home, unless home is land it may not work, a faction
     * world's safe zone or another faction's claim, as the territory guard says of it; then the first ground it stood on
     * that it may work ({@link #workableGround}, kept as it walks), or where it stands until it has stood on any (M-06i1).
     * A spawn in the hub is no home to explore round: there it may cut no tree, and out past the radius every heading was
     * refused, so with no tree in view the goal waited ("No executable local task"). {@code home} itself, saved with the
     * campaign, is left as it is. The territory guard's rule only: outside a faction world it allows everything, so the
     * anchor is home, and {@link #workableGround} is never set.
     */
    private BlockPos exploreAnchor(ServerPlayerEntity player, BlockPos feet) {
        if (home == null) return feet;
        if (TerritoryGuard.mayChange(player, home)) return home;
        return workableGround != null ? workableGround : feet;
    }

    /** The first ground it stood on that it may work while its home is land it may not (M-06i1); null until then. Not saved. */
    private BlockPos workableGround;

    /** Kept as it walks: the first workable ground stood on, while home is land it may not work. */
    private void noteWorkableGround(ServerPlayerEntity player, BlockPos feet) {
        if (workableGround != null || home == null || TerritoryGuard.mayChange(player, home)) return;
        if (TerritoryGuard.mayChange(player, feet)) workableGround = feet.toImmutable();
    }

    /** For fixtures: where exploring is reckoned from now, for {@code player} where it stands. */
    BlockPos exploreAnchorForTest(ServerPlayerEntity player) {
        return exploreAnchor(player, player.getBlockPos());
    }

    /** For fixtures: its home, as its first plan set it. */
    BlockPos homeForTest() { return home; }

    /** For fixtures: the explore step for logs from where {@code player} stands, with {@code at} as its home. */
    Optional<Task> exploreForTest(ServerPlayerEntity player, BlockPos at) {
        home = at;
        workableGround = null;
        exploreHeading = null;
        return explore(player, "logs");
    }

    /** For fixtures: the tree its look would walk toward now, if any. */
    Optional<BlockPos> treeInViewForTest(NativePlayerBody body) {
        lastFeet = body.entity().getBlockPos().toImmutable();
        treeLookTick = lastTick - 100;
        treeSeen = null;
        treesInView(body);
        return Optional.ofNullable(treeSeen);
    }

    /**
     * Head toward unexplored ground along a steady heading, turning when a heading keeps failing, would leave
     * the area around home, or ends on open water.
     */
    private Optional<Task> explore(ServerPlayerEntity player, String what) {
        return explore(player, what, Set.of());
    }

    /** As {@link #explore(ServerPlayerEntity, String)}, never one of the ways {@code not} (F-25c6k10). */
    private Optional<Task> explore(ServerPlayerEntity player, String what, Set<FoodLook.Way> not) {
        var world = player.getServerWorld();
        if (exploreHeading == null) {
            Direction[] headings = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
            exploreHeading = headings[Math.floorMod(exploreFailures + (int) (player.getUuid().getLeastSignificantBits() & 3), 4)];
        }
        BlockPos anchor = exploreAnchor(player, player.getBlockPos());
        // The ground ahead as it sees it from where it stands (F-35m): a top out of its sight gives the walk its own height,
        // for the route to find the way, as under the ground; the heightmap of a column it cannot see is never used.
        var looks = WorldKnowledge.looks(player, 8);
        for (int turn = 0; turn < 4; turn++, exploreHeading = exploreHeading.rotateYClockwise()) {
            if (not.contains(FoodLook.Way.valueOf(exploreHeading.name()))) continue;
            BlockPos ahead = player.getBlockPos().offset(exploreHeading, 28);
            if (!world.isChunkLoaded(ahead)) ahead = player.getBlockPos().offset(exploreHeading, 12);
            if (!world.isChunkLoaded(ahead)) continue;
            if (Math.hypot(ahead.getX() - anchor.getX(), ahead.getZ() - anchor.getZ()) > EXPLORE_RADIUS) continue;
            Optional<BlockPos> top = looks.ground(ahead.getX(), ahead.getZ());
            // A barrier column, which a survival player cannot see, sets no look's height: the top of the GameTest's own
            // fence round a scene drew a hurt player's look up over a tree onto it, and off the canopy (F-22c66).
            if (top.isPresent() && NativeNavigator.unseen(world.getBlockState(top.get()))) continue;
            boolean onSurface = top.isPresent() && player.getBlockY() > top.get().getY() + 1 - 8;
            if (onSurface && !world.getFluidState(top.get()).isEmpty()) continue;
            BlockPos target = new BlockPos(ahead.getX(), onSurface ? top.get().getY() + 1 : player.getBlockY(), ahead.getZ());
            if (blocked(target) || unreachable(target)) continue;
            return Optional.of(go(target, 3, true, "Explore " + exploreHeading.asString() + " for " + what));
        }
        return Optional.empty();
    }

    private Optional<Task> descendOrTunnel(NativePlayerBody body, int top, int target, String what) {
        // A branch mine begun lays its legs where it has stood least: its own record of new ground, as an observation taken
        // when the mine begins (F-25c4dq).
        Side before = digger.heading();
        digger.branchSeen(() -> {
            var stoodIn = Set.copyOf(seenCells);
            return c -> stoodIn.contains(BlockPos.asLong(c.x() >> 3, c.y() >> 3, c.z() >> 3));
        });
        var task = digger.descendOrTunnel(dig(body), top, target, what);
        Cell laid = digger.takeBranchLaid();
        if (laid != null) {
            KindredMod.LOGGER.info("F-25c4dq-marker: {} branch mine for {} begun at {}: its legs laid {}, not {}, toward ground it has not stood in",
                    body.entity().getName().getString(), what, pos(laid).toShortString(),
                    digger.heading().name().toLowerCase(java.util.Locale.ROOT), before.name().toLowerCase(java.util.Locale.ROOT));
        }
        return task;
    }

    /**
     * Staircase one step down along its heading: clear head, feet and step-down cells ahead, then step.
     * Every break is still a separate recorded action with the lava and support checks (F-35e: the core's {@code Digger}).
     */
    Optional<Task> digDown(NativePlayerBody body, int targetY, String label) {
        return digger.digDown(dig(body), targetY, label);
    }

    /** The heading its staircases and tunnels dig along, to put back after a dig that turned it (F-25c6k). */
    Direction digHeading() {
        return digDirection();
    }

    void digHeading(Direction heading) {
        digDirection(heading);
    }

    /** As {@link #digDown(NativePlayerBody, int, String)}, its staircase turned {@code heading} first (F-25c6k: down beside a portal). */
    Optional<Task> digDownToward(NativePlayerBody body, int targetY, Direction heading, String label) {
        digDirection(heading);
        return digDown(body, targetY, label);
    }

    /** Why the last dig down or tunnel gave no step: each way's refusal, as the "waiting" line gives it (F-25c6k's log). */
    String digRefusal() {
        return digger.lastEmpty();
    }

    /**
     * Stone for a build (E-08c), as the goal gets its own: stone in sight close by, else a staircase down to
     * {@code depth} and a tunnel along it, which is all stone. Every cell it digs is one {@code allowed} lets it: never
     * the build's own site, nor the steps of its own staircase. Stone in sight is taken only from {@code depth} up:
     * below it is the floor it digs along on. With its memory of stone full and no longer refusing new blocks, a player
     * knew the floor its pit laid open and mined down through it, then could not climb back out for logs (#219's CI).
     */
    Optional<Task> stoneFor(NativePlayerBody body, int depth, Predicate<BlockPos> allowed) {
        return gather(body, WorldKnowledge.Kind.STONE, 6, "stone", allowed.and(p -> p.getY() >= depth))
                .or(() -> digDown(body, depth, "Dig for stone", allowed));
    }

    /**
     * Out of where it dug for a build's stone, up to the ground, as the goal climbs out (E-08c); open sky over a pit
     * does not make a way up it.
     */
    Optional<Task> climbOut(NativePlayerBody body) {
        standing(body);
        return wayUp(body, "Climb out to the build");
    }

    /** As {@link #digDown(NativePlayerBody, int, String)}, digging only cells {@code allowed} lets it. */
    Optional<Task> digDown(NativePlayerBody body, int targetY, String label, Predicate<BlockPos> allowed) {
        return digger.digDown(dig(body), targetY, label, cell -> allowed.test(pos(cell)));
    }

    /**
     * Up toward the surface. With no pickaxe, back the way it came, which it knows is walkable (live run 57 stood
     * at Y=54 for good when its last pickaxe broke climbing out). With one, whichever is cheaper: the walk back, or
     * a fresh staircase up, which is shorter but wears the pickaxe and digs into whatever lies above. Punching up by
     * hand is the last resort, for a player sealed in with no way back.
     */
    private Optional<Task> wayUp(NativePlayerBody body, String label) {
        return wayUpBy(body, label).or(() -> openShelter(body, label));
    }

    /**
     * With no other way up, out of its own night shelter by the seal it made, dug, or punched by hand with no pickaxe. In
     * the live pair on `00e98f5` Kindred, sealed in for the night beside a lake at Y=45, found every walk out refused by its
     * own seal and every step up by the water beside the cell over its head, and stood there for the last fifty minutes of
     * the seed (F-25c4at). Never into water or lava, nor a block it has set aside.
     */
    private Optional<Task> openShelter(NativePlayerBody body, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos best = null;
        for (long key : ownSeals.keySet()) {
            BlockPos cell = BlockPos.fromLong(key);
            if (passable(world, cell) || blocked(cell) || liquidNear(world, cell) || eyeDistance(player, cell) > REACH) continue;
            if (best == null || eyeDistance(player, cell) < eyeDistance(player, best)) best = cell;
        }
        if (best == null) return Optional.empty();
        if (breakableNow(body, best)) return Optional.of(clearAt(best, label + ": open its shelter at " + best.toShortString()));
        if (handClearable(body, best)) return Optional.of(clearAt(best, label + ": open its shelter at " + best.toShortString() + " by hand"));
        return Optional.empty();
    }

    private Optional<Task> wayUpBy(NativePlayerBody body, String label) {
        var player = body.entity();
        boolean pickaxe = false;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size() && !pickaxe; slot++) pickaxe = inventory.getStack(slot).isIn(ItemTags.PICKAXES);
        // With no pickaxe, or none that lasts the height to dig, out by its own steps first, under water too (F-25c6k16).
        Optional<Task> ownWay = wayBack(body, label);
        if (ownWay.isPresent()) return ownWay;
        // Boxed into a hole, every walk out fails at once and sets the way it came aside. Without a pickaxe it
        // pillars out, quicker than punching a staircase by hand; with one it digs its staircase out, as before.
        // Or still no higher than a block over where the water was over it: out from under it by hand, a block of stone some
        // seven seconds, the half minute ran out a few blocks out, and the way back led under the lake again (F-25c4cu).
        BlockPos underWaterAt = digger.underWaterAt() == null ? null : pos(digger.underWaterAt());
        boolean underWater = underWaterAt != null && underWaterAt.getSquaredDistance(lastFeet) <= 24 * 24
                && (lastTick - digger.underWaterTick() <= 600 || lastFeet.getY() <= underWaterAt.getY() + 1);
        // Under water with no pickaxe, out from under it first, its way out dug by hand: its way back first, it was walked
        // back under the lake each time its climb had dug a step out from under it (F-25c4bu). Its own night seal first,
        // though, the way it came in, punched out as before (F-25c4at): with the climb first, sealed in under a pool it dug
        // along under the pool by hand and never opened its seal (that fixture, 3 of 3 on `d585600`).
        // With none of those, out through the roof and up through the sea, as below (F-25c4dg): the climb had just been out from
        // under the water when it pillared into its shaft, and this way was the one it was on.
        if (!pickaxe && underWater) return openShelter(body, label).or(() -> climb(body, label)).or(() -> retrace(body, label)).or(() -> swimOut(body, label));
        // With no pickaxe: a pillar if boxed in, then the way it came, then a stair by hand, stranded or not. The walks
        // that stranded it may have gone toward places it could not reach, not out of where it stands: the top of a
        // fixture's wall read as a cave floor, three walks there were refused, and stranded by them it punched a stair up
        // by hand beside the staircase it had walked down (PR #35's build on CI; F-25c4ce). A walk back that is refused
        // is not asked for again from there for half a minute (F-25c4at), so a player shut in still comes to its stair.
        // And with none of those, shut in under a roof with the sea over it: the roof opened by hand and the swim up, as a
        // player gets out. In E-40's iteration 22 on 101 Kindred, with no pickaxe, pillared up a shaft under a sunken ship's
        // plank with the sea over it, every way up led into water and nothing was offered for the rest of the run (F-25c4dg).
        // Under open sky beside a rise of two whose top block is soft, a notch cut by hand before the walk back: on the floor
        // beside a raised strip of sand on stone, its way to the trees refused, Dune walked back the way it came 9 to 23 times
        // a run and came to its wood at 3,470 to 3,900 ticks in 11 of 20 copies, one never (F-22c90).
        if (!pickaxe) return pillarOut(body, label).or(() -> notch(body, label)).or(() -> retrace(body, label)).or(() -> climb(body, label)).or(() -> swimOut(body, label));
        if (boxedIn(player.getServerWorld(), player.getBlockPos()) || stranded()) return climb(body, label).or(() -> pillarOut(body, label));
        // Under water, out from under it first: the way it came went under the same water (F-25c4ah).
        if (underWater) return climb(body, label).or(() -> retrace(body, label));
        // How deep it is, as it has seen it (F-22c135), never the height of ground over its head that it cannot see: on main
        // it was the heightmap's over its own column, through rock, and under a hill it never saw it walked a long way back
        // because the hill's height made the staircase look dear. In order: open sky over its own head (no depth); the top of
        // its own column, if a sight line from its eyes reaches it (a shaft open above); the last cell of its way in where it
        // stood under open sky, as a player remembers how far it came down; otherwise unknown, the depth taken as one, so the
        // staircase comes first (with no daylight on its way in there is nothing to walk back to).
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        DepthSeen seen = depthSeen(player);
        String source = seen.source();
        int depth = seen.depth();
        // A step of the way back costs about a third of a staircase step (three blocks dug per block climbed).
        boolean walkBack = stepsBackToDaylight(world) <= 3 * depth;
        lastWayUpDepth = source + " " + depth;
        String said = source + " " + depth + " " + walkBack + " " + feet.toShortString();
        if (!said.equals(wayUpDepthSaid)) {
            wayUpDepthSaid = said;
            KindredMod.LOGGER.info("{} way up: depth {} from {} at {}; {} first (F-22c135)", player.getName().getString(), depth, source,
                    feet.toShortString(), walkBack ? "the walk back" : "the staircase");
        }
        return walkBack ? retrace(body, label).or(() -> climb(body, label)) : climb(body, label).or(() -> retrace(body, label));
    }

    /**
     * Sealed in a dry shaft with the sea over its roof and no other way up: the block over its head opened by hand, so that
     * the water comes in and it swims up ({@link #surface}). Only on its feet with its head's cell open; only a block it may
     * break, by hand, not set aside, nor sand or gravel, which would come down on it, nor beside lava; only with water
     * straight over that block reaching air within {@value #SWIM_UP} of its feet, as one breath swims; only with its breath
     * full and half its health or more (F-25c4dg).
     */
    private Optional<Task> swimOut(NativePlayerBody body, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (!player.isOnGround() || player.isTouchingWater() || player.getAir() < player.getMaxAir() || player.getHealth() < player.getMaxHealth() / 2) return Optional.empty();
        if (!passable(world, feet.up())) return Optional.empty();
        BlockPos roof = feet.up(2);
        var state = world.getBlockState(roof);
        if (passable(world, roof) || blocked(roof) || state.getBlock() instanceof net.minecraft.block.FallingBlock
                || !world.getFluidState(roof.up()).isIn(FluidTags.WATER)) return Optional.empty();
        for (Direction direction : Direction.values()) if (world.getFluidState(roof.offset(direction)).isIn(FluidTags.LAVA)) return Optional.empty();
        BlockPos air = null;
        for (int dy = 3; dy <= SWIM_UP; dy++) {
            BlockPos cell = feet.up(dy);
            if (world.getFluidState(cell).isIn(FluidTags.WATER)) continue;
            if (world.getFluidState(cell).isEmpty() && world.getBlockState(cell).getCollisionShape(world, cell).isEmpty()) air = cell;
            break;
        }
        if (air == null) return Optional.empty();
        String what = label + ": open the roof at " + roof.toShortString() + " and swim up";
        if (breakableNow(body, roof)) return Optional.of(clearAt(roof, what));
        if (handClearable(body, roof)) return Optional.of(clearAt(roof, what + " by hand"));
        return Optional.empty();
    }

    /** How far over its feet the air may be for a swim up out of a shaft or a sunk place: one breath's swim (F-25c4dg). */
    private static final int SWIM_UP = 20;

    /**
     * A cell on the way it came, four to twelve steps back along its trail and within sixteen blocks, that leaves
     * every one of {@code hunters} at least two blocks further off than now.
     */
    private Optional<BlockPos> trailAwayFrom(List<MobEntity> hunters) {
        if (trail.size() < 3) return Optional.empty();
        int index = nearestOnTrail();
        var cells = new java.util.ArrayList<>(trail);
        for (int back = 12; back >= 4; back--) {
            int i = index - back;
            if (i < 0) continue;
            BlockPos cell = cells.get(i);
            if (cell.getSquaredDistance(lastFeet) > 16 * 16 || blocked(cell) || dangerous(cell)) continue;
            boolean away = true;
            for (MobEntity mob : hunters) {
                double now = Math.sqrt(mob.getBlockPos().getSquaredDistance(lastFeet));
                if (Math.sqrt(mob.getBlockPos().getSquaredDistance(cell)) < now + 2) { away = false; break; }
            }
            if (away) return Optional.of(cell);
        }
        return Optional.empty();
    }

    /** Trail steps from where the player stands back to the last place on it under open sky, or a large number. */
    private int stepsBackToDaylight(ServerWorld world) {
        if (trail.isEmpty()) return Integer.MAX_VALUE;
        int index = nearestOnTrail();
        var cells = new java.util.ArrayList<>(trail);
        for (int i = index; i >= 0; i--) if (world.isSkyVisible(cells.get(i).up())) return index - i;
        return Integer.MAX_VALUE;
    }

    /** How deep it is as it has seen it, and from what: its source, and the depth, at least one (F-22c135). */
    record DepthSeen(String source, int depth) {
        static final String UNKNOWN = "unknown";

        boolean known() { return !UNKNOWN.equals(source); }
    }

    /**
     * How deep it is, as it has seen it (F-22c135), never the height of ground over its head that it cannot see. In order:
     * open sky over its own head (depth one); the top of its own column, if a sight line from its eyes reaches it (a shaft
     * open above); the last cell of its way in where it stood under open sky, as a player remembers how far it came down;
     * otherwise unknown, the depth taken as one. Shared by its way up and its night's shelter (F-22c135a).
     */
    private DepthSeen depthSeen(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (world.isSkyVisible(feet.up())) return new DepthSeen("its own sky", 1);
        Optional<BlockPos> seenTop = WorldKnowledge.looks(player, 1).ground(feet.getX(), feet.getZ());
        if (seenTop.isPresent() && seenTop.get().getY() > feet.getY())
            return new DepthSeen("the top of its column, seen", Math.max(1, seenTop.get().getY() + 1 - feet.getY()));
        BlockPos daylight = daylightBack(world);
        if (daylight != null) return new DepthSeen("its way in", Math.max(1, daylight.getY() - feet.getY()));
        return new DepthSeen(DepthSeen.UNKNOWN, 1);
    }

    /** Its way up's last depth and where it came from, for fixtures; and the last line said, so each is said once a place (F-22c135). */
    private String lastWayUpDepth = "", wayUpDepthSaid;

    String lastWayUpDepthForTest() { return lastWayUpDepth; }

    /** The last cell of its way in, from where it stands back, that it stood in under open sky; null with none (F-22c135). */
    private BlockPos daylightBack(ServerWorld world) {
        if (trail.isEmpty()) return null;
        int index = nearestOnTrail();
        var cells = new java.util.ArrayList<>(trail);
        for (int i = index; i >= 0; i--) if (world.isSkyVisible(cells.get(i).up())) return cells.get(i);
        return null;
    }

    // ---- its own way back (F-25c6k16)

    /** What a leg of its own way back is called. */
    static final String OWN_WAY_BACK = ": its own way back";
    /** The most cells of a way in kept; past it, the way in becomes its own shortest way, and grows from there. */
    static final int WAY_IN_MOST = 8192;
    /** Blocks a new way up digs for each block of height, and the tries a break in its own way back gets. */
    static final int DUG_A_BLOCK = 3, BREAK_TRIES = 2;
    /** Steps of its way back walked at a time, within what one walk plans. */
    private static final int WAY_LEG = 14;
    /** Cells of its way back in a row with water over its head it swims on one breath: some 8 seconds of its 15. */
    static final int BREATH_CELLS = 12;
    /** Two cells of its way in further apart than this were not walked between: a portal, or carried off. */
    private static final int WAY_GAP = 16;

    /** For each dimension, the cells it has stood in since it last stood under open sky, that cell first. */
    private final Map<net.minecraft.registry.RegistryKey<net.minecraft.world.World>, java.util.ArrayList<Cell>> waysIn = new HashMap<>();
    /** For each dimension, what bore it in the cells of its way in; none for a cell it only fell through. */
    private final Map<net.minecraft.registry.RegistryKey<net.minecraft.world.World>, Map<Cell, dev.kindred.core.route.WayBack.Footing>> wayFooting = new HashMap<>();
    /**
     * Where its way in says it last stood under open sky, once it has come back there and found none: roofed over since, or
     * its light read before it had settled. Its way back ended there and the climb took it a step up, two cells off, from
     * where the way back brought it down again: some 75 rounds, to the end of a case's 3,000 ticks (F-25c6k16d).
     */
    private Cell roofedDaylight;
    /** From this far below such a place its way back is still worth the walk. */
    private static final int ROOFED_BELOW = 8;
    /** Until when a way back it would not start down is not worked out again, and when that was last said. */
    private long wayVetoedUntil = -1, wayVetoSaid = Long.MIN_VALUE / 2;
    /** The way back it follows, from where it was worked out to daylight, the joins found broken, and where its last leg ended and this one goes. */
    private List<Cell> ownWayBack = List.of();
    private final Set<dev.kindred.core.route.WayBack.Join> brokenJoins = new HashSet<>();
    private int wayEndedAt = -1, wayLegTo = -1, wayTries, wayGivenUpAt = -1, wayClears;
    private net.minecraft.registry.RegistryKey<net.minecraft.world.World> wayBackWorld;

    /** Where its own walks took it down from lately, and in which world; when a way back held for one was last said (F-25c6k16). */
    private final dev.kindred.core.route.WalkedDown walkedDown = new dev.kindred.core.route.WalkedDown();
    private net.minecraft.registry.RegistryKey<net.minecraft.world.World> walkedDownWorld;
    private long walkedDownSaid = Long.MIN_VALUE / 2;

    private void noteWalkedDown(ServerPlayerEntity player) {
        var world = player.getServerWorld().getRegistryKey();
        if (!world.equals(walkedDownWorld)) walkedDown.forget();
        walkedDownWorld = world;
        walkedDown.at(cell(player.getBlockPos()), lastTick);
    }

    /**
     * Its way back ends where one of its own walks took it down from lately: not taken, and today's climb goes on as if it had
     * none (Amendment 4). Nothing of the way back is changed, so it is taken up as it was once the time is out.
     */
    private boolean walkedDownFrom(ServerPlayerEntity player, Cell daylight) {
        Cell from = walkedDown.near(daylight, lastTick);
        if (from == null) return false;
        if (lastTick - walkedDownSaid >= 1200) {
            walkedDownSaid = lastTick;
            KindredMod.LOGGER.info("{} its own way back held at {}: it leads to {}, by {} its own walk took it down from (F-25c6k16)",
                    player.getName().getString(), lastFeet.toShortString(), pos(daylight).toShortString(), pos(from).toShortString());
        }
        return true;
    }

    /** Each tick of its plan: where it stands added to its way in, begun afresh under open sky. */
    private void noteWayIn(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        if (!world.getDimension().hasSkyLight()) return;
        var way = waysIn.computeIfAbsent(world.getRegistryKey(), k -> new java.util.ArrayList<>());
        var footing = wayFooting.computeIfAbsent(world.getRegistryKey(), k -> new HashMap<>());
        Cell feet = cell(lastFeet);
        if (world.isSkyVisible(lastFeet.up())) {
            if (way.size() == 1 && way.getFirst().equals(feet)) return;
            way.clear();
            footing.clear();
            way.add(feet);
            noteFooting(footing, world, lastFeet);
            endWayBack();
            roofedDaylight = null;
            return;
        }
        if (way.size() > 1 && way.getFirst().equals(feet) && !feet.equals(roofedDaylight)) {
            roofedDaylight = feet;
            KindredMod.LOGGER.info("{} its own way back is at its end at {} with no open sky over it: not walked back to from within {} blocks below (F-25c6k16d)",
                    player.getName().getString(), lastFeet.toShortString(), ROOFED_BELOW);
        }
        if (way.isEmpty() || way.getLast().equals(feet)) return; // No daylight known: nothing to go back to.
        if (way.getLast().squaredDistance(feet) > WAY_GAP * WAY_GAP) {
            // Not walked here: if it has stood here before, on from there; otherwise the way back is not known.
            int back = dev.kindred.core.route.WayBack.along(way, feet, 2);
            if (back < 0) {
                way.clear();
                footing.clear();
                endWayBack();
                return;
            }
            way.add(way.get(back));
        }
        way.add(feet);
        noteFooting(footing, world, lastFeet);
        if (way.size() > WAY_IN_MOST) {
            var shortest = dev.kindred.core.route.WayBack.shortest(way, List.of());
            way.clear();
            way.addAll(shortest.reversed());
            footing.keySet().retainAll(new HashSet<>(way));
        }
    }

    /** What bears it at {@code feet}, the cell it is in now: nothing noted when it is falling through it. */
    private static void noteFooting(Map<Cell, dev.kindred.core.route.WayBack.Footing> footing, ServerWorld world, BlockPos feet) {
        if (world.getFluidState(feet).isIn(FluidTags.WATER) || world.getFluidState(feet.down()).isIn(FluidTags.WATER)
                || world.getBlockState(feet).isIn(net.minecraft.registry.tag.BlockTags.CLIMBABLE)) footing.put(cell(feet), dev.kindred.core.route.WayBack.Footing.HELD);
        else if (!passable(world, feet.down())) footing.putIfAbsent(cell(feet), dev.kindred.core.route.WayBack.Footing.GROUND);
    }

    private void endWayBack() {
        ownWayBack = List.of();
        brokenJoins.clear();
        wayEndedAt = wayLegTo = wayGivenUpAt = -1;
        wayTries = wayClears = 0;
        wayOfferedAt = -1;
        wayVetoedUntil = -1;
    }

    /** What its pickaxes can still dig between them, in blocks. */
    private static int digsLeft(ServerPlayerEntity player) {
        int left = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            var stack = inventory.getStack(slot);
            if (stack.isIn(ItemTags.PICKAXES)) left += stack.getMaxDamage() - stack.getDamage();
        }
        return left;
    }

    /**
     * Out of the ground by its own steps (F-25c6k16), when it has no pickaxe, or none that would last the {@value
     * #DUG_A_BLOCK} blocks a new way up digs for each block of height: the shortest way over the cells it stood in since it
     * was last under open sky, worked out once and again only after a break, followed a leg at a time, down through its dips
     * too. A cell of it filled in is dug open. A break gets {@value #BREAK_TRIES} tries, then is taken off the way; with no
     * way left it gives up for the climb, and comes back to it only from a cell nearer daylight than where it gave up. In
     * e40c12 101 Kindred, its pickaxe worn out under a lake at Y=45, had 373 steps of its own to daylight, down to Y=19 and
     * up again, and spent 220 minutes under the lake: the walk back ({@link #retrace}) never leads down.
     */
    private Optional<Task> wayBack(NativePlayerBody body, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        var way = waysIn.get(world.getRegistryKey());
        if (retraceBarred || way == null || way.size() < 3 || !underground(player)) return Optional.empty();
        Cell feet = cell(lastFeet), daylight = way.getFirst();
        if (carriesPickaxe(player) && digsLeft(player) >= DUG_A_BLOCK * Math.max(1, daylight.y() - feet.y())) return Optional.empty();
        // It has stood there since and seen no sky: the climb's from here, not walked back down to after each step up.
        if (daylight.equals(roofedDaylight) && feet.y() > daylight.y() - ROOFED_BELOW) return Optional.empty();
        if (walkedDownFrom(player, daylight)) return Optional.empty();
        if (!world.getRegistryKey().equals(wayBackWorld)) {
            endWayBack();
            wayBackWorld = world.getRegistryKey();
        }
        // In the air on a step of it, it is read from a little further off, and never worked out afresh.
        boolean midStep = !player.isOnGround() && !player.isTouchingWater();
        int at = midStep ? dev.kindred.core.route.WayBack.along(ownWayBack, feet, 3) : alongOwnWay(feet);
        if (midStep && at < 0) return Optional.empty();
        if (wayGivenUpAt >= 0) {
            // Only from on its feet well past the break, not from beside it: the break itself is a cell or two through.
            int past = midStep ? -1 : dev.kindred.core.route.WayBack.along(ownWayBack, feet, 1);
            if (past <= wayGivenUpAt + 1) return Optional.empty();
            wayGivenUpAt = -1; // The climb has brought it past the break.
            wayTries = wayClears = 0;
        }
        if (at < 0) {
            if (lastTick < wayVetoedUntil) return Optional.empty();
            long began = System.nanoTime();
            ownWayBack = dev.kindred.core.route.WayBack.shortest(way, brokenJoins);
            if (leadsDownForNothing(player, feet, world)) return Optional.empty();
            KindredMod.LOGGER.info("{} its own way back from {} to daylight at {}: {} steps of the {} it took in, {} broken, worked out in {} us (F-25c6k16)",
                    player.getName().getString(), lastFeet.toShortString(), pos(daylight).toShortString(), ownWayBack.size(), way.size(),
                    brokenJoins.size(), (System.nanoTime() - began) / 1000);
            wayEndedAt = wayLegTo = -1;
            at = alongOwnWay(feet);
            if (at < 0) return Optional.empty();
        }
        if (at >= ownWayBack.size() - 1) return Optional.empty();
        // Water over its way since: only what one breath swims, begun with a full one; more is a break at once. Its breath
        // comes first (the goal's own way up for air), so with its head under water and air short this has no say.
        int under = 0;
        for (int i = at + 1; i < ownWayBack.size() && i <= at + WAY_LEG + BREATH_CELLS; i++) {
            BlockPos head = pos(ownWayBack.get(i)).up();
            if (!world.isChunkLoaded(head) || !world.getFluidState(head).isIn(FluidTags.WATER)) {
                if (i > at + WAY_LEG) break;
                under = 0;
            } else if (++under > BREATH_CELLS) {
                breakJoin(i - under, "under water past one breath");
                return ownWayBack.isEmpty() || wayGivenUpAt >= 0 ? Optional.empty() : wayBack(body, label);
            }
        }
        if (player.getAir() < player.getMaxAir()) {
            if (player.isSubmergedInWater()) return Optional.empty();
            for (int i = at + 1; i <= Math.min(at + WAY_LEG, ownWayBack.size() - 1); i++) {
                if (world.getFluidState(pos(ownWayBack.get(i)).up()).isIn(FluidTags.WATER))
                    return Optional.of(new Task("native_wait", Map.of("seconds", "1"), label + ": its breath back" + OWN_WAY_BACK));
            }
        }
        // A cell just ahead filled in, or its headroom: opened, as far as it reaches.
        for (int i = at; i <= Math.min(at + 2, ownWayBack.size() - 1); i++) {
            // The room over its head for the step up from it, too, where it stands on something: a cell it only fell through on
            // its way down a stair is stepped past, and the rock over that is left alone.
            boolean stepUp = i + 1 < ownWayBack.size() && ownWayBack.get(i + 1).y() > ownWayBack.get(i).y()
                    && !passable(world, pos(ownWayBack.get(i)).down());
            for (BlockPos open : stepUp ? new BlockPos[]{pos(ownWayBack.get(i)).up(2), pos(ownWayBack.get(i)).up(), pos(ownWayBack.get(i))}
                    : new BlockPos[]{pos(ownWayBack.get(i)).up(), pos(ownWayBack.get(i))}) {
                if (passable(world, open) || wayClears >= 8) continue;
                if (breakableNow(body, open)) return Optional.of(clearAt(open, label + ": open its way at " + open.toShortString() + OWN_WAY_BACK));
                if (handClearable(body, open)) return Optional.of(clearAt(open, label + ": open its way at " + open.toShortString() + " by hand" + OWN_WAY_BACK));
            }
        }
        who = player.getName().getString();
        if (wayLegTo <= at) {
            // A shorter leg after a refusal, so the walk is asked only for the cells just ahead.
            int leg = wayTries == 0 ? WAY_LEG : 2;
            wayLegTo = Math.min(at + leg, ownWayBack.size() - 1);
            while (wayLegTo > at + 1 && ownWayBack.get(wayLegTo).squaredDistance(feet) > 20 * 20) wayLegTo--;
        }
        wayOfferedAt = lastTick;
        return Optional.of(go(pos(ownWayBack.get(wayLegTo)), 0.8, true, label + OWN_WAY_BACK));
    }

    /**
     * A way back worked out just now that goes lower than where it stands and has a rise it cannot walk: not started, and
     * today's climb goes on as if it had none (Amendment 3). In e40c13 two of the four long stays with no pickaxe had such a
     * way: 606 Echo's 18 and 20261030 Echo's 27 blocks down, to the foot of a stair whose floor it had since dug out. Asked
     * again every five seconds at most, for its climb may bring it below the way's lowest.
     */
    private boolean leadsDownForNothing(ServerPlayerEntity player, Cell feet, ServerWorld world) {
        var lowest = ownWayBack.stream().mapToInt(Cell::y).min();
        if (lowest.isEmpty() || lowest.getAsInt() >= feet.y()) return false;
        var rise = dev.kindred.core.route.WayBack.tooSteep(ownWayBack, wayFooting.getOrDefault(world.getRegistryKey(), Map.of()));
        if (rise == null) return false;
        if (lastTick - wayVetoSaid >= 1200) {
            wayVetoSaid = lastTick;
            KindredMod.LOGGER.info("{} its own way back not started from {}: it goes down from Y {} to Y {}, and has a rise of {} at {} it cannot walk (F-25c6k16)",
                    player.getName().getString(), lastFeet.toShortString(), feet.y(), lowest.getAsInt(), rise.up(), pos(ownWayBack.get(rise.at())).toShortString());
        }
        ownWayBack = List.of();
        wayVetoedUntil = lastTick + 100;
        return true;
    }

    /**
     * Where along its way back it stands: the cell it is in, when that is on the way, or else the furthest beside it. Read
     * from beside alone, a player sealed in by its own night's shelter was counted two cells on, round the corner of its
     * seal, and never opened the cell between: 20 of 20 punched their way up from the bottom instead.
     */
    private int alongOwnWay(Cell feet) {
        int on = dev.kindred.core.route.WayBack.along(ownWayBack, feet, 0.5);
        return on >= 0 ? on : dev.kindred.core.route.WayBack.along(ownWayBack, feet, 1.5);
    }

    /** In the water on a leg of its own way back given it in the last few seconds, with half its breath or more. */
    private boolean swimsItsWayBack(ServerPlayerEntity player) {
        return wayGivenUpAt < 0 && wayOfferedAt >= 0 && lastTick - wayOfferedAt <= 100 && player.getAir() >= player.getMaxAir() / 2
                && dev.kindred.core.route.WayBack.along(ownWayBack, cell(player.getBlockPos()), 2) >= 0;
    }

    private long wayOfferedAt = -1;

    /** A leg of its own way back ended, or a cell of it was opened: further along, or one try at the break here used. */
    private void wayBackLegEnded(boolean opened) {
        if (ownWayBack.isEmpty() || lastFeet == null) return;
        int at = alongOwnWay(cell(lastFeet));
        wayLegTo = -1;
        if (opened) {
            wayClears++;
            return;
        }
        // Further than where its last leg ended: told from there, for its plan chooses the next leg while it still walks this one.
        if (at > wayEndedAt) {
            wayEndedAt = at;
            wayTries = wayClears = 0;
            return;
        }
        if (++wayTries < BREAK_TRIES || at < 0 || at >= ownWayBack.size() - 1) return;
        breakJoin(at, wayTries + " tries");
    }

    /** The join of its way back from {@code at} on is broken: another way over its own cells, or given up here for the climb. */
    private void breakJoin(int at, String why) {
        brokenJoins.add(new dev.kindred.core.route.WayBack.Join(ownWayBack.get(at), ownWayBack.get(at + 1)));
        var way = waysIn.get(wayBackWorld);
        var round = way == null || brokenJoins.size() > 4 ? List.<Cell>of() : dev.kindred.core.route.WayBack.shortest(way, brokenJoins);
        KindredMod.LOGGER.info("{} its own way back broken at {} ({}): {} (F-25c6k16)", who, pos(ownWayBack.get(at)).toShortString(), why,
                round.isEmpty() ? "given up here for the climb" : "another of " + round.size() + " steps");
        wayTries = wayClears = 0;
        if (round.isEmpty()) wayGivenUpAt = at;
        else {
            ownWayBack = round;
            wayEndedAt = wayLegTo = -1;
        }
    }

    /** Index of the trail cell nearest the player, the latest of equals. */
    private int nearestOnTrail() {
        int index = -1, i = 0;
        double best = Double.MAX_VALUE;
        for (BlockPos cell : trail) {
            double d = cell.getSquaredDistance(lastFeet);
            if (d <= best) { best = d; index = i; }
            i++;
        }
        return index;
    }

    /**
     * For fixtures only, a setter: sets where it stands now and its way in, as its plan's tick would record them
     * (F-25c4at1). Package-private; called from no main source.
     */
    void wayInForTest(BlockPos feet, List<BlockPos> way) {
        lastFeet = feet.toImmutable();
        trail.clear();
        for (BlockPos cell : way) trail.addLast(cell.toImmutable());
        var cells = new java.util.ArrayList<Cell>();
        for (BlockPos at : way) cells.add(cell(at));
        waysIn.put(net.minecraft.world.World.OVERWORLD, cells); // The fixtures' world (F-25c6k16).
        wayFooting.remove(net.minecraft.world.World.OVERWORLD);
        endWayBack();
    }

    /** The same, with what bore it in each cell read from {@code world}'s blocks as they stand, as {@link #noteWayIn} reads it. */
    void wayInForTest(ServerWorld world, BlockPos feet, List<BlockPos> way) {
        wayInForTest(feet, way);
        var footing = wayFooting.computeIfAbsent(world.getRegistryKey(), k -> new HashMap<>());
        for (BlockPos at : way) noteFooting(footing, world, at);
    }

    /**
     * For fixtures only: moves its clock on to {@code tick} and asks for the walk back from where it stands, as the climb
     * asks for it (F-25c4at1); the walk back it chooses is recorded as the climb's would be. Package-private; called from no
     * main source.
     */
    Optional<Task> walkBackForTest(NativePlayerBody body, long tick) {
        lastTick = Math.max(lastTick, tick);
        return retrace(body, "Climb toward the surface for logs");
    }

    /**
     * For fixtures only: asks for its way up as the climb toward the surface does ({@link #wayUpBy}), from where it stands
     * and along its way in as set (F-22c135). Package-private; called from no main source.
     */
    Optional<Task> wayUpByForTest(NativePlayerBody body) {
        return wayUpBy(body, "Climb toward the surface for logs");
    }

    /**
     * Back along its own trail: each leg to the highest cell it stood in within a score of blocks, further back along
     * the way it came than where it stands now, or under open sky, so loops in the way in are cut short.
     */
    private Optional<Task> retrace(NativePlayerBody body, String label) {
        who = body.entity().getName().getString(); // For the line at the walk back's end (F-25c4at2).
        if (retraceBarred) return Optional.empty();
        var world = body.entity().getServerWorld();
        // A walk back that cannot start completes at once without moving; asked for again it only loops (the
        // staircase fixture, its foot open, stood in a pit for three minutes). Another way out gets half a minute.
        if (retraceDone) {
            retraceDone = false;
            if (retraceFrom != null && retraceFrom.getManhattanDistance(lastFeet) <= 1) retraceStalledUntil = lastTick + 600;
        }
        // Only while it is still there: once it has climbed up or moved away, the way it came is worth a try again.
        if (lastTick < retraceStalledUntil && retraceFrom != null && retraceFrom.getManhattanDistance(lastFeet) <= 1
                && lastFeet.getY() <= retraceFrom.getY()) return Optional.empty();
        // A walk back that ended lower than it began (F-25c4at1) is held while it stands within three of where that walk
        // began, horizontally, and no higher: the climb's step up and its cut through have their turn. Not a threshold or
        // timeout loosened: the same while, the climb's own rule that the way back up never leads down, read from where
        // the walk ended.
        if (lastTick < retraceLowerUntil && retraceLowerFrom != null && lastFeet.getY() <= retraceLowerFrom.getY()
                && horizontalSquared(retraceLowerFrom, lastFeet) <= 3 * 3) return Optional.empty();
        if (trail.size() < 2) return Optional.empty();
        int index = nearestOnTrail();
        var cells = new java.util.ArrayList<>(trail);
        BlockPos target = null;
        boolean targetSky = false;
        for (int i = index - 1; i >= 0; i--) {
            BlockPos cell = cells.get(i);
            // The way back up never leads down: climbing out of where it was shut in, the way it came was back into it.
            if (cell.getSquaredDistance(lastFeet) > 20 * 20 || blocked(cell) || dangerous(cell) || cell.getY() < lastFeet.getY()) continue;
            boolean sky = world.isSkyVisible(cell.up());
            // Open sky first, then height; between equals, the one further back along the way in.
            boolean better = target == null || sky && !targetSky || sky == targetSky && cell.getY() >= target.getY();
            if (better) {
                target = cell;
                targetSky = sky;
            }
        }
        if (target == null || target.getSquaredDistance(lastFeet) < 2) return Optional.empty();
        // Where its run of offers began (F-25c4at2): an offer again before the walk ends, as the plan looks again while it
        // walks, is the same walk, and does not move where it began.
        if (retraceChosenAt == null || lastTick - retraceOfferedAt > RETRACE_RUN_GAP) retraceChosenAt = lastFeet;
        retraceOfferedAt = lastTick;
        retraceLastOffer = lastFeet; // F-25c4at1's "chosen at", for the line at the walk's end (F-25c4at2).
        return Optional.of(go(target, 0.8, true, label + ": back the way it came"));
    }

    /**
     * Where its run of walk-back offers began, for the guard on one that ends lower (F-25c4at1); kept through offers again
     * until the walk ends (F-25c4at2).
     */
    private BlockPos retraceChosenAt;
    /** When the walk back was last offered; a run with no offer for {@link #RETRACE_RUN_GAP} ticks is over (F-25c4at2). */
    private long retraceOfferedAt = -1;
    private static final long RETRACE_RUN_GAP = 200;
    /** Where the walk back was last offered, F-25c4at1's "chosen at", for the line at the walk's end (F-25c4at2). */
    private BlockPos retraceLastOffer;
    /** Where a walk back that ended lower than it began was chosen, and until when the way back is held from there. */
    private BlockPos retraceLowerFrom;
    private long retraceLowerUntil = -1;

    private static int horizontalSquared(BlockPos a, BlockPos b) {
        int dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    /**
     * Out of a hole it can neither walk nor step out of, as a player gets out: a block of its own placed under its
     * feet at the top of a jump, and again until it can walk on. Only with head room to jump into and a filler block
     * to spare; quicker than punching a staircase by hand.
     */
    private Optional<Task> pillarOut(NativePlayerBody body, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (!player.isOnGround() || !boxedIn(world, feet) || !passable(world, feet.up(2))) return Optional.empty();
        var inventory = player.getInventory();
        int slot = wayBlockSlot(inventory);
        if (slot < 0) return Optional.empty();
        if (slot >= 9) return Optional.of(swapToHotbar(body, slot, "Ready a block"));
        return Optional.of(new Task("native_pillar", coords(feet, Map.of("slot", String.valueOf(slot))), label + ": pillar up"));
    }

    /** No side to walk out of or step up onto. */
    private static boolean boxedIn(ServerWorld world, BlockPos feet) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos next = feet.offset(side);
            if (passable(world, next) && passable(world, next.up())) return false;
            if (passable(world, next.up()) && passable(world, next.up(2)) && passable(world, feet.up(2))) return false;
        }
        return true;
    }

    /** Where the last notch was cut from, and to which side: the step up onto it is taken from there (F-22c90). */
    private BlockPos notchFrom;
    private Direction notchSide;
    /** The last notch line said, so that each is said once a place (F-22c90). */
    private String notchSaid;
    /**
     * The cells whose notch it refused for what rests on them, each said once: moving between two such cells, a player in a
     * desert scene said its refusals 759 times over three runs (F-22c90). Log only; the refusal itself is as before.
     */
    private final Set<Long> notchRefused = new java.util.LinkedHashSet<>() {
        @Override public boolean add(Long cell) {
            if (contains(cell)) return false;
            if (size() >= 256) remove(iterator().next());
            return super.add(cell);
        }
    };
    /** Blocks quick to punch by hand: sand, gravel, dirt, grass, about a second each (F-22c90). */
    private static final float NOTCH_HARDNESS = 0.6f;

    /**
     * With no pickaxe, under open sky, beside a rise of two: the top block of the rise beside it cut by hand, and the step up
     * onto the block below it, as a player with nothing to place gets up a two-block bank (F-22c90). Read from what it stands
     * beside only: the sky over its own column, and the column on each side of it, its feet to three over, each cell within
     * reach; never the heightmap. Only where that top block is soft (no harder than {@value #NOTCH_HARDNESS}), may be broken by
     * hand, has no liquid by it, and has no sand or gravel over it, which would come down into the cell it steps into: the
     * rule the climb keeps over its own head.
     */
    private Optional<Task> notch(NativePlayerBody body, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (!world.getDimension().hasSkyLight() || !world.isSkyVisible(feet.up()) || !passable(world, feet.up(2))) return Optional.empty();
        // The notch cut from here: on up onto it, the way the climb steps up.
        if (feet.equals(notchFrom) && notchSide != null) {
            BlockPos landing = feet.offset(notchSide).up();
            if (passable(world, landing) && passable(world, landing.up()) && !passable(world, landing.down())) {
                digDirection(notchSide);
                sayNotch(player, "step up onto it, into " + landing.toShortString() + " from " + feet.toShortString());
                return climb(body, label + ": up onto its notch");
            }
        }
        // Up on its notch, and on up the bank the same way: stepped up onto it, its next plan, still stranded, walked it back
        // the way it came, down off the bank again (the staged fixture's second copy, 3,620 ticks to its wood).
        if (notchFrom != null && notchSide != null && feet.getY() > notchFrom.getY() && feet.getY() <= notchFrom.getY() + 2
                && horizontalSquared(feet, notchFrom) <= 2 * 2) {
            BlockPos step = feet.offset(notchSide);
            if (!passable(world, step) && passable(world, step.up()) && passable(world, step.up(2))) {
                digDirection(notchSide);
                sayNotch(player, "step on up the bank, into " + step.up().toShortString() + " from " + feet.toShortString());
                return climb(body, label + ": on up the bank");
            }
        }
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos step = feet.offset(side);
            BlockPos landing = step.up();
            // A rise of two: the block beside it and the one over that, with room over them to stand.
            if (passable(world, step) || passable(world, landing) || !passable(world, landing.up()) && !fallsOn(world, landing)) continue;
            if (eyeDistance(player, landing) > REACH || blocked(landing) || blocked(step)) continue;
            BlockState top = world.getBlockState(landing);
            if (fallsOn(world, landing)) {
                if (notchRefused.add(landing.asLong())) sayNotch(player, "refused at " + landing.toShortString() + ": " + Registries.BLOCK.getId(world.getBlockState(landing.up()).getBlock()).getPath() + " over it would come down into the cell it steps into");
                continue;
            }
            if (!passable(world, landing.up(2))) continue;
            if (top.getHardness(world, landing) > NOTCH_HARDNESS || liquidNear(world, landing) || !handClearable(body, landing)) continue;
            notchFrom = feet;
            notchSide = side;
            digDirection(side);
            sayNotch(player, "cut at " + landing.toShortString() + ", " + Registries.BLOCK.getId(top.getBlock()).getPath() + ", a rise of two from " + feet.toShortString());
            return Optional.of(clearAt(landing, label + ": cut a notch at " + landing.toShortString() + " by hand"));
        }
        return Optional.empty();
    }

    /**
     * Up the rise from its notch: stranded no longer, nor its climb held. Both held on up there, within three blocks of where
     * its walks were refused, and its next plans walked it back down off the bank, "Head back up toward home" and "back the
     * way it came" (the staged fixture's eighth copy, 3,605 ticks to its wood; F-22c90).
     */
    private void notchClimbed(ServerPlayerEntity player) {
        if (notchFrom == null || lastFeet.getY() < notchFrom.getY() + 2 || horizontalSquared(lastFeet, notchFrom) > 3 * 3) return;
        if (!player.isOnGround()) return;
        KindredMod.LOGGER.info("{} notch climbed to {} from {}: stranded no longer{} (F-22c90)", player.getName().getString(),
                lastFeet.toShortString(), notchFrom.toShortString(), stranded() ? ", it was" : "");
        strandedWalks = 0;
        strandedAt = null;
        surfaceClimbTick = Long.MIN_VALUE / 2;
        notchFrom = null;
        notchSide = null;
    }

    /** Sand or gravel resting directly on {@code cell}: dug out, it comes down into it. */
    private static boolean fallsOn(ServerWorld world, BlockPos cell) {
        return world.getBlockState(cell.up()).getBlock() instanceof net.minecraft.block.FallingBlock;
    }

    private void sayNotch(ServerPlayerEntity player, String what) {
        if (what.equals(notchSaid)) return;
        notchSaid = what;
        KindredMod.LOGGER.info("{} notch {} (F-22c90)", player.getName().getString(), what);
    }

    /**
     * A staircase one step up along its heading: clear the head room above, then the two cells over the
     * block ahead, and step up onto it. The way out when the job needs the surface (F-35e: the core's {@code Digger}).
     */
    Optional<Task> climb(NativePlayerBody body, String label) {
        return digger.climb(dig(body), label);
    }

    /** The heading its staircases and tunnels dig along. */
    private Direction digDirection() {
        return direction(digger.heading());
    }

    private void digDirection(Direction heading) {
        digger.heading(side(heading));
    }

    private static Cell cell(BlockPos pos) {
        return NativeNavigator.cell(pos);
    }

    private static BlockPos pos(Cell cell) {
        return NativeNavigator.pos(cell);
    }

    private static Side side(Direction direction) {
        return switch (direction) {
            case DOWN -> Side.DOWN;
            case UP -> Side.UP;
            case NORTH -> Side.NORTH;
            case SOUTH -> Side.SOUTH;
            case WEST -> Side.WEST;
            case EAST -> Side.EAST;
        };
    }

    private static Direction direction(Side side) {
        return switch (side) {
            case DOWN -> Direction.DOWN;
            case UP -> Direction.UP;
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
            case EAST -> Direction.EAST;
        };
    }

    /** The player as the core's dig decisions see it: each fact answered by this campaign's own test, each step its task. */
    private Digger.Body<Task> dig(NativePlayerBody body) {
        return new Dig(body);
    }

    private final class Dig implements Digger.Body<Task> {
        private final NativePlayerBody body;
        private final ServerPlayerEntity player;
        private final WorldDig world;
        /** Cells this dig never breaks into, besides those set aside: a frame's own, for a dig back up to it (F-25c4dm1). */
        private final Set<Long> keep;

        Dig(NativePlayerBody body) {
            this(body, Set.of());
        }

        Dig(NativePlayerBody body, Set<Long> keep) {
            this.body = body;
            this.player = body.entity();
            this.world = new WorldDig(player.getServerWorld());
            this.keep = keep;
        }

        @Override public DigTerrain world() { return world; }
        @Override public Cell feet() { return cell(player.getBlockPos()); }
        @Override public long now() { return lastTick; }
        // The dig's own lines, few and said once a place, to the console too, with its name (F-25c4dp): how often a way aside
        // from under a block it may not dig is begun, read from a run's console.
        @Override public void event(String line) {
            PortalRunCampaign.this.event(line);
            KindredMod.LOGGER.info("{} digs: {}", player.getName().getString(), line);
        }
        // F-22c130: the dig's diagnostic lines, to the console only; never an event the strategist is told of.
        @Override public void diagnostic(String line) {
            KindredMod.LOGGER.info("{} digs (diagnostic): {}", player.getName().getString(), line);
        }
        @Override public boolean onGround() { return player.isOnGround(); }
        @Override public boolean swimming() { return PlayerRuntime.inDeepWater(player); }
        @Override public boolean groundBelow() { return PortalRunCampaign.groundBelow(player); }
        @Override public boolean blocked(Cell cell) { return keep.contains(cell.asLong()) || PortalRunCampaign.this.blocked(pos(cell)); }
        @Override public void setAside(Cell cell, long until) { cellsAside.until(cell.asLong(), until); }
        @Override public boolean breakableNow(Cell cell) { return PortalRunCampaign.this.breakableNow(body, pos(cell)); }
        @Override public boolean handClearable(Cell cell) { return PortalRunCampaign.this.handClearable(body, pos(cell)); }
        @Override public boolean handClearableLater(Cell cell) { return PortalRunCampaign.this.handClearableLater(body, pos(cell)); }
        @Override public boolean snareClearable(Cell cell) { return PortalRunCampaign.this.snareClearable(body, pos(cell)); }
        @Override public boolean opensOverLava(Cell cell) {
            BlockPos at = pos(cell);
            return eyeDistance(player, at) <= REACH && body.miningEligible(at)
                    && RoamingEdits.breakDenial(player, at, policy, false, false, true) == null
                    && NativeBreakAction.bestTool(body, player.getServerWorld().getBlockState(at)) != -2;
        }
        @Override public boolean harvestable(Cell cell) { return PortalRunCampaign.this.harvestable(body, pos(cell)); }
        @Override public boolean islandEdge(Cell cell) { return PortalRunCampaign.this.islandEdge(player, pos(cell)); }
        @Override public boolean dangerBelow(Cell cell) { return PortalRunCampaign.this.dangerBelow(pos(cell)); }
        @Override public int wayBlockSlot() { return PortalRunCampaign.this.wayBlockSlot(player.getInventory()); }
        @Override public Task go(Cell to, double range, boolean partial, String label) { return PortalRunCampaign.go(pos(to), range, partial, label); }
        @Override public Task clear(Cell cell, String label) { return clearAt(pos(cell), label); }
        @Override public Task openOverLava(Cell cell, String label) {
            return new Task("native_break", coords(pos(cell), Map.of("collect", "false", "over_lava", "true")), label);
        }
        @Override public Task settle(String label) { return new Task("native_wait", Map.of("seconds", "1"), label); }
        @Override public Task pillar(Cell feet, int slot, String label) {
            return new Task("native_pillar", coords(pos(feet), Map.of("slot", String.valueOf(slot))), label);
        }
        @Override public Task swap(int slot, String label) { return swapToHotbar(body, slot, label); }
        @Override public Optional<Task> fill(Cell cell, String label) { return placeBlock(body, pos(cell), label); }
    }

    /** A two-high tunnel forward along its heading; walls it exposes are scanned for ores. */
    /**
     * The next thing to do on a route that may dig, bridge or pillar (F-10e), as a player gets about where walking
     * alone will not do: walk on to where the route first needs work, or do that work, digging what is in the way,
     * placing a block of its own to bridge a gap, or pillaring up. Planned afresh on every pass from where the player
     * stands, so each step is one ordinary recorded skill under the edit policy, and a world that changed is seen.
     */
    /**
     * Neither on the ground nor touching water: no way is planned from here, whatever there is to plan ({@link #buildRoute}
     * answers nothing). A caller that takes that nothing as "no way" asks this first (F-25c6k18).
     */
    static boolean inTheAir(ServerPlayerEntity player) { return !player.isOnGround() && !player.isTouchingWater(); }

    /** Positions one route plan may look at: about 25 microseconds each on the server thread. */
    static final int ROUTE_NODES = 2_500;

    /** {@link #buildRoute(NativePlayerBody, BlockPos, java.util.function.Predicate, boolean, String)} under the server's current edit policy. */
    Optional<Task> buildRoute(NativePlayerBody body, EditPolicy.ServerPolicy policy, BlockPos target, java.util.function.Predicate<BlockPos> goal, String label) {
        return buildRoute(body, policy, target, goal, false, label);
    }

    /** As above; {@code needEdit} refuses a way that only walks, for a caller whose walk there has just failed. */
    Optional<Task> buildRoute(NativePlayerBody body, EditPolicy.ServerPolicy policy, BlockPos target, java.util.function.Predicate<BlockPos> goal,
                              boolean needEdit, String label) {
        this.policy = policy;
        return buildRoute(body, target, goal, needEdit, label);
    }

    /**
     * The next step of the cheapest way toward {@code target} that may dig, bridge and pillar ({@link NativeRoutePlanner}):
     * a walk up to the first change it makes, or that change. {@code needEdit} refuses a way that only walks, for a
     * caller whose walk there has just failed.
     */
    Optional<Task> buildRoute(NativePlayerBody body, BlockPos target, java.util.function.Predicate<BlockPos> goal, boolean needEdit, String label) {
        standing(body);
        var player = body.entity();
        if (inTheAir(player)) return Optional.empty(); // Mid-jump: plan on landing.
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var inventory = player.getInventory();
        int blocks = 0;
        if (policy != null && policy.autonomousEditsEnabled()) {
            for (int s = 0; s < 36; s++) if (SEALING.contains(inventory.getStack(s).getItem())) blocks += inventory.getStack(s).getCount();
        }
        // A way whose plans have come back hopeless lately is not planned again until its cooldown is out: from a cell it
        // was judged from, the task that plan gave is given again, if it only walks (F-25c6k1).
        var inputs = planInputs(body, blocks);
        var memo = futile(player, world, feet, target, needEdit, label, inputs);
        if (memo != null && world.getTime() < memo.until) {
            var served = memo.tasks.get(feet.asLong());
            if (served != null && servable(served)) {
                if (memo.servedFrom.add(feet.asLong())) KindredMod.LOGGER.info("{} route toward {} served from the last plan at {} (F-25c6k1)",
                        player.getName().getString(), target.toShortString(), feet.toShortString());
                memo.served++;
                var way = memo.ways.get(feet.asLong());
                if (way != null) {
                    wayCells.clear();
                    wayCells.addAll(way);
                }
                return served;
            }
        }
        var allowance = new NativeRoutePlanner.Allowance(cell -> diggableLater(body, cell), cell -> !blocked(cell), blocks);
        long started = System.nanoTime();
        var planner = new NativeRoutePlanner(new NativeNavigator(world), allowance);
        var route = planner.find(feet, target, goal, ROUTE_NODES, 48);
        // A stair landing passed over for lava beside it (F-25c6l4b), said at most every 10 s.
        var landing = planner.firstLandingBesideLava();
        if (landing != null && world.getTime() - landingLogged >= 200) {
            landingLogged = world.getTime();
            KindredMod.LOGGER.info("{} route toward {}: stair landing at {} refused, lava beside it at {}; {} such in the plan, its first step {} (F-25c6l4b)",
                    player.getName().getString(), target.toShortString(), landing[0].toShortString(), landing[1].toShortString(),
                    planner.landingsBesideLava(), route.steps().isEmpty() ? "none" : route.steps().getFirst().kind() + " to " + route.steps().getFirst().to().toShortString());
        }
        long millis = (System.nanoTime() - started) / 1_000_000;
        // Planned on the server thread: a slow plan shows in the log, so live runs can tell whether it costs ticks.
        if (millis >= 20) KindredMod.LOGGER.info("{} planned a way toward {} in {} ms ({} positions, {})", player.getName().getString(),
                target.toShortString(), millis, route.expanded(), route.complete() ? "complete" : "partial");
        var task = routeTask(body, route, needEdit, label);
        var judged = judgePlan(player, world, feet, target, needEdit, label, inputs, route);
        if (judged != null) {
            judged.tasks.put(feet.asLong(), task);
            if (!route.steps().isEmpty()) judged.ways.put(feet.asLong(), Set.copyOf(wayCells));
        }
        return task;
    }

    /** The task a plan gives: a walk up to its first change, or that change; empty when it has no step (or only walks, and an edit is wanted). */
    private Optional<Task> routeTask(NativePlayerBody body, NativeRoutePlanner.Route route, boolean needEdit, String label) {
        if (route.steps().isEmpty()) return Optional.empty();
        // The cells this way stands in and goes through, kept from the light of its torches while it is the way (F-22c70).
        wayCells.clear();
        for (var step : route.steps()) {
            wayCells.add(step.from().asLong());
            wayCells.add(step.to().asLong());
            wayCells.add(step.to().up().asLong());
            for (BlockPos cell : step.cells()) wayCells.add(cell.asLong());
        }
        int edit = route.firstEdit();
        if (edit < 0) return needEdit ? Optional.empty() : Optional.of(go(route.steps().getLast().to(), 0.5, true, label));
        if (edit > 0) return Optional.of(go(route.steps().get(edit - 1).to(), 0.4, false, label + ": walk on"));
        var firstKind = route.steps().getFirst().kind();
        Optional<Task> change = firstKind == NativeRoutePlanner.Kind.STAIR ? stairs(body, route, label)
                : firstKind == NativeRoutePlanner.Kind.BRIDGE ? bridges(body, route, label)
                : routeEdit(body, route.steps().getFirst(), label);
        lastRouteEdit = change.orElse(null);
        return change;
    }

    /** When F-25c6l4b's "stair landing … refused" line was last logged (world time). */
    private long landingLogged = Long.MIN_VALUE / 2;

    /** The last change a made way asked for: if it fails, its cell is set aside so the next plan goes another way. */
    private Task lastRouteEdit;
    /**
     * The cells of the way last planned to be made (F-22c70): every cell of it where it stands, steps and digs. No torch goes
     * in one while it is the plan: a torch put in the cell its way had just dug, its next stand, left it unable to pillar up
     * from there ("The cell it stands in is not open"), sealed in below its portal (NativeNightShelterGameTests, about one
     * run in 15). Kept for the plan's own life, not a time: a long pillar or stair takes as long as it takes.
     */
    private final Set<Long> wayCells = new HashSet<>();

    /**
     * What a plan from here depends on besides the ground (F-25c6k1): the sealing blocks it may spend, whether edits are
     * on, the tools it holds (what it can dig), and the cells the planner may not use ({@link #blocked(BlockPos)}: the
     * cover held and the cells set aside that have not yet run out, as one number, {@code aside}). A change to any is a new
     * plan. {@code failed} and {@code lastFailed} are the failed-task list's length and newest entry: any failed task, of
     * any kind, also forgets every way's memo and restarts its cooldown (F-25c6k1a, filed: whether to drop it).
     */
    private record PlanInputs(int blocks, boolean edits, String tools, int aside, int failed, String lastFailed) { }

    private PlanInputs planInputs(NativePlayerBody body, int blocks) {
        var inventory = body.entity().getInventory();
        var tools = new java.util.TreeSet<String>();
        for (int s = 0; s < 36; s++) {
            var item = inventory.getStack(s).getItem();
            if (item instanceof net.minecraft.item.MiningToolItem) tools.add(Registries.ITEM.getId(item).getPath());
        }
        return new PlanInputs(blocks, policy != null && policy.autonomousEditsEnabled(), String.join(",", tools), asideNow(),
                blocked.size(), blocked.isEmpty() ? "" : blocked.peekLast());
    }

    /**
     * The cells {@link #blocked(BlockPos)} refuses now, as one number (F-25c6k1): the cover held and every set-aside cell
     * whose time has not run out, in any order. A cell set aside, cleared or run out changes it.
     */
    private int asideNow() {
        int hash = 0, count = 0;
        for (long cell : coverHeld) {
            hash += Long.hashCode(cell * 0x9E3779B97F4A7C15L);
            count++;
        }
        for (var entry : cellsAside.blockedUntil().entrySet()) {
            if (entry.getValue() <= lastTick) continue;
            hash += Long.hashCode((entry.getKey() ^ 0x5DEECE66DL) * 0xC2B2AE3D27D4EB4FL);
            count++;
        }
        return 31 * hash + count;
    }

    /**
     * A way whose plans have come back hopeless (F-25c6k1): partial, and ending no nearer its target than the player has
     * stood. Kept for one caller's way (its label and whether it must edit) toward a target within {@link #FUTILE_SAME},
     * while the player stays within {@link #WAY_LEFT} of where it was first judged (further, it has left the way) and the plan's inputs are unchanged.
     * {@code best} is the nearest it has stood (blocks), {@code failures} the hopeless plans in a row, {@code until} the
     * world tick before which it is not planned again, and {@code near} the blocks round each cell it was judged from
     * (read only round the player's own feet), so a change there lets it be planned at once. While it cools down, the
     * task a judged cell's plan gave is given again from that cell without planning, if it only walks ({@link #servable}).
     */
    private static final class Futile {
        final BlockPos target, from;
        final net.minecraft.registry.RegistryKey<net.minecraft.world.World> dimension;
        final boolean needEdit;
        final String label;
        final PlanInputs inputs;
        final Map<Long, Integer> near = new HashMap<>();
        /** The task each judged cell's last plan gave (empty for none), and the cells it has been given again from. */
        final Map<Long, Optional<Task>> tasks = new HashMap<>();
        /** The way's cells ({@link #wayCells}) each judged cell's plan kept from torches, put back when its task is given again. */
        final Map<Long, Set<Long>> ways = new HashMap<>();
        final Set<Long> servedFrom = new HashSet<>();
        double best;
        int failures, served;
        long until;

        Futile(BlockPos target, BlockPos from, net.minecraft.registry.RegistryKey<net.minecraft.world.World> dimension, boolean needEdit,
               String label, PlanInputs inputs, double best) {
            this.target = target.toImmutable();
            this.from = from.toImmutable();
            this.dimension = dimension;
            this.needEdit = needEdit;
            this.label = label;
            this.inputs = inputs;
            this.best = best;
        }
    }

    /** The first hopeless plan's wait (ticks); it doubles with each in a row, to at most {@link #FUTILE_MAX}. */
    static final int FUTILE_FIRST = 20, FUTILE_MAX = 1200;
    /** Targets this close are one way (a goal's stand a block either side); a target further off is a new goal. */
    private static final double FUTILE_SAME = 2;
    /** Blocks nearer the target than it has stood that count as getting on (not a cell's to and fro). */
    private static final double FUTILE_GAIN = 2;
    /** At most this many ways remembered; the oldest goes first. */
    private static final int FUTILE_KEPT = 4;
    private final java.util.ArrayDeque<Futile> futile = new java.util.ArrayDeque<>();

    /**
     * The memo of this way toward {@code target}, kept up to date for where the player stands; null when there is none.
     * It is forgotten once the player has left it ({@link #WAY_LEFT}), has got on ({@link #FUTILE_GAIN} nearer than ever),
     * the plan's inputs have changed, or the blocks round its feet differ from when it was judged from this cell.
     */
    private Futile futile(ServerPlayerEntity player, ServerWorld world, BlockPos feet, BlockPos target, boolean needEdit, String label, PlanInputs inputs) {
        Futile memo = null;
        for (var m : futile) {
            // A pocket climb's target is the pocket cell itself, never a goal's stand a block either side: only the same one.
            boolean same = label.startsWith(POCKET_CLIMB) ? m.target.equals(target) : Math.sqrt(m.target.getSquaredDistance(target)) <= FUTILE_SAME;
            if (m.dimension == world.getRegistryKey() && m.needEdit == needEdit && m.label.equals(label) && same) { memo = m; break; }
        }
        if (memo == null) return null;
        Integer judged = memo.near.get(feet.asLong());
        if (Math.sqrt(memo.from.getSquaredDistance(feet)) > WAY_LEFT || !memo.inputs.equals(inputs)
                || Math.sqrt(feet.getSquaredDistance(target)) <= memo.best - FUTILE_GAIN
                || judged != null && judged != near(world, feet)) {
            forget(player, memo);
            return null;
        }
        return memo;
    }

    /** A memo forgotten; how many times it gave its last plan's task again, logged when it did (F-25c6k1). */
    private void forget(ServerPlayerEntity player, Futile memo) {
        futile.remove(memo);
        if (memo.served > 0) KindredMod.LOGGER.info("{} route toward {}: served from the last plan {} times, forgotten (F-25c6k1)",
                player.getName().getString(), memo.target.toShortString(), memo.served);
    }

    /**
     * Whether a task a hopeless plan gave may be given again without planning: only no task, or a walk. Never a break, a
     * placement, a bucket or an item used: those are planned afresh every time, whatever the memo holds (F-25c6k1).
     */
    private static boolean servable(Optional<Task> task) {
        return task.isEmpty() || "native_goto".equals(task.get().skill());
    }

    /**
     * After a plan toward {@code target}: one that ends no nearer than the player has stood, partial, starts or lengthens
     * the way's cooldown (logged at each such judgement, with how many in a row and the wait) and returns the memo, for the
     * plan's task to be kept for its cell; any other forgets it and returns null.
     */
    private Futile judgePlan(ServerPlayerEntity player, ServerWorld world, BlockPos feet, BlockPos target,
                             boolean needEdit, String label, PlanInputs inputs, NativeRoutePlanner.Route route) {
        double here = Math.sqrt(feet.getSquaredDistance(target));
        var memo = futile(player, world, feet, target, needEdit, label, inputs);
        double best = memo == null ? here : Math.min(memo.best, here);
        double end = route.steps().isEmpty() ? here : Math.sqrt(route.steps().getLast().to().getSquaredDistance(target));
        if (route.complete() || end < best - 1) {
            if (memo != null) forget(player, memo);
            return null;
        }
        if (memo == null) {
            memo = new Futile(target, feet, world.getRegistryKey(), needEdit, label, inputs, best);
            futile.addLast(memo);
            while (futile.size() > FUTILE_KEPT) forget(player, futile.peekFirst());
        }
        memo.best = best;
        memo.failures++;
        long wait = Math.min((long) FUTILE_FIRST << Math.min(memo.failures - 1, 16), FUTILE_MAX);
        memo.until = world.getTime() + wait;
        memo.near.put(feet.asLong(), near(world, feet));
        KindredMod.LOGGER.info("{} route toward {} futile (partial, no gain; ends {} blocks off, it has stood {} off) {} in a row: no plan for {} s",
                player.getName().getString(), target.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", end),
                String.format(java.util.Locale.ROOT, "%.1f", best), memo.failures, wait / 20);
        return memo;
    }

    /**
     * The blocks within two of the player's own {@code feet}, as one number: a change among them is a change to the way's
     * start. Kinds, not states, so flowing water or lava (a level changing every tick) is no change (125 reads).
     */
    private static int near(ServerWorld world, BlockPos feet) {
        int hash = 1;
        for (BlockPos at : BlockPos.iterate(feet.add(-2, -2, -2), feet.add(2, 2, 2))) {
            hash = 31 * hash + Registries.BLOCK.getRawId(world.getBlockState(at).getBlock());
        }
        return hash;
    }
    /** Farther than this from every cell of its last way, the player has left it and the way's cells are no longer kept. */
    static final int WAY_LEFT = 8;

    private Optional<Task> routeEdit(NativePlayerBody body, NativeRoutePlanner.Step step, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var inventory = player.getInventory();
        return switch (step.kind()) {
            case DIG -> step.cells().stream().filter(cell -> !passable(world, cell)).findFirst()
                    .map(cell -> clearAt(cell, label + ": dig " + cell.toShortString()));
            case BRIDGE -> placeBlock(body, step.cells().getFirst(), label + ": bridge " + step.cells().getFirst().toShortString());
            case PILLAR -> {
                int slot = wayBlockSlot(inventory);
                if (slot < 0) yield Optional.empty();
                if (slot >= 9) yield Optional.of(swapToHotbar(body, slot, "Ready a block"));
                yield Optional.of(new Task("native_pillar", coords(feet, Map.of("slot", String.valueOf(slot))), label + ": pillar up"));
            }
            case STAIR, WALK -> Optional.empty(); // A staircase is taken as a whole flight (buildRoute).
        };
    }

    /**
     * The route's staircase from where the player stands, as one flight (F-10h): its steps one after another, as many as
     * the blocks in one hotbar slot cover, up to {@link NativeStairAction#MAX_FLIGHT}.
     */
    private Optional<Task> stairs(NativePlayerBody body, NativeRoutePlanner.Route route, String label) {
        var inventory = body.entity().getInventory();
        int slot = wayBlockSlot(inventory);
        if (slot < 0) return Optional.empty();
        if (slot >= 9) return Optional.of(swapToHotbar(body, slot, "Ready a block"));
        int blocks = inventory.getStack(slot).getCount();
        var directions = new java.util.ArrayList<String>();
        for (var step : route.steps()) {
            if (directions.size() == NativeStairAction.MAX_FLIGHT) break;
            BlockPos from = step.from(), to = step.to();
            int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
            boolean stepUp = to.getY() == from.getY() + 1 && Math.abs(dx) + Math.abs(dz) == 1;
            // The walk up onto ground at the top of the flight is its last step, taken in the same movement.
            if (step.kind() == NativeRoutePlanner.Kind.WALK && stepUp && !directions.isEmpty()) {
                directions.add(Direction.fromVector(dx, 0, dz).asString());
                break;
            }
            if (step.kind() != NativeRoutePlanner.Kind.STAIR) break;
            blocks -= step.cells().size();
            if (blocks < 0) break;
            directions.add(Direction.fromVector(dx, 0, dz).asString());
        }
        if (directions.isEmpty()) return Optional.empty();
        BlockPos feet = route.steps().getFirst().from();
        return Optional.of(new Task("native_stair", coords(feet, Map.of("dirs", String.join(",", directions), "slot", String.valueOf(slot))),
                label + ": stairs up " + directions.size()));
    }

    /**
     * The route's bridge from where the player stands, as one run (E-71a): its straight run of bridge steps one after
     * another, as many as the blocks in one hotbar slot cover, up to {@link NativeBridgeAction#MAX_RUN}. A turn ends the
     * run; the next plan starts the next from where it stops. The crouch is the skill's own choice ({@code auto}).
     */
    private Optional<Task> bridges(NativePlayerBody body, NativeRoutePlanner.Route route, String label) {
        var inventory = body.entity().getInventory();
        int slot = wayBlockSlot(inventory);
        if (slot < 0) return Optional.empty();
        if (slot >= 9) return Optional.of(swapToHotbar(body, slot, "Ready a block"));
        int blocks = inventory.getStack(slot).getCount();
        var world = body.entity().getServerWorld();
        // A bridge cell full of lava (F-25c4ds) is filled from where the player stands, against the faces round it, and
        // never leaned out over: the run leans out past the edge to click the side of the block it stands on, so its body
        // is over the lava before any block is there. On 8675309 in E-40's iteration 30 (`e40a30-63b97ac`) Echo, on "Climb
        // to the cave toward lava: bridge 1", was twice over such a cell with "feet air, floor lava", its bridge cancelled
        // each time, and died in it. A run stops short of one; at one, its block goes in from the edge.
        BlockPos first = route.steps().getFirst().cells().getFirst();
        if (lavaIn(world, first)) {
            if (!first.equals(lavaFillLogged)) KindredMod.LOGGER.info("F-25c4ds: {} fills the lava at {} from where it stands, not bridging out over it",
                    body.entity().getName().getString(), first.toShortString());
            lavaFillLogged = first.toImmutable();
            return routeEdit(body, route.steps().getFirst(), label);
        }
        Direction along = null;
        int run = 0;
        for (var step : route.steps()) {
            if (step.kind() != NativeRoutePlanner.Kind.BRIDGE || run == NativeBridgeAction.MAX_RUN || run >= blocks) break;
            if (lavaIn(world, step.cells().getFirst())) break;
            BlockPos from = step.from(), to = step.to();
            int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
            if (to.getY() != from.getY() || Math.abs(dx) + Math.abs(dz) != 1 || !step.cells().getFirst().equals(to.down())) break;
            Direction heading = Direction.fromVector(dx, 0, dz);
            if (along != null && heading != along) break;
            along = heading;
            run++;
        }
        if (run == 0) return routeEdit(body, route.steps().getFirst(), label);
        BlockPos feet = route.steps().getFirst().from();
        return Optional.of(new Task("native_bridge", coords(feet, Map.of("dir", along.asString(), "n", String.valueOf(run), "slot", String.valueOf(slot))),
                label + ": bridge " + run));
    }

    /** The last lava cell a bridge was filled at from the edge, so its line is logged once (F-25c4ds). */
    private BlockPos lavaFillLogged;

    /** Lava, still or flowing, in {@code cell} (F-25c4ds). */
    private static boolean lavaIn(ServerWorld world, BlockPos cell) {
        return world.getFluidState(cell).isIn(FluidTags.LAVA);
    }

    /**
     * Where a bridge run that stopped short stopped, and why (E-71a), from its end's report: a cell it was refused, by a
     * claim or the policy, could make no way past or fell from is set aside for the next plan, so the same run is not
     * started again from where it landed; one stopped by a hit is not, as the danger passes. A report it cannot read sets
     * nothing aside.
     */
    void bridgeEnded(Map<String, String> report) {
        bridgeStop = null;
        String at = report.get("stopped_at"), reason = report.get("reason");
        if (at == null || reason == null || !java.util.Set.of("claim", "policy", "no_blocks", "stuck", "fell").contains(reason)) return;
        String[] parts = at.split(",\\s*");
        if (parts.length != 3) return;
        try {
            bridgeStop = new BlockPos(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()), Integer.parseInt(parts[2].trim()));
        } catch (NumberFormatException unreadable) {
            bridgeStop = null;
        }
    }

    /** The cell the last bridge run stopped at, to set aside, or null. */
    private BlockPos bridgeStop;

    /** A tunnel along {@code heading}, as {@link #tunnel(NativePlayerBody, String)} digs along its own. */
    Optional<Task> tunnelAlong(NativePlayerBody body, Direction heading, String label) {
        standing(body);
        return digger.tunnelAlong(dig(body), side(heading), label);
    }

    /**
     * Straight on along {@code heading} only, never stepping down below {@code floor}: an explorer's tunnel, which
     * must not turn and wander back along ground already crossed (staged run 6 walked 13 blocks back that way).
     */
    Optional<Task> tunnelStraight(NativePlayerBody body, Direction heading, int floor, String label) {
        return digger.tunnelStraight(dig(body), side(heading), floor, label);
    }

    Optional<Task> tunnel(NativePlayerBody body, String label) {
        return tunnel(body, label, false);
    }

    /**
     * As {@link #tunnel(NativePlayerBody, String)}; with {@code revealLava}, the cell ahead at its feet with lava directly
     * under it and no other liquid round it is opened, from where it stands, which shows the lava, as a player's next
     * block would. The lava stays where it is: lava never rises, and the cell is never walked onto (F-25c4ac).
     */
    Optional<Task> tunnel(NativePlayerBody body, String label, boolean revealLava) {
        return digger.tunnel(dig(body), label, revealLava);
    }

    /**
     * Sand or gravel coming down into the cell a player would stand in, or onto its head there: falling now, or resting
     * over the open head cell, which it falls into within two ticks of being left with nothing under it. A tunnel that
     * cleared the head-level cell under such a column saw the cell open while what rested over it was still in the air,
     * walked in and was buried. In E-40's iteration 9 (`e40a9-dd9b037`) three players branch mining at Y=-54, through
     * pockets of gravel in the deepslate, suffocated so, digging out of the wall as the next block came down onto them:
     * Kindred on 20261030, Sol on 606 and Sol on 8675309; Echo on 8675309 the same at Y=19 (F-25c4bv).
     */
    private static boolean comingDown(ServerWorld world, BlockPos cell) {
        if (!world.getEntitiesByClass(net.minecraft.entity.FallingBlockEntity.class, new Box(cell).stretch(0, 8, 0), e -> true).isEmpty()) return true;
        BlockPos head = cell.up();
        return passable(world, head) && world.getBlockState(head.up()).getBlock() instanceof net.minecraft.block.FallingBlock
                && net.minecraft.block.FallingBlock.canFallThrough(world.getBlockState(head));
    }

    /** Where, and since when, {@link #settledFirst} has waited: sand hanging with nothing to set it off is not waited on for good. */
    private BlockPos fallAt;
    private long fallSince;
    /** The most it waits for one fall (ticks). */
    static final int FALL_WAIT = 60;

    /**
     * A made way's walk on, or a wait first while sand or gravel comes down into it (F-25c6k18), as a tunnel waits (F-25c4bv).
     * e40c13's 404 Kindred, 5.4 from its portal, dug the cell ahead, stepped in, was buried from above, stepped back and dug
     * it again until its ways were spent. Waited for, what fell is dug from beside it, one block at a time, till none is left.
     */
    Task settledFirst(ServerPlayerEntity player, Task step, String label) {
        BlockPos to = "native_goto".equals(step.skill()) ? position(step.args()) : null;
        if (to == null || !comingDownOnTheWay(player.getServerWorld(), player.getBlockPos(), to)) {
            fallAt = null; // Dug again, or clear: the next fall is waited for afresh.
            return step;
        }
        if (!to.equals(fallAt)) {
            fallAt = to;
            fallSince = lastTick;
            KindredMod.LOGGER.info("{} way into the portal: waits for what falls on the way to {}, at {} (F-25c6k18)", player.getName().getString(),
                    to.toShortString(), player.getBlockPos().toShortString());
        }
        if (lastTick - fallSince > FALL_WAIT) return step;
        return new Task("native_wait", Map.of("seconds", "1", "fallen", "true", "x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()),
                "z", String.valueOf(to.getZ())), label + ": let what falls settle");
    }

    /** A moment's wait while what falls ahead comes to rest, before stepping under it (F-25c4bv). */
    private static Task settle(String label) {
        return new Task("native_wait", Map.of("seconds", "1"), label + ": let what falls settle");
    }

    private static boolean passable(ServerWorld world, BlockPos pos) {
        var state = world.getBlockState(pos);
        return state.getCollisionShape(world, pos).isEmpty() && !state.getFluidState().isIn(FluidTags.LAVA);
    }

    /** Lava directly under {@code pos}, and no other liquid round it or in it: opened, nothing pours in (F-25c4ac). */
    private static boolean onlyLavaBelow(ServerWorld world, BlockPos pos) {
        if (!world.getFluidState(pos.down()).isIn(FluidTags.LAVA) || !world.getFluidState(pos).isEmpty()) return false;
        for (Direction direction : Direction.values()) {
            if (direction != Direction.DOWN && !world.getFluidState(pos.offset(direction)).isEmpty()) return false;
        }
        return true;
    }

    /**
     * Lava on any side, or water above or beside, which would pour into the opening; or a liquid held up by sand or
     * gravel resting on it, which comes down after the column once the block under it is dug (F-25c4bg).
     */
    private static boolean liquidNear(ServerWorld world, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            var fluid = world.getFluidState(pos.offset(direction));
            if (fluid.isIn(FluidTags.LAVA) || direction != Direction.DOWN && fluid.isIn(FluidTags.WATER)) return true;
        }
        return world.getFluidState(pos).isIn(FluidTags.LAVA) || liquidOverColumn(world, pos);
    }

    /**
     * Sand or gravel resting on the block, up to 16 high, with a liquid over the column or beside any of it: a lake's bed.
     * In E-40's iteration 4 (`e40a4-c237a6e`) climbs dug out the block under such a column, the sand came down and the
     * lake after it: Sol on 101 and 404, Kindred on 202, 404 and 606, 59 stuck spells in the water (F-25c4bg).
     */
    private static boolean liquidOverColumn(ServerWorld world, BlockPos pos) {
        BlockPos above = pos.up();
        for (int i = 0; i < 16 && world.getBlockState(above).getBlock() instanceof net.minecraft.block.FallingBlock; i++, above = above.up()) {
            for (Direction direction : Direction.values()) {
                if (direction != Direction.DOWN && !world.getFluidState(above.offset(direction)).isEmpty()) return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ crafting and smelting

    /** When the End trip last said it put its carried table down (F-25c6q3): at most once a second. */
    private long carriedTableSaid = Long.MIN_VALUE / 2;

    /**
     * The End trip's CRAFT (F-25c6q3): the craft as {@link #craft} has it, or, with no task for it, no table of its own in
     * range and none within reach, and a table carried, that table put down, as the portal's PLACE_TABLE does.
     */
    Optional<Task> craftOrPlaceTable(NativePlayerBody body, String item) {
        Optional<Task> task = craft(body, item);
        var player = body.entity();
        boolean inReach = task.isPresent() || nearestWorkstation(player, Blocks.CRAFTING_TABLE, 16).isPresent()
                || body.findNearbyBlock(Blocks.CRAFTING_TABLE, 4.5).isPresent();
        int carried = player.getInventory().count(Items.CRAFTING_TABLE);
        if (!dev.kindred.core.survival.CarriedTable.placeIt(task.isPresent(), inReach, carried)) return task;
        Optional<Task> place = placeItem(body, Items.CRAFTING_TABLE, "Place a crafting table");
        long now = player.getServerWorld().getTime();
        if (place.isPresent() && now - carriedTableSaid >= 20) {
            carriedTableSaid = now;
            KindredMod.LOGGER.info("{} F-25c6q3: its table carried, none placed: placing it for {} at {}", player.getName().getString(),
                    item, player.getBlockPos().toShortString());
        }
        return place;
    }

    Optional<Task> craft(NativePlayerBody body, String item) {
        String recipe = item.equals("planks") ? planksRecipe(body) : item.equals("boat") ? boatRecipe(body) : item;
        if (recipe == null) return Optional.empty();
        if (body.planCraft2x2(recipe).isPresent()) return Optional.of(new Task("native_craft", Map.of("recipe", recipe), "Craft " + recipe.replace('_', ' ')));
        var player = body.entity();
        var table = nearestWorkstation(player, Blocks.CRAFTING_TABLE, 16);
        if (table.isEmpty()) {
            var anyTable = body.findNearbyBlock(Blocks.CRAFTING_TABLE, 4.5);
            if (anyTable.isPresent() && body.planCraft(recipe, anyTable.get()).isPresent()) {
                return Optional.of(new Task("native_craft", Map.of("recipe", recipe), "Craft " + recipe.replace('_', ' ')));
            }
            return Optional.empty();
        }
        if (eyeDistance(player, table.get()) <= 4.4) {
            var check = body.checkCraft(recipe, table.get());
            if (check.plan().isPresent()) {
                return Optional.of(new Task("native_craft", Map.of("recipe", recipe), "Craft " + recipe.replace('_', ' ')));
            }
            // At the table and not the makings: a walk to it would end at once, again and again (F-25c4av: 927 walks in a
            // run's last 19 game minutes, seed 20261030; the hand-over's sticks with no planks, E-40a). Nothing to do for it.
            // Said for what it is (F-25c4dn): the makings, the room for the result, or the grid or a screen in the way.
            long now = player.getServerWorld().getTime();
            Long said = unmakeable.get(recipe);
            if (said == null || now - said >= 1_200) {
                unmakeable.put(recipe, now);
                KindredMod.LOGGER.info("{} cannot make {} at the table in reach: {}", player.getName().getString(), recipe, check.why());
            }
            return Optional.empty();
        }
        // Not the makings for it: no walk to the table (F-25c6q6). It walked there with none, the plan flipped back to its
        // gather on arrival, and it went up and down its stair for the rest of the run (F-25c6q5's fixture, 0 of 20).
        if (!dev.kindred.core.survival.TableWalk.walk(body.makings(recipe) != dev.kindred.core.guide.Makings.Choice.NONE)) {
            long now = player.getServerWorld().getTime();
            if (now - noMakingsSaid >= 20) {
                noMakingsSaid = now;
                KindredMod.LOGGER.info("{} F-25c6q6: not walking to its table for {}: not the makings", player.getName().getString(), recipe);
            }
            return Optional.empty();
        }
        return Optional.of(go(table.get(), 2.5, false, "Walk to the crafting table"));
    }

    /** When it last said it skipped a walk to its table without the makings (F-25c6q6): at most once a second. */
    private long noMakingsSaid = Long.MIN_VALUE / 2;

    /** When it last said it could not make each recipe at a table in reach, for its log line once a minute. */
    private final Map<String, Long> unmakeable = new HashMap<>();

    /** A boat of the wood it carries five planks of (bamboo makes a raft; Nether wood makes none). */
    private static String boatRecipe(NativePlayerBody body) {
        var inventory = body.entity().getInventory();
        Map<Item, Integer> planks = new HashMap<>();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isIn(ItemTags.PLANKS)) planks.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        for (var entry : planks.entrySet()) {
            if (entry.getValue() < 5) continue;
            String wood = Registries.ITEM.getId(entry.getKey()).getPath().replace("_planks", "");
            String boat = wood.equals("bamboo") ? "bamboo_raft" : wood + "_boat";
            if (Registries.ITEM.containsId(net.minecraft.util.Identifier.ofVanilla(boat))) return boat;
        }
        return null;
    }

    private static String planksRecipe(NativePlayerBody body) {
        var inventory = body.entity().getInventory();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (!stack.isIn(ItemTags.LOGS)) continue;
            String path = Registries.ITEM.getId(stack.getItem()).getPath().replace("stripped_", "");
            for (String suffix : List.of("_log", "_wood", "_stem", "_hyphae")) {
                if (path.endsWith(suffix)) {
                    String recipe = path.substring(0, path.length() - suffix.length()) + "_planks";
                    if (body.planCraft2x2(recipe).isPresent()) return recipe;
                }
            }
        }
        return null;
    }

    /** Puts an owned block item on solid ground beside the player, moving it to the hotbar first if needed. */
    private Optional<Task> placeItem(NativePlayerBody body, Item item, String label) {
        return placeItem(body, item, label, spot -> false);
    }

    private Optional<Task> placeItem(NativePlayerBody body, Item item, String label, Predicate<BlockPos> keepOff) {
        var player = body.entity();
        var inventory = player.getInventory();
        int slot = -1;
        for (int s = 0; s < 36; s++) if (inventory.getStack(s).isOf(item)) { slot = s; break; }
        if (slot < 0) return Optional.empty();
        // A wooden workstation goes nowhere near a generator's lava: first walk out of its reach.
        if (generator != null && (nearGeneratorLava(player.getBlockPos()) || player.getBlockPos().equals(generator.stand()))) {
            Vec3d away = Vec3d.ofCenter(player.getBlockPos()).subtract(Vec3d.ofCenter(generator.flow())).multiply(1, 0, 1);
            if (away.lengthSquared() < 1.0E-4) away = Vec3d.of(generator.side().getVector());
            away = away.normalize().multiply(5);
            BlockPos target = BlockPos.ofFloored(Vec3d.ofCenter(generator.flow()).add(away)).withY(generator.flow().getY() + 1);
            return Optional.of(go(target, 1.5, true, "Step away from the generator's lava"));
        }
        if (slot >= 9) return Optional.of(swapToHotbar(body, slot, "Ready " + Registries.ITEM.getId(item).getPath().replace('_', ' ')));
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        boolean ground = groundBelow(player);
        for (Direction direction : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            // Beside the player, two off, or on a step above (the step behind in a one-wide staircase, where there is
            // no floor beside it and nothing to carve room with once the pickaxe is gone, as in live run 56).
            for (BlockPos spot : List.of(feet.offset(direction), feet.offset(direction, 2), feet.up().offset(direction))) {
                if (!world.getBlockState(spot).isReplaceable() || !world.getFluidState(spot).isEmpty()) continue;
                var floor = world.getBlockState(spot.down()).getCollisionShape(world, spot.down());
                // Not on a wall or a fence: it stands taller than a block, into the spot (the sky island's edge wall).
                if (floor.isEmpty() || floor.getMax(Direction.Axis.Y) > 1.0) continue;
                if (eyeDistance(player, spot) > 4.4 || blocked(spot) || keepOff.test(spot) || nearGeneratorLava(spot) || !mayWork(player, spot)) continue;
                // Over the void, not at the island's edge: picked up again, the block's drop could slide off it.
                if (!ground && besideTheVoid(world, spot)) continue;
                // Not where the player (standing off the middle of its block) or anything living overlaps it: vanilla
                // refuses that placement, and the island outcrop fixture waited on one such spot for good.
                if (!world.getEntitiesByClass(net.minecraft.entity.LivingEntity.class, new Box(spot).contract(0.01), net.minecraft.entity.LivingEntity::isAlive).isEmpty()) continue;
                return Optional.of(new Task("native_place", coords(spot, Map.of("side", "up", "slot", String.valueOf(slot))), label));
            }
        }
        // Make room: carve a pocket into a side wall at foot level, keeping the way along a tunnel or staircase open.
        List<Direction> sides = List.of(digDirection().rotateYClockwise(), digDirection().rotateYCounterclockwise(), digDirection().getOpposite(), digDirection());
        for (Direction direction : sides) {
            BlockPos wall = feet.offset(direction);
            if (passable(world, wall) || liquidNear(world, wall) || blocked(wall) || keepOff.test(wall) || !mayWork(player, wall)) continue;
            if (world.getBlockState(wall.down()).getCollisionShape(world, wall.down()).isEmpty()) continue;
            if (breakableNow(body, wall)) return Optional.of(clearAt(wall, "Clear space for a workstation"));
        }
        // Nowhere here (on top of a half-mined outcrop, say): step over to the nearest open floor that will take it, and
        // stand right beside it, where it is one of the spots tried above. A walk to within a couple of blocks of it
        // could end where it already stood, with the spot off to one side and still out of the ones tried (the island
        // outcrop fixture failed about one run in ten that way).
        for (BlockPos cell : BlockPos.iterateOutwards(feet, 5, 2, 5)) {
            if (cell.getSquaredDistance(feet) < 4 || !world.getBlockState(cell).isReplaceable() || !world.getFluidState(cell).isEmpty() || blocked(cell)) continue;
            var floor = world.getBlockState(cell.down()).getCollisionShape(world, cell.down());
            if (floor.isEmpty() || floor.getMax(Direction.Axis.Y) > 1.0 || nearGeneratorLava(cell) || !ground && besideTheVoid(world, cell)
                    || keepOff.test(cell) || !mayWork(player, cell)) continue;
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos stand = cell.offset(side);
                if (stand.equals(feet) || !standable(world, stand) || blocked(stand) || unreachable(stand) || !ground && besideTheVoid(world, stand)) continue;
                return Optional.of(go(stand.toImmutable(), 0.5, false, "Walk to room for a workstation"));
            }
        }
        return Optional.empty();
    }

    /** Beside a column with nothing in it for four blocks down from {@code spot}'s level: an island's edge over the void. */
    private static boolean besideTheVoid(ServerWorld world, BlockPos spot) {
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos side = spot.offset(direction);
            boolean caught = false;
            for (int down = 0; down <= 4 && !caught; down++) caught = !passable(world, side.down(down));
            if (!caught) return true;
        }
        return false;
    }

    /**
     * The swap that readies backpack {@code slot} on the hotbar. Its target is chosen as {@link #handSlot} chooses: an empty
     * slot, else one holding nothing kept to hand, else a block while another stays. With every slot holding something kept
     * to hand, slot 8, but not over a torch or a block, which another step has just readied (F-25c4dk): taking slot 8
     * whatever it held, a block readied for the night's seal and a torch readied to light the way swapped each other out of
     * it, neither placed (in step 8's consoles 303 off Sol 4,560 times, 505 on Echo 1,412).
     */
    Task swapToHotbar(NativePlayerBody body, int slot, String label) {
        var inventory = body.entity().getInventory();
        int target = handSlot(inventory);
        if (target < 0) {
            target = 8;
            if (readied(inventory.getStack(8))) {
                for (int s = 7; s >= 0; s--) {
                    if (!readied(inventory.getStack(s)) && !onlyWeaponAt(inventory, s)) { target = s; break; }
                }
            }
        }
        // Not the only sword or axe on the hotbar: swapped out for a block, it was only taken back to hand (F-25c4cv).
        if (onlyWeaponAt(inventory, target)) target = 7;
        return new Task("native_swap", Map.of("source", String.valueOf(slot), "target", String.valueOf(target)), label);
    }

    /** A torch or a block: what a step readies on the hotbar to place next (F-25c4dk). */
    private static boolean readied(ItemStack stack) {
        return stack.isOf(Items.TORCH) || stack.isOf(Items.SOUL_TORCH) || stack.getItem() instanceof net.minecraft.item.BlockItem;
    }

    static final String WEAPON_TO_HAND = "Take its weapon to hand";

    /** Its best sword or axe swapped onto the hotbar when none is there; empty when one is, or it has none (F-25c4cv). */
    private Optional<Task> weaponToHand(NativePlayerBody body) {
        var player = body.entity();
        if (armed(player)) return Optional.empty();
        var best = Weapons.choose(player, player.getMaxHealth(), false);
        if (best.isEmpty() || best.get().slot() < 9) return Optional.empty();
        int target = handSlot(player.getInventory());
        if (target < 0) return Optional.empty();
        return Optional.of(new Task("native_swap", Map.of("source", String.valueOf(best.get().slot()), "target", String.valueOf(target)),
                WEAPON_TO_HAND));
    }

    /**
     * The hotbar slot a weapon taken to hand goes to: an empty one; else one holding nothing kept to hand (no tool,
     * bucket, food, torch, shield or block); else a block while another block stays on the hotbar, so that nothing has to
     * be readied again; -1 when every slot holds something kept to hand.
     */
    static int handSlot(net.minecraft.entity.player.PlayerInventory inventory) {
        for (int s = 0; s < 9; s++) if (inventory.getStack(s).isEmpty()) return s;
        for (int s = 0; s < 9; s++) {
            var stack = inventory.getStack(s);
            if (!keptToHand(stack) && !(stack.getItem() instanceof net.minecraft.item.BlockItem)) return s;
        }
        int blocks = 0;
        for (int s = 0; s < 9; s++) if (inventory.getStack(s).getItem() instanceof net.minecraft.item.BlockItem && !keptToHand(inventory.getStack(s))) blocks++;
        if (blocks < 2) return -1;
        for (int s = 8; s >= 0; s--) {
            var stack = inventory.getStack(s);
            if (stack.getItem() instanceof net.minecraft.item.BlockItem && !keptToHand(stack)) return s;
        }
        return -1;
    }

    /** What the goal keeps on the hotbar for its own use: tools and weapons, buckets, food, torches, a shield, flint and steel. */
    private static boolean keptToHand(ItemStack stack) {
        var item = stack.getItem();
        return item instanceof net.minecraft.item.MiningToolItem || stack.isIn(ItemTags.SWORDS) || item instanceof net.minecraft.item.BucketItem
                || item instanceof net.minecraft.item.ShieldItem || item instanceof net.minecraft.item.FlintAndSteelItem
                || item instanceof net.minecraft.item.ShearsItem || stack.contains(DataComponentTypes.FOOD)
                || stack.isOf(Items.TORCH) || stack.isOf(Items.SOUL_TORCH);
    }

    /** Whether hotbar {@code slot} holds a sword or axe and no other hotbar slot does. */
    private static boolean onlyWeaponAt(net.minecraft.entity.player.PlayerInventory inventory, int slot) {
        if (!meleeWeapon(inventory.getStack(slot))) return false;
        for (int s = 0; s < 9; s++) if (s != slot && meleeWeapon(inventory.getStack(s))) return false;
        return true;
    }

    private static boolean meleeWeapon(ItemStack stack) {
        return stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES);
    }

    private Optional<Task> smelt(NativePlayerBody body) {
        var player = body.entity();
        var furnace = nearestWorkstation(player, Blocks.FURNACE, 16);
        if (furnace.isEmpty()) return placeItem(body, Items.FURNACE, "Place a furnace");
        var inventory = player.getInventory();
        int input = -1, fuel = -1, fuelScore = -1;
        for (int s = 0; s < 36; s++) {
            ItemStack stack = inventory.getStack(s);
            if (stack.isOf(Items.RAW_IRON) && input < 0) input = s;
            if (NativePlayerBody.isSafeAutonomousFuel(stack) && !stack.isOf(Items.RAW_IRON)) {
                int score = NativePlayerBody.fuelPriorityScore(stack);
                if (score > fuelScore) { fuelScore = score; fuel = s; }
            }
        }
        var args = new LinkedHashMap<String, String>();
        args.put("action", "load");
        if (input < 0) {
            // The raw iron is already in the furnace and it ran out of fuel: add fuel only.
            boolean waiting = player.getServerWorld().getBlockEntity(furnace.get()) instanceof AbstractFurnaceBlockEntity block
                    && block.getStack(0).isOf(Items.RAW_IRON) && block.getStack(1).isEmpty();
            if (!waiting || fuel < 0) return Optional.empty();
            args.put("fuel_slot", String.valueOf(fuel));
            return atWorkstation(player, furnace.get(), new Task("native_smelt", coords(furnace.get(), args), "Add fuel to the furnace"));
        }
        args.put("input_slot", String.valueOf(input));
        if (fuel >= 0) args.put("fuel_slot", String.valueOf(fuel));
        // The fuel named, so a run's log shows what it burns (F-25c4f: sticks last).
        String burns = fuel < 0 ? "" : " (" + Registries.ITEM.getId(inventory.getStack(fuel).getItem()).getPath().replace('_', ' ') + ")";
        return atWorkstation(player, furnace.get(), new Task("native_smelt", coords(furnace.get(), args), "Load raw iron and fuel" + burns));
    }

    /**
     * {@code count} of {@code input} into its furnace with fuel, as the iron goes in (E-16c, ancient debris for scrap): a
     * furnace of its own close by, else one it holds put down; what the furnace made taken out first. Empty when it has
     * none of the input or no fuel, or the furnace is busy with something else.
     */
    Optional<Task> smeltItem(NativePlayerBody body, net.minecraft.item.Item input, int count, String label) {
        var player = body.entity();
        var furnace = nearestWorkstation(player, Blocks.FURNACE, 16);
        if (furnace.isEmpty()) return placeItem(body, Items.FURNACE, "Place a furnace");
        if (player.getServerWorld().getBlockEntity(furnace.get()) instanceof AbstractFurnaceBlockEntity block) {
            if (!block.getStack(2).isEmpty()) {
                return atWorkstation(player, furnace.get(), new Task("native_smelt", coords(furnace.get(), Map.of("action", "extract")), "Take what the furnace made"));
            }
            if (!block.getStack(0).isEmpty()) return Optional.empty();
        }
        var inventory = player.getInventory();
        int in = -1, fuel = -1, fuelScore = -1;
        for (int s = 0; s < 36; s++) {
            ItemStack stack = inventory.getStack(s);
            if (stack.isOf(input) && in < 0) in = s;
            if (NativePlayerBody.isSafeAutonomousFuel(stack) && !stack.isOf(input)) {
                int score = NativePlayerBody.fuelPriorityScore(stack);
                if (score > fuelScore) { fuelScore = score; fuel = s; }
            }
        }
        if (in < 0 || fuel < 0) return Optional.empty();
        var args = new LinkedHashMap<String, String>();
        args.put("action", "load");
        args.put("input_slot", String.valueOf(in));
        args.put("fuel_slot", String.valueOf(fuel));
        args.put("count", String.valueOf(count));
        return atWorkstation(player, furnace.get(), new Task("native_smelt", coords(furnace.get(), args), label));
    }

    /** The {@code made} its furnace close by has made, taken out; empty when it has made none. */
    Optional<Task> takeSmelted(NativePlayerBody body, net.minecraft.item.Item made) {
        var player = body.entity();
        var furnace = nearestWorkstation(player, Blocks.FURNACE, 16);
        if (furnace.isEmpty() || !(player.getServerWorld().getBlockEntity(furnace.get()) instanceof AbstractFurnaceBlockEntity block)
                || !block.getStack(2).isOf(made)) return Optional.empty();
        return atWorkstation(player, furnace.get(), new Task("native_smelt", coords(furnace.get(), Map.of("action", "extract")), "Take what the furnace made"));
    }

    /** Whether its furnace close by is still smelting {@code input}. */
    boolean smelting(NativePlayerBody body, net.minecraft.item.Item input) {
        var player = body.entity();
        var furnace = nearestWorkstation(player, Blocks.FURNACE, 16);
        return furnace.isPresent() && player.getServerWorld().getBlockEntity(furnace.get()) instanceof AbstractFurnaceBlockEntity block
                && block.getStack(0).isOf(input);
    }

    /** One log into the furnace with one plank to burn it: charcoal for the iron where there is no coal (F-25c5c). */
    private Optional<Task> charcoal(NativePlayerBody body) {
        var player = body.entity();
        var furnace = nearestWorkstation(player, Blocks.FURNACE, 16);
        if (furnace.isEmpty()) return placeItem(body, Items.FURNACE, "Place a furnace");
        if (player.getServerWorld().getBlockEntity(furnace.get()) instanceof AbstractFurnaceBlockEntity block && !block.getStack(0).isEmpty()) {
            return Optional.empty(); // Something is smelting already.
        }
        var inventory = player.getInventory();
        int input = -1, fuel = -1;
        for (int s = 0; s < 36; s++) {
            ItemStack stack = inventory.getStack(s);
            if (input < 0 && stack.isIn(ItemTags.LOGS_THAT_BURN)) input = s;
            if (fuel < 0 && stack.isIn(ItemTags.PLANKS)) fuel = s;
        }
        if (input < 0 || fuel < 0) return Optional.empty();
        var args = new LinkedHashMap<String, String>();
        args.put("action", "load");
        args.put("input_slot", String.valueOf(input));
        args.put("fuel_slot", String.valueOf(fuel));
        args.put("count", "1");
        return atWorkstation(player, furnace.get(), new Task("native_smelt", coords(furnace.get(), args), "Make charcoal: a log and a plank into the furnace"));
    }

    // ------------------------------------------------------------------ water, obsidian, flint

    private Optional<Task> fillWater(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // At night below ground, only water down there too: water under the sky waits for daylight (see daylightBelow).
        boolean below = underground(player) && night(world);
        // Water in reach is filled from where it stands, whatever became of a walk to it: a walk refused before its tunnel's
        // floor was dug had set a cave's pool aside, and its tunnel went on past the pool beside it (F-35o).
        var inReach = knowledge.nearest(world, WorldKnowledge.Kind.WATER, feet, p -> !blocked(p) && !generatorCell(p) && mayWork(player, p)
                && eyeDistance(player, p) <= 4.0 && !(below && world.isSkyVisible(p.up())));
        if (inReach.isPresent()) {
            return Optional.of(new Task("native_bucket", coords(inReach.get(), Map.of("mode", "fill")), "Fill a bucket at " + inReach.get().toShortString()));
        }
        var source = knowledge.nearest(world, WorldKnowledge.Kind.WATER, feet, p -> !blocked(p) && !unreachable(p) && !generatorCell(p) && mayWork(player, p)
                && p.getSquaredDistance(feet) < 64 * 64 && !(below && world.isSkyVisible(p.up())));
        if (source.isEmpty()) return Optional.empty();
        BlockPos water = source.get();
        if (eyeDistance(player, water) <= 4.0) {
            return Optional.of(new Task("native_bucket", coords(water, Map.of("mode", "fill")), "Fill a bucket at " + water.toShortString()));
        }
        // Water well overhead from underground is reached by digging up toward it, not by a walk that has no route.
        if (underground(player) && water.getY() > feet.getY() + 4) {
            Optional<Task> up = climb(body, "Climb toward water at " + water.toShortString());
            if (up.isPresent()) return up;
        }
        return Optional.of(go(water, 2.5, false, "Walk to water at " + water.toShortString()));
    }

    /**
     * The water it wants one block over its head (F-35g): that block of its own ceiling opened, its bucket filled from the
     * source behind it, a block of its own put back at once, and its tunnel let drain, as a player under the sea gets its
     * water without swimming up for it. In E-40's iteration 18 (`e40a18`) on 606 Kindred, at feet Y=56 in its tunnel under
     * one block of the seabed's dirt and four of the sea, had every step up refused for the water over it, and went "out
     * from under the water" and "to the wall" between two cells some thirty times each a stuck spell, through 12 of them.
     * <ul>
     * <li>Only for water it knows is there: water it saw, a sighting of its own sweep's sight lines ({@link WorldKnowledge}),
     * in the column over its ceiling, as a player knows the sea it saw from the shore or swam over is over its head. What
     * lies under that water is never read before the block is opened; opened, the cell behind it is in plain sight, and
     * only a still source there is filled from, as a bucket takes nothing else.</li>
     * <li>Only with a block to put back, an empty bucket and room for the full one, its breath full and no hostile mob it
     * sees within {@value #COVER_MOB_NEAR} blocks; never under sand or gravel, which would come down with the water.</li>
     * <li>The climb's rule never to open a way into water stays for everything else.</li>
     * </ul>
     */
    private Optional<Task> waterOverhead(NativePlayerBody body) {
        return openOverheadIf(body, false);
    }

    /**
     * As {@link #waterOverhead}, or (F-25c4dz, {@code fromClimb}) for the climb for water's own first step, its head room,
     * which the climb refused for water over it: there no sighting is asked, the water being the climb's own refusal of
     * that cell, not something looked for. Every other condition as F-35g's.
     */
    private Optional<Task> openOverheadIf(NativePlayerBody body, boolean fromClimb) {
        if (overhead != null || reconcile != null) return Optional.empty();
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (!underground(player) || !player.isOnGround() || player.isTouchingWater() || player.getAir() < player.getMaxAir()) return Optional.empty();
        if (!passable(world, feet) || !passable(world, feet.up())) return Optional.empty();
        BlockPos ceiling = feet.up(2);
        BlockState roof = world.getBlockState(ceiling);
        if (passable(world, ceiling) || !roof.getFluidState().isEmpty() || roof.getBlock() instanceof net.minecraft.block.FallingBlock
                || blocked(ceiling) || !mayWork(player, ceiling) || !breakableNow(body, ceiling)) return Optional.empty();
        // Water it can fill from where it stands is filled from there, as ever.
        if (knowledge.nearest(world, WorldKnowledge.Kind.WATER, feet, p -> eyeDistance(player, p) <= 4.0).isPresent()) return Optional.empty();
        boolean seen = knowledge.nearest(world, WorldKnowledge.Kind.WATER, ceiling, p -> p.getX() == ceiling.getX() && p.getZ() == ceiling.getZ()
                && p.getY() > ceiling.getY() && p.getY() - ceiling.getY() <= OVERHEAD_DEPTH).isPresent();
        if (!seen && !fromClimb) return Optional.empty();
        var inventory = player.getInventory();
        int bucket = slotOf(body, Items.BUCKET);
        if (bucket < 0 || inventory.getStack(bucket).getCount() > 1 && inventory.getEmptySlot() < 0) return Optional.empty();
        int block = wayBlockSlot(inventory);
        if (block < 0) return Optional.empty();
        if (!Threats.in(world, player.getBoundingBox().expand(COVER_MOB_NEAR),
                mob -> mob.isAlive() && player.canSee(mob), player, "water overhead").isEmpty()) return Optional.empty();
        if (block >= 9) return Optional.of(swapToHotbar(body, block, "Ready a block"));
        overhead = Overhead.OPEN;
        overheadOpening = ceiling.toImmutable();
        overheadSource = ceiling.up().toImmutable();
        overheadTick = lastTick;
        overheadBuckets = ItemMoves.count(inventory, Items.WATER_BUCKET);
        overheadOpenFailed = false;
        overheadLeft = null;
        overheadFault = null;
        overheadFromClimb = fromClimb;
        event("opens its ceiling at " + ceiling.toShortString() + (fromClimb ? " for the water over it on its climb for water" : " for the water it saw over it"), false);
        return Optional.of(openOverhead(ceiling));
    }

    /**
     * The next step with its ceiling opened for the water over it (F-35g), or none: the bucket filled from the source behind
     * the opening, the opening closed with a block of its own, then a wait while what came in drains from the cells it
     * stood in. A fill or a reseal that did not go is an outcome it cannot settle for itself: it is held for
     * reconciliation, never tried again. Closed again with its bucket still empty, its own choice, it lets that place be:
     * when what it opened onto, in plain sight once open, is no source its bucket takes, or when its breath goes under the
     * water let in before it has filled the bucket.
     */
    private Optional<Task> overhead(NativePlayerBody body) {
        if (overhead == null || reconcile != null) return Optional.empty();
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos opening = overheadOpening;
        if (overhead == Overhead.OPEN) {
            if (passable(world, opening)) {
                overhead = Overhead.FILL;
                overheadTick = lastTick;
            } else if (overheadOpenFailed || lastTick - overheadTick > 600) {
                // Not opened: nothing let in, nothing to put back; that block let be a while.
                cellsAside.until(opening.asLong(), lastTick + 2400);
                overhead = null;
                return Optional.empty();
            } else {
                return Optional.of(openOverhead(opening));
            }
        }
        if (overhead == Overhead.FILL) {
            if (overheadFault != null || ItemMoves.count(player.getInventory(), Items.WATER_BUCKET) > overheadBuckets) {
                overhead = Overhead.SEAL;
            } else if (player.getAir() < player.getMaxAir() * 5 / 6) {
                // Its breath going under the water let in: closed again first, the bucket left for another time.
                overheadLeft = "its breath going";
                overhead = Overhead.SEAL;
            } else if (lastTick - overheadTick <= 30 && !world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                    player.getBoundingBox().expand(1.0, 1.5, 1.0), net.minecraft.entity.Entity::isAlive).isEmpty()) {
                // The block's drop come down to it taken up before the bucket and the reseal: taken up during either, the
                // inventory changed under it and the reseal was refused (the fixture, 1 run of 3 at first).
                return Optional.of(new Task("native_wait", Map.of("seconds", "1"), OVERHEAD + ": let its drop come to it"));
            } else if (world.getBlockState(overheadSource).isOf(Blocks.WATER) && world.getFluidState(overheadSource).isStill()
                    && NativeBucketAction.fillAim(player, overheadSource).isPresent()) {
                return Optional.of(new Task("native_bucket", coords(overheadSource, Map.of("mode", "fill")),
                        OVERHEAD + ": fill a bucket at " + overheadSource.toShortString()));
            } else if (lastTick - overheadTick <= 40) {
                return Optional.of(new Task("native_wait", Map.of("seconds", "1"), OVERHEAD + ": look into the opening"));
            } else {
                overheadLeft = "no water its bucket takes behind it";
                overhead = Overhead.SEAL;
            }
        }
        if (overhead == Overhead.SEAL) {
            if (passable(world, opening)) {
                if (overheadFault != null && overheadFault.startsWith("reseal")) return holdFor(overheadFault);
                Optional<Task> seal = placeBlock(body, opening, OVERHEAD + ": reseal " + opening.toShortString());
                return seal.isPresent() ? seal : holdFor("reseal of " + opening.toShortString() + " not possible from where it stands");
            }
            if (overheadFromClimb && (waterOverSealSaid == Long.MIN_VALUE || lastTick - waterOverSealSaid >= 20)) {
                waterOverSealSaid = lastTick;
                KindredMod.LOGGER.info("F-25c4dz: sealed its own opening at {} ({}: {})", opening.toShortString(), player.getName().getString(),
                        overheadLeft == null ? "its bucket filled" : "its bucket empty, " + overheadLeft);
            }
            overhead = Overhead.DRAIN;
            overheadTick = lastTick;
        }
        if (overheadFault != null) return holdFor(overheadFault);
        // Closed, and its breath going in what came in: the way up for air and the rest of the plan first, the drain watched
        // still. Kept to its own steps under the water instead, it drowns: on the fixture, its fill given out again each
        // time it was stopped for deep water, it drowned 3 of 3.
        if (PlayerRuntime.inDeepWater(player) && player.getAir() < player.getMaxAir() * 2 / 3) return Optional.empty();
        // Its own cells: under the opening, and where it has stood about it.
        var own = new java.util.ArrayList<BlockPos>(List.of(opening.down(), opening.down(2)));
        for (BlockPos cell : trail) {
            if (Math.abs(cell.getX() - opening.getX()) <= 3 && Math.abs(cell.getZ() - opening.getZ()) <= 3
                    && cell.getY() >= opening.getY() - 2 && cell.getY() < opening.getY()) {
                own.add(cell);
                own.add(cell.up());
            }
        }
        BlockPos wet = own.stream().filter(cell -> cell.getY() < opening.getY() && world.getFluidState(cell).isIn(FluidTags.WATER)).findFirst().orElse(null);
        if (wet != null) {
            if (lastTick - overheadTick > OVERHEAD_DRAIN) {
                return holdFor("water still in its tunnel at " + wet.toShortString() + " " + OVERHEAD_DRAIN + " ticks after it resealed");
            }
            return Optional.of(new Task("native_wait", Map.of("seconds", "1"), OVERHEAD + ": let the tunnel drain"));
        }
        if (overheadLeft != null) {
            event("opened its ceiling at " + opening.toShortString() + " and closed it again, its bucket empty: " + overheadLeft, false);
            cellsAside.until(opening.asLong(), lastTick + 24_000);
        } else {
            event("filled a bucket from the water over its head at " + overheadSource.toShortString() + "; resealed, its tunnel dry", false);
        }
        overhead = null;
        return Optional.empty();
    }

    /** The block over its head opened, its drop left to come down to it (F-35g). */
    private static Task openOverhead(BlockPos ceiling) {
        return clearAt(ceiling, OVERHEAD + ": open " + ceiling.toShortString());
    }

    /** A step of filling its bucket from the water over its head (F-35g). */
    static boolean overheadStep(Task task) {
        return task != null && task.label().startsWith(OVERHEAD + ": ");
    }

    /** Its fill or its reseal over the water, gone or not (F-35g): one that did not is the fault to reconcile. */
    private void overheadFinished(Task task, boolean completed, String why) {
        if (overhead == null || completed) return;
        String reason = why == null || why.isBlank() ? "no reason given" : why;
        String label = task.label();
        if (label.startsWith(OVERHEAD + ": open ")) overheadOpenFailed = true;
        else if (label.startsWith(OVERHEAD + ": fill ") && overheadFault == null) overheadFault = "fill from " + overheadSource.toShortString() + " did not go: " + reason;
        else if (label.startsWith(OVERHEAD + ": reseal ")) overheadFault = "reseal of " + overheadOpening.toShortString() + " did not go: " + reason;
    }

    /** Held for reconciliation over its opening under the water: said once, and nothing more done (F-35g). */
    private Optional<Task> holdFor(String why) {
        reconcile = "its ceiling opened under the water at " + overheadOpening.toShortString() + ": " + why;
        overhead = null;
        event("held for reconciliation: " + reconcile);
        progress = stageLabel(stage) + ": held for reconciliation - " + reconcile;
        return Optional.empty();
    }

    /** What the goal cannot settle for itself and asks to be reconciled (F-35g); none in the ordinary way of things. */
    Optional<String> reconciliation() { return Optional.ofNullable(reconcile); }

    /**
     * Night on the surface belongs to skeletons, so a player below ground with the water it wants up there waits for
     * daylight where it is, its way in closed first, as for logs. Climbing out for it, it was dug in again at the top
     * for the night, and climbed out again: Sol went up and down a step a second for most of a night (live runs on
     * 10a60d5).
     */
    private Optional<Task> daylightBelow(NativePlayerBody body) {
        Optional<Task> seal = body.entity().isOnGround() && !closingIn(body.entity()) ? seal(body) : Optional.empty();
        if (seal.isPresent()) return seal;
        return closeIn(body).or(() -> Optional.of(new Task("native_wait", Map.of("seconds", "4"), "Wait for daylight")));
    }

    /** The steps farther in a night's shelter is dug, at most, to close it (F-25c6k13). */
    private static final int CLOSE_IN_STEPS = 5;
    /** Tonight's steps farther in, the cell the last was dug from and its way; its health when it last looked, and a hit since. */
    private int closeInSteps, closeInMiddles;
    private BlockPos closeInFrom;
    private FartherIn closeInWay;
    private final java.util.Set<BlockPos> closeInStood = new java.util.HashSet<>();
    private float closeInHealth = -1;
    private boolean closeInHit;
    private String closeInSaid;
    /** The tick a step farther in was last given, or none under way (F-25c6k13); and whether it has said it puts its rest off. */
    private long closeInGivenAt = dev.kindred.core.survival.DigOrRest.NO_STEP;
    private boolean closeInRestSaid;
    /** Its health a tick ago while it closes itself in, for the line of each blow; none while it does not. */
    private float closeInBlowHealth = -1;

    /** Each tick, from the runtime: a line for each blow taken while it closes itself in (F-25c6k13). Log only. */
    void closeInTick(ServerPlayerEntity player) {
        if (closeInGivenAt == dev.kindred.core.survival.DigOrRest.NO_STEP) {
            closeInBlowHealth = -1;
            return;
        }
        float health = player.getHealth();
        if (closeInBlowHealth >= 0 && health < closeInBlowHealth) {
            KindredMod.LOGGER.info("F-25c6k13 blow: {} at {}, {} -> {}, steps in {} (tick {})", player.getName().getString(),
                    player.getBlockPos().toShortString(), String.format(java.util.Locale.ROOT, "%.1f", closeInBlowHealth),
                    String.format(java.util.Locale.ROOT, "%.1f", health), closeInSteps, player.getServerWorld().getServer().getTicks());
        }
        closeInBlowHealth = health;
    }

    /** A step farther in given, now. */
    private Optional<Task> closeInGiven(Task task) {
        closeInGivenAt = lastTick;
        return Optional.of(task);
    }

    /**
     * A step farther in is under way from where it stands: finished before the seal is asked again, which otherwise put each
     * block the step gave straight back into the cell it came from, all night.
     */
    private boolean closingIn(ServerPlayerEntity player) {
        return closeInWay != null && player.getBlockPos().equals(closeInFrom);
    }

    private void closeInOver() {
        closeInSteps = 0;
        closeInMiddles = 0;
        closeInFrom = null;
        closeInWay = null;
        closeInStood.clear();
        closeInWalk.reset();
        closeInHealth = -1;
        closeInHit = false;
        closeInSaid = null;
        closeInGivenAt = dev.kindred.core.survival.DigOrRest.NO_STEP;
        closeInRestSaid = false;
    }

    private void closeInSays(ServerPlayerEntity player, String what) {
        if (what.equals(closeInSaid)) return;
        closeInSaid = what;
        KindredMod.LOGGER.info("F-25c6k13 entry: {} at {}: {} (health {}, steps in {}) (tick {})", player.getName().getString(),
                player.getBlockPos().toShortString(), what, Math.round(player.getHealth()), closeInSteps, lastTick);
    }

    /**
     * In plain terms: before it settles to wait for daylight, a player whose shelter is still open, and that has nothing to
     * shut it with or too many ways in, digs itself into the wall beside it. In dirt that gives it the blocks to shut the
     * hole; in rock it goes in until only the side it came from is open. Shot while it waits, it goes farther in, round a
     * corner if it can.
     *
     * Technical: F-25c6k13. {@link #underground} is a roof somewhere over it, not walls round it, and {@link #seal} gives
     * nothing with no block held or more than four ways in; the wait was then given as it stood. Asked only once the seal has
     * nothing to give. A step in ({@link #fartherIn}) is one cell along, level or one down, dug out of solid ground onto a solid
     * floor, never a walk into cells already open: on a ledge that is a step off it. The one that leaves the fewest ways in is
     * taken. With none, and a block for every way in, they are placed. At most {@value #CLOSE_IN_STEPS} steps a night; then it
     * waits as before.
     */
    private Optional<Task> closeIn(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        long given = closeInGivenAt;
        closeInGivenAt = dev.kindred.core.survival.DigOrRest.NO_STEP; // Until one is given below.
        // Knocked off its feet by a shot half through a block, it digs on: the wait given for that moment lost it the block.
        boolean digging = closingIn(player);
        if (!player.isOnGround() && !digging || !night(world)) {
            if (!player.isOnGround()) closeInGivenAt = given; // In the air a moment: nothing decided.
            return Optional.empty();
        }
        if (closeInHealth >= 0 && player.getHealth() < closeInHealth - 0.5f) closeInHit = true;
        closeInHealth = player.getHealth();
        if (closeInFrom != null && !closeInFrom.equals(feet)) {
            closeInSteps++;
            // A block refused in the cell it has just left was refused for its own body there (a cover tried on the ledge): set
            // aside for it, that cell was passed over by the seal, and its one open side stood open for some 2,000 ticks.
            for (BlockPos left : List.of(closeInFrom, closeInFrom.up())) {
                if (!cellsAside.blocked(left.asLong(), lastTick) || !passable(world, left)) continue;
                cellsAside.put(left.asLong(), lastTick);
                KindredMod.LOGGER.info("F-25c6k13: {} has left {}, set aside while it stood there: to be shut (tick {})", player.getName().getString(),
                        left.toShortString(), lastTick);
            }
            closeInFrom = null;
            closeInWay = null;
            closeInHit = false;
        }
        var ways = waysIn(world, List.of(feet), java.util.Set.of());
        if (ways.isEmpty()) {
            if (closeInSteps > 0) closeInSays(player, "closed in");
            return Optional.empty();
        }
        var sides = java.util.EnumSet.noneOf(Direction.class);
        for (Direction side : Direction.Type.HORIZONTAL) if (ways.contains(feet.offset(side)) || ways.contains(feet.up().offset(side))) sides.add(side);
        // Under way already: the step begun is finished, its own cells counted among the ways in as they are dug.
        boolean begun = closeInWay != null;
        if (!begun) {
            if (sides.size() <= 1 && !ways.contains(feet.up(2)) && !closeInHit) {
                if (closeInSteps > 0) closeInSays(player, "one side open, nothing to shut it with");
                return Optional.empty();
            }
            // Knocked or stopped across its cell's edge, with blocks to shut the cell: its middle first, then the seal.
            var box = player.getBoundingBox();
            boolean across = box.minX < feet.getX() || box.maxX > feet.getX() + 1 || box.minZ < feet.getZ() || box.maxZ > feet.getZ() + 1;
            if (across && ways.size() <= 4 && wayBlockSlot(player.getInventory()) >= 0 && closeInMiddles < CLOSE_IN_STEPS) {
                closeInMiddles++;
                closeInSays(player, ways.size() + " ways in, across its cell's edge: to its middle");
                return closeInGiven(intoTheMiddle(feet, "Dig in for the night: to the middle"));
            }
            if (closeInSteps >= CLOSE_IN_STEPS) {
                closeInSays(player, "still open, no farther in tonight");
                return Optional.empty();
            }
            closeInWay = fartherIn(body, feet, sides);
        }
        String why = closeInHit ? "hit while it waits" : ways.size() + " ways in";
        if (closeInWay == null) {
            for (BlockPos cell : ways) {
                Optional<Task> place = placeBlock(body, cell, "Seal the shelter at " + cell.toShortString());
                if (place.isPresent()) {
                    closeInSays(player, why + ", nothing to dig into: shut with what it holds");
                    return place;
                }
            }
            closeInSays(player, why + ", nothing to dig into and nothing to shut it with");
            return Optional.empty();
        }
        // Looked at again as it digs: the floor it could not see from outside, once it can. Open, or its walk in not taken in a
        // while, that way is given up, counted as a step, and the next chosen: asked for again it was the same walk all night.
        BlockPos to = closeInWay.to(feet);
        boolean dug = closeInWay.cells(feet).stream().allMatch(cell -> passable(world, cell));
        if (!dug || !begun) closeInWalk.reset();
        long walked = dug && begun ? closeInWalk.asked(lastTick) : 0;
        boolean noFloor = seenOpen(player, to.down());
        if (noFloor || walked > CLOSE_IN_WALK) {
            closeInSays(player, "the way " + closeInWay.way().asString() + " given up: " + (noFloor ? "no floor to it, seen once it was dug" : "it does not get in"));
            giveUpWayIn(to);
            return Optional.empty();
        }
        closeInFrom = feet.toImmutable();
        closeInStood.add(closeInFrom);
        nightShelterAt = closeInFrom;
        if (!begun) closeInSays(player, why + ", farther in to the " + closeInWay.way().asString() + (closeInWay.down() ? ", a step down" : ""));
        for (BlockPos cell : closeInWay.cells(feet)) {
            if (passable(world, cell)) continue;
            boolean tool = breakableNow(body, cell);
            if (tool || handClearable(body, cell)) return closeInGiven(clearAt(cell, "Dig in for the night: closer in, clear " + cell.toShortString() + (tool ? "" : " by hand")));
            giveUpWayIn(to); // Refused since it was chosen: another way next time, or the wait.
            return Optional.empty();
        }
        return closeInGiven(intoTheMiddle(to, "Dig in for the night: step closer in"));
    }

    /** How long, a step in dug, its walk into it is asked for before that way is given up (F-25c6k13). */
    private static final int CLOSE_IN_WALK = 100;
    /** How long the walk into the step dug has been asked for: a fight or a meal in between does not count. */
    private final dev.kindred.core.survival.AskedClock closeInWalk = new dev.kindred.core.survival.AskedClock();

    /** That way not again tonight, and a step counted for it. */
    private void giveUpWayIn(BlockPos to) {
        closeInStood.add(to.toImmutable());
        closeInWay = null;
        closeInFrom = null;
        closeInWalk.reset();
        closeInSteps++;
    }

    /**
     * Whether it knows {@code cell} is open (F-25c6k13, the rule of F-22c135): open, and touching the cell its feet or its head are in, or with a
     * clear line to it from its eyes. What it cannot see counts as solid, whatever is there.
     */
    private static boolean seenOpen(ServerPlayerEntity player, BlockPos cell) {
        if (!passable(player.getServerWorld(), cell)) return false;
        BlockPos feet = player.getBlockPos();
        return cell.getManhattanDistance(feet) <= 1 || cell.getManhattanDistance(feet.up()) <= 1 || seenOpenFrom(player, cell);
    }

    /** To the middle of {@code cell}: across its edge, its body fills an opening and the seal counts both cells' ways in. */
    private static Task intoTheMiddle(BlockPos cell, String label) {
        return new Task("native_goto", Map.of("x", String.valueOf(cell.getX()), "y", String.valueOf(cell.getY()), "z", String.valueOf(cell.getZ()),
                "range", "0", "centre_within", "0.15"), label);
    }

    /** One step farther into the ground from where it stands, level or one down (F-25c6k13). */
    private record FartherIn(Direction way, boolean down) {
        BlockPos to(BlockPos feet) { return down ? feet.offset(way).down() : feet.offset(way); }

        /** The cells its body passes, top first. */
        List<BlockPos> cells(BlockPos feet) {
            BlockPos in = feet.offset(way);
            return down ? List.of(in.up(), in, in.down()) : List.of(in.up(), in);
        }
    }

    /**
     * The step farther in that leaves the fewest ways in where it ends, the side it comes from aside: under fire what counts is
     * how soon it is off the open cell, and a step down has a block more to dig there (F-25c6k13's ledge: Stone ended at 3 and
     * 4 health with the step down first). Or, with
     * blocks to shut them all and no more than {@link #seal} will shut, the one with least to dig; of those alike, the one
     * with less to dig, and round a corner from an open side before straight on from it. Only what it sees open is open
     * ({@link #seenOpen}): the floor under the cell it would dig to and what lies past it are rock until it is there. Its end
     * cell is solid now and so is the floor under it, as far as it sees; no liquid by a cell to dig, nothing that falls over them, and each its own to break. Never back into a cell it stood in tonight, or under one.
     */
    private FartherIn fartherIn(NativePlayerBody body, BlockPos feet, java.util.Set<Direction> open) {
        var player = body.entity();
        var world = player.getServerWorld();
        int blocks = 0;
        for (int slot = 0; slot < 36; slot++) if (SEALING.contains(player.getInventory().getStack(slot).getItem())) blocks += player.getInventory().getStack(slot).getCount();
        FartherIn best = null;
        int least = Integer.MAX_VALUE;
        for (boolean down : new boolean[] {false, true}) for (Direction way : Direction.Type.HORIZONTAL) {
            var step = new FartherIn(way, down);
            BlockPos to = step.to(feet);
            if (seenOpen(player, to) || seenOpen(player, to.down()) || closeInStood.contains(to) || closeInStood.contains(to.up())) continue;
            int dig = 0;
            boolean may = true;
            for (BlockPos cell : step.cells(feet)) {
                if (seenOpen(player, cell)) continue;
                dig++;
                // A step down's last cell is hidden by the one over it: what it is, and whether it breaks, is found once it is
                // dug to. Liquid and what falls are the shared guards' own reads.
                boolean hidden = cell.equals(to) && down;
                may &= !blocked(cell) && !liquidNear(world, cell) && mayWork(player, cell)
                        && (hidden || RoamingEdits.breakDenial(player, cell, policy, false) == null && world.getBlockState(cell).getHardness(world, cell) >= 0)
                        && !(world.getBlockState(cell.up()).getBlock() instanceof net.minecraft.block.FallingBlock);
            }
            if (!may) continue;
            int left = down || seenOpen(player, to.up(2)) ? 1 : 0;
            for (Direction side : Direction.Type.HORIZONTAL) {
                if (side == way.getOpposite()) continue;
                if (seenOpen(player, to.offset(side))) left++;
                if (seenOpen(player, to.up().offset(side))) left++;
            }
            int cost = (left + (down ? 1 : 2) <= Math.min(blocks, 4) ? dig * 10 + left : 1_000 + left * 100 + dig * 10) + (open.contains(way.getOpposite()) ? 1 : 0);
            if (cost < least) {
                least = cost;
                best = step;
            }
        }
        return best;
    }

    /** The most nodes the night's look at a walk's way searches: a walk from a shelter is a short one. */
    private static final int WAY_NODES = 4_000;
    /** How long the answer for one walk's way holds before it is asked again (F-22c76): a held walk is planned again each tick. */
    private static final int WAY_ASKED_FOR = 200;
    private BlockPos wayAskedTo;
    private long wayAskedUntil;
    private boolean wayAskedOut;

    /**
     * Dug in for the night, whether a walk of its work takes it out under the sky: where it ends ({@link
     * #outUnderTheSky(ServerPlayerEntity, Task)}), or, ending below ground, the way it would go there (F-22c76). The way's
     * answer is kept for {@value #WAY_ASKED_FOR} ticks for the same walk's end, so a walk held and planned again each tick
     * is not searched again each tick.
     */
    private boolean outUnderTheSky(ServerPlayerEntity player, Task task, long tick) {
        if (outUnderTheSky(player, task)) return true;
        if (!"native_goto".equals(task.skill())) return false;
        BlockPos to = position(task.args());
        if (to == null || !player.getServerWorld().isChunkLoaded(to)) return false;
        if (to.equals(wayAskedTo) && tick <= wayAskedUntil) return wayAskedOut;
        wayAskedTo = to.toImmutable();
        wayAskedUntil = tick + WAY_ASKED_FOR;
        Optional<BlockPos> way = wayOutUnderTheSky(player, to);
        wayAskedOut = way.isPresent() && !way.get().equals(UNSEEN);
        if (way.isPresent()) {
            KindredMod.LOGGER.info("{} dug in, its walk to {}: its way {} (F-22c135f)", player.getName().getString(), to.toShortString(),
                    wayAskedOut ? "out under the sky at " + way.get().toShortString() + ", seen" : "under the sky only out of its sight, so said nothing of");
        }
        return wayAskedOut;
    }

    /**
     * Whether the way a walk would go to {@code to}, searched as {@code NativeGoToSkill} searches its route, passes a cell
     * open to the sky (F-22c76). In ci259's NativeFactionShelterGameTests a player dug in four down by a stair was sent to a
     * cell below the ground twelve off; its way went up the stair and over the ground, and it dug in again. Only the cells of
     * the way it would walk are asked, as the walk itself goes by them; a way not found says nothing, and the walk goes on
     * as before.
     */
    private static Optional<BlockPos> wayOutUnderTheSky(ServerPlayerEntity player, BlockPos to) {
        var world = player.getServerWorld();
        var navigator = new NativeNavigator(world).throughDoors();
        BlockPos start = NativeGoToSkill.restingOn(player, navigator);
        var found = navigator.find(start, to, cell -> cell.getSquaredDistance(to) <= 1, WAY_NODES, 96);
        if (!found.complete()) return Optional.empty();
        // Not the cell it stands in: under an open shaft, a shelter not yet sealed, that is where it already is, not where the
        // walk takes it. A cell of the way counts only where a sight line from its eyes reaches it now and its sky light is
        // the open sky's (F-22c135f): a shaft round a corner ahead, out of its sight, says nothing, as a way not found says
        // nothing, until it comes in sight (the answer is asked again each WAY_ASKED_FOR). On main any cell of the way open
        // to the sky counted, seen or not.
        var ahead = found.nodes().stream().filter(cell -> !cell.equals(start)).toList();
        if (ahead.stream().noneMatch(world::isSkyVisible)) return Optional.empty();
        return Optional.of(WorldKnowledge.looks(player, WAY_RAYS).firstSeen(ahead, world::isSkyVisible).orElse(UNSEEN));
    }

    /** The sight lines the night's look at a walk's way casts at most (F-22c135f). */
    private static final int WAY_RAYS = 16;
    /** A way under the sky only out of its sight (F-22c135f). */
    private static final BlockPos UNSEEN = new BlockPos(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);

    /**
     * A walk that ends out under the sky, or on the ground's top: the surface's, which the night leaves for daylight
     * (F-25c4cd). Where it can see the ground's top at the walk's end, on it or above it; where it cannot, at or above
     * the ground's top over its own feet less one, as high as the surface it dug in under (F-35m: no far column's height it
     * cannot see; its own column's is the read F-35m2 puts to the owner, as the climb's and the shelter's are).
     */
    private static boolean outUnderTheSky(ServerPlayerEntity player, Task task) {
        if (!"native_goto".equals(task.skill())) return false;
        BlockPos to = position(task.args());
        var world = player.getServerWorld();
        if (to == null || !world.isChunkLoaded(to)) return false;
        Optional<BlockPos> top = WorldKnowledge.looks(player, 1).ground(to.getX(), to.getZ());
        if (top.isPresent()) return to.getY() >= top.get().getY();
        return to.getY() >= world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ()) - 1;
    }

    /** The words of a goal step that shelters for the night: a dig in, a seal (F-35h2b reads them). */
    static final String SHELTER_FOR_THE_NIGHT = ": shelter for the night - ";

    /**
     * Whether its plan may still shelter for the night now (F-35h2b): night, and not yet dug in for it. A shelter part dug,
     * sheltered but not sealed, still counts: the walk that would take it out of it waits as before. Asks the plan's own
     * tests and changes nothing.
     */
    boolean wouldShelterForTheNight(ServerPlayerEntity player) {
        return night(player.getServerWorld()) && !dugInForTheNight(player);
    }

    /** Night where there is a sky: a player that learned to shelter early counts the last of the afternoon as night already. */
    private boolean night(ServerWorld here) {
        return here.getDimension().hasSkyLight() && (here.isNight()
                || habits.contains(PlanPreferences.Habit.SHELTER_EARLY) && here.getTimeOfDay() % 24_000 >= DUSK && here.getTimeOfDay() % 24_000 < 13_000);
    }

    private Optional<Task> obsidian(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        obsidianDropLost(player);
        if (obsidianKeptFor != null) obsidianKeptOrDropped(player);
        if (obsidianSite != null && !siteStillUseful(world, obsidianSite)) obsidianSite = null;
        if (obsidianSite == null) {
            obsidianSite = findObsidianSite(player).orElse(null);
            pourWaits = 0;
            obsidianKeeps = 0; // A new site: its own failed tasks counted afresh.
        }
        if (obsidianSite == null) return Optional.empty();
        ObsidianSite site = obsidianSite;
        BlockPos feet = player.getBlockPos();
        boolean hardened = world.getBlockState(site.lava()).isOf(Blocks.OBSIDIAN);
        // Flowing water nudges a player on the far shore; from the poured cell the obsidian is close and in plain view.
        if (hardened && !feet.equals(site.water())) return Optional.of(go(site.water(), 0.3, false, "Obsidian: step onto the shore"));
        if (!hardened && !feet.equals(site.stand())) {
            return Optional.of(go(site.stand(), 0.3, false, "Obsidian: stand beside lava at " + site.lava().toShortString()));
        }
        boolean lavaStill = world.getFluidState(site.lava()).isIn(FluidTags.LAVA);
        boolean waterPlaced = world.getFluidState(site.water()).isIn(FluidTags.WATER);
        if (lavaStill && !waterPlaced) {
            return Optional.of(new Task("native_bucket", coords(site.water(), Map.of("mode", "pour")), "Obsidian: pour water beside lava"));
        }
        // Poured water takes a few ticks to run over the lava; give it a moment before giving up on the site.
        if (lavaStill && waterPlaced && pourWaits < 3) {
            pourWaits++;
            return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Obsidian: let the water reach the lava"));
        }
        if (hardened) {
            obsidianMined = site.lava();
            obsidianHeld = ItemMoves.count(player.getInventory(), Items.OBSIDIAN);
            return Optional.of(new Task("native_break", coords(site.lava(), Map.of("guarded", "true")), "Obsidian: mine " + site.lava().toShortString()));
        }
        // Done with this lava source: the water back into the bucket for the next one. The site is kept until it is back,
        // and given up then (siteStillUseful): given up here, as this step is chosen, a choice the runtime did not take
        // left it with the water still standing and the obsidian in its flow, and it went exploring without either
        // (F-25c4cs).
        if (waterPlaced && world.getFluidState(site.water()).isStill()) {
            return Optional.of(new Task("native_bucket", coords(site.water(), Map.of("mode", "fill")), "Obsidian: recover the water"));
        }
        obsidianSite = null;
        return Optional.empty();
    }

    /**
     * Its lava or obsidian still there, or its poured water still standing as a source (F-22c94): what the obsidian step
     * itself keeps the site for. The last of the flow, draining once the source is back in the bucket, is not: held for
     * it, one decision went exploring while the drop lay in it.
     */
    private static boolean siteInUse(ServerWorld world, ObsidianSite site) {
        return world.getFluidState(site.lava()).isIn(FluidTags.LAVA) || world.getBlockState(site.lava()).isOf(Blocks.OBSIDIAN)
                || world.getFluidState(site.water()).isIn(FluidTags.WATER) && world.getFluidState(site.water()).isStill();
    }

    private static boolean siteStillUseful(ServerWorld world, ObsidianSite site) {
        return world.getFluidState(site.lava()).isIn(FluidTags.LAVA) || world.getBlockState(site.lava()).isOf(Blocks.OBSIDIAN)
                || world.getFluidState(site.water()).isIn(FluidTags.WATER);
    }

    /** At most how many sight lines one search for an obsidian site casts to check its cells were seen (F-22c135i). */
    static final int SITE_LOOKS = 96;

    /**
     * The nearest site to make obsidian at, round a lava source it remembers. Judged from what it sees (F-22c135i): a
     * site is taken only if each cell it stands or pours on was seen from its eyes now, one sight line a cell, at most
     * {@value #SITE_LOOKS} a search (the water's cell and its floor, the stand and its floor, and for a recessed pool
     * the cell over the lava). A read of a cell it has not seen may rule a site out (lava beside a stand, say), never in:
     * on main a pool seen from one side was judged by its unseen far side, and a site there could be chosen. Nor is the
     * lava's support read: under a source it cannot see, and the cast hardens a source whatever is under it; a source on
     * more lava or over air costs its obsidian's drop, which falls where it cannot follow, and that pool is then set
     * aside from what it saw ({@link #obsidianDropLost}).
     */
    private Optional<ObsidianSite> findObsidianSite(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var navigator = new NativeNavigator(world);
        var candidates = new java.util.ArrayList<java.util.Map.Entry<Double, ObsidianSite>>();
        for (BlockPos lava : knowledge.all(WorldKnowledge.Kind.LAVA)) {
            if (blocked(lava) || lava.getSquaredDistance(feet) > 48 * 48) continue;
            if (!world.getFluidState(lava).isStill() || !world.getFluidState(lava).isIn(FluidTags.LAVA)) continue;
            for (Direction d : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                BlockPos water = lava.offset(d);
                BlockPos stand = water.offset(d);
                if (!navigator.clear(water) || world.getBlockState(water.down()).getCollisionShape(world, water.down()).isEmpty()) continue;
                if (!navigator.standable(stand) || lavaAdjacent(world, stand) || lavaAdjacentExcept(world, water, lava)) continue;
                candidates.add(java.util.Map.entry(stand.getSquaredDistance(feet), new ObsidianSite(lava.toImmutable(), water.toImmutable(), stand.toImmutable())));
            }
            // A pool recessed below its shore, the usual cave case: pour onto the shore beside the open cell above
            // the lava, and the water runs out over the pool, hardening every source it covers.
            BlockPos above = lava.up();
            if (!navigator.clear(above) || !world.getFluidState(above).isEmpty()) continue;
            for (Direction d : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                BlockPos water = above.offset(d);
                BlockPos stand = water.offset(d);
                if (!navigator.standable(water) || !world.getFluidState(water.down()).isEmpty()) continue;
                if (!navigator.standable(stand) || lavaAdjacent(world, stand) || lavaAdjacent(world, water)) continue;
                // Prefer the one-source method when both exist.
                candidates.add(java.util.Map.entry(stand.getSquaredDistance(feet) + 4, new ObsidianSite(lava.toImmutable(), water.toImmutable(), stand.toImmutable())));
            }
        }
        candidates.sort(java.util.Map.Entry.comparingByKey());
        var looks = WorldKnowledge.looks(player, SITE_LOOKS);
        for (var candidate : candidates) {
            ObsidianSite site = candidate.getValue();
            var cells = new java.util.ArrayList<BlockPos>(List.of(site.water(), site.water().down(), site.stand(), site.stand().down()));
            if (site.water().getY() > site.lava().getY()) cells.add(site.lava().up());
            boolean seen = true;
            for (BlockPos cell : cells) if (looks.firstSeen(List.of(cell), c -> true).isEmpty()) { seen = false; break; }
            if (seen) return Optional.of(site);
            if (looks.rays() >= SITE_LOOKS) break;
        }
        return Optional.empty();
    }

    private static boolean lavaAdjacent(ServerWorld world, BlockPos pos) {
        for (Direction direction : Direction.values()) if (world.getFluidState(pos.offset(direction)).isIn(FluidTags.LAVA)) return true;
        return world.getFluidState(pos).isIn(FluidTags.LAVA) || world.getFluidState(pos.up()).isIn(FluidTags.LAVA);
    }

    private static boolean lavaAdjacentExcept(ServerWorld world, BlockPos pos, BlockPos allowed) {
        for (Direction direction : Direction.values()) {
            BlockPos near = pos.offset(direction);
            if (!near.equals(allowed) && world.getFluidState(near).isIn(FluidTags.LAVA)) return true;
        }
        return false;
    }

    Optional<Task> flint(NativePlayerBody body) {
        return flint(body, true);
    }

    /**
     * Flint from what is at hand only: gravel beside it, gravel it carries, or gravel within the twelve that made flint
     * count as at hand ({@code FollowUps.atHand}); never a search or a tunnel. For flint on the way, not yet due at its gate:
     * in E-40 rung c (`e40c4-b23acc0`) on 303 Kindred, respawned with nothing at its bed in a cave of mobs, gravel seen
     * twelve off with no route to it sent "on the way, for what comes later" to tunnel for gravel instead, some 580 steps
     * over 23 deaths, against 242 on the climb its stage wanted (F-25c4di).
     */
    Optional<Task> flintAtHand(NativePlayerBody body) {
        return flint(body, false);
    }

    private Optional<Task> flint(NativePlayerBody body, boolean search) {
        var player = body.entity();
        var inventory = player.getInventory();
        int gravelSlot = -1;
        for (int s = 0; s < 36; s++) if (inventory.getStack(s).isOf(Items.GRAVEL)) { gravelSlot = s; break; }
        // Gravel carried from earlier digging can be set down and dug again until it drops flint.
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        for (Direction direction : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            BlockPos spot = feet.offset(direction);
            if (world.getBlockState(spot).isOf(Blocks.GRAVEL) && breakableNow(body, spot)) return Optional.of(breakAt(spot, "Dig gravel for flint"));
        }
        if (gravelSlot >= 0) return placeItem(body, Items.GRAVEL, "Set down gravel to dig for flint");
        if (!search) return gather(body, WorldKnowledge.Kind.GRAVEL, 12, "gravel");
        return gather(body, WorldKnowledge.Kind.GRAVEL, 48, "gravel").or(() -> search(body, "gravel"));
    }

    // ------------------------------------------------------------------ portal

    private Optional<Task> buildPortal(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (portalSite == null) {
            clearTriedFrom.clear();
            portalSite = choosePortalSite(player).orElse(null);
        }
        if (portalSite == null) return tunnel(body, "Portal: look for open ground");
        PortalSite site = portalSite;
        // On the stand, or where clearing the site sent it to see a cell the stand does not (F-25c4aj).
        if (!player.getBlockPos().equals(site.stand()) && !clearTriedFrom.contains(player.getBlockPos().asLong())) {
            return Optional.of(go(site.stand(), 0.3, false, "Portal: stand in front of the frame site"));
        }
        Optional<Task> clear = clearPortalSite(body, site, "Portal");
        if (clear.isPresent() || portalSite == null) return clear;
        // Place: bottom row and corners on the ground, sides upward, top corners, then the top row against them.
        int[][] order = {{1, 0}, {2, 0}, {0, 0}, {3, 0}, {0, 1}, {3, 1}, {0, 2}, {3, 2}, {0, 3}, {3, 3}, {0, 4}, {3, 4}, {1, 4}, {2, 4}};
        for (int[] cell : order) {
            BlockPos pos = site.at(cell[0], cell[1]);
            boolean corner = (cell[0] == 0 || cell[0] == 3) && (cell[1] == 0 || cell[1] == 4);
            BlockState state = world.getBlockState(pos);
            if (corner ? !state.isReplaceable() : state.isOf(Blocks.OBSIDIAN)) continue;
            Item item = corner ? cornerItem(body) : Items.OBSIDIAN;
            if (item == null) return Optional.empty();
            int slot = hotbarSlot(body, item);
            if (slot < 0) return Optional.of(swapToHotbar(body, slotOf(body, item), "Portal: ready " + Registries.ITEM.getId(item).getPath()));
            Direction side = cell[1] == 4 && !corner ? (cell[0] == 1 ? site.along() : site.along().getOpposite()) : Direction.UP;
            return Optional.of(new Task("native_place", coords(pos, Map.of("side", side.getName(), "slot", String.valueOf(slot))),
                    "Portal: place " + (corner ? "corner" : "obsidian") + " at " + pos.toShortString()));
        }
        return Optional.empty();
    }

    /**
     * Open the room for a frame: the row in front of it first, so every frame cell can be seen and reached, then the
     * frame plane and its interior. In each pass the first cell it can break from where it stands goes first: a cell
     * walled in on every side it faces shows once the one beside it is dug. Only a pass with nothing it can break gives
     * the site up ({@code portalSite} becomes null), and from its stand. In the live pair on 64c298d Kindred, on its stand
     * at Y=-52, gave up 17 sites in two minutes, each for the first cell of its row in front, walled in behind the next
     * (F-25c4aj).
     */
    private Optional<Task> clearPortalSite(NativePlayerBody body, PortalSite site, String label) {
        var world = body.entity().getServerWorld();
        BlockPos stuck = null;
        for (int up = 0; up <= 4; up++) {
            for (int across = 0; across <= 3; across++) {
                BlockPos cell = site.front(across, up);
                if (cell.equals(site.stand()) || cell.equals(site.stand().up())) continue;
                if (world.getBlockState(cell).isReplaceable() && world.getFluidState(cell).isEmpty()) continue;
                if (!world.getFluidState(cell).isEmpty()) continue; // Water left from casting drains away by itself.
                if (breakableNow(body, cell)) {
                    clearTriedFrom.clear();
                    return Optional.of(clearAt(cell, label + ": clear " + cell.toShortString()));
                }
                if (stuck == null) stuck = cell;
            }
        }
        if (stuck != null) return clearOrApproach(body, site, stuck, label);
        for (int up = 0; up <= 4; up++) {
            for (int across = 0; across <= 3; across++) {
                BlockPos cell = site.at(across, up);
                BlockState state = world.getBlockState(cell);
                boolean frame = across == 0 || across == 3 || up == 0 || up == 4;
                boolean corner = (across == 0 || across == 3) && (up == 0 || up == 4);
                boolean wanted = frame ? (corner ? !state.isReplaceable() : state.isOf(Blocks.OBSIDIAN)) : state.isAir();
                if (wanted) continue;
                if (!state.isReplaceable() && !state.isOf(Blocks.OBSIDIAN)) {
                    if (breakableNow(body, cell)) {
                        clearTriedFrom.clear();
                        return Optional.of(clearAt(cell, label + ": clear " + cell.toShortString()));
                    }
                    if (stuck == null) stuck = cell;
                }
            }
        }
        return stuck == null ? Optional.empty() : clearOrApproach(body, site, stuck, label);
    }

    // ------------------------------------------------------------------ casting

    /** The lava source the casts are refilled from. */
    private BlockPos castLava;
    /** Where the player stood when a cast was last refused or failed. */
    private BlockPos castFailedFrom;
    /** Where the leg toward lava beyond a walk's reach set out from, and legs in a row that got it no nearer. */
    private BlockPos lavaLegFrom;
    private int lavaLegStalls;
    private static final int LAVA_LEG = 96;
    private static final String LAVA_LEG_LABEL = "Cast: walk toward the lava at ";
    /** How long a pool no walk reaches and no dig gets nearer is set aside (F-25c4dj). */
    private static final long POOL_ASIDE = 1200;
    /** Whether the frame is to be cast, as the last plan reckoned it. */
    private boolean castRoute;
    /** Lava it saw that no walk led to: the pool is dug toward, not walked for source by source (F-25c4ad). */
    private BlockPos lavaNoWalk;
    /** Lava fills refused per source; the first refusal leads to a closer try, not to setting the source aside. */
    private final Map<Long, Integer> fillRefusals = new HashMap<>();
    /** Spots a cast was refused or failed from since the last one that worked; the next try is from somewhere else. */
    private final Set<Long> castFailedStands = new java.util.HashSet<>();
    /** Game ticks a frame cell's water is waited on to drain before it is filled in (F-22c128). */
    private static final long DRAIN_WAIT = 200;
    /** A gap in the waiting this long, in game ticks, and the wait on that cell starts over. */
    private static final long DRAIN_GAP = 60;
    /** The cell whose water is waited on, since when, the last tick it was, and the last cell the fill-in was told for. */
    private long drainCell = Long.MIN_VALUE, drainFrom, drainLast, drainTold = Long.MIN_VALUE;

    /**
     * The cast's bucket of lava: filled at a source it has seen (walked to a leg at a time when far off), else looked for
     * in caves and then dug down for toward the deep lava.
     */
    private Optional<Task> lavaForCast(NativePlayerBody body) {
        var player = body.entity();
        var inventory = player.getInventory();
        BlockPos feet = player.getBlockPos();
        if (knownCastLava(player) == null) {
            return followPocket(body).or(() -> cave(body, "lava", DIAMOND_TARGET)).or(this::lookAround)
                    .or(() -> toldLava(body)).or(() -> descendOrTunnel(body, LAVA_TOP, LAVA_TARGET, "lava"));
        }
        if (ItemMoves.count(inventory, Items.BUCKET) == 0) return Optional.empty();
        // Lava seen beyond one walk's reach is walked toward a leg at a time. As one walk it was refused and set aside,
        // and Kindred dug down to Y=-55 for lava instead (live runs on 10a60d5); legs that get it no nearer set it aside
        // as before.
        if (feet.getSquaredDistance(castLava) > LAVA_LEG * LAVA_LEG) {
            if (lavaLegFrom == null) lavaLegFrom = feet;
            return Optional.of(go(legToward(feet, castLava, LAVA_LEG), 3, true, LAVA_LEG_LABEL + castLava.toShortString()));
        }
        // Lava it saw that no walk leads to is dug toward instead, until it stands a block above the pool's top, where a
        // cell over the lava is opened to fill the bucket (F-25c4ac). Before, each source was set aside as its walk failed
        // and the next tried: in the live pair on 41f9de9 Echo's only sighting, a pool in a pocket inside a mountain, was
        // lost so, twenty sources in four seconds (F-25c4ad).
        if (lavaNoWalk != null && castLava.getSquaredDistance(lavaNoWalk) <= 16 * 16 && eyeDistance(player, castLava) > 4.2) {
            Optional<Task> dig = digToward(body, castLava, "Cast: dig toward the lava at " + castLava.toShortString());
            if (dig.isPresent()) return dig;
            // No walk reaches this pool and no dig gets it nearer from here: the pool is set aside a while, every source of it
            // it knows, and the cast's own search takes over, never the walk again (F-25c4dj). Walked for again, each refusal
            // set one source aside and the next was walked for at once: in E-40's iteration 23 (`e40a23-3115b1c`) 505 Sol was
            // refused 1,346 walks in 47 s, 26 to 33 a second.
            BlockPos pool = lavaNoWalk;
            var world = player.getServerWorld();
            int aside = 0;
            for (BlockPos source : BlockPos.iterate(pool.add(-8, -4, -8), pool.add(8, 4, 8))) {
                if (world.isChunkLoaded(source) && world.getFluidState(source).isIn(FluidTags.LAVA)) {
                    cellsAside.put(source.asLong(), lastTick + POOL_ASIDE);
                    aside++;
                }
            }
            event("its lava's pool at " + pool.toShortString() + " set aside a while: no walk reaches it, no dig gets nearer (" + aside + " sources)");
            castLava = null;
            lavaNoWalk = null;
            return followPocket(body).or(() -> cave(body, "lava", DIAMOND_TARGET)).or(this::lookAround)
                    .or(() -> toldLava(body)).or(() -> descendOrTunnel(body, LAVA_TOP, LAVA_TARGET, "lava"));
        }
        if (eyeDistance(player, castLava) > 4.2) return Optional.of(go(castLava, 2.5, false, "Cast: walk to the lava"));
        if (feet.equals(castFailedFrom)) {
            // A walk up that would end where it begins, or has already been offered from here, is not offered again (F-25c4dr).
            // It is a goto of range 1.5: a source one across and one down is that near the feet, so the walk counted as
            // arrived where it began and completed without a step; the cell it was refused from stayed the one the fill
            // failed from, and the same walk was offered the next tick, the fill never tried again. In E-40 iteration 30's
            // first batch it held the cast so, from `PortalRunCampaign.java:6823` on 853b686c (RUNNER 2's read).
            if (Math.sqrt(feet.getSquaredDistance(castLava)) > WALK_UP + 0.01 && walkUpsFrom.add(feet.asLong())) {
                return Optional.of(go(castLava, WALK_UP, false, WALK_UP_LABEL));
            }
            return besideItsLava(body, feet);
        }
        return Optional.of(new Task("native_bucket", coords(castLava, Map.of("mode", "fill")), "Cast: fill a bucket with lava"));
    }

    /** How near the cast's walk up to its lava ends, and its label. */
    private static final double WALK_UP = 1.5;
    static final String WALK_UP_LABEL = "Cast: walk up to the lava", OPEN_OVER_LAVA = "Cast: open the rock over its lava at ";
    /** Cells a walk up to the lava was offered from since the last fill or cast that took (F-25c4dr). */
    private final Set<Long> walkUpsFrom = new java.util.HashSet<>();
    /** Cells the bound was said at, once each, since the last fill or cast that took (F-25c4dr). */
    private final Set<Long> walkUpBoundSaid = new java.util.HashSet<>();

    /**
     * With its fill refused from where it stands and no walk up that moves it, the lava beside it is reached otherwise
     * (F-25c4dr): the rock over the source opened, where that is in reach and opens onto the lava alone, as its tunnel opens a
     * cell over lava (F-25c4ac); else a dig toward the lava (F-25c4ad); else the fill once more from here, whose second
     * refusal sets the source aside, as a refusal from closer up does.
     */
    private Optional<Task> besideItsLava(NativePlayerBody body, BlockPos feet) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos over = castLava.up();
        Optional<Task> next = Optional.empty();
        String how;
        if (!passable(world, over) && !blocked(over) && onlyLavaBelow(world, over) && eyeDistance(player, over) <= REACH && body.miningEligible(over)) {
            next = Optional.of(new Task("native_break", coords(over, Map.of("collect", "false", "over_lava", "true")), OPEN_OVER_LAVA + over.toShortString()));
            how = "the rock over it opened";
        } else {
            next = digToward(body, castLava, "Cast: dig toward the lava at " + castLava.toShortString());
            how = "a dig toward it";
        }
        if (next.isEmpty()) {
            castFailedFrom = null;
            next = Optional.of(new Task("native_bucket", coords(castLava, Map.of("mode", "fill")), "Cast: fill a bucket with lava"));
            how = "the fill once more";
        }
        if (walkUpBoundSaid.add(feet.asLong())) {
            KindredMod.LOGGER.info("F-25c4dr-marker: {} at {}, its fill of the lava at {} refused there, no walk up that moves it: {}",
                    player.getName().getString(), feet.toShortString(), castLava.toShortString(), how);
        }
        return next;
    }

    /**
     * Toward {@code lava} by digging: a staircase up or down until its feet are a block above the lava, then a tunnel along
     * that level, which opens a cell with lava under it to show the lava (F-25c4ad). The staircases turn where a cell is
     * refused. The tunnel goes only the two ways that close on the lava, and bridges a drop on the way with a block of its
     * own: turned aside by a cave's drop at every step, Kindred, in the live pair on 64c298d, tunnelled 81 blocks west at
     * the lava's level, past the lava it saw across the cave (F-25c4ak). With neither way open it digs nothing. The core's
     * decision (F-35f: {@code Digger.toward}).
     */
    private Optional<Task> digToward(NativePlayerBody body, BlockPos lava, String label) {
        return digger.toward(dig(body), cell(lava), label);
    }

    /**
     * Below ground at night with the water it wants up at the surface, the cast's lava, which lies below, is fetched
     * meanwhile with one of its two empty buckets, as players make the deep trip at night. Only on the cast route, and
     * only while both buckets are empty, so one is left for the water. On ace1d80 Sol waited out a night for its water
     * with both buckets empty (17% of its time), then dug down for the lava by day.
     */
    private Optional<Task> lavaMeanwhile(NativePlayerBody body) {
        var inventory = body.entity().getInventory();
        if (!castRoute || ItemMoves.count(inventory, Items.LAVA_BUCKET) > 0 || ItemMoves.count(inventory, Items.BUCKET) < 2) return Optional.empty();
        // Lava it knows of below ground, within a walk: no dig into the dark for some, which the night may not see the
        // end of, and no walk across the surface at night to lava up there.
        var player = body.entity();
        BlockPos lava = knownCastLava(player);
        boolean below = lava != null && !player.getServerWorld().isSkyVisible(lava.up()) && lava.getSquaredDistance(player.getBlockPos()) <= 64 * 64;
        return below ? lavaForCast(body) : Optional.empty();
    }

    /** Where it filled its cast's bucket lately, newest last: each the way into the pocket of lava round it (F-25c4cz). */
    private final java.util.ArrayDeque<BlockPos> lavaHoles = new java.util.ArrayDeque<>();
    private static final int POCKET_HOLES = 24, POCKET_RANGE = 16;
    private static final String POCKET_OPEN = "Cast: open the rock over the lava flowing in at ", POCKET_DIG = "Cast: dig toward the lava flowing in at ";

    /**
     * The pocket of lava under the rock its bucket was filled from, followed (F-25c4cz): the lava flowing into where it took
     * a source comes from the still sources beside that cell, under the rock, and the cell over each is opened, from where it
     * stands, as its tunnel opens the cell ahead over lava (F-25c4ac); out of reach or of view, it digs toward that lava as
     * toward lava seen that no walk leads to (F-25c4ad), whose tunnel opens the cell when it comes to it. Opened, the lava is
     * in view and filled in turn, so the pocket is followed a source at a time. Before, once the one or two
     * sources it could see from the cell its tunnel opened were taken, the search went back to branch legs leading away: on
     * 707 in E-40's iteration 17 (`e40a17-7bc5b42`) Kindred took 2 of a pocket of 208 and branch-mined on for half an hour.
     */
    private Optional<Task> followPocket(NativePlayerBody body) {
        if (lavaHoles.isEmpty()) return Optional.empty();
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // Each cell over a still source beside a hole, with the hole it is beside, nearest first.
        java.util.List<BlockPos[]> cells = new java.util.ArrayList<>();
        for (BlockPos hole : lavaHoles) {
            if (hole.getSquaredDistance(feet) > POCKET_RANGE * POCKET_RANGE) continue;
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos source = hole.offset(side), cell = source.up();
                var fluid = world.getFluidState(source);
                if (!fluid.isIn(FluidTags.LAVA) || !fluid.isStill() || passable(world, cell) || blocked(cell) || !onlyLavaBelow(world, cell)) continue;
                cells.add(new BlockPos[] {cell, hole});
            }
        }
        if (cells.isEmpty()) return Optional.empty();
        cells.sort(java.util.Comparator.comparingDouble(pair -> pair[0].getSquaredDistance(feet)));
        // In reach and in view: opened from where it stands.
        for (BlockPos[] pair : cells) {
            if (eyeDistance(player, pair[0]) <= REACH && body.miningEligible(pair[0])) {
                return Optional.of(new Task("native_break", coords(pair[0], Map.of("collect", "false", "over_lava", "true")), POCKET_OPEN + pair[0].toShortString()));
            }
        }
        // Out of reach or of view: dug toward, as lava seen that no walk leads to is (F-25c4ad), until it stands a block above
        // the lava, where the cell over it is opened and its bucket filled.
        for (BlockPos[] pair : cells) {
            BlockPos source = pair[0].down();
            Optional<Task> dig = digToward(body, source, POCKET_DIG + source.toShortString());
            if (dig.isPresent()) return dig;
            cellsAside.put(pair[0].asLong(), lastTick + 1200);
        }
        return Optional.empty();
    }

    /** The lava the cast fills its bucket at: the one chosen, while it is still there, else the nearest it knows of. */
    private BlockPos knownCastLava(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        // A source that was taken, or that could not be reached or filled from here (set aside), gives way to the next.
        if (castLava != null && (blocked(castLava) || !(world.getFluidState(castLava).isIn(FluidTags.LAVA) && world.getFluidState(castLava).isStill()))) castLava = null;
        if (castLava == null) castLava = knowledge.nearest(world, WorldKnowledge.Kind.LAVA, player.getBlockPos(), p -> !blocked(p) && !generatorCell(p)).orElse(null);
        return castLava;
    }

    /**
     * Cast the frame in place, as speedrunners build a portal without a diamond pickaxe: a bucket of lava from a
     * source it has seen, a site cleared as for a mined frame, cobblestone corners, then the ten frame blocks cast
     * bottom-up, each by one recorded {@code native_cast} (water above, lava in, the water taken back) after a mould
     * block from its own stock behind the cell and the one above, so every pour has a face to aim at. Once the frame
     * is complete the plan moves on to flint and steel and ignition.
     */
    private Optional<Task> castPortal(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        var inventory = player.getInventory();
        if (ItemMoves.count(inventory, Items.LAVA_BUCKET) == 0) return lavaForCast(body);
        keptOrDropped(player);
        if (portalSite == null) {
            clearTriedFrom.clear();
            portalSite = choosePortalSite(player).orElse(null);
            if (portalSite == null) {
                // No site will do within three blocks of lava, and along a lava lake's shore none is found: a few steps up
                // into the rock over it instead, out of the lava's reach. In the live pair on 458d192 Echo, its lava in hand
                // at Y=-55, tunnelled 209 blocks of deepslate between lava lakes for a site, and its iron pickaxe wore out
                // (F-25c4z).
                if (lavaAtOrBelow(world, player.getBlockPos())) {
                    Optional<Task> up = climb(body, "Cast: up out of the lava's reach for the frame");
                    if (up.isPresent()) return up;
                }
                return tunnel(body, "Cast: look for room for the frame");
            }
        }
        PortalSite site = portalSite;
        // Clearing the site walks it to the stand, or beside a cell the stand does not show, as each cell needs: a walk
        // back to the stand first, asked for again on every step of a walk elsewhere, undid those (F-25c4aj).
        Optional<Task> clear = clearPortalSite(body, site, "Cast");
        if (clear.isPresent() || portalSite == null) return clear;
        int[][] order = {{0, 0}, {3, 0}, {1, 0}, {2, 0}, {0, 1}, {3, 1}, {0, 2}, {3, 2}, {0, 3}, {3, 3}, {0, 4}, {3, 4}, {1, 4}, {2, 4}};
        for (int[] at : order) {
            BlockPos cell = site.at(at[0], at[1]);
            boolean corner = (at[0] == 0 || at[0] == 3) && (at[1] == 0 || at[1] == 4);
            BlockState state = world.getBlockState(cell);
            if (corner ? !state.isReplaceable() : state.isOf(Blocks.OBSIDIAN)) continue;
            if (corner) return within(body, site, at[0], cell, () -> placeBlock(body, cell, "Cast: corner at " + cell.toShortString()));
            // A cast needs open air at the cell and above it; water left by the last cast drains in a moment. A top block's
            // water also needs the cell in front of it open: under rock, every line from below to that water otherwise
            // runs through the block once it hardens, and the cast is refused from every stand. In the live pair on
            // 64c298d Sol cast eight of its ten frame blocks at Y=-54 and was refused the top two for its last seven
            // minutes (F-25c4ai).
            for (BlockPos open : at[1] == 4 ? List.of(cell, cell.up(), site.front(at[0], 5)) : List.of(cell, cell.up())) {
                if (world.getBlockState(open).isAir()) continue;
                if (!world.getFluidState(open).isEmpty()) {
                    // Water left by the last cast drains in a moment; water that is still there after a while is no cast's, a
                    // source or a flow from elsewhere, and is filled in with a block of its own, which the clearing digs out
                    // after. Waited on without bound, on 707 Echo in E-40's iteration 30 (`e40a30r-63b97ac`) it stood "Cast:
                    // let the water drain" for five and a half minutes, one block of its frame cast (F-22c128).
                    long key = open.asLong();
                    if (drainCell != key || lastTick - drainLast > DRAIN_GAP) {
                        drainCell = key;
                        drainFrom = lastTick;
                    }
                    drainLast = lastTick;
                    // Once its bound has passed the cell is not waited on again: a step along the frame to fill it from would
                    // otherwise start the wait over.
                    if (drainTold != key && lastTick - drainFrom < DRAIN_WAIT) return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Cast: let the water drain"));
                    if (drainTold != key) {
                        drainTold = key;
                        String why = "the water at " + open.toShortString() + " has not drained in " + DRAIN_WAIT / 20 + " seconds; filling it in to dig it out";
                        KindredMod.LOGGER.info("{} cast: {}", player.getName().getString(), why);
                        event("Cast: " + why);
                    }
                    Optional<Task> fill = within(body, site, at[0], open, () -> placeBlock(body, open, "Cast: block the standing water at " + open.toShortString()));
                    if (fill.isPresent()) return fill;
                    // No block to fill it with, or none it can put there from here: the site is set aside, as one whose
                    // cell cannot be cleared is, and the plan chooses again, rather than wait on water that does not drain.
                    // (The plan gives the cast only with the frame's blocks in hand: with none left it gets more first.)
                    KindredMod.LOGGER.info("{} gives up the frame site at {}: the water at {} does not drain and no block can be put in it from here",
                            player.getName().getString(), site.origin().toShortString(), open.toShortString());
                    abandonedSites.add(siteKey(site));
                    clearTriedFrom.clear();
                    portalSite = null;
                    return Optional.empty();
                }
                if (clearableNow(body, open)) return Optional.of(clearAt(open, "Cast: clear " + open.toShortString()));
                // Out of reach from where it stands, back from the lava say: nearer the frame first, and only a block it
                // cannot dig from there gives the site up. In the live pair on 458d192 Echo, back from the lava with the
                // bucket for its seventh frame block, gave up the frame with six cast, the deepslate over the next out of
                // reach, and began another beside it (F-25c4y).
                if (eyeDistance(player, open) > REACH) {
                    Optional<Task> closer = stepCloser(body, site, at[0], open);
                    if (closer.isPresent()) return closer;
                }
                // Out of sight from here: from the stand first (F-25c4aj), then from the row in front, as the site's clearing
                // goes, before the frame is given up. Given up from its stand, with six of its ten obsidian cast: in E-40's
                // iteration 14 (`e40a14-80b7150`) on 31102026 Echo's next side cell needed the top corner over it open, the
                // corner's deepslate out of sight from the stand under the rock over it; it tried sites overlapping its own
                // obsidian after, and no portal was lit on the seed (F-25c4cn).
                return clearOrApproach(body, site, open, "Cast");
            }
            // The mould: a block behind the cell and behind the one above, faces the pours can be aimed at from the front. Judged
            // by the pour's own rule for a face (F-25c4dv), not by whether the cell can be walked through: in E-40's iteration 32
            // Sol's mould cell held a mineshaft rail (walkable, so taken for open, and no block goes in it), and Kindred's water
            // cell had only birch leaves round it (solid, so taken for a face, and a bucket waterlogs leaves): both refused "No
            // reachable face to pour against" from every spot, 14 and 21 times. What is neither a face nor room for one is cleared
            // first, as any cell is, its drop its own; what it may not clear is left, as before. On a side, the next cell's water
            // cell's mould too, while this cell is still open: once this one is cast, that mould cell is out of sight from the
            // floor, the line to it meeting this obsidian (the fixture staged a cell later failed so with every spot tried).
            boolean side = at[0] == 0 || at[0] == 3;
            List<BlockPos> backs = side && at[1] <= 2
                    ? List.of(cell.offset(site.toward()), cell.up().offset(site.toward()), cell.up(2).offset(site.toward()))
                    : List.of(cell.offset(site.toward()), cell.up().offset(site.toward()));
            for (int b = 0; b < backs.size(); b++) {
                BlockPos back = backs.get(b);
                if (NativeCastAction.pourFace(world, back, b >= 1)) continue;
                if (passable(world, back) && world.getBlockState(back).isReplaceable()) {
                    Optional<Task> mould = within(body, site, at[0], back, () -> placeBlock(body, back, "Cast: mould at " + back.toShortString()));
                    if (mould.isPresent()) {
                        // Said once a cell, at most once a second: the mould a cell ahead, put in while this cell is open (F-25c4dv).
                        if (b == 2 && mould.get().label().equals("Cast: mould at " + back.toShortString()) && lastTick - mouldAheadAt >= 20
                                && mouldAheadSaid.add(back.asLong())) {
                            mouldAheadAt = lastTick;
                            KindredMod.LOGGER.info("F-25c4dv-marker: {} moulds a cell ahead at {}: the next cell's water, while this cell is open",
                                    player.getName().getString(), back.toShortString());
                        }
                        return mould;
                    }
                    continue;
                }
                boolean water = b >= 1;
                Optional<Task> clearMould = within(body, site, at[0], back, () -> {
                    if (!clearableNow(body, back)) return Optional.empty();
                    if (mouldClearSaid.add(back.asLong())) {
                        KindredMod.LOGGER.info("F-25c4dv-marker: {} clears {} at {} for a mould: no face for the pour's {}", player.getName().getString(),
                                Registries.BLOCK.getId(world.getBlockState(back).getBlock()).getPath(), back.toShortString(), water ? "water" : "lava");
                    }
                    return Optional.of(clearAt(back, "Cast: clear " + back.toShortString() + " for a mould"));
                });
                if (clearMould.isPresent()) return clearMould;
            }
            backOnFloor(body, site);
            if (castFailedStands.contains(player.getBlockPos().asLong())) {
                Optional<Task> move = stepCloser(body, site, at[0], cell);
                if (move.isPresent()) return move;
            }
            // Poured only with its feet on the frame's floor, the stand's own level, as 331 of the 344 casts that took in
            // E-40's iteration 26 were. Back down at its lava from a refill, the cell was within reach by distance and no
            // face of it showed from below: 36 of the 58 "No reachable face to pour against" came from one to three under
            // the floor (Kindred on 707's second batch, three under, at 119, -50, -157) (F-25c4dm1).
            if (player.getBlockY() < site.origin().getY()) {
                Optional<Task> up = stepCloser(body, site, at[0], cell, FLOOR_STEP);
                return up.isPresent() ? up : backUp(body, site);
            }
            return within(body, site, at[0], cell, () -> Optional.of(new Task("native_cast", coords(cell, Map.of()), "Cast obsidian at " + cell.toShortString())));
        }
        return Optional.empty();
    }

    /** Mould cells cleared for being neither a face for the pour nor room for one, said once a cell (F-25c4dv). */
    private final Set<Long> mouldClearSaid = new java.util.HashSet<>();
    /** Moulds put in a cell ahead, said once a cell and at most once a second (F-25c4dv). */
    private final Set<Long> mouldAheadSaid = new java.util.HashSet<>();
    private long mouldAheadAt = Long.MIN_VALUE / 2;

    /** Spots the site's clearing could break nothing from, or was sent to, since it last broke a cell (F-25c4aj). */
    private final Set<Long> clearTriedFrom = new java.util.HashSet<>();
    /** Where the site's clearing last asked to be walked to: counted as tried once that walk has ended, not when asked for. */
    private BlockPos clearWalk;

    /**
     * Break {@code cell} if it can be broken from here. Else go where it may show: the site's stand, then the open cell of
     * the row in front nearest it, each once since the last cell it broke (a column walled in behind the stand's own row
     * shows from the row in front, F-25c4aj); and only then give the site up ({@code portalSite} becomes null). A place
     * counts as tried once it has been stood in or its walk has ended: the goal is asked for its next step on every look,
     * and asked while its last break was still finishing it used up the stand and the row in front unwalked, and gave the
     * site up (CI's full runs 301, 313 and 316; 3 of 8 alone).
     */
    private Optional<Task> clearOrApproach(NativePlayerBody body, PortalSite site, BlockPos cell, String label) {
        var player = body.entity();
        if (clearableNow(body, cell)) {
            clearTriedFrom.clear();
            return Optional.of(clearAt(cell, label + ": clear " + cell.toShortString()));
        }
        clearTriedFrom.add(player.getBlockPos().asLong());
        if (!clearTriedFrom.contains(site.stand().asLong())) {
            clearWalk = site.stand();
            return Optional.of(go(site.stand(), 0.3, false, label + ": stand in front of the frame site"));
        }
        var navigator = new NativeNavigator(player.getServerWorld());
        BlockPos spot = null;
        for (int across = 0; across <= 3; across++) {
            BlockPos open = site.front(across, 0);
            if (clearTriedFrom.contains(open.asLong()) || !navigator.standable(open) || blocked(open)) continue;
            if (Vec3d.ofBottomCenter(open).add(0, 1.62, 0).distanceTo(Vec3d.ofCenter(cell)) > REACH) continue;
            if (spot == null || open.getSquaredDistance(cell) < spot.getSquaredDistance(cell)) spot = open;
        }
        if (spot != null) {
            clearWalk = spot;
            return Optional.of(go(spot, 0.3, false, label + ": over to " + cell.toShortString()));
        }
        KindredMod.LOGGER.info("{} gives up the frame site at {}: cannot clear {} ({}); refused: {} from {}", player.getName().getString(),
                site.origin().toShortString(), cell.toShortString(), player.getServerWorld().getBlockState(cell), refusal(body, cell),
                player.getBlockPos().toShortString());
        abandonedSites.add(siteKey(site));
        clearTriedFrom.clear();
        portalSite = null;
        return Optional.empty();
    }

    /** Eye to block centre: the mould's top row, two blocks back and five up, is just inside it from the front row. */
    private static final double CAST_REACH = 4.4;

    /** Do {@code then} from where the player stands if {@code cell} is in reach, else step along the front row to a spot that is. */
    private Optional<Task> within(NativePlayerBody body, PortalSite site, int across, BlockPos cell, java.util.function.Supplier<Optional<Task>> then) {
        backOnFloor(body, site);
        // Its dig along the floor under way: on to its stand before any pour or mould. From inside its own tunnel the next
        // cell came within reach by distance with no face of it in sight, and three refused pours set the cast aside, the
        // goal climbing away (F-25c4bx2's staged runs).
        if (digAlong && site.origin().equals(digBackSite) && (body.entity().getBlockY() == site.origin().getY() || nearAbove(body.entity().getBlockPos(), site))) {
            Optional<Task> along = alongTheFloor(body, site);
            if (along.isPresent()) return along;
        }
        // At the floor's level off its stands, a pour already refused from where it stands: a stand it can walk to, else its
        // dig along, before the same pour again. Within reach of the next cell by distance and no face of it in sight, three
        // refused pours set the cast aside and it waited until its watchdog moved it (F-25c4bx2's corpus gate, run 1, e40a20's
        // 20261030 Kindred).
        BlockPos feet = body.entity().getBlockPos();
        if (feet.getY() == site.origin().getY() && castFailedStands.contains(feet.asLong()) && !stands(site).contains(feet)) {
            Optional<Task> closer = stepCloser(body, site, across, cell);
            if (closer.isPresent()) return closer;
            Optional<Task> along = backUp(body, site);
            if (along.isPresent()) return along;
        }
        Optional<Task> now = eyeDistance(body.entity(), cell) <= CAST_REACH + 0.3 ? then.get() : Optional.<Task>empty();
        if (now.isPresent()) return now;
        Optional<Task> closer = stepCloser(body, site, across, cell);
        return closer.isPresent() ? closer : backUp(body, site);
    }

    /** A step onto the frame's floor from under it, for a pour held until it stands there (F-25c4dm1). */
    static final String FLOOR_STEP = "Cast: step up to the frame's floor";
    /** Its own staircase back up to the frame's stand, when no walk leads there from under the floor (F-25c4dm1). */
    static final String DIG_BACK = "Cast: dig back up to the frame";
    /** A dig back that has gained it no height in this long is a failed one; the second gives the site up (F-25c4dm1). */
    private static final long DIG_BACK_TICKS = 600;
    private BlockPos digBackSite;
    private int digBackFailures, digBackBestY;
    private long digBackSince, digBackEmptyAt;
    private boolean digBackBegun;

    /**
     * Under the frame's floor with no stand it can walk to: its own staircase back up toward the stand, the core's
     * {@code Digger.toward} with the frame's cells and their mould kept, before anything gives up. In E-40's iteration 26
     * a refill's own dig down to the lava cut the stair it had walked up by, "Cast: step closer" found no walkable route
     * to the stands 3 to 7 above, and the goal fell to "no way on from here - Climb to find another way": Sol on 707's
     * second batch climbed from Y=-54 to 66 with its lava in hand and its frame half cast. Seven watchdog spells held it,
     * 21 minutes (F-25c4dm1). Two dig backs that gain no height, or find no cell to dig, give the site up as a site it
     * cannot clear is given up, so this cannot loop. Nothing on or over the floor: that is the walk's.
     */
    private Optional<Task> backUp(NativePlayerBody body, PortalSite site) {
        var player = body.entity();
        int y = player.getBlockY();
        if (!site.origin().equals(digBackSite)) {
            digBackSite = site.origin();
            digBackFailures = 0;
            digBackBestY = y;
            digBackSince = lastTick;
            digBackEmptyAt = Long.MIN_VALUE / 2;
            digBackBegun = false;
            digAlong = false;
            digAlongSaid = null;
        }
        // A few above the floor and near its stands: the same dig, down to the floor and along (F-25c4bx3). Further up or
        // further off, a walk's, as before.
        if (y > site.origin().getY() && !nearAbove(body.entity().getBlockPos(), site)) {
            backOnFloor(body, site);
            // Every stand refused and out of the dig's reach: the cast has nothing to give out from here. It asks for a move back
            // toward this site's stand now, begun early as a rescue's is, so its end leaves the watchdog's clock running; with a
            // move already under way, the watchdog's next move goes there instead (F-25c4bx4).
            strandedSite = site;
            castStrandedAt = lastTick;
            if (relocate == null) {
                goBackTo(site);
                relocateEarly = true;
            }
            return Optional.empty();
        }
        if (y >= site.origin().getY()) return alongTheFloor(body, site);
        if (y > digBackBestY) {
            digBackBestY = y;
            digBackSince = lastTick;
        } else if (lastTick - digBackSince > DIG_BACK_TICKS) {
            digBackFailures++;
            digBackSince = lastTick;
            event("its dig back up to the frame at " + site.origin().toShortString() + " gained nothing in " + DIG_BACK_TICKS + " ticks");
        }
        Optional<Task> dig = digBackFailures < 2 ? digger.toward(new Dig(body, frameCells(site)), cell(site.stand().down()), DIG_BACK) : Optional.empty();
        if (dig.isPresent()) {
            digBackBegun = true;
            return dig;
        }
        // No cell to dig from here: a failure, counted once a while, so that a tick or two of a step not yet settled does
        // not give the site up.
        if (digBackFailures < 2 && lastTick - digBackEmptyAt <= DIG_BACK_TICKS) return Optional.empty();
        digBackEmptyAt = lastTick;
        if (++digBackFailures < 2) return Optional.empty();
        KindredMod.LOGGER.info("{} gives up the frame site at {}: no way back up to it from {}", player.getName().getString(),
                site.origin().toShortString(), player.getBlockPos().toShortString());
        event("gives up the frame site at " + site.origin().toShortString() + ": no way back up to it");
        abandonedSites.add(siteKey(site));
        clearTriedFrom.clear();
        digBackSite = null;
        portalSite = null;
        return Optional.empty();
    }

    /** Its dig along the frame's floor to its stand, and its label (F-25c4bx2). */
    static final String DIG_ALONG = "Cast: dig along to the frame";
    private int digAlongBest;
    private boolean digAlong;
    private BlockPos digAlongSaid;

    /**
     * At the frame's floor's level with no stand it can walk to: along the floor to its stand, by the same dig as the dig back
     * up ({@code Digger.toward} to the block under {@code site.stand()}, the frame's cells and mould kept), with the same two
     * failures that give the site up (F-25c4bx2). In E-40 iteration 30, batch 1's 505 Kindred, its lava refilled and its dig
     * back up done, stood at the floor's level three to six blocks from its stands through rock: "Cast: step closer" was
     * refused to all five, nothing dug along, and the goal climbed away ("no way on from here - Climb to find another way").
     * Its progress is the distance across to its stand; two spells of {@link #DIG_BACK_TICKS} that get no nearer, or two
     * with no cell to dig, give the site up. Beside its stand, the stands are its to walk to again.
     */
    /** How far above the frame's floor, and across from its stand, its dig down to the stand begins (F-25c4bx3). */
    private static final int ABOVE_FLOOR = 4, ABOVE_ACROSS = 8;

    /** Above the frame's floor by no more than {@link #ABOVE_FLOOR}, within {@link #ABOVE_ACROSS} across of its stand (F-25c4bx3). */
    private static boolean nearAbove(BlockPos feet, PortalSite site) {
        int over = feet.getY() - site.origin().getY();
        BlockPos stand = site.stand();
        int flat = Math.max(Math.abs(feet.getX() - stand.getX()), Math.abs(feet.getZ() - stand.getZ()));
        return over > 0 && over <= ABOVE_FLOOR && flat <= ABOVE_ACROSS;
    }

    private Optional<Task> alongTheFloor(NativePlayerBody body, PortalSite site) {
        var player = body.entity();
        BlockPos feet = player.getBlockPos();
        BlockPos stand = site.stand();
        int flat = Math.max(Math.abs(feet.getX() - stand.getX()), Math.abs(feet.getZ() - stand.getZ()));
        // Above the floor (F-25c4bx3) its height over it counts as distance too, and it arrives only at the floor's level.
        int over = Math.max(0, feet.getY() - site.origin().getY());
        int across = flat + over;
        if (flat <= 1 && over == 0) {
            if (digAlong) {
                digAlong = false;
                for (BlockPos s : stands(site)) cellsAside.put(s.asLong(), lastTick);
                event("dug along to its frame's stand at " + stand.toShortString());
            }
            return Optional.empty();
        }
        if (!digAlong) {
            digAlong = true;
            digAlongBest = across;
            digBackSince = lastTick;
        }
        if (across < digAlongBest) {
            digAlongBest = across;
            digBackSince = lastTick;
        } else if (lastTick - digBackSince > DIG_BACK_TICKS) {
            digBackFailures++;
            digBackSince = lastTick;
            event("its dig along to the frame at " + site.origin().toShortString() + " got no nearer in " + DIG_BACK_TICKS + " ticks");
        }
        Optional<Task> dig = digBackFailures < 2 ? digger.toward(new Dig(body, frameCells(site)), cell(stand.down()), DIG_ALONG) : Optional.empty();
        if (dig.isPresent()) {
            // Said once a site, where the dig along begins.
            if (digAlongSaid == null) {
                digAlongSaid = feet;
                if (over > 0) {
                    KindredMod.LOGGER.info("F-25c4bx3-marker: {} at {}, {} above its frame's floor, no walk to a stand: digs down to its stand at {}",
                            player.getName().getString(), feet.toShortString(), over, stand.toShortString());
                } else {
                    KindredMod.LOGGER.info("F-25c4bx2-marker: {} at its frame's floor at {}, no walk to a stand: digs along to its stand at {}, {} across",
                            player.getName().getString(), feet.toShortString(), stand.toShortString(), across);
                }
            }
            return dig;
        }
        if (digBackFailures < 2 && lastTick - digBackEmptyAt <= DIG_BACK_TICKS) return Optional.empty();
        digBackEmptyAt = lastTick;
        if (++digBackFailures < 2) return Optional.empty();
        KindredMod.LOGGER.info("{} gives up the frame site at {}: no way along to it from {}", player.getName().getString(),
                site.origin().toShortString(), feet.toShortString());
        event("gives up the frame site at " + site.origin().toShortString() + ": no way along to it");
        abandonedSites.add(siteKey(site));
        clearTriedFrom.clear();
        digBackSite = null;
        digAlong = false;
        digAlongSaid = null;
        portalSite = null;
        return Optional.empty();
    }

    /**
     * Back on the frame's floor from a dig back: the stands its walks were refused to from under it are its to walk to
     * again, before it pours. Staged, its first pour from the top of its own staircase, off the stands, was refused for
     * no face, and with the stands still set aside it climbed away (F-25c4dm1).
     */
    private void backOnFloor(NativePlayerBody body, PortalSite site) {
        if (!digBackBegun || !site.origin().equals(digBackSite) || body.entity().getBlockY() < site.origin().getY()) return;
        for (BlockPos stand : stands(site)) cellsAside.put(stand.asLong(), lastTick);
        digBackBegun = false;
        event("back up on its frame's floor at " + body.entity().getBlockPos().toShortString());
    }

    /**
     * The frame's cells, the cells over them and the mould behind them, and the ground under its stands: a dig back up
     * never breaks into its own frame, nor the floor it will cast from. Staged, its staircase stepped under the row in
     * front of the frame and dug out those stands' floor (F-25c4dm1).
     */
    private static Set<Long> frameCells(PortalSite site) {
        var keep = new java.util.HashSet<Long>();
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 5; up++) {
            BlockPos at = site.at(across, up);
            keep.add(at.asLong());
            keep.add(at.offset(site.toward()).asLong());
        }
        for (BlockPos stand : stands(site)) keep.add(stand.down().asLong());
        return keep;
    }

    /** The row in front of the frame and the row behind it, where its pours are made from (as {@link #stepCloser}). */
    private static List<BlockPos> stands(PortalSite site) {
        var stands = new java.util.ArrayList<BlockPos>();
        for (int across = 0; across <= 3; across++) {
            stands.add(site.front(across, 0));
            stands.add(site.front(across, 0).offset(site.toward().getOpposite()));
        }
        return stands;
    }

    /** A step to another spot on the front row (or the stand) from which {@code cell} is in reach. */
    private Optional<Task> stepCloser(NativePlayerBody body, PortalSite site, int across, BlockPos cell) {
        return stepCloser(body, site, across, cell, "Cast: step closer");
    }

    private Optional<Task> stepCloser(NativePlayerBody body, PortalSite site, int across, BlockPos cell, String label) {
        var player = body.entity();
        var navigator = new NativeNavigator(player.getServerWorld());
        // The front row first, then the row behind it, from which the upper cells' faces show past the frame below.
        var stands = new java.util.ArrayList<BlockPos>();
        for (int a : new int[]{Math.clamp(across, 0, 3), 1, 2, 0, 3}) stands.add(site.front(a, 0));
        for (int a : new int[]{Math.clamp(across, 0, 3), 1, 2, 0, 3}) stands.add(site.front(a, 0).offset(site.toward().getOpposite()));
        for (BlockPos stand : stands) {
            if (stand.equals(player.getBlockPos()) || castFailedStands.contains(stand.asLong()) || !navigator.standable(stand) || blocked(stand)) continue;
            if (Vec3d.ofBottomCenter(stand).add(0, 1.62, 0).distanceTo(Vec3d.ofCenter(cell)) > CAST_REACH) continue;
            return Optional.of(go(stand, 0.3, false, label));
        }
        return Optional.empty();
    }

    private static Item cornerItem(NativePlayerBody body) {
        var inventory = body.entity().getInventory();
        for (Item item : List.of(Items.COBBLESTONE, Items.COBBLED_DEEPSLATE, Items.STONE, Items.DIRT, Items.NETHERRACK)) {
            for (int s = 0; s < 36; s++) if (inventory.getStack(s).isOf(item)) return item;
        }
        return null;
    }

    static int hotbarSlot(NativePlayerBody body, Item item) {
        var inventory = body.entity().getInventory();
        for (int s = 0; s < 9; s++) if (inventory.getStack(s).isOf(item)) return s;
        return -1;
    }

    static int slotOf(NativePlayerBody body, Item item) {
        var inventory = body.entity().getInventory();
        for (int s = 0; s < 36; s++) if (inventory.getStack(s).isOf(item)) return s;
        return -1;
    }

    /** Where a site search last found no room, so it is not repeated every tick from the same spot. */
    private BlockPos noSiteFrom;

    /** Nodes a walk to a frame site's stand may search, from within a few blocks of it. */
    private static final int SITE_ROUTE_NODES = 600;

    /**
     * A frame site in front of where the player stands, or else in front of the nearest open spot within a few
     * blocks that has room and that it can walk to, as a player steps aside to find a clear patch of ground.
     */
    private Optional<PortalSite> choosePortalSite(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        var navigator = new NativeNavigator(world);
        BlockPos feet = player.getBlockPos();
        if (feet.equals(noSiteFrom)) return Optional.empty();
        // Never a site over its own cast: in front of it, in its opening or over its top. The same frame found again, its own
        // obsidian in its frame's cells and nowhere else, first. In E-40's iteration 31 the five "cannot clear (obsidian)"
        // give-ups were each its own cast, in the front row of a site chosen one row back from the frame it was building; on
        // 606 Kindred cast 26 obsidian for one portal (F-25c4du, F-25c4du1).
        Set<Long> own = ownObsidian(world);
        // Obsidian it holds no tool to harvest is no cell to clear either, its own or not: the campaign keeps no frame across a
        // restart, so this holds where its memory of its frames does not.
        boolean noObsidianTool = !harvestsObsidian(player);
        boolean sayNow = lastTick - siteMarkerAt >= 20;
        if (!own.isEmpty()) {
            Optional<PortalSite> again = siteSearch(world, navigator, feet,
                    s -> !abandonedSites.contains(siteKey(s)) && !overOwn(s, own) && sameFrame(s, own));
            if (again.isPresent()) {
                if (sayNow) {
                    siteMarkerAt = lastTick;
                    KindredMod.LOGGER.info("F-25c4du1-marker: {} takes up its own frame again at {} facing {}", player.getName().getString(),
                            again.get().origin().toShortString(), again.get().toward());
                }
                held(again.get());
                return again;
            }
        }
        int[] passedOver = {0};
        Optional<PortalSite> site = siteSearch(world, navigator, feet, s -> {
            if (abandonedSites.contains(siteKey(s))) return false;
            if (!own.isEmpty() && overOwn(s, own) || noObsidianTool && overObsidian(world, s)) {
                passedOver[0]++;
                return false;
            }
            return true;
        });
        if (passedOver[0] > 0 && sayNow) {
            siteMarkerAt = lastTick;
            KindredMod.LOGGER.info("F-25c4du1-marker: {} at {} passes over {} frame site(s) on its own obsidian or obsidian it cannot harvest; {}", player.getName().getString(),
                    feet.toShortString(), passedOver[0], site.map(s -> "takes the one at " + s.origin().toShortString() + " facing " + s.toward()).orElse("none taken"));
        }
        site.ifPresent(this::held);
        if (site.isEmpty()) noSiteFrom = feet;
        return site;
    }

    /** The search of {@link #choosePortalSite}: a site within six of its feet, wanted, and one it can walk to. */
    private Optional<PortalSite> siteSearch(ServerWorld world, NativeNavigator navigator, BlockPos feet, Predicate<PortalSite> wanted) {
        for (int r = 0; r <= 6; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                for (int dy : r == 0 ? new int[]{0} : new int[]{0, 1, -1}) {
                    BlockPos stand = feet.add(dx, dy, dz);
                    if (r > 0 && blocked(stand)) continue;
                    Optional<PortalSite> site = portalSiteFrom(world, navigator, stand, wanted);
                    // Ground past a wall or across a drop is no site: in a full suite run the cast fixture chose one on
                    // the far side of its own wall, and its walks there failed until the watchdog moved it on.
                    if (site.isPresent() && (r == 0 || navigator.find(feet, stand, stand::equals, SITE_ROUTE_NODES, 12).complete())) return site;
                }
            }
        }
        return Optional.empty();
    }

    /** Frames it has held, the last few dozen: the obsidian in their frame's cells is its own cast or placing (F-25c4du1). */
    private final java.util.ArrayDeque<PortalSite> heldFrames = new java.util.ArrayDeque<>();
    /** The frame whose walk to its stand was refused, decided on its next cast step (F-25c4du1). */
    private PortalSite standRefused;
    /** Frames kept after a refused walk to their stand, said once a frame (F-25c4du1). */
    private final Set<Long> keptSaid = new java.util.HashSet<>();
    /** When a site choice's marker was last said: at most once a second (F-25c4du1). */
    private long siteMarkerAt = Long.MIN_VALUE / 2;

    /** Whether anything it carries harvests obsidian: a diamond pickaxe or better (F-25c4du1). */
    private static boolean harvestsObsidian(ServerPlayerEntity player) {
        var state = Blocks.OBSIDIAN.getDefaultState();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) if (inventory.getStack(slot).isSuitableFor(state)) return true;
        return false;
    }

    /** Whether a site's cast or clearing would need obsidian gone: in its row in front, its opening, or over its top (F-25c4du1). */
    private static boolean overObsidian(ServerWorld world, PortalSite site) {
        for (int across = 0; across <= 3; across++) {
            for (int up = 0; up <= 5; up++) if (world.getBlockState(site.front(across, up)).isOf(Blocks.OBSIDIAN)) return true;
            if (world.getBlockState(site.at(across, 5)).isOf(Blocks.OBSIDIAN)) return true;
        }
        for (int across = 1; across <= 2; across++) for (int up = 1; up <= 3; up++) if (world.getBlockState(site.at(across, up)).isOf(Blocks.OBSIDIAN)) return true;
        return false;
    }

    private void held(PortalSite site) {
        if (site == null || heldFrames.contains(site)) return;
        if (heldFrames.size() >= 32) heldFrames.removeFirst();
        heldFrames.addLast(site);
    }

    /** The obsidian standing in the frame cells of frames it has held: its own (F-25c4du1). */
    private Set<Long> ownObsidian(ServerWorld world) {
        Set<Long> own = new java.util.HashSet<>();
        for (PortalSite frame : heldFrames) {
            for (int across = 0; across <= 3; across++) for (int up = 0; up <= 4; up++) {
                boolean edge = across == 0 || across == 3 || up == 0 || up == 4;
                boolean corner = (across == 0 || across == 3) && (up == 0 || up == 4);
                BlockPos cell = frame.at(across, up);
                if (edge && !corner && world.getBlockState(cell).isOf(Blocks.OBSIDIAN)) own.add(cell.asLong());
            }
        }
        return own;
    }

    /** Whether a site's cast or clearing would need a cell of its own obsidian gone: its row in front, its opening, or over its top. */
    private static boolean overOwn(PortalSite site, Set<Long> own) {
        for (int across = 0; across <= 3; across++) {
            for (int up = 0; up <= 5; up++) if (own.contains(site.front(across, up).asLong())) return true;
            if (own.contains(site.at(across, 5).asLong())) return true;
        }
        for (int across = 1; across <= 2; across++) for (int up = 1; up <= 3; up++) if (own.contains(site.at(across, up).asLong())) return true;
        return false;
    }

    /** Whether a site's frame cells hold some of its own obsidian: the same frame, found again. */
    private static boolean sameFrame(PortalSite site, Set<Long> own) {
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 4; up++) {
            boolean edge = across == 0 || across == 3 || up == 0 || up == 4;
            boolean corner = (across == 0 || across == 3) && (up == 0 || up == 4);
            if (edge && !corner && own.contains(site.at(across, up).asLong())) return true;
        }
        return false;
    }

    /**
     * The cast's walk to its stand refused: a frame with its own obsidian cast is kept, its stand counted as tried, so its
     * clearing goes on from the row in front and gives the site up, with its reason, only when nothing clears from there. One
     * with none is chosen again, as before. On 606's second batch in E-40's iteration 31 Kindred's frame, 8 of 10 cast, was
     * dropped this way with no line, and the next site, one row back, given up for that obsidian (F-25c4du1).
     */
    private void keptOrDropped(ServerPlayerEntity player) {
        PortalSite refused = standRefused;
        standRefused = null;
        if (refused == null || refused != portalSite) return;
        int cast = frameObsidian(player.getServerWorld(), refused);
        if (cast == 0) {
            portalSite = null;
            return;
        }
        clearTriedFrom.add(refused.stand().asLong());
        if (keptSaid.add(siteKey(refused))) {
            KindredMod.LOGGER.info("F-25c4du1-marker: {} keeps its frame site at {}, {} of its obsidian cast there: its walk to the stand at {} was refused",
                    player.getName().getString(), refused.origin().toShortString(), cast, refused.stand().toShortString());
        }
    }

    /** Why a cell is not cleared from where it stands, in a word and its detail: rule, tier, reach or sight (F-25c4du1). */
    private String refusal(NativePlayerBody body, BlockPos cell) {
        var player = body.entity();
        String rule = RoamingEdits.breakDenial(player, cell, policy, false);
        if (rule != null) return "rule (" + rule + ")";
        if (NativeBreakAction.bestTool(body, player.getServerWorld().getBlockState(cell)) == -2) return "tier (nothing it holds harvests it)";
        double distance = eyeDistance(player, cell);
        if (distance > REACH) return "reach (" + String.format(java.util.Locale.ROOT, "%.1f", distance) + " from its eyes)";
        if (!body.miningEligible(cell)) return "sight (no face of it in view)";
        return "none found (it reads as clearable)";
    }

    /** Sites given up because a cell could not be cleared; never chosen again in this run. */
    private final Set<Long> abandonedSites = new java.util.HashSet<>();

    private static long siteKey(PortalSite site) {
        return site.origin().asLong() * 4 + site.toward().getHorizontal();
    }

    /**
     * Lava within three blocks of the frame, the row in front of it or the stand: water poured while casting would run
     * into it and harden the pool, and the player works with its back to it. Players build away from lava too. Three
     * below as well, as {@code lavaAtOrBelow} counts it: looking two below, a site two blocks up over a lava lake's level
     * was taken while the climb still counted itself in the lava's reach (F-25c4z's fixture, 0 of 3 on `124c501`).
     */
    private static boolean lavaNear(ServerWorld world, PortalSite site) {
        BlockPos a = site.at(0, 0), b = site.at(3, 0), c = site.stand();
        int minX = Math.min(Math.min(a.getX(), b.getX()), c.getX()) - 3, maxX = Math.max(Math.max(a.getX(), b.getX()), c.getX()) + 3;
        int minZ = Math.min(Math.min(a.getZ(), b.getZ()), c.getZ()) - 3, maxZ = Math.max(Math.max(a.getZ(), b.getZ()), c.getZ()) + 3;
        for (BlockPos pos : BlockPos.iterate(minX, a.getY() - 3, minZ, maxX, a.getY() + 5, maxZ)) {
            if (world.getFluidState(pos).isIn(FluidTags.LAVA)) return true;
        }
        return false;
    }

    private static Optional<PortalSite> portalSiteFrom(ServerWorld world, NativeNavigator navigator, BlockPos stand,
                                                      Predicate<PortalSite> wanted) {
        Vec3d eye = Vec3d.ofBottomCenter(stand).add(0, 1.62, 0);
        for (int distance = 2; distance <= 2; distance++) {
            for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                Direction along = facing.rotateYClockwise();
                BlockPos origin = stand.offset(facing, distance).offset(along.getOpposite(), 1);
                boolean ok = navigator.standable(stand);
                for (int across = 0; across <= 3 && ok; across++) {
                    BlockPos ground = origin.offset(along, across).down();
                    if (world.getBlockState(ground).getCollisionShape(world, ground).isEmpty()) ok = false;
                    for (int up = 0; up <= 4 && ok; up++) {
                        BlockPos cell = origin.offset(along, across).up(up);
                        var state = world.getBlockState(cell);
                        if (!world.getFluidState(cell).isEmpty() || state.hasBlockEntity() || state.getHardness(world, cell) < 0) ok = false;
                        else if (eye.distanceTo(Vec3d.ofCenter(cell)) > 4.4) ok = false;
                    }
                }
                for (int across = 0; across <= 3 && ok; across++) {
                    for (int up = 0; up <= 4 && ok; up++) {
                        BlockPos cell = origin.offset(along, across).up(up).offset(facing.getOpposite());
                        if (!world.getFluidState(cell).isEmpty() || world.getBlockState(cell).hasBlockEntity()) ok = false;
                    }
                }
                PortalSite site = new PortalSite(origin.toImmutable(), along, facing, stand.toImmutable());
                if (ok && wanted.test(site) && !lavaNear(world, site)) return Optional.of(site);
            }
        }
        return Optional.empty();
    }

    private static int frameObsidian(ServerWorld world, PortalSite site) {
        int placed = 0;
        for (int up = 0; up <= 4; up++) {
            for (int across = 0; across <= 3; across++) {
                boolean frame = across == 0 || across == 3 || up == 0 || up == 4;
                boolean corner = (across == 0 || across == 3) && (up == 0 || up == 4);
                if (frame && !corner && world.getBlockState(site.at(across, up)).isOf(Blocks.OBSIDIAN)) placed++;
            }
        }
        return placed;
    }

    private static int frameCorners(ServerWorld world, PortalSite site) {
        int placed = 0;
        for (int[] corner : new int[][]{{0, 0}, {3, 0}, {0, 4}, {3, 4}}) {
            if (!world.getBlockState(site.at(corner[0], corner[1])).isReplaceable()) placed++;
        }
        return placed;
    }

    private static boolean portalComplete(ServerWorld world, PortalSite site) {
        for (int up = 0; up <= 4; up++) {
            for (int across = 0; across <= 3; across++) {
                boolean frame = across == 0 || across == 3 || up == 0 || up == 4;
                boolean corner = (across == 0 || across == 3) && (up == 0 || up == 4);
                if (frame && !corner && !world.getBlockState(site.at(across, up)).isOf(Blocks.OBSIDIAN)) return false;
            }
        }
        return true;
    }

    private Optional<Task> ignite(NativePlayerBody body) {
        if (portalSite == null) return Optional.empty();
        int slot = hotbarSlot(body, Items.FLINT_AND_STEEL);
        if (slot < 0) {
            int anywhere = slotOf(body, Items.FLINT_AND_STEEL);
            return anywhere < 0 ? Optional.empty() : Optional.of(swapToHotbar(body, anywhere, "Portal: ready flint and steel"));
        }
        BlockPos base = portalSite.at(1, 0);
        // Out of reach of the frame's opening, as after a walk away for flint: back to the frame's stand first. On 505 in
        // E-40's iteration 4 (`e40a4-c237a6e`) Sol cast its frame, walked off to gravel for flint, made its flint and steel
        // there, and tried to light the portal from where it stood, 192 times refused as out of reach (F-25c4bh). Not a
        // "Portal" walk: one of those that fails gives up the site, and this frame is already standing.
        var world = body.entity().getServerWorld();
        BlockPos opening = world.getBlockState(base).isOf(Blocks.OBSIDIAN) ? base.up() : base;
        if (body.entity().getEyePos().squaredDistanceTo(Vec3d.ofCenter(opening)) > 4.5 * 4.5) {
            // No walk back there from here, as from a pocket the gravel it dug for flint lifted it into: it digs its way
            // back, a staircase to the stand's level and a tunnel along it, as it digs toward lava it cannot walk to. On
            // 404 in E-40's iteration 11 (`e40a11-744c636`) Kindred, three blocks over the tunnel it came along, was
            // refused the walk back 189 times and never lit its frame (F-25c4by).
            BlockPos stand = portalSite.stand();
            if (blocked(stand) || unreachable(stand)) {
                Optional<Task> back = digToward(body, stand.down(), "Back to its portal frame: dig the way");
                if (back.isPresent()) return back;
            }
            return Optional.of(go(stand, 0.5, false, "Back to its portal frame to light it"));
        }
        // Something in the opening, as gravel that came down into it while it dug for flint beside the frame: a portal
        // will not light there, so the opening is cleared first, as the site's clearing would (the stand, then the row in
        // front). On 31102026 in E-40's iteration 15 (`e40a15-dbf4e5c`) Kindred's finished frame had two gravel in its
        // opening's bottom row; every try to light it was refused as obstructed, and it walked back to the frame 604
        // times with no portal lit (F-25c4co). Not a "Portal" walk, for the same reason as the walk back. A liquid there is
        // left: it is not dug, and water from the cast drains.
        for (int up = 1; up <= 3; up++) {
            for (int across = 1; across <= 2; across++) {
                BlockPos cell = portalSite.at(across, up);
                BlockState state = world.getBlockState(cell);
                if (state.isAir() || state.isIn(BlockTags.FIRE) || state.isOf(Blocks.NETHER_PORTAL) || !world.getFluidState(cell).isEmpty()) continue;
                return clearOrApproach(body, portalSite, cell, "Light");
            }
        }
        return Optional.of(new Task("native_ignite_portal", coords(base, Map.of("slot", String.valueOf(slot))), "Portal: light it"));
    }

    // ------------------------------------------------------------------ defense

    /**
     * A hostile mob that is after this player and in sight is dealt with before work continues: close in and
     * strike, as a player with a weapon would rather than keep mining while a skeleton shoots. Creepers are left
     * to the runtime's retreat, and a badly hurt player leaves it to the tactical retreat too.
     */
    private Optional<Task> defend(NativePlayerBody body) {
        var player = body.entity();
        // A shooter with a clear line of fire that cannot be fought now (too hurt, or out of reach last time): get
        // out of its line of fire behind an owned block, as a player ducks behind cover.
        MobEntity shooter = shooter(player);
        // A mob on foot already in reach is past any block put up: no cover is taken while one is (in the first of B7's
        // second pairs, five of nine deaths were a zombie's or a spider's while the player held a block for cover from a
        // skeleton or a witch, or after a way off failed).
        MobEntity close = onFootInReach(player, mob -> !leftAlone(player, mob));
        if (shooter != null && close == null && (player.getHealth() < 6 || ignoredFoes.getOrDefault(shooter.getUuid(), Long.MIN_VALUE) >= lastTick)) {
            Optional<Task> cover = cover(body, shooter);
            if (cover.isPresent()) return cover;
        }
        // A creeper comes first even when badly hurt: a general back-off averages away from every mob and can walk
        // past it, and only the creeper's own escape outranks the runtime's one-block retreat.
        CreeperEntity creeper = creeperAfter(player);
        if (creeper != null) {
            // Armed and healthy: hit and run, which keeps it from getting close enough to light. Otherwise get away.
            foe = creeper.getUuid(); // A fight that fails leaves it alone for a while, as with any foe.
            foeUntil = lastTick;
            Task strike = strike(player, creeper, "Fight creeper");
            // A shield in the off hand stops the blast, so a shielded player takes a creeper on with less health to
            // spare, and faces one whose fuse is already burning close by rather than run, however hurt it is.
            boolean shield = player.getOffHandStack().isOf(Items.SHIELD);
            if (shield && creeper.getFuseSpeed() > 0 && player.distanceTo(creeper) < 6) return Optional.of(new Task("native_fight", strike.args(), strike.label()));
            // Left alone, and its work has brought it close or its fuse is lit: away from it, not the same fight again (F-25c4er).
            if (leftAlone(player, creeper) && lastTick >= runFailedUntil) return Optional.of(stepAway(player, creeper));
            float nerve = shield ? 6 : 10;
            if (strike.args().containsKey("slot") && player.getHealth() >= nerve) return Optional.of(new Task("native_fight", strike.args(), strike.label()));
            if (lastTick >= runFailedUntil) return Optional.of(runFrom(player, creeper));
            // Nowhere to run (a pit, a dead end): wall it off, and failing that, knock it back with whatever is in hand.
            Optional<Task> wall = cover(body, creeper);
            return wall.isPresent() ? wall : Optional.of(new Task("native_fight", strike.args(), strike.label()));
        }
        // A creeper's fuse heard close by with none in sight (E-71f1a): round a corner, past a pillar, a block above or
        // below, where the line of sight above finds none. The same run, away from the way it was heard: no more than the
        // sound tells (its kind, its eighth of a turn, near), never where the creeper is.
        if (hissHeard() && lastTick >= runFailedUntil) {
            if (hissSaid != hissHeardTick) {
                hissSaid = hissHeardTick;
                KindredMod.LOGGER.info("{} heard a hiss {}, near, none in sight: runs (E-71f1a)", player.getName().getString(),
                        hissBearing.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '));
            }
            return Optional.of(runFrom(player, new Vec3d(-hissDx, 0, -hissDz)));
        }
        // A hoglin after it is left where it can be (E-07e): it hits as hard as an iron sword and tosses a player
        // sideways, which threw staged run 9 into the lava at a fortress's foot. Two blocks up its own blocks the hoglin
        // cannot reach it (vanilla's attack box grows sideways, never up, and a hoglin stands 1.4 high), and it gives up
        // a target it cannot reach. Only with no way up is it fought. Gold armour calms piglins, not hoglins.
        net.minecraft.entity.mob.MobEntity hoglin = hoglinAfter(player);
        boolean targeted = hoglin != null;
        // Up out of one's reach, it stays up while a hoglin is near and sees it: hoglins wander close by rather than
        // leave, and one came straight back for the player that climbed down beside it (the fixture, at first).
        if (hoglin == null && treedSince >= 0 && lastTick < treedSince + TREED_GIVE_UP) hoglin = hoglinNear(player);
        if (hoglin == null) {
            if (treedSince >= 0) treedOver(player);
            treedSince = -1;
        }
        if (hoglin != null && outOfReach(player, hoglin)) {
            if (treedSince < 0) {
                treedSince = lastTick;
                treedWaits = treedStrikes = 0;
                treedNextNote = lastTick + TREED_GIVE_UP;
                KindredMod.LOGGER.info("{} treed spell at {} in {}: {}", player.getName().getString(), player.getBlockPos().toShortString(),
                        player.getServerWorld().getRegistryKey().getValue().getPath(), treedSeen(player, hoglin, targeted));
            } else if (lastTick >= treedNextNote) {
                // A spell still on: noted at TREED_GIVE_UP and every ten minutes after, so one that never ends shows.
                treedNextNote = lastTick + 12000;
                KindredMod.LOGGER.info("{} treed spell at {} still on after {} ticks, {} wait decision(s), {} strike(s): {}", player.getName().getString(),
                        player.getBlockPos().toShortString(), lastTick - treedSince, treedWaits, treedStrikes, treedSeen(player, hoglin, targeted));
            }
            treedLast = treedSeen(player, hoglin, targeted);
            // Kept up there a good while with it in reach below: it is struck from up there, where it cannot strike
            // back. The one time a hoglin is fought by choice, and with no risk.
            if (lastTick - treedSince >= TREED_TICKS && armed(player) && player.squaredDistanceTo(hoglin) <= 3.0 * 3.0) {
                treedStrikes++;
                return Optional.of(strike(player, hoglin, OUT_OF_REACH + ": strike it from above"));
            }
            // Up TREED_GIVE_UP with one after it that keeps its distance, out of strike reach: it goes on with its work, as
            // it does once none is after it, and leaves that one be as long again unless it closes in (HOGLIN_CLOSE), when
            // it is fought or got away from as any other. In e40c5 one watching from afar held 31102026 Echo up some 109 of
            // its 161 Nether minutes, the last 273 waits to the run's end (F-25c6f).
            if (targeted && lastTick - treedSince >= TREED_GIVE_UP) {
                KindredMod.LOGGER.info("{} treed spell given up at {} after {} ticks with the hoglin still after it: {}; going on (F-25c6f)",
                        player.getName().getString(), player.getBlockPos().toShortString(), lastTick - treedSince, treedSeen(player, hoglin, true));
                ignoredFoes.put(hoglin.getUuid(), lastTick + TREED_GIVE_UP);
                treedOver(player);
                treedSince = -1;
                hoglin = null;
            } else {
                treedWaits++;
                return Optional.of(new Task("native_wait", Map.of("seconds", "2"), OUT_OF_REACH + ": wait it out"));
            }
        }
        // Up only with time to get there: a hoglin already on it tosses a player off a pillar half built (it killed the
        // fixture's player once that way, never fighting back). Then it has to be fought.
        if (hoglin != null && player.squaredDistanceTo(hoglin) > HOGLIN_CLOSE * HOGLIN_CLOSE && player.hurtTime == 0) {
            Optional<Task> up = outOfReach(body, hoglin);
            if (up.isPresent()) return up;
        }
        // Too hurt to fight it, as with any fight: below six, the hoglin neither all but finished nor within HOGLIN_CLOSE
        // (cornered()), it is got out of reach of, struck or not. Never backed off from: it tosses a player that turns its
        // back. Before, a player struck by it was given the fight at any health, and the fight broken off below six on the
        // next tick: in e40c6 on 202 Sol, at three health, 26 fights given and broken off in two seconds until it killed the
        // player (F-25c6i).
        if (hoglin != null && tooHurtToFight(player)) {
            Optional<Task> up = outOfReach(body, hoglin);
            if (up.isPresent()) return up;
        }
        if (hoglin != null) {
            foe = hoglin.getUuid();
            foeUntil = lastTick + 100;
            Task strike = strike(player, hoglin, "Fight " + Registries.ENTITY_TYPE.getId(hoglin.getType()).getPath());
            return Optional.of(new Task("native_fight", strike.args(), strike.label()));
        }
        // Badly hurt with a mob on foot in reach that two swings will kill: finish it. Turning away from it is
        // worse: a zombie keeps pace with a player walking off and strikes its back (the tunnel fixture's zombie
        // killed a player with an iron sword that turned to back off at five health).
        // A foe the last swing knocked a few steps back is still the fight, as the running fight itself counts it.
        MobEntity last = player.getHealth() < 6 ? finishable(player, foe != null && lastTick < foeUntil ? 5.0 : 3.0) : null;
        if (last != null) {
            foe = last.getUuid();
            foeUntil = lastTick + 100;
            Task strike = strike(player, last, "Fight " + Registries.ENTITY_TYPE.getId(last.getType()).getPath());
            return Optional.of(new Task("native_fight", strike.args(), strike.label()));
        }
        // Two or more after it down a passage in the dark, none in reach yet: seal it, rather than meet them one by one.
        Optional<Task> seal = sealPassage(body, close);
        if (seal.isPresent()) return seal;
        // Too hurt, or outnumbered and already hurt: get some distance first, rather than take them on one by one in the
        // dark. Cover only from none in reach; with no way off from one that is, it is fought.
        // Not from a mob on foot in reach once backing off from it has gained nothing: that one is fought (A1).
        // One close behind it counts as well as one in reach: it strikes again at the end of each walk (the staged second
        // zombie's player backed off four times so, two of them already gainless, and was killed backing off).
        boolean gainless = heldToFight(player);
        // Held so with no weapon and no mob on foot in reach yet (F-25c4ee (a)): in e40c12 #8 the player fought a spider
        // 5.5 off with gravel at 1.0 health once its back-off had failed, and was shot by the skeleton. The ways it has
        // without the hold come first (cover from a shooter, a back-off, cover from the nearest hunter, a pinched hold),
        // each at most once a hold; with every way spent it fights, as the hold means. Armed, or with one in reach, as before.
        boolean unarmedHeld = gainless && UnarmedHold.applies(true, armed(player), close != null);
        if (unarmedHeld) {
            unarmedEntered(player, "defend");
            Optional<Task> away = shooter == null ? Optional.empty() : cover(body, shooter).filter(step -> unarmedWay(player, step, "cover from the shooter"));
            if (away.isEmpty()) away = backOff(player).filter(step -> unarmedWay(player, step, "back-off"));
            if (away.isEmpty()) away = coverFromAnyHunter(body).filter(step -> unarmedWay(player, step, "cover from any hunter"));
            if (away.isEmpty()) away = holdPinched(player).filter(step -> unarmedWay(player, step, "pinched hold"));
            if (away.isPresent()) return away;
            if (unarmedHold.first(lastTick, backOffGainlessUntil, SPENT)) {
                KindredMod.LOGGER.info("F-25c4ee: {} unarmed and held at {} health: every way spent, it fights",
                        player.getName().getString(), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()));
            }
        }
        if (!gainless && (player.getHealth() < 6 || player.getHealth() < 14 && hunters(player) >= 3)) {
            Optional<Task> away = backOff(player).or(() -> close == null ? coverFromHunters(body) : Optional.empty());
            if (away.isEmpty() && close == null) away = holdPinched(player);
            if (away.isPresent() || close == null) return away;
        }
        // No weapon in hand (just respawned, say): a fist fight with a zombie or a skeleton is lost, so keep away, as
        // a player with nothing does. Something that has closed right in is still struck below.
        if (!armed(player) && !unarmedHeld) {
            boolean closeIn = close != null || threats(player).stream().anyMatch(mob -> player.squaredDistanceTo(mob) < 2.5 * 2.5);
            // Walking away from a skeleton stays in its line of fire; a block between them does not.
            Optional<Task> away = closeIn || shooter == null ? Optional.empty() : cover(body, shooter);
            if (away.isEmpty() && !closeIn) away = backOff(player);
            if (away.isPresent()) return away;
        }
        var threats = threats(player);
        MobEntity nearest = close != null ? close : threats.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
        if (nearest == null) nearest = rememberedFoe(player);
        // Below six health threats() is empty by design; held from backing off, the one close behind it is still the fight.
        if (nearest == null && gainless) nearest = nearestHunterOnFoot(player, 4);
        if (nearest == null) return Optional.empty();
        // A skeleton that steps behind cover is still out there: keep after it for a few seconds.
        foe = nearest.getUuid();
        foeUntil = lastTick + 100;
        String name = Registries.ENTITY_TYPE.getId(nearest.getType()).getPath();
        // Underground in a passage, a mob on foot is met where the player stands, as players hold a tunnel mouth,
        // rather than chased out into the open cave; for ten seconds at most, in case it never comes.
        boolean passage = underground(player) && player.getBlockPos().equals(snug);
        if (passage && !Threats.ranged(nearest) && player.distanceTo(nearest) > 3.0) {
            if (holdingSince < 0) holdingSince = lastTick;
            if (lastTick - holdingSince < 200) {
                return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Hold the passage against " + name));
            }
        } else {
            holdingSince = -1;
        }
        Task strike = strike(player, nearest, "Fight " + name);
        return Optional.of(new Task("native_fight", strike.args(), strike.label()));
    }

    static final String HOLD_AGAINST = "Hold against";
    /** How long one spell of holds may run (five seconds) before it falls through to what was done before (F-22c104a1). */
    static final long PINCH_HOLD_CAP = 100;
    /** A gap this long between holds ends a spell of them. */
    static final long PINCH_SPELL_GAP = 40;
    private long pinchSince = Long.MIN_VALUE, pinchLast = Long.MIN_VALUE;
    private boolean pinchCapTold;

    /**
     * Pinched on one line by mobs on foot, one each side, none yet in reach: their steps away cancel and no back-off is
     * given. It holds where it stands, its weapon in hand, until one comes into reach and is fought; before, with nothing
     * given, the goal went back to its work, and a walk turned the player's back on the zombie closing: CI on #540, struck
     * from behind at five health and killed. Standing is what the second-zombie fixture's passing runs did, fighting at five
     * health, where a step aside was struck first (2.4 in every run). Only against mobs on foot; a spell of holds ends
     * after {@link #PINCH_HOLD_CAP} as before (F-22c104a1).
     */
    private Optional<Task> holdPinched(ServerPlayerEntity player) {
        var hunters = Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 6, 16),
                mob -> mob.isAlive() && mob.getTarget() == player && !Threats.airborne(mob), player, "hold");
        if (hunters.size() < 2) return Optional.empty();
        Vec3d away = Vec3d.ZERO;
        for (MobEntity mob : hunters) away = away.add(player.getPos().subtract(mob.getPos()).normalize());
        if (away.lengthSquared() >= 1.0E-4) return Optional.empty();
        // Mobs on foot as F-25c6i's one list reads them (for a hostile mob: not a creeper, not a shooter).
        if (!hunters.stream().allMatch(Threats::melee)) {
            return Optional.empty();
        }
        MobEntity nearer = hunters.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElseThrow();
        String name = Registries.ENTITY_TYPE.getId(nearer.getType()).getPath();
        if (pinchLast < lastTick - PINCH_SPELL_GAP) {
            pinchSince = lastTick;
            pinchCapTold = false;
            KindredMod.LOGGER.info("{} pinched on one line by {} mobs on foot, the nearer {} {} off: holds (F-22c104a1)", player.getName().getString(),
                    hunters.size(), name, String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(player.squaredDistanceTo(nearer))));
        }
        pinchLast = lastTick;
        if (lastTick - pinchSince >= PINCH_HOLD_CAP) {
            if (!pinchCapTold) {
                pinchCapTold = true;
                KindredMod.LOGGER.info("{} pinched hold capped after {} ticks; as before (F-22c104a1)", player.getName().getString(), lastTick - pinchSince);
            }
            return Optional.empty();
        }
        var inventory = player.getInventory();
        var held = inventory.getStack(inventory.selectedSlot);
        if (!held.isIn(ItemTags.SWORDS) && !held.isIn(ItemTags.AXES)) {
            for (int slot = 0; slot < 9; slot++) {
                var stack = inventory.getStack(slot);
                if (stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES)) {
                    return Optional.of(new Task("native_swap", Map.of("source", String.valueOf(slot), "target", String.valueOf(inventory.selectedSlot)),
                            HOLD_AGAINST + " " + name + ": weapon to hand"));
                }
            }
        }
        return Optional.of(new Task("native_wait", Map.of("seconds", "1"), HOLD_AGAINST + " " + name));
    }

    /**
     * Held from backing off with a mob on foot close (F-25c4dh7): a back-off that ended with one in reach gained nothing,
     * and until {@link #backOffGainlessUntil} {@link #defend} fights the one in reach or close behind it, within 4, however
     * hurt. The running fight's break-off agrees: in E-40 iteration 32 it counted the player cornered only with one in reach,
     * so below six health it cancelled that fight at once and the next turn gave it again (707 Echo, 45 times in a second).
     */
    private boolean heldToFight(ServerPlayerEntity player) {
        return heldToFight(player, false);
    }

    /** Each way out given an unarmed player held to fight, at most once a hold (F-25c4ee (a)). */
    private final UnarmedHold unarmedHold = new UnarmedHold();
    /** Not a step's label: the hold's ways all spent, told once a hold. */
    private static final String SPENT = "\0spent";

    /** Whether {@code step} is new to this hold; if so it is given, and told. */
    private boolean unarmedWay(ServerPlayerEntity player, Task step, String way) {
        if (!unarmedHold.first(lastTick, backOffGainlessUntil, step.label())) return false;
        KindredMod.LOGGER.info("F-25c4ee: {} unarmed and held at {} health, nothing in reach: {} first ({})",
                player.getName().getString(), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), step.label(), way);
        return true;
    }

    /** When each unarmed-held branch last said it was entered, by its name. */
    private final Map<String, Long> unarmedEnteredTold = new HashMap<>();

    /**
     * Log only: an unarmed-held branch entered, whether or not it gives a step, at most once a second each while it lasts, so
     * a gate can read from the seconds before a death that none of (a)'s lines acted (a way given is said by unarmedWay).
     */
    private void unarmedEntered(ServerPlayerEntity player, String branch) {
        Long told = unarmedEnteredTold.get(branch);
        if (told != null && lastTick - told < 20) return;
        unarmedEnteredTold.put(branch, lastTick);
        KindredMod.LOGGER.info("F-25c4ee: {} enters the unarmed hold's {} at {} health, held {} ticks more",
                player.getName().getString(), branch, String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), backOffGainlessUntil - lastTick);
    }

    private boolean heldToFight(ServerPlayerEntity player, boolean breakOff) {
        if (lastTick >= backOffGainlessUntil) return false;
        var close = onFootInReach(player);
        boolean held = close != null || huntedOnFootWithin(player, 4);
        // Once a hold: the fight goes on where it would have been broken off, with no mob in reach yet.
        if (held && breakOff && close == null && heldToFightTold != backOffGainlessUntil) {
            heldToFightTold = backOffGainlessUntil;
            var behind = nearestHunterOnFoot(player, 4);
            KindredMod.LOGGER.info("F-25c4dh7: {} held to fight at {} health, the mob {} off: the fight goes on, not broken off",
                    player.getName().getString(), String.format("%.1f", player.getHealth()),
                    behind == null ? "?" : String.format("%.1f", player.distanceTo(behind)));
        }
        return held;
    }

    /** The hold whose fight going on was last told, so it is told once a hold. */
    private long heldToFightTold = Long.MIN_VALUE;

    /** A hurt spell under way (F-25c6i3), and whether its no-food line has been said this spell. */
    private boolean hurtSpell;

    /**
     * Whether the player is in a hurt spell (F-25c6i3): begun at the line below which a fight is broken off
     * ({@link #tooHurtToFight}), ended at {@link #HURT_SPELL_END} health, so the blaze fight is not given again at six and
     * broken off at once. In e40c8 606 Echo, out of food, "Fight blaze" was given and broken off "Badly hurt" 108 times,
     * about twenty a second, until a fireball killed it. One line as a spell begins and one as it ends.
     */
    boolean hurtSpell(ServerPlayerEntity player) {
        if (!hurtSpell && tooHurtToFight(player)) {
            hurtSpell = true;
            coverRefused.clear(); // A new spell: cells refused for cover before it are not passed over (F-25c4eb).
            hurtBlazeSeenAt = Long.MIN_VALUE;
            withdrawTo = null;
            withdrawSeenFrom.clear();
            noneFoundAt = Long.MIN_VALUE;
            withdrawnAt = Long.MIN_VALUE;
            handBackTold.clear();
            hurtBlazeEye = null;
            hurtBlazeWorld = null;
            KindredMod.LOGGER.info("F-25c6i3: {} badly hurt ({} health): no blaze fight until {}; out of its fire first",
                    player.getName().getString(), String.format("%.1f", player.getHealth()), HURT_SPELL_END);
        } else if (hurtSpell && (player.getHealth() >= HURT_SPELL_END || !player.isAlive())) {
            hurtSpell = false;
            KindredMod.LOGGER.info("F-25c6i3: {} out of its hurt spell ({} health)", player.getName().getString(),
                    String.format("%.1f", player.getHealth()));
        }
        return hurtSpell;
    }

    /**
     * The health at which a hurt spell ends (F-25c6i3): well clear of the six it began under, so it does not flap, and more
     * than a blaze takes in one exchange. Ended at ten, it came out from behind its cover and was given the blaze fight at
     * eleven; one exchange took it to 2.7 and the fire it was left burning killed it (1 of 10 on each base).
     */
    static final float HURT_SPELL_END = 16;

    /** When it last saw a blaze this hurt spell (F-25c6i3), in server ticks; none yet, {@link Long#MIN_VALUE}. */
    private long hurtBlazeSeenAt = Long.MIN_VALUE;

    /**
     * In a hurt spell with a blaze about (F-25c6i3): a block on the line to a blaze it sees within
     * {@link dev.kindred.core.route.Sight#HORIZONTAL_RADIUS} (the cover {@link #cover} places against a shooter); with that
     * line blocked, or the blaze out of sight behind it, once one has been seen this spell, it keeps behind the cover for
     * the rest of the spell, resting (the survival tasks eat what it holds). With nothing to eat and too little food to heal
     * by itself, it withdraws out of the blaze's sight instead and hands back to its plan ({@link #withdraw}, F-25c6i3a).
     * Before: the heal rested in the blaze's fire and a back-off walked out into it (on main 6 of 10 staged runs
     * died so); and kept there only ten seconds after it last saw the blaze, the cover hiding it, its search walked straight
     * back out into the fire (with n5a, 2 of 10 with nothing to eat).
     */
    private Optional<Task> coverFromBlaze(NativePlayerBody body, PortalRunSnapshot snapshot) {
        var player = body.entity();
        if (!hurtSpell(player)) return Optional.empty();
        double range = dev.kindred.core.route.Sight.HORIZONTAL_RADIUS;
        var blaze = player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.BlazeEntity.class,
                        player.getBoundingBox().expand(range, range / 2, range), mob -> mob.isAlive() && player.canSee(mob)).stream()
                .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
        // Unfed and unable to heal where it is (F-25c6i3a): out of the blaze's sight, a moment there, then back to its plan,
        // which takes it home for food; not behind a block for a spell that cannot end.
        boolean unfed = player.getHungerManager().getFoodLevel() < dev.kindred.core.survival.StrongholdRunPlanner.STARVING_BELOW && snapshot.edibleFood() == 0;
        if (unfed) {
            Optional<Task> step = withdraw(body, blaze);
            if (homeStep != null && !step.filter(homeStep::equals).isPresent()) homeStep = null; // Something else first: the way home from there.
            return step;
        }
        if (blaze != null) {
            hurtBlazeSeenAt = lastTick;
            Optional<Task> wall = cover(body, blaze);
            if (wall.isPresent()) return wall;
        } else if (hurtBlazeSeenAt == Long.MIN_VALUE) {
            return Optional.empty();
        }
        return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Rest behind cover from blaze"));
    }

    /**
     * Hurt and unfed, with a blaze in reach and no other mob on foot (F-25c6i3f4): to the nearest cell out of its sight
     * ({@link #hidden}, by what it has seen) whose way keeps clear of it ({@link BlazeClearWay}), over cells it sees open. Empty
     * with none, or struck by anything but a blaze: {@link #defend} as before.
     */
    private Optional<Task> hideFromBlazeInReach(NativePlayerBody body, PortalRunSnapshot snapshot) {
        var player = body.entity();
        if (!(onFootInReach(player) instanceof net.minecraft.entity.mob.BlazeEntity blaze) || !hurtSpell(player)
                || onFootInReach(player, mob -> !(mob instanceof net.minecraft.entity.mob.BlazeEntity)) != null || struckByOther(player) != null
                || player.getHungerManager().getFoodLevel() >= dev.kindred.core.survival.StrongholdRunPlanner.STARVING_BELOW || snapshot.edibleFood() > 0) return Optional.empty();
        var way = hiddenByAClearWay(player, blaze, null);
        if (way == null) return Optional.empty();
        BlockPos cell = way.cell();
        hurtBlazeEye = blaze.getEyePos();
        hurtBlazeWorld = player.getServerWorld().getRegistryKey();
        hurtBlazeSeenAt = lastTick;
        withdrawnAt = Long.MIN_VALUE;
        withdrawTo = cell;
        if (lastTick - hidInReachToldAt >= 20) {
            hidInReachToldAt = lastTick;
            KindredMod.LOGGER.info("F-25c6i3f4: {} hides from the blaze in reach ({} off), to {}, {} off", player.getName().getString(),
                    String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(blaze)), cell.toShortString(), Math.round(Math.sqrt(player.getBlockPos().getSquaredDistance(cell))));
        }
        // By the way's own corners: the walk plans its route itself, and would cut one the way goes round.
        return Optional.of(goWary(way.next(), 0.5, true, BlazeWalkStop.WITHDRAW, ""));
    }

    private long hidInReachToldAt = Long.MIN_VALUE / 2, coverWaitEndedAt = Long.MIN_VALUE / 2;

    /** A search that found no clear way (F-25c6i3f4): when, from which feet, with the blaze in which cell, and to which cell only, or null for any. */
    private record NoClearWay(long at, BlockPos feet, BlockPos blaze, BlockPos only) { }

    /** The last search with none, for any cell and for the one it withdraws to: each kept {@value #NONE_FOUND_KEPT} ticks while both stand where they did. */
    private NoClearWay noClearWay, noClearWayTo;

    /** The nearest cell out of {@code blaze}'s sight by a way clear of it, over cells it sees open; or, with {@code only}, that cell if its way is. */
    private BlazeClearWay.Way hiddenByAClearWay(ServerPlayerEntity player, net.minecraft.entity.mob.BlazeEntity blaze, BlockPos only) {
        long now = player.getServerWorld().getServer().getTicks();
        BlockPos feet = player.getBlockPos().toImmutable(), at = blaze.getBlockPos().toImmutable();
        var none = only == null ? noClearWay : noClearWayTo;
        if (none != null && now - none.at() < NONE_FOUND_KEPT && feet.equals(none.feet()) && at.equals(none.blaze()) && java.util.Objects.equals(only, none.only())) return null;
        var found = searchClearWay(player, blaze, only);
        var kept = found == null ? new NoClearWay(now, feet, at, only) : null;
        if (only == null) noClearWay = kept;
        else noClearWayTo = kept;
        return found;
    }

    private BlazeClearWay.Way searchClearWay(ServerPlayerEntity player, net.minecraft.entity.mob.BlazeEntity blaze, BlockPos only) {
        var world = player.getServerWorld();
        Vec3d eye = blaze.getEyePos();
        return BlazeClearWay.first(player.getBlockPos(), player.getX(), player.getZ(), blaze.getX(), blaze.getZ(),
                cell -> cell.getSquaredDistance(player.getBlockPos()) <= WITHDRAW_REACH * WITHDRAW_REACH && seenOpenFrom(player, cell) && seenOpenFrom(player, cell.up()) && standable(world, cell),
                cell -> only != null ? cell.equals(only) : !withdrawSeenFrom.contains(cell.asLong()) && hidden(player, eye, cell));
    }

    /**
     * Where it last saw the blaze's eyes this spell, and in which world (F-25c6i3a): what its way home is judged against while
     * the blaze is out of view; never the blaze itself, which it cannot see then.
     */
    private Vec3d hurtBlazeEye;
    private net.minecraft.registry.RegistryKey<net.minecraft.world.World> hurtBlazeWorld;
    /** The cell out of the blaze's sight it withdraws to, when it got there, and when its last F-25c6i3a line was said. */
    private BlockPos withdrawTo;
    /**
     * A look that found no cell out of the blaze's sight, kept {@value #NONE_FOUND_KEPT} ticks while its feet and the blaze's
     * cell are as they were (F-25c6i3c): it found none again and again, a look at every decision, while it kept its cover.
     */
    private long noneFoundAt = Long.MIN_VALUE;
    private BlockPos noneFoundFeet, noneFoundBlaze;
    static final int NONE_FOUND_KEPT = 20;

    private BlockPos lookForCover(ServerPlayerEntity player, Vec3d blazeEye) {
        BlockPos feet = player.getBlockPos(), blazeCell = BlockPos.ofFloored(blazeEye);
        if (lastTick - noneFoundAt < NONE_FOUND_KEPT && feet.equals(noneFoundFeet) && blazeCell.equals(noneFoundBlaze)) return null;
        BlockPos cell = outOfSight(player, blazeEye);
        // Log only: each look, so a corpus run can count where the look ran (the lead's, for F-25c6i3c's gate).
        KindredMod.LOGGER.info("F-25c6i3c: {} looks for cover from the blaze: {}", player.getName().getString(),
                cell == null ? "none" : cell.toShortString());
        if (cell == null) {
            noneFoundAt = lastTick;
            noneFoundFeet = feet;
            noneFoundBlaze = blazeCell;
        }
        return cell;
    }

    /** Cells it stood on while the blaze still saw it, this spell: never again a cell out of its sight (F-25c6i3c). */
    private final Set<Long> withdrawSeenFrom = new HashSet<>();
    private long withdrawnAt = Long.MIN_VALUE, withdrawToldAt = Long.MIN_VALUE;
    /** How long it stays where it withdrew to, once an arrival, before it goes on (F-25c6i3a): two seconds. */
    static final int WITHDRAWN_HOLD = 40;
    /** How far it looks for ground out of the blaze's sight, and how many cells a look tries (F-25c6i3a; the cap, F-25c6i3c). */
    static final int WITHDRAW_REACH = WithdrawOffsets.REACH, WITHDRAW_TRIES = WithdrawSearch.TRIES;

    /**
     * Hurt, unfed, with a blaze about (F-25c6i3a; the withdraw, F-25c6i3c). With a blaze in sight: to the nearest cell within
     * {@value #WITHDRAW_REACH} it has seen standable from which that blaze's eyes have no line, the line blocked by a block it
     * has seen ({@link #outOfSight}). Out of its sight: {@value #WITHDRAWN_HOLD} ticks there, once an arrival. Then home for
     * food ({@link #home}), but only while the portal it remembers is out of the blaze's sight (judged from where it last saw
     * the blaze's eyes) and not seen gone, judged afresh at each decision; otherwise, and with no ground out of its sight, the
     * cover F-25c6i3 takes. The blaze is gone once it is in another dimension than the player, or the player has a sight line
     * to where it last saw it and it is not there; never by reading a blaze it cannot see. Sent home with no such check, it
     * walked through the fire to a portal in the open and was fireballed (F-25c6i3's NO FOOD case, 10 of 10). It gives way
     * to {@link #defend} for anything but the blaze ({@link #yieldToDefend}). Each act is said, at most once a second.
     */
    private Optional<Task> withdraw(NativePlayerBody body, net.minecraft.entity.mob.BlazeEntity blaze) {
        var player = body.entity();
        String name = player.getName().getString();
        if (blaze != null) {
            hurtBlazeEye = blaze.getEyePos();
            hurtBlazeWorld = player.getServerWorld().getRegistryKey();
            hurtBlazeSeenAt = lastTick;
        }
        if (hurtBlazeSeenAt == Long.MIN_VALUE) return handBack(player, "home for food; no blaze seen this spell");
        if (blaze == null) {
            // Home, it left the blaze in another dimension; or it sees where the blaze was and the blaze is not there.
            if (hurtBlazeWorld != player.getServerWorld().getRegistryKey()) return handBack(player, "home for food; the blaze left behind");
            if (clearLine(player, player.getEyePos(), hurtBlazeEye)) return handBack(player, "home for food; it sees the blaze gone from where it was");
        }
        String yield = yieldToDefend(player);
        if (yield != null) return handBack(player, yield);
        Vec3d eye = hurtBlazeEye;
        BlockPos portal = stronghold.netherPortal(player);
        // A portal it sees is gone is no way home.
        boolean portalStands = portal != null && !portalSeenGone(player, portal), homeClear = portalStands && outOfSight(player, eye, portal);
        if (blaze != null) {
            withdrawnAt = Long.MIN_VALUE;
            // Stood on it and the blaze still sees it: the cell is not out of its sight, whatever the lines said.
            if (withdrawTo != null && player.getBlockPos().equals(withdrawTo)) {
                withdrawSeenFrom.add(withdrawTo.asLong());
                withdrawTo = null;
            }
            if (withdrawTo == null || !hidden(player, eye, withdrawTo)) withdrawTo = lookForCover(player, eye);
            if (withdrawTo != null) {
                tellWithdraw(name, "withdraws out of the blaze's sight to " + withdrawTo.toShortString() + ", "
                        + Math.round(Math.sqrt(player.getBlockPos().getSquaredDistance(withdrawTo))) + " off");
                return Optional.of(goWary(withdrawTo, 0.5, true, "Withdraw out of the blaze's sight", ""));
            }
            if (homeClear) return home(body, portal, "no ground seen out of the blaze's sight, its portal out of it");
            return keepCover(body, blaze, "no ground seen out of the blaze's sight, its portal in it or gone");
        }
        // Out of its sight: a moment there, once an arrival, then home while its way home is out of the blaze's sight.
        if (withdrawnAt == Long.MIN_VALUE) {
            withdrawnAt = lastTick;
            tellWithdraw(name, "out of the blaze's sight at " + player.getBlockPos().toShortString() + "; a moment there");
        }
        if (lastTick - withdrawnAt < WITHDRAWN_HOLD) return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Out of the blaze's sight: a moment"));
        // Hidden itself, a portal farther from the blaze than a blaze sees is out of its sight, whatever stands between
        // (F-25c6i7): asked for a wall it knew of there, e40c13's 303 Sol kept its cover 111 times about 350 from its portal.
        // Not while the blaze sees it: nothing shows that crossing the open then is better than its block.
        if (homeClear || portalStands && eye.squaredDistanceTo(Vec3d.ofCenter(portal)) > BLAZE_SEES * BLAZE_SEES) return home(body, portal, "out of the blaze's sight");
        return keepCover(body, null, "its portal in the blaze's sight or gone");
    }

    /**
     * Why its F-25c6i3a step gives way to {@link #defend} now, or null: a mob on foot in reach that is not the blaze, or a
     * blow in the last second from anything but a blaze or its fire. Asked before every step it takes, so the walk home is
     * never a way past the defence against what else is after it.
     */
    private String yieldToDefend(ServerPlayerEntity player) {
        var close = onFootInReach(player);
        if (close != null) return "gives way to its defence: a " + Registries.ENTITY_TYPE.getId(close.getType()).getPath() + " in reach";
        return struckByOther(player);
    }

    /** As {@link #yieldToDefend}, for a blow in the last second from anything but a blaze or its fire; or null. */
    private static String struckByOther(ServerPlayerEntity player) {
        var attacker = player.getAttacker();
        if (attacker != null && !(attacker instanceof net.minecraft.entity.mob.BlazeEntity) && player.age - player.getLastAttackedTime() < 20) {
            return "gives way to its defence: struck by a " + Registries.ENTITY_TYPE.getId(attacker.getType()).getPath();
        }
        return null;
    }

    /**
     * Home for food (F-25c6i3a): the walk to the portal it remembers, by the way it knows (the goto its plan's own return
     * takes), asked here so no back-off from the blaze cuts in between; in the portal, its plan's own step waits it across.
     * Handed to the plan and left to {@link #defend}, a back-off from the blaze walked it out from its cover and it was
     * fireballed walking back (2 of 10 WITHDRAW runs, 3 and 4 of 10 of F-25c6i3's NO FOOD).
     *
     * A portal farther than one leg of the trip's own walk to it (F-25c6i7) is walked to as the trip walks there, leg by leg
     * ({@link StrongholdLeg#wayHome}). Asked for in one walk, one over 160 off was refused at its start and asked for again:
     * 24,802 times on e40c13's 303, two players stood 173 to 354 blocks from home for 18 minutes between them.
     */
    private Optional<Task> home(NativePlayerBody body, BlockPos portal, String why) {
        var player = body.entity();
        if (player.getServerWorld().getBlockState(player.getBlockPos()).isOf(net.minecraft.block.Blocks.NETHER_PORTAL)) {
            return handBack(player, "in its portal");
        }
        tellWithdraw(player.getName().getString(), String.format(java.util.Locale.ROOT, "goes home for food to its portal at %s, %d off: %s (%.1f health, food %d)",
                portal.toShortString(), Math.round(Math.sqrt(player.getBlockPos().getSquaredDistance(portal))), why, player.getHealth(),
                player.getHungerManager().getFoodLevel()));
        if (player.getBlockPos().getSquaredDistance(portal) <= StrongholdLeg.PORTAL_LEG * StrongholdLeg.PORTAL_LEG) {
            return Optional.of(goWary(portal, 0.5, true, HOME_FOR_FOOD, ""));
        }
        // A step of it is kept to its end. This is asked every tick, and asked again part-way along a leg the trip's walk takes it
        // for a stall and plans a way made, 100 to 222 ms each time in the fixture.
        // Not across a second in which something else was given in its place: the way home is then from elsewhere.
        if (homeStep != null && lastTick - homeStepAskedAt <= 20) {
            homeStepAskedAt = lastTick;
            return Optional.of(homeStep);
        }
        Optional<Task> leg = stronghold.wayHome(body, policy);
        if (leg.isEmpty()) return handBack(player, "no way on toward its portal, more than a leg off");
        // The walk of a leg keeps out of mobs' notice, as the short walk home does.
        homeStepAskedAt = lastTick;
        homeStep = StrongholdLeg.TO_PORTAL.equals(leg.get().label()) ? wary(leg.get(), HOME_FOR_FOOD) : leg.get();
        return Optional.of(homeStep);
    }

    /** The step of its walk home from more than a leg off now given (F-25c6i7), until it ends or another comes first; or null. */
    private Task homeStep;
    private long homeStepAskedAt = Long.MIN_VALUE / 2;
    /** How far a blaze sees a player, in blocks: its follow range. */
    private static final double BLAZE_SEES = 48;

    /**
     * Whether it sees that the portal it remembers is gone: a sight line from its eyes (portal blocks stopping it) reaches the
     * cell and finds no portal there. A cell it cannot see keeps its memory.
     */
    private static boolean portalSeenGone(ServerPlayerEntity player, BlockPos portal) {
        var world = player.getServerWorld();
        var hit = world.raycast(new net.minecraft.world.RaycastContext(player.getEyePos(), Vec3d.ofCenter(portal),
                net.minecraft.world.RaycastContext.ShapeType.OUTLINE, net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
        if (hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS) return !world.getBlockState(portal).isOf(net.minecraft.block.Blocks.NETHER_PORTAL);
        return hit.getBlockPos().equals(portal) && !world.getBlockState(portal).isOf(net.minecraft.block.Blocks.NETHER_PORTAL);
    }

    /** The cover F-25c6i3 takes, kept while its way home is in the blaze's sight (F-25c6i3a), the reason said once a second. */
    private Optional<Task> keepCover(NativePlayerBody body, net.minecraft.entity.mob.BlazeEntity blaze, String why) {
        tellWithdraw(body.entity().getName().getString(), "keeps its cover: " + why);
        if (blaze != null) {
            Optional<Task> wall = cover(body, blaze);
            if (wall.isPresent()) return wall;
        }
        return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Keep behind cover from blaze"));
    }

    /** The reasons it has handed back to its plan for, said once a spell each (F-25c6i3a). */
    private final Set<String> handBackTold = new HashSet<>();

    /**
     * Back to its plan, no step of its own. Said once a spell for each reason, not once a second: it is not an act, and a
     * hurt, unfed player with no blaze about said it about five thousand times a corpus run (gate 50767850798).
     */
    private Optional<Task> handBack(ServerPlayerEntity player, String reason) {
        withdrawTo = null;
        if (!handBackTold.add(reason)) return Optional.empty();
        KindredMod.LOGGER.info("F-25c6i3a: {} {}", player.getName().getString(), String.format(java.util.Locale.ROOT, "hands back to its plan: %s (%.1f health, food %d)", reason,
                player.getHealth(), player.getHungerManager().getFoodLevel()));
        return Optional.empty();
    }

    private void tellWithdraw(String name, String what) {
        if (withdrawToldAt != Long.MIN_VALUE && lastTick - withdrawToldAt < 20) return;
        withdrawToldAt = lastTick;
        KindredMod.LOGGER.info("F-25c6i3a: {} {}", name, what);
    }

    /**
     * The nearest cell within {@value #WITHDRAW_REACH} (three up or down) it sees standable, the cell and the one over it
     * seen open from its eyes, from which eyes at {@code blazeEye} have no line ({@link #outOfSight(ServerPlayerEntity, Vec3d,
     * BlockPos)}); at most {@value #WITHDRAW_TRIES} cells tried, nearest first.
     */
    private BlockPos outOfSight(ServerPlayerEntity player, Vec3d blazeEye) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        return WithdrawSearch.first(WithdrawOffsets.round(feet), cell -> standable(world, cell), cell -> !withdrawSeenFrom.contains(cell.asLong())
                && seenOpenFrom(player, cell) && seenOpenFrom(player, cell.up()) && hidden(player, blazeEye, cell));
    }

    /**
     * Whether a player standing at {@code cell} is hidden from eyes at {@code blazeEye} (F-25c6i3c): the lines to its eyes at
     * each corner of its body ({@value #BODY_HALF} either side) all meet a wall ({@link #outOfSight(ServerPlayerEntity, Vec3d,
     * Vec3d)}). One line, to the cell's middle, grazed a wall's corner while its body stood in the blaze's sight, and it was
     * fireballed there (5 of 10 on the first build).
     */
    private boolean hidden(ServerPlayerEntity player, Vec3d blazeEye, BlockPos cell) {
        double y = cell.getY() + player.getStandingEyeHeight();
        for (double dx : new double[] {-BODY_HALF, BODY_HALF})
            for (double dz : new double[] {-BODY_HALF, BODY_HALF})
                if (!outOfSight(player, blazeEye, new Vec3d(cell.getX() + 0.5 + dx, y, cell.getZ() + 0.5 + dz))) return false;
        return true;
    }

    /** Half a player's width, a little under its hitbox's 0.3: the corners its hidden cell keeps from the blaze. */
    static final double BODY_HALF = 0.29;

    /**
     * Whether eyes at {@code blazeEye} have no line to a player's eyes standing at {@code cell}: the line meets a block, and one
     * the player has seen: in a sight line from its eyes now, or one its sight remembers (a nether brick it saw within
     * {@value #REMEMBERED_WALL} of it). A block it has not seen never counts as cover. Nor does the cover it put up itself
     * ({@link #ownCover}): one block, whose shadow is where it already stands and which a blaze moving round it sweeps; a cell
     * hidden only by that block is a step out from behind it, not a withdraw, and the cover F-25c6i3 takes keeps that block
     * between them instead. So stepped one cell off, out from behind its block, its next block was refused where it stood
     * and it was fireballed waiting (F-25c6i3's NO FOOD case, 1 of 13). Nor is a way home hidden only by that block a way
     * out of the blaze's sight.
     */
    private boolean outOfSight(ServerPlayerEntity player, Vec3d blazeEye, BlockPos cell) {
        return outOfSight(player, blazeEye, new Vec3d(cell.getX() + 0.5, cell.getY() + player.getStandingEyeHeight(), cell.getZ() + 0.5));
    }

    /** As {@link #outOfSight(ServerPlayerEntity, Vec3d, BlockPos)}, to a point. */
    private boolean outOfSight(ServerPlayerEntity player, Vec3d blazeEye, Vec3d to) {
        var world = player.getServerWorld();
        var hit = world.raycast(new net.minecraft.world.RaycastContext(blazeEye, to, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
        if (hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK) return false;
        BlockPos wall = hit.getBlockPos();
        if (ownCover.containsKey(wall.asLong())) return false;
        if (sees(player, player.getEyePos(), wall)) return true;
        return knowledge.nearest(world, WorldKnowledge.Kind.NETHER_BRICK, wall, b -> b.getSquaredDistance(wall) <= REMEMBERED_WALL * REMEMBERED_WALL).isPresent();
    }

    /**
     * How near a remembered nether brick counts the wall as one it saw (F-25c6i3a): its sight keeps one brick for each
     * four-block cell it saw bricks in, so a wall it saw lies within four of the one kept.
     */
    static final int REMEMBERED_WALL = 4;

    /** Whether nothing that collides lies on the line between two points. */
    private static boolean clearLine(ServerPlayerEntity player, Vec3d from, Vec3d to) {
        return player.getServerWorld().raycast(new net.minecraft.world.RaycastContext(from, to, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                net.minecraft.world.RaycastContext.FluidHandling.NONE, player)).getType() == net.minecraft.util.hit.HitResult.Type.MISS;
    }

    /** Whether a sight line from {@code eye} reaches {@code block} itself. */
    private static boolean sees(ServerPlayerEntity player, Vec3d eye, BlockPos block) {
        var look = player.getServerWorld().raycast(new net.minecraft.world.RaycastContext(eye, Vec3d.ofCenter(block),
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
        return look.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK && look.getBlockPos().equals(block);
    }

    /** Whether the player sees {@code cell} open from its eyes: a sight line to its middle meets nothing that collides. */
    private static boolean seenOpenFrom(ServerPlayerEntity player, BlockPos cell) {
        var hit = player.getServerWorld().raycast(new net.minecraft.world.RaycastContext(player.getEyePos(), Vec3d.ofCenter(cell),
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS;
    }

    /**
     * Below six health, with no mob on foot about it all but finished and a way off from what is in reach: the line below
     * which a fight is broken off ({@link #stopFor}) and the hoglin not fought ({@link #defend}), one rule for both (F-25c6i).
     */
    private boolean tooHurtToFight(ServerPlayerEntity player) {
        return player.getHealth() < 6 && finishable(player, 5.0) == null && !cornered(player);
    }

    /**
     * A mob on foot in reach and no way off from it: what {@link #defend} fights however hurt the player is. A hoglin within
     * {@link #HOGLIN_CLOSE} is one: no way up is quick enough for it there (in the fixture a pillar begun 3.6 off died at
     * tick 16, the fight at 57), so it is fought on, not broken off below six and given again (F-25c6i).
     */
    private boolean cornered(ServerPlayerEntity player) {
        var hoglin = hoglinAfter(player);
        // Struck by it within the last five seconds (vanilla keeps a player's attacker that long), it is in its reach whatever
        // the height: two up, a hoglin 1.8 across still struck the fixture's player between its blows, and read as out of
        // reach there, the fight was broken off a second time (F-25c6i).
        if (hoglin != null && player.squaredDistanceTo(hoglin) <= HOGLIN_CLOSE * HOGLIN_CLOSE
                && (!outOfReach(player, hoglin) || player.getAttacker() == hoglin)) return true;
        // Held through its own toss: its blow throws the player from the fight's two or three blocks to just past
        // HOGLIN_CLOSE, so the line between fighting and breaking off fell inside the toss, and the toss flipped it. In CI on
        // main 8d5c60d2 and 3b8b38c7 the fixture's player, struck from 5 to 2.8 health two off, landed 4.1 off, the fight was
        // broken off "Badly hurt", given again as the hoglin closed, and broken off again at 0.6 (F-25c6i1). So a fight with
        // it already under way within HOGLIN_CLOSE when its blow landed is held through the toss: within HOGLIN_TOSS_HOLD,
        // for the five seconds vanilla keeps it as the player's attacker. The hold ends the moment it is farther, or five
        // seconds after the blow. A blow with no such fight under way (struck walking or climbing) is not held.
        if (hoglin != null && player.getAttacker() == hoglin && hoglin.getUuid().equals(tossFoe)
                && player.age - player.getLastAttackedTime() <= HOGLIN_TOSS_HOLD_TICKS
                && tossFoeAt >= player.getServerWorld().getServer().getTicks() - (player.age - player.getLastAttackedTime()) - TOSS_FOUGHT_GAP
                && player.squaredDistanceTo(hoglin) <= HOGLIN_TOSS_HOLD * HOGLIN_TOSS_HOLD) {
            if (tossHoldTold != player.getLastAttackedTime() && player.squaredDistanceTo(hoglin) > HOGLIN_CLOSE * HOGLIN_CLOSE) {
                tossHoldTold = player.getLastAttackedTime();
                KindredMod.LOGGER.info("F-25c6i1: {} held to fight through the hoglin's toss, the hoglin {} off, at {} health",
                        player.getName().getString(), String.format("%.1f", player.distanceTo(hoglin)), String.format("%.1f", player.getHealth()));
            }
            return true;
        }
        // Backing off from it has already gained nothing (A1): as good as no way off.
        return onFootInReach(player) != null && (lastTick < backOffGainlessUntil || backOffEndedAt > Long.MIN_VALUE
                && lastTick - backOffEndedAt <= GAINLESS_CATCH || backOff(player).isEmpty());
    }

    /** The nearest mob on foot, not a creeper or a shooter, after the player within {@code range} blocks (A1). */
    private static MobEntity nearestHunterOnFoot(ServerPlayerEntity player, double range) {
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(range, 3, range),
                        mob -> mob.isAlive() && mob.getTarget() == player && Threats.melee(mob), player, "hunter on foot")
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** A mob on foot, not a creeper, after the player within {@code range} blocks (A1). */
    private static boolean huntedOnFootWithin(ServerPlayerEntity player, double range) {
        return !Threats.in(player.getServerWorld(), player.getBoundingBox().expand(range, 3, range),
                mob -> mob.isAlive() && mob.getTarget() == player && Threats.melee(mob), player, "hunted on foot").isEmpty();
    }

    /**
     * A mob on foot, not a creeper, after the player within the range it follows a target at (a zombie's is 35): it is
     * still coming, however far it was left (F-22c134a1).
     */
    private static boolean huntedOnFootFollowing(ServerPlayerEntity player) {
        return !Threats.in(player.getServerWorld(), player.getBoundingBox().expand(FOLLOWED_WITHIN, 3, FOLLOWED_WITHIN),
                mob -> mob.isAlive() && mob.getTarget() == player && Threats.melee(mob) && player.squaredDistanceTo(mob)
                        <= Math.pow(mob.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FOLLOW_RANGE), 2),
                player, "hunted following").isEmpty();
    }

    /** When its F-22c134a1 marker last fired, so it fires at most once a second. */
    private long openRestRefusedAt = Long.MIN_VALUE / 2;

    /** How far {@link #huntedOnFootFollowing} looks: past a zombie's follow range. */
    private static final double FOLLOWED_WITHIN = 48;

    private static int hunters(ServerPlayerEntity player) {
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(12, 6, 12),
                mob -> mob.isAlive() && mob.getTarget() == player && !Threats.airborne(mob), player, "hunters").size();
    }

    /** Whether the way it came gives a way back from the mobs after it, as {@link #backOff} finds one (F-25c6p5, log only). */
    private boolean trailBackFromHunters(ServerPlayerEntity player) {
        var hunters = Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 6, 16),
                mob -> mob.isAlive() && mob.getTarget() == player && !Threats.airborne(mob));
        return !hunters.isEmpty() && trailAwayFrom(hunters).isPresent();
    }

    /** Too hurt to fight: put distance between the player and whatever is after it. */
    private Optional<Task> backOff(ServerPlayerEntity player) {
        // A way off that just failed is not tried again at once: in live run 59 it was tried a dozen times in a row
        // while a skeleton went on shooting, and cover came too late.
        if (lastTick < backOffFailedUntil) return Optional.empty();
        var world = player.getServerWorld();
        var hunters = Threats.in(world, player.getBoundingBox().expand(16, 6, 16),
                mob -> mob.isAlive() && mob.getTarget() == player && !Threats.airborne(mob), player, "back off");
        if (hunters.isEmpty()) return Optional.empty();
        Vec3d away = Vec3d.ZERO;
        for (MobEntity mob : hunters) away = away.add(player.getPos().subtract(mob.getPos()).normalize());
        if (away.lengthSquared() < 1.0E-4) return Optional.empty();
        String name = Registries.ENTITY_TYPE.getId(hunters.getFirst().getType()).getPath();
        // Back the way it came first, ground it knows it can walk: straight away from the mobs led live run 59 down
        // into a dark cave beyond its staircase, onto a creeper.
        // Melee hunters only, one already within three: a way off that ends by lava it sees is not taken. Its blow, at the end
        // of the walk, puts the player in: on the tunnel's fixture main's back-offs all ended a cell from the lava, and the
        // zombie's next blow put it in 6 runs in 10 (F-25c6h1). It is fought where it stands instead, as with no way off.
        // Never with a warden among them: withholding the way off makes it stand and fight, and a warden is never fought (the
        // lead, on F-25c6h1's gate: one way off from a warden was withheld there). With one, the back-off is as before.
        boolean meleeClose = hunters.stream().allMatch(Threats::melee)
                && hunters.stream().noneMatch(mob -> mob instanceof net.minecraft.entity.mob.WardenEntity)
                && hunters.stream().anyMatch(mob -> player.squaredDistanceTo(mob) <= MELEE_CLOSE * MELEE_CLOSE);
        Optional<BlockPos> back = trailAwayFrom(hunters);
        if (back.isPresent()) {
            if (meleeClose && lavaSeenBy(player, back.get(), name)) return Optional.empty();
            return Optional.of(new Task("native_goto", coords(back.get(), Map.of("range", "1", "partial", "true", "sprint", "true")),
                    "Back off from " + name + " the way it came"));
        }
        // Along ground it can walk: straight away into rock or over a drop was refused, or ended a step out (F-25c4dh5).
        away = wayOff(player, away, "back off from " + name);
        // A turned way off is kept short: off the wall, not across the cave with the mob keeping pace and striking.
        boolean turned = wayOffTurned;
        away = away.multiply(turned ? TURNED_REACH : 10);
        BlockPos target = BlockPos.ofFloored(player.getX() + away.x, player.getY(), player.getZ() + away.z);
        if (meleeClose && lavaSeenBy(player, target, name)) return Optional.empty();
        // At a sprint: walking, a zombie keeps pace and strikes the player's back all the way.
        return Optional.of(new Task("native_goto", coords(target, Map.of("range", turned ? "1" : "3", "partial", "true", "sprint", "true")), "Back off from " + name));
    }

    /** A melee hunter this near makes a back-off toward seen lava a fight instead (F-25c6h1). */
    static final double MELEE_CLOSE = 3.0;
    /** How near the way off, or its end, lava the player sees withholds it (F-25c6h1). */
    static final int LAVA_BY_WAY = 2;
    /** When F-25c6h1's line was last said, so it is said at most once a second. */
    private long lavaWayToldAt = Long.MIN_VALUE / 2;

    /**
     * How far a back-off's route is planned to look for seen lava along it (F-25c6h1), in nodes: 128 (F-25c6h1c). At 1500 a way
     * off whose end could not be reached spent all of them, 15 to 43 ms in one tick (e40a20-79a9aad-505-kindred-60851, alone);
     * over a full corpus run every search that reached its end did so in 80 or fewer. Stopped at the cap, the way is judged
     * cut short ({@link LavaWayJudge}): any lava seen withholds it.
     */
    static final int LAVA_WAY_NODES = 128;
    /** How long a verdict on a way off toward seen lava stands for the same way's end, in ticks: a back-off is asked every tick. */
    static final int LAVA_WAY_HOLD = 20;
    /** The last way's end judged, when, and the verdict (F-25c6h1). */
    private BlockPos lavaWayEnd;
    private long lavaWayAt = Long.MIN_VALUE / 2;
    private boolean lavaWayVerdict;
    /** The lava checks and route searches made since the last summary line, their total and longest time in nanoseconds (the whole check, F-25c6h1c), the longest's nodes, and when it was said. */
    private int lavaWaySearches, lavaWayChecks, lavaWayLongestNodes;
    private long lavaWayNanos, lavaWayLongest, lavaWaySummaryAt;

    /**
     * Whether the back-off's way to {@code end} passes lava the player sees (F-25c6h1). Judged once a second for the same
     * end. First, cheaply, the lava tops it sees within reach of the way (an open top, a clear line from its eye to a point
     * on it, as a player sees a lava surface; never lava behind a block): with none, no route is searched. Only then is the
     * route the walk would take planned, as the walk plans it (the navigator over loaded ground, partial), and the way is
     * withheld if a step of it passes within {@link #LAVA_BY_WAY} across of a seen lava top, at its level or up to two below.
     * The straight way off in a tunnel points into its wall, and the walk then goes along the tunnel: on the tunnel's
     * fixture toward the lava. Says so each time, at most once a second; and once a minute how many route searches it made
     * and their time.
     */
    private boolean lavaSeenBy(ServerPlayerEntity player, BlockPos end, String name) {
        if (end.equals(lavaWayEnd) && lastTick - lavaWayAt < LAVA_WAY_HOLD) return lavaWayVerdict;
        lavaWayEnd = end.toImmutable();
        lavaWayAt = lastTick;
        lavaWayVerdict = false;
        long started = System.nanoTime();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        Vec3d eye = player.getEyePos();
        int reach = (int) Math.ceil(Math.sqrt(feet.getSquaredDistance(end))) + LAVA_BY_WAY + 3;
        // The lava tops within reach, open above, in scan order; their sight lines are cast only as a step comes near one
        // (F-25c6h1c): all of them, nine lines each, cost up to 6 ms in e40a20-79a9aad-505-kindred-60851's pool.
        var lava = new java.util.ArrayList<BlockPos>();
        for (BlockPos cell : BlockPos.iterate(feet.add(-reach, -3, -reach), feet.add(reach, 1, reach))) {
            if (!world.isChunkLoaded(cell) || !world.getFluidState(cell).isIn(FluidTags.LAVA)) continue;
            BlockPos above = cell.up();
            if (!world.getBlockState(above).getCollisionShape(world, above).isEmpty()) continue;
            lava.add(cell.toImmutable());
        }
        LavaWayJudge.Verdict verdict = null;
        boolean searched = false;
        int expanded = 0;
        if (!lava.isEmpty()) {
            searched = true;
            var route = new NativeNavigator(world).find(feet, end, cell -> cell.getSquaredDistance(end) <= 9, LAVA_WAY_NODES, 24);
            expanded = route.expanded();
            // Stopped at the cap short of the way's end: the ground past it unknown, so any lava seen withholds (F-25c6h1c).
            boolean cutShort = !route.complete() && route.expanded() >= LAVA_WAY_NODES;
            verdict = LavaWayJudge.judge(route.nodes(), feet, lava, cell -> seesLavaTop(world, player, eye, cell), cutShort, LAVA_BY_WAY);
            if (verdict != null) {
                // Each time, at most once a second: a death the withheld way led to has a line within the seconds before it.
                if (lastTick - lavaWayToldAt >= 20) {
                    lavaWayToldAt = lastTick;
                    KindredMod.LOGGER.info("{} does not back off from {} toward the lava it sees at {} (its way off, {} steps, passes within {} of it); fights it where it stands (F-25c6h1)",
                            player.getName().getString(), name, verdict.lava().toShortString(), Math.max(1, route.nodes().size()), LAVA_BY_WAY);
                    if (verdict.cutShort()) KindredMod.LOGGER.info("{} way off's search cut short at {} nodes short of its end; the ground past it counted near the lava it sees (F-25c6h1c)",
                            player.getName().getString(), route.expanded());
                }
                lavaWayVerdict = true;
            }
        }
        long took = System.nanoTime() - started;
        lavaWayChecks++;
        if (searched) lavaWaySearches++;
        lavaWayNanos += took;
        if (took > lavaWayLongest) {
            lavaWayLongest = took;
            lavaWayLongestNodes = expanded;
        }
        if (lastTick - lavaWaySummaryAt >= 1200) {
            KindredMod.LOGGER.info("{} F-25c6h1 lava checks: {} since the last line ({} searched), {} ms in all, the longest {} ms ({} nodes) (F-25c6h1c)",
                    player.getName().getString(), lavaWayChecks, lavaWaySearches, String.format(java.util.Locale.ROOT, "%.2f", lavaWayNanos / 1.0e6),
                    String.format(java.util.Locale.ROOT, "%.2f", lavaWayLongest / 1.0e6), lavaWayLongestNodes);
            lavaWaySummaryAt = lastTick;
            lavaWayChecks = 0;
            lavaWaySearches = 0;
            lavaWayNanos = 0;
            lavaWayLongest = 0;
            lavaWayLongestNodes = 0;
        }
        return lavaWayVerdict;
    }

    /** A lava top the player sees: a clear line from its eye to a point on its surface, as a player sees one; never behind a block. */
    private static boolean seesLavaTop(net.minecraft.server.world.ServerWorld world, ServerPlayerEntity player, Vec3d eye, BlockPos cell) {
        for (double ox : new double[]{0, 0.3, -0.3}) for (double oz : new double[]{0, 0.3, -0.3}) {
            Vec3d surface = new Vec3d(cell.getX() + 0.5 + ox, cell.getY() + 0.85, cell.getZ() + 0.5 + oz);
            if (world.raycast(new net.minecraft.world.RaycastContext(eye, surface, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player)).getType() == net.minecraft.util.hit.HitResult.Type.MISS) return true;
        }
        return false;
    }

    /**
     * A creeper close by that is after the player or already hissing. One that could not be fought is left alone
     * for a while unless it comes within five blocks. One fought to no effect, neither touching the other, is left alone at
     * any distance (F-25c4er): on 8675309 in E-40's iteration 13 one on a ledge across lava, 4.2 off, was fought 771 times
     * in 198 game minutes. That one counts again only close by or with its fuse lit, to be stepped away from.
     */
    private CreeperEntity creeperAfter(ServerPlayerEntity player) {
        return player.getServerWorld().getEntitiesByClass(CreeperEntity.class, player.getBoundingBox().expand(8, 4, 8),
                        creeper -> creeper.isAlive() && (creeper.getTarget() == player || creeper.getFuseSpeed() > 0) && player.canSee(creeper)
                                && (leftAlone(player, creeper) ? tooNear(player, creeper)
                                        : ignoredFoes.getOrDefault(creeper.getUuid(), Long.MIN_VALUE) < lastTick || player.squaredDistanceTo(creeper) < 5 * 5))
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** A creeper left alone nearer than this is stepped away from: within three it lights, across lava or not (F-25c4er). */
    static final double CREEPER_ROOM = 3.5;
    /** At least this long between two steps away from one whose fuse is not lit, so they cannot take the work's place. */
    static final long STEP_AWAY_REST = 200;

    /** A creeper left alone that is stepped away from: its fuse lit, or too near, once in a while. */
    private boolean tooNear(ServerPlayerEntity player, CreeperEntity creeper) {
        return creeper.getFuseSpeed() > 0 || player.distanceTo(creeper) < CREEPER_ROOM && lastTick - steppedAwayAt >= STEP_AWAY_REST
                && lastTick >= runFailedUntil;
    }

    /** Away from a creeper it cannot get at, and the work that took it there set aside for as long as the creeper is (F-25c4er). */
    private Task stepAway(ServerPlayerEntity player, CreeperEntity creeper) {
        steppedAwayAt = lastTick;
        BlockPos at = workGiven == null ? null : position(workGiven.args());
        boolean beside = at != null && at.isWithinDistance(creeper.getPos(), CREEPER_ROOM + 1.5);
        if (beside) standoffs.of(creeper.getUuid()).ifPresent(aside -> setAside.merge(workGiven, aside.until(), Math::max));
        KindredMod.LOGGER.info("F-25c4er: {} steps away from the creeper it leaves alone, {} off{}{} (tick {})", player.getName().getString(),
                String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(creeper)), creeper.getFuseSpeed() > 0 ? ", its fuse lit" : "",
                beside ? "; set aside: " + workGiven.label() : "", lastTick);
        return runFrom(player, creeper);
    }

    /** The last fight's end, if it ended by itself: with no hit either way its foe is left alone (F-25c4er). */
    private void fightToNoEffect(NativePlayerBody body) {
        var end = body.takeFightEnd().orElse(null);
        if (end == null) return;
        var player = body.entity();
        // A hoglin has its own rules for one it cannot get at, a blaze and a ghast theirs (cover, out of its sight, the
        // back-off), and a player is fought by the match's.
        if (!(player.getServerWorld().getEntity(end.foe()) instanceof MobEntity mob) || mob instanceof net.minecraft.entity.mob.HoglinEntity
                || mob instanceof net.minecraft.entity.mob.ZoglinEntity || mob instanceof net.minecraft.entity.mob.BlazeEntity
                || mob instanceof net.minecraft.entity.mob.GhastEntity) return;
        if (end.touched()) {
            standoffs.touched(end.foe());
            return;
        }
        // One it lost from sight was not shown to be out of its reach: beyond four blocks it is left alone as before, and nearer
        // it is fought as it comes back, before its blow (staged, one answered only once in reach struck first). A creeper so
        // lost is let be, as it was fought nine times running on 707 in E-40's iteration 12.
        if (NativeFightAction.LOST_SIGHT.equals(end.why()) && !(mob instanceof CreeperEntity)) return;
        var aside = standoffs.toNoEffect(end.foe(), end.distance(), end.at().x, end.at().y, end.at().z, lastTick);
        KindredMod.LOGGER.info("F-25c4er: {} leaves the {} alone for {} ticks, {} off: fought {} time(s) with no hit either way, the last \"{}\" (tick {})",
                player.getName().getString(), Registries.ENTITY_TYPE.getId(mob.getType()).getPath(), aside.until() - aside.since(),
                String.format(java.util.Locale.ROOT, "%.1f", end.distance()), aside.count(), end.why(), lastTick);
    }

    /**
     * Whether {@code mob} is left alone still (F-25c4er): not once it hurts the player, comes nearer by itself, or its time is
     * up; nor, but for a creeper, once it is seen in reach of a blow, as one lost behind a corner close by comes back.
     */
    private boolean leftAlone(ServerPlayerEntity player, MobEntity mob) {
        var aside = standoffs.of(mob.getUuid()).orElse(null);
        if (aside == null) return false;
        boolean hurt = player.getAttacker() == mob && player.age - player.getLastAttackedTime() < lastTick - aside.since();
        boolean inReach = !(mob instanceof CreeperEntity) && player.distanceTo(mob) <= NativeFightAction.STRIKE_RANGE && player.canSee(mob);
        standoffs.look(mob.getUuid(), player.distanceTo(mob), mob.getX(), mob.getY(), mob.getZ(), hurt, inReach, lastTick).ifPresent(why ->
                KindredMod.LOGGER.info("F-25c4er: {} no longer leaves the {} alone, {} off, {} when it did: {} (tick {})", player.getName().getString(),
                        Registries.ENTITY_TYPE.getId(mob.getType()).getPath(), String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(mob)),
                        String.format(java.util.Locale.ROOT, "%.1f", aside.distance()), switch (why) {
                            case TIME_UP -> "its time is up";
                            case CAME_NEARER -> "it left its spot or came nearer";
                            case IN_REACH -> "it is in reach";
                            case HURT_BY_IT -> "it hurt the player";
                        }, lastTick));
        return standoffs.aside(mob.getUuid(), lastTick);
    }

    /** The label of the steps that get a player out of a hoglin's reach (E-07e). */
    static final String OUT_OF_REACH = "Out of the hoglin's reach";
    /** How far above a hoglin's feet a player's feet are out of its reach: its attack box is 1.4 high and grows no higher. */
    static final double HOGLIN_REACH_ABOVE = 2.0;
    /** A hoglin this near has no time left for a pillar: it is fought. */
    static final double HOGLIN_CLOSE = 4.0;
    /**
     * How far a hoglin's toss throws a player it struck in a fight, with a margin: within it, the fight is held through the
     * toss (F-25c6i1). Measured on main 23882534 (NativeHoglinFlipGameTests ×10): 24 tosses from blows 1.3 to 2.6 off threw the player at most
     * 2.1 to 5.4 off, one 6.8; every break-off fell at 4.00 to 4.39. 5.5 holds all but that one, which breaks off once and
     * goes up as the hoglin flip's six-off case does.
     */
    static final double HOGLIN_TOSS_HOLD = 5.5;
    /** How long after the hoglin's blow the hold lasts: vanilla keeps a player's attacker this long. */
    static final int HOGLIN_TOSS_HOLD_TICKS = 100;
    /** How near the blow the fight with it was last seen within HOGLIN_CLOSE for the blow to count as landed in that fight. */
    static final int TOSS_FOUGHT_GAP = 10;
    /** The hoglin last fought within HOGLIN_CLOSE ({@link #stopFor}), and when, in server ticks (a respawned body starts its age again): what the toss hold holds (F-25c6i1). */
    private java.util.UUID tossFoe;
    private long tossFoeAt = Long.MIN_VALUE / 2;
    /** The blow whose hold was last told, so it is told once a blow. */
    private int tossHoldTold = Integer.MIN_VALUE;
    /** Up out of a hoglin's reach this long with it in reach below, the player strikes it from there. */
    static final long TREED_TICKS = 600;
    /** Up there this long with a hoglin near but not after it, or after it from beyond strike reach (F-25c6f), the player goes on with its work. */
    static final long TREED_GIVE_UP = 1800;
    /** When the player got up out of a hoglin's reach, or -1. */
    private long treedSince = -1;
    /** The treed spell's decisions to wait and to strike from above (a decision, not a two-second wait: it is decided again often), its next "still on" note, and its last hoglin as seen (F-25c6f, log only). */
    private int treedWaits, treedStrikes;
    private long treedNextNote;
    private String treedLast = "";

    /**
     * The hoglin a treed player is kept up by, as the spell's line gives it (F-25c6f, log only): its kind, how far off
     * (and across, on the level), how far below, whether it is after the player or only near, whether it is in strike
     * reach (3 blocks), and whether the player is armed.
     */
    private String treedSeen(ServerPlayerEntity player, net.minecraft.entity.mob.MobEntity hoglin, boolean targeted) {
        double dx = hoglin.getX() - player.getX(), dz = hoglin.getZ() - player.getZ();
        return String.format(java.util.Locale.ROOT, "%s %.1f away (%.1f across), %.1f below, %s, %s; armed %s",
                net.minecraft.registry.Registries.ENTITY_TYPE.getId(hoglin.getType()).getPath(), player.distanceTo(hoglin),
                Math.sqrt(dx * dx + dz * dz), player.getY() - hoglin.getY(), targeted ? "after it" : "near, not after it",
                player.squaredDistanceTo(hoglin) <= 3.0 * 3.0 ? "in strike reach" : "out of strike reach", armed(player) ? "yes" : "no");
    }

    /** The treed spell's end, as the decision ended it: no hoglin after the player, nor one near within the give-up time. */
    private void treedOver(ServerPlayerEntity player) {
        KindredMod.LOGGER.info("{} treed spell over at {} after {} ticks, {} wait decision(s), {} strike(s); last: {}", player.getName().getString(),
                player.getBlockPos().toShortString(), lastTick - treedSince, treedWaits, treedStrikes, treedLast);
    }

    /** A hoglin or a zoglin after this player and in sight, the nearest. */
    private net.minecraft.entity.mob.MobEntity hoglinAfter(ServerPlayerEntity player) {
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 6, 16),
                        mob -> Threats.tosses(mob) && mob.isAlive() && mob.getTarget() == player && player.canSee(mob) && !leftBe(player, mob))
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** A hoglin or a zoglin near enough to see this player and come back for it, whatever it is after now. */
    private net.minecraft.entity.mob.MobEntity hoglinNear(ServerPlayerEntity player) {
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 8, 16),
                        mob -> Threats.tosses(mob) && mob.isAlive() && player.canSee(mob) && !leftBe(player, mob))
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** A hoglin a treed spell gave up on (F-25c6f), left be for a while unless it has closed in. */
    private boolean leftBe(ServerPlayerEntity player, net.minecraft.entity.mob.MobEntity mob) {
        return ignoredFoes.getOrDefault(mob.getUuid(), Long.MIN_VALUE) >= lastTick && player.squaredDistanceTo(mob) > HOGLIN_CLOSE * HOGLIN_CLOSE;
    }

    /** Already out of {@code hoglin}'s reach: its feet far enough below the player's. */
    static boolean outOfReach(ServerPlayerEntity player, net.minecraft.entity.mob.MobEntity hoglin) {
        return player.getY() - hoglin.getY() >= HOGLIN_REACH_ABOVE - 0.01;
    }

    /**
     * Up out of {@code hoglin}'s reach and waited out there: a block of its own under its feet at the top of each
     * jump until its feet are two above the hoglin's, then still. Empty with no head room or no block to spare.
     */
    private Optional<Task> outOfReach(NativePlayerBody body, net.minecraft.entity.mob.MobEntity hoglin) {
        var player = body.entity();
        var world = player.getServerWorld();
        // Mid-jump between steps: the cell it is about to land in, which the step waits for.
        BlockPos feet = player.getBlockPos();
        for (int down = 0; down < 2 && !player.isOnGround() && passable(world, feet.down()); down++) feet = feet.down();
        if (!passable(world, feet.up(2))) return Optional.empty();
        var inventory = player.getInventory();
        int slot = -1;
        for (int s = 0; s < 36 && slot < 0; s++) if (SEALING.contains(inventory.getStack(s).getItem())) slot = s;
        if (slot < 0) return Optional.empty();
        if (slot >= 9) return Optional.of(swapToHotbar(body, slot, OUT_OF_REACH + ": ready a block"));
        return Optional.of(new Task("native_pillar", coords(feet, Map.of("slot", String.valueOf(slot))), OUT_OF_REACH + ": pillar up"));
    }

    /** How long a heading taken on a way off is kept for the next decision (F-25c4dh5): a back-off's own spell. */
    static final long WAY_OFF_KEEP = 100;
    /** How many cells along a heading must be walkable for it to count as a way off. */
    static final int WAY_OFF_CELLS = 4;
    /** The heading last taken on a way off, kept while it still gains and can be walked; -1 for none. */
    private int wayOffHeading = -1;
    /** When it was last taken. */
    private long wayOffAt = Long.MIN_VALUE;
    /** Whether this spell's turn for ground has been told. */
    private boolean wayOffTold;
    /** Whether the last way off was turned for ground rather than straight away. */
    private boolean wayOffTurned;
    /**
     * How far a turned back-off aims: in f29e-on-505-echo-43893 a turned back-off at ten carried the player sixteen to
     * twenty blocks across a cave with the zombie keeping pace and striking, where straight away ended at the wall in three
     * or four and it dug in. At six it gets off the wall, near the straight one's own few blocks.
     */
    static final int TURNED_REACH = 6;

    /**
     * The direction to get away along, {@code away} straight from the threat (F-25c4dh5): {@code away} itself where the
     * first few cells that way can be walked, else the walkable heading nearest it that still gains, the one taken last
     * while it still gains and can be walked; straight away itself is never kept, so on open ground nothing changes. None, or a
     * shooter after it: {@code away}, as before, and the walk is refused as it was.
     */
    private Vec3d wayOff(ServerPlayerEntity player, Vec3d away, String what) {
        wayOffTurned = false;
        // With a shooter after it, no turn: a walk along the turned heading kept it in the line of fire, where main's straight
        // back-off was refused and cover taken (e40c1-eed2dc5-8675309-echo-173225, twice shot in dh5's first gate).
        if (shooterAfter(player)) {
            wayOffHeading = -1;
            return away.normalize();
        }
        var navigator = new NativeNavigator(player.getServerWorld());
        boolean spell = wayOffAt > Long.MIN_VALUE && lastTick - wayOffAt <= WAY_OFF_KEEP;
        if (!spell) wayOffTold = false;
        int straight = WayOffHeading.nearest(away.x, away.z);
        var chosen = WayOffHeading.choose(away.x, away.z, i -> walkable(navigator, player, i), spell ? wayOffHeading : -1);
        if (chosen.isEmpty()) {
            wayOffHeading = -1;
            return away.normalize();
        }
        int heading = chosen.getAsInt();
        // Straight away is taken as it always was; only a turn is kept for the next decision.
        if (heading == straight) {
            wayOffHeading = -1;
            return away.normalize();
        }
        wayOffHeading = heading;
        wayOffAt = lastTick;
        wayOffTurned = true;
        if (!wayOffTold) {
            wayOffTold = true;
            KindredMod.LOGGER.info("{} heading turned for ground: {} straight away is {} degrees, not walkable; takes {} degrees", player.getName().getString(),
                    what, Math.round(straight * 360.0 / WayOffHeading.HEADINGS), Math.round(heading * 360.0 / WayOffHeading.HEADINGS));
        }
        double[] unit = WayOffHeading.unit(heading);
        return new Vec3d(unit[0], 0, unit[1]);
    }

    /** A shooter after the player within the back-off's own reach of sixteen blocks, as {@link #defend} tells them apart. */
    private static boolean shooterAfter(ServerPlayerEntity player) {
        return !Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 6, 16),
                mob -> mob.isAlive() && mob.getTarget() == player && Threats.ranged(mob), player, "shooter after").isEmpty();
    }

    /**
     * Whether the first {@link #WAY_OFF_CELLS} cells along heading {@code i} from the player's feet can be walked, by the
     * route finder's own reading: each a stand level with the last, a step up with head room, or a drop no deeper than
     * {@link NativeNavigator#MAX_SAFE_DROP}; a corner cut only with one side of it open. Local blocks only.
     */
    private static boolean walkable(NativeNavigator navigator, ServerPlayerEntity player, int i) {
        double[] unit = WayOffHeading.unit(i);
        BlockPos at = player.getBlockPos();
        for (int k = 1; k <= WAY_OFF_CELLS; k++) {
            int x = (int) Math.floor(player.getX() + unit[0] * k), z = (int) Math.floor(player.getZ() + unit[1] * k);
            if (x == at.getX() && z == at.getZ()) continue;
            if (Math.abs(x - at.getX()) > 1 || Math.abs(z - at.getZ()) > 1) return false;
            BlockPos level = new BlockPos(x, at.getY(), z);
            if (x != at.getX() && z != at.getZ()
                    && !(navigator.clear(new BlockPos(x, at.getY(), at.getZ())) || navigator.clear(new BlockPos(at.getX(), at.getY(), z)))) return false;
            BlockPos next = navigator.standable(level) ? level
                    : navigator.standable(level.up()) && navigator.passable(at.up(2)) ? level.up() : null;
            // Down off an edge no deeper than the route finder itself drops, the body's two cells open on the way.
            for (int d = 1; next == null && d <= NativeNavigator.MAX_SAFE_DROP && navigator.passable(level.down(d - 1))
                    && navigator.passable(level.down(d - 1).up()); d++) {
                if (navigator.standable(level.down(d))) next = level.down(d);
            }
            if (next == null) return false;
            at = next;
        }
        return true;
    }

    /** Sprint a dozen blocks away from a creeper, along ground it can walk; beyond seven its fuse goes out. */
    private Task runFrom(ServerPlayerEntity player, CreeperEntity creeper) {
        Vec3d away = player.getPos().subtract(creeper.getPos()).multiply(1, 0, 1);
        if (away.lengthSquared() < 1.0E-4) away = player.getRotationVector().multiply(-1, 0, -1);
        return runFrom(player, away);
    }

    /** The same run, {@code away} from where the danger lies, by the same safe heading ({@link #wayOff}). */
    private Task runFrom(ServerPlayerEntity player, Vec3d away) {
        away = wayOff(player, away, "run from creeper").multiply(12);
        BlockPos target = BlockPos.ofFloored(player.getX() + away.x, player.getY(), player.getZ() + away.z);
        return new Task("native_goto", coords(target, Map.of("range", "3", "partial", "true", "sprint", "true")), "Run from creeper");
    }

    /** How long a fuse heard is acted on: a creeper's whole fuse, 30 ticks (E-71f1a). */
    static final long HISS_HEARD_FOR = 30;
    static final String HISS_HEARD_STOP = "A creeper's fuse heard close by; run first";
    /** The last creeper's fuse heard near: when, which eighth of a turn, and that way as a unit vector (E-71f1a). */
    private long hissHeardTick = Long.MIN_VALUE / 2, hissSaid = Long.MIN_VALUE / 2;
    private dev.kindred.core.hearing.HeardSound.Bearing hissBearing = dev.kindred.core.hearing.HeardSound.Bearing.AHEAD;
    private double hissDx, hissDz;

    /**
     * What the player heard this tick (E-71f, its own connection's sounds as kind, bearing and band), with the way it faced
     * as it heard them: a creeper's fuse heard near is kept, as the way it lay then (E-71f1a). Not while a creeper is in
     * sight: that one's own fuse, which the seen creeper's run or fight answers, and which, once that creeper is killed,
     * is no fuse to run from. An explosion heard after it ends it: its fuse has run out. Nothing else is read.
     */
    void heard(ServerPlayerEntity player, java.util.Collection<dev.kindred.core.hearing.HeardSound> sounds, long tick) {
        for (var s : sounds) {
            if (s.kind() == dev.kindred.core.hearing.HeardSound.Kind.EXPLOSION) { hissHeardTick = Long.MIN_VALUE / 2; continue; }
            if (s.kind() != dev.kindred.core.hearing.HeardSound.Kind.CREEPER_HISS || s.band() != dev.kindred.core.hearing.HeardSound.Band.NEAR) continue;
            if (creeperAfter(player) != null) { hissHeardTick = Long.MIN_VALUE / 2; continue; }
            double[] d = dev.kindred.core.hearing.Hearing.direction(s.bearing(), player.getYaw());
            hissDx = d[0];
            hissDz = d[1];
            hissBearing = s.bearing();
            hissHeardTick = tick;
        }
    }

    /** A creeper's fuse heard near within its fuse's length, and no creeper in sight to run from instead. */
    private boolean hissHeard() {
        return lastTick - hissHeardTick <= HISS_HEARD_FOR;
    }

    /** The nearest skeleton-like shooter after the player with a clear line of fire to it. */
    private static MobEntity shooter(ServerPlayerEntity player) {
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(20, 10, 20),
                        mob -> mob.isAlive() && mob.getTarget() == player && Threats.ranged(mob) && player.canSee(mob), player, "shooter")
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** Block the first open cell beside the player's head or feet along the line from {@code shooter} to it. */
    /** A block between the player and the nearest mob after it, when there is nowhere to back off to. */
    private Optional<Task> coverFromHunters(NativePlayerBody body) {
        var player = body.entity();
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 6, 16),
                        mob -> mob.isAlive() && mob.getTarget() == player && !Threats.airborne(mob), player, "cover")
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).flatMap(mob -> cover(body, mob));
    }

    /**
     * Cover from the nearest mob after it whose line to it a block can still close, nearest first (F-25c4ee (a)): the
     * nearest may already be behind a wall, its line closed, as the skeleton in e40c12 #8 was, and the spider coming on.
     */
    private Optional<Task> coverFromAnyHunter(NativePlayerBody body) {
        var player = body.entity();
        for (MobEntity mob : Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 6, 16),
                        m -> m.isAlive() && m.getTarget() == player && !Threats.airborne(m), player, "cover")
                .stream().sorted(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).toList()) {
            Optional<Task> wall = cover(body, mob);
            if (wall.isPresent()) return wall;
        }
        return Optional.empty();
    }

    private Optional<Task> cover(NativePlayerBody body, net.minecraft.entity.LivingEntity shooter) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        Vec3d eye = player.getEyePos();
        Vec3d toward = shooter.getEyePos().subtract(eye).normalize();
        for (double d = 0.5; d <= 1.75; d += 0.25) {
            BlockPos cell = BlockPos.ofFloored(eye.add(toward.multiply(d)));
            if (cell.equals(feet) || cell.equals(feet.up())) continue;
            if (!opening(world, cell)) return Optional.empty(); // Something already stands in the way.
            // A cell a mob's box is in takes no block, nor one refused so just now: on down the line (F-25c4eb). A cell its own
            // box is in is tried once, refused, and passed over a while as any refused cell is: passed over at once, a blaze
            // above it left no cell on the line, and it kept behind cover with no block put up (F-25c6i3e's ALIGHT, stacked).
            // Its own body reaches into it, where vanilla puts no block: to the middle of its own block first, then the block (F-25c6i12).
            // Not before a creeper: its fuse is 30 ticks, and a step takes some of them.
            if (!(shooter instanceof net.minecraft.entity.mob.CreeperEntity) && ownBodyIn(player, cell)) {
                Optional<Task> middle = toTheMiddle(player, "Take cover from " + Registries.ENTITY_TYPE.getId(shooter.getType()).getPath());
                if (middle.isPresent()) {
                    coverRefused.remove(cell.asLong()); // What was in its way is gone once it is there: tried again at once, not passed over (F-25c6i12).
                    return middle;
                }
            }
            if (refusedForCover(cell)) continue;
            String body0 = bodyIn(world, cell, player);
            if (body0 != null) {
                // Log only: so a gate can tell where cover went past a cell for a body (the lead's, for F-25c4eb's gate).
                KindredMod.LOGGER.info("F-25c4eb: {} passed over {}: {}", player.getName().getString(), cell.toShortString(), body0);
                continue;
            }
            String label = "Take cover from " + Registries.ENTITY_TYPE.getId(shooter.getType()).getPath();
            Optional<Task> place = placeBlock(body, cell, label);
            // Nothing to set it against in the open: build up from the block below it first.
            if (place.isEmpty() && !cell.down().equals(feet) && opening(world, cell.down())) place = placeBlock(body, cell.down(), label);
            return place;
        }
        return Optional.empty();
    }

    /**
     * The living body other than {@code self} whose box is in {@code cell}, where vanilla puts no block, named; null when none
     * is (F-25c4eb). Its own box is left to the refusal and its strike-off.
     */
    private static String bodyIn(ServerWorld world, BlockPos cell, ServerPlayerEntity self) {
        return world.getEntitiesByClass(net.minecraft.entity.LivingEntity.class, new net.minecraft.util.math.Box(cell),
                e -> e != self && e.isAlive() && !e.isSpectator()).stream().findFirst()
                .map(e -> e instanceof ServerPlayerEntity ? e.getName().getString() : Registries.ENTITY_TYPE.getId(e.getType()).getPath()).orElse(null);
    }

    /** Whether the player's own body reaches into that cell. */
    private static boolean ownBodyIn(ServerPlayerEntity player, BlockPos cell) {
        return new Box(cell).intersects(player.getBoundingBox());
    }

    /** How near its block's middle it stops to put a block beside it: its half width, 0.3, and this are under a half (F-25c6i12). */
    private static final double MIDDLE = 0.15;
    private long middleAskedAt = Long.MIN_VALUE / 2;

    /**
     * A step to the middle of the block it stands on, for a block to go in beside it (F-25c6i12); empty with no ground under that middle, off the
     * ground, or one asked for in the last {@value #COVER_REFUSED_FOR} ticks. It never leaves its own block, so it goes over no edge and no nearer lava. Not in a passage
     * {@link #holeUp} could wall it into: there a block goes up as soon without it, one cell on.
     */
    private Optional<Task> toTheMiddle(ServerPlayerEntity player, String label) {
        BlockPos feet = player.getBlockPos();
        if (!player.isOnGround() || lastTick - middleAskedAt < COVER_REFUSED_FOR || !new NativeNavigator(player.getServerWorld()).standable(feet)
                || underground(player) && sealable(openings(player.getServerWorld(), feet))) return Optional.empty();
        middleAskedAt = lastTick;
        KindredMod.LOGGER.info("{} steps to the middle of its block at {}, {} from it, for its cover to go in beside it (F-25c6i12)", player.getName().getString(), feet.toShortString(),
                String.format(java.util.Locale.ROOT, "%.2f", Math.hypot(player.getX() - feet.getX() - 0.5, player.getZ() - feet.getZ() - 0.5)));
        return Optional.of(new Task("native_goto", coords(feet, Map.of("range", "0", "centre_within", String.valueOf(MIDDLE))), label + ": to the middle"));
    }

    /** Whether {@code cell} was refused for cover "no effect or obstructed" in the last {@value #COVER_REFUSED_FOR} ticks (F-25c4eb). */
    private boolean refusedForCover(BlockPos cell) {
        Long at = coverRefused.get(cell.asLong());
        return at != null && lastTick - at < COVER_REFUSED_FOR;
    }

    /**
     * One owned stone or dirt block into {@code cell}, or with none sand or gravel over solid ground, against any solid face
     * that is not the player's own space.
     */
    private Optional<Task> placeBlock(NativePlayerBody body, BlockPos cell, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // Only where it may change the world: in a faction world another faction's land or a safe zone is no one's to
        // seal, and the territory guard refused each block put there (in RUNNER 2's `factions-e40a16seeds-d5057a4`, on 505,
        // 29 refused seals of a shelter in the hub). Its other openings, outside them, are sealed as before.
        if (blocked(cell) || eyeDistance(player, cell) > 5.0 || !mayWork(player, cell)) return Optional.empty();
        var inventory = player.getInventory();
        int slot = wayBlockSlot(inventory);
        // With none of those, sand or gravel into a cell over solid ground, where it rests: a desert dug by hand gives nothing
        // else, and its night shelter was left open (in the live run on `91c1290` Kindred, its staircase unsealed, was killed
        // by a husk come down it; F-25c4aq). Never over an open cell, which it would fall through, onto the player below.
        if (slot < 0 && !passable(world, cell.down())) {
            for (int s = 0; s < 36 && slot < 0; s++) if (RESTING.contains(inventory.getStack(s).getItem())) slot = s;
        }
        if (slot < 0) return Optional.empty();
        // The swap named for what the block is for: a block readied to take cover or hole up is that step, which a mob on
        // it does not stop, as the weapon taken to hand is not (F-25c4cv). Readied under the one name, it was stopped "A
        // hostile mob is attacking; fight back first" 25 to 35 times a run in the corpus's kindred-21883, never reached its
        // hotbar, and it fought on outmatched until a zombie killed it (E-71e).
        if (slot >= 9) return Optional.of(swapToHotbar(body, slot, label + ": ready a block"));
        for (Direction side : Direction.values()) {
            BlockPos support = cell.offset(side.getOpposite());
            if (support.equals(feet) || support.equals(feet.up())) continue;
            if (world.getBlockState(support).getCollisionShape(world, support).isEmpty()) continue; // Nothing to place against.
            // Reach is to the face clicked, as for a player: the top of the block below can be in reach when the cell's centre is not.
            Vec3d face = Vec3d.ofCenter(support).add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5);
            if (player.getEyePos().distanceTo(face) > 4.5) continue;
            return Optional.of(new Task("native_place", coords(cell, Map.of("side", side.asString(), "slot", String.valueOf(slot))), label));
        }
        return Optional.empty();
    }

    /**
     * Fill the few openings around where the player waits out the night with an owned stone or dirt block, so
     * nothing walks or shoots in. A spot with more openings than a staircase or tunnel leaves is a cave and is left.
     */
    private Optional<Task> seal(NativePlayerBody body) {
        return seal(body, java.util.Set.of());
    }

    /** As {@link #seal(NativePlayerBody)}, leaving {@code keep} open (the room dug for its bed, E-70a). */
    private Optional<Task> seal(NativePlayerBody body, java.util.Set<BlockPos> keep) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // The shelter is every cell its body stands in: across the line between two, both. Sealed from the edge of one
        // cell, the other was an opening its own body filled, each block put there refused as obstructed, and the cell it
        // stood in changed as it moved: in E-40's iteration 9 (`e40a9-dd9b037`) on 404 Sol sealed the two cells of its
        // pocket by turns for 14 stuck spells (F-25c4bt). Their openings are sealed instead, neither of the cells themselves.
        var box = player.getBoundingBox();
        var occupied = new java.util.ArrayList<BlockPos>();
        for (BlockPos cell : BlockPos.iterate(BlockPos.ofFloored(box.minX, feet.getY(), box.minZ),
                BlockPos.ofFloored(box.maxX - 1.0E-6, feet.getY(), box.maxZ - 1.0E-6))) {
            if (cell.equals(feet) || passable(world, cell) && passable(world, cell.up())) occupied.add(cell.toImmutable());
        }
        var open = waysIn(world, occupied, keep);
        if (open.isEmpty() || open.size() > 2 + 2 * occupied.size()) return Optional.empty();
        for (BlockPos cell : open) {
            Optional<Task> place = placeBlock(body, cell, "Seal the shelter at " + cell.toShortString());
            if (place.isPresent()) return place;
        }
        return Optional.empty();
    }

    /** The openings round the cells its body stands in, other than those cells and {@code keep}: the ways in left. */
    private static java.util.LinkedHashSet<BlockPos> waysIn(ServerWorld world, List<BlockPos> occupied, java.util.Set<BlockPos> keep) {
        var open = new java.util.LinkedHashSet<BlockPos>();
        for (BlockPos cell : occupied) {
            for (BlockPos gap : openings(world, cell)) if (!occupied.contains(gap) && !occupied.contains(gap.down()) && !keep.contains(gap)) open.add(gap);
        }
        return open;
    }

    /**
     * The ways into its pocket and the room for its bed, other than the pocket and the room themselves (F-25c4di1): from the
     * cell its feet are in and from each half of the bed's room, at foot and head and over the head.
     */
    private static java.util.Set<BlockPos> waysIntoBedPocket(ServerWorld world, BlockPos feet, List<BlockPos> room) {
        var inside = new java.util.HashSet<BlockPos>(room);
        inside.add(feet);
        inside.add(feet.up());
        var open = new java.util.LinkedHashSet<BlockPos>();
        for (BlockPos cell : List.of(feet, room.get(0), room.get(2))) {
            for (BlockPos gap : openings(world, cell)) if (!inside.contains(gap)) open.add(gap);
        }
        return open;
    }

    /** How deep a night's shelter is, as it has seen its depth (F-22c135a): the night's dig-in goes three down (F-25c4bx). */
    static final int NIGHT_SHELTER_DEPTH = 6;

    /** Where it last dug in tonight; cleared by day. */
    private BlockPos nightShelterAt;

    /**
     * Dug in for the night, not down in a mine or a cave: within a night shelter's depth of the ground's top over it,
     * or by where it dug in tonight (under a hillside the ground's top is the hill's).
     */
    /** Whether it is dug in for the night: night, its shelter sealed, and it inside it. */
    boolean dugInForTheNight(ServerPlayerEntity player) {
        return night(player.getServerWorld()) && nightShelterAt != null && sheltered(player) && inNightShelter(player);
    }

    // ------------------------------------------------------------------ nights in its own bed (E-70a)

    /** Whether its nights are spent in bed (E-70a), and whether its home bed is in reach tonight: the runtime's say. */
    private boolean bedNights, homeInReach;
    /** The head of the bed it set down for the night, to take back up in the morning; null when none of its stands. */
    private BlockPos carriedBedAt;
    /** The foot it last set its bed down at, until the bed is seen there. */
    private BlockPos bedGoingAt;
    /** The times it has lain down tonight in the bed it carries and not fallen asleep (a mob about, say). */
    private int bedTries;
    /** The two cells, beside its pocket, its bed goes in tonight: chosen before the pocket is sealed, so left open. */
    private List<BlockPos> bedRoomFor;
    private Direction bedRoomWay;
    /**
     * The bed it set down and was standing at its last death, the death's place and cause, and until when it may still be
     * woken there: on waking within reach of it, it takes the bed up (F-25c4di1).
     */
    private BlockPos wakeBedAt, wakeBedDeath;
    private String wakeBedCause;
    private long wakeBedUntil = -1;
    private boolean wakeBedSaid;
    /**
     * Woken at a bed it had left behind (F-25c6k8, part b; the runtime's say): counted as carried again, and taken up first,
     * as one it was carrying at its death is. One break; refused, it is the morning chore's, set aside there after a few.
     */
    void wokeAtLeftBed(ServerPlayerEntity player, BlockPos bed) {
        if (wakeBedAt != null) return; // Still carried at its death: F-25c4di1's own.
        carriedBedAt = bed.toImmutable();
        wakeBedAt = carriedBedAt;
        var last = deathsSeen.peekLast();
        wakeBedDeath = last == null ? player.getBlockPos().toImmutable() : last.pos();
        wakeBedCause = last == null ? "?" : last.cause();
        wakeBedUntil = Math.max(lastTick, player.getServerWorld().getServer().getTicks()) + WAKE_BED_WINDOW;
        wakeBedSaid = false;
        KindredMod.LOGGER.info("F-25c6k8b entry: {} woken below ground at {} by a bed it had left at {}: to take it up", player.getName().getString(),
                player.getBlockPos().toShortString(), bed.toShortString());
    }

    static final String WAKE_BED_LABEL = "Take its bed back up: woken at it after its death";

    /** Its bed set down for the night: the step's label, as the runtime hears how it went. */
    static final String BED_DOWN_LABEL = "Set its bed down in its pocket for the night";
    /** Refusals of setting its bed down tonight, and until when it is not offered again (F-25c4di1c). */
    private int bedDownRefusals;
    private long bedDownAgainAt = -1;
    /** A while between tries at setting its bed down after a refusal, and the refusals after which it gives the night up. */
    static final long BED_DOWN_BACKOFF = 200;
    static final int BED_DOWN_REFUSALS = 3;
    /** Steps clear of its bed's room tonight, and the most a night (F-25c4di1d). */
    private int bedClearTries;
    static final int BED_CLEAR_TRIES = 3;

    /**
     * One of its bed's own steps has run, as the runtime saw it end. The one break of its bed on waking (F-25c4di1), however it
     * went, is not offered again. A set-down that did not go is offered again only after {@value #BED_DOWN_BACKOFF} ticks,
     * and after {@value #BED_DOWN_REFUSALS} in a night not again that night (F-25c4di1c): vanilla sets no bed down where an
     * entity stands in its cells, and says nothing, so the spot refuses it again and again while nothing about it changes.
     */
    void bedTaskEnded(Task task, boolean completed) {
        bedTaskEnded(task, completed, "");
    }

    /**
     * As {@link #bedTaskEnded(Task, boolean)}, with why a step that did not go did not. A set-down refused with nothing
     * placed, its inventory changed meanwhile, is offered again at once and not counted, a couple of times a night's cell
     * (F-25c4eg): counted, it waited {@value #BED_DOWN_BACKOFF} ticks, and three such gave the night up. Its verdict, for
     * {@link #taskFinished}.
     */
    StaleRetry.Verdict bedTaskEnded(Task task, boolean completed, String why) {
        if (task == null) return StaleRetry.Verdict.OTHER;
        if (WAKE_BED_LABEL.equals(task.label())) wakeBedAt = null;
        if (OPEN_BED_WAY_LABEL.equals(task.label())) {
            if (completed) bedOpenings++;
            // The doorway's other block is pending until its own break has ended, so that no take-up is offered through a
            // gap one high in the meantime (the walled fixture, 1 of 3 on main 8d4d30c2 merged in: its bed broken from
            // outside, the drop out of reach).
            BlockPos at = position(task.args());
            if (!completed || at != null && at.equals(bedDoorway)) bedDoorway = null;
        }
        // A morning take-up, or a block opened toward it, that did not go: set aside with the walk (F-25c4di1g). Each time it
        // was offered again on the next tick, refused again: 10,958 times in ten game minutes on iteration 26's 20261030 Echo.
        if ((MORNING_BED_LABEL.equals(task.label()) || OPEN_BED_WAY_LABEL.equals(task.label())) && !completed && carriedBedAt != null) {
            setBedAside("its take-up refused");
        }
        StaleRetry.Verdict stale = StaleRetry.Verdict.OTHER;
        if (BED_DOWN_LABEL.equals(task.label()) && !completed && position(task.args()) != null) {
            stale = staleRetry.refused(position(task.args()).asLong(), why, lastTick);
        }
        if (stale == StaleRetry.Verdict.RETRY) event("its bed refused with nothing placed, its inventory changed meanwhile; tried again at once");
        else if (BED_DOWN_LABEL.equals(task.label()) && !completed) {
            bedDownRefusals++;
            bedDownAgainAt = lastTick + BED_DOWN_BACKOFF;
            event(bedDownRefusals >= BED_DOWN_REFUSALS ? "gives up setting its bed down tonight: refused " + bedDownRefusals + " times"
                    : "its bed refused where it would set it down; tried again in a while");
        }
        return stale;
    }
    /** How long after a death its waking at its bed counts as just after it: the respawn, and a few seconds. */
    private static final long WAKE_BED_WINDOW = 600;
    /** A night spent holed up with no bed to sleep in: a bed is wanted first thing (E-70a). */
    private boolean bedUrgent;
    /** What it last said of keeping its bed in its pack for want of a closed pocket, so it is said once. */
    private String lastBedKept;
    /** What it last said of staying up for night work, so it is said once a night. */
    private String lastNightWork;
    /** Lying down in the bed it carries more often than this in a night, it gives the night up to its other work. */
    private static final int BED_TRIES = 4;

    /** The runtime's say on its nights (E-70a): spent in bed, and whether its home bed is in reach tonight. */
    void nights(boolean inBed, boolean homeInReach) {
        this.bedNights = inBed;
        this.homeInReach = homeInReach;
    }

    /**
     * Work that only the night gives, declared by what it is after (E-70a): ender pearls from endermen, on the stronghold
     * leg's pearl hunt in the Overworld. Then it stays up, and says so.
     */
    boolean nightWork(ServerPlayerEntity player) {
        return player.getServerWorld().getRegistryKey() == net.minecraft.world.World.OVERWORLD
                && stronghold.stage() == dev.kindred.core.survival.StrongholdRunPlanner.Stage.PEARLS;
    }

    /** A bed is a standing want while its nights are spent in bed (E-70a). */
    boolean bedWanted() { return bedNights; }

    /** A night was spent holed up for want of a bed: one is wanted first thing (E-70a). */
    boolean bedUrgent() { return bedNights && bedUrgent; }

    /** The head of the bed it set down for the night and has not taken back up yet, or null; one just set down counts. */
    BlockPos carriedBed(ServerWorld world) {
        seeCarriedBed(world);
        return carriedBedAt;
    }

    /** Its bed seen where it set it down: its head kept, the half whose breaking drops the bed where it stands. */
    private void seeCarriedBed(ServerWorld world) {
        if (bedGoingAt == null || !world.isChunkLoaded(bedGoingAt) || !world.getBlockState(bedGoingAt).isIn(BlockTags.BEDS)) return;
        var state = world.getBlockState(bedGoingAt);
        carriedBedAt = state.get(net.minecraft.block.BedBlock.PART) == net.minecraft.block.enums.BedPart.HEAD ? bedGoingAt
                : bedGoingAt.offset(state.get(net.minecraft.block.BedBlock.FACING)).toImmutable();
        bedGoingAt = null;
        nightBeds.noted(new dev.kindred.core.survival.NightBeds.Bed(world.getRegistryKey().getValue().toString(), cell(carriedBedAt), bedKind(state)));
    }

    /** The beds it set down for a night and has not taken back up (F-25c6k8, part b), kept in its memory of the world. */
    private final dev.kindred.core.survival.NightBeds nightBeds = new dev.kindred.core.survival.NightBeds();

    dev.kindred.core.survival.NightBeds nightBeds() { return nightBeds; }

    static String bedKind(BlockState state) { return Registries.BLOCK.getId(state.getBlock()).toString(); }

    /** What its memory of the world keeps of them, and that read back. */
    PlayerMemoryStore.Memory rememberNightBeds(PlayerMemoryStore.Memory into) {
        for (var bed : nightBeds.kept()) into.nightBeds.add(new PlayerMemoryStore.NightBed(bed.dimension(), bed.head().x(), bed.head().y(), bed.head().z(), bed.kind()));
        return into;
    }

    void recallNightBeds(PlayerMemoryStore.Memory memory) {
        var kept = new java.util.ArrayList<dev.kindred.core.survival.NightBeds.Bed>();
        for (var bed : memory.nightBeds) if (bed != null) kept.add(new dev.kindred.core.survival.NightBeds.Bed(bed.dimension(), new Cell(bed.x(), bed.y(), bed.z()), bed.kind()));
        nightBeds.loaded(kept);
    }

    /**
     * Its night with home out of reach, in the bed it carries (E-70a): dug in and its pocket sealed, as for any night,
     * then its own bed set down in the pocket (its spawn moves there, as vanilla moves it), slept in, and in the morning
     * taken back up. With no bed to hand, nothing here: the night is the hole-up it always was, and a bed is wanted
     * first thing. Never a bed it did not set down itself, never in the Nether or the End, and never while its spawn is
     * the bed it set by the End portal.
     */
    Optional<Task> carriedBedNight(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (world.getRegistryKey() != net.minecraft.world.World.OVERWORLD) return Optional.empty();
        // Called by the runtime for a player with no goal too, whose plan never runs: the server's tick, as the plan has it.
        lastTick = Math.max(lastTick, world.getServer().getTicks());
        boolean sleepable = dev.kindred.core.survival.Nights.sleepTime(world.getTimeOfDay(), world.isThundering());
        bedOwner = player.getName().getString();
        seeCarriedBed(world);
        if (carriedBedAt != null && (!world.isChunkLoaded(carriedBedAt) || !world.getBlockState(carriedBedAt).isIn(BlockTags.BEDS))) {
            if (world.isChunkLoaded(carriedBedAt)) nightBeds.struck(world.getRegistryKey().getValue().toString(), cell(carriedBedAt));
            carriedBedAt = null;
        }
        if (bedSlot(player) >= 0) bedUrgent = false;
        // Woken with nothing at its own bed just after a death (F-25c4di1): the bed taken up at once, from where it wakes,
        // by one break of its own hand, and back in its pack by vanilla's drop and pickup; its next death wakes it
        // elsewhere, by vanilla's own rule. Not put off for a mob about, as the morning chore is: in E-40 iteration 23
        // (`e40a23-3115b1c`) 101 Sol died 12 times in the caves round its bed at −377, 31, −143, woke there each time with
        // nothing, and a hostile was always within 16 of it. One break only: refused, the bed waits for the morning chore.
        // Offered until that one break has run (the runtime's word: bedTaskEnded), its bed is gone, it is out of reach of
        // it, or the window is past.
        if (wakeBedAt != null && !player.isSleeping()) {
            BlockPos bed = wakeBedAt;
            boolean inReach = carriedBedAt != null && carriedBedAt.equals(bed)
                    && player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(bed)) <= 4.5 * 4.5;
            if (!inReach || lastTick > wakeBedUntil || !player.isAlive()) {
                wakeBedAt = null;
            } else {
                if (!wakeBedSaid) {
                    wakeBedSaid = true;
                    event("takes up its bed at " + bed.toShortString() + ": woken at it after its death at " + wakeBedDeath.toShortString());
                    KindredMod.LOGGER.info("{} takes up its bed at {}: woken at it after its death at {} ({})", player.getName().getString(),
                            bed.toShortString(), wakeBedDeath.toShortString(), wakeBedCause);
                }
                return Optional.of(new Task("native_break", coords(bed, Map.of("carried_bed", "true")), WAKE_BED_LABEL));
            }
        }
        // Morning: its bed back up, unless it was left far behind.
        if (!sleepable) {
            bedTries = 0;
            bedDownRefusals = 0;
            bedDownAgainAt = -1;
            bedClearTries = 0;
            bedGoingAt = null;
            bedRoomFor = null;
            if (carriedBedAt == null || player.isSleeping()) return Optional.empty();
            if (carriedBedAt.getSquaredDistance(player.getBlockPos()) > 24 * 24) {
                carriedBedAt = null;
                return Optional.empty();
            }
            // A morning chore: never ahead of a fight, a mob about or its being hurt (seed 101 of the E-70a batch: Echo,
            // hurt, in a zombie fight, walked for its bed and died). Danger only, not hunger: a hungry player takes up its
            // bed before it goes off after food, rather than leave an earned bed behind.
            if (!safeForChore(player)) return Optional.empty();
            // A take-up refused is set aside with the walk, not offered again on the next tick (F-25c4di1g).
            if (lastTick < bedWalkAsideUntil) return Optional.empty();
            // The doorway it opened toward its bed finished before the take-up, so it can walk in after the bed's drop.
            Optional<Task> doorway = openDoorway(player);
            if (doorway.isPresent()) return doorway;
            if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(carriedBedAt)) <= 4.5 * 4.5) {
                Optional<Task> up = takeUp(body);
                if (up.isPresent()) return up;
            }
            return toBedStand(player, "Back to its bed to take it up", true);
        }
        bedOpenings = 0;
        bedDoorway = null;
        if (!bedNights || homeInReach || stronghold.spawnByPortal(player) || bedTries >= BED_TRIES) return Optional.empty();
        if (nightWork(player)) {
            if (!"Up tonight for work only the night gives: ender pearls".equals(lastNightWork)) {
                lastNightWork = "Up tonight for work only the night gives: ender pearls";
                event(lastNightWork);
            }
            return Optional.empty();
        }
        lastNightWork = null;
        if (player.isSleeping()) return Optional.of(new Task("native_wait", Map.of("seconds", "2"), "Asleep in the bed it carries"));
        if (carriedBedAt != null) {
            if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(carriedBedAt)) <= 3.0 * 3.0) {
                bedTries++;
                return Optional.of(new Task("native_sleep", coords(carriedBedAt, Map.of()), "Sleep in the bed it carries"));
            }
            // Not while hurt or in a fight: the pocket's way to its bed is a step or two, but never ahead of fighting back.
            if (player.hurtTime > 0 || player.getAttacker() != null) return Optional.empty();
            return toBedStand(player, "To the bed it carries", false);
        }
        int slot = bedSlot(player);
        if (slot < 0) {
            bedUrgent = true; // Holed up as before, and a bed wanted first thing.
            return Optional.empty();
        }
        // In a sealed pocket first: dug in, and the way in closed.
        if (!sheltered(player)) {
            Optional<Task> dig = digDown(body, player.getBlockY() - 3, "Dig in for the night, its bed with it");
            if (dig.isPresent()) nightShelterAt = player.getBlockPos();
            return dig;
        }
        if (!player.isOnGround()) return Optional.empty();
        BlockPos feet = player.getBlockPos();
        // Where the bed goes, chosen before the pocket is sealed: room beside it, or two cells to dig along a way that keeps
        // the pocket sealed. Those are left open by the seal.
        if (bedRoomFor == null || !bedRoomFor.getFirst().equals(feet.offset(bedRoomWay)) && !bedRoomFor.contains(feet)) {
            bedRoomFor = null;
            for (Direction way : Direction.Type.HORIZONTAL) {
                BlockPos foot = feet.offset(way), head = foot.offset(way);
                if (bedRoom(world, foot) && bedRoom(world, head) || enclosedForBed(world, feet, foot, head)) {
                    bedRoomFor = List.of(foot.toImmutable(), head.toImmutable());
                    bedRoomWay = way;
                    break;
                }
            }
            if (bedRoomFor == null) return Optional.empty(); // Nowhere to set it down tonight: the night as before.
        }
        var room = List.of(bedRoomFor.getFirst(), bedRoomFor.getFirst().up(), bedRoomFor.getLast(), bedRoomFor.getLast().up());
        Optional<Task> seal = seal(body, java.util.Set.copyOf(room));
        if (seal.isPresent()) return seal;
        // Only in a pocket with no way in left (F-25c4di1). The seal gives nothing for a cave too open to seal, or when no
        // block of its own will go in, as well as for a pocket closed: in E-40 rung c (`e40c4-b23acc0`) its seal's first
        // block was refused and 303 Kindred's bed went down in a pocket still open, and on iteration 23 (`e40a23-3115b1c`)
        // 101 Sol's went down in a cave it never sealed. Woken among the cave's mobs, each died there again and again, its
        // spawn at that bed. With a way in left, the bed stays in its pack: the night as before, without it.
        var waysIn = waysIntoBedPocket(world, feet, room);
        if (!waysIn.isEmpty()) {
            String note = "its bed kept in its pack: its pocket has a way in at " + waysIn.iterator().next().toShortString();
            if (!note.equals(lastBedKept)) {
                lastBedKept = note;
                event(note);
            }
            return Optional.empty();
        }
        // The cells over the bed too: the one over its foot puts its head's cell in sight to dig, and a bed with ground
        // over either half is one vanilla will not let it lie in.
        for (BlockPos cell : room) {
            // Dug without going after what drops, so it stays in its pocket.
            if (!world.getBlockState(cell).isAir()) {
                // A cover on the line to it, a vein, lichen, a vine or a fern, as a player's swing meets it first: cleared first,
                // keeping nothing, then the cell (F-25c4di1k). Behind a sculk vein in its own head cell, p11's 303 Echo had this
                // refused "out of sight" about once a tick for about 1,090 ticks, and its bed never went down.
                BlockPos cover = coverOnLine(body, cell);
                if (cover != null) {
                    String what = Registries.BLOCK.getId(world.getBlockState(cover).getBlock()).getPath();
                    if (!cover.equals(bedCoverSaid)) {
                        bedCoverSaid = cover;
                        KindredMod.LOGGER.info("F-25c4di1k: {} clears the {} on the line to its bed's room at {} (tick {})", player.getName().getString(), what,
                                cover.toShortString(), lastTick);
                    }
                    return Optional.of(clearAt(cover, "Room for its bed: clear the " + what + " in the way at " + cover.toShortString()));
                }
                return Optional.of(clearAt(cell, "Room for its bed at " + cell.toShortString()));
            }
        }
        if (slot >= 9) return Optional.of(swapToHotbar(body, slot, "Ready the bed it carries"));
        BlockPos foot = bedRoomFor.getFirst();
        if (!bedRoom(world, foot) || !bedRoom(world, bedRoomFor.getLast())) {
            bedRoomFor = null;
            return Optional.empty();
        }
        // Refused where it would set it down (F-25c4di1c): not again for a while, and after a few, not tonight.
        if (bedDownRefusals >= BED_DOWN_REFUSALS || lastTick < bedDownAgainAt) return Optional.empty();
        // Its own body over the bed's cells (F-25c4di1d): vanilla sets no bed down where an entity stands in them, and its
        // body at the pocket's edge is one. It steps to its cell's middle first, a few times a night at most.
        var bedCells = new Box(foot).union(new Box(bedRoomFor.getLast()));
        if (player.getBoundingBox().intersects(bedCells) && bedClearTries < BED_CLEAR_TRIES) {
            bedClearTries++;
            return Optional.of(new Task("native_goto", Map.of("x", String.valueOf(feet.getX()), "y", String.valueOf(feet.getY()),
                    "z", String.valueOf(feet.getZ()), "range", "0", "centre_within", "0.15"), "Step clear of its bed's room"));
        }
        bedGoingAt = foot;
        return Optional.of(new Task("native_bed", Map.of("x", String.valueOf(foot.getX()), "y", String.valueOf(foot.getY() - 1),
                "z", String.valueOf(foot.getZ()), "slot", String.valueOf(slot), "facing", bedRoomWay.asString()), BED_DOWN_LABEL));
    }

    /** Cells of the pocket it is in with its bed that it has seen open since it was in it (F-25c6k8). */
    private final Set<Cell> pocketSeen = new HashSet<>();

    /**
     * The pocket it is in with its bed, as far as it knows it (the rule of F-22c135): the open cells reached from its own, each one
     * touching the cell its feet or its head are in, in a clear line from its eyes, or seen so earlier while it was in there. An
     * opening round a corner it has not seen counts as rock. Empty when what it has seen leads out, or away from its bed.
     */
    private Set<Cell> seenPocket(ServerPlayerEntity player) {
        if (carriedBedAt == null || player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(carriedBedAt)) > 4.5 * 4.5) {
            pocketSeen.clear();
            return Set.of();
        }
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos(), foot = carriedBedFoot(world);
        return dev.kindred.core.survival.ClosedPocket.cells(cell(feet), at -> {
            BlockPos cell = pos(at);
            if (cell.equals(carriedBedAt) || cell.equals(foot)) return true;
            if (!passable(world, cell)) return false;
            if (cell.getManhattanDistance(feet) <= 1 || cell.getManhattanDistance(feet.up()) <= 1 || seenOpenFrom(player, cell)) pocketSeen.add(at);
            return pocketSeen.contains(at);
        }, dev.kindred.core.survival.ClosedPocket.LIMIT);
    }

    /** What last kept it from taking its bed up before it left (F-25c6k8), so each is said once a morning. */
    private String bedLeftSaid;

    /**
     * In plain terms: woken in the closed pocket it slept in, it takes its bed back up before it goes anywhere, hurt, hungry
     * or with a mob somewhere behind the rock: one break from where it stands.
     *
     * Technical: F-25c6k8 (a). {@link #safeForChore} puts the morning chore off under half its health and for any hostile
     * within 16, walls or not, and the climb for food comes before the chore; both left beds 84 and 99 deep in e40c12 and
     * e40c11, where their players woke after each death. Here the pocket's own wall is the safety: {@link ClosedPocket} has
     * to find it shut as far as the player has seen ({@link #seenPocket}), with no hostile it sees inside. Never a walk to the bed and nothing opened toward it: those stay the chore's,
     * as does a take-up refused, set aside there. Called after the fight's own steps, so a fight comes first. A line says
     * what kept it from the bed, once a morning each.
     */
    private Optional<Task> bedBeforeLeaving(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (world.getRegistryKey() != net.minecraft.world.World.OVERWORLD) return Optional.empty();
        seeCarriedBed(world);
        var pocket = seenPocket(player);
        if (carriedBedAt == null || player.isSleeping() || dev.kindred.core.survival.Nights.sleepTime(world.getTimeOfDay(), world.isThundering())
                || !world.isChunkLoaded(carriedBedAt) || !world.getBlockState(carriedBedAt).isIn(BlockTags.BEDS)) {
            bedLeftSaid = null;
            return Optional.empty();
        }
        String kept = null;
        Optional<Task> up = Optional.empty();
        if (lastTick < bedWalkAsideUntil) kept = "its take-up set aside";
        // Its doorway's second block first (F-25c4di1g): through a gap one high it breaks its bed but can't walk in after the drop.
        else if (bedDoorway != null) kept = "its doorway half open";
        else if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(carriedBedAt)) > 4.5 * 4.5) kept = "out of reach";
        else {
            if (pocket.isEmpty()) kept = "its pocket open";
            else if (!Threats.in(world, player.getBoundingBox().expand(16, 8, 16), mob -> mob.isAlive() && player.canSee(mob)
                    && (pocket.contains(cell(mob.getBlockPos())) || pocket.contains(cell(mob.getBlockPos().up())))).isEmpty()) kept = "a mob in its pocket";
            else {
                up = takeUp(body);
                if (up.isEmpty()) kept = "neither half in sight to break";
            }
        }
        String said = kept == null ? "taken" : kept;
        if (!said.equals(bedLeftSaid)) {
            bedLeftSaid = said;
            KindredMod.LOGGER.info("F-25c6k8 entry: {} at {}, its bed at {}: {} (health {}, food {}, the chore's own check {}) (tick {})",
                    player.getName().getString(), player.getBlockPos().toShortString(), carriedBedAt.toShortString(),
                    kept == null ? "takes it up before it leaves" : "not taken up before it leaves, " + kept, Math.round(player.getHealth()),
                    player.getHungerManager().getFoodLevel(), safeForChore(player) ? "passes" : "refuses", lastTick);
        }
        return up;
    }

    /**
     * Safe to see to a chore: no hostile mob within 16 blocks, at least half its health, not in water or lava, not on
     * fire and its breath full. {@link #calm} without the hunger: a chore is not put off for want of food.
     */
    private static boolean safeForChore(ServerPlayerEntity player) {
        if (player.isTouchingWater() || player.isInLava() || player.isOnFire() || player.getAir() < player.getMaxAir()
                || player.getHealth() < player.getMaxHealth() / 2) return false;
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 8, 16), MobEntity::isAlive, player, "chore").isEmpty();
    }

    /** Until when the walk to its bed is set aside after getting nowhere, and how often it has been. */
    private long bedWalkAsideUntil = -1;
    private int bedWalkAsides, bedWalkTries, bedWalks;
    private double bedWalkBest = Double.MAX_VALUE;
    private static final int BED_WALK_TRIES = 6, BED_WALK_ASIDES = 3;
    private static final long BED_WALK_ASIDE = 2400;

    /**
     * To a cell it can stand in with its bed within reach, never at the bed itself, which no walk can stand on (seed 101
     * of the E-70a batch: 811 walks refused in 36 s toward a bed head). With no such cell, or walks that bring it no nearer,
     * the chore is set aside a while; set aside {@value #BED_WALK_ASIDES} times, the bed is left where it stands. To take
     * the bed up ({@code inSight}), only a cell from which a half of it can be seen, its own cells aside (F-25c4di1g): in
     * iteration 26 the walk ended outside its sealed pocket, the pocket's wall between it and its bed, five times. With
     * none, by day, the way to it is opened first, as {@link #openWay} allows.
     */
    private Optional<Task> toBedStand(ServerPlayerEntity player, String label, boolean inSight) {
        if (lastTick < bedWalkAsideUntil) return Optional.empty();
        var world = player.getServerWorld();
        BlockPos stand = null;
        double best = Double.MAX_VALUE;
        Vec3d bed = Vec3d.ofCenter(carriedBedAt);
        BlockPos foot = carriedBedFoot(world);
        for (BlockPos cell : BlockPos.iterate(carriedBedAt.add(-3, -2, -3), carriedBedAt.add(3, 1, 3))) {
            if (!world.isChunkLoaded(cell) || !standable(world, cell)) continue;
            if (Vec3d.ofBottomCenter(cell).add(0, 1.62, 0).squaredDistanceTo(bed) > 4.0 * 4.0) continue;
            if (inSight && (cell.equals(carriedBedAt) || cell.equals(foot) || !seesBedFrom(world, cell, foot))) continue;
            double d = cell.getSquaredDistance(player.getBlockPos());
            if (d < best) {
                best = d;
                stand = cell.toImmutable();
            }
        }
        double now = Math.sqrt(player.getBlockPos().getSquaredDistance(carriedBedAt));
        if (now < bedWalkBest - 0.5) {
            bedWalkBest = now;
            bedWalkTries = 0;
        }
        if (stand == null && inSight) {
            Optional<Task> open = openWay(player);
            if (open.isPresent()) return open;
        }
        if (stand == null || ++bedWalkTries > BED_WALK_TRIES) {
            bedWalkTries = 0;
            bedWalkBest = Double.MAX_VALUE;
            setBedAside(stand == null ? (inSight ? "nowhere in sight of it to stand" : "nowhere to stand by it") : "no nearer");
            return Optional.empty();
        }
        bedWalks++;
        return Optional.of(go(stand, 0.5, false, label));
    }

    /**
     * The chore of its bed set aside a while, for {@code why}; set aside {@value #BED_WALK_ASIDES} times, the bed is left
     * where it stands: a bed it no longer carries.
     */
    private void setBedAside(String why) {
        if (++bedWalkAsides >= BED_WALK_ASIDES) {
            event("left its bed where it stands at " + carriedBedAt.toShortString() + ": " + why);
            KindredMod.LOGGER.info("{} left its bed where it stands at {}: {}", bedOwner, carriedBedAt.toShortString(), why);
            carriedBedAt = null;
            bedWalkAsides = 0;
            return;
        }
        bedWalkAsideUntil = lastTick + BED_WALK_ASIDE;
        event("its bed at " + carriedBedAt.toShortString() + " set aside a while: " + why);
    }

    static final String MORNING_BED_LABEL = "Take its bed back up in the morning";
    static final String OPEN_BED_WAY_LABEL = "Open the way to its bed";
    /** Blocks it may open toward its bed in one morning (F-25c4di1g). */
    static final int BED_OPENINGS = 2;
    /** Its name, for the console's lines of its bed's chore. */
    private String bedOwner = "";
    /** Blocks it has opened toward its bed this morning. */
    private int bedOpenings;
    /**
     * The other block of the doorway it is opening toward its bed, once the first is broken: the pocket's own cell is two
     * high, and a one-high gap lets it see its bed but not walk in after the bed's drop.
     */
    private BlockPos bedDoorway;
    /** The blocks it has said it opens toward its bed, once each. */
    private final java.util.Set<BlockPos> bedOpeningsSaid = new java.util.HashSet<>();

    /** The foot of the bed it carries, its head at {@code carriedBedAt}. */
    private BlockPos carriedBedFoot(ServerWorld world) {
        var state = world.getBlockState(carriedBedAt);
        if (!state.isIn(BlockTags.BEDS)) return carriedBedAt;
        return carriedBedAt.offset(state.get(net.minecraft.block.BedBlock.FACING).getOpposite()).toImmutable();
    }

    /** Whether from a cell's eyes either half of its bed is seen: the line to its middle meets nothing but that half. */
    private boolean seesBedFrom(ServerWorld world, BlockPos cell, BlockPos foot) {
        Vec3d eyes = Vec3d.ofBottomCenter(cell).add(0, 1.62, 0);
        for (BlockPos half : List.of(carriedBedAt, foot)) {
            var hit = world.raycast(new net.minecraft.world.RaycastContext(eyes, Vec3d.ofCenter(half), net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, net.minecraft.block.ShapeContext.absent()));
            if (hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK || hit.getBlockPos().equals(half)) return true;
        }
        return false;
    }

    /**
     * Its bed back up in the morning (F-25c4di1g), from a half the break will take: each half is offered only once
     * {@link NativePlayerBody#miningEligible} (the break's own rule, read in one place) says it is in reach and in sight.
     * Woken on top of one half, in a pocket with nowhere beside the bed to stand (iteration 26's 20261030 Echo: 10,958
     * refusals of "Would remove the block the player stands on"), it takes the bed up from the other: vanilla's loot drops
     * the bed from its head, and the head goes with the foot's break by neighbour update, drops and all. That other half is
     * not the block under it, but its break takes the half it stands on with it; so it is allowed only where
     * {@code RoamingEdits.breakDenial}'s rule against breaking the block underfoot is not what it stands to lose: the half
     * under it is the bed it set down itself and lay in tonight, and under that half is a solid top with no fluid, so it
     * drops only the bed's height onto ground. Empty when neither half will do.
     */
    private Optional<Task> takeUp(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos foot = carriedBedFoot(world);
        BlockPos under = BlockPos.ofFloored(player.getX(), player.getY() - 0.2, player.getZ());
        boolean onIt = under.equals(carriedBedAt) || under.equals(foot);
        if (onIt) {
            BlockPos floor = under.down();
            boolean ground = world.getBlockState(floor).isSideSolidFullSquare(world, floor, Direction.UP)
                    && world.getFluidState(floor).isEmpty() && world.getFluidState(under).isEmpty();
            var spawn = player.getSpawnPointPosition();
            boolean own = spawn != null && player.getSpawnPointDimension() == world.getRegistryKey() && (spawn.equals(carriedBedAt) || spawn.equals(foot));
            if (!ground || !own) return Optional.empty();
        }
        for (BlockPos half : List.of(carriedBedAt, foot)) {
            if (half.equals(under) || !body.miningEligible(half)) continue;
            return Optional.of(new Task("native_break", coords(half, Map.of("carried_bed", "true")), MORNING_BED_LABEL));
        }
        return Optional.empty();
    }

    /**
     * The doorway's other block, once the first is broken (F-25c4di1g): the other half of the same two-high cell, not a
     * block {@code miningRefusal} named, beside the bed's room and plain ground, by day, within {@value #BED_OPENINGS} a
     * morning, under all of the break's rules; refused, the chore is set aside. Pending until its own break has ended, so
     * that the take-up waits for it: with only the named block open it saw its bed and broke it, but could not walk in
     * after the drop through a gap one high.
     */
    private Optional<Task> openDoorway(ServerPlayerEntity player) {
        if (bedDoorway == null || bedOpenings == 0) return Optional.empty();
        var world = player.getServerWorld();
        BlockPos block = bedDoorway;
        if (night(world) || bedOpenings >= BED_OPENINGS || world.getBlockState(block).isAir()) {
            bedDoorway = null;
            return Optional.empty();
        }
        if (bedOpeningsSaid.add(block)) {
            KindredMod.LOGGER.info("{} opens the way to its bed at {}: {} at {}", bedOwner, carriedBedAt.toShortString(),
                    net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(block).getBlock()).getPath(), block.toShortString());
        }
        return Optional.of(new Task("native_break", coords(block, Map.of()), OPEN_BED_WAY_LABEL));
    }

    /**
     * By day, with neither half of its bed in sight and nowhere in sight of it to stand (F-25c4di1g): the one block the
     * line from its eyes to its bed's middle meets, broken, when that block's far side is its bed's own room: the block is
     * beside a cell of the bed, or the air over one, and is plain ground (no block entity, no fluid, breakable); at most
     * {@value #BED_OPENINGS} a morning, a second wall deeper in counted with the first, as is the doorway's other block
     * ({@link #openDoorway}), broken next so it can walk in after the bed's drop. It opens the pocket it sealed for
     * the night and never digs a fresh tunnel toward a bed it cannot otherwise reach. The break is a {@code native_break}
     * under all of {@code RoamingEdits.breakDenial}'s rules (lava beside it, the block underfoot); refused, the chore is set
     * aside. At night the pocket stays sealed (F-25c4dl): the chore is set aside instead.
     */
    private Optional<Task> openWay(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        if (night(world) || bedOpenings >= BED_OPENINGS) return Optional.empty();
        BlockPos foot = carriedBedFoot(world);
        var room = List.of(carriedBedAt, foot, carriedBedAt.up(), foot.up());
        for (BlockPos half : List.of(carriedBedAt, foot)) {
            var hit = world.raycast(new net.minecraft.world.RaycastContext(player.getEyePos(), Vec3d.ofCenter(half), net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK) continue;
            BlockPos block = hit.getBlockPos().toImmutable();
            if (room.contains(block)) continue;
            var state = world.getBlockState(block);
            if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getHardness(world, block) < 0) continue;
            boolean besideRoom = false;
            for (Direction direction : Direction.values()) besideRoom |= room.contains(block.offset(direction));
            if (!besideRoom) continue;
            // The doorway's other block: below the one named, or above it, beside the bed's room too and plain ground.
            bedDoorway = null;
            for (BlockPos other : List.of(block.down(), block.up())) {
                var otherState = world.getBlockState(other);
                if (room.contains(other) || otherState.isAir() || otherState.hasBlockEntity() || !otherState.getFluidState().isEmpty()
                        || otherState.getHardness(world, other) < 0) continue;
                boolean beside = false;
                for (Direction direction : Direction.values()) beside |= room.contains(other.offset(direction));
                if (beside) {
                    bedDoorway = other.toImmutable();
                    break;
                }
            }
            if (bedOpeningsSaid.add(block)) {
                KindredMod.LOGGER.info("{} opens the way to its bed at {}: {} at {}", bedOwner, carriedBedAt.toShortString(),
                        net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).getPath(), block.toShortString());
            }
            return Optional.of(new Task("native_break", coords(block, Map.of()), OPEN_BED_WAY_LABEL));
        }
        return Optional.empty();
    }

    /** The chore of its bed, for fixtures: walks given toward it, times set aside, and whether the bed still stands. */
    String bedChoreForTest(ServerWorld world) {
        return "walks=" + bedWalks + " asides=" + bedWalkAsides + " aside=" + (lastTick < bedWalkAsideUntil) + " bed=" + carriedBed(world)
                + " events=" + lastEvents(2);
    }

    private static int bedSlot(ServerPlayerEntity player) {
        for (int slot = 0; slot < 36; slot++) if (player.getInventory().getStack(slot).isIn(net.minecraft.registry.tag.ItemTags.BEDS)) return slot;
        return -1;
    }

    /**
     * Whether {@code cell} is one its chosen frame's cast clears or builds on (F-22c127a): the frame's cells, the cells over
     * them and the mould behind them ({@link #frameCells}), and the rows in front of the frame, which {@code clearPortalSite}
     * clears of anything not replaceable (a torch is not) and the top cell's cast opens. A fixed set of at most 80 cells,
     * read only while a frame site is chosen.
     */
    /** The frame site last said to leave it no spot for a torch clear of its cast (F-22c127a), said once a site. */
    private long castLightSiteTold = Long.MIN_VALUE;

    private boolean inCastClear(BlockPos cell) {
        PortalSite site = portalSite;
        if (site == null) return false;
        if (frameCells(site).contains(cell.asLong())) return true;
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 5; up++) if (site.front(across, up).equals(cell)) return true;
        return false;
    }

    /** Whether {@code cell} is one of the four kept for the bed it carries tonight: its two cells and the two over them. */
    private boolean inBedRoom(BlockPos cell) {
        if (bedRoomFor == null) return false;
        for (BlockPos half : bedRoomFor) if (cell.equals(half) || cell.equals(half.up())) return true;
        return false;
    }

    /** Room for one half of a bed at {@code pos}: air, with air over it, on a solid top. */
    private static boolean bedRoom(ServerWorld world, BlockPos pos) {
        return world.isChunkLoaded(pos) && world.getBlockState(pos).isAir() && world.getFluidState(pos).isEmpty()
                && world.getBlockState(pos.up()).isAir() && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }

    /**
     * Whether {@code first} and {@code second}, beside the pocket at {@code feet}, can be dug out for a bed, with the cells
     * over them (vanilla lets no one lie in a bed with ground over it), and leave the pocket sealed: each air or solid ground
     * that breaks (no fluid, no block entity, nothing unbreakable), the bed's two on a solid floor, and everything round
     * them, other than the pocket and each other, solid ground with no fluid.
     */
    private static boolean enclosedForBed(ServerWorld world, BlockPos feet, BlockPos first, BlockPos second) {
        var pocket = java.util.Set.of(feet, feet.up(), first, first.up(), second, second.up());
        for (BlockPos cell : List.of(first, first.up(), second, second.up())) {
            if (!world.isChunkLoaded(cell) || !world.getFluidState(cell).isEmpty() || world.getBlockEntity(cell) != null) return false;
            var state = world.getBlockState(cell);
            if (!state.isAir() && (state.getHardness(world, cell) < 0 || state.getHardness(world, cell) > 5)) return false;
            if ((cell.equals(first) || cell.equals(second)) && !world.getBlockState(cell.down()).isSideSolidFullSquare(world, cell.down(), Direction.UP)) return false;
            for (Direction side : Direction.values()) {
                BlockPos next = cell.offset(side);
                if (pocket.contains(next) || side == Direction.DOWN) continue;
                if (passable(world, next) || !world.getFluidState(next).isEmpty()) return false;
            }
        }
        return true;
    }

    /** How long a seal of its own counts as tonight's: a night is shorter. */
    private static final long SEAL_TONIGHT = 12_000;

    /**
     * Whether {@code task} breaks a seal of its own shelter placed tonight, at night (F-25c4dl): a break of one of
     * {@link #ownSeals} placed within {@value #SEAL_TONIGHT} ticks, other than its way out by it ("open its shelter").
     */
    private boolean breaksTonightsSeal(ServerPlayerEntity player, Task task, long tick) {
        if (!"native_break".equals(task.skill()) || task.label().contains(": open its shelter at ") || !night(player.getServerWorld())) return false;
        BlockPos cell = position(task.args());
        if (cell == null) return false;
        Long sealed = ownSeals.get(cell.asLong());
        return sealed != null && tick - sealed <= SEAL_TONIGHT;
    }

    private boolean inNightShelter(ServerPlayerEntity player) {
        BlockPos feet = player.getBlockPos();
        // Within a night shelter's depth as it has seen its depth (F-22c135a): its own sky, its column's top seen, or how
        // far it came down from open sky on its way in; never the ground's top over it that it cannot see. On main it was
        // the heightmap's over its own column, through rock: a few blocks down under a hill it never saw was "down in a
        // mine", and it climbed on at night. With its depth unknown (no open sky on its way in, its column's top unseen),
        // it is not taken as dug in for the night, unless by where it dug in tonight.
        DepthSeen seen = depthSeen(player);
        boolean shallow = seen.known() && seen.depth() <= NIGHT_SHELTER_DEPTH;
        boolean dugIn = nightShelterAt != null && Math.abs(feet.getX() - nightShelterAt.getX()) <= 4 && Math.abs(feet.getZ() - nightShelterAt.getZ()) <= 4
                && Math.abs(feet.getY() - nightShelterAt.getY()) <= NIGHT_SHELTER_DEPTH;
        String answer = NightShelterLine.answer(shallow, dugIn);
        String said = NightShelterLine.key(seen.source(), answer);
        if (!said.equals(nightShelterDepthSaid)) {
            nightShelterDepthSaid = said;
            KindredMod.LOGGER.info("{} night shelter: depth {} from {} at {}; {} (F-22c135a)", player.getName().getString(), seen.depth(), seen.source(),
                    feet.toShortString(), answer);
        }
        return shallow || dugIn;
    }

    /** The last night-shelter line's key ({@link NightShelterLine#key}): said again only when its source or answer changes (F-22c135a1). */
    private String nightShelterDepthSaid;

    /** For fixtures only: whether it counts itself in a night's shelter where it stands (F-22c135a). Package-private; called from no main source. */
    boolean inNightShelterForTest(ServerPlayerEntity player) { return inNightShelter(player); }

    /** Below ground, or on a sky island down in a pit with ground on every side at feet and head. */
    private static boolean sheltered(ServerPlayerEntity player) {
        if (underground(player)) return true;
        if (groundBelow(player)) return false;
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (passable(world, feet.offset(direction)) || passable(world, feet.up().offset(direction))) return false;
        }
        return true;
    }

    /** In a hole it cannot step out of: the ground two or more above its feet on at least three sides, as it sees them (F-22c135c). */
    private boolean inPit(ServerPlayerEntity player) {
        return rimSides(player, 3) >= 3;
    }

    /** Over the void, the island's edge is never dug: its wall and outer blocks are all that keep the player on it. */
    private boolean islandEdge(ServerPlayerEntity player, BlockPos cell) {
        return !groundBelow(player) && besideTheVoid(player.getServerWorld(), cell);
    }

    /** Open cells beside the player's feet and head, and above its head: the ways in to where it stands. */
    private static List<BlockPos> openings(ServerWorld world, BlockPos feet) {
        var open = new java.util.ArrayList<BlockPos>();
        for (Direction direction : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            for (BlockPos cell : List.of(feet.offset(direction), feet.up().offset(direction))) if (opening(world, cell)) open.add(cell);
        }
        if (opening(world, feet.up(2))) open.add(feet.up(2));
        return open;
    }

    // ------------------------------------------------------------------ cobblestone generator

    /**
     * A cobblestone generator dug into the ground, as sky-island players build one: a one-wide trench with lava at
     * one end and water at the other, the water falling into a hole dug next to it, so lava flowing down the trench
     * meets the falling water and hardens into cobblestone in the same cell each time that cell is mined. The
     * player mines it from a pocket dug beside that cell, low enough to pick up what drops. It digs and pours from
     * the ground beside the trench: the water end from beside the water, the rest from beyond the pocket, and the
     * lava from beside the lava.
     */
    private record Generator(BlockPos lava, BlockPos flow, BlockPos cobble, BlockPos hole, BlockPos water, BlockPos stand, BlockPos pourFrom) {
        /** Cells dug out, in the order they are dug: the water end first, so nothing is dug beside poured lava. */
        List<BlockPos> dug() { return List.of(water, hole, hole.down(), cobble, flow, lava, stand); }

        Direction along() { return Direction.fromVector(flow.getX() - lava.getX(), 0, flow.getZ() - lava.getZ()); }

        Direction side() { return Direction.fromVector(stand.getX() - cobble.getX(), 0, stand.getZ() - cobble.getZ()); }

        /** Where the player stands on the ground beside the trench to dig or pour into {@code cell}. */
        BlockPos from(BlockPos cell) {
            if (cell.equals(water) || cell.equals(hole) || cell.equals(hole.down())) return water.offset(side()).up();
            if (cell.equals(lava)) return lava.offset(side()).up();
            return pourFrom;
        }

        /** Other places on the ground around the trench to try digging from, if the first gives no view of a cell. */
        List<BlockPos> stands(BlockPos cell) {
            Direction far = side().getOpposite();
            return List.of(from(cell), pourFrom, water.offset(side()).up(), hole.offset(far).up(), water.offset(far).up(),
                    cobble.offset(far).up(), water.offset(along()).up(), lava.offset(side()).up());
        }

        /** The floors and walls that keep the lava and water in, and the stand's own walls. */
        List<BlockPos> walls() {
            Direction along = along(), side = side();
            var walls = new java.util.ArrayList<BlockPos>(List.of(lava.down(), flow.down(), cobble.down(), water.down(), stand.down(), hole.down(2),
                    lava.offset(along.getOpposite()), water.offset(along), stand.offset(side), cobble.offset(side.getOpposite())));
            for (BlockPos cell : List.of(lava, flow, hole, water, hole.down())) {
                walls.add(cell.offset(side));
                walls.add(cell.offset(side.getOpposite()));
            }
            return walls;
        }
    }

    /** The generator this player built and mines, and the one it is building. */
    private Generator generator, generatorPlan;
    /** Cells of the generator being built paired with places they could not be dug from. */
    private final Set<Long> generatorTried = new HashSet<>();

    /** Within fire range of a generator's lava: no wooden workstation goes there. */
    private boolean nearGeneratorLava(BlockPos pos) {
        for (Generator g : java.util.Arrays.asList(generator, generatorPlan)) {
            if (g == null) continue;
            for (BlockPos near : burnZone(g)) if (near.equals(pos)) return true;
        }
        return false;
    }

    /** One of the cells of the generator built or being built, which no other work takes fluid from or digs into. */
    private boolean generatorCell(BlockPos pos) {
        for (Generator g : java.util.Arrays.asList(generator, generatorPlan)) {
            if (g != null && (g.dug().contains(pos) || pos.equals(g.pourFrom()))) return true;
        }
        return false;
    }

    private Optional<Task> buildGenerator(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (generatorPlan != null && generatorPlan.dug().stream().anyMatch(this::blocked)) generatorPlan = null; // A dig there failed.
        if (generatorPlan == null) generatorPlan = generatorSite(player).orElse(null);
        Generator g = generatorPlan;
        if (g == null) return Optional.empty();
        boolean watered = still(world, g.water(), FluidTags.WATER), lit = still(world, g.lava(), FluidTags.LAVA);
        if (watered && lit) {
            generator = g;
            generatorPlan = null;
            // Nothing else digs into it, carves room for a workstation out of its walls or jumps into its hole.
            for (BlockPos cell : g.dug()) cellsAside.put(cell.asLong(), Long.MAX_VALUE);
            for (BlockPos cell : g.walls()) cellsAside.put(cell.asLong(), Long.MAX_VALUE);
            return mineGenerator(body);
        }
        if (!watered) {
            for (BlockPos cell : g.dug()) {
                if (world.getBlockState(cell).getCollisionShape(world, cell).isEmpty()) continue;
                if (breakableNow(body, cell) && !feet.down().equals(cell)) return Optional.of(clearAt(cell, "Generator: dig " + cell.toShortString()));
                // No view of it from here: the next place around the trench, as a player steps round for a better
                // angle; with none left, the site is given up for another.
                generatorTried.add(cell.asLong() * 31 + feet.asLong());
                for (BlockPos stand : g.stands(cell)) {
                    if (generatorTried.contains(cell.asLong() * 31 + stand.asLong()) || !standable(world, stand)) continue;
                    return Optional.of(go(stand, 0.4, false, "Generator: stand by the trench"));
                }
                for (BlockPos dug : g.dug()) cellsAside.until(dug.asLong(), lastTick + 6000);
                generatorPlan = null;
                generatorTried.clear();
                return Optional.empty();
            }
            if (ItemMoves.count(player.getInventory(), Items.WATER_BUCKET) == 0) return Optional.empty();
            if (!feet.equals(g.from(g.water()))) return Optional.of(go(g.from(g.water()), 0.4, false, "Generator: stand by the water end"));
            return Optional.of(new Task("native_bucket", coords(g.water(), Map.of("mode", "pour")), "Generator: pour water"));
        }
        // Grass and flowers near the lava would catch fire and spread it: cleared first.
        for (BlockPos near : burnZone(g)) {
            var state = world.getBlockState(near);
            if (state.isBurnable() && state.isReplaceable() && breakableNow(body, near)) return Optional.of(clearAt(near, "Generator: clear " + near.toShortString()));
        }
        if (ItemMoves.count(player.getInventory(), Items.LAVA_BUCKET) == 0) return Optional.empty();
        if (!feet.equals(g.from(g.lava()))) return Optional.of(go(g.from(g.lava()), 0.4, false, "Generator: stand by the lava end"));
        return Optional.of(new Task("native_bucket", coords(g.lava(), Map.of("mode", "pour_lava")), "Generator: pour lava"));
    }

    /** Mine the generator's cobblestone from its stand; a generator whose lava or water is gone is forgotten. */
    private Optional<Task> mineGenerator(NativePlayerBody body) {
        if (generator == null) return Optional.empty();
        var player = body.entity();
        var world = player.getServerWorld();
        Generator g = generator;
        if (!still(world, g.lava(), FluidTags.LAVA) || !still(world, g.water(), FluidTags.WATER)) {
            generator = null;
            return Optional.empty();
        }
        if (!player.getBlockPos().equals(g.stand())) return Optional.of(go(g.stand(), 0.3, false, "Generator: step into its stand"));
        var state = world.getBlockState(g.cobble());
        // Mined beside the flowing lava: the lava that runs into the gap meets the water and hardens again.
        if (state.isOf(Blocks.COBBLESTONE) || state.isOf(Blocks.STONE)) {
            return Optional.of(new Task("native_break", coords(g.cobble(), Map.of("guarded", "true")), "Generator: mine cobblestone"));
        }
        return Optional.of(new Task("native_wait", coords(g.cobble(), Map.of("seconds", "1")), "Generator: wait for the cobblestone"));
    }

    private Optional<Task> fillLava(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var source = knowledge.nearest(world, WorldKnowledge.Kind.LAVA, feet, p -> !blocked(p) && !unreachable(p) && !generatorCell(p)
                && still(world, p, FluidTags.LAVA) && p.getSquaredDistance(feet) < 64 * 64);
        if (source.isEmpty()) return Optional.empty();
        BlockPos lava = source.get();
        if (eyeDistance(player, lava) <= 4.0) {
            return Optional.of(new Task("native_bucket", coords(lava, Map.of("mode", "fill")), "Fill a bucket with lava at " + lava.toShortString()));
        }
        return Optional.of(go(lava, 2.5, false, "Walk to lava at " + lava.toShortString()));
    }

    /**
     * The nearest place within six blocks where a generator fits, in the layer the player stands on or, standing in a
     * step cut one below the ground (as on the way out of a night's pit), the layer at its feet.
     */
    private Optional<Generator> generatorSite(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        Generator best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int layer = -1; layer <= 0; layer++) for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            BlockPos origin = feet.add(dx, layer, dz);
            for (Direction along : Direction.Type.HORIZONTAL) {
                for (Direction side : List.of(along.rotateYClockwise(), along.rotateYCounterclockwise())) {
                    Generator g = generatorAt(world, origin, along, side);
                    if (g == null || g.dug().contains(feet.down()) || g.dug().stream().anyMatch(this::blocked)) continue;
                    double distance = g.pourFrom().getSquaredDistance(feet);
                    if (distance < bestDistance) {
                        best = g;
                        bestDistance = distance;
                    }
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * A generator laid out from {@code origin} along {@code along}, its stand on {@code side}, or null when the
     * ground there will not hold one: every cell to dig must be plain diggable ground, open above; the floors and
     * walls that keep the lava and water in must be solid; and nothing but grass that can be cleared may burn
     * within reach of the lava.
     */
    private static Generator generatorAt(ServerWorld world, BlockPos origin, Direction along, Direction side) {
        BlockPos lava = origin, flow = lava.offset(along), cobble = flow.offset(along), hole = cobble.offset(along), water = hole.offset(along);
        BlockPos stand = cobble.offset(side);
        var g = new Generator(lava, flow, cobble, hole, water, stand, stand.offset(side).up());
        for (BlockPos cell : g.dug()) if (!diggable(world, cell)) return null;
        for (BlockPos cell : List.of(lava, flow, cobble, hole, water, stand)) if (!world.getBlockState(cell.up()).isAir()) return null;
        for (BlockPos from : List.of(g.pourFrom(), g.from(water), g.from(lava))) {
            if (!world.getBlockState(from).isAir() || !world.getBlockState(from.up()).isAir()) return null;
        }
        for (BlockPos cell : g.walls()) if (!sturdy(world, cell)) return null;
        for (BlockPos near : burnZone(g)) {
            var state = world.getBlockState(near);
            if (state.isBurnable() && !state.isReplaceable()) return null;
        }
        return g;
    }

    /** Where lava in the trench could set fire: three blocks around its two lava cells, from their level up. */
    private static Iterable<BlockPos> burnZone(Generator g) {
        BlockPos a = g.lava(), b = g.flow();
        return BlockPos.iterate(Math.min(a.getX(), b.getX()) - 3, a.getY(), Math.min(a.getZ(), b.getZ()) - 3,
                Math.max(a.getX(), b.getX()) + 3, a.getY() + 3, Math.max(a.getZ(), b.getZ()) + 3);
    }

    /** Room for the player to stand: solid ground under two open cells, no liquid. */
    private static boolean standable(ServerWorld world, BlockPos pos) {
        return sturdy(world, pos.down()) && world.getBlockState(pos).isAir() && world.getBlockState(pos.up()).isAir();
    }

    private static boolean sturdy(ServerWorld world, BlockPos pos) {
        var state = world.getBlockState(pos);
        return state.isFullCube(world, pos) && state.getFluidState().isEmpty() && !(state.getBlock() instanceof net.minecraft.block.FallingBlock);
    }

    /** Plain ground a player digs by hand or with a pickaxe: dirt, grass, stone, nothing with contents. */
    private static boolean diggable(ServerWorld world, BlockPos pos) {
        var state = world.getBlockState(pos);
        float hardness = state.getHardness(world, pos);
        return sturdy(world, pos) && hardness >= 0 && hardness <= 2.0f && !state.hasBlockEntity();
    }

    private static boolean still(ServerWorld world, BlockPos pos, net.minecraft.registry.tag.TagKey<net.minecraft.fluid.Fluid> fluid) {
        var state = world.getFluidState(pos);
        return state.isIn(fluid) && state.isStill();
    }

    // ------------------------------------------------------------------ replanting

    /** Saplings this player planted, until each grows into a tree or is gone. */
    private final Set<Long> planted = new HashSet<>();

    /** The nearest sapling this player planted that is still a sapling; grown or lost ones are forgotten. */
    private Optional<BlockPos> nearestSapling(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        planted.removeIf(key -> {
            BlockPos pos = BlockPos.fromLong(key);
            return world.isChunkLoaded(pos) && !world.getBlockState(pos).isIn(BlockTags.SAPLINGS);
        });
        BlockPos feet = player.getBlockPos();
        return planted.stream().map(BlockPos::fromLong).min(java.util.Comparator.comparingDouble(pos -> pos.getSquaredDistance(feet)));
    }

    /**
     * Plant a carried sapling on dirt or grass open to the sky, with room above for a trunk, two blocks clear of
     * other saplings and trunks, and out of reach of a generator's lava.
     */
    private Optional<Task> plantSapling(NativePlayerBody body) {
        var player = body.entity();
        var inventory = player.getInventory();
        int slot = -1;
        for (int s = 0; s < 36 && slot < 0; s++) if (inventory.getStack(s).isIn(ItemTags.SAPLINGS)) slot = s;
        if (slot < 0) return Optional.empty();
        if (slot >= 9) return Optional.of(swapToHotbar(body, slot, "Ready a sapling"));
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos ground : BlockPos.iterate(feet.add(-6, -3, -6), feet.add(6, 2, 6))) {
            BlockPos spot = ground.up();
            if (!world.getBlockState(ground).isIn(BlockTags.DIRT) || !world.getBlockState(spot).isAir() || !world.isSkyVisible(spot)) continue;
            if (spot.equals(feet) || spot.equals(feet.up()) || blocked(spot) || generatorCell(ground) || nearGeneratorLava(spot)) continue;
            boolean room = true;
            for (int h = 1; h <= 5 && room; h++) room = world.getBlockState(spot.up(h)).isAir();
            if (!room) continue;
            boolean crowded = false;
            for (BlockPos near : BlockPos.iterate(spot.add(-2, 0, -2), spot.add(2, 1, 2))) {
                var state = world.getBlockState(near);
                if (state.isIn(BlockTags.SAPLINGS) || state.isIn(BlockTags.LOGS)) { crowded = true; break; }
            }
            if (crowded) continue;
            double distance = spot.getSquaredDistance(feet);
            if (distance < bestDistance) {
                best = spot.toImmutable();
                bestDistance = distance;
            }
        }
        if (best == null) return Optional.empty();
        if (eyeDistance(player, best) > 4.4) return Optional.of(go(best, 2.5, true, "Walk to a place to plant"));
        return Optional.of(new Task("native_place", coords(best, Map.of("side", "up", "slot", String.valueOf(slot))), "Plant a sapling at " + best.toShortString()));
    }

    /** Stay by the nearest planted sapling until it grows; it needs daylight, so this waits out the night too. */
    private Optional<Task> awaitTree(NativePlayerBody body) {
        var player = body.entity();
        var sapling = nearestSapling(player);
        if (sapling.isEmpty()) return Optional.empty();
        if (player.getBlockPos().getSquaredDistance(sapling.get()) > 6 * 6) return Optional.of(go(sapling.get(), 4, true, "Walk back to the saplings"));
        return Optional.of(new Task("native_wait", coords(sapling.get(), Map.of("seconds", "4")), "Wait for the sapling at " + sapling.get().toShortString() + " to grow"));
    }

    /** Break the nearest leaves in reach for the saplings they drop, picking the drops up. */
    private Optional<Task> gatherSaplings(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var leaves = knowledge.nearest(world, WorldKnowledge.Kind.LEAVES, feet, p -> !blocked(p) && !unreachable(p)
                && world.getBlockState(p).isIn(BlockTags.LEAVES) && p.getSquaredDistance(feet) <= PortalRunPlanner.ISLAND_REACH * PortalRunPlanner.ISLAND_REACH);
        if (leaves.isEmpty()) return Optional.empty();
        BlockPos leaf = leaves.get();
        if (breakableNow(body, leaf)) return Optional.of(breakAt(leaf, "Break leaves for saplings at " + leaf.toShortString()));
        if (Math.hypot(leaf.getX() - feet.getX(), leaf.getZ() - feet.getZ()) <= 2) {
            cellsAside.until(leaf.asLong(), lastTick + 1200); // Overhead and out of reach from here.
            return Optional.empty();
        }
        return Optional.of(go(leaf, 2.0, true, "Walk to the leaves at " + leaf.toShortString()));
    }

    // ------------------------------------------------------------------ holing up

    /** The last spot underground with few ways in (a staircase step, a tunnel), where the player can wall itself in. */
    private BlockPos snug;
    /** Since when the player has been walled in to recover; negative when it is not. */
    private long holedUpSince = -1;
    /** Until when a fight, or a retreat (backing off, cover, holing up), just chosen is held. */
    private long fightHeldUntil = -1, retreatHeldUntil = -1;
    private static final int FIGHT_HOLD = 60, RETREAT_HOLD = 100;
    /** Since when it has been waiting in a passage for a mob to come to it; negative when it is not. */
    private long holdingSince = -1;

    /** Few enough ways in for it to wall itself in where it stands: what {@link #holeUp} asks of a place, and the step to the middle keeps out of. */
    private static boolean sealable(List<BlockPos> openings) { return openings.size() <= 4; }

    /**
     * Underground and outmatched for its gear (a creeper or a shooter without a shield, several mobs after it, low
     * health), the player does what players do when a dig breaks into a busy cave: it walls off the ways in where it
     * stands if that is a passage, or backs into the staircase it came down and walls itself in there. Then it waits
     * behind its blocks until healed, with the cave marked dangerous for a few minutes and the wall left standing,
     * so the dig goes on somewhere else.
     */
    private Optional<Task> holeUp(NativePlayerBody body, PortalRunSnapshot snapshot) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // Its own pit in the open (F-25c4di1h), capped or not, is its hole-up until that ends; ended, the pit is its night's
        // shelter, and the hole-up below ground is not taken up again there until a hostile is seen.
        if (pitTop != null || !underground(player)) {
            if (!underground(player)) holedUpSince = -1;
            Optional<Task> pit = pitInTheOpen(body);
            if (pit.isPresent() || !underground(player) || pitTop != null) return pit;
        }
        if (inEndedPit(player)) return Optional.empty();
        // Hurt with nothing to eat and too hungry to heal, waiting heals nothing: by day it climbs out for food instead
        // (live run 70 waited behind its wall for sixteen minutes at four health); and no wait lasts for ever.
        boolean dark = world.isNight() && world.getDimension().hasSkyLight();
        boolean starving = player.getHealth() < 10 && snapshot.edibleFood() == 0 && player.getHungerManager().getFoodLevel() < 18;
        if (starving && !dark || holedUpSince >= 0 && lastTick - holedUpSince > 2400) {
            holedUpSince = -1;
            return Optional.empty();
        }
        var open = openings(world, feet);
        // A mob on foot already within reach is past any wall: fight it where the player stands. So is one it is
        // already fighting that a hit has only knocked a step or two back: it comes straight back.
        boolean pressed = player.hurtTime > 0 || Threats.in(world, player.getBoundingBox().expand(4, 1.5, 4),
                mob -> mob.isAlive() && mob.getTarget() == player && !(mob instanceof CreeperEntity) && !Threats.airborne(mob)
                        && (player.squaredDistanceTo(mob) < 2.5 * 2.5 || mob.getUuid().equals(foe) && lastTick <= foeUntil), player, "hole up").size() > 0;
        net.minecraft.entity.LivingEntity danger = outmatchedBy(player);
        if (danger != null && pressed && !(danger instanceof CreeperEntity)) return Optional.empty();
        if (danger != null) {
            markDanger(danger.getBlockPos(), lastTick + CAVE_DANGER_TICKS);
            if (holedUpSince < 0) holedUpSince = lastTick;
            if (sealable(open)) {
                // Walled in a minute with it still about, as by a spawner's stream: it digs away from it on its own level, the
                // cells toward it sealed behind it and the way on left open. Waiting for it to go, Kindred stood walled in
                // beside a mineshaft's cave spiders for the last twenty-two minutes of the live pair on `00e98f5` (F-25c4au).
                boolean away = lastTick - holedUpSince > HOLE_UP_LIMIT;
                Vec3d toward = danger.getPos().subtract(Vec3d.ofBottomCenter(feet));
                open.sort(java.util.Comparator.comparingDouble(cell -> cell.getSquaredDistance(danger.getBlockPos())));
                for (BlockPos cell : open) {
                    if (occupied(world, cell) || away && Vec3d.ofCenter(cell).subtract(Vec3d.ofCenter(feet)).dotProduct(toward) <= 0) continue;
                    Optional<Task> place = placeBlock(body, cell, "Hole up: seal " + cell.toShortString());
                    if (place.isPresent()) return place;
                }
                if (away) {
                    Optional<Task> dig = digAwayFrom(body, danger);
                    if (dig.isPresent()) return dig;
                }
                if (open.isEmpty()) return Optional.of(new Task("native_wait", Map.of("seconds", "2"), "Hole up: wait behind the wall"));
            }
            if (snug != null && !snug.equals(feet) && snug.getSquaredDistance(feet) <= 16 * 16 && !blocked(snug)) {
                return Optional.of(go(snug, 0.3, true, "Hole up: back into the passage"));
            }
            return Optional.empty(); // Nowhere to hole up: fight, run or back off as before.
        }
        // A look before going in: a cave that shows mobs the player is no match for yet is walled off from the
        // passage it opened into, before any of them comes for it, and left alone for a while.
        MobEntity peril = pressed ? null : peril(player);
        if (peril != null) {
            markDanger(peril.getBlockPos(), lastTick + CAVE_DANGER_TICKS);
            if (sealable(open)) {
                Vec3d toward = peril.getPos().subtract(Vec3d.ofBottomCenter(feet));
                for (BlockPos cell : open) {
                    if (Vec3d.ofCenter(cell).subtract(Vec3d.ofCenter(feet)).dotProduct(toward) <= 0 || occupied(world, cell)) continue; // The way back stays open.
                    Optional<Task> place = placeBlock(body, cell, "Hole up: seal " + cell.toShortString());
                    if (place.isPresent()) return place;
                }
            }
        }
        if (player.isOnGround() && open.size() <= 3 && world.getFluidState(feet).isEmpty()) snug = feet.toImmutable();
        if (holedUpSince >= 0) {
            if (pressed) return Optional.empty(); // Something got in: fight back rather than wait.
            // No wall round it (more than four ways open) with a mob on foot still after it: a rest there is no hole-up, only
            // a pause for the mob to close in. In e40a22's A1 and the staged second zombie the goal rested so between
            // back-offs in the open, eight times in a run (F-25c4dh); the back-off or the fight goes on instead. With the bar
            // under 18, where a wait heals nothing, still after it is within the range the mob follows at, not sixteen: a
            // back-off ends just past sixteen, and there, at 2.4 health and 15 food with the zombie 17 to 19 off and coming,
            // the rest (an urgent step) outranked the meal it needed and was cut short as the zombie came back within
            // sixteen, for another back-off, twice in a row (F-22c134a1, CI on #620). With a full bar the rest heals, and
            // sixteen stands: refused there too, the player fought two zombies at 12.6 health and was killed (1 run in 23).
            boolean unhealing = player.getHungerManager().getFoodLevel() < 18;
            if (open.size() > 4 && (huntedOnFootWithin(player, 16) || unhealing && huntedOnFootFollowing(player))) {
                // Its marker, on each such refusal at most once a second (log only): a rest the bound of sixteen would have
                // let it take.
                if (!huntedOnFootWithin(player, 16) && lastTick - openRestRefusedAt >= 20) {
                    openRestRefusedAt = lastTick;
                    KindredMod.LOGGER.info("{} takes no rest in the open at {} health and {} food: a mob on foot still after it past sixteen, within its follow range (F-22c134a1)",
                            player.getName().getString(), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()),
                            player.getHungerManager().getFoodLevel());
                }
                return Optional.empty();
            }
            if (player.getHealth() >= 18 || lastTick - holedUpSince > 2400) {
                holedUpSince = -1;
                return Optional.empty();
            }
            if (sealable(open)) {
                for (BlockPos cell : open) {
                    if (occupied(world, cell)) continue;
                    Optional<Task> place = placeBlock(body, cell, "Hole up: seal " + cell.toShortString());
                    if (place.isPresent()) return place;
                }
            }
            return Optional.of(new Task("native_wait", Map.of("seconds", "4"), "Hole up: recover behind the wall"));
        }
        return Optional.empty();
    }

    /**
     * Woken with nothing at night in the open, a mob coming but none in reach (F-25c4di1h): it holes up in its own column,
     * three down by hand and its own dug block over its head, as a player with nothing does. Its night's dig-in, a staircase,
     * was cut by the first mob after it before any was in reach ("fight back first"), and the back-off took it out of what
     * it had dug: in e40c10's consoles 606 Sol, woken so twice, was dead within 72 s and then 27 s. Its steps are hole-up
     * steps, which a mob not yet in reach does not stop. Only in the Overworld at night, under the sky, on soft ground that
     * gives dirt, with no weapon, no armour and no block; once begun it goes on to the cap, and it gives up if it is put out
     * of its column or takes too long. Otherwise nothing changes.
     */
    private Optional<Task> pitInTheOpen(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (world.getRegistryKey() != net.minecraft.world.World.OVERWORLD || !night(world)) {
            if (pitTop != null) KindredMod.LOGGER.info("F-25c4di1h: {} ends its hole-up at {}: day, after {} ticks (tick {})", player.getName().getString(),
                    feet.toShortString(), lastTick - pitSince, lastTick);
            pitTop = null;
            shelterLeft(player, "day");
            return Optional.empty();
        }
        // Its hole-up ends once no hostile has been seen within 16 for a while, by sight only (the lead's ruling): its pit
        // is left to the plan, which by day climbs out through its own block and at night keeps to its shelter as before.
        if (pitTop != null && hostileSeenWithin(player, 16)) pitSeen = lastTick;
        if (pitTop != null && lastTick - pitSeen > PIT_UNSEEN) {
            KindredMod.LOGGER.info("F-25c4di1h: {} ends its hole-up at {}: no hostile seen within 16 for {} ticks, after {} ticks (tick {})",
                    player.getName().getString(), feet.toShortString(), PIT_UNSEEN, lastTick - pitSince, lastTick);
            pitEnded = pitTop;
            pitEndedAt = lastTick;
            pitTop = null;
            pitGivenUpUntil = lastTick + PIT_LIMIT;
            return Optional.empty();
        }
        if (pitTop != null) {
            int depth = pitTop.getY() - feet.getY();
            boolean inColumn = feet.getX() == pitTop.getX() && feet.getZ() == pitTop.getZ() && depth >= 0 && depth <= PIT_DEPTH;
            boolean capped = inColumn && depth >= PIT_DEPTH - 1 && !passable(world, feet.up(2));
            if (!inColumn || !capped && lastTick - pitSince > PIT_LIMIT) {
                KindredMod.LOGGER.info("F-25c4di1h: {} gives up its pit at {}: {}, after {} ticks (tick {})", player.getName().getString(), pitTop.toShortString(),
                        inColumn ? "too long" : "out of its column at " + feet.toShortString(), lastTick - pitSince, lastTick);
                pitTop = null;
                pitGivenUpUntil = lastTick + PIT_LIMIT;
                return Optional.empty();
            }
        }
        if (pitTop == null) {
            if (!pitWanted(player)) return Optional.empty();
            pitTop = feet.toImmutable();
            pitSince = lastTick;
            pitSeen = lastTick;
            pitCapped = false;
            pitWho = player.getName().getString();
            KindredMod.LOGGER.info("F-25c4di1h: {} woken with nothing in the open, a mob coming: holes up in its own column at {} (tick {})",
                    player.getName().getString(), feet.toShortString(), lastTick);
        }
        // A mob in reach before it is two down, or one in its pit's top: fought or backed off from as before, the pit taken
        // up again after.
        // Waiting on there for its block, it was killed in its own pit by a zombie come down into it (1 run in 20).
        BlockPos top = pitTop.down();
        boolean intruded = !world.getOtherEntities(player, new net.minecraft.util.math.Box(top).union(new net.minecraft.util.math.Box(top.down())),
                entity -> entity instanceof MobEntity mob && mob.isAlive()).isEmpty();
        int depth = pitTop.getY() - feet.getY();
        // Two down or more, a mob on the rim cannot strike it, though it is within 3 and in sight: the pit goes on to its cap.
        // Given way to the fight from there, it fought from the bottom of its open pit and was killed (2 of the first
        // counted 20).
        if (intruded || depth < 2 && onFootInReach(player) != null) return Optional.empty();
        // Capped at the first depth it can be (the lead's bounded fix of its open edge): two down, its hitbox's top is below
        // the cell over its head, and a mob there cannot strike it (a zombie held there struck 0 times in 200 ticks,
        // NativePitReachGameTests); but a zombie that falls into the open pit lands on its floor overlapping the player and
        // strikes (7 times in 200 ticks), so holding at the bottom is no shelter. Two down, with a face to set the cap against
        // (the pit begun a step down its night's stair has one), it caps there rather than dig a third: a dig sooner.
        if (depth == PIT_DEPTH - 1 && passable(world, feet.up(2)) && player.isOnGround() && player.getBoundingBox().maxY <= feet.up(2).getY()
                && wayBlockSlot(player.getInventory()) >= 0) {
            BlockPos early = feet.up(2);
            Optional<Task> place = placeBlock(body, early, "Hole up: cap its pit at " + early.toShortString());
            if (place.isPresent()) return place;
        }
        // Capped two down: it waits there until its hole-up ends, as three down.
        if (depth == PIT_DEPTH - 1 && !passable(world, feet.up(2)) && pitCapped(player, feet.up(2))) {
            return Optional.of(new Task("native_wait", Map.of("seconds", "2"), "Hole up: wait in its pit"));
        }
        if (depth < PIT_DEPTH) {
            BlockPos below = feet.down();
            // Its last dig done and not yet dropped into it: no dig of a cell already open (in the gate one was dug twice and
            // refused "Nothing solid to break").
            if (!player.isOnGround()) return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Hole up: down into its pit"));
            // Standing on the rim of its own open cell, held up by the ground beside it: a step to its middle drops it in.
            if (passable(world, below)) return Optional.of(go(feet, 0.2, true, "Hole up: into its pit"));
            // Laid open now, the next cell is seen: anything but dirt of the kind, and the pit is given up at once.
            if (!pitDiggable(player, below)) {
                KindredMod.LOGGER.info("F-25c4di1h: {} gives up its pit at {}: {} below it, {} down, after {} ticks (tick {})", pitWho, pitTop.toShortString(),
                        Registries.BLOCK.getId(world.getBlockState(below).getBlock()).getPath(), depth, lastTick - pitSince, lastTick);
                pitTop = null;
                pitGivenUpUntil = lastTick + PIT_LIMIT;
                return Optional.empty();
            }
            return Optional.of(new Task("native_break", coords(below, Map.of("collect", "true", "underfoot", "true")), PIT_DIG + below.toShortString()));
        }
        BlockPos cap = feet.up(2);
        // Capped: it waits in its pit until its hole-up ends.
        if (!passable(world, cap)) {
            pitCapped(player, cap);
            return Optional.of(new Task("native_wait", Map.of("seconds", "2"), "Hole up: wait in its pit"));
        }
        // Landed, its head clear of the cap's cell: capped while still dropping in, its own body was in the way ("obstructed").
        if (!player.isOnGround() || player.getBoundingBox().maxY > cap.getY()) {
            return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Hole up: down into its pit"));
        }
        Optional<Task> place = placeBlock(body, cap, "Hole up: cap its pit at " + cap.toShortString());
        if (place.isPresent()) return place;
        // Its dug block not picked up yet: a moment for it to come to hand. With a block and the cap still refused, it is
        // not waited on there: the plan goes on as before (an uncounted run waited so with dirt in hand and was killed).
        if (wayBlockSlot(player.getInventory()) < 0) return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Hole up: wait for its block"));
        if (lastTick - pitCapRefusedSaid > 100) {
            pitCapRefusedSaid = lastTick;
            KindredMod.LOGGER.info("F-25c4di1h: {} cannot cap its pit at {} (set aside {}, reach {}): the plan goes on", player.getName().getString(),
                    cap.toShortString(), blocked(cap), String.format(java.util.Locale.ROOT, "%.1f", eyeDistance(player, cap)));
        }
        return Optional.empty();
    }

    /** Its pit capped at {@code cap}: said once, with how long it took. True, for the caller's use as a condition. */
    private boolean pitCapped(ServerPlayerEntity player, BlockPos cap) {
        if (!pitCapped) {
            pitCapped = true;
            KindredMod.LOGGER.info("F-25c4di1h: {} capped its pit at {}, {} ticks after it began (tick {})", player.getName().getString(),
                    cap.toShortString(), lastTick - pitSince, lastTick);
        }
        return true;
    }

    /** A dig of its pit in the open; its label's start. */
    static final String PIT_DIG = "Hole up: dig down at ";

    /** Dirt of a kind a hand digs quickly and that gives a block to cap with, with nothing in the way of digging it. */
    private boolean pitDiggable(ServerPlayerEntity player, BlockPos cell) {
        var world = player.getServerWorld();
        return PIT_GROUND.contains(world.getBlockState(cell).getBlock()) && !liquidNear(world, cell) && !blocked(cell) && mayWork(player, cell);
    }

    /** How deep its pit in the open goes: the cap's cell, the ground's top, then has ground on every side to set it against. */
    static final int PIT_DEPTH = 3;
    /** How long a pit in the open may take before it is given up, and how long after that none is begun. */
    static final long PIT_LIMIT = 400;
    /** Ground a hand digs quickly and that gives a block to cap the pit with (dirt, or coarse dirt). */
    private static final Set<net.minecraft.block.Block> PIT_GROUND = Set.of(net.minecraft.block.Blocks.GRASS_BLOCK, net.minecraft.block.Blocks.DIRT,
            net.minecraft.block.Blocks.COARSE_DIRT, net.minecraft.block.Blocks.PODZOL, net.minecraft.block.Blocks.MYCELIUM);
    /** Where its pit in the open began (its feet then); null when it has none. */
    private BlockPos pitTop;
    private long pitSince, pitSeen, pitGivenUpUntil = Long.MIN_VALUE, pitCapRefusedSaid = Long.MIN_VALUE / 2;
    /** How long with no hostile seen within 16 before its hole-up in the open ends (the lead's ruling). */
    static final long PIT_UNSEEN = 200;

    /**
     * Whether a pit in the open would be begun where it stands now (F-25c4di1h): the Overworld at night, under the sky on its
     * feet, no weapon, armour or block, a hostile after it within 16 and none in reach, and three of soft ground under it
     * with ground below them.
     */
    private boolean pitWanted(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (pitTop != null || underground(player) || world.getRegistryKey() != net.minecraft.world.World.OVERWORLD || !night(world)) return false;
        if (lastTick < pitGivenUpUntil || !bareHanded(player) || wayBlockSlot(player.getInventory()) >= 0) return false;
        if (!player.isOnGround() || !world.getFluidState(feet).isEmpty() || !world.isSkyVisible(feet.up())) return false;
        if (!hostileAfterWithin(player, 16) || onFootInReach(player) != null) return false;
        // By what it can see (the lead's ruling): the block it stands on, dirt of a kind a hand digs quickly and that gives a
        // block to cap with. The cells under that are seen only as each is laid open, and checked then (pitDigFor).
        if (!pitDiggable(player, feet.down())) return false;
        // Only with no hostile seen within its own R: one nearer can be on it before the cap, and in the gate both pits that
        // ended in a death began with a mob already near (the lead's ruling). With one there it does as before, no pit. R is
        // each seen hostile's own, from its speed and width (PitClear): a zombie's 12.6, a spider's about 20.9 (the lead's
        // bounded fix after the targeted spider run, where one zombie constant let a spider reach an open pit).
        MobEntity near = nearestHostileSeen(player);
        if (near != null) {
            if (lastTick - pitNearSaid >= 100) {
                pitNearSaid = lastTick;
                KindredMod.LOGGER.info("F-25c4di1h: {} a hostile seen within {} ({} at {}): no pit, as before (tick {})", player.getName().getString(),
                        String.format(java.util.Locale.ROOT, "%.1f", pitClearOf(near)), Registries.ENTITY_TYPE.getId(near.getType()).getPath(),
                        String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(near)), lastTick);
            }
            return false;
        }
        return true;
    }

    private long pitNearSaid = Long.MIN_VALUE / 2;

    /** A seen hostile's own R (F-25c4di1h): from its movement-speed attribute and width, as {@link PitClear#radius}. */
    static double pitClearOf(MobEntity mob) {
        return PitClear.radius(mob.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED), mob.getWidth());
    }

    /** The widest R looked for: a search box, nothing more; each mob is held to its own R. */
    private static final double PIT_CLEAR_SEARCH = 32;

    /** The nearest hostile the player can see within its own R ({@link #pitClearOf}), straight-line; null when none. */
    private static MobEntity nearestHostileSeen(ServerPlayerEntity player) {
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(PIT_CLEAR_SEARCH, 4, PIT_CLEAR_SEARCH),
                        mob -> mob.isAlive() && !Threats.airborne(mob) && player.distanceTo(mob) <= pitClearOf(mob) && player.canSee(mob), player, "seen near")
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** Where its last hole-up in the open ended, tonight, and when; null when none. */
    private BlockPos pitEnded;
    private long pitEndedAt;
    private boolean pitCapped;
    private String pitWho = "";

    /** Its pit's night shelter, after its hole-up there ended, left or ended (log only: the ticks spent in it, the lead's measure). */
    private void shelterLeft(ServerPlayerEntity player, String why) {
        if (pitEnded == null) return;
        KindredMod.LOGGER.info("F-25c4di1h: {} leaves its pit's shelter at {}: {}, after {} ticks in it (tick {})", player.getName().getString(),
                pitEnded.toShortString(), why, lastTick - pitEndedAt, lastTick);
        pitEnded = null;
    }

    /** In the column of a pit whose hole-up ended tonight, with no hostile seen within 16. */
    private boolean inEndedPit(ServerPlayerEntity player) {
        if (pitEnded == null) return false;
        BlockPos feet = player.getBlockPos();
        if (!night(player.getServerWorld()) || feet.getX() != pitEnded.getX() || feet.getZ() != pitEnded.getZ()) {
            shelterLeft(player, night(player.getServerWorld()) ? "out of its column at " + feet.toShortString() : "day");
            return false;
        }
        return !hostileSeenWithin(player, 16);
    }

    /** No sword or axe carried, and no armour worn. */
    private static boolean bareHanded(ServerPlayerEntity player) {
        if (player.getArmor() > 0) return false;
        var inventory = player.getInventory();
        for (int s = 0; s < inventory.size(); s++) {
            var stack = inventory.getStack(s);
            if (stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES)) return false;
        }
        return true;
    }

    /** A hostile within {@code range} blocks that the player can see, after it or not. */
    private static boolean hostileSeenWithin(ServerPlayerEntity player, double range) {
        return !Threats.in(player.getServerWorld(), player.getBoundingBox().expand(range, 4, range),
                mob -> mob.isAlive() && !Threats.airborne(mob) && player.canSee(mob), player, "seen").isEmpty();
    }

    /** A hostile, on foot or a shooter, after the player within {@code range} blocks. */
    private static boolean hostileAfterWithin(ServerPlayerEntity player, double range) {
        return !Threats.in(player.getServerWorld(), player.getBoundingBox().expand(range, 4, range),
                mob -> mob.isAlive() && mob.getTarget() == player && !Threats.airborne(mob), player, "after it").isEmpty();
    }

    /** How long it waits walled in with what it is no match for still about, before it digs away from it. */
    private static final long HOLE_UP_LIMIT = 1200;

    /**
     * A tunnel on its own level along the way most nearly away from {@code danger}, then the other ways that do not lead
     * toward it; no cell toward it is opened.
     */
    private Optional<Task> digAwayFrom(NativePlayerBody body, net.minecraft.entity.LivingEntity danger) {
        BlockPos feet = body.entity().getBlockPos();
        double dx = feet.getX() - danger.getX(), dz = feet.getZ() - danger.getZ();
        var ways = new java.util.ArrayList<>(Direction.Type.HORIZONTAL.stream().toList());
        ways.sort(java.util.Comparator.comparingDouble(way -> -(way.getOffsetX() * dx + way.getOffsetZ() * dz)));
        for (Direction way : ways) {
            if (way.getOffsetX() * dx + way.getOffsetZ() * dz < 0) continue; // Toward it.
            Optional<Task> along = tunnelStraight(body, way, feet.getY(), "Hole up: dig away from the " + danger.getType().getName().getString().toLowerCase(java.util.Locale.ROOT));
            if (along.isPresent()) return along;
        }
        return Optional.empty();
    }

    /** The mob the player is no match for down here with what it has, or null. */
    private net.minecraft.entity.LivingEntity outmatchedBy(ServerPlayerEntity player) {
        boolean shield = player.getOffHandStack().isOf(Items.SHIELD);
        CreeperEntity creeper = creeperAfter(player);
        if (creeper != null && !shield && !leftAlone(player, creeper)) return creeper;
        // A provoked enderman out-hits anything short of an iron sword, and cannot follow into a two-high passage.
        var enderman = player.getServerWorld().getEntitiesByClass(EndermanEntity.class, player.getBoundingBox().expand(16, 6, 16),
                mob -> mob.isAlive() && mob.getTarget() == player).stream().findFirst();
        if (enderman.isPresent() && swordTier(player) < 3) return enderman.get();
        var hunters = Threats.in(player.getServerWorld(), player.getBoundingBox().expand(12, 6, 12),
                mob -> mob.isAlive() && mob.getTarget() == player && !Threats.airborne(mob), player, "outmatched");
        if (hunters.isEmpty()) return null;
        MobEntity shooter = shooter(player);
        if (shooter != null && !shield && (hunters.size() >= 2 || player.getHealth() < 16)) return shooter;
        // Advised to play safe: holed up four health sooner.
        float careful = stance() == StrategyAdvice.Stance.PLAY_SAFE ? 4 : 0;
        if (hunters.size() >= 2 && !shield || player.getHealth() < (shield ? 8 : 12) + careful) {
            return hunters.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
        }
        return null;
    }

    /**
     * Mobs in view down here that the player is no match for yet, though none has come for it: a shooter or a
     * creeper, or two mobs at once, without a shield; three at once with one. The nearest of them, or null.
     */
    private static MobEntity peril(ServerPlayerEntity player) {
        boolean shield = player.getOffHandStack().isOf(Items.SHIELD);
        var seen = Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 8, 16),
                mob -> mob.isAlive() && !(mob instanceof EndermanEntity) && !Threats.airborne(mob) && player.canSee(mob), player, "peril");
        boolean many = seen.size() >= (shield ? 3 : 2);
        boolean deadly = !shield && seen.stream().anyMatch(mob -> Threats.ranged(mob) || mob instanceof CreeperEntity);
        if (!many && !deadly) return null;
        return seen.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    private static boolean opening(ServerWorld world, BlockPos cell) {
        return passable(world, cell) && world.getFluidState(cell).isEmpty() && world.getBlockState(cell).isReplaceable();
    }

    /** An opening with a mob standing in it cannot be sealed: the block would not go in (live run 55 tried until it died). */
    private static boolean occupied(ServerWorld world, BlockPos cell) {
        return !world.getEntitiesByClass(net.minecraft.entity.LivingEntity.class, new Box(cell), net.minecraft.entity.LivingEntity::isAlive).isEmpty();
    }

    /**
     * While a build makes its way back up to its site: the blocks it spends first on the way, before those the build
     * itself still takes (E-08g). Every block alike otherwise.
     */
    private Predicate<Item> spendFirst = item -> true;

    /**
     * While a build makes its way back up to its site: the blocks it never spends on the way, ones its owner has to keep
     * (F-22c84 cause #3). None otherwise.
     */
    private Predicate<Item> spendNever = item -> false;

    /**
     * The slot of a block to make a way with, never one {@link #spendNever} names: one {@link #spendFirst} allows if it
     * holds any, else the first it holds.
     */
    private int wayBlockSlot(net.minecraft.entity.player.PlayerInventory inventory) {
        int any = -1;
        for (int s = 0; s < 36; s++) {
            Item item = inventory.getStack(s).getItem();
            if (!SEALING.contains(item) || spendNever.test(item)) continue;
            if (spendFirst.test(item)) return s;
            if (any < 0) any = s;
        }
        return any;
    }

    /**
     * As {@link #buildRoute(NativePlayerBody, BlockPos, Predicate, boolean, String)}, spending blocks {@code first}
     * allows before the rest: a build climbing back up to its site keeps its own blocks for itself (E-08g).
     */
    Optional<Task> buildRoute(NativePlayerBody body, BlockPos target, Predicate<BlockPos> goal, boolean needEdit, String label, Predicate<Item> first) {
        return buildRoute(body, target, goal, needEdit, label, first, item -> false);
    }

    /** As the last, and never spending a block {@code never} names: one its owner has to keep (F-22c84 cause #3). */
    Optional<Task> buildRoute(NativePlayerBody body, BlockPos target, Predicate<BlockPos> goal, boolean needEdit, String label,
            Predicate<Item> first, Predicate<Item> never) {
        var before = spendFirst;
        var beforeNever = spendNever;
        spendFirst = first;
        spendNever = never;
        try {
            return buildRoute(body, target, goal, needEdit, label);
        } finally {
            spendFirst = before;
            spendNever = beforeNever;
        }
    }

    /** As {@link #climbOut(NativePlayerBody)}, spending blocks {@code first} allows before the rest (E-08g). */
    Optional<Task> climbOut(NativePlayerBody body, Predicate<Item> first) {
        return climbOut(body, first, item -> false);
    }

    /** As the last, and never spending a block {@code never} names: one its owner has to keep (F-22c84 cause #3). */
    Optional<Task> climbOut(NativePlayerBody body, Predicate<Item> first, Predicate<Item> never) {
        var before = spendFirst;
        var beforeNever = spendNever;
        spendFirst = first;
        spendNever = never;
        try {
            return climbOut(body);
        } finally {
            spendFirst = before;
            spendNever = beforeNever;
        }
    }

    /** Blocks it spends on a seal or a way (package-private for F-35n's box fixture's staging check, F-25c4dz). */
    static final Set<Item> SEALING = Set.of(Items.DIRT, Items.COBBLESTONE, Items.COBBLED_DEEPSLATE, Items.STONE,
            Items.ANDESITE, Items.DIORITE, Items.GRANITE, Items.TUFF, Items.COARSE_DIRT, Items.NETHERRACK);
    /** Blocks that fall: placed only into a cell over solid ground (F-25c4aq). */
    private static final Set<Item> RESTING = Set.of(Items.SAND, Items.RED_SAND, Items.GRAVEL);

    private MobEntity rememberedFoe(ServerPlayerEntity player) {
        if (foe == null || lastTick > foeUntil || player.getHealth() < 6 || ignoredFoes.getOrDefault(foe, Long.MIN_VALUE) >= lastTick
                || standoffs.aside(foe, lastTick)) return null;
        if (player.getServerWorld().getEntity(foe) instanceof MobEntity mob && Threats.counted(mob) && Threats.reachable(mob) && mob.isAlive() && mob.getTarget() == player
                && !(mob instanceof EndermanEntity) && !(mob instanceof CreeperEntity)
                && player.squaredDistanceTo(mob) < 24 * 24) {
            return mob;
        }
        foe = null;
        return null;
    }

    /**
     * The reserve turn, bounded (F-25c4cr1): its wood search runs {@link #RESERVE_SEARCH_TICKS} daylight ticks at most with
     * no wood gained (a walk refused or nothing left to explore gains none either), then is set aside for this descent and
     * the cast goes on. The descent's reserve is over once the lava is found or the wood it wanted is in hand.
     * Counted only where a search can happen (F-25c4cr2): under the open sky, or on a climb that has stopped gaining
     * height. On e40c10's 31102026 Kindred's climb from depth 53 used the whole bound, and the reserve was set aside at
     * Y=15 with no wood search made; its stone pickaxe wore out on the way down, and it climbed by hand for about 27 minutes.
     */
    private void boundReserve(ServerPlayerEntity player, PortalRunSnapshot snapshot, WorldFacts facts, List<PortalRunPlanner.Step> steps) {
        if (facts.knows(WorldFacts.Source.LAVA) || snapshot.lavaBuckets() > 0 || snapshot.woodUnits() >= 2 || snapshot.sticks() >= 2) {
            reserveAside = false;
            reserveClock.reset();
            reserveCountedAt = Long.MIN_VALUE;
        }
        if (steps.isEmpty() || !PortalRunPlanner.RESERVE_WHY.equals(steps.getLast().why())) {
            reserveCountedAt = Long.MIN_VALUE;
            return;
        }
        if (!reserveAside) {
            // By day only: a wait for daylight before going up is no search that failed. Nor a climb gaining height.
            long ticks = reserveCountedAt == Long.MIN_VALUE ? 0 : lastTick - reserveCountedAt;
            reserveCountedAt = lastTick;
            BlockPos feet = player.getBlockPos();
            String began = reserveClock.credit(ticks, player.getServerWorld().isDay(), underground(player), feet.getX(), feet.getY(), feet.getZ());
            if (began != null && (reserveSaidAt == Long.MIN_VALUE || lastTick - reserveSaidAt >= 20)) {
                reserveSaidAt = lastTick;
                KindredMod.LOGGER.info("F-25c4cr2: reserve search counted from {} ({}: {}, {} ticks so far)", feet.getY(),
                        player.getName().getString(), began, reserveClock.counted());
            }
            if (reserveClock.counted() < RESERVE_SEARCH_TICKS) return;
            reserveAside = true;
            KindredMod.LOGGER.info("{} found no wood for its reserve in {} ticks; set aside for this descent, on to the lava",
                    player.getName().getString(), reserveClock.counted());
        }
        steps.set(steps.size() - 1, PortalRunPlanner.castStep(snapshot));
    }

    /** Within this of a hostile it sees, no surplus is dropped and no drop is walked to (F-25c6y). */
    static final double DISTRACTION_CLEAR = 6;

    private long distractionSaidAt = Long.MIN_VALUE / 2;

    /** Where a drop it held for a hostile close by lies, until {@link #heldPickupUntil}, or null (F-25c6y). */
    private BlockPos heldPickupAt;
    private long heldPickupUntil;

    /** Ticks a held drop is kept in mind for: a walk begun meanwhile ends once nothing is close, within this. */
    static final int HELD_PICKUP_TICKS = 400;

    /**
     * Whether a hostile it sees within {@link #DISTRACTION_CLEAR} holds {@code what} (a surplus drop, a walk to a drop): said at
     * most once a second. e40c11 (97a9e8f), seed 20261030, both deaths to a magma cube at the fortress: Sol, a fight broken
     * off at 9.6 health with the cube within eight, chose "Pick up lapis lazuli" and "Drop surplus …" and walked toward it;
     * Kindred ran twenty drops backing off at 3.2. Once none is that close, both are chosen as before.
     */
    private boolean distracted(ServerPlayerEntity player, String what) {
        MobEntity mob = Threats.closeBy(player, DISTRACTION_CLEAR);
        if (mob == null) return false;
        if (lastTick - distractionSaidAt >= 20) {
            distractionSaidAt = lastTick;
            KindredMod.LOGGER.info("F-25c6y: {} {} held: {} {} off", player.getName().getString(), what,
                    Registries.ENTITY_TYPE.getId(mob.getType()).getPath(), String.format("%.1f", Math.sqrt(player.squaredDistanceTo(mob))));
        }
        return true;
    }

    /** A walk to a drop, held while a hostile it sees is close (F-25c6y); its other steps (a wait for a drop to settle) as given. */
    private Optional<Task> heldNear(ServerPlayerEntity player, Optional<Task> pickup) {
        if (pickup.isPresent() && pickup.get().label().startsWith("Pick up ") && distracted(player, "pickup")) {
            heldFor(pickup.get());
            return Optional.empty();
        }
        return pickup;
    }

    private void heldFor(Task pickup) {
        BlockPos at = position(pickup.args());
        if (at == null) return;
        heldPickupAt = at;
        heldPickupUntil = lastTick + HELD_PICKUP_TICKS;
    }

    private List<MobEntity> threats(ServerPlayerEntity player) {
        if (player.getHealth() < 6) return List.of();
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(16, 6, 16),
                mob -> mob.isAlive() && mob.getTarget() == player && !(mob instanceof CreeperEntity) && Threats.reachable(mob) && player.canSee(mob)
                        // An enderman is not chased (it out-teleports and out-hits early gear); it is struck when it comes close.
                        && !(mob instanceof EndermanEntity && player.squaredDistanceTo(mob) > 3.5 * 3.5)
                        && (ignoredFoes.getOrDefault(mob.getUuid(), Long.MIN_VALUE) < lastTick || player.squaredDistanceTo(mob) < 4 * 4)
                        && !leftAlone(player, mob), player, "threats");
    }

    /** Why the running goal task should stop, or null: a hostile after the player while other work runs, or a fight that has worn the player down. */
    /**
     * As {@link #stopFor(ServerPlayerEntity, Task)}, and a walk out to look for logs ends once a log the goal would gather
     * is known: it goes for that rather than walk on to the end of the walk (F-25c4aw). In every full suite since the merge
     * of 2 November the tree-in-water fixture's first look about had not reached the stump before its first step, a walk
     * out to look; the walk ran on off its ground and down a step it could not climb back, and the stump was out of reach.
     * A log the goal would not go for (out of reach, given up, without a stand under it) does not end the walk.
     */
    String stopFor(NativePlayerBody body, Task running) {
        String stop = stopFor(body.entity(), running);
        if (HOGLIN_ON_IT.equals(stop)) toldHoglinStop(body.entity());
        // Hurt with a blaze in sight and the goal's latest step out of its sight: the work under way stops, so that step
        // starts now (F-25c6i3f3). Before, a walk went on toward the blaze until it was point-blank (the x40's main-3/run-5).
        if (stop == null && running != null && BlazeWalkStop.stops(hurtSpell, blazeInSight(body.entity()), lastGiven == null ? null : lastGiven.label(),
                running.label(), defenceStep(running))) {
            KindredMod.LOGGER.info("F-25c6i3f3: {} stops {} for {}", body.entity().getName().getString(), running.label(), lastGiven.label());
            return BlazeWalkStop.REASON;
        }
        // Seen again behind its cover, or backing off from the blaze, with the withdraw its latest step: the withdraw starts now
        // (F-25c6i3f4), a back-off only for a cell whose way keeps clear of the blaze.
        if (stop == null && running != null && lastGiven != null && hurtSpell) {
            var player = body.entity();
            long now = player.getServerWorld().getServer().getTicks();
            boolean waits = BlazeWalkStop.endsWait(true, true, lastGiven.label(), running.label(), now - coverWaitEndedAt) && blazeInSight(player);
            if (waits || BlazeWalkStop.endsBackOff(true, true, lastGiven.label(), running.label()) && clearWayToCover(player)) {
                if (waits) coverWaitEndedAt = now;
                KindredMod.LOGGER.info("F-25c6i3f4: {} ends \"{}\" for its withdraw", player.getName().getString(), running.label());
                return BlazeWalkStop.REASON;
            }
        }
        if (stop != null || running == null || !"native_goto".equals(running.skill())) return stop;
        // A drop it held for a hostile close by (F-25c6y), now clear: a walk begun meanwhile ends, so it is not walked away
        // from and lost for good. In the fixture the walk out to look for logs went on past it once the cube was gone.
        if (heldPickupAt != null && !running.label().startsWith("Pick up ")) {
            var player = body.entity();
            if (lastTick > heldPickupUntil) heldPickupAt = null;
            else if (Threats.closeBy(player, DISTRACTION_CLEAR) == null) {
                BlockPos at = heldPickupAt;
                heldPickupAt = null;
                if (player.getBlockPos().getSquaredDistance(at) <= 12 * 12) {
                    KindredMod.LOGGER.info("F-25c6y: {} pickup clear: the drop at {} held for a mob close by; the walk ends for it",
                            player.getName().getString(), at.toShortString());
                    return "A drop held for a mob close by is clear to take";
                }
            }
        }
        if (weaponFirstStops(running)) return WEAPON_FIRST;
        if (running.label().startsWith("Explore ") && running.label().endsWith(" for logs")) {
            var player = body.entity();
            if (knowledge.nearest(player.getServerWorld(), WorldKnowledge.Kind.LOG, player.getBlockPos(),
                    gatherable(body, WorldKnowledge.Kind.LOG, 64, p -> true)).isPresent()) return "Logs in view; the walk out to look for them is over";
        }
        return null;
    }

    static final String DEEP_WATER_STOP = "In deep water; up for air first";

    static final String HOGLIN_ON_IT = "The hoglin is on it; fight back";

    /** Log only (F-25c6i5): a way up stopped to fight a hoglin, its next decision not told yet; and what defend gave then. */
    private boolean hoglinStopUntold;
    private String hoglinStopDefend = "not asked", hoglinStopRetreat = "";

    /**
     * Log only (F-25c6i5): why the way up out of a hoglin's reach was stopped to fight it, below six health the part of
     * {@link #cornered} that applied. In e40c12 on 202 it was stopped at 3.5 and at 1.8 health, the next decision was a
     * back-off, and the hoglin killed both players within the second; nothing said why either way.
     */
    private void toldHoglinStop(ServerPlayerEntity player) {
        var hoglin = hoglinAfter(player);
        String why = player.getHealth() >= 6 ? "at six health or more"
                : finishable(player, 5.0) != null ? "one all but finished"
                : hoglin != null && player.squaredDistanceTo(hoglin) <= HOGLIN_CLOSE * HOGLIN_CLOSE
                        ? !outOfReach(player, hoglin) ? "cornered: close, and it can reach the player" : "cornered: close, and it struck the player"
                : "cornered: through its toss, or no way off one in reach";
        KindredMod.LOGGER.info("F-25c6i5: {} way up stopped to fight at {} health, the hoglin {} off: {}", player.getName().getString(),
                String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()),
                hoglin == null ? "?" : String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(hoglin)), why);
        hoglinStopUntold = true;
        hoglinStopDefend = "not asked";
        hoglinStopRetreat = "";
    }

    /** Log only (F-25c6i5): the decision after such a stop, what defend gave, and whether a held retreat turned it. */
    private void toldAfterHoglinStop(ServerPlayerEntity player, Optional<Task> given) {
        if (!hoglinStopUntold) return;
        hoglinStopUntold = false;
        var hoglin = hoglinAfter(player);
        KindredMod.LOGGER.info("F-25c6i5: {} next decision after that stop: {}; defend gave: {}{}; hoglin after it in sight: {}", player.getName().getString(),
                given.map(Task::label).orElse("none"), hoglinStopDefend, hoglinStopRetreat,
                hoglin == null ? "none" : String.format(java.util.Locale.ROOT, "%.1f off", player.distanceTo(hoglin)));
    }

    /** Why a step on toward the fortress or its blazes stopped (F-25c6p1). */
    static final String PIGLIN_STOP = "A piglin seen, no gold worn; held from the fortress";

    static final String STRUCK_BACKING_OFF = "Struck backing off; fight back";

    /**
     * Ticks after a blow at which the mob that struck a back-off must still be in reach for the back-off to stop. Measured
     * on open ground: the sprinting back-off, knocked on by the blow, had the zombie at 3.0 blocks four ticks after it and
     * 3.4 at five, past its reach; one that kept pace was still 1.1 off.
     */
    static final int STRUCK_KEPT_PACE = 5;

    /**
     * Struck at least {@link #STRUCK_KEPT_PACE} ticks ago by a mob on foot after the player (not a creeper, not a shooter)
     * that is still in reach and in sight, armed, and at health a fight is kept up at: six, or the mob all but finished.
     */
    private static boolean struckBackingOff(ServerPlayerEntity player) {
        if (player.hurtTime <= 0 || player.hurtTime > player.maxHurtTime - STRUCK_KEPT_PACE
                || !(player.getAttacker() instanceof MobEntity mob)) return false;
        // On foot as F-25c6i's one list reads it: for a hostile mob the same as before (not a creeper, not a shooter).
        boolean inReach = mob.isAlive() && mob.getTarget() == player && Threats.melee(mob)
                && player.distanceTo(mob) < 3.0 && player.canSee(mob);
        return inReach && armed(player) && (player.getHealth() >= 6 || finishable(player, 5.0) != null);
    }

    String stopFor(ServerPlayerEntity player, Task running) {
        if (running != null && player.isInsideWall() && !running.label().startsWith("Dig out of")) return "Stuck in a wall; dig out first";
        // A step on toward the fortress or its blazes, under way when a piglin comes into its sight and no gold is worn
        // (F-25c6p1): stopped, as F-25c6p holds the next. That very task only, by the step it was given for: never a retreat,
        // a way home, cover, eating or a fight back. In e40c11's seed 202 Sol's walk on, set out a moment before F-25c6p's
        // hold fired, ran on, and the piglins struck within the second.
        if (running != null && stronghold.onwardRunning(running) && player.getServerWorld().getRegistryKey() == net.minecraft.world.World.NETHER) {
            // Seen, or remembered where it lost sight of one (F-25c6p2 (i)).
            var piglin = PiglinSight.nearestWithinReach(player);
            if (piglin != null) {
                KindredMod.LOGGER.info("{} F-25c6p1: its step on stopped, a piglin {} {} off, no gold worn{} - {}", player.getName().getString(),
                        piglin.how(), String.format(java.util.Locale.ROOT, "%.1f", piglin.distance()),
                        piglin.seen() ? "" : " (F-25c6p2: remembered, none seen)", running.label());
                return PIGLIN_STOP;
            }
        }
        if (running != null && StrongholdLeg.CLOSE_ON_ENDERMAN.equals(running.label()) && stronghold.endermanLost(player)) {
            KindredMod.LOGGER.info("F-25c6i11: {} gives up the enderman it walks up to: lost from sight", player.getName().getString());
            return "The enderman is lost from sight";
        }
        // Sinking or swimming in a task that will not take it out of the water (a wait, a seal, a fight): up for air first.
        // A climb out digs on while its breath lasts: in a flooded pit with no dry ground in reach it is the way out, and
        // cut short each time it left Kindred swimming there for the rest of the live run on 03faab9 (F-25c4t). So does a
        // block it gathers from the water, as the log of a tree standing in a lake: in the live pair on 00e98f5 Echo, the
        // only tree it knew of so, began the log each time it bobbed up and gave it up each time it sank (F-25c4as). So
        // does a bucket it fills from the water (F-25c4bq). So does a fight: the goal gives one out in the water only when it
        // has no way out of the water to give first, and stopped, it was given out again at once. On 404 in E-40's iteration
        // 11 (`e40a11-744c636`) Sol, in an aquifer's pool with a creeper after it, had 2,097 of its 2,101 strikes stopped so,
        // and every other step stopped for the mob attacking it, through eight stuck spells (F-25c4cb).
        // So do the steps of filling its bucket from the water over its head, which close the water out again; and closing
        // it, whatever its breath: that is what stops the water coming in (F-35g).
        // Inside a wall, its dig-out is the way to air, not a task that keeps it from it: suffocation comes long before the
        // air runs out. Stopped here, in gate scene e40a15-dbf4e5c-8675309-echo-87839 it went "Dig out of the wall ...
        // CANCELLED: In deep water; up for air first", then "in deep water with no way out it can reach", and suffocated
        // (main's own death, ticks 615 to 758, y -52) (F-25c4ed).
        boolean digOutInWater = running != null && player.isInsideWall() && running.label().startsWith("Dig out of") && PlayerRuntime.inDeepWater(player);
        if (digOutInWater) {
            KindredMod.LOGGER.info("{} F-25c4ed: inside a wall in deep water, digging out before air (skipped: stopFor) - {}",
                    player.getName().getString(), running.label());
        }
        if (running != null && !digOutInWater && !surfacing(running) && PlayerRuntime.inDeepWater(player)
                && (player.getAir() < player.getMaxAir() * 2 / 3 && !running.label().startsWith(OVERHEAD + ": reseal ")
                        || !running.skill().equals("native_goto") && !climbingOut(running) && !gathering(running) && !fillingBucket(running)
                                && !"native_fight".equals(running.skill()) && !overheadStep(running))) {
            return DEEP_WATER_STOP;
        }
        // Getting out of a hoglin's reach gives way to fighting it once it is on the player, still in reach.
        if (running != null && running.label().startsWith(OUT_OF_REACH)) {
            var after = hoglinAfter(player);
            // Not when too hurt to fight it: the way up is then its way out, and stopped, the next plan only gave it again (F-25c6i).
            return after != null && !outOfReach(player, after) && (player.hurtTime > 0 || player.squaredDistanceTo(after) <= HOGLIN_CLOSE * HOGLIN_CLOSE)
                    && !tooHurtToFight(player) ? HOGLIN_ON_IT : null;
        }
        // A way out asked for: its walk under way stops where it is, as the goal gives out nothing more meanwhile (F-29).
        if (running != null && "native_goto".equals(running.skill()) && holdingForRescue(player)) return "A way out asked for; holding still";
        // Struck from behind as it backs off by a mob on foot still in reach a few ticks after (it kept pace: a back-off
        // pulling away from it walks on), the back-off breaks off for the fight, at the same health a fight is kept up at
        // (six, or the mob all but finished), and it is counted gainless as a back-off that ended with the mob in reach is
        // (A1), so the next plan fights it rather than back off again. Before, the walk ran on with the mob striking at its
        // back until it ended (F-22c104a2).
        if (running != null && running.label().startsWith("Back off") && struckBackingOff(player)) {
            backOffEndedAt = lastTick;
            return STRUCK_BACKING_OFF;
        }
        if (running == null || running.label().startsWith("Back off") || running.label().startsWith("Run from")
                || running.label().startsWith("Take cover") || running.label().startsWith("Hole up")
                || running.label().startsWith("Hold the passage") || running.label().startsWith(OUT_OF_REACH)
                // Nor the weapon taken to hand, a swap of one tick, for the mob it is taken up to fight (F-25c4cv).
                || running.label().equals(WEAPON_TO_HAND)) return null;
        // Short of breath, the way out of the water comes first: the next plan only chose it again, and in the live pair
        // on 41f9de9 Echo drowned at Y=8 so, its walk up for air stopped each time to fight back first (F-25c4af).
        // Still in deep water, the way out comes first whatever its breath: while there is one the goal gives it before
        // any fight, and stopped for the mob it was only given again, so the player neither left the water nor fought. In
        // E-40's iteration 12 (`e40a12-66a7c0a`) on 8675309 Echo, in a flooded passage with a drowned about, had its walk
        // out stopped so 502 times, and a drowned killed it there (F-25c4cg). Once out of the deep water, it is stopped
        // to fight as before.
        if (running.label().startsWith("Get out of the water") && (player.getAir() < player.getMaxAir() / 2
                || PlayerRuntime.inDeepWater(player) || wadingTwoDeep(player))) return null;
        // Rowing outruns what swims after it: a drowned is left behind, not fought from the seat (staged run 12's row
        // was cancelled every tick for one, and the boat drifted).
        if ("native_row".equals(running.skill()) || "native_boat".equals(running.skill())) return null;
        if (running.label().startsWith("Fight") || running.label().startsWith("Close in")) {
            // A hoglin fight under way within HOGLIN_CLOSE: a blow it lands now is held through its toss (cornered(), F-25c6i1).
            if (running.label().startsWith("Fight hoglin") || running.label().startsWith("Fight zoglin")) {
                var fought = hoglinAfter(player);
                if (fought != null && player.squaredDistanceTo(fought) <= HOGLIN_CLOSE * HOGLIN_CLOSE) {
                    tossFoe = fought.getUuid();
                    tossFoeAt = player.getServerWorld().getServer().getTicks();
                }
            }
            // Worn down mid-fight: break it off, as a player does, so backing off or taking cover can take over.
            // The same line below which the goal never starts a fight. Not a creeper faced behind a shield, though:
            // running from its blast is worse than taking it on the shield.
            boolean shielded = running.label().equals("Fight creeper") && player.getOffHandStack().isOf(Items.SHIELD);
            // A mob a hit has just knocked a few steps back still counts as one in reach. Nor a fight the plan chose because
            // there is no way off from the mob in reach (F-27's first replay): in F-27's capture run Sol, its way off blocked,
            // had the fight it was given broken off at once three times running while three zombies struck it.
            // Nor one the goal gave as held from backing off (F-25c4dh7): broken off, it was only given again the next turn.
            return !shielded && tooHurtToFight(player) && !heldToFight(player, true) ? "Badly hurt; break off the fight" : null;
        }
        var hoglin = hoglinAfter(player);
        if (hoglin != null && !outOfReach(player, hoglin) && !running.label().startsWith("Fight hoglin") && !running.label().startsWith("Fight zoglin")) {
            return HOGLIN_AFTER_IT;
        }
        // Badly hurt, the goal starts no fight (threats() is empty below six health), but a mob on foot in reach still stops
        // its work: defend() backs off from it, takes cover or, cornered, fights it. In ReplayGameTests' echo-73670 on main
        // `335da88` the hungry climb went on digging by hand with a zombie on the player, and the zombie killed it (F-25c4dd).
        // A creeper's fuse heard close by, none in sight (E-71f1a): its work stops for the run, as for one it sees.
        if (hissHeard() && creeperAfter(player) == null) return HISS_HEARD_STOP;
        List<MobEntity> threats = threats(player);
        boolean creeper = player.getHealth() >= 6 && creeperAfter(player) != null;
        MobEntity inReach = onFootInReach(player, mob -> !leftAlone(player, mob));
        if (threats.isEmpty() && !creeper && inReach == null) return null;
        // Hurt, getting out of a blaze's sight or keeping behind cover from it, with only a blaze in reach (and only blazes
        // after it): the step goes on. Walking out of its sight is walking away from it, as "Take cover" already is; stopped,
        // the goal backed off "the way it came" and into the blaze's line (F-25c6i3f; CI run 50874850291, attempt 1). Any
        // other mob in reach, or a creeper, still stops it.
        if (inReach instanceof net.minecraft.entity.mob.BlazeEntity && !creeper && hurtSpell && blazeWithdrawStep(running)
                && threats.stream().allMatch(m -> m instanceof net.minecraft.entity.mob.BlazeEntity)) {
            KindredMod.LOGGER.info("F-25c6i3f: {} keeps withdrawing from the blaze in reach ({} off)", player.getName().getString(),
                    String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(inReach)));
            return null;
        }
        return FIGHT_BACK_FIRST;
    }

    /** Whether the cell it withdraws to has a way clear of the nearest blaze it sees (F-25c6i3f4); false with none in sight. */
    private boolean clearWayToCover(ServerPlayerEntity player) {
        double range = dev.kindred.core.route.Sight.HORIZONTAL_RADIUS;
        var blaze = player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.BlazeEntity.class,
                        player.getBoundingBox().expand(range, range / 2, range), mob -> mob.isAlive() && player.canSee(mob)).stream()
                .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
        return blaze != null && withdrawTo != null && (player.getBlockPos().equals(withdrawTo) || hiddenByAClearWay(player, blaze, withdrawTo) != null);
    }

    /** A blaze it sees within sight range (F-25c6i3f3), as {@link #coverFromBlaze} looks for one. */
    private static boolean blazeInSight(ServerPlayerEntity player) {
        double range = dev.kindred.core.route.Sight.HORIZONTAL_RADIUS;
        return !player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.BlazeEntity.class,
                player.getBoundingBox().expand(range, range / 2, range), mob -> mob.isAlive() && player.canSee(mob)).isEmpty();
    }

    /** A step of the goal's defence or escape, which the blaze walk stop never ends (F-25c6i3f3). */
    private static boolean defenceStep(Task task) {
        String label = task.label();
        return combatTask(task) || urgentTask(task) || label.startsWith("Get out of the water") || label.equals(WEAPON_TO_HAND)
                || label.startsWith("Seal the shelter") || label.startsWith("Dig in");
    }

    /** Why a task is stopped for a mob that attacks. */
    static final String HOGLIN_AFTER_IT = "A hoglin is after it; out of its reach first";
    static final String FIGHT_BACK_FIRST = "A hostile mob is attacking; fight back first";

    /** The hurt spell's steps out of a blaze's sight and behind cover from it, which a blaze in reach does not stop (F-25c6i3f). */
    static final List<String> BLAZE_WITHDRAW_STEPS = BlazeWalkStop.WITHDRAW_STEPS;

    static boolean blazeWithdrawStep(Task task) {
        return task != null && BLAZE_WITHDRAW_STEPS.stream().anyMatch(task.label()::startsWith);
    }

    /**
     * The goal's own combat: while a goal runs it is the one controller of a fight, so these outrank the runtime's
     * tactical strikes and one-block retreats, which used to cut in between its steps (live runs flipped between
     * fighting, backing off and holing up every second before most deaths).
     */
    static boolean combatTask(Task task) {
        if (task == null) return false;
        String label = task.label();
        return label.startsWith("Fight") || label.startsWith("Close in") || label.startsWith("Back off") || label.startsWith("Take cover")
                || label.startsWith("Run from") || label.startsWith("Hold the passage") || label.startsWith(OUT_OF_REACH);
    }

    /** Goal work that outranks everything else: a creeper's escape, and digging out of a block the head is stuck in. */
    static boolean urgentTask(Task task) {
        return creeperTask(task) || task != null && (task.label().startsWith("Dig out of") || task.label().startsWith("Hole up"));
    }

    /** Creeper work outranks the runtime's one-block retreat: its own hit and run or sprint away is the better escape. */
    static boolean creeperTask(Task task) {
        return task != null && (task.label().equals("Fight creeper") || task.label().equals("Run from creeper")
                || task.label().equals("Take cover from creeper"));
    }

    /**
     * A task that did nothing because things moved under it (the player still finishing a walk, say) is not an
     * unreachable target: try it again, but set it aside after three such refusals in a row.
     */
    void taskRefusedForNow(Task task, long tick) {
        answers.bump(); // Refused for now: a new decision due (F-25c6j8).
        if (task != null && task.equals(homeStep)) homeStep = null;
        if (repeatFailures.merge(task, 1, Integer::sum) >= 3) {
            repeatFailures.remove(task);
            setAside.put(task, tick + 1200);
        }
    }

    /** Work stopped for a fight is not a failed target; plan again without counting it. */
    void taskInterrupted(Task task, String why) {
        // Its look for animals broken off by a mob: not taken up again that way (F-25c6k10).
        if (task != null && floorLook != null && "native_goto".equals(task.skill()) && floorLook.equals(position(task.args()))
                && (FIGHT_BACK_FIRST.equals(why) || HOGLIN_AFTER_IT.equals(why) || HISS_HEARD_STOP.equals(why))) floorLookTrouble("a fight", lastTick);
        taskInterrupted(task);
    }

    void taskInterrupted(Task task) {
        answers.bump(); // Interrupted: a new decision due (F-25c6j8).
        if (task != null && task.equals(homeStep)) homeStep = null;
        leg.elsewhere();
        progress = "Interrupted: " + (task == null ? "work" : task.label());
    }

    /** No hostile mob within earshot (sixteen blocks) of {@code pos}; endermen keep to themselves unless provoked. */
    private static boolean quietAround(ServerWorld world, BlockPos pos) {
        return Threats.in(world, new Box(pos).expand(16), mob -> mob.isAlive() && !(mob instanceof EndermanEntity)).isEmpty();
    }

    /** Pickaxes the player has broken, as vanilla's statistics count them. */
    private static int brokenPickaxes(ServerPlayerEntity player) {
        int broken = 0;
        for (Item pickaxe : List.of(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.GOLDEN_PICKAXE, Items.DIAMOND_PICKAXE,
                Items.NETHERITE_PICKAXE)) {
            broken += player.getStatHandler().getStat(net.minecraft.stat.Stats.BROKEN.getOrCreateStat(pickaxe));
        }
        return broken;
    }

    static boolean carriesPickaxe(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) if (inventory.getStack(slot).isIn(ItemTags.PICKAXES)) return true;
        return false;
    }

    /** A shield in the off hand or carried. */
    private static boolean shielded(ServerPlayerEntity player) {
        return player.getOffHandStack().isOf(Items.SHIELD) || ItemMoves.count(player.getInventory(), Items.SHIELD) > 0;
    }

    /** The best sword carried, on the tier scale (0 none, 2 stone, 3 iron). */
    private static int swordTier(ServerPlayerEntity player) {
        int best = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isIn(ItemTags.SWORDS)) best = Math.max(best, tier(stack.getItem()));
        }
        return best;
    }

    /** Damage of one full swing with the best sword on the tier scale (a fist with none). */
    private static float swordDamage(int tier) {
        return switch (tier) { case 0 -> 1; case 1 -> 4; case 2 -> 5; case 3 -> 6; case 4 -> 7; default -> 8; };
    }

    /** The nearest mob on foot after the player, within reach, that two full swings of its best sword will kill. */
    private static MobEntity finishable(ServerPlayerEntity player) {
        return finishable(player, 3.0);
    }

    private static MobEntity finishable(ServerPlayerEntity player, double reach) {
        if (!armed(player)) return null;
        float damage = swordDamage(swordTier(player)) * 0.9f; // Allowing for a little armour.
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(reach, 1.5, reach),
                        mob -> mob.isAlive() && mob.getTarget() == player && Threats.melee(mob) && player.distanceTo(mob) < reach
                                && player.canSee(mob) && NativePlayerBody.believedHealth(player, mob) <= 2 * damage, player, "finishable")
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** Closer than this, a shooter is a mob in reach (see {@link #onFootInReach}). */
    static final double POINT_BLANK = 2.0;

    /**
     * The nearest mob on foot after the player and in sight, close enough to strike it within a step. A shooter counts
     * once it stands closer than {@link #POINT_BLANK}: no block goes between them there, the cell it would go in holding
     * the shooter or the player. In e40a20-79a9aad on 20261030 Echo, at 2.7 health with a skeleton 0.8 blocks off, tried
     * cover into the skeleton's own cell ("Block placement produced no effect or was obstructed"), then, with no way off,
     * rested to heal in its line of fire and was shot (4 of 6 replays on main b7027be).
     */
    private static MobEntity onFootInReach(ServerPlayerEntity player) {
        return onFootInReach(player, mob -> true);
    }

    /** As {@link #onFootInReach(ServerPlayerEntity)}, only those {@code counted}. */
    private static MobEntity onFootInReach(ServerPlayerEntity player, Predicate<MobEntity> counted) {
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(3.0, 1.5, 3.0),
                        mob -> counted.test(mob) && mob.isAlive() && mob.getTarget() == player && !(mob instanceof CreeperEntity) && !Threats.airborne(mob)
                                && (!Threats.ranged(mob) || player.distanceTo(mob) < POINT_BLANK)
                                && player.distanceTo(mob) < 3.0 && player.canSee(mob), player, "on foot in reach")
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** A sword or an axe in the hotbar, as {@link #strike} would use. */
    private static boolean armed(ServerPlayerEntity player) {
        for (int s = 0; s < 9; s++) {
            var stack = player.getInventory().getStack(s);
            if (stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES)) return true;
        }
        return false;
    }

    static Task strike(ServerPlayerEntity player, net.minecraft.entity.LivingEntity target, String label) {
        // The hotbar weapon that deals the most over the fight, or the one hit that finishes the target (E-39e).
        int weapon = Weapons.choose(player, NativePlayerBody.believedHealth(player, target), true).map(Weapons.Held::slot).orElse(-1);
        var args = new LinkedHashMap<String, String>();
        args.put("target", target.getUuid().toString());
        if (weapon >= 0) args.put("slot", String.valueOf(weapon));
        return new Task("native_attack", Map.copyOf(args), label);
    }

    /**
     * Drops worth walking back for: route items a break left lying (say carried off by water), and its own
     * workstations (a table left behind cost run 57 its way on).
     */
    private static final Set<Item> KEEP = Set.of(Items.OBSIDIAN, Items.DIAMOND, Items.RAW_IRON, Items.FLINT, Items.CRAFTING_TABLE, Items.FURNACE);

    /**
     * A drop worth walking back for. Where trees grow only from what is planted, a sapling too: those a cut tree's
     * leaves drop as they decay are the island's only wood to come (sky-island run 2 cut its one tree, picked up none
     * and was left with no wood at all).
     */
    private boolean keep(ItemStack stack, boolean saplings) {
        return KEEP.contains(stack.getItem()) || wanted.contains(stack.getItem()) || saplings && stack.isIn(ItemTags.SAPLINGS)
                || stage == PortalRunPlanner.Stage.WOOD && stack.isIn(ItemTags.LOGS);
    }

    /**
     * At the wood stage, breath to spare, a log afloat that it can see within a short swim: swum to and picked up before
     * it goes ashore. Cut from the water, a stump's log comes down afloat, and in CI's full suite the tree-in-water
     * fixture went ashore without it, its only tree gone to the pool (F-25c4as).
     */
    private Optional<Task> woodAfloat(NativePlayerBody body) {
        var player = body.entity();
        if (stage != PortalRunPlanner.Stage.WOOD || player.getAir() < player.getMaxAir() * 2 / 3) return Optional.empty();
        return player.getServerWorld().getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(6, 3, 6),
                        drop -> drop.getStack().isIn(ItemTags.LOGS) && player.canSee(drop) && !blocked(drop.getBlockPos()))
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo))
                .map(drop -> go(drop.getBlockPos(), 0.6, true, "Pick up the log afloat"));
    }

    private Optional<Task> pickUpLoose(NativePlayerBody body) {
        var player = body.entity();
        // A drop in flowing water, such as the water poured for obsidian, waits until the water is taken back.
        var world = player.getServerWorld();
        boolean saplings = !groundBelow(player);
        var near = player.getBoundingBox().expand(8, 3, 8);
        var holding = Valuables.holding(player, lootWanted(player));
        var drops = world.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(LOOSE_REACH, 4, LOOSE_REACH),
                drop -> (keep(drop.getStack(), saplings) && near.contains(drop.getPos()) || worthTheWay(player, drop, holding))
                        // In sight, or a drop of its own break out of sight where it fell (F-22c94a): in the hole its lava
                        // left, under the shore, the obsidian it mined was never seen again and was left behind.
                        && (player.canSee(drop) || body.ownDrop(drop.getUuid())) && !blocked(drop.getBlockPos()) && !watched(world, drop)
                        && (world.getFluidState(drop.getBlockPos()).isEmpty() || world.getFluidState(drop.getBlockPos()).isStill()));
        if (drops.isEmpty()) {
            // One still in the water, close by: a moment for the water to drain off it rather than walk away from it (a
            // fixture's obsidian was left behind once caving without a shield was allowed). Five seconds at most each,
            // and not while its own poured water is still to be taken back: the site is in use until then (F-25c4cs).
            if (obsidianSite != null && siteInUse(world, obsidianSite)) return Optional.empty();
            if (dropWaits.size() > 256) dropWaits.clear();
            var settling = world.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(5, 3, 5),
                    drop -> keep(drop.getStack(), saplings) && !blocked(drop.getBlockPos()));
            for (ItemEntity drop : settling) {
                long since = dropWaits.computeIfAbsent(drop.getUuid(), id -> lastTick);
                if (lastTick - since < 100) return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Wait for the drop to settle"));
            }
            leftBehind(player, near, saplings);
            return Optional.empty();
        }
        ItemEntity nearest = drops.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElseThrow();
        String label = "Pick up " + Registries.ITEM.getId(nearest.getStack().getItem()).getPath().replace('_', ' ');
        // Sand or gravel coming down on the way to the drop, or into its cell: a moment for it to come to rest first, as
        // the tunnel waits before it steps in (F-25c4bv). The walk to flint from gravel it broke two cells off went
        // through the cell the next block was coming down into, and was buried there (F-25c4cl).
        if (comingDownOnTheWay(world, player.getBlockPos(), nearest.getBlockPos())) return Optional.of(settle(label));
        BlockPos at = nearest.getBlockPos();
        // Its walk to a drop just refused (F-22c114): the leaves in the way broken by hand, or else the drop set aside, as
        // a refused walk sets it aside.
        if (refusedPickup != null) {
            BlockPos refused = refusedPickup;
            refusedPickup = null;
            if (refused.equals(at)) {
                Optional<Task> leaves = leavesToDrop(body, at, label);
                if (leaves.isPresent()) return leaves;
            }
            avoid(refused, false, false, lastTick);
            if (refused.equals(at)) return Optional.empty();
        }
        Optional<Task> intoIt = intoTheDropsCell(body, nearest, at, label);
        if (intoIt != null) return intoIt;
        return Optional.of(go(at, 0.6, false, label));
    }

    /** A drop's cell whose walk was just refused, for its next look (F-22c114); null when there is none. */
    private BlockPos refusedPickup;
    /** The leaves broken on the way to each drop's cell, by the cell, so that a way that never opens is set aside after all. */
    private final Map<Long, Integer> leafClears = new HashMap<>();
    static final int LEAF_CLEARS = 4;

    /**
     * The leaves in the way to a drop in reach, the first block between its eyes and the drop, broken by hand (F-22c114):
     * a log cut from a tree falls into the cell beside the trunk, walled round by the tree's leaves, and no walk gets into
     * it. Only leaves, and only {@value #LEAF_CLEARS} to a cell; empty when the first block in the way is anything else.
     */
    private Optional<Task> leavesToDrop(NativePlayerBody body, BlockPos at, String label) {
        if (leafClears.getOrDefault(at.asLong(), 0) >= LEAF_CLEARS) return Optional.empty();
        var world = body.entity().getServerWorld();
        Optional<BlockPos> cover = obstruction(body, at);
        if (cover.isEmpty() || !world.getBlockState(cover.get()).isIn(BlockTags.LEAVES)) return Optional.empty();
        if (leafClears.size() > 256) leafClears.clear();
        leafClears.merge(at.asLong(), 1, Integer::sum);
        return Optional.of(breakAt(cover.get(), "Clear the leaves to the drop: " + label.toLowerCase(java.util.Locale.ROOT)));
    }

    /** How long a drop with no way into its cell is set aside, in ticks: a minute (F-22c74). */
    private static final long DROP_NO_WAY = 1200;

    /**
     * A drop lying in a cell no walk gets into (F-22c74): under a pocket one high in its own pit, the cell under the pocket
     * mined and the stone over the pocket left. Its head room is opened, as a player digs it out, when the block over the
     * pocket is one it may break now; else the drop is set aside for a minute and the walk not asked, since every walk
     * there was refused after the whole search. Null when a walk can get into the drop's cell.
     */
    private Optional<Task> intoTheDropsCell(NativePlayerBody body, ItemEntity drop, BlockPos at, String label) {
        var world = body.entity().getServerWorld();
        var navigator = new NativeNavigator(world).throughDoors();
        if (navigator.enterable(at, feet -> Math.sqrt(feet.getSquaredDistance(at)) <= 0.61)) return null;
        // Not set aside for a minute while its obsidian site is in use, or while its cell is wet (F-22c94): the obsidian lies
        // in the hole its lava left, where the poured water runs till it is taken back and drains, and set aside then,
        // nothing went back for it after (CI on #355, #357 and #360). While the site is in use, the site's own steps first,
        // as for a drop in the water (F-25c4cs); then, wet, the drop's own settle wait. Still no way in after, set aside.
        if (obsidianSite != null && siteInUse(world, obsidianSite)) return Optional.empty();
        if (!world.getFluidState(at).isEmpty()) {
            if (dropWaits.size() > 256) dropWaits.clear();
            long since = dropWaits.computeIfAbsent(drop.getUuid(), id -> lastTick);
            if (lastTick - since < 100) return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Wait for the drop to settle"));
        }
        BlockPos pocket = at.up(), head = at.up(2);
        if (navigator.passable(pocket) && !navigator.passable(head) && breakableNow(body, head)
                && world.getFluidState(head.up()).isEmpty() && !(world.getBlockState(head.up()).getBlock() instanceof net.minecraft.block.FallingBlock)) {
            return Optional.of(breakAt(head, "Open the head room over the drop: " + label.toLowerCase(java.util.Locale.ROOT)));
        }
        Optional<Task> leaves = leavesToDrop(body, at, label);
        if (leaves.isPresent()) return leaves;
        setAside(at, lastTick + DROP_NO_WAY);
        KindredMod.LOGGER.info("{} sets aside the drop at {}: no way into its cell, and its head room not to be opened ({}); its history: {} (F-22c135i1)",
                body.entity().getName().getString(), at.toShortString(), label, dropHistory.take(at.asLong()));
        return Optional.empty();
    }

    /** The drops it was told of leaving behind, by their id, each told once (F-22c60's diagnostics). */
    private final Set<java.util.UUID> toldLeft = new HashSet<>();

    /**
     * A drop worth walking back for, close by, that it is leaving to go on: each check that kept it from a pickup, said
     * once at info. A fixture's obsidian, mined from lava under poured water, was left lying under CI's load as the
     * player went on exploring, its waits for the drop to settle cut short; which check left it could not be told
     * (#161's and #162's CI) (F-22c60's diagnostics).
     */
    private void leftBehind(ServerPlayerEntity player, Box near, boolean saplings) {
        var world = player.getServerWorld();
        for (ItemEntity drop : world.getEntitiesByClass(ItemEntity.class, near, d -> d.isAlive() && keep(d.getStack(), saplings))) {
            if (toldLeft.size() > 256) toldLeft.clear();
            if (!toldLeft.add(drop.getUuid())) continue;
            var fluid = world.getFluidState(drop.getBlockPos());
            Long since = dropWaits.get(drop.getUuid());
            long dropKey = drop.getBlockPos().asLong();
            String why = coverHeld.contains(dropKey) ? " (cover held)"
                    : cellsAside.blocked(dropKey, lastTick) ? " (set aside: " + asideBy.getOrDefault(dropKey, "by an earlier goal or a replay's memory") + ")" : "";
            KindredMod.LOGGER.info("{} leaves {} lying at {} ({}): in sight {}, blocked {}{}, watched {}, in water {}{}, settle wait {}, within the wait's reach {}; the obsidian site {}; the player at {}; its history: {}",
                    player.getName().getString(), drop.getStack(), drop.getBlockPos().toShortString(),
                    String.format(java.util.Locale.ROOT, "%.2f, %.2f, %.2f", drop.getX(), drop.getY(), drop.getZ()),
                    player.canSee(drop), blocked(drop.getBlockPos()), why, watched(world, drop), !fluid.isEmpty(), fluid.isEmpty() ? "" : fluid.isStill() ? " (still)" : " (flowing)",
                    since == null ? "none" : (lastTick - since) + " ticks", player.getBoundingBox().expand(5, 3, 5).contains(drop.getPos()),
                    obsidianSite == null ? "none" : obsidianSite.lava().toShortString(),
                    String.format(java.util.Locale.ROOT, "%.2f, %.2f, %.2f", player.getX(), player.getY(), player.getZ()), dropHistory.take(dropKey));
        }
    }

    /**
     * Sand or gravel coming down ({@link #comingDown}) into a cell on the straight way from {@code from} to {@code to}, at
     * either one's height, or into {@code to} itself: a short walk's way, as to a drop in reach. Not where it stands: what
     * comes down there is the wall it digs out of ({@link #digOut}), and waiting under it would not help.
     */
    static boolean comingDownOnTheWay(ServerWorld world, BlockPos from, BlockPos to) {
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(from.getSquaredDistance(to)) * 2));
        var seen = new java.util.HashSet<Long>();
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            int x = (int) Math.floor(from.getX() + 0.5 + (to.getX() - from.getX()) * t);
            int z = (int) Math.floor(from.getZ() + 0.5 + (to.getZ() - from.getZ()) * t);
            if (x == from.getX() && z == from.getZ()) continue;
            for (int y : new int[]{from.getY(), to.getY()}) {
                BlockPos cell = new BlockPos(x, y, z);
                if (seen.add(cell.asLong()) && comingDown(world, cell)) return true;
            }
        }
        return false;
    }

    /** When the player started waiting for each drop still in water. */
    private final Map<java.util.UUID, Long> dropWaits = new HashMap<>();

    // ------------------------------------------------------------------ valuables (E-42)

    /** How far it looks for a loose drop worth going for: what lies further is out of mind by the time it gets there. */
    private static final int LOOSE_REACH = 16;
    /** How far it looks for a cart in a mineshaft's tunnels, and goes for a gold block it has seen. */
    private static final int CART_REACH = 32, GOLD_REACH = 32;

    /** Containers and carts it has looted, or could not get into in three tries, so it goes to each once. */
    private final Set<Long> looted = new HashSet<>();
    private final Set<java.util.UUID> cartsLooted = new HashSet<>();
    private final Map<String, Integer> lootTries = new HashMap<>();

    /**
     * What its run wants it to have, for the value model: what the tasks ahead want (F-25c7), more than it holds, and
     * food for the run.
     */
    Map<String, Integer> lootWanted(ServerPlayerEntity player) {
        var wants = new HashMap<String, Integer>();
        var inventory = player.getInventory();
        for (Item item : wanted) wants.put(Registries.ITEM.getId(item).toString(), inventory.count(item) + 16);
        wants.put(Worth.FOOD, PortalRunPlanner.RUN_FOOD);
        return wants;
    }

    /**
     * A drop worth the way to it as the value model has it, nobody's throw: something tossed was tossed to someone, or
     * thrown away by the player itself.
     */
    private static boolean worthTheWay(ServerPlayerEntity player, ItemEntity drop, Worth.Holding holding) {
        if (drop.getOwner() != null) return false;
        return Worth.detour(Valuables.judge(drop.getStack(), holding)) >= Math.sqrt(player.squaredDistanceTo(drop));
    }

    /**
     * Valuables in sight and worth the way to them (E-42), as a player never walks past them: a structure's chest or
     * barrel nobody has opened, or a chest minecart in a mineshaft's tunnels, walked to and looted of what is worth
     * taking; and gold blocks, as ruined portals have, mined with an iron pickaxe.
     */
    private Optional<Task> lootNearby(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        int cartWay = Worth.detour(Worth.Container.MINESHAFT_CART.expected());
        var carts = world.getEntitiesByClass(net.minecraft.entity.vehicle.StorageMinecartEntity.class,
                player.getBoundingBox().expand(CART_REACH, 8, CART_REACH),
                cart -> !cartsLooted.contains(cart.getUuid()) && Valuables.unrolled(cart) && player.canSee(cart)
                        && Math.sqrt(player.squaredDistanceTo(cart)) <= cartWay && !blocked(cart.getBlockPos()) && !dangerous(cart.getBlockPos()));
        var cart = carts.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo));
        if (cart.isPresent()) {
            if (player.canInteractWithEntity(cart.get(), 0)) {
                return Optional.of(new Task("native_loot", Map.of("cart", cart.get().getUuid().toString()), "Loot the chest minecart"));
            }
            return Optional.of(go(cart.get().getBlockPos(), 2.0, false, "Walk to the chest minecart at " + cart.get().getBlockPos().toShortString()));
        }
        var chest = knowledge.nearest(world, WorldKnowledge.Kind.CONTAINER, feet,
                pos -> !looted.contains(pos.asLong()) && Valuables.unrolled(world, pos) && !blocked(pos) && !unreachable(pos) && !dangerous(pos)
                        && Math.sqrt(pos.getSquaredDistance(feet)) <= Worth.detour(Valuables.kind(world, pos).expected()));
        if (chest.isPresent()) {
            BlockPos pos = chest.get();
            if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos)) <= 4.5 * 4.5) {
                return Optional.of(new Task("native_loot", coords(pos, Map.of()), "Loot the chest at " + pos.toShortString()));
            }
            return Optional.of(go(pos, 2.5, false, "Walk to the chest at " + pos.toShortString()));
        }
        // A gold block is nine ingots: worth the way to it as far as it is seen, with a pickaxe that takes it.
        return gather(body, WorldKnowledge.Kind.GOLD_BLOCK, GOLD_REACH, "gold block");
    }

    // ------------------------------------------------------------------ food

    /** Hunt the nearest adult animal of {@code kind} in sight (chickens for their feathers), picking up what it drops. */
    Optional<Task> huntFor(ServerPlayerEntity player, Class<? extends PassiveEntity> kind, String what) {
        return huntFor(player, kind, what, 24);
    }

    /** As {@link #huntFor(ServerPlayerEntity, Class, String)}, for an animal up to {@code reach} blocks off. */
    Optional<Task> huntFor(ServerPlayerEntity player, Class<? extends PassiveEntity> kind, String what, int reach) {
        var world = player.getServerWorld();
        var animals = world.getEntitiesByClass(kind, player.getBoundingBox().expand(reach, 8, reach),
                animal -> animal.isAlive() && !animal.isBaby() && !blocked(animal.getBlockPos()) && player.canSee(animal));
        if (animals.isEmpty()) return Optional.empty();
        PassiveEntity nearest = animals.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElseThrow();
        if (player.squaredDistanceTo(nearest) <= 2.8 * 2.8) return Optional.of(strike(player, nearest, "Hunt " + what));
        return Optional.of(go(nearest.getBlockPos(), 2.0, false, "Approach " + what));
    }

    /**
     * Fishing for food (E-05), as players fish: still open water within twelve blocks, and its rod to hand (one made of
     * two string and three sticks it holds, at a table close by or one it puts down, when it has none), to where it can
     * cast onto the water, and a
     * cast; empty without a rod or the makings of one, or without water.
     */
    Optional<Task> fish(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        var inventory = player.getInventory();
        int rod = -1;
        for (int slot = 0; slot < 36 && rod < 0; slot++) if (inventory.getStack(slot).isOf(Items.FISHING_ROD)) rod = slot;
        if (rod < 0 && !rodMakings(player)) return Optional.empty();
        BlockPos feet = player.getBlockPos(), water = null;
        double best = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(feet.add(-12, -3, -12), feet.add(12, 1, 12))) {
            var fluid = world.getFluidState(pos);
            if (!fluid.isIn(FluidTags.WATER) || !fluid.isStill() || !world.getBlockState(pos.up()).isAir()) continue;
            double d = feet.getSquaredDistance(pos);
            // Not the water underfoot: a cast a few blocks out.
            if (d < 4 || d >= best) continue;
            best = d;
            water = pos.toImmutable();
        }
        if (water == null) return Optional.empty();
        if (rod < 0) return craftAtTable(body, "fishing_rod");
        if (rod >= 9) {
            int free = 8;
            for (int slot = 0; slot < 9; slot++) if (inventory.getStack(slot).isEmpty()) { free = slot; break; }
            return Optional.of(new Task("native_swap", Map.of("source", String.valueOf(rod), "target", String.valueOf(free)), "Rod to hand"));
        }
        if (Math.sqrt(best) > 6) return Optional.of(go(water, 4.0, true, "To the water to fish"));
        return Optional.of(new Task("native_fish", Map.of("x", String.valueOf(water.getX()), "y", String.valueOf(water.getY()),
                "z", String.valueOf(water.getZ()), "slot", String.valueOf(rod), "seconds", "60"), "Fish for food"));
    }

    /** No fishing rod, and the two string and three sticks to make one. */
    private static boolean rodMakings(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        return inventory.count(Items.FISHING_ROD) == 0 && inventory.count(Items.STRING) >= 2 && inventory.count(Items.STICK) >= 3;
    }

    /**
     * Food dropped or animals in sight, as the goal hunts for its stock: a player's food to last (F-25c9), sparing the
     * animals {@code spare} names (those it is penning).
     */
    Optional<Task> huntFood(NativePlayerBody body, java.util.function.Predicate<PassiveEntity> spare) {
        return hunt(body, spare);
    }

    private Optional<Task> hunt(NativePlayerBody body) {
        return hunt(body, animal -> false);
    }

    /** Where it last saw an animal it could hunt, and when (F-22c27). */
    private record GameSighting(BlockPos at, long tick) { }

    /** How long a sighting of game is remembered: a minute, the length of a chase. */
    private static final long GAME_MEMORY = 1200;

    /** The game it saw lately, by animal: only what it saw, nothing hidden. */
    private final Map<java.util.UUID, GameSighting> gameSeen = new HashMap<>();

    /**
     * No game in sight: back to where it last saw some, the nearest such place first, before it walks out to look. Led
     * off from the herd (a cow that fled drew its chase out of the 24 blocks it looks about it), it explored and found
     * no way off the field, and began its base short of food (F-22c27). Chasing off the field's edge, a drop of three,
     * it could not walk back up: the way back may dig, stair and pillar, as a player gets back up a ledge. A place is
     * forgotten once it stands there, once no way there is found, or a minute on.
     */
    private Optional<Task> backToGame(NativePlayerBody body, long now) {
        var player = body.entity();
        BlockPos feet = player.getBlockPos();
        gameSeen.values().removeIf(seen -> now - seen.tick() > GAME_MEMORY || seen.at().getSquaredDistance(feet) <= 4 * 4);
        // Mid-jump a way is planned on landing: nothing is forgotten meanwhile.
        if (!gameSeen.isEmpty() && !player.isOnGround() && !player.isTouchingWater()) {
            return Optional.of(new Task("native_wait", Map.of("seconds", "1"), "Land, then back to where it saw game"));
        }
        while (!gameSeen.isEmpty()) {
            var back = gameSeen.entrySet().stream().min(java.util.Comparator.comparingDouble(e -> e.getValue().at().getSquaredDistance(feet))).orElseThrow();
            BlockPos at = back.getValue().at();
            Optional<Task> way = buildRoute(body, at, cell -> cell.getSquaredDistance(at) <= 2 * 2, false,
                    "To where it last saw game at " + at.toShortString());
            if (way.isPresent()) return way;
            gameSeen.remove(back.getKey());
        }
        return Optional.empty();
    }

    /** When a hunt's set-aside line was last said, at most one a second (F-25c6j3). */
    private long huntAsideSaidAt = -1;

    private void huntAsideSaid(ServerPlayerEntity player, BlockPos at, String why) {
        if (huntAsideSaidAt >= 0 && lastTick - huntAsideSaidAt < 20) return;
        huntAsideSaidAt = lastTick;
        KindredMod.LOGGER.info("{} sets aside the food drop at {} for the hunt: {} (F-25c6j3)", player.getName().getString(), at.toShortString(), why);
    }

    /** How many grown animals of each kind it hunts are in its sight. */
    private Map<net.minecraft.entity.EntityType<?>, Integer> kindsInSight(ServerPlayerEntity player) {
        var kinds = new HashMap<net.minecraft.entity.EntityType<?>, Integer>();
        for (PassiveEntity animal : gameInSight(player, animal -> false)) kinds.merge(animal.getType(), 1, Integer::sum);
        return kinds;
    }

    /** The animals it has said it struck. */
    private final Set<java.util.UUID> struckSaid = new HashSet<>();

    /** Each animal it strikes, said once, with how many of its kind it saw and what it held (F-25c4en's live measure). */
    private void struckSaid(ServerPlayerEntity player, PassiveEntity animal, int inSight, int points) {
        if (struckSaid.size() >= 256) struckSaid.clear();
        if (!struckSaid.add(animal.getUuid())) return;
        KindredMod.LOGGER.info("{} hunt: strikes a {}, {} of its kind in sight, {} points in the bag{} (F-25c4en)", player.getName().getString(),
                Registries.ENTITY_TYPE.getId(animal.getType()).getPath(), inSight, points, inSight <= FoodStock.PAIR ? ", one of the last two" : "");
    }

    /** Food lying in sight close by. */
    private List<ItemEntity> foodDrops(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        return world.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(8, 4, 8),
                drop -> drop.getStack().contains(DataComponentTypes.FOOD) && safeFood(drop.getStack()) && player.canSee(drop)
                        && !blocked(drop.getBlockPos()) && !watched(world, drop));
    }

    /** The grown animals in sight it hunts for food, but those {@code spare} names. */
    private List<PassiveEntity> gameInSight(ServerPlayerEntity player, java.util.function.Predicate<PassiveEntity> spare) {
        return player.getServerWorld().getEntitiesByClass(PassiveEntity.class, player.getBoundingBox().expand(24, 8, 24),
                animal -> animal.isAlive() && !animal.isBaby() && !blocked(animal.getBlockPos()) && !spare.test(animal)
                && (animal instanceof CowEntity || animal instanceof PigEntity || animal instanceof SheepEntity
                || animal instanceof ChickenEntity || animal instanceof RabbitEntity) && player.canSee(animal));
    }

    private Optional<Task> hunt(NativePlayerBody body, java.util.function.Predicate<PassiveEntity> spare) {
        var player = body.entity();
        var world = player.getServerWorld();
        var drops = foodDrops(player);
        // A drop no walk gets into is set aside as the loose pickup sets it aside (F-25c6j3): its walk just refused, the
        // leaves in the way first, else avoided; its cell with no way in and no head room to open, set aside a minute. The
        // hunt asked "Pick up food" of meat lying where no walk went, again and again, the refusal never read (F-25c6j1's
        // Famished, run 7 of the diagnostic: a cow's one beef, which the loose pickup passes over as not worth its detour).
        for (ItemEntity drop : drops) {
            BlockPos at = drop.getBlockPos();
            if (refusedPickup != null && refusedPickup.equals(at)) {
                refusedPickup = null;
                Optional<Task> leaves = leavesToDrop(body, at, "Pick up food");
                if (leaves.isPresent()) return leaves;
                avoid(at, false, false, lastTick);
                huntAsideSaid(player, at, "its walk refused");
                continue;
            }
            Optional<Task> intoIt = intoTheDropsCell(body, drop, at, "Pick up food");
            if (intoIt != null) {
                if (intoIt.isPresent()) return intoIt;
                huntAsideSaid(player, at, "no way into its cell");
                continue;
            }
            return Optional.of(go(at, 0.6, false, "Pick up food"));
        }
        // From twelve points up, the last two of a kind in sight are left, whatever the hunt is for (F-25c4en).
        int points = foodPoints(player);
        var kinds = kindsInSight(player);
        java.util.function.Predicate<PassiveEntity> pair = animal -> FoodStock.spared(points, kinds.getOrDefault(animal.getType(), 0));
        for (PassiveEntity left : gameInSight(player, pair.negate())) gameSeen.remove(left.getUuid()); // Left, not lost: no walk back to it.
        var animals = gameInSight(player, spare.or(pair));
        long now = world.getTime();
        for (PassiveEntity animal : animals) gameSeen.put(animal.getUuid(), new GameSighting(animal.getBlockPos().toImmutable(), now));
        if (animals.isEmpty()) return backToGame(body, now);
        PassiveEntity nearest = animals.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElseThrow();
        if (player.squaredDistanceTo(nearest) <= 2.8 * 2.8) {
            struckSaid(player, nearest, kinds.getOrDefault(nearest.getType(), 0), points);
            return Optional.of(strike(player, nearest, "Hunt " + Registries.ENTITY_TYPE.getId(nearest.getType()).getPath()));
        }
        return Optional.of(go(nearest.getBlockPos(), 2.0, false, "Approach " + Registries.ENTITY_TYPE.getId(nearest.getType()).getPath()));
    }

    // ------------------------------------------------------------------ replay memory (F-27a)

    /** At most this many entries of each kind of memory go into a replay: a capture's size is bounded. */
    static final int MEMORY_CAP = 512;
    /** Task arguments a set-aside task may carry into a replay besides its x, y, z: none of them names a place or a thing. */
    private static final Set<String> PLAIN_ARGS = Set.of("seconds", "slot", "mode", "side", "range", "action", "guarded",
            "count", "collect", "partial", "direction", "drop", "dirs", "blocks", "recipe", "source");

    /** {@code pos} as a position in the box at {@code origin}, or null when it lies outside it. */
    private static int[] inBox(BlockPos pos, BlockPos origin, int width, int height) {
        if (pos == null) return null;
        int x = pos.getX() - origin.getX(), y = pos.getY() - origin.getY(), z = pos.getZ() - origin.getZ();
        return x < 0 || y < 0 || z < 0 || x >= width || y >= height || z >= width ? null : new int[] {x, y, z};
    }

    private static com.google.gson.JsonArray array(int[] at) {
        var array = new com.google.gson.JsonArray();
        for (int v : at) array.add(v);
        return array;
    }

    /**
     * What this goal remembers of the scene box at {@code origin}, copied as it stands at {@code tick} for a spell or death
     * replay (F-27a): the targets it set aside and why, those it found it could not reach and from where, its approaches,
     * the cover it holds, the trees it gave up, the steps it set aside, the blocks it knows by kind, where it dug,
     * tunnelled and walked caves, its home, and its stranding, exploring and stuck counts. Only its own fields are copied,
     * never the world: a replay knows no more than the player did. Positions are relative to the box, times are ticks
     * left; what lies outside the box is left out (the replay's world has nothing there), at most {@link #MEMORY_CAP} of
     * each kind. The stronghold leg's places go with it, in the box or out (F-27a13, {@link StrongholdLeg#memoryIn}); its own
     * portal site only when its whole frame and stand are in the box, since the goal works on those blocks. Taken only when a
     * replay is written.
     */
    com.google.gson.JsonObject memoryIn(BlockPos origin, int width, int height, long tick) {
        var memory = new com.google.gson.JsonObject();
        memory.addProperty("version", 1);
        int[] left = {0};
        var blocked = new com.google.gson.JsonArray();
        for (var entry : cellsAside.blockedUntil().entrySet()) {
            int[] at = inBox(BlockPos.fromLong(entry.getKey()), origin, width, height);
            if (entry.getValue() <= tick) continue;
            if (at == null || blocked.size() >= MEMORY_CAP) { left[0]++; continue; }
            var one = new com.google.gson.JsonObject();
            one.add("at", array(at));
            one.addProperty("left", entry.getValue() - tick);
            blocked.add(one);
        }
        memory.add("blocked", blocked);
        memory.add("failures", counts(cellsAside.failures(), origin, width, height, left));
        memory.add("approaches", counts(approaches, origin, width, height, left));
        var unreachable = new com.google.gson.JsonArray();
        for (var entry : cellsAside.unreachableUntil().entrySet()) {
            int[] at = inBox(BlockPos.fromLong(entry.getKey()), origin, width, height);
            if (at == null || unreachable.size() >= MEMORY_CAP) { left[0]++; continue; }
            var one = new com.google.gson.JsonObject();
            one.add("at", array(at));
            one.addProperty("left", Math.max(0, entry.getValue() - tick));
            // Where it found no way from: kept only in the box; outside it the replay has no such place.
            Cell given = cellsAside.unreachableFrom(entry.getKey());
            int[] from = given == null ? null : inBox(pos(given), origin, width, height);
            if (from != null) one.add("from", array(from));
            unreachable.add(one);
        }
        memory.add("unreachable", unreachable);
        memory.add("coverHeld", cells(coverHeld, false, origin, width, height, left));
        memory.add("treesGivenUp", columns(treesGivenUp, origin, width, height, left));
        memory.add("dug", cells(digger.dugCells(), false, origin, width, height, left));
        memory.add("tunnelled", cells(digger.tunnelledCells(), false, origin, width, height, left));
        memory.add("visitedCaves", cells(visitedCaves, true, origin, width, height, left));
        var tasks = new com.google.gson.JsonArray();
        for (var entry : setAside.entrySet()) {
            if (entry.getValue() <= tick) continue;
            var task = entry.getKey();
            BlockPos at = position(task.args());
            int[] rel = at == null ? null : inBox(at, origin, width, height);
            boolean plain = task.args().keySet().stream().allMatch(key -> PLAIN_ARGS.contains(key) || key.equals("x") || key.equals("y") || key.equals("z"));
            if (!plain || at != null && rel == null || tasks.size() >= MEMORY_CAP) { left[0]++; continue; }
            var one = new com.google.gson.JsonObject();
            one.addProperty("skill", task.skill());
            one.addProperty("label", task.label());
            var args = new com.google.gson.JsonObject();
            task.args().forEach((key, value) -> { if (!key.equals("x") && !key.equals("y") && !key.equals("z")) args.addProperty(key, value); });
            one.add("args", args);
            if (rel != null) one.add("at", array(rel));
            one.addProperty("left", entry.getValue() - tick);
            tasks.add(one);
        }
        memory.add("setAside", tasks);
        var known = new com.google.gson.JsonObject();
        for (var kind : WorldKnowledge.Kind.values()) {
            var list = new com.google.gson.JsonArray();
            for (BlockPos pos : knowledge.all(kind)) {
                int[] at = inBox(pos, origin, width, height);
                if (at == null || list.size() >= MEMORY_CAP) { left[0]++; continue; }
                list.add(array(at));
            }
            if (!list.isEmpty()) known.add(kind.name(), list);
        }
        memory.add("known", known);
        int[] homeAt = inBox(home, origin, width, height);
        if (homeAt != null) memory.add("home", array(homeAt));
        int[] stranded = inBox(strandedAt, origin, width, height);
        if (stranded != null) {
            memory.add("strandedAt", array(stranded));
            memory.addProperty("strandedWalks", strandedWalks);
            memory.addProperty("strandedAgo", tick - strandedTick);
        }
        if (exploreHeading != null) memory.addProperty("exploreHeading", exploreHeading.asString());
        memory.addProperty("exploreStalls", exploreStalls);
        memory.addProperty("exploreFailures", exploreFailures);
        memory.addProperty("stuckSpells", stuckSpells);
        memory.addProperty("legLatchedTicks", legLatchedTicks);
        memory.addProperty("stuckLevel", stuckLevel);
        var leg = stronghold.memoryIn(origin);
        if (leg != null) memory.add("leg", leg);
        if (portalSite != null) {
            int[] first = inBox(portalSite.at(0, 0), origin, width, height), last = inBox(portalSite.at(3, 4), origin, width, height);
            int[] stand = inBox(portalSite.stand(), origin, width, height);
            if (first == null || last == null || stand == null) left[0]++;
            else {
                var site = new com.google.gson.JsonObject();
                site.add("origin", array(first));
                site.addProperty("along", portalSite.along().asString());
                site.addProperty("toward", portalSite.toward().asString());
                site.add("stand", array(stand));
                site.addProperty("adopted", portalAdopted);
                memory.add("portalSite", site);
            }
        }
        memory.addProperty("leftOut", left[0]);
        return memory;
    }

    private static com.google.gson.JsonArray counts(Map<Long, Integer> map, BlockPos origin, int width, int height, int[] left) {
        var list = new com.google.gson.JsonArray();
        for (var entry : map.entrySet()) {
            int[] at = inBox(BlockPos.fromLong(entry.getKey()), origin, width, height);
            if (at == null || list.size() >= MEMORY_CAP) { left[0]++; continue; }
            var one = new com.google.gson.JsonObject();
            one.add("at", array(at));
            one.addProperty("n", entry.getValue());
            list.add(one);
        }
        return list;
    }

    /** Block cells, or with {@code fourBlock} 4×4×4 cells (kept by their least corner), in the box. */
    private static com.google.gson.JsonArray cells(Set<Long> set, boolean fourBlock, BlockPos origin, int width, int height, int[] left) {
        var list = new com.google.gson.JsonArray();
        for (long key : set) {
            BlockPos cell = BlockPos.fromLong(key);
            BlockPos pos = fourBlock ? new BlockPos(cell.getX() << 2, cell.getY() << 2, cell.getZ() << 2) : cell;
            int[] at = inBox(pos, origin, width, height);
            if (at == null || list.size() >= MEMORY_CAP) { left[0]++; continue; }
            list.add(array(at));
        }
        return list;
    }

    /** Four-block columns (x and z only), kept by their least corner at the box's floor. */
    private static com.google.gson.JsonArray columns(Set<Long> set, BlockPos origin, int width, int height, int[] left) {
        var list = new com.google.gson.JsonArray();
        for (long key : set) {
            BlockPos column = BlockPos.fromLong(key);
            int[] at = inBox(new BlockPos(column.getX() << 2, origin.getY(), column.getZ() << 2), origin, width, height);
            if (at == null || list.size() >= MEMORY_CAP) { left[0]++; continue; }
            list.add(array(at));
        }
        return list;
    }

    /**
     * Puts back what {@link #memoryIn} copied, for a replay whose box now stands at {@code origin} at {@code tick}: those
     * fields and nothing else. An entry outside the box, malformed or of a kind it does not know is dropped, not guessed;
     * the notes say what was dropped. A four-block cell is put back as the cell its least corner falls in now.
     */
    List<String> restoreMemory(com.google.gson.JsonObject memory, BlockPos origin, int width, int height, long tick) {
        return restoreMemory(memory, origin, width, height, tick, null);
    }

    /** As above, for a player in {@code world} (a dimension's id): the blocks it knew are of that world and outlast its first sweep (F-27a14). */
    List<String> restoreMemory(com.google.gson.JsonObject memory, BlockPos origin, int width, int height, long tick, String world) {
        var dropped = new java.util.ArrayList<String>();
        if (memory == null) return dropped;
        if (!memory.has("version") || memory.get("version").getAsInt() != 1) {
            dropped.add("all: version " + memory.get("version"));
            return dropped;
        }
        var known = Set.of("version", "blocked", "failures", "approaches", "unreachable", "coverHeld", "treesGivenUp", "dug",
                "tunnelled", "visitedCaves", "setAside", "known", "home", "strandedAt", "strandedWalks", "strandedAgo",
                "exploreHeading", "exploreStalls", "exploreFailures", "stuckSpells", "stuckLevel", "leftOut", "legLatchedTicks", "leg", "portalSite");
        for (String key : memory.keySet()) if (!known.contains(key)) dropped.add(key + ": not known");
        java.util.function.Function<com.google.gson.JsonElement, BlockPos> at = element -> {
            try {
                var array = element.getAsJsonArray();
                int x = array.get(0).getAsInt(), y = array.get(1).getAsInt(), z = array.get(2).getAsInt();
                if (array.size() != 3 || x < 0 || y < 0 || z < 0 || x >= width || y >= height || z >= width) return null;
                return origin.add(x, y, z);
            } catch (RuntimeException malformed) {
                return null;
            }
        };
        java.util.function.BiConsumer<String, java.util.function.Consumer<com.google.gson.JsonObject>> each = (key, put) -> {
            if (!memory.has(key)) return;
            for (var element : memory.getAsJsonArray(key)) {
                try {
                    put.accept(element.getAsJsonObject());
                } catch (RuntimeException malformed) {
                    dropped.add(key + ": " + element);
                }
            }
        };
        java.util.function.BiConsumer<String, java.util.function.Consumer<BlockPos>> cellsOf = (key, put) -> {
            if (!memory.has(key)) return;
            for (var element : memory.getAsJsonArray(key)) {
                BlockPos pos = at.apply(element);
                if (pos == null) dropped.add(key + ": " + element);
                else put.accept(pos);
            }
        };
        each.accept("blocked", one -> {
            BlockPos pos = at.apply(one.get("at"));
            if (pos == null) { dropped.add("blocked: " + one); return; }
            cellsAside.until(pos.asLong(), tick + one.get("left").getAsLong());
        });
        each.accept("failures", one -> {
            BlockPos pos = at.apply(one.get("at"));
            if (pos == null) { dropped.add("failures: " + one); return; }
            cellsAside.failures(pos.asLong(), one.get("n").getAsInt());
        });
        each.accept("approaches", one -> {
            BlockPos pos = at.apply(one.get("at"));
            if (pos == null) { dropped.add("approaches: " + one); return; }
            approaches.put(pos.asLong(), one.get("n").getAsInt());
        });
        each.accept("unreachable", one -> {
            BlockPos pos = at.apply(one.get("at"));
            if (pos == null) { dropped.add("unreachable: " + one); return; }
            BlockPos from = one.has("from") ? at.apply(one.get("from")) : null;
            if (one.has("from") && from == null) dropped.add("unreachable from: " + one);
            cellsAside.unreachable(pos.asLong(), tick + one.get("left").getAsLong(), from == null ? null : cell(from));
        });
        cellsOf.accept("coverHeld", pos -> coverHeld.add(pos.asLong()));
        cellsOf.accept("treesGivenUp", pos -> treesGivenUp.add(BlockPos.asLong(pos.getX() >> 2, 0, pos.getZ() >> 2)));
        cellsOf.accept("dug", pos -> digger.dug(cell(pos)));
        cellsOf.accept("tunnelled", pos -> digger.tunnelled(cell(pos)));
        cellsOf.accept("visitedCaves", pos -> visitedCaves.add(BlockPos.asLong(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2)));
        each.accept("setAside", one -> {
            var args = new LinkedHashMap<String, String>();
            for (var arg : one.getAsJsonObject("args").entrySet()) {
                if (!PLAIN_ARGS.contains(arg.getKey())) { dropped.add("setAside: " + one); return; }
                args.put(arg.getKey(), arg.getValue().getAsString());
            }
            if (one.has("at")) {
                BlockPos pos = at.apply(one.get("at"));
                if (pos == null) { dropped.add("setAside: " + one); return; }
                args.put("x", String.valueOf(pos.getX()));
                args.put("y", String.valueOf(pos.getY()));
                args.put("z", String.valueOf(pos.getZ()));
            }
            setAside.merge(new Task(one.get("skill").getAsString(), Map.copyOf(args), one.get("label").getAsString()), tick + one.get("left").getAsLong(), Math::max);
        });
        if (memory.has("known")) {
            if (world != null) knowledge.in(world);
            for (var entry : memory.getAsJsonObject("known").entrySet()) {
                WorldKnowledge.Kind kind;
                try {
                    kind = WorldKnowledge.Kind.valueOf(entry.getKey());
                } catch (IllegalArgumentException unknown) {
                    dropped.add("known: kind " + entry.getKey());
                    continue;
                }
                for (var element : entry.getValue().getAsJsonArray()) {
                    BlockPos pos = at.apply(element);
                    if (pos == null) dropped.add("known " + kind + ": " + element);
                    else knowledge.remember(kind, pos);
                }
            }
        }
        if (memory.has("leg")) stronghold.restoreMemory(memory.getAsJsonObject("leg"), origin, dropped);
        if (memory.has("portalSite")) {
            var site = memory.getAsJsonObject("portalSite");
            BlockPos first = at.apply(site.get("origin")), stand = at.apply(site.get("stand"));
            Direction along = site.has("along") ? Direction.byName(site.get("along").getAsString()) : null;
            Direction toward = site.has("toward") ? Direction.byName(site.get("toward").getAsString()) : null;
            if (first == null || stand == null || along == null || toward == null) dropped.add("portalSite: " + site);
            else {
                portalSite = new PortalSite(first, along, toward, stand);
                portalAdopted = site.has("adopted") && site.get("adopted").getAsBoolean();
            }
        }
        if (memory.has("home")) {
            BlockPos pos = at.apply(memory.get("home"));
            if (pos == null) dropped.add("home: " + memory.get("home"));
            else home = pos;
        }
        if (memory.has("strandedAt")) {
            BlockPos pos = at.apply(memory.get("strandedAt"));
            if (pos == null) dropped.add("strandedAt: " + memory.get("strandedAt"));
            else {
                strandedAt = pos;
                strandedWalks = memory.has("strandedWalks") ? memory.get("strandedWalks").getAsInt() : 0;
                strandedTick = tick - (memory.has("strandedAgo") ? memory.get("strandedAgo").getAsLong() : 0);
            }
        }
        if (memory.has("exploreHeading")) {
            Direction heading = Direction.byName(memory.get("exploreHeading").getAsString());
            if (heading == null) dropped.add("exploreHeading: " + memory.get("exploreHeading"));
            else exploreHeading = heading;
        }
        if (memory.has("exploreStalls")) exploreStalls = memory.get("exploreStalls").getAsInt();
        if (memory.has("exploreFailures")) exploreFailures = memory.get("exploreFailures").getAsInt();
        if (memory.has("stuckSpells")) stuckSpells = memory.get("stuckSpells").getAsInt();
        if (memory.has("legLatchedTicks")) legLatchedTicks = memory.get("legLatchedTicks").getAsLong();
        if (memory.has("stuckLevel")) stuckLevel = memory.get("stuckLevel").getAsInt();
        return dropped;
    }
}
