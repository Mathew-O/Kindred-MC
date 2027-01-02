package dev.kindred.core.experience;

import dev.kindred.core.VanillaIds;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * In plain terms: gives each player in a recording a stand-in such as {@code a1}, so that the record never says who it
 * was. The stand-ins are forgotten when the run ends, and a later run's {@code a1} is someone else.
 *
 * Technical: the one source of actor ids. The id and the name given here stay in memory: neither is written, and the
 * names are kept so that an event holding one as a code word is refused ({@link #mentions}). Names of the game's own
 * registries ({@code minecraft:stone}) are left alone, for a player may be called Stone. Use one for each episode.
 */
public final class Pseudonyms {
    /** An actor's stand-in for one episode, obtained from {@link #actor} alone. */
    public static final class Actor {
        private final String id;

        private Actor(String id) { this.id = id; }

        public String id() { return id; }

        @Override public String toString() { return id; }
    }

    static final Pattern ACTOR = Pattern.compile("a[1-9][0-9]{0,5}");
    private final Map<UUID, Actor> actors = new HashMap<>();
    private volatile Set<String> names = Set.of();

    /** The stand-in of the player with this id, the same each time in this episode; its name is one never to be written. */
    public synchronized Actor actor(UUID identity, String name) {
        protect(name);
        return actors.computeIfAbsent(Objects.requireNonNull(identity), ignored -> new Actor("a" + (actors.size() + 1)));
    }

    /** A name never to be written, of a person who is no actor here. */
    public synchronized void protect(String name) {
        if (name == null || name.isBlank()) return;
        String lower = name.strip().toLowerCase(Locale.ROOT);
        if (names.contains(lower)) return;
        var more = new HashSet<>(names);
        more.add(lower);
        names = Set.copyOf(more);
    }

    /** Whether a code word holds a protected name, whole or between underscores, colons, dots or slashes. */
    boolean mentions(String token) {
        if (token == null || token.startsWith(VanillaIds.NAMESPACE)) return false;
        for (String name : names) {
            for (int at = token.indexOf(name); at >= 0; at = token.indexOf(name, at + 1)) {
                int end = at + name.length();
                if ((at == 0 || !Character.isLetterOrDigit(token.charAt(at - 1)))
                        && (end == token.length() || !Character.isLetterOrDigit(token.charAt(end)))) return true;
            }
        }
        return false;
    }
}
