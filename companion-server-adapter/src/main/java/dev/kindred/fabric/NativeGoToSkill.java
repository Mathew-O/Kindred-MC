package dev.kindred.fabric;

import dev.kindred.core.ActionLease;
import dev.kindred.core.Checkpoint;
import dev.kindred.core.SkillBody;
import dev.kindred.core.route.LegLine;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * In plain terms: an AI player walking to a spot the way a human does, using only ordinary movement: forward,
 * turning, jumping and sprinting. It never digs or builds. It cuts straight across open ground, slows for
 * sharp turns, can keep clear of monsters it does not mean to fight, and opens and shuts doors on its way.
 *
 * Technical: Walks to a block position along a bounded A* route using only ordinary movement inputs (forward,
 * yaw, jump). It never breaks or places blocks. A route that cannot reach the goal may still be followed
 * toward the closest explored point when {@code partial} is requested, which is how exploration makes
 * headway.
 * <p>
 * It moves as a player does. Across level, clear ground it heads straight for the furthest of the next few
 * waypoints it can reach in a line, rather than zigzagging from block centre to block centre. It turns smoothly and
 * slows for sharp turns. It sprints on open runs when its food allows, sprint-jumps along a long clear stretch with
 * head room, and eases off near the goal. Tunnels, steps, water and edges are followed waypoint by waypoint, as before.
 */
final class NativeGoToSkill implements SkillBody {
    private static final int MAX_REPLANS = 4;
    private static final int STUCK_TICKS = 40;
    /**
     * Waypoints ahead checked every tick, re-plans allowed for what changed ahead, and ticks between them. A block put
     * down in the way is seen coming and the route bends round it at a run (F-10g); before, the player walked into it
     * and stood two seconds against it before re-planning.
     */
    private static final int WATCH_AHEAD = 10, MAX_REROUTES = 40, REROUTE_GAP = 3;
    /** Half the body's width (0.3) and a little room, for straight runs past corners. */
    private static final double MARGIN = 0.42;
    /** How many waypoints ahead a straight run may reach. */
    private static final int LOOK_AHEAD = 6;
    /** Straight, clear blocks ahead for a sprint-jump (one carries three to four blocks). */
    private static final double JUMP_RUN = 5;
    /** Food levels for a sprint (vanilla's own floor) and for sprint-jumping, which costs twice the hunger. */
    private static final int SPRINT_FOOD = 7, JUMP_FOOD = 10;

    private final NativePlayerBody body;
    private final Supplier<ActionLease> lease;
    private final BlockPos target;
    private final double range;
    private final boolean partial;
    private final int maxNodes;
    private final boolean sprint;
    private final int maxDrop;
    /** Arrived only near the middle of the target block, as a player lines up on a spot to build from (E-08b). */
    private boolean centre;
    /** With {@link #centre}, how near the middle it stops: {@link #CENTRE_WITHIN} unless a caller asks closer. */
    private double centreWithin = CENTRE_WITHIN;
    /** The usual arrival near a block's middle (0.4), as before. */
    static final double CENTRE_WITHIN = 0.4;
    /** Ended only on a stand with nothing that harms beside it, as on a walk someone asked for (E-49). */
    private boolean safe;
    private NativeNavigator safety;
    private List<BlockPos> path;
    private boolean pathComplete;
    private int index;
    /** A sprint-jump is in the air; it is held to its landing, as a player commits to one. */
    private boolean leapt;
    private int replans, reroutes, lastReroute = -REROUTE_GAP;
    /** Something ahead has changed and the route is to be planned again on landing. */
    private boolean rerouteDue;
    private int ticksSinceProgress;
    private double bestDistance = Double.MAX_VALUE;
    /**
     * The waypoint {@link #bestDistance} is measured to. Reaching the next waypoint is progress, and the best distance starts
     * again from the new one. Kept across waypoints, along a straight way each passed at the same distance, a body walking
     * steadily never beat its best and was counted stuck about every 41 ticks, some 12 blocks at a walk. Each count took
     * one of the walk's {@link #MAX_REPLANS}, and the fifth ended it BLOCKED about 55 blocks along an open hallway: the
     * told lava's corner walk, BLOCKED partway along its open passage (F-22c131).
     */
    private int progressIndex = -1;
    /**
     * F-22c131's marker, a diagnostic that acts on nothing: the stuck check as it was before, its best kept across waypoints,
     * shadowed beside the one in use. When the shadow would have counted the walk stuck and the real check did not, a
     * waypoint reset averted a stuck count: said once, up to {@link #AVERTED_LINES} times a walk.
     */
    private double shadowBest = Double.MAX_VALUE;
    private int shadowTicks, averted, stuckCounts;
    private static final int AVERTED_LINES = 8;
    private int ticks;
    /** Mob kinds it means to fight, when it keeps clear of the rest; null when it minds no mobs. */
    private final java.util.Set<String> engage;
    /** Where each mob it kept clear of stood when the route was planned. */
    private final java.util.Map<java.util.UUID, Vec3d> planned = new java.util.HashMap<>();
    /** How far the route looks for mobs, how often it looks again, and how far one moves before the route is redone. */
    private static final double MOB_WATCH = 40, MOB_MOVED = 3;
    private static final int MOB_CHECK = 10;

    /** With {@code sprint}, straight stretches are run at sprint speed, as a player gets away from a creeper. */
    NativeGoToSkill(NativePlayerBody body, Supplier<ActionLease> lease, BlockPos target, double range, boolean partial, int maxNodes,
                    boolean sprint, int maxDrop) {
        this(body, lease, target, range, partial, maxNodes, sprint, maxDrop, null);
    }

    /**
     * With {@code engage} not null, the route keeps out of the notice of hostile mobs about (F-10g), all but the
     * kinds named there, which the player means to fight: a wither skeleton passed at more than its sixteen blocks
     * where a way round allows, rather than walked up to. The route is planned again as they move.
     */
    NativeGoToSkill(NativePlayerBody body, Supplier<ActionLease> lease, BlockPos target, double range, boolean partial, int maxNodes,
                    boolean sprint, int maxDrop, java.util.Set<String> engage) {
        this.engage = engage == null ? null : java.util.Set.copyOf(engage);
        this.sprint = sprint;
        this.maxDrop = maxDrop;
        this.body = body;
        this.lease = lease;
        this.target = target.toImmutable();
        if (!(range >= 0 && range <= 64)) throw new IllegalArgumentException("Goto range must be 0..64 blocks");
        this.range = range;
        this.partial = partial;
        this.maxNodes = Math.clamp(maxNodes, 200, 20_000);
        var player = body.entity();
        if (player.getPos().distanceTo(Vec3d.ofBottomCenter(target)) > 160) throw new IllegalArgumentException("Goto target is too far for one route");
    }

    /** Ticks a walk to the water's surface treads there for its breath before it ends regardless (F-25c4de). */
    static final int TREAD_TICKS = 100;
    private int treading;

    /**
     * At the water's surface short of breath, the walk goes on swimming up until its air is full (F-25c4de): a walk to the
     * top water cell under open air ended on arrival there, the swimming stopped, and the body sank back a hand's breadth
     * with its eyes under. In the failure corpus 20 drowning scenes failed 6 of 6 so on 084dde5, the walk up for air
     * "completed" 10–15 times a second while the player drowned 0.8 below the surface. Only for a walk that ends in
     * water at a cell with open air straight above it; a walk under a ceiling or onto dry ground ends as before. At most
     * {@link #TREAD_TICKS}, then it ends as it would have. Returns the step to go on with, or null to end.
     */
    private Step treadForBreath(net.minecraft.server.network.ServerPlayerEntity player) {
        if (!player.isTouchingWater() || player.getAir() >= player.getMaxAir() || treading >= TREAD_TICKS) return null;
        var world = player.getServerWorld();
        if (!world.getFluidState(target).isIn(net.minecraft.registry.tag.FluidTags.WATER)) return null;
        BlockPos up = target.up();
        var overhead = world.getBlockState(up);
        if (!overhead.getFluidState().isEmpty() || !overhead.getCollisionShape(world, up).isEmpty()) return null;
        treading++;
        if (!body.move(lease.get(), 0, 0, true, false, player.getYaw())) return null;
        return Step.running(Map.of("treading", String.valueOf(treading), "air", String.valueOf(player.getAir())), true);
    }

    /** Whether a body standing there has arrived. */
    boolean goalReached(BlockPos feet) {
        if (enter && enterStands.contains(feet)) return true;
        if (Math.sqrt(feet.getSquaredDistance(target)) > range + 0.01) return false;
        if (!safe) return true;
        if (safety == null) safety = new NativeNavigator(body.entity().getServerWorld());
        return safety.safeStand(feet);
    }

    /** Ends only on a safe stand (E-49), and an unfinished route only on one too. */
    NativeGoToSkill safely() {
        safe = true;
        return this;
    }

    /**
     * As {@link #centred()}, stopping within {@code within} of the middle. "Down the scaffold" asks 0.15: a body further
     * than 0.2 off its column's middle overlaps the next cell, and a bottom slab of the roof there caught it half a block
     * down as the block underfoot gave way. It slid onto the roof, where no walk could start, and a cabin stopped (#136's
     * CI) (F-22c57). Every other caller keeps the usual 0.4.
     */
    NativeGoToSkill centredWithin(double within) {
        if (!(within > 0 && within <= CENTRE_WITHIN)) throw new IllegalArgumentException("Centred within 0..0.4");
        centreWithin = within;
        return centred();
    }

    /** Arrive only near the middle of the target block. */
    NativeGoToSkill centred() {
        centre = true;
        return this;
    }

    /** The hotbar slot held on the way, as a player walks with food out for animals to follow (M-01a); -1 for none. */
    private int hold = -1;
    /** Done after this many blocks along the route, to look back at what follows; 0 for the whole way. */
    private int leg;
    private Vec3d start;

    /** Walks with the item in the given hotbar slot in hand, as with food out for animals to follow. */
    NativeGoToSkill holding(int slot) {
        if (slot < -1 || slot > 8) throw new IllegalArgumentException("A held hotbar slot is 0..8");
        hold = slot;
        return this;
    }

    /** The atlas's night cost of a place (F-30), or none. */
    private java.util.function.ToDoubleFunction<BlockPos> shun;

    /** The walk means to enter the portal at its target (F-25c6q1); marked once a walk, at most once a second in all. */
    private boolean enter, enterSaid;
    /** The stands of the portal it means to enter, any of which ends the walk (F-25c6j7); set as it plans. */
    private java.util.Set<BlockPos> enterStands = java.util.Set.of();
    private boolean otherStandSaid;
    private static volatile long enterSaidAt;

    /** A walk off hot ground (F-25c6n15): over magma to a floor that does not burn, the body crouching as long as it is on it. */
    private boolean offHotFloor;

    NativeGoToSkill offHotFloor() {
        offHotFloor = true;
        return this;
    }

    private NativeNavigator footing(NativeNavigator navigator) { return offHotFloor ? navigator.overHotFloor() : navigator; }

    /** Why a walk into a portal that got where it was going did not go in (F-25c6k45). */
    static final String NO_PORTAL = "No portal there to walk into";

    /**
     * A walk into a portal, there, and no portal at the place or round the body (F-25c6k45): not done. Counted as done it was given again at
     * once, 36,735 times to e40c16's 202 Echo, standing where its portal had been.
     */
    private boolean noPortalThere(net.minecraft.server.network.ServerPlayerEntity player) {
        if (!enter) return false;
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target) || world.getBlockState(target).isOf(net.minecraft.block.Blocks.NETHER_PORTAL)) return false;
        if (BlockPos.stream(player.getBoundingBox()).anyMatch(cell -> world.getBlockState(cell).isOf(net.minecraft.block.Blocks.NETHER_PORTAL))) return false;
        KindredMod.LOGGER.info("F-25c6k45: {} walked in at {} and there is no portal: refused, not done", player.getName().getString(), target.toShortString());
        return true;
    }

    /** A walk out of the water that is refused where it begins if it is to air it turned back from (F-25c4eo7). */
    NativeGoToSkill shutsTheOpening() {
        shuts = true;
        return this;
    }

    private boolean shuts, begun;
    /** How long its head is out before that, in ticks. */
    private static final int HEAD_OUT = 20;

    /** The first cell of its way where its head is under; null where there is none. */
    private BlockPos goesUnderAt() {
        for (int k = index; k < path.size(); k++) if (headUnder(path.get(k))) return path.get(k);
        return null;
    }

    /** The first air on its way past {@code into}; its way's last cell where there is none, as {@link #nextAir}. */
    private BlockPos airPast(BlockPos into) {
        for (int k = path.indexOf(into); k < path.size(); k++) if (!headUnder(path.get(k))) return path.get(k);
        return path.getLast();
    }

    NativeGoToSkill entering() {
        enter = true;
        return this;
    }

    /** A route that keeps out of places dear by {@code cost}, where it was hurt or killed at night (F-30). */
    NativeGoToSkill shunning(java.util.function.ToDoubleFunction<BlockPos> cost) {
        shun = cost;
        return this;
    }

    /** The deepest drop its route may take, or -1 for the navigator's own (M-01a). */
    private int fall = -1;

    /** Takes no drop deeper than {@code blocks}: one it can step back up from (M-01a, an animal led behind it). */
    NativeGoToSkill fallingAtMost(int blocks) {
        if (blocks < 0 || blocks > NativeNavigator.MAX_SAFE_DROP) throw new IllegalArgumentException("A fall is 0.." + NativeNavigator.MAX_SAFE_DROP + " blocks");
        fall = blocks;
        return this;
    }

    /** Stops after this many blocks along the way, to look back at what follows. */
    NativeGoToSkill leg(int blocks) {
        if (blocks < 0 || blocks > 64) throw new IllegalArgumentException("A leg is 0..64 blocks");
        leg = blocks;
        return this;
    }

    boolean holds() { return hold >= 0; }

    /**
     * The cell a walk starts from: the one its feet are in, or, stood at the edge of a block with its middle over the
     * open side, the one over the block it rests on, under a corner of its body and nearest its middle. Started from the
     * open side, the search began on whatever stood beside it there, found no way back up onto the block it stood on,
     * and a build's walk to that very spot, the foot of its scaffold, was "no walkable route" eight times in a row (#82:
     * an oak cabin's scaffold and an oak keep's planks, in CI suites).
     */
    static BlockPos restingOn(net.minecraft.server.network.ServerPlayerEntity player, NativeNavigator navigator) {
        BlockPos feet = BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ());
        if (!player.isOnGround() || navigator.standable(feet) || navigator.swimmable(feet)) return feet;
        var box = player.getBoundingBox();
        BlockPos best = feet;
        double nearest = Double.MAX_VALUE;
        for (double x : new double[] {box.minX + 0.01, box.maxX - 0.01}) for (double z : new double[] {box.minZ + 0.01, box.maxZ - 0.01}) {
            BlockPos corner = BlockPos.ofFloored(x, feet.getY(), z);
            if (corner.equals(feet) || !navigator.standable(corner)) continue;
            double d = Math.hypot(corner.getX() + 0.5 - player.getX(), corner.getZ() + 0.5 - player.getZ());
            if (d < nearest) {
                nearest = d;
                best = corner;
            }
        }
        return best;
    }

    /**
     * Whether a walk into the portal at {@code portal} would find its route from where the player stands now (F-25c6j5b): the
     * search {@link #plan} makes for the leg's "Walk into the portal" ({@code PortalRunCampaign.goInto}: range 0.4, no
     * partial route, the default node limit, the safe drop, the portal's own cost waived, gaps jumped by its food), from the
     * same start ({@link #restingOn}). The climb up to a portal asked a different search (a plain navigator from the feet,
     * any cell within one of the portal) and called a portal walkable that this walk then found no route to: #733's Quarry
     * on #774, "No walkable route … [Walk into the portal]", then waiting to the end of its watch.
     */
    static boolean walkIntoPortalFinds(net.minecraft.server.network.ServerPlayerEntity player, BlockPos portal) {
        var navigator = new NativeNavigator(player.getServerWorld(), NativeNavigator.MAX_SAFE_DROP).throughDoors();
        navigator.jumpingGaps(player.getHungerManager().getFoodLevel() >= SPRINT_FOOD ? 2 : 1);
        navigator.entering(portal);
        var stands = navigator.portalStands(portal);
        java.util.function.Predicate<BlockPos> reached = cell -> stands.contains(cell) || Math.sqrt(cell.getSquaredDistance(portal)) <= 0.4 + 0.01;
        BlockPos over = BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ());
        BlockPos start = reached.test(over) ? over : restingOn(player, navigator);
        if (reached.test(start)) return true;
        var found = navigator.find(start, portal, reached, NativeNavigator.DEFAULT_MAX_NODES, 96);
        return found.complete() && found.nodes().size() >= 2;
    }

    /** A swim for air (F-25c4et): its way under water is not asked whether its breath covers it, as staying is no better. */
    private boolean forAir;

    NativeGoToSkill forAir() {
        forAir = true;
        return this;
    }

    /** Its way went under water further than its breath: the rest of this walk is planned with its head out (F-25c4eo). */
    private boolean noDive;

    private long shoreSaidAt = Long.MIN_VALUE / 2;

    /** A navigator with everything this walk asks of its way but the price of a drop's side; {@code avoided}, the mobs to keep clear of, or null. */
    private NativeNavigator planner(java.util.List<NativeNavigator.Danger> avoided) {
        var player = body.entity();
        var navigator = footing(new NativeNavigator(player.getServerWorld(), maxDrop).throughDoors());
        if (fall >= 0) navigator.fallingAtMost(fall);
        // Gaps jumped as a player jumps them (MOVEMENT): one block at a run, two only with food to sprint the run-up.
        if (hold < 0) navigator.jumpingGaps(player.getHungerManager().getFoodLevel() >= SPRINT_FOOD ? 2 : 1);
        if (!refusedJumps.isEmpty()) navigator.refusingJumps(refusedJumps);
        if (safe) navigator.endingOnly(safety::safeStand);
        if (avoided != null) navigator.avoiding(avoided);
        if (shun != null) navigator.shunning(shun);
        if (noDive) navigator.headOut(BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ()));
        if (enter) navigator.entering(target);
        return navigator;
    }

    private boolean plan() {
        var player = body.entity();
        if (safe) safety = new NativeNavigator(player.getServerWorld());
        var avoided = engage == null ? null : dangers();
        var navigator = planner(avoided);
        boolean nether = player.getServerWorld().getRegistryKey() == net.minecraft.world.World.NETHER;
        if (nether) navigator.pricingDrops(); // F-25c6n45
        if (enter) {
            enterStands = navigator.portalStands(target);
            long now = System.currentTimeMillis();
            if (!enterSaid && now - enterSaidAt >= 1000) {
                enterSaid = true;
                enterSaidAt = now;
                KindredMod.LOGGER.info("{} F-25c6q1: walk into the portal, goal free of portal cost, at {}", player.getName().getString(), target.toShortString());
            }
        }
        // Where its middle is, when that is already the goal: a block just dug out from under it, its body still on the
        // edge of the next, it is where it was asked to be (searched from the edge, the walk was "no walkable route").
        BlockPos over = BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ());
        BlockPos start = goalReached(over) ? over : restingOn(player, navigator);
        var found = navigator.find(start, target, this::goalReached, maxNodes, 96);
        long soulNow = player.getServerWorld().getTime();
        if (navigator.core().shoresRefused() > 0 && soulNow - shoreSaidAt >= 20) {
            shoreSaidAt = soulNow;
            KindredMod.LOGGER.info("{} walk toward {}: {} cells no stand, lava level with their low floor; its route {} (F-25c6n11)", player.getName().getString(),
                    target.toShortString(), navigator.core().shoresRefused(), found.complete() ? "found" : "goes part of the way");
        }
        // F-22c137's marker, a diagnostic that acts on nothing: a route searched from a bed's own cell, the one case where the
        // bed's low stand changes the search's start (across the bed to the nearest stand).
        if (player.getServerWorld().getBlockState(start).getBlock() instanceof net.minecraft.block.BedBlock) {
            KindredMod.LOGGER.info("{} walk toward {}: its route begins on a bed at {}, {} (F-22c137)", player.getName().getString(), target.toShortString(),
                    start.toShortString(), found.nodes().size() > 1 ? "found, first to " + found.nodes().get(found.nodes().size() > 1 ? 1 : 0).toShortString()
                            : "none found");
        }
        // A body over an edge searches from the block below its feet; when that is the goal, the route is the step off.
        boolean below = found.complete() && found.nodes().size() == 1 && goalReached(found.nodes().getFirst());
        if (found.nodes().size() < 2 && !goalReached(start) && !below || !found.complete() && !partial) {
            // Said at info: a build stopped by eight of these in a row says nothing more of where it stood (#82).
            // With the goal's own cell, the block under it and the cell its middle is in: a cabin's walk to the foot of its
            // scaffold, the block just taken down from under it, found none eight times in a row, and what the goal stood
            // on could not be told from this line (F-22c29's diagnostics).
            var world = player.getServerWorld();
            KindredMod.LOGGER.info("No route from {} ({}, on the ground {}) toward {} (expanded {}, standing {}; the goal standable {}, on {}, at {};"
                            + " its middle in {} at {})", start.toShortString(),
                    String.format(java.util.Locale.ROOT, "%.2f, %.2f, %.2f", player.getX(), player.getY(), player.getZ()), player.isOnGround(),
                    target.toShortString(), found.expanded(), navigator.standable(start), navigator.standable(target),
                    world.getBlockState(target.down()), world.getBlockState(target), over.toShortString(), world.getBlockState(over));
            path = null;
            return false;
        }
        if (enter && found.complete() && !found.nodes().getLast().equals(target) && enterStands.contains(found.nodes().getLast()) && !otherStandSaid) {
            otherStandSaid = true;
            KindredMod.LOGGER.info("{} F-25c6j7: walks into the portal at {} by its stand at {}", player.getName().getString(), target.toShortString(),
                    found.nodes().getLast().toShortString());
        }
        path = found.nodes();
        pathComplete = found.complete();
        if (nether && pathComplete) sayOffTheDrop(navigator, avoided, start);
        index = path.size() > 1 ? 1 : 0;
        ticksSinceProgress = 0;
        bestDistance = Double.MAX_VALUE;
        // A new route: its first waypoint is where the progress is measured to (the reset below fires only as the index
        // moves on along this route, which it only ever does forward).
        progressIndex = index;
        shadowBest = Double.MAX_VALUE;
        shadowTicks = 0;
        return true;
    }

    /** How often at most it asks what its way would have been without the price, and the positions that costs at most (F-25c6n45). */
    private static final int ASK_EVERY = 600, ASK_NODES = 1500;

    /** Its line, where the price of a drop's side changed the way (F-25c6n45): asked of a second search, once in thirty seconds for a player and only of a way with a drop by it. */
    private void sayOffTheDrop(NativeNavigator navigator, java.util.List<NativeNavigator.Danger> avoided, BlockPos start) {
        var player = body.entity();
        long now = player.getServerWorld().getTime();
        if (now - body.offDropAskedAt < ASK_EVERY && now >= body.offDropAskedAt || path.stream().noneMatch(at -> navigator.core().dropBeside(NativeNavigator.cell(at)) > 0)) return;
        body.offDropAskedAt = now;
        var plain = planner(avoided).find(start, target, this::goalReached, Math.min(maxNodes, ASK_NODES), 96);
        if (!plain.complete()) return;
        long before = plain.nodes().stream().filter(at -> navigator.core().dropBeside(NativeNavigator.cell(at)) == 1).count();
        long with = path.stream().filter(at -> navigator.core().dropBeside(NativeNavigator.cell(at)) == 1).count();
        if (with < before) KindredMod.LOGGER.info("F-25c6n45: {} walks off the drop's side toward {}: {} of {} steps within a block of it, {} of {} before", player.getName().getString(),
                target.toShortString(), with, path.size(), before, plain.nodes().size());
    }

    /** Moves the walk on by one tick. */
    @Override
    public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
        var player = body.entity();
        ticks++;
        BlockPos feet = BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ());
        if (hold >= 0 && player.getInventory().selectedSlot != hold && !body.selectHotbar(lease.get(), hold)) {
            body.stopInputs();
            return Step.blocked("Could not take hotbar slot " + hold + " in hand", true);
        }
        if (goalReached(feet) && (!centre || reached(player.getPos(), target, centreWithin) && reached(atRest(player), target, centreWithin)) && (player.isOnGround() || player.isTouchingWater())) {
            var tread = treadForBreath(player);
            if (tread != null) return tread;
            body.stopInputs();
            shutOnArrival(player);
            sayCaught();
            if (noPortalThere(player)) return Step.blocked(NO_PORTAL, true);
            return Step.completed(Map.of("arrived", feet.toShortString()));
        }
        if (start == null) start = player.getPos();
        if (leg > 0 && player.isOnGround() && Math.hypot(player.getX() - start.x, player.getZ() - start.z) >= leg) {
            body.stopInputs();
            shutOnArrival(player);
            sayCaught();
            return Step.completed(Map.of("leg", feet.toShortString()));
        }
        if (path == null || fresh) {
            if (!plan()) {
                body.stopInputs();
                return Step.blocked("No walkable route toward " + target.toShortString(), true);
            }
        }
        // To air it turned back from, its head out and its breath whole: refused where it begins, for the opening it swam out by to be shut (F-25c4eo7).
        if (shuts && !begun) {
            begun = true;
            BlockPos into = goesUnderAt();
            if (into != null && WaterOpening.beside(feet, into) && !player.isSubmergedInWater() && body.swumUnder() == 0 && body.headOutFor() >= HEAD_OUT
                    && player.getAir() >= WHOLE_BREATH && body.tooLongUnder(airPast(into))) {
                body.stopInputs();
                body.refusedInto(into);
                return Step.blocked(WaterOpening.REFUSED, true);
            }
        }
        // A way it turned back from, its air in sight after all, from this side or another: free again (F-25c4eo).
        BlockPos setAside = body.tooLongTo();
        if (setAside != null && !headUnder(setAside) && PortalRunCampaign.seenOpenFrom(player, setAside.up())) body.seesItsEnd();
        if (turnsBack(player)) {
            body.stopInputs();
            return Step.blocked("Route to " + target.toShortString() + " is under water, further than its breath", true);
        }
        Vec3d pos = player.getPos();
        // With corners rounded, the nearest of the next few waypoints on this level is where the route has got to.
        int nearest = index;
        double nearestDistance = flat(pos, path.get(index));
        // Not past a jump over a gap until it is made (F-25c4fn): the block after the landing may be nearer than the landing.
        int landing = jumpAhead(), most = landing < 0 || landed(pos, landing) ? Integer.MAX_VALUE : Math.max(index, landing - 1);
        for (int k = index + 1; k <= Math.min(path.size() - 1, index + LOOK_AHEAD); k++) {
            if (path.get(k).getY() != path.get(index).getY()) break;
            double d = flat(pos, path.get(k));
            if (d >= nearestDistance - 0.01) continue;
            if (k > most) {
                if (k > landing) sayKept(landing, "not for " + path.get(k).toShortString() + " after it, though nearer");
                break;
            }
            nearest = k;
            nearestDistance = d;
        }
        if (nearest != index && onLevel(pos, path.get(nearest))) index = nearest;
        // Advance past waypoints already reached, including when momentum carries the body beyond one.
        while (index < path.size() - 1 && (reached(pos, path.get(index)) || passed(pos, index) && !heldShort(pos, index))) index++;
        if (index < path.size() - 1 && reached(pos, path.get(index + 1))) index++;
        BlockPos next = path.get(index);
        if (index == path.size() - 1 && reached(pos, next) && (!centre || reached(pos, next, centreWithin) && reached(atRest(player), next, centreWithin))) {
            var tread = treadForBreath(player);
            if (tread != null) return tread;
            body.stopInputs();
            if (pathComplete) {
                shutOnArrival(player);
                sayCaught();
                if (noPortalThere(player)) return Step.blocked(NO_PORTAL, true);
                return Step.completed(Map.of("arrived", feet.toShortString()));
            }
            // The partial route ends here; another plan from this vantage may see farther.
            if (!replan()) {
                shutOnArrival(player);
                sayCaught();
                return Step.completed(Map.of("closest", feet.toShortString(), "partial", "true"));
            }
            next = path.get(index);
        }
        double horizontal = Math.hypot(next.getX() + 0.5 - pos.x, next.getZ() + 0.5 - pos.z);
        double distance = horizontal + Math.abs(next.getY() - pos.y);
        // Within one route the index only moves forward (the look-ahead, the waypoints reached or passed); only a new
        // route (plan) sets it back, and plan sets progressIndex with it. So the reset fires once a waypoint reached, never
        // for a body that falls back and comes again to the same one (F-22c131).
        if (index != progressIndex) {
            progressIndex = index;
            bestDistance = Double.MAX_VALUE;
        }
        if (distance < shadowBest - 0.05) {
            shadowBest = distance;
            shadowTicks = 0;
        } else {
            shadowTicks++;
        }
        if (distance < bestDistance - 0.05) {
            bestDistance = distance;
            ticksSinceProgress = 0;
            if (shadowTicks > STUCK_TICKS) {
                averted++;
                if (averted <= AVERTED_LINES) KindredMod.LOGGER.info("{} walk toward {}: a waypoint reset averted stuck count {} at {} (F-22c131)",
                        player.getName().getString(), target.toShortString(), averted, feet.toShortString());
                shadowBest = Double.MAX_VALUE;
                shadowTicks = 0;
            }
        } else if (++ticksSinceProgress > STUCK_TICKS || horizontal > 4 || pos.y < next.getY() - 2.5) {
            stuckCounts++;
            KindredMod.LOGGER.info("{} walk toward {}: stuck count {} at {} ({}) (F-22c131)", player.getName().getString(), target.toShortString(),
                    stuckCounts, feet.toShortString(), ticksSinceProgress > STUCK_TICKS ? "no progress" : horizontal > 4 ? "off its way" : "below its way");
            if (!replan()) {
                body.stopInputs();
                return Step.blocked("Route to " + target.toShortString() + " is blocked", true);
            }
            next = path.get(index);
        }
        var navigator = footing(new NativeNavigator(player.getServerWorld()).throughDoors());
        if (navigator.hazard(next) || navigator.hazard(next.up())) {
            if (!replan()) {
                body.stopInputs();
                return Step.blocked("Route crosses a new hazard", true);
            }
            next = path.get(index);
        }
        // Ahead of it, the way has changed (a block put down in it, a hole opened, lava come in), or the mobs it keeps
        // clear of have moved: a new route from here while still on the move, as a player steers round what it sees
        // coming. Mid-jump, on landing.
        if (rerouteDue || blockedAhead(navigator) || engage != null && ticks % MOB_CHECK == 0 && mobsMoved()) {
            rerouteDue = true;
            boolean footing = player.isOnGround() || player.isTouchingWater();
            if (footing && ticks - lastReroute >= REROUTE_GAP && reroutes < MAX_REROUTES) {
                reroutes++;
                lastReroute = ticks;
                rerouteDue = false;
                if (!plan() && !replan()) {
                    body.stopInputs();
                    return Step.blocked("Route to " + target.toShortString() + " is blocked ahead", true);
                }
                next = path.get(index);
            }
        }
        // Its way goes down under water further than its breath: another is looked for, its head out all the way, and none found
        // the walk ends there. It hung at the surface over the dive it would not make, asked for again and again: on world
        // 707 Sol was held about one pool so for 2,900 ticks, its portal's way on some 40 cells under water (F-25c4eo).
        // The same at the way in to a flooded low way at its own level: asked where there is air over it, never inside, where a
        // stop would be worst. Unasked, it swam fifteen blocks into a tunnel of thirty and drowned there (staged).
        boolean goesUnder = pos.y - next.getY() >= 1 && waterUnder(player)
                || lowWay(player, next) && player.getServerWorld().getFluidState(next.up()).isIn(net.minecraft.registry.tag.FluidTags.WATER) && openOver(player);
        // Its head under already, a refusal is right only where waiting is safer than going, and it is not (F-25c4fw): the air it knows is
        // asked for, once, and with none known it goes on by this way. On 505 Sol, its breath gone as it began, was refused every way out for
        // want of breath, however short, and drowned where it was.
        // Only just under, a bob from its air and its breath whole, it is as with its head out: refused as ever, that place set aside. Asked, it was
        // sent the one block back and given the same walk again, over a fall sixteen deep (the flooded cave).
        boolean dipped = body.swumUnder() <= 2 && player.getAir() >= WHOLE_BREATH;
        if (player.isSubmergedInWater() && goesUnder && body.airKept() && !body.goesOnUnder() && !dipped && !breathFor(player)) {
            if (!body.asksForAir()) {
                body.askForAir();
                KindredMod.LOGGER.info("F-25c4fw: {} at {} its head under, its breath too short for its way to {}: asks for the air it knows (next air on its way {}, {} blocks on, breath {}, tick {})",
                        player.getName().getString(), player.getBlockPos().toShortString(), target.toShortString(), nextAir().toShortString(), blocksTo(nextAir()), player.getAir(), player.getServer().getTicks());
                body.stopInputs();
                return Step.blocked(ASKS_FOR_AIR, true);
            }
            // Asked this time under already and sent on by such a way again, whoever planned it: no second refusal.
            body.noAirKnown();
        }
        // Nor on an unfinished way that ends under water, its head out: there is no air at the end of it, only the last cell the search came to. Of
        // such a way 20261030 Echo dived 299 times ten blocks down a flooded cleft, and was taken up out of it each time (F-25c4eo7).
        boolean endsUnder = goesUnder && !forAir && !player.isSubmergedInWater() && endsUnder();
        if (!noDive && endsUnder) KindredMod.LOGGER.info("F-25c4eo7: {} at {} doesn't dive on an unfinished way toward {}, it ends under water at {}", player.getName().getString(),
                feet.toShortString(), target.toShortString(), path.getLast().toShortString());
        if (!noDive && (endsUnder || player.isTouchingWater() && goesUnder && !breathFor(player))) {
            noDive = true;
            KindredMod.LOGGER.info("F-25c4eo: {} at {} no breath for its way under water toward {}; a way with its head out", player.getName().getString(),
                    feet.toShortString(), target.toShortString());
            if (!plan()) {
                body.stopInputs();
                return Step.blocked("Route to " + target.toShortString() + " is under water, further than its breath", true);
            }
            next = path.get(index);
        }
        // A closed wooden door on the way is opened as a player opens it, and shut again behind once through (M-01b).
        BlockPos door = closedDoor(next) ? next : closedDoor(next.up()) ? next.up() : null;
        if (door != null && player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(door)) <= 4.4 * 4.4) {
            body.stopInputs();
            if (!body.useDoor(lease.get(), door)) return Step.blocked("The door at " + door.toShortString() + " would not open", true);
            opened = door;
            return Step.running(Map.of("door", door.toShortString()), true);
        }
        if (opened != null && behind(player, opened)) {
            BlockPos shut = opened;
            opened = null;
            if (openDoor(shut)) body.useDoor(lease.get(), shut);
        }
        if (!steer(next, pos)) {
            body.stopInputs();
            // Said as a walk with no route is, which is what it now is: whatever asked for it sets it aside as it does those (F-25c6n9).
            if (noSafeJump) return Step.blocked("No walkable route toward " + target.toShortString(), true);
            return Step.blocked("Movement authority denied", true);
        }
        return Step.running(Map.of("remaining", String.valueOf(Math.round(Math.sqrt(feet.getSquaredDistance(target)))),
                "waypoint", String.valueOf(index)), true);
    }

    /** A door it opened on the way, to shut once through. */
    private BlockPos opened;

    /** A door it opened, shut as it arrives just past it when it is out of the doorway and in reach, not left open. */
    private void shutOnArrival(net.minecraft.server.network.ServerPlayerEntity player) {
        if (opened == null) return;
        BlockPos shut = opened;
        opened = null;
        BlockPos feet = player.getBlockPos();
        if (!feet.equals(shut) && !feet.equals(shut.down()) && !feet.equals(shut.up()) && openDoor(shut)
                && player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(shut)) <= 4.4 * 4.4) body.useDoor(lease.get(), shut);
    }

    private boolean closedDoor(BlockPos at) {
        var state = body.entity().getServerWorld().getBlockState(at);
        return state.getBlock() instanceof net.minecraft.block.DoorBlock door && door.getBlockSetType().canOpenByHand()
                && !state.get(net.minecraft.block.DoorBlock.OPEN);
    }

    private boolean openDoor(BlockPos at) {
        var state = body.entity().getServerWorld().getBlockState(at);
        return state.getBlock() instanceof net.minecraft.block.DoorBlock && state.get(net.minecraft.block.DoorBlock.OPEN);
    }

    /** Through the door and clear of it: out of its cell and more than a block and a half off, still in reach to shut it. */
    private static boolean behind(net.minecraft.server.network.ServerPlayerEntity player, BlockPos door) {
        BlockPos feet = player.getBlockPos();
        double off = Math.hypot(player.getX() - (door.getX() + 0.5), player.getZ() - (door.getZ() + 0.5));
        return !feet.equals(door) && !feet.equals(door.down()) && off > 1.6 && player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(door)) <= 4.4 * 4.4;
    }

    /**
     * The hostile mobs about that it does not mean to fight, as dangers to keep clear of: how far each notices a player,
     * from vanilla's own ranges (MobSenses), and whether it can see this one now. A piglin counts as hostile while the
     * player wears no gold.
     */
    private List<NativeNavigator.Danger> dangers() {
        var player = body.entity();
        planned.clear();
        var dangers = new java.util.ArrayList<NativeNavigator.Danger>();
        boolean gold = false;
        for (var armor : player.getArmorItems()) gold |= armor.getItem() instanceof net.minecraft.item.ArmorItem piece
                && piece.getMaterial().matchesKey(net.minecraft.item.ArmorMaterials.GOLD.getKey().orElseThrow());
        for (var mob : player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class,
                player.getBoundingBox().expand(MOB_WATCH, 16, MOB_WATCH), m -> m.isAlive() && m instanceof net.minecraft.entity.mob.Monster)) {
            String id = net.minecraft.registry.Registries.ENTITY_TYPE.getId(mob.getType()).getPath();
            if (engage.contains(id)) continue;
            var profile = dev.kindred.core.tactics.MobSenses.of(id, true);
            if (id.equals("piglin") && !gold) {
                profile = new dev.kindred.core.tactics.MobSenses.Profile(profile.range(), profile.sight(),
                        dev.kindred.core.tactics.MobSenses.Temper.HOSTILE, profile.ranged(), profile.outpaces());
            }
            if (profile.temper() != dev.kindred.core.tactics.MobSenses.Temper.HOSTILE) continue;
            dangers.add(new NativeNavigator.Danger(mob.getPos().add(0, 0.5, 0), profile, mob.canSee(player)));
            planned.put(mob.getUuid(), mob.getPos());
        }
        return dangers;
    }

    /** A mob it keeps clear of has moved a few blocks since the route was planned, or a new one has come within range. */
    private boolean mobsMoved() {
        var player = body.entity();
        var world = player.getServerWorld();
        for (var entry : planned.entrySet()) {
            var mob = world.getEntity(entry.getKey());
            if (mob == null || !mob.isAlive() || mob.getPos().squaredDistanceTo(entry.getValue()) > MOB_MOVED * MOB_MOVED) return true;
        }
        return world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, player.getBoundingBox().expand(24, 8, 24),
                m -> m.isAlive() && m instanceof net.minecraft.entity.mob.Monster && !planned.containsKey(m.getUuid())
                        && !engage.contains(net.minecraft.registry.Registries.ENTITY_TYPE.getId(m.getType()).getPath())).size() > 0;
    }

    /** One of the next few waypoints can no longer be stood on, or has turned hazardous, since the route was planned. */
    private boolean blockedAhead(NativeNavigator navigator) {
        for (int k = index; k <= Math.min(path.size() - 1, index + WATCH_AHEAD); k++) {
            BlockPos node = path.get(k);
            if (!navigator.standable(node) && !navigator.swimmable(node) || navigator.hazard(node) || navigator.hazard(node.up())) return true;
        }
        return false;
    }

    private boolean replan() {
        if (++replans > MAX_REPLANS) return false;
        return plan();
    }

    private static double flat(Vec3d pos, BlockPos node) {
        return Math.hypot(node.getX() + 0.5 - pos.x, node.getZ() + 0.5 - pos.z);
    }

    /** Standing on the waypoint's level, or above it in the air mid-jump (a jump rises about 1.25 blocks). */
    private boolean onLevel(Vec3d pos, BlockPos node) {
        var player = body.entity();
        double above = pos.y - node.getY();
        return above > -0.6 && above < (player.isOnGround() || player.isTouchingWater() ? 0.6 : 1.4);
    }

    /** The route stays on this waypoint's level for the next few, so a sprint will not overrun a step or a drop. */
    private boolean levelAhead() {
        if (index + 2 > path.size() - 1) return false;
        int y = path.get(index).getY();
        for (int k = index + 1; k <= index + 2; k++) if (path.get(k).getY() != y) return false;
        return true;
    }

    /**
     * In the air, the body is already beyond waypoint {@code k} on its way to the next, on the same level and near the
     * line between them: passed, though mid-jump above it, where {@link #reached} does not count it. Without this a waypoint flown
     * over stayed the one to make for, and the body swung back toward it in the air (F-10g's hallway, 45 degrees in a tick).
     */
    private boolean passed(Vec3d pos, int k) {
        BlockPos node = path.get(k), following = path.get(k + 1);
        if (body.entity().isOnGround() || node.getY() != following.getY() || !onLevel(pos, node)) return false;
        double ax = node.getX() + 0.5, az = node.getZ() + 0.5;
        double bx = following.getX() + 0.5 - ax, bz = following.getZ() + 0.5 - az;
        double px = pos.x - ax, pz = pos.z - az;
        double length = Math.hypot(bx, bz);
        double along = (px * bx + pz * bz) / length, across = Math.abs(px * bz - pz * bx) / length;
        return along > 0 && along < length && across < 0.8;
    }

    /**
     * Where the body comes to rest if its inputs stop now: on the ground it slides on, its speed kept by 0.546 a tick (a
     * block's slipperiness 0.6 by 0.91), some 1.2 times its speed further on. A walk to a block's middle had ended inside
     * 0.4 of it while still moving, slid out of the 0.45 a build counts as standing there, and the build sent it there
     * again: 2,783 walks to some 400 breaks in a hideout, over half its ticks, and in CI it ran out of them (F-22c7). A
     * walk to a block's middle ends with the body inside 0.4 of it both now and where it comes to rest.
     */
    private static Vec3d atRest(net.minecraft.server.network.ServerPlayerEntity player) {
        Vec3d v = player.getVelocity();
        double slide = player.isOnGround() ? 0.546 / (1 - 0.546) : 0;
        return player.getPos().add(v.x * slide, 0, v.z * slide);
    }

    private static boolean reached(Vec3d pos, BlockPos node) {
        return reached(pos, node, CENTRE_WITHIN);
    }

    private static boolean reached(Vec3d pos, BlockPos node, double within) {
        double dx = node.getX() + 0.5 - pos.x;
        double dz = node.getZ() + 0.5 - pos.z;
        return dx * dx + dz * dz < within * within && Math.abs(pos.y - node.getY()) < 0.9;
    }

    /** Water to swim down into straight under its feet, and no column of bubbles: what one of those does is not swimming. */
    private static boolean waterUnder(net.minecraft.server.network.ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        for (BlockPos cell : List.of(feet, feet.down())) {
            if (world.getBlockState(cell).isOf(net.minecraft.block.Blocks.BUBBLE_COLUMN)) return false;
        }
        return world.getFluidState(feet.down()).isIn(net.minecraft.registry.tag.FluidTags.WATER)
                && world.getBlockState(feet.down()).getCollisionShape(world, feet.down()).isEmpty();
    }

    /** How far up its breath looks for air straight over it: a pool's depth, not a shaft's. */
    private static final int OPEN_OVER = 12;

    /** Whether straight over its feet there is nothing but water, or none, and then air: no roof between it and a breath. */
    private static boolean openOver(net.minecraft.server.network.ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos at = player.getBlockPos().up();
        for (int k = 0; k < OPEN_OVER; k++, at = at.up()) {
            if (!world.getBlockState(at).getCollisionShape(world, at).isEmpty()) return false;
            if (world.getFluidState(at).isEmpty()) return true;
        }
        return false;
    }

    /**
     * A cell two high and no more, flooded or not, a solid block straight over it or, on a level slantwise step, over a corner it cuts: only a
     * body at its own level goes in. Over the corners alone, a player floated up against its own shelter's cobblestone on a pool's
     * edge and was held there for 81 minutes (e40c14's 505).
     */
    private boolean lowWay(net.minecraft.server.network.ServerPlayerEntity player, BlockPos next) {
        var world = player.getServerWorld();
        if (!world.getBlockState(next.up()).getCollisionShape(world, next.up()).isEmpty()) return false;
        BlockPos from = index > 0 ? path.get(index - 1) : player.getBlockPos();
        if (from.getY() == next.getY() && Math.abs(from.getX() - next.getX()) == 1 && Math.abs(from.getZ() - next.getZ()) == 1
                && (solid(world, new BlockPos(from.getX(), next.getY() + 2, next.getZ())) || solid(world, new BlockPos(next.getX(), next.getY() + 2, from.getZ())))) return true;
        return solid(world, next.up(2));
    }

    /** Let go of the low way to breathe at this waypoint, or found no air so there; and the tick its head was last out, or it let go. */
    private int breathesAt = -1, noAirAt = -1, lastOut;

    /**
     * Held to the low way and getting nowhere, its head under and its breath down to {@value #LOW_BREATH} ticks, with air over it in this very
     * place: it swims up for that, until its breath is back or it is a waypoint on. On 404 Kindred, pinned on a corner by the current, was held
     * down so until it drowned, room for its head over it (gate 51281569594). A swim for air is on its way to some already, and keeps to it.
     * Its head not out in {@value #OUT_BY} ticks, there was none to be had: the low way again, and not let go a second time at that waypoint.
     */
    private boolean upForBreath(net.minecraft.server.network.ServerPlayerEntity player) {
        if (breathesAt == index && player.getAir() < BREATH_BACK) {
            if (!player.isSubmergedInWater()) lastOut = ticks;
            if (ticks - lastOut < OUT_BY) return true;
            noAirAt = index;
            KindredMod.LOGGER.info("F-25c4eo: {} at {} its head not out in {} ticks: the low way again, breath {}", player.getName().getString(),
                    player.getBlockPos().toShortString(), OUT_BY, player.getAir());
        }
        breathesAt = -1;
        if (forAir || noAirAt == index || stuckCounts == 0 || !player.isSubmergedInWater() || player.getAir() > LOW_BREATH || !roomOver(player)) return false;
        breathesAt = index;
        lastOut = ticks;
        KindredMod.LOGGER.info("F-25c4eo: {} at {} gets nowhere on the low way, its breath {}: up for the air over it", player.getName().getString(),
                player.getBlockPos().toShortString(), player.getAir());
        return true;
    }
    private static final int LOW_BREATH = 200, BREATH_BACK = 280, OUT_BY = 40;

    /**
     * Whether its eyes come out of the water it is in, straight up: air over its top cell, or under a block the water standing lower than they
     * get there. The game's own test for a head under water is its eyes against the water's height. Still water, 0.89 of its cell, leaves none.
     */
    private static boolean roomOver(net.minecraft.server.network.ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos top = player.getBlockPos();
        for (int k = 0; k < OPEN_OVER && world.getFluidState(top.up()).isIn(net.minecraft.registry.tag.FluidTags.WATER); k++) top = top.up();
        if (world.getFluidState(top.up()).isIn(net.minecraft.registry.tag.FluidTags.WATER)) return false;
        double eyes = 1 - (player.getHeight() - player.getStandingEyeHeight());
        return !solid(world, top.up()) || world.getFluidState(top).getHeight(world, top) < eyes;
    }

    private static boolean solid(net.minecraft.server.world.ServerWorld world, BlockPos at) {
        return !world.getBlockState(at).getCollisionShape(world, at).isEmpty();
    }

    /** The next cell on its way where its head is out of the water, past any water before it; none, its way's last cell. */
    private BlockPos nextAir() {
        for (int k = index; k < path.size(); k++) if (!headUnder(path.get(k))) return path.get(k);
        return path.getLast();
    }

    /** Whether a body standing in {@code cell} has its head under water. */
    private boolean headUnder(BlockPos cell) {
        return body.entity().getServerWorld().getFluidState(cell.up()).isIn(net.minecraft.registry.tag.FluidTags.WATER);
    }

    /** The places its way comes up for air that it has had in sight on this walk. */
    private final java.util.Set<BlockPos> seenAir = new java.util.HashSet<>();

    /**
     * Under water, the next air on its way counts once it has had it in sight. Until then its breath must cover the way back to its last
     * air; when it is about to no longer, it turns round, and that way is too long for it until it has stood somewhere else (F-25c4eo).
     * It had gone by the world's own word that there was air: down eleven blocks to a gap it had not seen, and out under a wall.
     */
    private boolean turnsBack(net.minecraft.server.network.ServerPlayerEntity player) {
        // Its way back is known only with a goal to keep it, which also swims it back: a walk alone goes on as it did.
        if (forAir || !player.isSubmergedInWater() || body.swumUnder() == 0) return false;
        BlockPos air = nextAir();
        if (seenAir.contains(air)) return false;
        // Seen before, from somewhere else, it may be a long way round: on while its breath alone gets there from here, or while it is no farther
        // than the air behind; asked at each step (F-25c4fw). Its health is not counted: there is other air, and that costs less.
        if (!headUnder(air) && body.sawItsEnd(air) && dev.kindred.core.route.DiveBreath.on(player.getAir(), blocksTo(air), body.swumUnder())) {
            if (!rememberSaid) KindredMod.LOGGER.info("F-25c4fw: {} at {} goes on under water to {}, its air there seen as it turned back before: {} blocks on, breath {}, health {}",
                    player.getName().getString(), player.getBlockPos().toShortString(), air.toShortString(), blocksTo(air), player.getAir(),
                    String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()));
            rememberSaid = true;
            return false;
        }
        if (!headUnder(air) && PortalRunCampaign.seenOpenFrom(player, air.up())) {
            seenAir.add(air);
            return false;
        }
        if (dev.kindred.core.route.DiveBreath.back(player.getAir(), body.swumUnder() + 1)) return false;
        // It would not be alive back there: on (F-25c4fw).
        if (!dev.kindred.core.route.DiveBreath.alive(player.getAir(), player.getHealth(), body.swumUnder())) return false;
        KindredMod.LOGGER.info("F-25c4eo: {} at {} turns back, no air seen ahead on its way under water to {}: {} blocks from its last, breath {}",
                player.getName().getString(), player.getBlockPos().toShortString(), air.toShortString(), body.swumUnder(), player.getAir());
        body.turnedBack(air, player.getBlockPos());
        return true;
    }

    /**
     * Under water, the next air on its way seen, now, on this walk or as it turned back before, and within its breath alone, or no farther than its
     * last: on to that (F-25c4fw). 505 Sol, eight blocks from air it had seen, was sent back twelve to its last for want of breath to spare.
     */
    private boolean onToSeenAir(net.minecraft.server.network.ServerPlayerEntity player) {
        BlockPos air = nextAir();
        if (headUnder(air) || body.swumUnder() == 0) return false;
        return (seenAir.contains(air) || body.sawItsEnd(air) || PortalRunCampaign.seenOpenFrom(player, air.up()))
                && dev.kindred.core.route.DiveBreath.on(player.getAir(), blocksTo(air), body.swumUnder());
    }

    private boolean rememberSaid;

    /** Blocks left on its way to {@code cell}, from where it is. */
    private int blocksTo(BlockPos cell) {
        int blocks = 0;
        BlockPos from = body.entity().getBlockPos();
        for (int k = index; k < path.size(); k++) {
            blocks += from.getManhattanDistance(path.get(k));
            from = path.get(k);
            if (from.equals(cell)) break;
        }
        return blocks;
    }

    /** Why a walk stopped that its breath does not cover, its head under: not a place out of its reach (F-25c4fw). */
    private static final int WHOLE_BREATH = 280;
    static final String ASKS_FOR_AIR = "Its head under and its breath too short for the way: the air it knows first";
    private boolean goesOnSaid;

    private void sayGoesOn(net.minecraft.server.network.ServerPlayerEntity player) {
        if (goesOnSaid || body.goesOnSaid()) return;
        goesOnSaid = true;
        body.sayGoesOn();
        BlockPos air = nextAir();
        boolean seen = !headUnder(air) && (seenAir.contains(air) || PortalRunCampaign.seenOpenFrom(player, air.up()));
        KindredMod.LOGGER.info("F-25c4fw: {} at {} its head under and no air it knows: on by its way to {}, its next air {}, breath {}, health {}", player.getName().getString(),
                player.getBlockPos().toShortString(), target.toShortString(), seen ? (path.indexOf(air) - index + 1) + " blocks on" : "not known", player.getAir(),
                String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()));
    }

    /** An unfinished way with no air on it from here on: its last cell is under water (F-25c4eo7). */
    private boolean endsUnder() { return !pathComplete && headUnder(nextAir()); }

    /** Whether it has said that it dives; once a walk. */
    private boolean diveSaid;

    private void sayDive(net.minecraft.server.network.ServerPlayerEntity player) {
        if (diveSaid || forAir) return;
        // A step into water that its head stays out of, or a way a block down, is no dive.
        BlockPos air = nextAir();
        int low = player.getBlockPos().getY();
        for (int k = index; k < path.size() && headUnder(path.get(k)); k++) low = Math.min(low, path.get(k).getY());
        int down = player.getBlockPos().getY() - low;
        if (down < 2) return;
        diveSaid = true;
        KindredMod.LOGGER.info("F-25c4eo: {} at {} dives, {} blocks down on its way to its next air at {}, breath {}; its way to {} {}", player.getName().getString(),
                player.getBlockPos().toShortString(), down, air.toShortString(), player.getAir(), target.toShortString(), pathComplete ? "gets there" : "does not get there");
    }

    /** Whether the breath it has covers the way ahead to the next place its head is out of the water, with a margin. */
    private boolean breathFor(net.minecraft.server.network.ServerPlayerEntity player) {
        if (forAir) return true;
        if (body.goesOnUnder() && player.isSubmergedInWater()) {
            sayGoesOn(player);
            return true;
        }
        if (player.isSubmergedInWater() && body.airKept() && onToSeenAir(player)) return true;
        if (body.tooLongUnder(nextAir())) return false;
        var world = player.getServerWorld();
        int down = 0, falling = 0, along = 0;
        boolean out = false;
        for (int k = index; k < path.size() && !out; k++) {
            BlockPos cell = path.get(k);
            int dy = k == index ? player.getBlockPos().getY() - cell.getY() : path.get(k - 1).getY() - cell.getY();
            if (dy > 0) {
                down += dy;
                var water = world.getFluidState(cell);
                if (water.isIn(net.minecraft.registry.tag.FluidTags.WATER) && water.contains(net.minecraft.fluid.FlowableFluid.FALLING)
                        && water.get(net.minecraft.fluid.FlowableFluid.FALLING)) falling += dy;
            } else along++;
            out = !world.getFluidState(cell.up()).isIn(net.minecraft.registry.tag.FluidTags.WATER);
        }
        return dev.kindred.core.route.DiveBreath.covers(player.getAir(), down, falling, along, out, body.swumUnder());
    }

    /** Whether it has said that it keeps to a low way. */
    private boolean lowSaid;

    /** The leg on which it was caught on a corner, whether it has been on its line since, and how often it was caught there (F-25c4eo3). */
    private BlockPos caughtFrom, caughtTo;
    private boolean onLine;
    private int caught;

    /**
     * The way to face to keep to the line of a level leg one block long on which its shoulder was caught, or null where it goes on as ever
     * (F-25c4eo3). Half in the side arm of a channel, its shoulder on the corner, it walked at the middle of the next cell: what of that walk
     * went sideways was just what the current pushed back, and it stood there still. 101 Kindred stood so for 95,000 ticks. So from the first
     * touch to the leg's end it walks at the line itself, a little ahead: well off it that is nearly straight across, where the walk is the
     * stronger, and once on it as much aslant as the current asks. Let go on the line instead, it was set back on the corner a dozen times.
     */
    private Float alongLine(net.minecraft.server.network.ServerPlayerEntity player, BlockPos from, BlockPos next, Vec3d pos) {
        if (caughtTo != null && !(next.equals(caughtTo) && caughtFrom.equals(from))) sayCaught();
        if (from == null || from.getY() != next.getY() || from.getManhattanDistance(next) != 1) return null;
        double off = LegLine.off(from.getX(), from.getZ(), next.getX(), pos.x, pos.z);
        if (player.horizontalCollision && off > OFF_LINE && off < 1 && (caughtTo == null || onLine)) {
            caughtFrom = from;
            caughtTo = next;
            caught++;
            onLine = false;
        }
        if (caughtTo == null) return null;
        if (off < ON_LINE) onLine = true;
        float facing = LegLine.facing(from.getX(), from.getZ(), next.getX(), next.getZ(), pos.x, pos.z);
        return Float.isNaN(facing) ? null : facing; // Past the next cell's middle: as ever, back to it.
    }
    /** Further off than the first its body, 0.6 wide, is over the side of a way one block wide; within the second it is on the line again. */
    private static final double OFF_LINE = 0.2, ON_LINE = 0.05;

    /** Once a leg, as it leaves it or its walk ends (F-25c4eo3). */
    private void sayCaught() {
        if (caughtTo == null) return;
        KindredMod.LOGGER.info("F-25c4eo3: {} caught on a corner beside its way from {} to {}, {} time(s): on by that way's own line", body.entity().getName().getString(),
                caughtFrom.toShortString(), caughtTo.toShortString(), caught);
        caughtFrom = caughtTo = null;
        caught = 0;
        onLine = false;
    }

    /** The cell a step up out of the water begins from that it swims to the middle of, the tick it began to, and those it has had its time at (F-25c4eo11). */
    private BlockPos stepFrom;
    private int stepFromAt;
    private final java.util.Set<BlockPos> stepFromSpent = new java.util.HashSet<>();
    private boolean stepFromSaid;
    /** Held up so long first, then so long at it; and within this of the middle, a body 0.6 wide is all in its column. */
    private static final int STEP_HELD = 20, STEP_TICKS = 40;
    private static final double STEP_MIDDLE = 0.2;

    /**
     * Held up at a step up out of the water: to the middle of the cell the step begins from first, and up from there (F-25c4eo11). The way was right, one
     * north and up onto the bank, but half in the cell beside, under a roof its head was against, it made straight for the bank, and the current
     * kept it there: 505 Echo and Kindred in e40c21, 218 minutes in one cell. At once where its head is against that roof: waited for, it had slid round the
     * bank's corner and over the fall in 2 of 40 plays. Once a cell a walk, {@value #STEP_TICKS} ticks; then refused as ever.
     */
    private boolean toStepsMiddle(net.minecraft.server.network.ServerPlayerEntity player, BlockPos from, BlockPos next, Vec3d pos, boolean inWater, boolean grounded) {
        if (from == null || !inWater || grounded || next.getY() != from.getY() + 1 || Math.abs(next.getX() - from.getX()) + Math.abs(next.getZ() - from.getZ()) != 1) return false;
        double off = flat(pos, from);
        if (!from.equals(stepFrom)) {
            if (off <= STEP_MIDDLE || stepFromSpent.contains(from)) return false;
            stepRoofed = underRoofBeside(player, from, next);
            if (!stepRoofed && ticksSinceProgress < STEP_HELD) return false;
            stepFrom = from;
            stepFromAt = ticks;
            stepFromSpent.add(from);
        }
        if (ticks - stepFromAt >= STEP_TICKS || off <= STEP_MIDDLE || player.getAir() < player.getMaxAir() / 3
                || PortalRunCampaign.hostileAfterWithin(player, PortalRunCampaign.AFLOAT_FIGHT)) return false;
        if (!stepFromSaid) {
            stepFromSaid = true;
            KindredMod.LOGGER.info("F-25c4eo11: {} at {} {} {} off the middle of {}, where its step up out of the water to {} begins: there first (tick {})", player.getName().getString(),
                    String.format(java.util.Locale.ROOT, "%.2f, %.2f, %.2f", pos.x, pos.y, pos.z), stepRoofed ? "its head against a roof" : "held up", String.format(java.util.Locale.ROOT, "%.2f", off), from.toShortString(), next.toShortString(),
                    player.getServer().getTicks());
        }
        return true;
    }

    private boolean stepRoofed;
    /** Its head within this of a block is against it: afloat it bobs. */
    private static final double HEAD_BY = 0.15;

    /** Whether, lower than its step yet, its head is against a block that isn't over the cell the step begins from: there it could rise to the step's height, here it can't (F-25c4eo11). */
    private static boolean underRoofBeside(net.minecraft.server.network.ServerPlayerEntity player, BlockPos from, BlockPos next) {
        var world = player.getServerWorld();
        var body = player.getBoundingBox();
        // Risen that far, what it brushes with its head keeps it from nothing.
        if (body.minY >= next.getY() - 0.01) return false;
        if (world.isSpaceEmpty(player, new net.minecraft.util.math.Box(body.minX, body.maxY - 0.01, body.minZ, body.maxX, body.maxY + HEAD_BY, body.maxZ).contract(0.001, 0, 0.001))) return false;
        double half = player.getWidth() / 2, x = from.getX() + 0.5, z = from.getZ() + 0.5;
        return world.isSpaceEmpty(player, new net.minecraft.util.math.Box(x - half, body.minY + 0.01, z - half, x + half, next.getY() + player.getHeight(), z + half));
    }

    private boolean steer(BlockPos next, Vec3d pos) {
        var player = body.entity();
        var navigator = footing(new NativeNavigator(player.getServerWorld()));
        boolean inWater = player.isTouchingWater();
        boolean grounded = player.isOnGround();
        if (grounded || inWater) leapt = false;
        // Down from a jump by lava (F-25c6n9): its push let go until it is still, as the jump was reckoned.
        if (settling && (grounded || inWater)) {
            if (grounded && player.getVelocity().horizontalLength() > STILL) return body.walk(lease.get(), 0, 0, false, false, player.getYaw(), 10f);
            settling = false;
        }
        // A gap to jump (MOVEMENT): the next waypoint two or three blocks on from the last, at the same level, no floor
        // between. Lined up on the landing, at a run (a sprint for two), and the jump taken past the middle of the block
        // it takes off from, held to the landing.
        BlockPos from = index > 0 ? path.get(index - 1) : null;
        int span = from == null ? 0 : Math.abs(next.getX() - from.getX()) + Math.abs(next.getZ() - from.getZ());
        if (!inWater && from != null && next.getY() == from.getY() && span >= 2 && span <= 3
                && (next.getX() == from.getX() || next.getZ() == from.getZ()) && !navigator.standable(from.add(Integer.signum(next.getX() - from.getX()), 0, Integer.signum(next.getZ() - from.getZ())))) {
            if (settling || lining || harmBy(from, next, navigator)) return jumpByHarm(from, next, pos, span);
            double gx = next.getX() + 0.5 - pos.x, gz = next.getZ() + 0.5 - pos.z;
            float yaw = (float) Math.toDegrees(Math.atan2(-gx, gz));
            body.turnLeft(yaw);
            // How far past the take-off block's middle it is, along the jump.
            double sx = Integer.signum(next.getX() - from.getX()), sz = Integer.signum(next.getZ() - from.getZ());
            double past = (pos.x - (from.getX() + 0.5)) * sx + (pos.z - (from.getZ() + 0.5)) * sz;
            boolean takeOff = grounded && !leapt && past >= 0.15;
            if (takeOff) leapt = true;
            boolean run = span == 3 || player.getHungerManager().getFoodLevel() >= SPRINT_FOOD;
            return body.walk(lease.get(), 1.0f, 0, takeOff, run, yaw, 10f);
        }
        // The furthest of the next few waypoints reachable in a straight line over level, clear ground.
        BlockPos aim = next;
        boolean level = !inWater && onLevel(pos, next);
        if (level && straight(navigator, pos, next, false)) {
            for (int k = index + 1; k <= Math.min(path.size() - 1, index + LOOK_AHEAD); k++) {
                BlockPos candidate = path.get(k);
                if (candidate.getY() != next.getY() || !straight(navigator, pos, candidate, false)) break;
                aim = candidate;
            }
        }
        // With no long straight run in sight, a point a little way along the route rather than the next block's centre,
        // as a player steers along a way rather than from block to block: no sharp swing to a waypoint a lane over and
        // barely ahead (F-10g's hallway snapped 45 degrees in a tick past a block put in its way).
        Vec3d aimAt = centre(aim);
        if (level && flat(pos, aim) < PURSUIT) {
            for (double ahead : new double[] {PURSUIT, PURSUIT - 1}) {
                Vec3d carrot = alongRoute(pos, ahead);
                if (carrot != null && straight(navigator, pos, carrot, false)) {
                    aimAt = carrot;
                    break;
                }
            }
        }
        if (toStepsMiddle(player, from, next, pos, inWater, grounded)) aimAt = centre(from);
        double dx = aimAt.x - pos.x;
        double dz = aimAt.z - pos.z;
        double horizontal = Math.hypot(dx, dz);
        float yaw = horizontal < 1e-3 ? player.getYaw() : (float) Math.toDegrees(Math.atan2(-dx, dz));
        float turn = body.turnLeft(yaw);
        double toNext = flat(pos, next);
        // A step up is one it cannot walk onto. On soul sand every next cell is above the one its feet are in, and it had
        // jumped all along it (F-25c6n11).
        // Asked only on the ground: in the air, risen part of a real step, what is left of it is low, and the jump up it is as it was.
        boolean above = next.getY() > Math.floor(pos.y + 0.01) && toNext < 1.6;
        boolean stepUp = above && (inWater || !grounded || standsAt(next) - pos.y > player.getStepHeight());
        if (above && !stepUp && grounded) sayWalksOn(next);
        int food = player.getHungerManager().getFoodLevel();
        double toGoal = Math.hypot(target.getX() + 0.5 - pos.x, target.getZ() + 0.5 - pos.z);
        boolean nearGoal = toGoal < range + 2.5;
        boolean levelAhead = level && levelAhead();
        // A jump once taken is held to its landing. On the ground: slow for a sharp turn, and for the last half block
        // to a waypoint where the route changes level or ends, as a player does.
        // Rising in the water, not till it is over its middle: a shaft one block wide has room for the body only within a fifth of a block of it, and slowed
        // before that the current held it there, its head against the shaft's edge, 303 Kindred for 72 minutes (F-25c4hc).
        boolean rises = inWater && !grounded && next.getY() > Math.floor(pos.y + 0.01);
        boolean near = aim.equals(next) && toNext < 0.35 && !levelAhead;
        float forward = leapt ? 1.0f : turn > 70 ? 0.25f : turn > 40 ? 0.6f : near && !(rises && toNext >= MIDDLE) ? 0.3f : 1.0f;
        if (near && rises && forward == 1.0f && !leapt && !riseSaid) {
            riseSaid = true; // Once a walk, only where it would have slowed.
            KindredMod.LOGGER.info("F-25c4hc: {} rises in the water at {}, not slowed {} off the middle of {}", player.getName().getString(), player.getBlockPos().toShortString(),
                    String.format(java.util.Locale.ROOT, "%.2f", toNext), next.toShortString());
        }
        // A sprint along level, clear ground with food to spare, easing off near the goal unless told to run.
        boolean sprinting = leapt || forward == 1.0f && !stepUp && !inWater && turn < 30 && food >= SPRINT_FOOD
                && (sprint || levelAhead && !nearGoal && straight(navigator, pos, next, false));
        // A sprint-jump: lined up, a long clear run ahead with head room all the way, and food for its extra hunger.
        boolean sprintJump = sprinting && grounded && !leapt && turn < 12 && horizontal >= JUMP_RUN && food >= JUMP_FOOD
                && toGoal > range + JUMP_RUN && straight(navigator, pos, aim, true);
        if (sprintJump) leapt = true;
        // Touching a wall at its side is no reason to jump beside lava, on the level (F-25c6n9) or on the way down (F-25c6n11): the
        // hop took it off the edge.
        boolean flat = player.horizontalCollision && !stepUp && (above || next.getY() <= Math.floor(pos.y + 0.01)), brushes = flat && harmBy(next, next, null);
        if (brushes && grounded) sayJump("does not hop", from == null ? next : from, next, "beside a wall, its next step no higher");
        // Nor with the lava two past its next step (F-25c6n35): the look above is one block round it, and a hop carries nearly two. 202 Kindred brushed a corner on its way home, hopped, and came down in a
        // lavafall's foot in 12 of 20 plays. Held up there a while, it hops as ever.
        if (flat && !brushes && grounded && ticksSinceProgress < HELD_UP && harmBy(hopsFrom(player, from, next), next, null)) {
            brushes = true;
            sayFarHop(player, next);
        }
        // The way goes down through the water under it: down it swims, its breath enough for it (F-25c4eo). Swum up whenever
        // its head went under, a body at the top of a fall was lifted back each time it began to sink: on e40c13's 606 Sol
        // floated there for 228 minutes, sent to walk to dry ground at the fall's foot and refused 1,173 times.
        // A block or more over the waypoint, or on a leg of the way that goes down and not yet at its foot: by whole blocks
        // alone it swam up again each time it had sunk a hand's breadth into the next one.
        double over = pos.y - next.getY();
        // On a level leg under water too (F-25c4eo): dived for from a whole block over it and swum up for from a hair less, its head under, it hung
        // just that block over the way, where no waypoint counts as reached. On 505 Sol's ground it hung so for 300 ticks in one cell and drowned.
        boolean sinksTo = inWater && over > 0.3 && player.isSubmergedInWater() && headUnder(next) && breathFor(player);
        boolean goesDown = over >= 1 || sinksTo || over > 0.3 && from != null && from.getY() > next.getY();
        if (inWater && goesDown && waterUnder(player) && breathFor(player)) {
            // Standing on the edge of a block over it, it walks off first: the sneak that swims down keeps a body on its edge.
            if (grounded) return body.walk(lease.get(), 1.0f, 0, false, false, yaw, 40f);
            sayDive(player);
            return body.dive(lease.get(), toNext < 0.15 ? 0 : 1.0f, yaw, 40f);
        }
        // On by a way no higher than its body, at its own level or lower: gone through at that level. Swum up as for any other, it
        // floated against the block over the way: it drowned a block from dry ground at the foot of a fall (F-25c4eo), and under a sill
        // with its air a few blocks on (F-25c4et).
        boolean low = inWater && next.getY() <= Math.floor(pos.y) && toNext < 1.6 && lowWay(player, next) && !upForBreath(player);
        if (low && !lowSaid) {
            lowSaid = true; // Once a walk.
            KindredMod.LOGGER.info("F-25c4eo: {} at {} keeps to the low way at {}, not swum up over it", player.getName().getString(), player.getBlockPos().toShortString(),
                    next.toShortString());
        }
        // Its shoulder on a corner beside the leg: by the leg's own line (F-25c4eo3), at full strength but for the turn.
        Float line = low ? alongLine(player, from, next, pos) : null;
        if (line != null) {
            float left = body.turnLeft(line);
            float strength = left > 70 ? 0.25f : left > 40 ? 0.6f : 1.0f;
            return over > 0.1 && !grounded ? body.dive(lease.get(), strength, line, 10f) : body.walk(lease.get(), strength, 0, false, false, line, 10f);
        }
        if (low && over > 0.1 && !grounded) return body.dive(lease.get(), toNext < 0.15 ? 0 : 1.0f, yaw, 10f);
        // Nor on the level on its way to a jump over a gap: the hop took it past its take-off and down into the gap (F-25c4fn). Held up by
        // that wall a while, it hops as ever.
        boolean toJump = grounded && player.horizontalCollision && !brushes && !stepUp && !sprintJump && ticksSinceProgress < HELD_UP && levelToJump(pos);
        if (toJump) sayKept(jumpAhead(), "no hop off the wall beside it at " + player.getBlockPos().toShortString());
        boolean jump = !low && (grounded && (stepUp || player.horizontalCollision && !brushes && !toJump || sprintJump))
                || !low && !sinksTo && (inWater && (next.getY() >= Math.floor(pos.y) || player.isSubmergedInWater()));
        // Eyes a few blocks down the way, a little higher for a step up.
        float pitch = stepUp ? -5f : Math.clamp((float) Math.toDegrees(Math.atan2(player.getStandingEyeHeight() - 0.8, Math.max(2.5, Math.min(horizontal, 6)))), 0f, 25f);
        return body.walk(lease.get(), forward, 0, jump, sprinting, yaw, pitch);
    }

    /** How near a cell's middle a body rising in the water comes before it slows (F-25c4hc). */
    private static final double MIDDLE = 0.1;
    private boolean riseSaid;

    /** No nearer its waypoint for this many ticks, a walk on its way to a jump hops off the wall it touches after all (F-25c4fn). */
    private static final int HELD_UP = 20;
    /** Said once a walk (F-25c4fn). */
    private boolean keptSaid;
    private boolean shortSaid;

    /**
     * Where a hop to {@code next} would be from, for the way it carries (F-25c6n35): the cell it is in; in that waypoint's own already, the step before; with neither, back along its own motion.
     */
    private static BlockPos hopsFrom(net.minecraft.server.network.ServerPlayerEntity player, BlockPos from, BlockPos next) {
        BlockPos feet = BlockPos.ofFloored(player.getX(), next.getY(), player.getZ());
        if (feet.getX() != next.getX() || feet.getZ() != next.getZ()) return feet;
        if (from != null && (from.getX() != next.getX() || from.getZ() != next.getZ())) return from;
        var v = player.getVelocity();
        return next.add(Math.abs(v.x) < 0.02 ? 0 : v.x > 0 ? -1 : 1, 0, Math.abs(v.z) < 0.02 ? 0 : v.z > 0 ? -1 : 1);
    }

    private long farHopSaidAt = Long.MIN_VALUE / 2;

    /** Said where the longer look alone kept it from a hop, at most once a second (F-25c6n35). */
    private void sayFarHop(net.minecraft.server.network.ServerPlayerEntity player, BlockPos next) {
        long now = player.getServerWorld().getTime();
        if (now - farHopSaidAt < 20) return;
        farHopSaidAt = now;
        KindredMod.LOGGER.info("F-25c6n35: {} brushes a wall at {} on its way to {}: no hop, lava or fire within two blocks past it", player.getName().getString(), player.getBlockPos().toShortString(), next.toShortString());
    }

    /** Whether its route jumps a gap from waypoint {@code i} to the next, as {@link #steer} jumps it: on one level, straight, two or three on, no stand between. */
    private boolean jumpsFrom(int i) {
        if (i < 0 || i + 1 >= path.size()) return false;
        BlockPos from = path.get(i), to = path.get(i + 1);
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ(), span = Math.abs(dx) + Math.abs(dz);
        return from.getY() == to.getY() && span >= 2 && span <= 3 && (dx == 0 || dz == 0)
                && !new NativeNavigator(body.entity().getServerWorld()).standable(from.add(Integer.signum(dx), 0, Integer.signum(dz)));
    }

    /** The landing of the jump over a gap it is making or that comes next among the few waypoints looked ahead to; -1 with none. */
    private int jumpAhead() {
        for (int i = index - 1; i < index + LOOK_AHEAD; i++) if (jumpsFrom(i)) return i + 1;
        return -1;
    }

    /**
     * On the ground at that landing or at a waypoint past it, where a sprint may have carried it. Before its route has got to the jump, on
     * the landing's own block only: carried over the gap by a jump on the way there, it must not turn back across it.
     */
    private boolean landed(Vec3d pos, int landing) {
        if (!body.entity().isOnGround()) return false;
        if (index < landing) {
            BlockPos at = path.get(landing);
            return onLevel(pos, at) && (int) Math.floor(pos.x) == at.getX() && (int) Math.floor(pos.z) == at.getZ();
        }
        for (int k = landing; k <= Math.min(path.size() - 1, landing + LOOK_AHEAD); k++) {
            if (Math.max(Math.abs(path.get(k).getX() + 0.5 - pos.x), Math.abs(path.get(k).getZ() + 0.5 - pos.z)) < 0.8 && onLevel(pos, path.get(k))) return true;
        }
        return false;
    }

    /** In the air on its jump to waypoint {@code k}, and not yet over the middle of it: that landing is not passed (F-25c4fn). */
    private boolean shortOf(Vec3d pos, int k) {
        if (!jumpsFrom(k - 1)) return false;
        BlockPos from = path.get(k - 1), to = path.get(k);
        return (to.getX() + 0.5 - pos.x) * Integer.signum(to.getX() - from.getX()) + (to.getZ() + 0.5 - pos.z) * Integer.signum(to.getZ() - from.getZ()) > 0;
    }

    /** As {@link #shortOf}, of a waypoint it would have passed: said once a walk, apart from the other two (F-25c4fn, the lead's reading). */
    private boolean heldShort(Vec3d pos, int k) {
        if (!shortOf(pos, k)) return false;
        if (!shortSaid) {
            shortSaid = true;
            KindredMod.LOGGER.info("F-25c4fn: {} is in the air on its jump from {}, and doesn't pass its landing at {} before it is over it", body.entity().getName().getString(),
                    path.get(k - 1).toShortString(), path.get(k).toShortString());
        }
        return true;
    }

    /** Whether the way goes on at the level it stands on, or an eighth over it on soul sand, to where it takes off over a gap. */
    private boolean levelToJump(Vec3d pos) {
        if (!onLevel(pos, path.get(index))) return false;
        int level = path.get(index).getY();
        for (int i = index; i < Math.min(path.size(), index + LOOK_AHEAD) && path.get(i).getY() == level; i++) if (jumpsFrom(i)) return true;
        return false;
    }

    private void sayKept(int landing, String how) {
        if (keptSaid || landing < 1) return;
        keptSaid = true;
        KindredMod.LOGGER.info("F-25c4fn: {} keeps to its jump over the gap from {} to {}: {}", body.entity().getName().getString(),
                path.get(landing - 1).toShortString(), path.get(landing).toShortString(), how);
    }

    /** The height a body stands at in this cell: soul sand or the like under it holds it lower than the cell. */
    private double standsAt(BlockPos cell) {
        var world = body.entity().getServerWorld();
        var in = world.getBlockState(cell).getCollisionShape(world, cell);
        if (!in.isEmpty()) return cell.getY() + in.getMax(net.minecraft.util.math.Direction.Axis.Y);
        var under = world.getBlockState(cell.down()).getCollisionShape(world, cell.down());
        return under.isEmpty() ? cell.getY() : cell.getY() - 1 + under.getMax(net.minecraft.util.math.Direction.Axis.Y);
    }

    private long walksOnSaidAt = Long.MIN_VALUE / 2;

    /** Says it walks onto a low top where it had jumped, at most once a second (F-25c6n11). */
    private void sayWalksOn(BlockPos next) {
        long now = body.entity().getServerWorld().getTime();
        if (now - walksOnSaidAt < 20) return;
        walksOnSaidAt = now;
        KindredMod.LOGGER.info("{} walks onto {}, no step up: it stands {} there (F-25c6n11)", body.entity().getName().getString(), next.toShortString(),
                String.format(java.util.Locale.ROOT, "%.2f", standsAt(next)));
    }

    /** Slower than this across the ground it is still, for a jump by lava (F-25c6n9). */
    private static final double STILL = 0.04;
    /** Tries at a jump by lava, each lined up afresh, before it is set aside; and the longest lining up, in ticks. */
    private static final int JUMP_TRIES = 3, LINE_UP = 60;
    /** Jumps set aside for the rest of this walk, from and to: none that lands clear of lava was found. */
    private final java.util.Set<java.util.List<BlockPos>> refusedJumps = new java.util.HashSet<>();
    private boolean lining, settling, noSafeJump;
    private int jumpTries, lineTicks;
    private BlockPos jumpTo;
    private dev.kindred.core.route.GapJump.Jump chosen;
    private int inAir;
    private long jumpSaidAt = Long.MIN_VALUE / 2;
    /** The time spent on {@link #jumpByHarm} and {@link #harmBy}, for {@link #sayJump}. */
    private long jumpNanos, jumpLongest;
    private int jumpCalls;

    /** Whether the last harm found was a deep drop alone, for {@link #sayJump}. */
    private boolean byDrop;

    /**
     * Whether lava or fire is where a body jumping from one to the other could come: a block round, two past the landing. With {@code drops}, asked for
     * a gap's jump alone, whether a deep drop is too (F-25c6n12).
     */
    private boolean harmBy(BlockPos from, BlockPos to, NativeNavigator drops) {
        long began = System.nanoTime();
        int sx = Integer.signum(to.getX() - from.getX()), sz = Integer.signum(to.getZ() - from.getZ());
        BlockPos end = to.add(sx * 2, 0, sz * 2);
        boolean harm = byDrop = false;
        for (BlockPos cell : BlockPos.iterate(Math.min(from.getX(), end.getX()) - 1, to.getY() - 1, Math.min(from.getZ(), end.getZ()) - 1,
                Math.max(from.getX(), end.getX()) + 1, to.getY() + 2, Math.max(from.getZ(), end.getZ()) + 1)) {
            if (burns(cell)) { harm = true; byDrop = false; break; }
            if (drops != null && !harm && cell.getY() == to.getY() && deep(drops, cell)) harm = byDrop = true;
        }
        timed(began);
        return harm;
    }

    /**
     * Whether a body in this open cell would fall more than {@value #FALL_BORNE}, or into lava or fire, as far as it can see; into water it would not (F-25c6n12). Three of
     * e40c13's players missed such a jump high over the lava sea, where F-25c6n9 looked for lava only by the gap itself.
     */
    private boolean deep(NativeNavigator navigator, BlockPos cell) {
        var world = body.entity().getServerWorld();
        for (int down = 0; down <= FALL_BORNE + 1; down++) {
            BlockPos at = cell.down(down);
            if (burns(at)) return true;
            if (!world.getFluidState(at).isEmpty() || !navigator.passable(at)) return false;
        }
        return true;
    }

    /** A fall of this many blocks takes a heart's half; a longer one is a deep drop. */
    private static final int FALL_BORNE = 4;

    /** Lava or fire: what a jump here is reckoned against, and nothing else that harms. */
    private boolean burns(BlockPos cell) {
        var state = body.entity().getServerWorld().getBlockState(cell);
        return state.getBlock() instanceof net.minecraft.block.AbstractFireBlock || state.getFluidState().isIn(net.minecraft.registry.tag.FluidTags.LAVA);
    }

    /**
     * Whether its jump from this stand to that is one {@link dev.kindred.core.route.GapJump} reckons: off and onto a block with a whole top,
     * of the common slipperiness, that neither slows a body nor weakens its jump (not ice, slime, soul sand, honey), and with no
     * effect on it that changes a jump or a fall.
     */
    private boolean reckons(BlockPos from, BlockPos to) {
        var player = body.entity();
        if (player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.JUMP_BOOST) || player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOW_FALLING)) return false;
        var world = player.getServerWorld();
        for (BlockPos stand : new BlockPos[] {from.down(), to.down()}) {
            var block = world.getBlockState(stand).getBlock();
            if (block.getSlipperiness() != 0.6f || block.getVelocityMultiplier() != 1 || block.getJumpVelocityMultiplier() != 1
                    || world.getBlockState(stand).getCollisionShape(world, stand).getMax(net.minecraft.util.math.Direction.Axis.Y) != 1) return false;
        }
        return true;
    }

    private void timed(long began) {
        long took = System.nanoTime() - began;
        jumpCalls++;
        jumpNanos += took;
        jumpLongest = Math.max(jumpLongest, took);
    }

    /**
     * In plain terms: a jump over a gap beside lava or fire, taken only once it would land, and otherwise lined up for or left.
     *
     * Technical: F-25c6n9. In e40c12r four players died of this jump: off its line and still drifting from a turn, into a lavafall
     * beside it; at a sprint over a hole one long, past the block it was to land on. Here the flight is reckoned first
     * ({@link dev.kindred.core.route.GapJump}) from where the body is and its speed, a run before a sprint, its push let go in the air if
     * that is what lands it. With none it goes back to the middle of the block it is on, stills, and tries again, {@value #JUMP_TRIES}
     * times; then the jump is set aside for this walk and the route made without it. It reads only the cells its body would
     * pass or rest in. Away from lava the jump is as it was.
     */
    private boolean jumpByHarm(BlockPos from, BlockPos next, Vec3d pos, int span) {
        var player = body.entity();
        double tx = next.getX() + 0.5, tz = next.getZ() + 0.5;
        double away = Math.hypot(tx - pos.x, tz - pos.z);
        float yaw = away > dev.kindred.core.route.GapJump.KEEPS_FACING ? (float) Math.toDegrees(Math.atan2(-(tx - pos.x), tz - pos.z)) : player.getYaw();
        if (!next.equals(jumpTo)) {
            jumpTo = next;
            jumpTries = lineTicks = 0;
            lining = false;
            chosen = null;
        }
        if (!player.isOnGround()) {
            if (chosen == null) return body.walk(lease.get(), 0, 0, false, false, yaw, 10f); // Off the edge by no jump of its own.
            body.inReckonedJump();
            return body.walk(lease.get(), ++inAir < chosen.letGo() ? 1 : 0, 0, false, chosen.sprint(), yaw, 10f);
        }
        boolean jumped = chosen != null, level = Math.abs(pos.y - from.getY()) < 0.1;
        chosen = null;
        // Down on the block it came for: the rest of the way to its middle on foot. Down anywhere else but where it jumped
        // from, on top of a block beside its landing, say: the route again from there, and no jump reckoned as if on the level.
        if (level && player.getBlockPos().equals(next)) return body.walk(lease.get(), away > 0.12 ? 0.3f : 0, 0, false, false, yaw, 10f);
        if (jumped && (!level || !player.getBlockPos().equals(from))) {
            sayJump("came down elsewhere", from, next, "at " + player.getBlockPos().toShortString() + ", so its route again from there");
            jumpTo = null;
            lining = false;
            noSafeJump = !replan();
            return !noSafeJump && body.walk(lease.get(), 0, 0, false, false, player.getYaw(), 10f);
        }
        var navigator = new NativeNavigator(player.getServerWorld());
        if (!reckons(from, next)) return refuseJump(from, next, "its flight or slide there is not one it can reckon");
        long began = System.nanoTime();
        var v = player.getVelocity();
        double speed = player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED) / (player.isSprinting() ? 1.3 : 1);
        boolean mayRun = player.getHungerManager().getFoodLevel() >= SPRINT_FOOD;
        var jump = !level ? null : dev.kindred.core.route.GapJump.choose(pos.x, pos.y, pos.z, v.x, v.z, player.getYaw(), tx, tz, mayRun, speed, (x, y, z) -> burns(new BlockPos(x, y, z)),
                (x, y, z) -> !navigator.passable(new BlockPos(x, y, z)));
        timed(began);
        if (jump != null) {
            chosen = jump;
            inAir = 0;
            leapt = settling = true;
            lining = false;
            sayJump("jumps", from, next, (jump.sprint() ? "at a sprint" : "at a run") + (jump.letGo() == dev.kindred.core.route.GapJump.HELD ? "" : ", its push let go after " + jump.letGo() + " ticks")
                    + (jumpTries > 0 ? ", lined up " + jumpTries + " times" : ""));
            body.inReckonedJump();
            return body.walk(lease.get(), 1, 0, true, jump.sprint(), yaw, 10f);
        }
        // Back to the middle of the block it jumps from, and still: from there it is reckoned again.
        double lx = from.getX() + 0.5 - pos.x, lz = from.getZ() + 0.5 - pos.z, off = Math.hypot(lx, lz);
        if (!lining) {
            lining = true;
            lineTicks = 0;
            if (++jumpTries > JUMP_TRIES) return refuseJump(from, next, "none lands clear of it");
        }
        if (++lineTicks > LINE_UP) return refuseJump(from, next, "not lined up in time");
        if (off < 0.12) {
            // In the middle, still and facing it: reckoned again next tick, and if there is still no jump that try is spent.
            if (v.horizontalLength() <= STILL && body.turnLeft(yaw) < 3) lining = false;
            return body.walk(lease.get(), 0, 0, false, false, yaw, 10f);
        }
        return body.walk(lease.get(), off > 0.5 ? 0.6f : 0.3f, 0, false, false, (float) Math.toDegrees(Math.atan2(-lx, lz)), 10f);
    }

    /** That jump set aside for this walk, and its route made again without it; false when there is no other. */
    private boolean refuseJump(BlockPos from, BlockPos next, String why) {
        refusedJumps.add(java.util.List.of(from.toImmutable(), next.toImmutable()));
        lining = false;
        jumpTo = null;
        sayJump("sets aside its jump", from, next, why);
        noSafeJump = !replan();
        return !noSafeJump && body.walk(lease.get(), 0, 0, false, false, body.entity().getYaw(), 10f);
    }

    /** Says what it did at a jump by lava, at most once a second but for a jump set aside or come down elsewhere (F-25c6n9). */
    private void sayJump(String did, BlockPos from, BlockPos to, String how) {
        long now = body.entity().getServerWorld().getTime();
        if (now - jumpSaidAt < 20 && !did.startsWith("sets") && !did.startsWith("came")) return;
        jumpSaidAt = now;
        KindredMod.LOGGER.info("{} {} by {}, {} to {}: {}; {} looks so far, {} ms in all, the longest {} ({})", body.entity().getName().getString(), did, byDrop ? "a deep drop" : "lava or fire",
                from.toShortString(), to.toShortString(), how, jumpCalls, String.format(java.util.Locale.ROOT, "%.2f", jumpNanos / 1.0e6), String.format(java.util.Locale.ROOT, "%.2f", jumpLongest / 1.0e6), byDrop ? "F-25c6n12" : "F-25c6n9");
    }

    /** How far along the route the steering looks when no long straight run is in sight. */
    private static final double PURSUIT = 2.5;

    /**
     * The point {@code ahead} blocks along the route from {@code pos}, through the next waypoint and on, keeping to
     * the next waypoint's level; null when the route changes level or ends first.
     */
    private Vec3d alongRoute(Vec3d pos, double ahead) {
        int y = path.get(index).getY();
        Vec3d b = centre(path.get(index));
        // Where the body is along the route: its foot on the segment from the waypoint before to the next one.
        Vec3d a = index > 0 && path.get(index - 1).getY() == y ? centre(path.get(index - 1)) : new Vec3d(pos.x, y, pos.z);
        Vec3d ab = b.subtract(a);
        double lengthSquared = ab.x * ab.x + ab.z * ab.z;
        double t = lengthSquared < 1e-6 ? 1 : Math.clamp(((pos.x - a.x) * ab.x + (pos.z - a.z) * ab.z) / lengthSquared, 0, 1);
        Vec3d from = a.add(ab.multiply(t));
        double left = ahead;
        for (int k = index; k < path.size(); k++) {
            BlockPos node = path.get(k);
            if (node.getY() != y) return null;
            Vec3d to = centre(node);
            double length = Math.hypot(to.x - from.x, to.z - from.z);
            if (length >= left) return from.add(to.subtract(from).multiply(left / length));
            left -= length;
            from = to;
        }
        return null;
    }

    private static Vec3d centre(BlockPos node) {
        return new Vec3d(node.getX() + 0.5, node.getY(), node.getZ() + 0.5);
    }

    private static boolean straight(NativeNavigator navigator, Vec3d pos, Vec3d to, boolean headRoom) {
        return straight(navigator, pos, to.x, to.z, (int) Math.floor(to.y + 0.01), headRoom);
    }

    /**
     * The body can go straight from {@code pos} to the centre of {@code to} on the same level: standable ground with
     * nothing in the way all along the line, for the body's whole width, and with {@code headRoom} a third block free
     * overhead for a jump.
     */
    private static boolean straight(NativeNavigator navigator, Vec3d pos, BlockPos to, boolean headRoom) {
        return straight(navigator, pos, to.getX() + 0.5, to.getZ() + 0.5, to.getY(), headRoom);
    }

    private static boolean straight(NativeNavigator navigator, Vec3d pos, double tx, double tz, int y, boolean headRoom) {
        double length = Math.hypot(tx - pos.x, tz - pos.z);
        int steps = Math.max(1, (int) Math.ceil(length / 0.25));
        for (int i = 0; i <= steps; i++) {
            double x = pos.x + (tx - pos.x) * i / steps, z = pos.z + (tz - pos.z) * i / steps;
            // Half the body's width and a margin: an eased turn lags its aim, so a line that only just clears a corner
            // leaves the body clipping it (F-10g's hallway: one block put down, the body caught on its corner).
            for (double ox = -MARGIN; ox <= MARGIN + 0.01; ox += 2 * MARGIN) for (double oz = -MARGIN; oz <= MARGIN + 0.01; oz += 2 * MARGIN) {
                BlockPos cell = BlockPos.ofFloored(x + ox, y, z + oz);
                if (!navigator.standable(cell) || navigator.hazard(cell) || navigator.portal(cell)) return false;
                if (headRoom && !navigator.passable(cell.up(2))) return false;
            }
        }
        return true;
    }

    @Override public void halt() {
        body.stopInputs();
        if (body.entity() != null) sayCaught();
    }
    @Override public boolean settled() { return true; }
}
