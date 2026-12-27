package dev.kindred.fabric;

import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * For fixtures (F-31m): a fault thrown inside a place or a craft step, just after the world changed and before the action
 * noted anything. Nothing is staged unless a fixture asks; a staged fault is thrown once, for one player.
 */
final class TurnFaultStage {
    private static final java.util.Set<UUID> afterEffect = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private TurnFaultStage() { }

    /** For fixtures: the next place or craft step of {@code player} throws just after its effect. */
    static void afterEffectForFixtures(UUID player) { afterEffect.add(player); }

    /** Whether a fault staged for {@code player} is still waiting to be thrown. */
    static boolean pendingForFixtures(UUID player) { return afterEffect.contains(player); }

    static void afterEffect(ServerPlayerEntity player) {
        if (afterEffect.isEmpty() || player == null || !afterEffect.remove(player.getUuid())) return;
        throw new IllegalStateException("F-31m staged fault inside the step, after its effect");
    }
}
