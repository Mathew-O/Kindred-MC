package dev.kindred.core.experience;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * In plain terms: the only kinds of words an experience record may hold. A short lower-case code such as
 * {@code native_fight} or {@code minecraft:zombie} is let in; a sentence, a name with capitals or an account number is not.
 *
 * Technical: one grammar for every string of an event, so that chat, display names and UUIDs are refused where the
 * record is built. A name that happens to be written like a code cannot be told by its shape: {@link Pseudonyms} refuses
 * those it has been told of.
 */
final class Tokens {
    static final int MAX_LENGTH = 64;
    private static final Pattern TOKEN = Pattern.compile("[a-z0-9_]+(?::[a-z0-9_]+)?(?:[./][a-z0-9_]+)*");
    private static final Pattern LABEL = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._+-]{0,127}");
    private static final Pattern UUID_SHAPED = Pattern.compile("[0-9a-fA-F]{8}[-_.]?(?:[0-9a-fA-F]{4}[-_.]?){3}[0-9a-fA-F]{12}");
    /** The first eight digits of a UUID, as the fight records shorten one. */
    private static final Pattern SHORT_ID = Pattern.compile("(?=[a-f]*[0-9])[0-9a-f]{8,}");

    private Tokens() { }

    static boolean isToken(String text) {
        return text != null && text.length() <= MAX_LENGTH && TOKEN.matcher(text).matches()
                && !UUID_SHAPED.matcher(text).find() && !SHORT_ID.matcher(text).matches();
    }

    /** {@code text} if it is a code word; refused otherwise, without repeating what it was. */
    static String token(String field, String text) {
        if (!isToken(text)) throw new IllegalArgumentException(field + " is not a lower-case code word of at most " + MAX_LENGTH + " characters");
        return text;
    }

    static String tokenOrNull(String field, String text) { return text == null ? null : token(field, text); }

    static boolean isLabel(String text) {
        if (text == null || !LABEL.matcher(text).matches()) return false;
        // A build's hash is forty or sixty-four hex digits, in which a UUID's thirty-two are always found.
        boolean hash = text.matches("[0-9a-f]{40}|[0-9a-f]{64}");
        return hash || !UUID_SHAPED.matcher(text).find();
    }

    /** A version, a hash, a seed or an episode's own id: set by the harness, never by play. */
    static String label(String field, String text) {
        if (!isLabel(text)) throw new IllegalArgumentException(field + " is not a version, hash or id of at most 128 characters");
        return text;
    }

    static String labelOrNull(String field, String text) { return text == null ? null : label(field, text); }

    static String lower(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }
}
