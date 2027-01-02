package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.KnownWayWalk;
import dev.kindred.core.route.KnownWays;
import dev.kindred.core.route.WayBack;
import dev.kindred.core.route.WayOut;
import dev.kindred.core.route.WayRest;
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
 * start or a pickaxe. Got onto by a whole walk alone (F-25c6k53): to whichever cell of a way that walk comes to first, looked for once an
 * offer, by the search and within the bounds of any walk. Only cells it stood in; the ground looked at is no further ahead than its next leg. In the Overworld only.
 */
final class KnownWayDown {
    static final String STEP = "Down its own way to the portal";
    /** As near its portal as this it is by it, and so far off its stay there is over. */
    private static final int BY = 6, GONE = 16;
    /** Nothing is opened as near its portal as this: its frame stands there. */
    private static final int FRAME = 3;
    /** How far it looks for lava on the way; cells opened with no gain, walks to a way refused before its walk there is looked for anew, how often that is, and for how long a way is left for a danger on it. */
    private static final int SIGHT = 32, CLEARS = 8, WALKS = 2, LOOKS = 3, FOR_DANGER = 1_200;
    /** Cells on, at most, that a leg of its walk to a way ends. */
    private static final int APPROACH = 20;

    private final PortalRunCampaign campaign;
    private final KnownWays ways = new KnownWays();
    private final KnownWayWalk walk = new KnownWayWalk();
    /** The portal it is or was last by, and where it last looked from. */
    private Cell by, looked;
    private boolean here;
    /** The way it goes, the cell of it its walk leads to or -1 once on it, that walk and how far along it it has come, how often it was looked for, and its legs refused. */
    private KnownWays.Way on;
    private int entry = -1, come, looks, walks, clears;
    private List<Cell> approach = List.of();
    private PortalRunCampaign.Task leg;
    private final WayRest rest = new WayRest();
    /** The longest a look for a walk took, in microseconds. */
    private long longest;
    /** Ways left alone, and until when: past the end of time until it has been through. */
    private final Map<KnownWays.Way, Long> aside = new HashMap<>();
    private final WayOut out = new WayOut();
    private int taken, dropped;
    private String who = "";

    KnownWayDown(PortalRunCampaign campaign) { this.campaign = campaign; }

    int taken() { return taken; }
    int dropped() { return dropped; }
    /** On a way it knows, or on its walk to one, and asked for its next step there just now: with another errand or the night in its place its clock does not run, and this one is to. */
    boolean going() { return on != null && walk.asked(campaign.lastTick()); }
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
        rest.over();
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
        var way = ways.nearest(to, feet, w -> free(w) && Math.sqrt(w.cells().get(KnownWays.nearestCell(w.cells(), feet)).squaredDistance(feet)) <= 1.5
                && !barred(player, w, KnownWays.nearestCell(w.cells(), feet)));
        var walked = way.isPresent() || !rest.mayAsk(feet, campaign.lastTick()) ? null : lookedFor(player, portal, ways.around(to, feet, this::free));
        if (way.isEmpty() && walked == null) return Optional.empty();
        if (walked != null && barred(player, walked.way(), walked.entry())) {
            aside.put(walked.way(), campaign.lastTick() + FOR_DANGER); // Not looked for again at each pass; the other way is, at the next.
            return Optional.empty();
        }
        on = way.orElseGet(() -> walked.way());
        who = player.getName().getString();
        walk.reset();
        walks = clears = come = 0;
        looks = 1;
        leg = null;
        int close = KnownWays.nearestCell(on.cells(), feet);
        entry = walked == null ? -1 : walked.entry();
        approach = walked == null ? List.of() : walked.cells();
        int first = entry < 0 ? close : entry;
        taken++;
        KindredMod.LOGGER.info("F-25c6k50: {} at {} takes the way it {} to its portal at {}: {} off at {}, {} steps from there, no dig (tick {})", player.getName().getString(),
                player.getBlockPos().toShortString(), on.end() == KnownWays.End.CAME ? "came by" : "left by", portal.toShortString(), Math.round(Math.sqrt(on.cells().get(first).squaredDistance(feet))),
                at(on.cells().get(first)), on.cells().size() - 1 - first, campaign.lastTick());
        if (entry >= 0 && entry != close) KindredMod.LOGGER.info("F-25c6k53: {} goes round to it by a whole walk of {} steps, and not toward its nearest cell at {}, {} under it (tick {}; the longest look {} us)",
                who, approach.size() - 1, at(on.cells().get(close)), feet.y() - on.cells().get(close).y(), campaign.lastTick(), longest);
        return next(body, portal);
    }

    /** A whole walk to a way: the way, the cell of it the walk ends in, and the walk. */
    private record Walked(KnownWays.Way way, int entry, List<Cell> cells) { }

    /** The whole walk to the first cell of {@code to} it comes to, or null for none. Two looks at most. */
    private Walked lookedFor(ServerPlayerEntity player, BlockPos portal, List<KnownWays.Way> to) {
        Cell feet = NativeNavigator.cell(player.getBlockPos());
        if (to.isEmpty() || !player.isOnGround() && !player.isTouchingWater()) return null;
        var cells = new HashMap<Cell, Walked>();
        Cell far = null, close = null;
        for (var way : to) {
            for (int i = 0; i < way.cells().size(); i++) cells.put(way.cells().get(i), new Walked(way, i, List.of()));
            if (KnownWays.farEndWithin(way, feet)) far = nearer(feet, far, way.cells().getFirst(), KnownWays.FAR_END);
            close = nearer(feet, close, way.cells().get(KnownWays.nearestCell(way.cells(), feet)), KnownWays.WITHIN);
        }
        if (far == null && close == null) return null; // Carried off too far from the way it was on: nothing looked for.
        // Out in the open a way's far end, under the sky as a rule, is walked to more often than a cell under the ground.
        boolean open = PortalRunCampaign.outInTheOpen(player);
        int seen = 0;
        for (Cell target : new Cell[] {open ? far : close, open ? close : far}) {
            if (target == null) continue;
            long began = System.nanoTime();
            var found = NativeGoToSkill.wholeWalk(player, NativeNavigator.pos(target), at -> cells.containsKey(NativeNavigator.cell(at)));
            longest = Math.max(longest, (System.nanoTime() - began) / 1000);
            if (found.complete()) {
                var end = cells.get(NativeNavigator.cell(found.end()));
                return new Walked(end.way(), end.entry(), found.nodes().stream().map(NativeNavigator::cell).toList());
            }
            seen = Math.max(seen, found.expanded());
            if (seen <= WayRest.SMALL) break; // All the ground there is: another end of it is no nearer.
        }
        boolean small = rest.refused(feet, seen, far != null, campaign.lastTick());
        KindredMod.LOGGER.info("F-25c6k53: {} at {}: no whole walk to a way it knows to its portal at {}, {} cells of ground looked at: {} (tick {}; the longest look {} us)", player.getName().getString(),
                player.getBlockPos().toShortString(), portal.toShortString(), seen, small ? "shut in, asked again " + WayRest.AWAY + " blocks from here and " + WayRest.SOON + " ticks on"
                        : "asked again " + (far != null ? WayRest.LATER + " ticks on" : WayRest.SOON + " ticks on, its far end too far off to be looked for"), campaign.lastTick(), longest);
        return null;
    }

    private static Cell nearer(Cell feet, Cell one, Cell other, int within) {
        return other.squaredDistance(feet) > (long) within * within || one != null && one.squaredDistance(feet) <= other.squaredDistance(feet) ? one : other;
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
        int last = cells.size() - 1, along = WayBack.along(cells, feet, 0.5), walked = entry < 0 ? -1 : WayBack.along(approach, feet, 1.5);
        // Still on its walk there, a cell of the way beside it may lie the other side of rock.
        if (along < 0 && (entry < 0 || walked == approach.size() - 1)) along = WayBack.along(cells, feet, 1.5);
        if (feet.squaredDistance(on.portal()) <= BY * BY && (along == last || NativeGoToSkill.walkIntoPortalFinds(player, portal))) return ends(player, "by its portal", 0);
        if (along < 0) {
            if (!player.isOnGround() && !player.isTouchingWater()) return Optional.ofNullable(leg); // On a step of it, in the air: on with the leg it is on, or another errand has it for that pass.
            if (walked >= 0) come = walked; // Else off its walk, by a fight or the walk it was on before: back to it, each leg a whole walk or none.
            if (entry < 0 || walks >= WALKS) { // Off the way itself, or refused on its walk there: a whole walk to it from here.
                var anew = looks++ < LOOKS ? lookedFor(player, portal, List.of(on)) : null;
                if (anew == null) return ends(player, "no walk to it", looks > LOOKS ? campaign.lastTick() + WayRest.LATER : 0);
                entry = anew.entry();
                approach = anew.cells();
                come = walks = 0;
            }
            int left = approach.size() - 1 - come;
            if (!walk.goesOn(cells.size() + left, campaign.lastTick())) return ends(player, "no nearer its first cell for " + KnownWayWalk.STALL + " ticks", campaign.lastTick() + WayRest.LATER);
            leg = PortalRunCampaign.go(NativeNavigator.pos(approach.get(come + Math.min(APPROACH, left))), 0.8, false, STEP + ": to where it begins");
            return Optional.of(leg);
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
        leg = PortalRunCampaign.go(NativeNavigator.pos(cells.get(to)), 0.8, false, STEP);
        return Optional.of(leg);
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
            if (completed) walks = 0;
            else if (noWay(why)) walks++;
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
        rest.over(); // It stands elsewhere: what it found from there says nothing here.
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
