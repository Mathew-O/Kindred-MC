package dev.kindred.fabric;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.AbstractPiglinEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.mob.ShulkerEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.ZoglinEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Which mobs the survival rules count as a threat, one list for all of them (F-25c6i).
 *
 * <p>Before, each rule searched {@link HostileEntity} only, and a hoglin, a magma cube or slime, a ghast, a shulker and a
 * phantom are none: in the vanilla classes they are {@code Monster}s of other kinds. In e40c6 on 202 Sol, at three health
 * with a hoglin three blocks off, "mobs within 8 none": the break-off of a fight below six health could not see it as
 * all but finished or the player as cornered, while the hoglin step gave the fight straight back, 26 times in two seconds
 * until it killed the player. Every rule now reads this one list, so no rule sees a mob that another misses.
 *
 * <p>Kinds:
 * <ul>
 *   <li>{@link #melee}: on foot, striking in reach. Today's (a hostile mob, not a creeper, not a shooter), and a hoglin, a
 *       slime and a magma cube.</li>
 *   <li>{@link #ranged}: today's ({@link RangedAttackMob}), and a ghast and a shulker.</li>
 *   <li>{@link #airborne}: a phantom, in neither list: it is not backed off from, and does not corner a player.</li>
 * </ul>
 * A creeper and the ender dragon keep their own rules. A blaze, a piglin and a drowned keep today's kinds (a blaze on foot,
 * a piglin and a drowned shooters); seen already, they are not this change's.
 */
final class Threats {
    private Threats() {
    }

    /** A mob the survival rules count at all: a hostile mob, or a hoglin, slime, magma cube, ghast, shulker or phantom. */
    static boolean counted(Entity e) {
        return e instanceof HostileEntity || e instanceof HoglinEntity || e instanceof SlimeEntity || e instanceof GhastEntity
                || e instanceof ShulkerEntity || e instanceof PhantomEntity;
    }

    /**
     * The nearest counted mob the player sees within {@code within} blocks, or null (F-25c6y): a neutral one (an enderman, a
     * zombified piglin, a piglin) only when its target is the player. What a drop, a walk to a drop and the weapon's
     * holding are judged by: e40c11's magma cube deaths on 20261030 came with surplus dropped and drops walked to beside it,
     * read by {@code threats()}, which wants the mob after the player and reads nothing below six health.
     */
    static MobEntity closeBy(ServerPlayerEntity player, double within) {
        double most = within * within;
        MobEntity nearest = null;
        for (MobEntity mob : in(player.getWorld(), player.getBoundingBox().expand(within, 4, within), mob -> mob.isAlive()
                && player.squaredDistanceTo(mob) <= most
                && (!(mob instanceof Angerable || mob instanceof AbstractPiglinEntity) || mob.getTarget() == player)
                && player.canSee(mob))) {
            if (nearest == null || player.squaredDistanceTo(mob) < player.squaredDistanceTo(nearest)) nearest = mob;
        }
        return nearest;
    }

    /** Shoots from range: as before, and a ghast and a shulker. */
    static boolean ranged(Entity e) {
        return e instanceof RangedAttackMob || e instanceof GhastEntity || e instanceof ShulkerEntity;
    }

    /** Strikes from the air: a phantom. Neither melee nor ranged. */
    static boolean airborne(Entity e) {
        return e instanceof PhantomEntity;
    }

    /** On foot and striking in reach: counted, and not a creeper, a shooter or a flier. */
    static boolean melee(Entity e) {
        return counted(e) && !(e instanceof CreeperEntity) && !ranged(e) && !airborne(e);
    }

    /** Within a sword's reach of a player on the ground once close: not a ghast or a phantom, which keep to the air. */
    static boolean reachable(Entity e) {
        return !(e instanceof GhastEntity) && !airborne(e);
    }

    /** A hoglin or a zoglin: it tosses a player, so it is got out of the reach of rather than backed off from (E-07e). */
    static boolean tosses(Entity e) {
        return e instanceof HoglinEntity || e instanceof ZoglinEntity;
    }

    /**
     * The counted mobs in the box that pass the test. When the search is for a player's rule ({@code seer} and {@code rule}
     * given) and finds a mob a {@link HostileEntity} search would have missed, it says so: one line per rule a spell.
     */
    static List<MobEntity> in(World world, Box box, Predicate<MobEntity> test, ServerPlayerEntity seer, String rule) {
        List<MobEntity> found = world.getEntitiesByClass(MobEntity.class, box, mob -> counted(mob) && test.test(mob));
        if (seer != null && rule != null) {
            for (MobEntity mob : found) {
                if (!(mob instanceof HostileEntity)) {
                    note(seer, rule, mob, world.getTime());
                    break;
                }
            }
        }
        return found;
    }

    /** {@link #in}, for a search no player's rule is named for: no line. */
    static List<MobEntity> in(World world, Box box, Predicate<MobEntity> test) {
        return in(world, box, test, null, null);
    }

    /** A gap this long since a rule last saw such a mob ends its spell; the next sighting is a new line. */
    static final long SPELL_GAP = 600;
    private static final Map<UUID, Map<String, Long>> SEEN = new HashMap<>();

    private static void note(ServerPlayerEntity seer, String rule, MobEntity mob, long now) {
        var rules = SEEN.computeIfAbsent(seer.getUuid(), id -> new HashMap<>());
        Long last = rules.put(rule, now);
        if (last != null && now - last <= SPELL_GAP && now >= last) return;
        KindredMod.LOGGER.info("{} F-25c6i: {} sees {} {} off", seer.getName().getString(), rule,
                net.minecraft.registry.Registries.ENTITY_TYPE.getId(mob.getType()).getPath(),
                String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(seer.squaredDistanceTo(mob))));
    }
}
