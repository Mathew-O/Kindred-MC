package dev.kindred.core.team;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * In plain terms: what one teammate found and the others may go and see for themselves, one place a world: the latest
 * word, who gave it, and when. Kept in memory only; nothing here is saved.
 *
 * Technical: F-25c4dy. The team's note of one kind of place (a lit portal), per world, held by the runtime and read by
 * exactly the teammates it tells. A place is named by a key the caller gives it (a block's packed position), so a
 * drop is matched to the place it is about: the finder's own word that its place is gone, or a teammate's that it went
 * there and found it gone, drops the note only while the note is still of that place, never a newer word of another.
 * No Minecraft types: the place itself is the caller's.
 */
public final class TeamNotes<P> {
    /** One world's note: the place, its key, who found it (by id and name), and the tick it was given. */
    public record Note<P>(P place, long key, UUID by, String byName, long tick) {
        public Note {
            Objects.requireNonNull(place);
            Objects.requireNonNull(by);
            byName = byName == null ? "" : byName;
        }
    }

    private final Map<String, Note<P>> notes = new HashMap<>();

    /** The latest note of {@code world}, if any. */
    public Optional<Note<P>> get(String world) { return Optional.ofNullable(notes.get(world)); }

    /** Writes a note of {@code world}; false, and the note unchanged, when it is already of the same place. */
    public boolean put(String world, P place, long key, UUID by, String byName, long tick) {
        var now = notes.get(world);
        if (now != null && now.key() == key) return false;
        notes.put(world, new Note<>(place, key, by, byName, tick));
        return true;
    }

    /** Drops {@code world}'s note when it is still of the place {@code key}; false otherwise (none, or a newer place). */
    public boolean drop(String world, long key) {
        var now = notes.get(world);
        if (now == null || now.key() != key) return false;
        notes.remove(world);
        return true;
    }

    /** As {@link #drop}, only when {@code by} gave the note: the finder's own word that its place is gone. */
    public boolean dropOwn(String world, long key, UUID by) {
        var now = notes.get(world);
        if (now == null || now.key() != key || !now.by().equals(by)) return false;
        notes.remove(world);
        return true;
    }
}
