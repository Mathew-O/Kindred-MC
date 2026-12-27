package dev.kindred.fabric;

import dev.kindred.core.survival.MobSightings;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Locale;

/**
 * In plain terms: log lines for the errand "hurt and out of food" (F-25c4ey1): when each hostile mob first came into the player's
 * sight and how far off, how long after that it first hurt the player, and how the errand ended.
 *
 * <p>Technical: log only, read by no rule. On e40c14 18 of the 23 deaths on that errand had a mob, a median of 53 ticks from the
 * player's first step against it to its death; nothing said how long the mob had been in sight. It looks every {@link #LOOK} ticks
 * while the errand is on, and for {@link #APART} ticks after the errand last gave a step, so a fight in between is part of it.
 */
final class ErrandLookout {
    static final int LOOK = 10, APART = 1200;
    /** How far off a mob in sight is looked for: past the range of any that hunts by day on foot, and of a skeleton's bow. */
    static final double SIGHT = 32;

    private MobSightings on;
    private long began, given = Long.MIN_VALUE / 2;
    private int food;
    private String name = "", step = "";

    /** The errand gives {@code label} as its step at {@code tick}: it begins, or goes on. */
    void given(ServerPlayerEntity player, String label, long tick) {
        given = tick;
        name = player.getName().getString();
        step = label;
        if (on != null) return;
        on = new MobSightings();
        began = tick;
        food = player.getHungerManager().getFoodLevel();
    }

    /** Once a tick; {@code progress} is what the player is about now, for how the errand ended. */
    void tick(ServerPlayerEntity player, long tick, String progress) {
        if (on == null || !player.isAlive()) return;
        int now = player.getHungerManager().getFoodLevel();
        if (now > food) {
            ended("ate", tick);
            return;
        }
        food = now;
        if (tick - given > APART) {
            ended("went on to " + progress, tick);
            return;
        }
        if (tick % LOOK != 0) return;
        for (MobEntity mob : Threats.in(player.getServerWorld(), player.getBoundingBox().expand(SIGHT), m -> m.isAlive() && player.canSee(m))) {
            double off = player.distanceTo(mob);
            if (on.looks(mob.getUuid(), off, tick)) KindredMod.LOGGER.info("{} on its errand for food first sees a {}, {} off, {}; health {}, food {}; {} (F-25c4ey1)",
                    name, kind(mob), one(off), mob.getTarget() == player ? "after it" : "not after it", one(player.getHealth()), now, step);
        }
    }

    /** {@code source} hurt the player at {@code tick}. */
    void struck(ServerPlayerEntity player, net.minecraft.entity.damage.DamageSource source, long tick) {
        if (on == null || !(source.getAttacker() instanceof MobEntity mob)) return;
        on.strikes(mob.getUuid(), tick).ifPresent(blow -> KindredMod.LOGGER.info("{} on its errand for food first hurt by a {}, {}; health {} (F-25c4ey1)",
                name, kind(mob), blow.since() < 0 ? "never seen" : blow.since() + " ticks after it was first seen, " + one(blow.lastOff()) + " off at the last look",
                one(player.getHealth())));
    }

    void died(long tick) { if (on != null) ended("died", tick); }

    private void ended(String how, long tick) {
        KindredMod.LOGGER.info("{} ends its errand for food after {} ticks: {}; mobs seen {}, hurt by {} (F-25c4ey1)", name, tick - began, how, on.seen(), on.struckBy());
        on = null;
    }

    private static String kind(MobEntity mob) { return Registries.ENTITY_TYPE.getId(mob.getType()).getPath(); }

    private static String one(double value) { return String.format(Locale.ROOT, "%.1f", value); }
}
