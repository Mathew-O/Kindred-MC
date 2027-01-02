package dev.kindred.core.experience;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * In plain terms: keeps track of what each player is at (a build, a ranch, a step of its goal), so that the record can say
 * when it started something else, what that cut short and what it came back to, and who the idea was.
 *
 * Technical: F-26e1, label rule {@value #RULE}. Bookkeeping only: nothing it holds is read by a decision. A kind is read
 * from the name of the method that offered a step; one it does not know has no source. Not safe for more than one thread.
 */
public final class ChoiceBook {
    public static final String RULE = "v2";
    /** The kind of a step whose offering method the table does not name. */
    public static final String OTHER = "project:other";
    static final String GOAL_STEP = "goal:step";

    /** Who the thing started came from. {@code COMPOSED} is never decided by this rule: no code composes a project. */
    public enum Source {
        /** {@code RANKED_FIRST}: the scorer put it over another kind. Whether that was a choice takes many plays to say. */
        ASSIGNED, DEFAULT_ROUTINE, RANKED_FIRST, SELECTED, COMPOSED, UNKNOWN;

        public ExperienceEvent.GoalOrigin origin() {
            return switch (this) {
                case ASSIGNED -> ExperienceEvent.GoalOrigin.ASSIGNED;
                case DEFAULT_ROUTINE -> ExperienceEvent.GoalOrigin.DEFAULT;
                case COMPOSED -> ExperienceEvent.GoalOrigin.SELF_SELECTED;
                case RANKED_FIRST, SELECTED, UNKNOWN -> ExperienceEvent.GoalOrigin.UNKNOWN;
            };
        }
    }

    private static final Map<String, String> KINDS = Map.ofEntries(
            Map.entry("campaignCandidate", GOAL_STEP), Map.entry("buildCandidates", "project:build"),
            Map.entry("ranchCandidates", "project:ranch"), Map.entry("seedCandidates", "project:seeds"),
            Map.entry("stableCandidates", "project:stable"), Map.entry("growCandidates", "project:plot"),
            Map.entry("fieldCandidates", "project:field"), Map.entry("lightCandidates", "project:light"),
            Map.entry("replantCandidates", "project:replant"), Map.entry("patchMineCandidates", "project:mine"),
            Map.entry("storeCandidates", "project:store"), Map.entry("tradeCandidates", "project:trade"),
            Map.entry("brewCandidates", "project:brew"), Map.entry("enchantCandidates", "project:enchant"),
            Map.entry("equipCandidate", "chore:equip"), Map.entry("goldCandidate", "chore:gold"),
            Map.entry("lifeCandidates", "need:life"), Map.entry("nightCandidates", "need:night"));

    /** The kind of what {@code offeredBy}, a method's name, offers; {@link #OTHER} for one not named. */
    public static String kindOf(String offeredBy) {
        return offeredBy == null ? OTHER : KINDS.getOrDefault(offeredBy, OTHER);
    }

    /**
     * The source of a thing started. {@code goalFrom} is where the standing goal came from, assigned or default or unknown;
     * {@code asked}, whether a person asked for this very project, null where that cannot be told;
     * {@code kinds}, how many different kinds reached the scorer.
     */
    public static Source source(String kind, ExperienceEvent.GoalOrigin goalFrom, Boolean asked, int kinds) {
        if (kind.equals(OTHER)) return Source.UNKNOWN;
        if (kind.equals(GOAL_STEP)) {
            if (goalFrom == ExperienceEvent.GoalOrigin.ASSIGNED) return Source.ASSIGNED;
            return goalFrom == ExperienceEvent.GoalOrigin.DEFAULT ? Source.DEFAULT_ROUTINE : Source.UNKNOWN;
        }
        if (asked == null) return Source.UNKNOWN;
        if (asked) return Source.ASSIGNED;
        return kinds >= 2 ? Source.RANKED_FIRST : Source.DEFAULT_ROUTINE;
    }

    /** What was under way and what it was decided by. */
    public record Open(String kind, long sequence) { }

    /**
     * A start: what it cut short, if that was still open; the earlier start it takes up again, or 0; and what it replaced
     * that was neither open nor seen to end.
     */
    public record Change(Optional<Open> interrupted, long resumes, Optional<Open> unseen) { }

    private static final class Play {
        Open current;
        final Map<String, Long> interrupted = new HashMap<>();
    }

    private final Map<UUID, Play> plays = new HashMap<>();

    /** Empty where {@code kind} is what it was already at: a further step, not a start. */
    public Optional<Change> chose(UUID player, String kind, Set<String> stillOpen) {
        var play = plays.computeIfAbsent(player, ignored -> new Play());
        if (play.current != null && play.current.kind().equals(kind)) return Optional.empty();
        Optional<Open> cut = Optional.empty(), unseen = Optional.empty();
        if (play.current != null) {
            if (stillOpen.contains(play.current.kind())) {
                cut = Optional.of(play.current);
                play.interrupted.put(play.current.kind(), play.current.sequence());
            } else unseen = Optional.of(play.current);
        }
        play.current = null;
        Long earlier = play.interrupted.remove(kind);
        return Optional.of(new Change(cut, earlier == null ? 0 : earlier, unseen));
    }

    /** The start just reported was written as {@code sequence}. */
    public void started(UUID player, String kind, long sequence) {
        plays.computeIfAbsent(player, ignored -> new Play()).current = new Open(kind, sequence);
    }

    /** The player died: everything it was at, and everything it had put down, is over. */
    public List<Open> died(UUID player) {
        var play = plays.remove(player);
        var over = new ArrayList<Open>();
        if (play == null) return over;
        if (play.current != null) over.add(play.current);
        play.interrupted.forEach((kind, sequence) -> {
            if (play.current == null || !play.current.kind().equals(kind)) over.add(new Open(kind, sequence));
        });
        return over;
    }

    /** {@code kind} is over, done or given up: the start it came from, if one is held. */
    public Optional<Open> ended(UUID player, String kind) {
        var play = plays.get(player);
        if (play == null) return Optional.empty();
        Long waiting = play.interrupted.remove(kind);
        if (play.current != null && play.current.kind().equals(kind)) {
            var open = play.current;
            play.current = null;
            return Optional.of(open);
        }
        return waiting == null ? Optional.empty() : Optional.of(new Open(kind, waiting));
    }
}
