package dev.kindred.core.experience;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: a small bundle of named facts, such as the player's health and what it can see, fixed once made.
 *
 * Technical: an immutable, bounded tree of numbers, booleans, code words, lists and further facts. A fact that was looked
 * for and not known is put as unknown and written as null; one never looked for is left out. No Minecraft object and no
 * free text can be put in one.
 */
public final class Facts {
    /** The most values in one bundle, those inside its lists and bundles counted; and how deep they go. */
    public static final int MAX_VALUES = 128, MAX_DEPTH = 4;
    /** Names never used for a fact: who someone is, what was said, and what only the world knows. */
    static final Set<String> RESERVED = Set.of("uuid", "name", "player_name", "display_name", "username", "chat", "message",
            "password", "secret", "credential", "api_key", "seed", "world_seed", "privileged");

    private final Map<String, Object> values;
    private final int size, depth;

    private Facts(Map<String, Object> values, int size, int depth) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
        this.size = size;
        this.depth = depth;
    }

    public static Builder builder() { return new Builder(); }

    /** A word from outside, such as a mod's id for a place, if it is a code word; null, for unknown, if it is not. */
    public static String codeWord(String word) { return Tokens.isToken(word) ? word : null; }

    /** The facts by name: {@link Long}, {@link Double}, {@link Boolean}, {@link String}, {@link List}, {@link Facts} or null. */
    Map<String, Object> values() { return values; }

    /** Collects facts one by one; not for use by two threads. */
    public static final class Builder {
        private final Map<String, Object> values = new LinkedHashMap<>();
        private int size, depth = 1;

        private Builder() { }

        private Builder add(String key, Object value, int added, int below) {
            Tokens.token("A fact's name", key);
            if (RESERVED.contains(key)) throw new IllegalArgumentException("A fact may not be called " + key);
            if (values.containsKey(key)) throw new IllegalArgumentException("The fact " + key + " was given twice");
            if (size + added > MAX_VALUES) throw new IllegalArgumentException("More than " + MAX_VALUES + " values in one bundle of facts");
            if (1 + below > MAX_DEPTH) throw new IllegalArgumentException("Facts nested more than " + MAX_DEPTH + " deep");
            size += added;
            depth = Math.max(depth, 1 + below);
            values.put(key, value);
            return this;
        }

        public Builder put(String key, long value) { return add(key, value, 1, 0); }

        /** A number that is not one (NaN, an infinity) is written as unknown. */
        public Builder put(String key, double value) { return add(key, Double.isFinite(value) ? value : null, 1, 0); }

        public Builder put(String key, boolean value) { return add(key, value, 1, 0); }

        /** A code word, such as {@code minecraft:stone_sword}; null is written as unknown. */
        public Builder token(String key, String value) { return add(key, Tokens.tokenOrNull("The fact " + key, value), 1, 0); }

        /** A word from outside, such as a mod's id for a thing: taken if it is a code word, and unknown if it is not. */
        public Builder tokenIfAny(String key, String value) { return token(key, codeWord(value)); }

        /** Looked for and not known. */
        public Builder unknown(String key) { return add(key, null, 1, 0); }

        public Builder facts(String key, Facts value) { return add(key, value, 1 + value.size, value.depth); }

        public Builder tokens(String key, List<String> items) {
            var copy = new ArrayList<Object>(items.size());
            for (String item : items) copy.add(Tokens.token("The fact " + key, item));
            return add(key, Collections.unmodifiableList(copy), 1 + copy.size(), 0);
        }

        /** A list of bundles, such as the creatures in sight. */
        public Builder list(String key, List<Facts> items) {
            int added = 1, below = 0;
            for (Facts item : items) {
                added += 1 + item.size;
                below = Math.max(below, item.depth);
            }
            return add(key, List.copyOf(items), added, below);
        }

        public Facts build() { return new Facts(values, size, depth); }
    }
}
