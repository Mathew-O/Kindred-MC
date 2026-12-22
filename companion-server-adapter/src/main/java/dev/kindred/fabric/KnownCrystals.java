package dev.kindred.fabric;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * In plain terms: the End crystals a player has seen this visit to the End, and where (F-22c135k1). One it saw stays
 * known until it sees the crystal's place empty; all are forgotten when it leaves the End or dies.
 *
 * Technical: keyed by the crystal's uuid, at most {@link #MAX} (the eldest seen dropped first; the End has ten). No
 * Minecraft types, for its JUnit. {@link EndFightLeg} is its one writer and its decisions' one source.
 */
final class KnownCrystals {
    /** At most this many known at once: the main island has ten pillars. */
    static final int MAX = 32;

    /** Where a crystal was seen: its feet, as the entity's position. */
    record Place(double x, double y, double z) {}

    private final LinkedHashMap<UUID, Place> known = new LinkedHashMap<>();

    /** Seen now at {@code at}: known, or its place brought up to date. */
    void seen(UUID id, Place at) {
        known.remove(id);
        known.put(id, at);
        while (known.size() > MAX) known.remove(known.keySet().iterator().next());
    }

    /** Its place seen with no crystal there: forgotten. True if it was known. */
    boolean seenEmpty(UUID id) {
        return known.remove(id) != null;
    }

    /** Out of the End, or dead: all forgotten. */
    void clear() {
        known.clear();
    }

    boolean knows(UUID id) {
        return known.containsKey(id);
    }

    int size() {
        return known.size();
    }

    /** The crystals known, eldest seen first. */
    Map<UUID, Place> known() {
        return Collections.unmodifiableMap(known);
    }
}
