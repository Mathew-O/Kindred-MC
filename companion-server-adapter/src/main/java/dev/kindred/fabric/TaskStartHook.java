package dev.kindred.fabric;

import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Test-only: a fixture told each goal task as it starts, by player and label (F-25c6i3f's fixture times its staging by
 * it). Unset in production: {@link #fire} then does nothing, and nothing the runtime does depends on it either way.
 */
final class TaskStartHook {
    private TaskStartHook() { }

    /** Tells {@code hook}, if set, that {@code task} started for {@code id}; nothing else. */
    static void fire(BiConsumer<UUID, String> hook, UUID id, PortalRunCampaign.Task task) {
        if (hook != null && task != null) hook.accept(id, task.label());
    }
}
