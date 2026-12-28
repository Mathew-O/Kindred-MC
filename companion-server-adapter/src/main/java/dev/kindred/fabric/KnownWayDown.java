package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.KnownWayWalk;
import dev.kindred.core.route.KnownWays;
import dev.kindred.core.route.WayBack;
import dev.kindred.core.route.WayOut;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * In plain terms: a player goes back down to its own portal by the way it once came by, or left by, where it would dig a new one.
 *
 * Technical: F-25c6k50. The ways are cut out of the way in its campaign keeps since daylight (F-25c6k16): the one it came by as it stands by its lit portal and could step in from there with
 * nothing dug, the one it left by as it is out under the sky again, or as it is asked for on the way. Offered by {@link StrongholdLeg} only where a dig down would begin, or would but for want of a
 * start or a pickaxe. Only cells it stood in; the ground looked at is no further ahead than its next leg. In the Overworld only.
 */
final class KnownWayDown {
    static final String STEP = "Down its own way to the portal";
    /** As near its portal as this it is by it, and so far off its stay there is over. */
    private static final int BY = 6, GONE = 16;
    /** Nothing is opened as near its portal as this: its frame stands there. */
    private static final int FRAME = 3;
    /** How far it looks for lava on the way; cells opened with no gain, walks to a way's first cell with no gain, and for how long a way is left for a danger on it. */
    private static final int SIGHT = 32, CLEARS = 8, WALKS = 2, FOR_DANGER = 1_200;
    /** Nearer its first cell than this is a gain. */
    private static final int GAIN = 2;

    private final PortalRunCampaign campaign;
    private final KnownWays ways = new KnownWays();
    private final KnownWayWalk walk = new KnownWayWalk();
    /** The portal it is or was last by, and where it last looked from. */
    private Cell by, looked;
    private boolean here;
    /** The way it goes, the cell of it it makes for first or -1 once on it, whether the other one has been tried, and its walks there with no gain. */
    private KnownWays.Way on;
    private int entry = -1, walks, clears;
    private boolean otherEntry;
    private double nearest;
    /** Ways left alone, and until when: past the end of time until it has been through. */
    private final Map<KnownWays.Way, Long> aside = new HashMap<>();
    private final WayOut out = new WayOut();
    private int taken, dropped;
    private String who = "";

    KnownWayDown(PortalRunCampaign campaign) { this.campaign = campaign; }

    int taken() { return taken; }
    int dropped() { return dropped; }
    /** It has been by its portal and not under the sky since. */
    boolean leaving() { return out.on(); }

    /** Each pass of its plan in the Overworld: {@code portal} is its portal there, or null. */
    void note(ServerPlayerEntity player, BlockPos portal, List<Cell> wayIn, Map<Cell, WayBack.Footing> footing) {
        BlockPos feet = player.getBlockPos();
        if (here && by != null && Math.sqrt(by.squaredDistance(NativeNavigator.cell(feet))) > GONE) here = false;
        if (portal == null || feet.getSquaredDistance(portal) > BY * BY || !player.isOnGround()) return;
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(portal) || !world.getBlockState(portal).isOf(Blocks.NETHER_PORTAL)) return;
        Cell at = NativeNavigator.cell(feet), to = NativeNavigator.cell(lowest(world, portal));
        if (here && to.equals(by) || at.equals(looked)) return;
        looked = at;
        // Not to be stepped into from here with nothing dug: no way of its own ends here (the lead's fifth change).
        if (!NativeGoToSkill.walkIntoPortalFinds(player, NativeNavigator.pos(to))) return;
        here = true;
        by = to;
        out.begins(at);
        aside.clear(); // There again: what was left alone may be tried again.
        if (wayIn == null || wayIn.size() < 2 || !wayIn.getLast().equals(at)) return;
        keep(player, KnownWays.End.CAME, wayIn.reversed(), footing);
    }

    /** Out under the sky again, {@code wayIn} not yet forgotten: the way it left its portal by. */
    void daylight(ServerPlayerEntity player, List<Cell> wayIn, Map<Cell, WayBack.Footing> footing) {
        var walked = out.walked(wayIn);
        if (!walked.isEmpty()) keep(player, KnownWays.End.LEFT, walked, footing);
        out.ends();
    }

    private void keep(ServerPlayerEntity player, KnownWays.End end, List<Cell> walked, Map<Cell, WayBack.Footing> footing) {
        // From close by its portal and back is no way to it: kept, it would take the place of one.
        if (walked.getLast().squaredDistance(by) <= GONE * GONE) return;
        long began = System.nanoTime();
        List<Cell> down = KnownWays.down(walked, footing);
        long worked = (System.nanoTime() - began) / 1000;
        if (down.isEmpty()) {
            KindredMod.LOGGER.info("F-25c6k50: {} keeps no way it {} to its portal at {}: {} cells walked, none down them or too long ({} us)", player.getName().getString(),
                    end == KnownWays.End.CAME ? "came" : "left", at(by), walked.size(), worked);
            return;
        }
        ways.keep(by, end, down);
        KindredMod.LOGGER.info("F-25c6k50: {} keeps the way it {} to its portal at {}: {} steps of the {} it took, from {} ({} us)", player.getName().getString(),
                end == KnownWays.End.CAME ? "came by" : "left by", at(by), down.size(), walked.size(), at(down.getFirst()), worked);
    }

    /** Where a dig down to {@code portal} would begin: its first step on a way it knows, or empty. */
    Optional<PortalRunCampaign.Task> offered(NativePlayerBody body, BlockPos portal, List<Cell> wayIn, Map<Cell, WayBack.Footing> footing) {
        var player = body.entity();
        if (on != null) return Optional.empty();
        Cell to = NativeNavigator.cell(portal), feet = NativeNavigator.cell(player.getBlockPos());
        // Still under ground on its way out: the way it left by as far as it has come.
        if (out.on() && by != null && by.squaredDistance(to) <= 9 && ways.nearest(to, feet, way -> way.end() == KnownWays.End.LEFT && free(way)).isEmpty()) {
            var walked = out.soFar(wayIn, feet, campaign.lastTick());
            if (!walked.isEmpty()) keep(player, KnownWays.End.LEFT, walked, footing);
        }
        var way = ways.nearest(to, feet, w -> free(w) && !barred(player, w, KnownWays.nearestCell(w.cells(), feet)));
        if (way.isEmpty()) return Optional.empty();
        on = way.get();
        who = player.getName().getString();
        walk.reset();
        walks = clears = 0;
        nearest = Double.MAX_VALUE;
        otherEntry = false;
        int close = KnownWays.nearestCell(on.cells(), feet);
        double off = Math.sqrt(on.cells().get(close).squaredDistance(feet));
        // Out in the open its far end, under the sky as a rule, is walked to more often than a cell under the ground.
        entry = off <= 1.5 ? -1 : PortalRunCampaign.outInTheOpen(player) && Math.sqrt(on.cells().getFirst().squaredDistance(feet)) <= KnownWays.WITHIN ? 0 : close;
        taken++;
        KindredMod.LOGGER.info("F-25c6k50: {} at {} takes the way it {} to its portal at {}: {} off at {}, {} steps from there, no dig (tick {})", player.getName().getString(),
                player.getBlockPos().toShortString(), on.end() == KnownWays.End.CAME ? "came by" : "left by", portal.toShortString(), Math.round(off),
                at(on.cells().get(Math.max(entry, entry < 0 ? close : 0))), on.cells().size() - 1 - (entry < 0 ? close : entry), campaign.lastTick());
        return next(body, portal);
    }

    private boolean free(KnownWays.Way way) { return campaign.lastTick() >= aside.getOrDefault(way, Long.MIN_VALUE); }

    /** The next step of the way it is on, or empty once it is over or none is due now. */
    Optional<PortalRunCampaign.Task> next(NativePlayerBody body, BlockPos portal) {
        if (on == null) return Optional.empty();
        var player = body.entity();
        var world = player.getServerWorld();
        Cell feet = NativeNavigator.cell(player.getBlockPos());
        if (on.portal().squaredDistance(NativeNavigator.cell(portal)) > 9) return ends(player, "its portal is now " + portal.toShortString(), 0);
        if (campaign.dugInForTheNight(player)) return Optional.empty();
        List<Cell> cells = on.cells();
        int last = cells.size() - 1, along = WayBack.along(cells, feet, 0.5);
        if (along < 0) along = WayBack.along(cells, feet, 1.5);
        if (feet.squaredDistance(on.portal()) <= BY * BY && (along == last || NativeGoToSkill.walkIntoPortalFinds(player, portal))) return ends(player, "by its portal", 0);
        if (along < 0) {
            if (!player.isOnGround() && !player.isTouchingWater()) return Optional.empty(); // On a step of it, in the air.
            if (entry < 0) { // Off it, by a fight say: back to the nearest of it.
                entry = KnownWays.nearestCell(cells, feet);
                walks = 0;
                nearest = Double.MAX_VALUE;
            }
            Cell first = cells.get(entry);
            double off = Math.sqrt(first.squaredDistance(feet));
            if (!walk.goesOn(cells.size() + (int) off, campaign.lastTick())) return ends(player, "no nearer its first cell for " + KnownWayWalk.STALL + " ticks", WayOut.FOR_GOOD);
            if (walks >= WALKS) {
                int other = entry == 0 ? KnownWays.nearestCell(cells, feet) : 0;
                if (otherEntry || other == entry || Math.sqrt(cells.get(other).squaredDistance(feet)) > KnownWays.WITHIN) return ends(player, "no walk to it at " + at(first), WayOut.FOR_GOOD);
                otherEntry = true;
                entry = other;
                walks = 0;
                nearest = Double.MAX_VALUE;
            }
            return Optional.of(PortalRunCampaign.go(NativeNavigator.pos(cells.get(entry)), 1, true, STEP + ": to where it begins"));
        }
        entry = -1;
        if (!walk.goesOn(last - along, campaign.lastTick())) return ends(player, "no step nearer for " + KnownWayWalk.STALL + " ticks", WayOut.FOR_GOOD);
        if (barred(player, on, along)) return ends(player, "a danger or lava on it", campaign.lastTick() + FOR_DANGER);
        for (int i = along; i <= Math.min(along + 2, last); i++) {
            BlockPos cell = NativeNavigator.pos(cells.get(i));
            boolean from = i > along && cells.get(i - 1).y() > cells.get(i).y(), up = i < last && cells.get(i + 1).y() > cells.get(i).y();
            for (BlockPos open : from || up ? new BlockPos[] {cell.up(2), cell.up(), cell} : new BlockPos[] {cell.up(), cell}) {
                if (PortalRunCampaign.passable(world, open) || clears >= CLEARS || byFrame(world, open, portal)) continue;
                if (campaign.breakableNow(body, open)) return Optional.of(PortalRunCampaign.clearAt(open, STEP + ": open it at " + open.toShortString()));
                if (campaign.handClearable(body, open)) return Optional.of(PortalRunCampaign.clearAt(open, STEP + ": open it at " + open.toShortString() + " by hand"));
            }
        }
        int to = Math.min(along + walk.leg(), last);
        while (to > along + 1 && cells.get(to).squaredDistance(feet) > 20 * 20) to--;
        return Optional.of(PortalRunCampaign.go(NativeNavigator.pos(cells.get(to)), 0.8, false, STEP));
    }

    /** A step of it ended: {@code why} it was refused, or empty. */
    void ended(PortalRunCampaign.Task task, boolean completed, String why, BlockPos at) {
        if (on == null || at == null || !task.label().startsWith(STEP)) return;
        if ("native_break".equals(task.skill())) {
            clears++;
            return;
        }
        Cell feet = NativeNavigator.cell(at);
        if (entry >= 0) {
            double off = Math.sqrt(on.cells().get(entry).squaredDistance(feet));
            if (off <= nearest - GAIN) {
                nearest = off;
                walks = 0;
            } else if (completed || noWay(why)) walks++;
            return;
        }
        if (completed) {
            clears = 0;
            return;
        }
        // Cut short by a mob, a fall or the night says nothing of the way.
        if (!noWay(why) || !walk.cut()) return;
        if (feet.squaredDistance(on.portal()) <= BY * BY) { // Down there already: the last blocks are the leg's own, a way made into its portal.
            ends(who, at, "by its portal, its last steps shut", 0);
            return;
        }
        var cut = on;
        int along = WayBack.along(cut.cells(), feet, 1.5);
        ways.drop(cut);
        dropped++;
        if (cut.end() == KnownWays.End.LEFT) out.letGo(WayOut.FOR_GOOD);
        ends(who, at, "cut at " + (along < 0 ? at.toShortString() : at(cut.cells().get(along))) + ", dropped for good", 0);
    }

    private static boolean noWay(String why) {
        return why != null && (why.startsWith("No walkable route") || why.startsWith("Route to ") && why.contains(" is blocked"));
    }

    /** Dead or in another world: the way it was on is over; what it knows stays. */
    void leaves() {
        on = null;
        out.ends();
        here = false;
        looked = null;
    }

    private Optional<PortalRunCampaign.Task> ends(ServerPlayerEntity player, String why, long until) {
        return ends(player.getName().getString(), player.getBlockPos(), why, until);
    }

    private Optional<PortalRunCampaign.Task> ends(String who, BlockPos at, String why, long until) {
        KindredMod.LOGGER.info("F-25c6k50: {} at {}: its own way to its portal ends, {} (tick {})", who, at.toShortString(), why, campaign.lastTick());
        if (until != 0) {
            aside.put(on, until);
            if (on.end() == KnownWays.End.LEFT) out.letGo(until);
        }
        on = null;
        return Optional.empty();
    }

    /** Within its next leg from {@code along}: a place where mobs beat it, or lava it knows of, or sees from where it stands, in or beside a cell of it. */
    private boolean barred(ServerPlayerEntity player, KnownWays.Way way, int along) {
        var world = player.getServerWorld();
        for (int i = along; i <= Math.min(along + KnownWayWalk.LEG, way.cells().size() - 1); i++) {
            BlockPos cell = NativeNavigator.pos(way.cells().get(i));
            if (campaign.dangerBy(cell)) return true;
            if (campaign.knowledge().nearest(world, WorldKnowledge.Kind.LAVA, cell, at -> at.getManhattanDistance(cell) <= 1).isPresent()) return true;
            if (seenLava(player, world, cell)) return true;
            for (Direction side : Direction.values()) if (seenLava(player, world, cell.offset(side))) return true;
        }
        return false;
    }

    private static boolean seenLava(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        return player.getBlockPos().getSquaredDistance(pos) <= SIGHT * SIGHT && world.isChunkLoaded(pos) && world.getFluidState(pos).isIn(FluidTags.LAVA) && PortalRunCampaign.seesLavaTop(world, player, player.getEyePos(), pos);
    }

    /** A block of its portal or its frame, or so near it that it might be one. */
    private static boolean byFrame(ServerWorld world, BlockPos open, BlockPos portal) {
        return world.getBlockState(open).isOf(Blocks.OBSIDIAN) || world.getBlockState(open).isOf(Blocks.NETHER_PORTAL) || open.getSquaredDistance(portal) <= FRAME * FRAME;
    }

    private static BlockPos lowest(ServerWorld world, BlockPos portal) {
        while (world.getBlockState(portal.down()).isOf(Blocks.NETHER_PORTAL)) portal = portal.down();
        return portal;
    }

    private static String at(Cell cell) { return NativeNavigator.pos(cell).toShortString(); }
}
