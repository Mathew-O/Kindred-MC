package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.survival.SeaTry;
import dev.kindred.fabric.PortalRunCampaign.Task;
import net.minecraft.block.FallingBlock;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * In plain terms: shut in below the sea, hurt, with nothing to eat and no pickaxe, a player opens a block over it or beside it to see
 * what is there. Water: it swims up and stays up. Anything else, or a mob: it closes the block again.
 *
 * Technical: F-25c4eo6. What lies behind a block is never asked before the block is open: which one is chosen goes by its own height, the
 * sea's level and what it sees of the wall (sand or gravel in it first, then the quickest by hand), and what follows by a line from its eyes
 * into the opening. From the first dig to the air it is one spell: no other step of the plan has a turn in it ({@link #step}). A side is two
 * blocks, its feet's opened first: the water comes in low, and its head's is dug with its eyes out of it. Hurt, it opens the roof over the cell
 * beside it and not over its own head: what lies loose over it comes down there.
 */
final class SeaWayOut {
    /** The sea's top cell in the Overworld, as every player knows it. */
    static final int SEA_TOP = 62;
    /** How far over its feet the air may be: one breath's swim, as F-25c4dg has it. */
    static final int SWIM_UP = 20;
    /** Ticks a try's digging may take in all, and its swim; how long it looks into an opening before what it sees counts; closings asked for before it is let be. */
    private static final int DIGS = 1500, SWIMS = 400, LOOKS = 12, CLOSINGS = 12;
    /** How near a mob it sees must be to count. */
    private static final double MOB = 16;
    static final String LABEL = "Get out of the water: ";

    private enum Phase { NONE, OPEN, SWIM, BACK, CLOSE, UP }

    private final PortalRunCampaign campaign;
    private final SeaTry tries = new SeaTry();
    private Phase phase = Phase.NONE;
    private RegistryKey<World> in;
    private int seaTop = SEA_TOP;
    /** Where it stood, and the way out: null for the roof. */
    private BlockPos stand;
    private Direction side;
    private List<BlockPos> wall = List.of();
    /** What of it is closed again: not the room under a roof opened from beside. */
    private List<BlockPos> holes = List.of();
    private boolean beside;
    private long began, openedAt, upAt, swimFrom;
    /** The water's top cell where it came up. */
    private int level;
    private boolean heldSaid;
    private int closings, digs;
    private String why = "";

    SeaWayOut(PortalRunCampaign campaign) { this.campaign = campaign; }

    /** Fixtures stand their ground elsewhere: where the sea's top is there. */
    void seaTopForTest(int y) { seaTop = y; }

    void died() {
        phase = Phase.NONE;
        tries.forget();
    }

    boolean running() { return phase != Phase.NONE && phase != Phase.UP; }

    /** Each plan, before anything is given. */
    void note(ServerPlayerEntity player, long now) {
        var world = player.getServerWorld();
        if (in != null && !world.getRegistryKey().equals(in)) died();
        in = world.getRegistryKey();
        BlockPos feet = player.getBlockPos();
        if (!running()) tries.at(cell(feet), world.getRegistryKey() != World.OVERWORLD || feet.getY() > seaTop || world.isSkyVisible(feet.up()), now);
    }

    /** The last thing it can do, before its climb: hurt, nothing that heals it, shut in for a while (the lead's first rule). */
    Optional<Task> asLastThing(NativePlayerBody body, long now) {
        return tries.shutFor(now) < SeaTry.SEALED || !lastThing(body.entity(), 0) ? Optional.empty() : begin(body, now, true);
    }

    private static boolean lastThing(ServerPlayerEntity player, long in) {
        return player.getHealth() < player.getMaxHealth() / 2 && PortalRunCampaign.foodPoints(player) == 0 && player.getHungerManager().getFoodLevel() < 18
                && SeaTry.dayEnough(player.getServerWorld().getTimeOfDay() + in);
    }

    /**
     * Whether its look out as the last thing is due and only its time shut in is still to come, by day then too: a player with no step waits for that and is not
     * moved on along the bottom ({@link dev.kindred.core.survival.NoStep}). Never once {@link SeaTry#SEALED} ticks have passed.
     */
    boolean due(NativePlayerBody body, long now) {
        return tries.due(now) && lastThing(body.entity(), SeaTry.SEALED - tries.shutFor(now)) && ready(body, true) && !ways(body, true).isEmpty();
    }

    /** With no other way up left at all, and not hurt (F-25c4dg): its roof only. */
    Optional<Task> whenNothingIsLeft(NativePlayerBody body, long now) {
        return body.entity().getHealth() < body.entity().getMaxHealth() / 2 ? Optional.empty() : begin(body, now, false);
    }

    private boolean ready(NativePlayerBody body, boolean sides) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (phase != Phase.NONE || world.getRegistryKey() != World.OVERWORLD || sides && !belowTheSea(feet)) return false;
        if (!player.isOnGround() || player.isTouchingWater() || player.getAir() < player.getMaxAir() || !tries.may(player.getHealth())) return false;
        return PortalRunCampaign.passable(world, feet.up()) && !pickaxe(player) && campaign.wayBlocks(player) >= 2 && mob(player) == null && (sides || waterKnown(feet));
    }

    private record Way(BlockPos stand, Direction side, List<BlockPos> wall, boolean seabed, boolean onIt, int ticks) { }

    /** What it could open to look from where it stands. */
    private List<Way> ways(NativePlayerBody body, boolean sides) {
        var world = body.entity().getServerWorld();
        BlockPos feet = body.entity().getBlockPos();
        var ways = new ArrayList<Way>();
        for (int i = -1; i < (sides ? 4 : 0); i++) {
            Direction to = i < 0 ? null : Direction.fromHorizontal(i);
            List<BlockPos> cells = to == null ? List.of(feet.up(2)) : List.of(feet.offset(to), feet.up().offset(to));
            if (tries.tried(cell(cells.getFirst())) || cells.stream().anyMatch(at -> PortalRunCampaign.passable(world, at) || campaign.blocked(at) || !opens(body, at))) continue;
            boolean falls = cells.stream().anyMatch(at -> world.getBlockState(at).getBlock() instanceof FallingBlock);
            if (to == null && falls) continue; // It would come down on it.
            ways.add(new Way(feet.toImmutable(), to, cells, falls, to == null && sides, cells.stream().mapToInt(at -> PortalRunCampaign.digTicks(body, at)).sum()));
        }
        for (int i = 0; sides && i < 4; i++) {
            BlockPos next = feet.offset(Direction.fromHorizontal(i)), roof = next.up(2);
            if (!clear(world, next) || !clear(world, next.up()) || PortalRunCampaign.passable(world, next.down()) || tries.tried(cell(roof)) || PortalRunCampaign.passable(world, roof)
                    || campaign.blocked(roof) || world.getBlockState(roof).getBlock() instanceof FallingBlock || !opens(body, roof)) continue;
            ways.add(new Way(next.toImmutable(), null, List.of(roof, next.up(), next), false, false, PortalRunCampaign.digTicks(body, roof)));
        }
        return ways;
    }

    private Optional<Task> begin(NativePlayerBody body, long now, boolean sides) {
        if (!ready(body, sides)) return Optional.empty();
        var player = body.entity();
        BlockPos feet = player.getBlockPos();
        // Over its own head last of all.
        var way = ways(body, sides).stream().min(Comparator.comparing(Way::onIt).thenComparing(w -> !w.seabed()).thenComparingInt(Way::ticks));
        if (way.isEmpty()) return Optional.empty();
        stand = way.get().stand();
        beside = !stand.equals(feet);
        side = way.get().side();
        wall = way.get().wall();
        holes = side == null ? List.of(wall.getFirst()) : wall;
        began = now;
        openedAt = -1;
        closings = digs = 0;
        why = "";
        phase = Phase.OPEN;
        begunInAll++;
        tries.begin(cell(wall.getFirst()), player.getHealth());
        say(player, "shut in below the sea for " + tries.shutFor(now) + " ticks, opens the " + (side == null ? beside ? "roof beside it" : "roof" : side.asString() + " wall") + " at " + wall.getFirst().toShortString()
                + " to look, try " + tries.made() + ": " + (seaTop + 1 - feet.getY()) + " under the sea's top, health " + player.getHealth() + ", food " + player.getHungerManager().getFoodLevel(), now);
        return step(body, now);
    }

    /** The spell's next step, or none outside one. */
    Optional<Task> step(NativePlayerBody body, long now) {
        if (!running()) return Optional.empty();
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        boolean inside = inside(feet);
        if (phase == Phase.OPEN) {
            BlockPos shut = wall.stream().filter(at -> !PortalRunCampaign.passable(world, at)).findFirst().orElse(null);
            boolean first = shut != null && shut.equals(wall.getFirst()) && digs <= 1;
            String mob = mob(player);
            if (mob != null) {
                if (first) return over(player, "a " + mob + " about, nothing opened", now);
                return close(body, "a " + mob + " in sight", now);
            }
            if (now - began > DIGS) return close(body, "not open after " + DIGS + " ticks", now);
            // Its breath going in what came in, a block still in the way: closed while it can.
            if (player.isSubmergedInWater() && shut != null && SeaTry.turnsBack(player.getAir(), 1)) return close(body, "its breath going at the second block", now);
            if (!wall.getFirst().equals(shut)) {
                // What comes in carries it from under its roof's opening: back under it, to look and to swim.
                if (side == null && !under(feet)) {
                    if (SeaTry.turnsBack(player.getAir(), 1)) return close(body, "its breath going", now);
                    if (openedAt < 0) openedAt = now;
                    // Opened from beside: what lay loose over it is let come down first, and is dug out from there.
                    if (beside && shut != null) return opens(body, shut) ? dig(shut) : close(body, "what came down won't come out", now);
                    if (beside && now - openedAt <= LOOKS) return Optional.of(PortalRunCampaign.waitFor(LABEL + "let what is loose come down"));
                    return Optional.of(PortalRunCampaign.go(stand, 0.3, true, LABEL + UNDER));
                }
                Seen seen = look(player, wall.getFirst());
                if (openedAt < 0) openedAt = now;
                if (seen == Seen.LAVA) return close(body, "lava behind it", now);
                if (seen != Seen.WATER) {
                    if (now - openedAt <= LOOKS) return Optional.of(PortalRunCampaign.waitFor(LABEL + "look into the opening"));
                    return close(body, seen == Seen.AIR ? "air behind it, no water" : "rock behind it", now);
                }
                if (shut == null) {
                    say(player, "sees water behind it, swims out, breath " + player.getAir(), now);
                    phase = Phase.SWIM;
                    swimFrom = now;
                    return step(body, now);
                }
            }
            if (campaign.blocked(shut) || !opens(body, shut)) return first ? over(player, "the block won't come out", now) : close(body, "the next block won't come out", now);
            return dig(shut);
        }
        // Sand or gravel come down into the opening before it was through: dug out as the wall was.
        if (phase == Phase.SWIM && inside && side != null && wall.stream().anyMatch(at -> !PortalRunCampaign.passable(world, at))) {
            phase = Phase.OPEN;
            return step(body, now);
        }
        if (phase == Phase.SWIM) {
            boolean out = side == null ? feet.getY() >= stand.getY() + 2 : !inside;
            if (feet.getY() > stand.getY() + 2 && (!player.isSubmergedInWater() || player.isOnGround() && !player.isTouchingWater()) && world.isSkyVisible(feet.up())) {
                phase = Phase.UP;
                upAt = now;
                level = world.getFluidState(feet).isIn(FluidTags.WATER) ? feet.getY() : feet.getY() - 1;
                heldSaid = false;
                say(player, "is up, " + (now - began) + " ticks after it began, breath " + player.getAir() + ", health " + player.getHealth(), now);
                return Optional.empty();
            }
            if (now - swimFrom > SWIMS) return back(body, "not up after " + SWIMS + " ticks", now);
            BlockPos top = side == null || out ? airSeen(player) : null;
            int back = (int) Math.ceil(Math.sqrt(feet.getSquaredDistance(stand)));
            if (top == null) {
                if (out) return back(body, "no air to be seen over it", now);
                if (side == null && !under(feet) && !SeaTry.turnsBack(player.getAir(), back + 1)) return Optional.of(PortalRunCampaign.go(stand, 0.3, true, LABEL + UNDER));
                if (side == null) return back(body, "no air to be seen up through the roof", now);
                String mob = mob(player);
                if (mob != null) return back(body, "a " + mob + " in the water", now);
                if (SeaTry.turnsBack(player.getAir(), back + 1)) return back(body, "its breath going before it is out", now);
                return Optional.of(PortalRunCampaign.go(stand.offset(side, 2), 0.5, true, LABEL + OUT));
            }
            int up = top.getY() - feet.getY();
            String mob = mob(player);
            if (back <= up && (mob != null || SeaTry.turnsBack(player.getAir(), back))) return back(body, mob != null ? "a " + mob + " in the water" : "its breath going", now);
            return Optional.of(PortalRunCampaign.go(top, 0.5, true, LABEL + SWIM));
        }
        if (phase == Phase.BACK) {
            if (inside) return close(body, why, now);
            if (now - openedAt > 400) return over(player, why + ", and not back in", now);
            return Optional.of(PortalRunCampaign.go(stand, 0.5, true, LABEL + "back in, " + why));
        }
        return close(body, why, now);
    }

    private Optional<Task> dig(BlockPos shut) {
        digs++;
        openedAt = -1; // It looks anew once this one is out: what came down over it may still be moving.
        return Optional.of(PortalRunCampaign.clearAt(shut, LABEL + "open " + shut.toShortString() + " to look by hand"));
    }

    private static boolean clear(net.minecraft.server.world.ServerWorld world, BlockPos at) { return PortalRunCampaign.passable(world, at) && world.getFluidState(at).isEmpty(); }

    private Optional<Task> back(NativePlayerBody body, String reason, long now) {
        say(body.entity(), "turns back: " + reason + ", breath " + body.entity().getAir(), now);
        why = reason;
        phase = Phase.BACK;
        openedAt = now;
        return step(body, now);
    }

    /** Its own openings closed, the upper first; then over. */
    private Optional<Task> close(NativePlayerBody body, String reason, long now) {
        var player = body.entity();
        if (phase != Phase.CLOSE) {
            why = reason;
            phase = Phase.CLOSE;
            say(player, "closes it: " + reason, now);
        }
        for (BlockPos at : holes.reversed()) {
            if (!PortalRunCampaign.passable(player.getServerWorld(), at)) continue;
            if (++closings > CLOSINGS) leftOpen++;
            if (closings > CLOSINGS) return over(player, why + ", and could not close it", now);
            // Bobbing in what came in, its own head in the way, the block is refused and the cell set aside: asked for again as it sinks.
            campaign.takeBack(at);
            var place = campaign.placeBlock(body, at, LABEL + "close " + at.toShortString());
            if (place.isPresent()) return place;
        }
        boolean open = holes.stream().anyMatch(at -> PortalRunCampaign.passable(player.getServerWorld(), at));
        if (open) leftOpen++;
        else closedAgain++;
        return over(player, why + (open ? ", and could not close it" : ", closed again"), now);
    }

    private Optional<Task> over(ServerPlayerEntity player, String reason, long now) {
        phase = Phase.NONE;
        say(player, "is done with that try: " + reason + ", health " + player.getHealth(), now);
        return Optional.empty();
    }

    /** Up, and for a while after: whether {@code task} would take it down to where it was shut in. */
    boolean keptFrom(ServerPlayerEntity player, Task task, long now) {
        if (phase != Phase.UP) return false;
        if (now - upAt >= SeaTry.STAYS_UP) {
            say(player, "stayed up " + SeaTry.STAYS_UP + " ticks: over, at " + (player.getBlockY() - level) + " over the water's top, health " + player.getHealth(), now);
            phase = Phase.NONE;
            return false;
        }
        // Its life first: a way out of a mob's reach, and the way to air once its breath is half gone, wherever they lead.
        if (PortalRunCampaign.outOfDanger(task) || PortalRunCampaign.surfacing(task) && player.getAir() < player.getMaxAir() / 2) return false;
        BlockPos to = PortalRunCampaign.position(task.args()), feet = player.getBlockPos();
        if (to == null || to.getY() >= level - 1 || feet.getY() < level - 3) return false;
        // Only while it is about there: further off it goes where it likes.
        if (Math.abs(feet.getX() - stand.getX()) > 24 || Math.abs(feet.getZ() - stand.getZ()) > 24) return false;
        if (!heldSaid) say(player, "stays up, not down again for: " + task.label(), now);
        heldSaid = true;
        return true;
    }

    /** Whether {@code running} is a swim out it has turned back from, or a walk down begun before it was up. */
    boolean stops(ServerPlayerEntity player, Task running, long now) {
        if (running == null) return false;
        if (phase == Phase.BACK || phase == Phase.CLOSE || phase == Phase.OPEN) return running.label().equals(LABEL + SWIM) || running.label().equals(LABEL + OUT);
        return phase == Phase.UP && keptFrom(player, running, now);
    }

    static final String SWIM = "swim up to the air", OUT = "out by the opening", UNDER = "under the opening", TURNED = "Turned back from the way out through the sea";

    /** For fixtures: its tries, how many were closed again, and how many it left open. */
    int[] countsForTest() { return new int[] {begunInAll, closedAgain, leftOpen}; }

    private int begunInAll, closedAgain, leftOpen;

    private enum Seen { WATER, LAVA, AIR, ROCK }

    /** What it sees in its opening at {@code hole}, and one behind it where its eyes reach that. */
    private Seen look(ServerPlayerEntity player, BlockPos hole) {
        var world = player.getServerWorld();
        Direction way = side == null ? Direction.UP : side;
        Seen best = Seen.ROCK;
        for (BlockPos at : List.of(hole, hole.offset(way))) {
            // Down into the hole at its feet's level, as far as the edge of the wall over it lets it: the near end of the cell's floor.
            Vec3d to = side != null && at.equals(hole) ? Vec3d.ofBottomCenter(at).add(way.getOffsetX() * -0.3, 0.05, way.getOffsetZ() * -0.3) : Vec3d.ofCenter(at);
            var hit = world.raycast(new RaycastContext(player.getEyePos(), to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) continue;
            var fluid = world.getFluidState(at);
            if (fluid.isIn(FluidTags.LAVA)) return Seen.LAVA;
            if (fluid.isIn(FluidTags.WATER)) best = Seen.WATER;
            else if (best == Seen.ROCK && !at.equals(hole)) best = Seen.AIR;
        }
        return best;
    }

    /** The water's top cell straight over it with the air its eyes reach over that; null where it sees none within its swim. */
    private BlockPos airSeen(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        for (int dy = 1; dy <= SWIM_UP + 1; dy++) {
            BlockPos at = feet.up(dy);
            if (!PortalRunCampaign.passable(world, at)) return null;
            if (world.getFluidState(at).isEmpty()) {
                // Air in the opening itself, the water still coming down: no way to swim yet, none over it.
                var hit = world.raycast(new RaycastContext(player.getEyePos(), Vec3d.ofCenter(at), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
                if (hit.getType() != HitResult.Type.MISS) return null;
                if (at.getY() > stand.getY() + 3 && world.getFluidState(at.down()).isIn(FluidTags.WATER)) return at.down();
            }
        }
        return null;
    }

    private boolean under(BlockPos feet) { return feet.getX() == stand.getX() && feet.getZ() == stand.getZ(); }

    private boolean inside(BlockPos feet) {
        return side == null ? feet.getY() < stand.getY() + 1
                : (feet.getX() - stand.getX()) * side.getOffsetX() + (feet.getZ() - stand.getZ()) * side.getOffsetZ() <= 0;
    }

    /** The nearest mob it sees or that is after it, by its name. */
    private static String mob(ServerPlayerEntity player) {
        return Threats.in(player.getServerWorld(), player.getBoundingBox().expand(MOB), mob -> mob.isAlive() && (player.canSee(mob) || mob.getTarget() == player)).stream()
                .min(Comparator.comparingDouble(player::squaredDistanceTo)).map(mob -> mob.getType().getName().getString().toLowerCase(java.util.Locale.ROOT)).orElse(null);
    }

    private static boolean pickaxe(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) if (inventory.getStack(slot).isIn(ItemTags.PICKAXES)) return true;
        return false;
    }

    private boolean belowTheSea(BlockPos feet) { return feet.getY() + 2 <= seaTop && seaTop + 1 - feet.getY() <= SWIM_UP; }

    /** Below the sea, or about where its own climb found water over it: a lake's bed, at any height. */
    private boolean waterKnown(BlockPos feet) {
        BlockPos found = campaign.waterFoundOver();
        return belowTheSea(feet) || found != null && found.getSquaredDistance(feet) <= 24 * 24;
    }

    private boolean opens(NativePlayerBody body, BlockPos at) { return campaign.breakableNow(body, at) || campaign.handClearable(body, at); }

    private static Cell cell(BlockPos at) { return new Cell(at.getX(), at.getY(), at.getZ()); }

    private static void say(ServerPlayerEntity player, String what, long now) {
        KindredMod.LOGGER.info("F-25c4eo6: {} at {} {} (tick {})", player.getName().getString(), player.getBlockPos().toShortString(), what, now);
    }
}
