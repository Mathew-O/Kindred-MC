package dev.kindred.fabric;

import dev.kindred.core.ActionLease;
import dev.kindred.core.Checkpoint;
import dev.kindred.core.SkillBody;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * In plain terms: an AI player taking the last step into a portal: from beside it straight into the portal
 * itself, walking or hopping as a human does. It ends once the player has gone through, or gives up after a
 * few seconds.
 *
 * Technical: The last step into a portal (E-39a): from the frame ring of an End portal, or beside one,
 * straight into the portal's own block, as a player steps or jumps in. A walk's route never goes there, since
 * an End portal's blocks have no floor under them; this step goes nowhere else: it is refused unless the
 * target is a portal block a few blocks off, and it ends when the player has gone through or after a few
 * seconds.
 *
 * <p>With a side to lean to (F-25c6k3m), the player already in the portal block shifts to that side of it and stays in it:
 * a portal's sheet has an outline, so from its middle nothing past it can be aimed at, a human's crosshair included; off
 * the sheet, the wall on that side can be dug.
 *
 * <p>Within (F-25c6n26), the player already in a Nether portal goes to the middle of another cell of it on its level, slowly
 * and never off the portal's own line: lava may lie along both sides of it. Or, from the stand right before that cell, level
 * with it or a step up, in to its middle as slowly, lava beside it (F-25c6n22).
 */
final class NativeStepInSkill implements SkillBody {
    private static final int MAX_TICKS = 100;

    private final NativePlayerBody body;
    private final Supplier<ActionLease> lease;
    private final BlockPos target;
    private final String world;
    private final Direction lean;
    private final boolean within;
    private final BlockPos from;
    /** How far off the block's middle a lean goes: past the sheet (an eighth to each side), against a wall beside it. */
    static final double LEAN = 0.2;
    private int ticks;

    /** A step into the portal block at the target, refused unless it is a portal within a step's reach. */
    NativeStepInSkill(NativePlayerBody body, Supplier<ActionLease> lease, BlockPos target, Direction lean, boolean within) {
        this.lean = lean;
        this.within = within;
        this.body = body;
        this.lease = lease;
        this.target = target.toImmutable();
        var player = body.entity();
        var state = player.getServerWorld().getBlockState(target);
        if (!state.isOf(Blocks.END_PORTAL) && !state.isOf(Blocks.NETHER_PORTAL)) throw new IllegalArgumentException("Not a portal block");
        if (player.getPos().distanceTo(net.minecraft.util.math.Vec3d.ofCenter(target)) > 4.5) throw new IllegalArgumentException("The portal is out of a step's reach");
        if (lean != null && (!state.isOf(Blocks.NETHER_PORTAL) || lean.getAxis().isVertical() || !player.getBlockPos().equals(target))) {
            throw new IllegalArgumentException("Only in the portal block it stands in, to a side");
        }
        if (within && (lean != null || !state.isOf(Blocks.NETHER_PORTAL))) throw new IllegalArgumentException("Only to a cell of a Nether portal");
        if (within && (player.getBlockY() != target.getY()
                || !player.getServerWorld().getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL)) && !before(player.getBlockPos())) {
            throw new IllegalArgumentException("Only from one cell of a Nether portal to another on its level, or from right before it");
        }
        this.from = player.getBlockPos().toImmutable();
        this.world = player.getWorld().getRegistryKey().getValue().toString();
    }

    /** Moves the step on by one tick. */
    @Override
    public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
        var player = body.entity();
        if (!player.getWorld().getRegistryKey().getValue().toString().equals(world) || player.isRemoved()) {
            body.stopInputs();
            return Step.completed(Map.of("through", "true"));
        }
        if (lean != null) return lean(player);
        if (within) return within(player);
        if (++ticks > MAX_TICKS) {
            body.stopInputs();
            return Step.blocked("Did not go through the portal", true);
        }
        double dx = target.getX() + 0.5 - player.getX(), dz = target.getZ() + 0.5 - player.getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        boolean close = Math.hypot(dx, dz) < 0.3;
        // Onto the frame ring with a jump where it stands higher than a step; once over the portal, stand and fall in.
        boolean jump = player.isOnGround() && player.horizontalCollision;
        if (!body.move(lease.get(), close ? 0 : 0.6f, 0, jump, false, yaw)) {
            body.stopInputs();
            return Step.blocked("Movement authority denied", true);
        }
        return Step.running(Map.of("distance", String.format(java.util.Locale.ROOT, "%.1f", Math.hypot(dx, dz))), true);
    }

    private Step lean(net.minecraft.server.network.ServerPlayerEntity player) {
        double off = (player.getX() - target.getX() - 0.5) * lean.getOffsetX() + (player.getZ() - target.getZ() - 0.5) * lean.getOffsetZ();
        if (off >= LEAN - 0.04) {
            body.stopInputs();
            return Step.completed(Map.of("off", String.format(java.util.Locale.ROOT, "%.2f", off)));
        }
        if (++ticks > 40 || !player.getBlockPos().equals(target)) {
            body.stopInputs();
            return Step.blocked("Did not get to the side of the portal", true);
        }
        // Slowly, so it stops there with no wall to stop it.
        if (!body.move(lease.get(), 0.2f, 0, false, false, lean.asRotation())) {
            body.stopInputs();
            return Step.blocked("Movement authority denied", true);
        }
        return Step.running(Map.of("off", String.format(java.util.Locale.ROOT, "%.2f", off)), true);
    }

    /** Whether {@code feet} is the cell right before the target, level with it or a step up. */
    private boolean before(BlockPos feet) {
        int up = feet.getY() - target.getY();
        return (up == 0 || up == 1) && Math.abs(feet.getX() - target.getX()) + Math.abs(feet.getZ() - target.getZ()) == 1;
    }

    private Step within(net.minecraft.server.network.ServerPlayerEntity player) {
        double dx = target.getX() + 0.5 - player.getX(), dz = target.getZ() + 0.5 - player.getZ(), off = Math.hypot(dx, dz);
        if (off < 0.15) {
            body.stopInputs();
            return Step.completed(Map.of("off", String.format(java.util.Locale.ROOT, "%.2f", off)));
        }
        if (++ticks > MAX_TICKS || !player.getBlockPos().equals(from) && !player.getServerWorld().getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL)) {
            body.stopInputs();
            return Step.blocked("Did not get to the portal's other cell", true);
        }
        if (!body.move(lease.get(), 0.2f, 0, false, false, (float) Math.toDegrees(Math.atan2(-dx, dz)))) {
            body.stopInputs();
            return Step.blocked("Movement authority denied", true);
        }
        return Step.running(Map.of("off", String.format(java.util.Locale.ROOT, "%.2f", off)), true);
    }

    @Override public void halt() { body.stopInputs(); }
    @Override public boolean settled() { return true; }
}
