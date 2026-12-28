package dev.kindred.fabric;

import dev.kindred.core.EditPolicy;
import dev.kindred.core.survival.RodsKept;
import dev.kindred.core.survival.StrongholdRunSnapshot;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In plain terms: before a player goes back into the Nether, it puts the blaze rods, powder, pearls and eyes it has into a chest
 * it places by its portal, so that dying over there does not lose them. Once it has all it needs, it takes them out again.
 *
 * Technical: F-25c6i10. Only chests it placed itself, by F-25c6i10a's mark and ledger; what lies in them is what it counted
 * there ({@code Storage}), never read from afar. The chest is set where it cuts no way: on open floor it has not walked on, no nearer the portal than it stands, or
 * in a niche dug into a side wall, a block or more from the portal and its frame ({@link RodsKept#cuts}). Its clock and what it
 * gives up on are {@link RodsKept}'s. Each step is one of the skills it had: a break, a placement, a store.
 */
final class RodsChest {
    /** A chest of its own in the Overworld that it placed itself, and what it counted in it, by item id. */
    record Own(BlockPos pos, Map<String, Integer> holds) { }

    static final String WALK = "Walk to its rods' chest", PLACE = "Set down a chest for its rods", ROOM = "Clear a place for its rods' chest",
            PUT = "Put its rods away before going back through", TAKE = "Take its rods out of its chest", LOOK_FOR_ROOM = "Walk to room for its rods' chest";
    /** How near its portal it begins, and how far above or below it; how near a chest is its portal's. */
    private static final int NEAR = 8, LEVELS = 3, BY = 24;
    /** How far from its portal it goes for a log, and from its last log at a stop. */
    private static final int WOOD = 32, STOP = 6, STOP_TICKS = 100;
    private static final List<Item> KEPT = List.of(Items.BLAZE_ROD, Items.BLAZE_POWDER, Items.ENDER_PEARL, Items.ENDER_EYE);

    private final PortalRunCampaign campaign;
    private final RodsKept kept = new RodsKept();
    private List<Own> own = List.of();
    private StrongholdRunSnapshot.Kept said = StrongholdRunSnapshot.Kept.NONE;
    /** The cell chosen for the chest and where it stands to set it down; the task given last, and the chest it is for. */
    private String who = "";
    private BlockPos spot, stand, taskFor, walkedTo;
    private PortalRunCampaign.Task given, placing;
    /** The chests it set down for its rods since it started; and the mob for which it has not begun, by its kind. */
    private final Set<BlockPos> setDown = new HashSet<>();
    private String heldFor;
    private boolean waitSaid;
    private boolean fetching;
    /** The logs held at its last look, when and where the last one was taken, how many of this stop's are over and above, and whether it takes such now. */
    private int logs = -1, over;
    private long logAt = Long.MIN_VALUE / 2;
    private BlockPos logFrom;
    private boolean taking;

    RodsChest(PortalRunCampaign campaign) { this.campaign = campaign; }

    /** Its own chests as its player knows them, told before each plan. */
    void told(List<Own> chests) { own = List.copyOf(chests); }

    /** Whether the chest at {@code pos} is for its rods: it holds some, or was set down for them. No everyday things go in it. */
    boolean forRods(BlockPos pos) {
        return setDown.contains(pos) || own.stream().anyMatch(chest -> chest.pos().equals(pos) && KEPT.stream().anyMatch(item -> count(chest, item) > 0));
    }

    private static String id(Item item) { return Registries.ITEM.getId(item).toString(); }

    private static int count(Own chest, Item item) { return chest.holds().getOrDefault(id(item), 0); }

    /** What lies in those of its chests it has not given up on. */
    StrongholdRunSnapshot.Kept kept(String name) {
        who = name;
        int[] sum = new int[KEPT.size()];
        for (var chest : own) {
            if (kept.aside(chest.pos().asLong(), campaign.lastTick())) continue;
            for (int i = 0; i < sum.length; i++) sum[i] += count(chest, KEPT.get(i));
        }
        var now = new StrongholdRunSnapshot.Kept(sum[0], sum[1], sum[2], sum[3]);
        if (!now.equals(said)) {
            KindredMod.LOGGER.info("F-25c6i10: {} counts {} in its own chest(s), {} before", who, now.text(), said.text());
            said = now;
        }
        return now;
    }

    /**
     * The planks' worth from which it makes a chest: none while it has one, in its bag or by its portal. High over its portal the
     * wood its dig down lacks is left out of it ({@link dev.kindred.core.survival.DigBudget#keeps}): it had fetched that wood, made
     * a chest of it, and lacked it again.
     */
    int wood(ServerPlayerEntity player, BlockPos portal) {
        if (player.getInventory().count(Items.CHEST) > 0 || portal != null && by(portal).isPresent()) return 0;
        int below = portal == null ? 0 : player.getBlockPos().getY() - portal.getY();
        return (player.getInventory().count(Items.CRAFTING_TABLE) > 0 || campaign.tableAbout(player) ? RodsKept.CHEST_PLANKS : RodsKept.WITH_TABLE)
                + (below < StrongholdLeg.PORTAL_FAR_BELOW ? 0 : dev.kindred.core.survival.DigBudget.keeps(below, StrongholdLeg.pickaxeUses(player)));
    }

    private Optional<Own> by(BlockPos portal) {
        return own.stream().filter(chest -> chest.pos().isWithinDistance(portal, BY) && !kept.aside(chest.pos().asLong(), campaign.lastTick()))
                .min(java.util.Comparator.comparingDouble(chest -> chest.pos().getSquaredDistance(portal)));
    }

    /** Over there: the next stay at home has its own clock. Gone through with its rods for a mob in sight, it says so. */
    void through(ServerPlayerEntity player) {
        if (heldFor != null && carries(player)) KindredMod.LOGGER.info("F-25c6i10: {} went through with {} rod(s) in its bag: a {} in sight by its portal (tick {})", player.getName().getString(),
                player.getInventory().count(Items.BLAZE_ROD), heldFor, campaign.lastTick());
        away();
    }

    /** With rods in its bag and no chest made: what for, said once a stay. */
    void waitsFor(ServerPlayerEntity player, String what) {
        if (waitSaid || what.isEmpty() || placing != null) return; // Set down, it is not made any more, and not yet known.
        waitSaid = true;
        KindredMod.LOGGER.info("F-25c6i10: {} at {} has {} rod(s) in its bag and no chest made: {} (tick {})", player.getName().getString(), player.getBlockPos().toShortString(),
                player.getInventory().count(Items.BLAZE_ROD), what, campaign.lastTick());
    }

    /** Over there, or dead: the next stay at home has its own clock, and what was begun is over. */
    void away() {
        kept.away();
        waitSaid = false;
        heldFor = null;
        spot = stand = null;
        placing = null;
        fetching = false;
    }

    private static boolean carries(ServerPlayerEntity player) {
        var bag = player.getInventory();
        return bag.count(Items.BLAZE_ROD) + bag.count(Items.BLAZE_POWDER) > 0;
    }

    /**
     * Its next step toward having its rods put away before it goes through the portal at {@code portal}, or none: nothing to put
     * away, not by the portal yet, or this stay is done with it.
     */
    Optional<PortalRunCampaign.Task> putAway(NativePlayerBody body, EditPolicy.ServerPolicy policy, BlockPos portal) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (portal == null || !carries(player) || world.getRegistryKey() != World.OVERWORLD || !world.isChunkLoaded(portal)
                || !world.getBlockState(portal).isOf(Blocks.NETHER_PORTAL)) return Optional.empty();
        BlockPos feet = player.getBlockPos();
        double across = Math.hypot(feet.getX() - portal.getX(), feet.getZ() - portal.getZ());
        if (!fetching && (across > NEAR || Math.abs(feet.getY() - portal.getY()) > LEVELS)) return Optional.empty();
        if (player.isTouchingWater() || player.isClimbing()) return Optional.empty();
        // Not begun with a mob in sight; begun, a fight takes the turn as it does from any step, and the clock runs on.
        if (kept.spent(campaign.lastTick()) == 0) {
            heldFor = mobInSight(player).map(mob -> net.minecraft.entity.EntityType.getId(mob.getType()).getPath()).orElse(null);
            if (heldFor != null) return Optional.empty();
        }
        if (!kept.open(campaign.lastTick())) {
            without(player, "its time for it is up");
            return Optional.empty();
        }
        // In the air for a tick, out of a fight's jump or up its portal's step: a moment, or the walk in is given and takes it through.
        if (!player.isOnGround()) return Optional.of(PortalRunCampaign.waitFor(PUT));
        var chest = by(portal);
        if (chest.isPresent()) return into(player, chest.get().pos(), PUT, Map.of("items", String.join(",", KEPT.stream()
                .filter(item -> player.getInventory().count(item) > 0).map(RodsChest::id).toList())));
        // Set down, the chest is out of its bag some ticks before it is known for its own: the placement still runs.
        if (placing != null && player.getInventory().count(Items.CHEST) == 0) return Optional.of(placing);
        if (player.getInventory().count(Items.CHEST) == 0) {
            // Its wood should have come along (the plan's own chest step makes it): with none, a tree near its portal, and else without.
            Optional<PortalRunCampaign.Task> log = campaign.logFor(body, policy, portal, WOOD).filter(task -> !campaign.setAside(task));
            fetching = log.isPresent();
            if (log.isEmpty()) without(player, "no chest, and no wood for one near: " + count(player, true) + " plank(s), " + count(player, false) + " log(s)");
            return log;
        }
        fetching = false;
        return setDown(body, player, world, portal, feet);
    }

    /** The nearest hostile mob it sees; an enderman or a zombified piglin only once it is after it: left alone, they leave it alone. */
    private static Optional<HostileEntity> mobInSight(ServerPlayerEntity player) {
        return player.getServerWorld().getEntitiesByClass(HostileEntity.class, player.getBoundingBox().expand(16, 8, 16), mob -> mob.isAlive() && player.canSee(mob)
                        && !(mob instanceof Angerable calm && mob.getTarget() != player && !player.getUuid().equals(calm.getAngryAt()))).stream()
                .min(java.util.Comparator.comparingDouble(mob -> mob.squaredDistanceTo(player)));
    }

    private static int count(ServerPlayerEntity player, boolean planks) {
        int sum = 0;
        for (int slot = 0; slot < 36; slot++) {
            var stack = player.getInventory().getStack(slot);
            if (stack.isIn(planks ? net.minecraft.registry.tag.ItemTags.PLANKS : net.minecraft.registry.tag.ItemTags.LOGS)) sum += stack.getCount();
        }
        return sum;
    }

    private void without(ServerPlayerEntity player, String why) {
        fetching = false;
        long spent = kept.spent(campaign.lastTick());
        if (kept.end()) KindredMod.LOGGER.info("F-25c6i10: {} at {} goes back through with {} rod(s) in its bag after {} ticks: {} (tick {})", player.getName().getString(),
                player.getBlockPos().toShortString(), player.getInventory().count(Items.BLAZE_ROD), spent, why, campaign.lastTick());
    }

    /** The walk to {@code chest}, or the store there once it is in reach and in sight: never through a wall. */
    private Optional<PortalRunCampaign.Task> into(ServerPlayerEntity player, BlockPos chest, String label, Map<String, String> what) {
        boolean at = player.getEyePos().distanceTo(Vec3d.ofCenter(chest)) <= 4.2 && sees(player, chest);
        // Walked to its end and still not at it: as good as refused.
        boolean spent = !at && chest.equals(walkedTo) && kept.refused(chest.asLong(), campaign.lastTick());
        walkedTo = null;
        var task = at ? new PortalRunCampaign.Task("native_store", PortalRunCampaign.coords(chest, what), label) : PortalRunCampaign.go(chest, 2.0, false, WALK);
        if (spent || campaign.setAside(task)) {
            if (!spent) kept.giveUp(chest.asLong(), campaign.lastTick());
            gaveUp(chest);
            return Optional.empty();
        }
        taskFor = chest;
        given = task;
        return Optional.of(task);
    }

    private static boolean sees(ServerPlayerEntity player, BlockPos chest) {
        var hit = player.getWorld().raycast(new RaycastContext(player.getEyePos(), Vec3d.ofCenter(chest), RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(chest);
    }

    private void gaveUp(BlockPos chest) {
        KindredMod.LOGGER.info("F-25c6i10: {} can't get to its chest at {}: it counts as gone for {} ticks (tick {})", who, chest.toShortString(), RodsKept.ASIDE, campaign.lastTick());
    }

    /** Its next step toward taking out all it has in its own chests, the nearest first. */
    Optional<PortalRunCampaign.Task> takeOut(ServerPlayerEntity player) {
        if (player.getServerWorld().getRegistryKey() != World.OVERWORLD) return Optional.empty();
        return own.stream().filter(chest -> KEPT.stream().anyMatch(item -> count(chest, item) > 0) && !kept.aside(chest.pos().asLong(), campaign.lastTick()))
                .min(java.util.Comparator.comparingDouble(chest -> chest.pos().getSquaredDistance(player.getBlockPos())))
                .flatMap(chest -> into(player, chest.pos(), TAKE, Map.of("take", "all")));
    }

    /** A task of its plan ended: whether it got to its chest and into it. */
    void taskEnded(PortalRunCampaign.Task task, boolean completed) {
        if (task == null) return;
        if (task.equals(placing)) {
            placing = null;
            if (completed && spot != null) setDown.add(spot);
        }
        if (!task.equals(given) || taskFor == null) return;
        given = null;
        if (completed) {
            if (task.skill().equals("native_store")) kept.reached(taskFor.asLong());
            else walkedTo = taskFor;
        } else if (kept.refused(taskFor.asLong(), campaign.lastTick())) gaveUp(taskFor);
    }

    // ------------------------------------------------------------------ where it stands

    private Optional<PortalRunCampaign.Task> setDown(NativePlayerBody body, ServerPlayerEntity player, ServerWorld world, BlockPos portal, BlockPos feet) {
        if (spot == null || !fits(player, world, stand, spot, portal, walked())) {
            spot = null;
            choose(player, world, feet, portal);
            if (spot == null) {
                without(player, "no place for a chest that leaves the way free");
                return Optional.empty();
            }
            KindredMod.LOGGER.info("F-25c6i10: {} at {} sets a chest for its {} rod(s) at {}, {}, from {} (tick {})", player.getName().getString(), feet.toShortString(),
                    player.getInventory().count(Items.BLAZE_ROD), spot.toShortString(), PortalRunCampaign.passable(world, spot) ? "on open floor" : "in a niche in the wall",
                    stand.toShortString(), campaign.lastTick());
        }
        if (!feet.equals(stand)) return Optional.of(PortalRunCampaign.go(stand, 0.5, false, LOOK_FOR_ROOM));
        // The cell over it first: what lies on it would come down into an open niche.
        for (BlockPos cell : List.of(spot.up(), spot)) {
            if (cell.equals(spot) ? world.getBlockState(cell).isReplaceable() : !world.getBlockState(cell).isSolidBlock(world, cell)) continue;
            if (!campaign.breakableNow(body, cell)) {
                campaign.setAside(spot, campaign.lastTick() + RodsKept.WAIT);
                spot = null;
                return Optional.of(PortalRunCampaign.waitFor(LOOK_FOR_ROOM));
            }
            return Optional.of(PortalRunCampaign.clearAt(cell, ROOM));
        }
        int slot = -1;
        for (int s = 0; s < 36 && slot < 0; s++) if (player.getInventory().getStack(s).isOf(Items.CHEST)) slot = s;
        if (slot >= 9) return Optional.of(campaign.swapToHotbar(body, slot, "Ready chest"));
        var task = new PortalRunCampaign.Task("native_place", PortalRunCampaign.coords(spot, Map.of("side", "up", "slot", String.valueOf(slot))), PLACE);
        if (campaign.setAside(task)) {
            campaign.setAside(spot, campaign.lastTick() + RodsKept.WAIT);
            spot = null;
            return Optional.of(PortalRunCampaign.waitFor(LOOK_FOR_ROOM));
        }
        placing = task;
        return Optional.of(task);
    }

    /** The cells it has stood in here, and those under them. */
    private Set<BlockPos> walked() {
        var out = new HashSet<BlockPos>();
        for (var cell : campaign.stoodHere()) out.add(new BlockPos(cell.x(), cell.y(), cell.z()));
        return out;
    }

    private void choose(ServerPlayerEntity player, ServerWorld world, BlockPos feet, BlockPos portal) {
        var walked = walked();
        for (BlockPos cell : BlockPos.iterateOutwards(feet, 4, 2, 4)) {
            if (!cell.equals(feet) && (!PortalRunCampaign.standable(world, cell) || campaign.blocked(cell) || campaign.unreachable(cell))
                    || world.getBlockState(cell).isOf(Blocks.NETHER_PORTAL)) continue;
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos at = cell.offset(side);
                if (!fits(player, world, cell, at, portal, walked)) continue;
                stand = cell.toImmutable();
                spot = at.toImmutable();
                return;
            }
        }
    }

    /** Whether a chest at {@code at}, set from {@code from}, opens and leaves every way as it was. */
    private boolean fits(ServerPlayerEntity player, ServerWorld world, BlockPos from, BlockPos at, BlockPos portal, Set<BlockPos> walked) {
        if (campaign.blocked(at) || !PortalRunCampaign.mayWork(player, at) || !PlacedChests.clear(world, at)) return false;
        if (!world.getBlockState(at.down()).isFullCube(world, at.down()) || !world.getFluidState(at).isEmpty() || world.getBlockState(at.up(2)).getBlock() instanceof FallingBlock) return false;
        // Not on the portal, its frame, or the cells round it that its way in goes through.
        for (BlockPos near : BlockPos.iterate(at.add(-1, -1, -1), at.add(1, 1, 1))) if (world.getBlockState(near).isOf(Blocks.NETHER_PORTAL)) return false;
        boolean lid = world.getBlockState(at.up()).isSolidBlock(world, at.up());
        if (lid && (!PortalRunCampaign.diggable(world, at.up()) || PortalRunCampaign.liquidNear(world, at.up()) || !PortalRunCampaign.mayWork(player, at.up()))) return false;
        // A niche opens nothing: beside and behind the cell over the chest, which stays open, all is solid.
        if (!PortalRunCampaign.passable(world, at)) for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos by = at.up().offset(side);
            if (!by.equals(from.up()) && !world.getBlockState(by).isSolidBlock(world, by)) return false;
        }
        if (!PortalRunCampaign.passable(world, at)) return PortalRunCampaign.diggable(world, at) && !PortalRunCampaign.liquidNear(world, at);
        if (!world.getBlockState(at).isReplaceable() || at.equals(player.getBlockPos()) || walked.contains(at) || at.getSquaredDistance(portal) < from.getSquaredDistance(portal)) return false;
        if (!world.getEntitiesByClass(LivingEntity.class, new Box(at).contract(0.01), mob -> mob.isAlive() && mob != player).isEmpty()) return false;
        if (from.equals(player.getBlockPos()) && player.getBoundingBox().intersects(new Box(at).contract(0.01))) return false;
        int[][] round = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};
        var open = new boolean[8];
        for (int i = 0; i < 8; i++) open[i] = walks(world, at.add(round[i][0], 0, round[i][1]));
        return !RodsKept.cuts(open);
    }

    /** Whether a player walks through {@code cell}, or a step up or down there. */
    private static boolean walks(ServerWorld world, BlockPos cell) {
        for (int step = -1; step <= 1; step++) {
            BlockPos at = cell.up(step);
            if (PortalRunCampaign.passable(world, at) && PortalRunCampaign.passable(world, at.up()) && !PortalRunCampaign.passable(world, at.down())) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ its wood

    /**
     * At a stop for logs just over, up to {@value RodsKept#LOGS} more from the same trees for a chest: no walk of its own, and
     * nothing held for it. {@code wanted}: no chest yet, and not the wood for one. By day, with no mob in sight.
     */
    Optional<PortalRunCampaign.Task> moreLogs(NativePlayerBody body, EditPolicy.ServerPolicy policy, int held, boolean wanted) {
        var player = body.entity();
        long now = campaign.lastTick();
        if (logs >= 0 && held > logs) {
            if (now - logAt > STOP_TICKS) {
                over = 0;
                taking = false;
            }
            if (taking) over += held - logs;
            logAt = now;
            logFrom = player.getBlockPos().toImmutable();
        }
        logs = held;
        if (!wanted || now - logAt > STOP_TICKS || over >= RodsKept.LOGS || logFrom == null || campaign.nightNow(player) || mobInSight(player).isPresent()) return Optional.empty();
        var more = campaign.logFor(body, policy, logFrom, STOP).filter(task -> !campaign.setAside(task) && task.skill().equals("native_break"));
        if (more.isPresent() && !taking) KindredMod.LOGGER.info("F-25c6i10: {} at {} takes up to {} logs more for its rods' chest ({} held, tick {})",
                player.getName().getString(), player.getBlockPos().toShortString(), RodsKept.LOGS, held, now);
        taking |= more.isPresent();
        return more;
    }
}
