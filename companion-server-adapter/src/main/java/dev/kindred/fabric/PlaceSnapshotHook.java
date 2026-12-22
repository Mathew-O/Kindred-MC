package dev.kindred.fabric;

import java.util.function.Consumer;

/**
 * Test-only: a fixture told the moment a placement has taken its inventory snapshot, before the placement is admitted
 * (F-25c6i3g's and F-25c4eg's fixtures time one pickup into that window by it; F-25c4eg's bed too). Unset in production: {@link #fire} then does nothing,
 * and nothing the placement does depends on it either way.
 */
final class PlaceSnapshotHook {
    private PlaceSnapshotHook() { }

    /** Tells {@code hook}, if set, which player's placement took its snapshot; nothing else. */
    static <P> void fire(Consumer<P> hook, P player) {
        if (hook != null && player != null) hook.accept(player);
    }
}
