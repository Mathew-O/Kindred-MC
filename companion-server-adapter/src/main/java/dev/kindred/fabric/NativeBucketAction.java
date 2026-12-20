package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionLease;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.Checkpoint;
import dev.kindred.core.ClaimRegistry;
import dev.kindred.core.EditPolicy;
import net.minecraft.block.FluidFillable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * In plain terms: an AI player using a bucket as a human does: filling an empty one from water or lava, or
 * pouring water or lava out at a spot. The game decides what happens from where the player looks; this only
 * aims.
 *
 * Technical: Recorded bucket use: fill an empty bucket from a water or lava source, or pour a water bucket
 * into a position. Vanilla bucket use decides the outcome from where the player looks; this action only aims.
 */
final class NativeBucketAction extends NativeRecordedAction {
    enum Mode { FILL, POUR, POUR_LAVA }

    private final NativePlayerBody body;
    private final Supplier<ActionLease> lease;
    private final Supplier<EditPolicy.ServerPolicy> policy;
    private final ClaimRegistry claims;
    private final ActionAdmission.Writer writer;
    private final Consumer<Runnable> dispatch;
    private final BlockPos target;
    private final Mode mode;
    private final Item held;
    private final int sourceSlot;
    private final int hotbarSlot;
    private final String claimKey;
    private ActionLease issuedLease;
    private ClaimRegistry.Grant claim;
    private ActionAdmission admission;
    private InventoryEvidence before;
    private boolean halted, unknown, used;
    private int settleTicks;
    private int filledBefore, pouredBefore, emptyBefore, waterBefore, lavaBefore;
    /** A fill's source, as it was asked for: lava, else water (F-25c4bp2: the bucket gained must be of it). */
    private boolean fillsLava;
    private Step result;
    private CompletableFuture<ActionRecord> flush;

    /**
     * A bucket use at the given spot (fill, pour water or pour lava), refused unless the right bucket is at
     * hand and the spot can be reached.
     */
    NativeBucketAction(NativePlayerBody body, Supplier<ActionLease> lease, UUID worldId, Supplier<EditPolicy.ServerPolicy> policy,
                       ClaimRegistry claims, ActionAdmission.Writer writer, Consumer<Runnable> dispatch, BlockPos target, Mode mode) {
        this.body = body; this.lease = lease; this.policy = policy; this.claims = claims; this.writer = writer;
        this.dispatch = dispatch; this.target = target.toImmutable(); this.mode = mode;
        var player = body.entity();
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target)) throw new IllegalArgumentException("Bucket target is unloaded");
        String denial = RoamingEdits.workstationDenial(player, target, policy.get());
        if (denial != null) throw new IllegalArgumentException(denial);
        var fluid = world.getFluidState(target);
        if (mode == Mode.FILL) {
            if (!fluid.isStill()) throw new IllegalArgumentException("Only a fluid source can fill a bucket");
            fillsLava = fluid.isIn(FluidTags.LAVA);
            held = Items.BUCKET;
            if (fillAim().isEmpty()) throw new IllegalArgumentException("The fluid source is not in reach or sight");
        } else if (mode == Mode.POUR_LAVA) {
            if (!world.getBlockState(target).isAir()) throw new IllegalArgumentException("Lava is only poured into an empty cell");
            held = Items.LAVA_BUCKET;
            if (pourAim().isEmpty()) throw new IllegalArgumentException("No reachable face to pour lava onto that position");
        } else {
            if (!world.getBlockState(target).isReplaceable() && !fluid.isIn(FluidTags.WATER)) throw new IllegalArgumentException("Pour target is occupied");
            held = Items.WATER_BUCKET;
            if (pourAim().isEmpty()) throw new IllegalArgumentException("No reachable face to pour water onto that position");
        }
        sourceSlot = slotOf(held);
        if (sourceSlot < 0) throw new IllegalArgumentException("No owned " + (mode == Mode.FILL ? "empty bucket" : mode == Mode.POUR_LAVA ? "lava bucket" : "water bucket"));
        // Filled from a stack, the full bucket needs a slot of its own: with none free vanilla drops it at the player's feet,
        // and that read as an outcome to reconcile and stopped the player (Echo's replay from 404, F-25c4bl).
        if (mode == Mode.FILL && player.getInventory().getStack(sourceSlot).getCount() > 1 && player.getInventory().getEmptySlot() < 0) {
            throw new IllegalArgumentException("No room for the filled bucket");
        }
        hotbarSlot = sourceSlot < 9 ? sourceSlot : freeHotbarSlot();
        claimKey = "block:" + worldId + ":" + world.getRegistryKey().getValue() + ":" + target.toShortString();
    }

    private int slotOf(Item item) {
        var inventory = body.entity().getInventory();
        for (int slot = 0; slot < 36; slot++) if (inventory.getStack(slot).isOf(item)) return slot;
        return -1;
    }

    private int freeHotbarSlot() {
        var inventory = body.entity().getInventory();
        for (int slot = 0; slot < 9; slot++) if (inventory.getStack(slot).isEmpty()) return slot;
        return 8;
    }

    /**
     * Aim point in the source, centre first: a pool set into the floor shows only its surface from a few blocks
     * away, so points nearer the top and edges are tried too, as a player clicks whatever part of it is in view.
     */
    private Optional<Vec3d> fillAim() {
        return fillAim(body.entity(), target);
    }

    /**
     * As a fill aims at {@code target} from where {@code player} stands: whether its bucket would take that source now. The
     * campaign asks before it opens a way to water it cannot see the far side of (F-35g).
     */
    static Optional<Vec3d> fillAim(net.minecraft.server.network.ServerPlayerEntity player, BlockPos target) {
        double[] spread = {0, 0.3, -0.3};
        for (double dy : spread) for (double dx : spread) for (double dz : spread) {
            Vec3d point = Vec3d.ofCenter(target).add(dx, dy, dz);
            if (rayLands(player, target, null, point, Mode.FILL)) return Optional.of(point);
        }
        return Optional.empty();
    }

    /** Aim point on a solid neighbour's face whose clicked side places water exactly at the target. */
    private Optional<Vec3d> pourAim() {
        var world = body.entity().getServerWorld();
        for (Direction toward : List.of(Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN)) {
            BlockPos support = target.offset(toward.getOpposite());
            if (!world.isChunkLoaded(support) || world.getBlockState(support).getCollisionShape(world, support).isEmpty()) continue;
            // Water clicked on a waterloggable block (leaves, a slab, a fence) goes into it, not beside it.
            if (mode == Mode.POUR && world.getBlockState(support).getBlock() instanceof FluidFillable) continue;
            Vec3d face = Vec3d.ofCenter(support).add(toward.getOffsetX() * 0.5, toward.getOffsetY() * 0.5, toward.getOffsetZ() * 0.5);
            Vec3d inside = face.subtract(toward.getOffsetX() * 0.02, toward.getOffsetY() * 0.02, toward.getOffsetZ() * 0.02);
            if (rayLands(support, toward, inside)) return Optional.of(inside);
        }
        return Optional.empty();
    }

    private boolean rayLands(BlockPos expected, Direction side, Vec3d point) {
        return rayLands(body.entity(), expected, side, point, mode);
    }

    private static boolean rayLands(net.minecraft.server.network.ServerPlayerEntity player, BlockPos expected, Direction side, Vec3d point, Mode mode) {
        Vec3d eye = player.getEyePos();
        if (eye.distanceTo(point) > player.getBlockInteractionRange() - 0.05) return false;
        Vec3d end = eye.add(point.subtract(eye).normalize().multiply(player.getBlockInteractionRange()));
        var fluidHandling = mode == Mode.FILL ? RaycastContext.FluidHandling.SOURCE_ONLY : RaycastContext.FluidHandling.NONE;
        BlockHitResult hit = player.getServerWorld().raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.OUTLINE, fluidHandling, player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(expected) && (side == null || hit.getSide() == side);
    }

    private boolean outcome() {
        var world = body.entity().getServerWorld();
        var inventory = body.entity().getInventory();
        if (mode == Mode.FILL) {
            int filled = ItemMoves.count(inventory, Items.WATER_BUCKET) + ItemMoves.count(inventory, Items.LAVA_BUCKET);
            return !world.getFluidState(target).isStill() && filled > filledBefore;
        }
        if (mode == Mode.POUR_LAVA) {
            return world.getFluidState(target).isIn(FluidTags.LAVA) && ItemMoves.count(inventory, Items.LAVA_BUCKET) < pouredBefore;
        }
        return world.getFluidState(target).isIn(FluidTags.WATER) && ItemMoves.count(inventory, Items.WATER_BUCKET) < pouredBefore;
    }

    private Step waiting() { return Step.running(Map.of("durableAction", phase(), "used", String.valueOf(used)), false); }

    /** Moves the bucket use on by one tick. */
    @Override
    public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
        if (halted || checkpoint.isPresent()) return Step.blocked("Recorded bucket use never replays", true);
        if (admission == null) {
            issuedLease = lease.get();
            claim = claims.acquire(issuedLease.taskId(), issuedLease.sessionEpoch(), List.of(claimKey), System.currentTimeMillis(), 10_000).orElse(null);
            if (claim == null) return Step.blocked("Another task holds this position", true);
            before = InventoryEvidence.capture(body);
            var inventory = body.entity().getInventory();
            filledBefore = ItemMoves.count(inventory, Items.WATER_BUCKET) + ItemMoves.count(inventory, Items.LAVA_BUCKET);
            emptyBefore = ItemMoves.count(inventory, Items.BUCKET);
            waterBefore = ItemMoves.count(inventory, Items.WATER_BUCKET);
            lavaBefore = ItemMoves.count(inventory, Items.LAVA_BUCKET);
            pouredBefore = ItemMoves.count(inventory, mode == Mode.POUR_LAVA ? Items.LAVA_BUCKET : Items.WATER_BUCKET);
            admission = new ActionAdmission(ActionRecord.prepare(issuedLease.actionId(), issuedLease, "native_bucket",
                    mode + " at " + target.toShortString()), before.description(), writer, dispatch);
        }
        if (admission.phase() == ActionAdmission.Phase.BLOCKED) {
            unknown = true;
            return Step.blocked("Durable bucket acknowledgement is uncertain; reconcile", true);
        }
        if (result != null) {
            if (flush != null) {
                if (!flush.isDone()) return waiting();
                if (flush.isCompletedExceptionally()) { unknown = true; return Step.blocked("Bucket close outcome uncertain", true); }
                return result;
            }
            return switch (admission.phase()) {
                case VERIFIED, FAILED, UNCERTAIN -> result;
                default -> waiting();
            };
        }
        if (admission.phase() == ActionAdmission.Phase.READY) {
            Optional<Vec3d> point = mode == Mode.FILL ? fillAim() : pourAim();
            boolean ready = claim != null && claims.holdsAll(claim, System.currentTimeMillis()) && point.isPresent()
                    && RoamingEdits.workstationDenial(body.entity(), target, policy.get()) == null;
            if (!ready) {
                result = Step.blocked("Bucket target changed before use; nothing happened", true);
                flush = admission.close();
                return waiting();
            }
            if (admission.take().isEmpty()) return waiting();
            boolean moved = sourceSlot == hotbarSlot || body.swapSlots(issuedLease, sourceSlot, hotbarSlot);
            used = moved && body.useItemToward(issuedLease, hotbarSlot, point.get(), target);
            if (!used) settle("Bucket use was denied", false);
            return waiting();
        }
        if (admission.phase() == ActionAdmission.Phase.ISSUED) {
            // Vanilla applies the bucket immediately; give fluid updates a couple of ticks to settle.
            if (outcome() || ++settleTicks > 3) settle(outcome() ? "Bucket used" : "The bucket use had no effect", outcome());
        }
        return waiting();
    }

    private void settle(String reason, boolean completed) {
        body.stopInputs();
        var after = InventoryEvidence.capture(body);
        if (completed) {
            admission.verify(after.description() + "; " + mode + " at " + target.toShortString(), "Vanilla bucket use");
            result = Step.completed(Map.of("bucket", mode.name().toLowerCase(java.util.Locale.ROOT), "target", target.toShortString()));
        } else if (before.sameContents(body)) {
            admission.noEffect(before.description() + "; bucket unchanged", reason);
            result = Step.blocked(reason, true);
        } else if (filledOnly()) {
            // Settled by what it holds and what stands there (F-25c4bp2): one empty bucket given up and one filled bucket
            // more, nothing else held gone. Its own use filled it, though the cell is a source again, as deep water fills a
            // cell it is taken from, or the use took a neighbouring source on its way. In E-40 rung c's e40c8 (`2933f74`),
            // 606 Kindred, in deep water digging gravel for flint, met this as it picked up a drop and was stopped for
            // reconciliation for the last 216.5 game minutes of its run.
            String said = "settled as filled: the cell a source again (refilled, or from a neighbouring source)";
            KindredMod.LOGGER.info("{} bucket at {}: {}", body.entity().getName().getString(), target.toShortString(), said);
            admission.verify(after.description() + "; " + mode + " at " + target.toShortString() + "; " + said, "Vanilla bucket use");
            result = Step.completed(Map.of("bucket", mode.name().toLowerCase(java.util.Locale.ROOT), "target", target.toShortString()));
        } else if (bucketsUnchanged() && before.onlyGained(body)) {
            // Its buckets as they were and nothing held gone: the use took nothing, and what is new was picked up from the
            // ground meanwhile, as the break settles it (F-25c4bp, F-25c4bp2).
            String said = "settled as no effect: loose items picked up";
            KindredMod.LOGGER.info("{} bucket at {}: {}", body.entity().getName().getString(), target.toShortString(), said);
            admission.noEffect(after.description() + "; " + said, reason);
            result = Step.blocked(reason + "; " + said, true);
        } else {
            unknown = true;
            admission.uncertain(reason + "; the inventory changed without the expected bucket outcome");
            result = Step.blocked("Bucket outcome requires reconciliation", true);
        }
    }

    /**
     * A fill's own outcome by what it holds alone: this use made (not denied), one empty bucket given up and one bucket more
     * of the target's own fluid (water from water, lava from lava), the other kind as before, nothing else held gone.
     */
    private boolean filledOnly() {
        if (mode != Mode.FILL || !used) return false;
        var inventory = body.entity().getInventory();
        int water = ItemMoves.count(inventory, Items.WATER_BUCKET), lava = ItemMoves.count(inventory, Items.LAVA_BUCKET);
        boolean gained = fillsLava ? lava == lavaBefore + 1 && water == waterBefore : water == waterBefore + 1 && lava == lavaBefore;
        return gained && ItemMoves.count(inventory, Items.BUCKET) == emptyBefore - 1 && before.onlyGainedApart(body, Items.BUCKET, 1);
    }

    /** Its empty, water and lava buckets as many as before the use. */
    private boolean bucketsUnchanged() {
        var inventory = body.entity().getInventory();
        return ItemMoves.count(inventory, Items.BUCKET) == emptyBefore && ItemMoves.count(inventory, Items.WATER_BUCKET) == waterBefore
                && ItemMoves.count(inventory, Items.LAVA_BUCKET) == lavaBefore;
    }

    @Override boolean permits(NativePlayerBody.Intent intent, BlockPos requested) {
        if (halted || admission == null || admission.phase() != ActionAdmission.Phase.ISSUED || used) return false;
        return intent == NativePlayerBody.Intent.SWAP || intent == NativePlayerBody.Intent.BUCKET && target.equals(requested);
    }
    @Override boolean uncertain() { return unknown; }
    @Override ActionRecord snapshot() { return admission == null ? null : admission.snapshot(); }
    @Override String phase() { return admission == null ? "NOT_PREPARED" : admission.phase().name(); }
    @Override CompletableFuture<ActionRecord> close() {
        halted = true;
        body.stopInputs();
        if (flush != null) { if (claim != null) claims.release(claim); return flush; }
        if (admission != null && admission.phase() == ActionAdmission.Phase.ISSUED && result == null) settle("Authority ended", outcome());
        flush = admission == null ? CompletableFuture.completedFuture(null) : admission.close();
        if (claim != null) claims.release(claim);
        return flush;
    }
    @Override public void halt() { close(); }
    @Override public boolean settled() { return true; }
}
