package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionLease;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.Checkpoint;
import dev.kindred.core.ClaimRegistry;
import dev.kindred.core.EditPolicy;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * In plain terms: an AI player breaking a block the normal survival way with the best tool it has, then
 * walking over the drops to pick them up. The block itself decides what drops, nothing reaches the inventory
 * except by being picked up, and it breaks only what the server's rules for roaming players allow.
 *
 * Technical: One recorded survival break of any block the server's roaming policy allows, with the best owned
 * tool, then collection of that break's own drops by walking over them. The block's loot table decides the
 * drops; the only way anything enters the inventory is vanilla pickup.
 */
final class NativeBreakAction extends NativeRecordedAction {
    private static final int COLLECT_TICKS = 70;

    private enum Phase { PREPARING, SWAPPING, MINING, COLLECTING, DONE }

    private final NativePlayerBody body;
    private final Supplier<ActionLease> lease;
    private final Supplier<EditPolicy.ServerPolicy> policy;
    private final ClaimRegistry claims;
    private final ActionAdmission.Writer writer;
    private final Consumer<Runnable> dispatch;
    private final BlockPos target;
    private final BlockState state;
    private final String resource, claimKey;
    private final boolean collect;
    private final boolean guarded;
    private final int toolSlot;
    private final int hotbarSlot;
    private final long priorReceipt;
    private final Set<UUID> preexistingDrops = new HashSet<>();
    private final Set<UUID> drops = new HashSet<>();
    private Phase phase = Phase.PREPARING;
    private ActionLease issuedLease;
    private ClaimRegistry.Grant claim;
    private ActionAdmission admission;
    private InventoryEvidence before;
    /** Its own breaks before this one, by the body's count (F-22c229). */
    private final long priorBreaks;
    /** What it digs with. */
    private final net.minecraft.item.Item tool;
    private boolean halted, unknown, broken;
    private int collectTicks;
    private Step result;
    private CompletableFuture<ActionRecord> flush;
    private net.minecraft.util.math.Vec3d anchor;
    private boolean holding;
    private final boolean underfoot;
    /** Lava directly under the block does not refuse it (F-25c4ac). */
    private final boolean overLava;
    /** The bed it set down for the night, which it may take back up though a bed is a block entity (E-70a). */
    private final boolean carriedBed;
    private final boolean building;

    /**
     * Breaking the given block, picking up its drops if asked; when guarded, a block by lava may be mined
     * where water will fill the gap.
     */
    NativeBreakAction(NativePlayerBody body, Supplier<ActionLease> lease, UUID worldId, Supplier<EditPolicy.ServerPolicy> policy,
                      ClaimRegistry claims, ActionAdmission.Writer writer, Consumer<Runnable> dispatch, BlockPos target, boolean collect,
                      boolean guarded) {
        this(body, lease, worldId, policy, claims, writer, dispatch, target, collect, guarded, false);
    }

    /** With {@code underfoot}, the block the player stands on, down its own pillar a step at a time (E-39c). */
    NativeBreakAction(NativePlayerBody body, Supplier<ActionLease> lease, UUID worldId, Supplier<EditPolicy.ServerPolicy> policy,
                      ClaimRegistry claims, ActionAdmission.Writer writer, Consumer<Runnable> dispatch, BlockPos target, boolean collect,
                      boolean guarded, boolean underfoot) {
        this(body, lease, worldId, policy, claims, writer, dispatch, target, collect, guarded, underfoot, false);
    }

    /** With {@code overLava}, a block whose only lava lies directly under it, opened to show the lava (F-25c4ac). */
    NativeBreakAction(NativePlayerBody body, Supplier<ActionLease> lease, UUID worldId, Supplier<EditPolicy.ServerPolicy> policy,
                      ClaimRegistry claims, ActionAdmission.Writer writer, Consumer<Runnable> dispatch, BlockPos target, boolean collect,
                      boolean guarded, boolean underfoot, boolean overLava) {
        this(body, lease, worldId, policy, claims, writer, dispatch, target, collect, guarded, underfoot, overLava, false);
    }

    /** With {@code carriedBed}, the bed it set down for the night and slept in, taken back up (E-70a). */
    NativeBreakAction(NativePlayerBody body, Supplier<ActionLease> lease, UUID worldId, Supplier<EditPolicy.ServerPolicy> policy,
                      ClaimRegistry claims, ActionAdmission.Writer writer, Consumer<Runnable> dispatch, BlockPos target, boolean collect,
                      boolean guarded, boolean underfoot, boolean overLava, boolean carriedBed) {
        this(body, lease, worldId, policy, claims, writer, dispatch, target, collect, guarded, underfoot, overLava, carriedBed, false);
    }

    /** With {@code anyTool}, a block that nothing it owns harvests is broken with what breaks it fastest, its drop lost (F-25c4du2), and not by hand. */
    NativeBreakAction(NativePlayerBody body, Supplier<ActionLease> lease, UUID worldId, Supplier<EditPolicy.ServerPolicy> policy,
                      ClaimRegistry claims, ActionAdmission.Writer writer, Consumer<Runnable> dispatch, BlockPos target, boolean collect,
                      boolean guarded, boolean underfoot, boolean overLava, boolean carriedBed, boolean anyTool) {
        this(body, lease, worldId, policy, claims, writer, dispatch, target, collect, guarded, underfoot, overLava, carriedBed, anyTool, false);
    }

    /** With {@code building}, a break a builder's plan asks for (F-22c250a1). */
    NativeBreakAction(NativePlayerBody body, Supplier<ActionLease> lease, UUID worldId, Supplier<EditPolicy.ServerPolicy> policy,
                      ClaimRegistry claims, ActionAdmission.Writer writer, Consumer<Runnable> dispatch, BlockPos target, boolean collect,
                      boolean guarded, boolean underfoot, boolean overLava, boolean carriedBed, boolean anyTool, boolean building) {
        this.building = building;
        this.carriedBed = carriedBed;
        this.underfoot = underfoot;
        this.overLava = overLava;
        this.body = body; this.lease = lease; this.policy = policy; this.claims = claims; this.writer = writer;
        this.dispatch = dispatch; this.target = target.toImmutable(); this.collect = collect; this.guarded = guarded;
        var player = body.entity();
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target)) throw new IllegalArgumentException("Break target is unloaded");
        state = world.getBlockState(target);
        String denial = RoamingEdits.breakDenial(player, target, policy.get(), guarded, underfoot, overLava, carriedBed, building);
        if (denial != null) throw new IllegalArgumentException(denial);
        body.faceBlock(target);
        if (!body.miningEligible(target)) throw new IllegalArgumentException("Break target is out of reach or not visible: " + body.miningRefusal(target));
        resource = Registries.BLOCK.getId(state.getBlock()).toString();
        int best = bestTool(body, state);
        // A block that needs a tool still gives way to a bare hand, slowly and dropping nothing: only a clearing
        // (nothing collected) may be dug like that, as a player punches through rock with no pickaxe left.
        // In creative (a build battle's only, M-04a) any block gives way at once, dropping nothing, tool or none.
        if (best == -2 && collect && !player.isCreative()) throw new IllegalArgumentException("No owned tool can harvest " + resource);
        toolSlot = best == -2 ? anyTool ? fastest(body, state) : -1 : best;
        hotbarSlot = toolSlot >= 0 && toolSlot < 9 ? toolSlot : toolSlot < 0 ? bareHandSlot(body) : swapDestination(body);
        tool = player.getInventory().getStack(toolSlot >= 0 ? toolSlot : hotbarSlot).getItem();
        priorReceipt = body.miningReceipt().map(NativePlayerBody.MiningReceipt::sequence).orElse(0L);
        priorBreaks = body.ownBreakCount();
        claimKey = "block:" + worldId + ":" + world.getRegistryKey().getValue() + ":" + target.toShortString();
    }

    /**
     * Inventory slot holding the fastest owned tool that can harvest {@code state}: -1 means the bare hand is as
     * good as anything owned, -2 means the block needs a tool the player does not have.
     */
    static int bestTool(NativePlayerBody body, BlockState state) {
        var inventory = body.entity().getInventory();
        boolean required = state.isToolRequired();
        // Plain rock is dug with a stone pickaxe if there is one, else the humblest that can, keeping better ones for ore.
        boolean plainRock = state.isIn(BlockTags.BASE_STONE_OVERWORLD) || state.isOf(Blocks.COBBLESTONE) || state.isOf(Blocks.COBBLED_DEEPSLATE);
        int best = -1;
        float bestSpeed = required ? 0 : 1.0f;
        int bestTier = Integer.MAX_VALUE;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            if (required && !stack.isSuitableFor(state)) continue;
            float speed = stack.getMiningSpeedMultiplier(state);
            if (speed <= 1.0f && !required) continue;
            int tier = PortalRunCampaign.tier(stack.getItem());
            tier = tier == 2 ? 0 : tier; // A stone pickaxe first: fast enough for rock and cheap to replace.
            boolean better = plainRock && speed > 1.0f
                    ? tier < bestTier || tier == bestTier && (speed > bestSpeed || best >= 9 && slot < 9)
                    // Prefer a hotbar copy of an equally good tool so no inventory move is needed.
                    : speed > bestSpeed || speed == bestSpeed && best >= 9 && slot < 9;
            if (better) {
                bestSpeed = speed;
                bestTier = tier;
                best = slot;
            }
        }
        return required && best < 0 ? -2 : best;
    }

    /** The slot of what breaks {@code state} fastest, whether it harvests it or not, a hotbar copy first; -1 when nothing it owns is faster than the hand (F-25c4du2). */
    static int fastest(NativePlayerBody body, BlockState state) {
        var inventory = body.entity().getInventory();
        int best = -1;
        float speed = 1;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty() || stack.getMiningSpeedMultiplier(state) <= speed) continue;
            speed = stack.getMiningSpeedMultiplier(state);
            best = slot;
        }
        return best;
    }

    /**
     * Hotbar slot to dig with when no owned tool helps: an empty hand, else something that takes no wear, so a
     * pickaxe is not worn down on dirt the bare hand breaks just as fast.
     */
    private static int bareHandSlot(NativePlayerBody body) {
        var inventory = body.entity().getInventory();
        if (!inventory.getStack(inventory.selectedSlot).isDamageable()) return inventory.selectedSlot;
        for (int slot = 0; slot < 9; slot++) if (inventory.getStack(slot).isEmpty()) return slot;
        for (int slot = 0; slot < 9; slot++) if (!inventory.getStack(slot).isDamageable()) return slot;
        return inventory.selectedSlot;
    }

    /**
     * Keep the spot mining started from, as a player taps the keys against a water current. Drifting away can take
     * the block out of sight and end the break.
     */
    private void holdPosition() {
        var player = body.entity();
        double dx = anchor.x - player.getX(), dz = anchor.z - player.getZ();
        boolean drifted = dx * dx + dz * dz > 0.15 * 0.15;
        // Afloat under a block it digs above its eyes, it treads water to keep its head up, as a player digs a step out
        // of a flooded pit: one that does nothing sinks, and with its eyes under the dig goes five times slower (F-25c4t).
        // In deep water whatever it digs, as a log of a tree standing in a lake below its eyes: sunk to the bottom, its
        // eyes under, it ran short of breath before the log came away (F-25c4as).
        boolean tread = player.isTouchingWater() && !player.isOnGround() && target.getY() + 0.5 > player.getEyeY()
                || PlayerRuntime.inDeepWater(player);
        // Not where treading gets its head nowhere: rock over the water it is under, and the bottom at its feet. It stands and
        // digs, five times as fast as afloat (F-25c4et).
        if (tread && roofedOnTheBottom(player)) tread = false;
        // Nor at the block its own feet are in: treading lifts it till it has no line to that block, and the break was dropped at each
        // bob, eight in its turn and none got through (F-25c4fv).
        if (tread && target.equals(BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ()))) tread = false;
        if (!drifted && !holding && !tread) return;
        holding = drifted || tread;
        float yaw = drifted ? (float) Math.toDegrees(Math.atan2(-dx, dz)) : player.getYaw();
        body.move(issuedLease, drifted ? 0.5f : 0f, 0, tread, false, yaw);
    }

    /** Its head under, no air over the water straight above it, and ground to stand on within two blocks under its feet. */
    static boolean roofedOnTheBottom(net.minecraft.server.network.ServerPlayerEntity player) {
        if (!player.isSubmergedInWater()) return false;
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos(), roof = feet.up();
        while (roof.getY() < feet.getY() + 4 && !world.getFluidState(roof).isEmpty()) roof = roof.up();
        if (world.getBlockState(roof).getCollisionShape(world, roof).isEmpty()) return false;
        for (int down = 1; down <= 2; down++) {
            BlockPos under = feet.down(down);
            if (world.getBlockState(under).isSideSolidFullSquare(world, under, net.minecraft.util.math.Direction.UP)) return true;
            if (world.getFluidState(under).isEmpty()) return false;
        }
        return false;
    }

    private static int swapDestination(NativePlayerBody body) {
        var inventory = body.entity().getInventory();
        for (int slot = 0; slot < 9; slot++) if (inventory.getStack(slot).isEmpty()) return slot;
        // Otherwise displace whatever is in the last hotbar slot into the tool's old place; not the only water bucket, nor
        // a sword or the only food in its stead (F-25c4fs).
        return dev.kindred.core.survival.ReadySlot.forTool(9, slot -> PortalRunCampaign.onlyWaterAt(body.entity(), slot),
                slot -> inventory.getStack(slot).isIn(net.minecraft.registry.tag.ItemTags.SWORDS), slot -> PortalRunCampaign.onlyFoodAt(body.entity(), slot));
    }

    private boolean intact() { return body.entity().getWorld().isChunkLoaded(target) && body.entity().getWorld().getBlockState(target) == state; }
    /**
     * The target still holds a block, changed by the world rather than broken by this player: no break at the target has
     * been received since the action began, whatever the block was, and its cell is neither empty nor fluid (F-25c4bp).
     */
    private boolean unbroken() {
        var world = body.entity().getWorld();
        if (!world.isChunkLoaded(target)) return false;
        var now = world.getBlockState(target);
        return !now.isAir() && now.getFluidState().isEmpty()
                && body.miningReceipt().filter(r -> r.sequence() > priorReceipt && r.position().equals(target)).isEmpty();
    }
    /**
     * The target was a block that falls (gravel, sand and their kind) and is no longer as it was, with no break of this
     * player's received at it since the action began: it fell from its cell, the world's doing, not this player's
     * (F-25c4bp1).
     */
    private boolean fellFromItsCell() {
        var world = body.entity().getWorld();
        if (!world.isChunkLoaded(target) || !(state.getBlock() instanceof net.minecraft.block.FallingBlock)) return false;
        return world.getBlockState(target) != state
                && body.miningReceipt().filter(r -> r.sequence() > priorReceipt && r.position().equals(target)).isEmpty();
    }
    /**
     * The target is no longer as it was, and this player broke nothing there since the action began, by the body's own note of
     * every break it makes: another took it, a person or a mob (F-22c229). With nothing held gone, nothing is in doubt.
     */
    private boolean takenByAnother() {
        var world = body.entity().getWorld();
        return world.isChunkLoaded(target) && world.getBlockState(target) != state && !body.brokeSince(priorBreaks, target);
    }
    private boolean ownsClaim() { return claim != null && claims.holdsAll(claim, System.currentTimeMillis()); }
    private boolean eligible() {
        return intact() && body.miningEligible(target) && RoamingEdits.breakDenial(body.entity(), target, policy.get(), guarded, underfoot, overLava, carriedBed, building) == null;
    }
    private boolean receipt() {
        return body.miningReceipt().filter(r -> r.sequence() > priorReceipt && r.position().equals(target)
                && r.previousBlockState() == Block.getRawIdFromState(state)).isPresent();
    }
    private Step waiting() { return Step.running(Map.of("phase", phase.name(), "durableAction", phase()), false); }

    /** Moves the breaking on by one tick. */
    @Override
    public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
        if (halted || checkpoint.isPresent()) return Step.blocked("A recorded break never replays a saved attempt", true);
        if (admission == null) {
            issuedLease = lease.get();
            claim = claims.acquire(issuedLease.taskId(), issuedLease.sessionEpoch(), List.of(claimKey), System.currentTimeMillis(), 20_000).orElse(null);
            if (claim == null) return Step.blocked("Another task holds this block", true);
            before = InventoryEvidence.capture(body);
            admission = new ActionAdmission(ActionRecord.prepare(issuedLease.actionId(), issuedLease, "native_break",
                    resource + " at " + target.toShortString()), before.description(), writer, dispatch);
        }
        if (admission.phase() == ActionAdmission.Phase.BLOCKED) {
            unknown = true;
            return Step.blocked("Durable break acknowledgement is uncertain; reconcile", true);
        }
        if (result != null) {
            if (flush != null) {
                if (!flush.isDone()) return waiting();
                if (flush.isCompletedExceptionally()) { unknown = true; return Step.blocked("Break close outcome uncertain", true); }
                return result;
            }
            return switch (admission.phase()) {
                case VERIFIED, FAILED, UNCERTAIN -> result;
                default -> waiting();
            };
        }
        var player = body.entity();
        switch (phase) {
            case PREPARING -> {
                if (admission.phase() != ActionAdmission.Phase.READY) return waiting();
                if (!ownsClaim() || !eligible()) {
                    result = Step.blocked("Break preconditions changed before dispatch; nothing was broken", true);
                    flush = admission.close();
                    return waiting();
                }
                if (admission.take().isEmpty()) return waiting();
                var world = player.getServerWorld();
                for (ItemEntity drop : world.getEntitiesByClass(ItemEntity.class, new Box(target).expand(4.0), d -> true)) {
                    preexistingDrops.add(drop.getUuid());
                }
                phase = toolSlot >= 9 ? Phase.SWAPPING : Phase.MINING;
                if (phase == Phase.SWAPPING && !body.swapSlots(issuedLease, toolSlot, hotbarSlot)) {
                    settle("Tool could not be moved to the hotbar", false);
                    return waiting();
                }
                phase = Phase.MINING;
                anchor = player.getPos();
                body.faceBlock(target);
                boolean started = body.selectHotbar(issuedLease, hotbarSlot) && body.mine(issuedLease, target);
                if (!started) settle("Native break controls denied", false);
                return waiting();
            }
            case MINING -> {
                if (receipt()) {
                    broken = true;
                    body.stopInputs();
                    var world = player.getServerWorld();
                    for (ItemEntity drop : world.getEntitiesByClass(ItemEntity.class, new Box(target).expand(4.0), d -> true)) {
                        if (!preexistingDrops.contains(drop.getUuid())) drops.add(drop.getUuid());
                    }
                    // Its own drops known to the player as a player knows where what it broke fell (F-22c94a).
                    for (UUID own : drops) body.knowOwnDrop(own);
                    phase = collect && !drops.isEmpty() ? Phase.COLLECTING : Phase.DONE;
                    if (phase == Phase.DONE) settle("Native break observed", true);
                    return waiting();
                }
                if (!intact()) {
                    settle("The block changed before an attributable break", false);
                    return waiting();
                }
                if (!body.miningActive(target)) {
                    settle("Mining was interrupted before the block broke", false);
                    return waiting();
                }
                if (!ownsClaim()) settle("Block claim expired", false);
                else holdPosition();
                return Step.running(Map.of("phase", phase.name(), "durableAction", phase(), "ticks", String.valueOf(player.age)), false);
            }
            case COLLECTING -> {
                ItemEntity next = null;
                double nextDistance = Double.MAX_VALUE;
                var world = player.getServerWorld();
                for (UUID id : drops) {
                    if (world.getEntity(id) instanceof ItemEntity drop && drop.isAlive()) {
                        double d = drop.squaredDistanceTo(player);
                        if (d < nextDistance) { nextDistance = d; next = drop; }
                    }
                }
                if (next == null || ++collectTicks > COLLECT_TICKS) {
                    if (next != null) noteUncollected("the bound", null);
                    body.stopInputs();
                    phase = Phase.DONE;
                    settle("Native break observed", true);
                    return waiting();
                }
                double dx = next.getX() - player.getX();
                double dz = next.getZ() - player.getZ();
                // Down its own pillar, the block underfoot just dug out: held still over the column while its drop falls
                // onto it, a player's reach for items a block either side. Chased, the drop still above it as it landed,
                // it jumped, drifted a fifth of a block, and came down on a bottom slab beside its column (F-22c57).
                if (underfoot) {
                    body.stopInputs();
                    return Step.running(Map.of("phase", phase.name(), "collect", String.valueOf(collectTicks)), false);
                }
                if (dx * dx + dz * dz > 0.25 || Math.abs(next.getY() - player.getY()) > 1.2) {
                    float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                    // A drop that fell down a shaft or into a cave is not followed over the edge.
                    if (!new NativeNavigator(world).safeHeading(player, yaw)) {
                        noteUncollected("a heading it would not follow", new NativeNavigator(world).headingRefusal(player, yaw));
                        body.stopInputs();
                        phase = Phase.DONE;
                        settle("Native break observed; the drop fell where it is unsafe to follow", true);
                        return waiting();
                    }
                    boolean jump = player.isOnGround() && (player.horizontalCollision || next.getY() > player.getY() + 0.6);
                    body.move(issuedLease, dx * dx + dz * dz < 1.0 ? 0.4f : 0.9f, 0, jump, false, yaw);
                } else {
                    body.stopInputs();
                }
                return Step.running(Map.of("phase", phase.name(), "collect", String.valueOf(collectTicks)), false);
            }
            default -> {
                return waiting();
            }
        }
    }

    private void settle(String reason, boolean completed) {
        body.stopInputs();
        if (broken || receipt()) {
            int gained = InventoryEvidence.capture(body).itemTotal() - before.itemTotal();
            admission.verify(InventoryEvidence.capture(body).description() + "; broke=" + resource + "; pickedUp=" + gained,
                    "Native survival break with vanilla loot and collision pickup");
            result = completed ? Step.completed(Map.of("broken", resource, "target", target.toShortString(), "pickedUp", String.valueOf(gained)))
                    : Step.blocked(reason + "; the break itself happened", true);
        } else if (before.sameContents(body)) {
            admission.noEffect(before.description() + "; inventory contents unchanged", reason);
            result = Step.blocked(reason + "; nothing was broken", true);
        } else if ((intact() || unbroken()) && before.onlyGained(body)) {
            // The block stands as it was and nothing held is gone: what is new was picked up from the ground by
            // walking over it (a drop a step earlier left a tick behind), not anything this break made.
            // So too where the world changed the block without breaking it: redstone ore that lit up as mining began,
            // dirt grown over with grass once the block over it was cleared. In E-40's iteration 8 (`e40a8-aed3e82`)
            // each of those, met while a drop from the break before was picked up, left a player stopped for
            // reconciliation for the rest of the run, on 20261030 and on 404 (F-25c4bp).
            admission.noEffect(InventoryEvidence.capture(body).description() + "; target not broken, loose items picked up", reason);
            result = Step.blocked(reason + "; nothing was broken", true);
        } else if (fellFromItsCell() && before.onlyGained(body)) {
            // A block that falls, gone from its cell with no break of this player's received there, and nothing held is
            // gone: it fell, as gravel and sand do when what holds them up goes, and what is new was picked up from the
            // ground. In E-40's iteration 24 replica (`e40a24r-83321ac`) on 707, Sol dug down toward lava through a column
            // of gravel over a cave; the gravel it was mining fell before its break landed as it picked up the drop of the
            // break before, and it was stopped for reconciliation for the last 85,000 ticks of its run (F-25c4bp1). Where
            // something held is gone, it still waits for reconciliation.
            admission.noEffect(InventoryEvidence.capture(body).description() + "; target fell from its cell before any break, loose items picked up", reason);
            result = Step.blocked(reason + "; nothing was broken: the block fell from its cell", true);
        } else if (takenByAnother() && before.onlyGained(body) && before.noMoreWorn(body, tool)) {
            // Someone else mined the block as this player picked something up, most often that block's own drop: nothing it held is gone, and it
            // broke nothing there. Wear on its tool counts as something gone: a break wears it, and this one it did not make. Held, it was out of the game for good, with no one to sort it out (F-22c229).
            String said = "nothing was broken: another took the block";
            KindredMod.LOGGER.info("F-22c229: {} break at {}: {}, now {}, loose items picked up", body.entity().getName().getString(), target.toShortString(), said,
                    Registries.BLOCK.getId(body.entity().getWorld().getBlockState(target).getBlock()));
            admission.noEffect(InventoryEvidence.capture(body).description() + "; target taken by another before any break of its own, loose items picked up", reason);
            result = Step.blocked(reason + "; " + said, true);
        } else {
            unknown = true;
            admission.uncertain(reason + "; inventory changed without an attributable break");
            result = Step.blocked("Native break outcome requires reconciliation (" + reason + "; inventory changed without an attributable break)", true);
        }
    }

    /**
     * What a break came to, from what can be seen, for a restart's settle (F-31g1, F-25c6c's per-action rule): with the
     * inventory's fingerprint exactly as before it, not done if {@code block} still stands at {@code target} and done if
     * it is gone; else held for an operator. The rule is {@code ActionSettlement.breakRule}, unchanged from F-31g1. It reads
     * only the fingerprint: a live break's close keeps its own receipt-based settle above.
     */
    static Settled settleFromEvidence(Before before, InventoryEvidence after, net.minecraft.server.world.ServerWorld world, BlockPos target, String block) {
        boolean present = Registries.BLOCK.getId(world.getBlockState(target).getBlock()).toString().equals(block);
        return switch (dev.kindred.core.ActionSettlement.breakRule(present, before.fingerprint(), after.description())) {
            case DONE -> Settled.DONE;
            case NOT_DONE -> Settled.NOT_DONE;
            case AMBIGUOUS -> Settled.HELD;
        };
    }

    /** One of a break's own drops still lying as its collection ended, as the diagnostic line gives it (F-22c64). */
    record LeftDrop(double x, double y, double z, int age, int pickupDelay, double vx, double vy, double vz) {}

    /**
     * Its own drops still alive and uncollected as a collection ends, said in one line with why it ended; nothing when
     * every one was picked up or is gone. Diagnostics only (F-22c64): what the break does and returns is unchanged.
     */
    private void noteUncollected(String arm, String refusal) {
        var player = body.entity();
        if (player == null) return;
        var world = player.getServerWorld();
        var left = new java.util.ArrayList<LeftDrop>();
        for (UUID id : drops) {
            if (world.getEntity(id) instanceof ItemEntity drop && drop.isAlive()) {
                var saved = new net.minecraft.nbt.NbtCompound();
                drop.writeNbt(saved);
                var v = drop.getVelocity();
                left.add(new LeftDrop(drop.getX(), drop.getY(), drop.getZ(), drop.getItemAge(), saved.getShort("PickupDelay"), v.x, v.y, v.z));
            }
        }
        if (left.isEmpty()) return;
        KindredMod.LOGGER.info(uncollectedLine(player.getGameProfile().getName(), target.toShortString(), arm, collectTicks, left,
                player.getX(), player.getY(), player.getZ(), player.getYaw(), refusal));
    }

    /**
     * The line for a collection that ended with drops of its own uncollected (F-22c64): why it ended (the bound, a
     * heading it would not follow, or its authority ending), how long it had collected, each such drop's place, age,
     * pickup delay and velocity, and where the body stood and faced, with the heading's refusal when that was why.
     */
    static String uncollectedLine(String name, String target, String arm, int collectTicks, List<LeftDrop> left,
                                  double x, double y, double z, float yaw, String refusal) {
        var drops = left.stream().map(d -> String.format(java.util.Locale.ROOT, "%.2f, %.2f, %.2f age %d delay %d moving %.3f, %.3f, %.3f",
                d.x(), d.y(), d.z(), d.age(), d.pickupDelay(), d.vx(), d.vy(), d.vz())).toList();
        return String.format(java.util.Locale.ROOT, "%s break at %s: its collection ended (%s) after %d ticks, its own drops uncollected: %s; the body at %.2f, %.2f, %.2f facing %.0f%s",
                name, target, arm, collectTicks, drops, x, y, z, yaw, refusal == null ? "" : "; the heading refused: " + refusal);
    }

    @Override boolean permits(NativePlayerBody.Intent intent, BlockPos requested) {
        if (halted || admission == null || admission.phase() != ActionAdmission.Phase.ISSUED || !ownsClaim()) return false;
        return switch (intent) {
            case SWAP -> phase == Phase.SWAPPING;
            case SELECT_SLOT -> phase == Phase.MINING;
            case MINE -> phase == Phase.MINING && target.equals(requested) && eligible()
                    && body.entity().getInventory().selectedSlot == hotbarSlot;
            case MOVE -> phase == Phase.COLLECTING || phase == Phase.MINING;
            default -> false;
        };
    }
    @Override boolean uncertain() { return unknown; }
    @Override ActionRecord snapshot() { return admission == null ? null : admission.snapshot(); }
    @Override String phase() { return admission == null ? "NOT_PREPARED" : admission.phase().name(); }
    @Override CompletableFuture<ActionRecord> close() {
        halted = true;
        body.stopInputs();
        if (flush != null) { if (claim != null) claims.release(claim); return flush; }
        if (admission != null && admission.phase() == ActionAdmission.Phase.ISSUED && result == null) {
            if (phase == Phase.COLLECTING) noteUncollected("authority ended", null);
            settle("Authority ended", false);
        }
        flush = admission == null ? CompletableFuture.completedFuture(null) : admission.close();
        if (claim != null) claims.release(claim);
        return flush;
    }
    @Override public void halt() { close(); }
    @Override public boolean settled() { return true; }
}
