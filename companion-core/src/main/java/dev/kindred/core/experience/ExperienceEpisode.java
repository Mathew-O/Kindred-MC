package dev.kindred.core.experience;

import java.util.List;
import java.util.Objects;

/**
 * In plain terms: what is said once about a whole recording: which world and build it came from, and whether the play in
 * it was real, simulated, shown by a person or set up by a test.
 *
 * Technical: the episode's header, written at the top of each of its shards. {@code worldSeed} and {@code sourceWorld}
 * are its lineage: episodes that share either belong in one split. What is null is unknown and listed as missing.
 *
 * @param episodeId     this recording's own id; a restarted server records a new episode
 * @param worldSeed     the world's seed, or null
 * @param sourceWorld   the hash of the world it was copied from, or null
 * @param build         the product build, or null
 * @param policy        the version of the rules that decided, or null
 * @param runtime       what ran the play, such as {@code java_native}
 * @param mode          the mode of play, or null
 * @param scenario      the evaluation's scenario, or null
 * @param provenance    where the play came from
 * @param staged        whether anything in it was set up or given rather than earned; null where nobody checked
 * @param stagedFlags   what was, as code words; empty unless something is known to have been
 */
public record ExperienceEpisode(String episodeId, String worldSeed, String sourceWorld, String build, String policy,
                                String runtime, String mode, String scenario, Provenance provenance, Boolean staged,
                                List<String> stagedFlags) {
    public static final String SCHEMA = "kindred.experience.v1";
    /** The recorder's own version: raised when what it writes changes within a schema. */
    public static final String RECORDER = "1";
    static final int MAX_FLAGS = 16;

    public enum Provenance { NATIVE, SIMULATED, DEMONSTRATION, FIXTURE }

    public ExperienceEpisode {
        Tokens.label("The episode's id", episodeId);
        Tokens.labelOrNull("The world's seed", worldSeed == null ? null : worldSeed.startsWith("-") ? worldSeed.substring(1) : worldSeed);
        Tokens.labelOrNull("The source world", sourceWorld);
        Tokens.labelOrNull("The build", build);
        Tokens.labelOrNull("The policy", policy);
        Tokens.token("The runtime", runtime);
        Tokens.tokenOrNull("The mode", mode);
        Tokens.tokenOrNull("The scenario", scenario);
        Objects.requireNonNull(provenance, "provenance");
        stagedFlags = List.copyOf(stagedFlags);
        if (stagedFlags.size() > MAX_FLAGS) throw new IllegalArgumentException("More than " + MAX_FLAGS + " staged flags");
        stagedFlags.forEach(flag -> Tokens.token("A staged flag", flag));
        if (Boolean.TRUE.equals(staged) == stagedFlags.isEmpty()) throw new IllegalArgumentException("An episode is staged exactly when it says what was");
        if (provenance == Provenance.FIXTURE && !Boolean.TRUE.equals(staged)) throw new IllegalArgumentException("A fixture is staged");
    }
}
