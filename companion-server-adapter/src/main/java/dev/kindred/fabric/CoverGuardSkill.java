package dev.kindred.fabric;

import dev.kindred.core.ActionLease;
import dev.kindred.core.Checkpoint;
import dev.kindred.core.SkillBody;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player badly hurt, waiting behind its cover from a blaze, holds its shield up as it waits, toward where it last saw
 * the blaze; it turns to the blaze the moment it sees it.
 *
 * Technical: F-25c6i3k. Out of its target's sight for some sixty ticks a blaze forgets it and drifts. Drifted into sight within reach it
 * notices the player again after a few ticks, and strikes in that same tick: 2 to 16 ticks from sight to blow in nine plays, where a shield
 * guards only five ticks after it goes up. So it is up before. The wait ends at its seconds, once a blow is caught (the campaign then has it
 * strike back, a recorded fight), or with a second blaze in sight. What it does not see it does not know: it faces where the campaign last
 * saw the blaze.
 */
final class CoverGuardSkill implements SkillBody {
    /** How near a blaze strikes: its two blocks, and a little for its next step. */
    static final double UPON = 2.4;
    /** What a shield has left at least: three blows or shots. */
    static final int SHIELD_LEFT = 18;

    private final NativePlayerBody body;
    private final Supplier<ActionLease> lease;
    private final int seconds;
    private final Vec3d lastSeen;
    private int ticks, seenTicks, wear = -1;

    CoverGuardSkill(NativePlayerBody body, Supplier<ActionLease> lease, int seconds, Vec3d lastSeen) {
        this.body = body;
        this.lease = lease;
        this.seconds = seconds;
        this.lastSeen = lastSeen;
    }

    /** Whether the shield in its off hand is of use now. */
    static boolean serves(ServerPlayerEntity player) {
        var shield = player.getOffHandStack();
        return shield.isOf(Items.SHIELD) && !player.getItemCooldownManager().isCoolingDown(Items.SHIELD) && shield.getMaxDamage() - shield.getDamage() > SHIELD_LEFT;
    }

    /** The blazes it sees, the nearest first. */
    static List<BlazeEntity> seen(ServerPlayerEntity player) {
        double range = dev.kindred.core.route.Sight.HORIZONTAL_RADIUS;
        return player.getServerWorld().getEntitiesByClass(BlazeEntity.class, player.getBoundingBox().expand(range, range / 2, range),
                blaze -> blaze.isAlive() && player.canSee(blaze)).stream().sorted(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).toList();
    }

    /** The one blaze it sees, within a blow of it; null with none, further off, or a second in sight. */
    static BlazeEntity loneUpon(ServerPlayerEntity player) {
        var seen = seen(player);
        return seen.size() == 1 && player.distanceTo(seen.getFirst()) <= UPON ? seen.getFirst() : null;
    }

    static float toward(ServerPlayerEntity player, Vec3d at) {
        return (float) Math.toDegrees(Math.atan2(-(at.x - player.getX()), at.z - player.getZ()));
    }

    @Override
    public Step tick(Map<String, String> arguments, Optional<Checkpoint> resumeFrom, boolean freshStart) {
        var player = body.entity();
        if (player == null || !player.isAlive()) return Step.blocked("No body to guard", true);
        var seen = seen(player);
        var blaze = seen.isEmpty() ? null : seen.getFirst();
        int worn = player.getOffHandStack().isOf(Items.SHIELD) ? player.getOffHandStack().getDamage() : -1;
        boolean caught = wear >= 0 && worn > wear && player.getAttacker() instanceof BlazeEntity by && player.distanceTo(by) <= UPON + 1;
        if (caught) {
            KindredMod.LOGGER.info("F-25c6i3k: {} catches a blaze's blow on the shield it held up behind its cover: it faced {}, the blow came from {}, {} ticks after it came in sight ({} health)",
                    player.getName().getString(), way(player.getYaw()), way(toward(player, player.getAttacker().getPos())), seenTicks, String.format(Locale.ROOT, "%.1f", player.getHealth()));
            return ended("caught", "true");
        }
        wear = worn;
        if (seen.size() > 1) return ended("secondBlaze", "true");
        seenTicks = blaze == null ? 0 : seenTicks + 1;
        body.move(lease.get(), 0, 0, false, false, toward(player, blaze == null ? lastSeen : blaze.getPos()));
        if (!player.isUsingItem() && serves(player)) body.block(lease.get(), true);
        return ++ticks >= seconds * 20 ? ended("elapsedTicks", String.valueOf(ticks)) : Step.running(Map.of("elapsedTicks", String.valueOf(ticks)), true);
    }

    /** Over, the shield let go: a body with its shield up is not at rest, and the wait would never close, the player stood there for good. */
    private Step ended(String how, String value) {
        body.stopInputs();
        return Step.completed(Map.of(how, value));
    }

    /** A yaw as one of the eight ways of the compass. */
    static String way(float yaw) {
        return List.of("south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast").get(MathHelper.floorMod(Math.round(yaw / 45), 8));
    }

    @Override public void halt() { body.stopInputs(); }
    @Override public boolean settled() { return true; }
}
