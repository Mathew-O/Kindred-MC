package dev.kindred.core.experience;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * In plain terms: one moment worth remembering: what a player knew, what it could have done, what it chose, what its
 * body then did and how that came out. Anything not known is left unknown, never guessed.
 *
 * Technical: one immutable event, built where the decision was made and written later elsewhere. Its place in its
 * actor's order is given by {@link ExperienceRecorder#offer}. {@code observation} holds only what the actor's own policy
 * was given; {@code privileged} is for what only the world knew, kept apart so that a reader can leave it out whole.
 */
public final class ExperienceEvent {
    public static final int MAX_CANDIDATES = 32, MAX_SKILLS = 8;

    public enum Kind { DECISION, ACTION_START, ACTION_END, OUTCOME, GOAL_CHANGE, CHECKPOINT, EPISODE_END }

    public enum GoalOrigin { ASSIGNED, SELF_SELECTED, DEFAULT, UNKNOWN }

    public enum Result { COMPLETED, BLOCKED, CANCELLED }

    /** An action open to the actor: what it was, how urgent and how it was scored, either null if not known. */
    public record Candidate(String action, String priority, Double score) {
        public Candidate {
            Tokens.token("A candidate's action", action);
            Tokens.tokenOrNull("A candidate's priority", priority);
            if (score != null && !Double.isFinite(score)) score = null;
        }
    }

    final Pseudonyms.Actor actor;
    final long tick;
    final Kind kind;
    final String dimension, goal, intention, executed, failure, truncation;
    final Facts observation, privileged;
    final GoalOrigin goalOrigin;
    final List<Candidate> candidates;
    final List<String> skills;
    final Result result;
    final Long durationTicks, recoveryOf, outcomeOf;
    final boolean observesResult;

    private ExperienceEvent(Builder from) {
        actor = from.actor;
        tick = from.tick;
        kind = from.kind;
        dimension = from.dimension;
        goal = from.goal;
        goalOrigin = from.goalOrigin;
        observation = from.observation;
        privileged = from.privileged;
        candidates = from.candidates;
        intention = from.intention;
        executed = from.executed;
        result = from.result;
        durationTicks = from.durationTicks;
        skills = from.skills;
        failure = from.failure;
        recoveryOf = from.recoveryOf;
        outcomeOf = from.outcomeOf;
        truncation = from.truncation;
        observesResult = from.observesResult;
    }

    public static Builder builder(Pseudonyms.Actor actor, Kind kind, long tick) { return new Builder(actor, kind, tick); }

    /** Every code word the event holds that play supplied, for the check against protected names. */
    List<String> words() {
        var words = new ArrayList<String>();
        for (String word : new String[]{dimension, goal, intention, executed, failure, truncation}) if (word != null) words.add(word);
        if (skills != null) words.addAll(skills);
        if (candidates != null) for (Candidate candidate : candidates) {
            words.add(candidate.action());
            if (candidate.priority() != null) words.add(candidate.priority());
        }
        gather(observation, words);
        gather(privileged, words);
        return words;
    }

    private static void gather(Object value, List<String> words) {
        switch (value) {
            case null -> { }
            case String word -> words.add(word);
            case List<?> list -> list.forEach(item -> gather(item, words));
            case Facts facts -> facts.values().forEach((key, inner) -> {
                words.add(key);
                gather(inner, words);
            });
            default -> { }
        }
    }

    /** Collects one event; what is never set is written as missing. */
    public static final class Builder {
        private final Pseudonyms.Actor actor;
        private final Kind kind;
        private final long tick;
        private String dimension, goal, intention, executed, failure, truncation;
        private Facts observation, privileged;
        private GoalOrigin goalOrigin = GoalOrigin.UNKNOWN;
        private List<Candidate> candidates;
        private List<String> skills;
        private Result result;
        private Long durationTicks, recoveryOf, outcomeOf;
        private boolean observesResult;

        private Builder(Pseudonyms.Actor actor, Kind kind, long tick) {
            this.actor = Objects.requireNonNull(actor, "actor");
            this.kind = Objects.requireNonNull(kind, "kind");
            if (tick < 0) throw new IllegalArgumentException("A tick before the first");
            this.tick = tick;
        }

        public Builder dimension(String id) { dimension = Tokens.tokenOrNull("The dimension", id); return this; }

        /** What the actor itself had to go on, and nothing more. */
        public Builder observation(Facts facts) { observation = facts; return this; }

        /** What only the world knew, for replaying the moment; never an input to learning. */
        public Builder privileged(Facts facts) { privileged = facts; return this; }

        public Builder goal(String id, GoalOrigin origin) {
            goal = Tokens.tokenOrNull("The goal", id);
            goalOrigin = Objects.requireNonNull(origin, "origin");
            return this;
        }

        /** The actions that were open to it, as it weighed them; an empty list says that there were none. */
        public Builder candidates(List<Candidate> open) {
            if (open.size() > MAX_CANDIDATES) throw new IllegalArgumentException("More than " + MAX_CANDIDATES + " candidates");
            candidates = List.copyOf(open);
            return this;
        }

        public Builder intention(String action) { intention = Tokens.tokenOrNull("The intention", action); return this; }

        public Builder executed(String action) { executed = Tokens.tokenOrNull("The executed action", action); return this; }

        public Builder result(Result how) { result = how; return this; }

        /** This event's own observation is the one that followed the action it reports. */
        public Builder observesResult() { observesResult = true; return this; }

        public Builder durationTicks(long ticks) {
            if (ticks < 0) throw new IllegalArgumentException("A duration below nothing");
            durationTicks = ticks;
            return this;
        }

        public Builder skills(List<String> tags) {
            if (tags.size() > MAX_SKILLS) throw new IllegalArgumentException("More than " + MAX_SKILLS + " skills");
            tags.forEach(tag -> Tokens.token("A skill", tag));
            skills = tags.isEmpty() ? null : List.copyOf(tags);
            return this;
        }

        /** Why it failed, as a code word; the runner's sentence is free text and is not taken. */
        public Builder failure(String code) { failure = Tokens.tokenOrNull("The failure", code); return this; }

        /** The earlier event of this actor whose failure this recovers from. */
        public Builder recoveryOf(long sequence) { recoveryOf = earlier(sequence); return this; }

        /** The earlier event of this actor that this is the outcome of, however much later. */
        public Builder outcomeOf(long sequence) { outcomeOf = earlier(sequence); return this; }

        /** Why what it reports was cut short before it could end, such as {@code server_stop}. */
        public Builder truncation(String code) { truncation = Tokens.tokenOrNull("The truncation", code); return this; }

        private static long earlier(long sequence) {
            if (sequence < 1) throw new IllegalArgumentException("Sequences start at one");
            return sequence;
        }

        public ExperienceEvent build() {
            if (observesResult && observation == null) throw new IllegalArgumentException("No observation follows the action");
            return new ExperienceEvent(this);
        }
    }
}
