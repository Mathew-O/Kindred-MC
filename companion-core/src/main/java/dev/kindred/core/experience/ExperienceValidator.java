package dev.kindred.core.experience;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * In plain terms: checks that a recording is whole and honest: every line as it should be, no moment lost without being
 * counted, nothing unknown passed off as known, and not a byte changed since it was closed.
 *
 * Technical: the strict reader of {@code kindred.experience.v1}. {@code tools/eval/experience.py} applies the same rules
 * without Java, and both are tested on one golden shard. An actor's events follow one another by one, and by one more for
 * each event {@code droppedBefore} owns to.
 */
public final class ExperienceValidator {
    public static final int MAX_LINE = 128 * 1024;
    public static final long MAX_SHARD = 256L * 1024 * 1024;
    private static final int MAX_PROBLEMS = 20;

    private static final List<String> HEADER = List.of("type", "schema", "recorder", "episodeId", "shard", "worldSeed", "sourceWorld",
            "build", "policy", "runtime", "mode", "scenario", "provenance", "staged", "stagedFlags", "missing");
    private static final Set<String> HEADER_MAY_MISS = Set.of("worldSeed", "sourceWorld", "build", "policy", "mode", "scenario", "staged");
    private static final List<String> EVENT = List.of("type", "episodeId", "actorId", "sequence", "droppedBefore", "tick", "dimension",
            "kind", "observation", "goal", "goalOrigin", "candidates", "intention", "executed", "result", "nextObservation",
            "durationTicks", "skills", "failure", "recoveryOf", "outcomeOf", "truncation", "missing", "privileged");
    private static final Set<String> EVENT_MAY_MISS = Set.of("dimension", "observation", "goal", "candidates", "intention", "executed",
            "result", "nextObservation", "durationTicks", "skills", "failure", "recoveryOf", "outcomeOf", "truncation");
    private static final List<String> FOOTER = List.of("type", "episodeId", "shard", "end", "events", "dropped", "actors", "losses",
            "sha256", "missing");

    private ExperienceValidator() { }

    /** What a check found: no problems, or the first of them; and what the recording holds. */
    public record Report(List<String> problems, long events, long dropped) {
        public boolean valid() { return problems.isEmpty(); }
    }

    /** Checks one finished shard by itself. */
    public static Report shard(Path file) throws IOException {
        Scan scan = scan(file);
        return new Report(List.copyOf(scan.problems), scan.events, scan.dropped());
    }

    /** Checks a whole episode: each of its shards, that none is missing, and that every actor's events run on from one to the next. */
    public static Report episode(List<Path> files) throws IOException {
        var problems = new ArrayList<String>();
        long events = 0, dropped = 0;
        var scans = new ArrayList<Scan>();
        for (Path file : files) {
            Scan scan = scan(file);
            for (String problem : scan.problems) problems.add(file.getFileName() + ": " + problem);
            events += scan.events;
            dropped += scan.dropped();
            scans.add(scan);
        }
        if (scans.isEmpty()) problems.add("no shards");
        if (!problems.isEmpty()) return new Report(problems, events, dropped);
        scans.sort((a, b) -> Long.compare(a.shard(), b.shard()));
        var last = new HashMap<String, Long>();
        var first = new HashMap<>(scans.getFirst().header);
        first.remove("shard");
        for (int i = 0; i < scans.size(); i++) {
            Scan scan = scans.get(i);
            var header = new HashMap<>(scan.header);
            header.remove("shard");
            if (!header.equals(first)) problems.add("shard " + i + " is of another episode");
            if (scan.shard() != i) problems.add("shard " + i + " is not there, or is there twice");
            boolean rotated = "rotated".equals(scan.footer.get("end"));
            if (rotated == (i == scans.size() - 1)) problems.add(rotated ? "its last shard is not there" : "shard " + i + " ends the episode and another follows");
            for (var span : scan.spans.entrySet()) {
                var actor = span.getValue();
                if (actor.events == 0) continue;
                if (actor.first != last.getOrDefault(span.getKey(), 0L) + 1 + actor.droppedBeforeFirst) problems.add("shard " + i + " does not follow on for " + span.getKey());
                last.put(span.getKey(), actor.last);
            }
        }
        if (scans.getLast().footer.get("losses") instanceof Map<?, ?> losses
                && losses.values().stream().mapToLong(count -> (Long) count).sum() != dropped) problems.add("its losses by cause do not add up");
        return new Report(problems, events, dropped);
    }

    private static Scan scan(Path file) throws IOException {
        var scan = new Scan();
        if (Files.size(file) > MAX_SHARD) {
            scan.problem("larger than a shard may be");
            return scan;
        }
        byte[] bytes = Files.readAllBytes(file);
        scan.lines(bytes, bytes.length);
        if (bytes.length == 0 || bytes[bytes.length - 1] != '\n') scan.problem("its last line is cut short");
        if (scan.footer == null) scan.problem("it was never closed");
        return scan;
    }

    /** One actor's part of the shard being read. */
    static final class Span {
        long first, last, events, dropped, droppedBeforeFirst, tick;
    }

    /** A shard read line by line; also how {@link ExperienceRecovery} finds out how much of an unfinished one is good. */
    static final class Scan {
        final List<String> problems = new ArrayList<>();
        final Map<String, Span> spans = new TreeMap<>();
        Map<String, Object> header, footer;
        long events;
        private final MessageDigest digest = sha256();
        private int line;

        long shard() { return (Long) header.get("shard"); }

        long dropped() { return footer != null && footer.get("dropped") instanceof Long count ? count : spans.values().stream().mapToLong(span -> span.dropped).sum(); }

        String sha256Hex() {
            try {
                return HexFormat.of().formatHex(((MessageDigest) digest.clone()).digest());
            } catch (CloneNotSupportedException impossible) {
                throw new IllegalStateException(impossible);
            }
        }

        void problem(String what) {
            if (problems.size() < MAX_PROBLEMS) problems.add(what);
        }

        /** Reads every line that ends before {@code end}. */
        void lines(byte[] bytes, int end) {
            int from = 0;
            for (int i = 0; i < end && problems.size() < MAX_PROBLEMS; i++) {
                if (bytes[i] != '\n') continue;
                line++;
                try {
                    accept(bytes, from, i + 1);
                } catch (IllegalArgumentException wrong) {
                    problem("line " + line + ": " + wrong.getMessage());
                }
                from = i + 1;
            }
        }

        private void accept(byte[] bytes, int from, int to) {
            if (to - from > MAX_LINE) throw wrong("longer than a line may be");
            String text;
            try {
                text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes, from, to - from - 1)).toString();
            } catch (CharacterCodingException notText) {
                throw wrong("not UTF-8");
            }
            var fields = JsonReader.object(text);
            if (footer != null) throw wrong("something follows the footer");
            String type = String.valueOf(fields.get("type"));
            if (line == 1 != type.equals("header")) throw wrong(line == 1 ? "no header" : "a second header");
            switch (type) {
                case "header" -> {
                    header(fields);
                    header = fields;
                }
                case "event" -> event(fields);
                case "footer" -> {
                    footer(fields);
                    footer = fields;
                }
                default -> throw wrong("an unknown type of line");
            }
            digest.update(bytes, from, to - from);
        }

        private void header(Map<String, Object> fields) {
            if (!ExperienceEpisode.SCHEMA.equals(fields.get("schema"))) throw wrong("an unknown schema");
            fields(fields, HEADER, HEADER_MAY_MISS);
            count(fields, "shard");
            for (String key : List.of("recorder", "episodeId", "sourceWorld", "build", "policy")) label(fields, key);
            if (fields.get("worldSeed") != null && !(fields.get("worldSeed") instanceof String seed && Tokens.isLabel(seed.startsWith("-") ? seed.substring(1) : seed))) throw wrong("worldSeed is no seed");
            for (String key : List.of("runtime", "mode", "scenario")) token(fields, key);
            oneOf(fields, "provenance", ExperienceEpisode.Provenance.values());
            Object told = fields.get("staged");
            if (told != null && !(told instanceof Boolean)) throw wrong("staged is neither true nor false");
            boolean staged = Boolean.TRUE.equals(told);
            tokens(fields.get("stagedFlags"), "stagedFlags", ExperienceEpisode.MAX_FLAGS);
            if (staged == ((List<?>) fields.get("stagedFlags")).isEmpty()) throw wrong("staged and stagedFlags disagree");
            if ("fixture".equals(fields.get("provenance")) && !staged) throw wrong("a fixture is staged");
        }

        private void event(Map<String, Object> fields) {
            if (header == null) throw wrong("an event with no header");
            fields(fields, EVENT, EVENT_MAY_MISS);
            if (!header.get("episodeId").equals(fields.get("episodeId"))) throw wrong("an event of another episode");
            if (!(fields.get("actorId") instanceof String actor && Pseudonyms.ACTOR.matcher(actor).matches())) throw wrong("actorId is no stand-in");
            long sequence = count(fields, "sequence"), before = count(fields, "droppedBefore"), tick = count(fields, "tick");
            for (String key : List.of("dimension", "goal", "intention", "executed", "failure", "truncation")) token(fields, key);
            oneOf(fields, "kind", ExperienceEvent.Kind.values());
            oneOf(fields, "goalOrigin", ExperienceEvent.GoalOrigin.values());
            if (fields.get("result") != null) oneOf(fields, "result", ExperienceEvent.Result.values());
            for (String key : List.of("observation", "privileged")) if (fields.get(key) != null) {
                if (!(fields.get(key) instanceof Map)) throw wrong(key + " is not a bundle of facts");
                if (facts(fields.get(key), key, 1) > Facts.MAX_VALUES) throw wrong(key + " holds too much");
            }
            candidates(fields.get("candidates"));
            if (fields.get("skills") != null) {
                tokens(fields.get("skills"), "skills", ExperienceEvent.MAX_SKILLS);
                if (((List<?>) fields.get("skills")).isEmpty()) throw wrong("skills is empty rather than missing");
            }
            if (fields.get("durationTicks") != null) count(fields, "durationTicks");
            for (String key : List.of("recoveryOf", "outcomeOf")) if (fields.get(key) != null) {
                long earlier = count(fields, key);
                if (earlier < 1 || earlier >= sequence) throw wrong(key + " names no earlier event");
            }
            if (fields.get("nextObservation") != null && (count(fields, "nextObservation") != sequence || fields.get("observation") == null)) throw wrong("nextObservation names no observation of this event");

            Span span = spans.get(actor);
            if (span == null) {
                if (sequence <= before || shard() == 0 && sequence != before + 1) throw wrong("a gap in " + actor + "'s events that is not owned to");
                span = new Span();
                span.first = sequence;
                span.droppedBeforeFirst = before;
                spans.put(actor, span);
            } else {
                if (sequence != span.last + 1 + before) throw wrong("a gap in " + actor + "'s events that is not owned to, or one out of order");
                if (tick < span.tick) throw wrong("time runs backwards for " + actor);
            }
            span.last = sequence;
            span.tick = tick;
            span.events++;
            span.dropped += before;
            events++;
        }

        private void footer(Map<String, Object> fields) {
            if (header == null) throw wrong("a footer with no header");
            fields(fields, FOOTER, Set.of("losses"));
            if (!header.get("episodeId").equals(fields.get("episodeId")) || !header.get("shard").equals(fields.get("shard"))) throw wrong("the footer of another shard");
            oneOf(fields, "end", ExperienceLines.End.values());
            boolean closed = List.of("closed", "size_cap").contains(fields.get("end"));
            if (!sha256Hex().equals(fields.get("sha256"))) throw wrong("the content is not what was hashed");
            if (!(fields.get("actors") instanceof Map<?, ?> actors)) throw wrong("actors is not a bundle");
            long dropped = 0;
            var unread = new HashSet<>(spans.keySet());
            for (var entry : actors.entrySet()) {
                if (!(entry.getKey() instanceof String actor && Pseudonyms.ACTOR.matcher(actor).matches())) throw wrong("the footer names no stand-in");
                if (!(entry.getValue() instanceof Map<?, ?> raw && raw.keySet().equals(Set.of("first", "last", "events", "dropped"))
                        && raw.get("dropped") instanceof Long lost)) throw wrong("the footer's count of " + actor + " is malformed");
                unread.remove(actor);
                Span span = spans.getOrDefault(actor, new Span());
                boolean any = span.events > 0;
                if (!Objects.equals(raw.get("first"), any ? (Object) span.first : null) || !Objects.equals(raw.get("last"), any ? (Object) span.last : null)
                        || !Objects.equals(raw.get("events"), span.events) || lost < span.dropped || !closed && lost != span.dropped) throw wrong("the footer's count of " + actor + " is not what the shard holds");
                dropped += lost;
            }
            if (!unread.isEmpty()) throw wrong("the footer leaves out an actor");
            if (count(fields, "events") != events || count(fields, "dropped") != dropped) throw wrong("the footer's totals are not what the shard holds");
            Object losses = fields.get("losses");
            if (closed != (losses != null)) throw wrong("losses by cause are given when the episode ends, and only then");
            if (losses != null && !(losses instanceof Map<?, ?> map && map.keySet().equals(Set.of("queueFull", "refused", "sizeCap"))
                    && map.values().stream().allMatch(count -> count instanceof Long number && number >= 0))) throw wrong("losses is malformed");
        }
    }

    static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static IllegalArgumentException wrong(String what) { return new IllegalArgumentException(what); }

    /** Exactly the fields there should be, and {@code missing} naming exactly those that are null. */
    private static void fields(Map<String, Object> fields, List<String> expected, Set<String> mayMiss) {
        if (!fields.keySet().equals(Set.copyOf(expected))) throw wrong("not the fields of this schema");
        var nulls = new HashSet<String>();
        for (String key : expected) if (fields.get(key) == null && !key.equals("privileged")) {
            if (!mayMiss.contains(key)) throw wrong(key + " may not be missing");
            nulls.add(key);
        }
        if (!(fields.get("missing") instanceof List<?> missing) || missing.size() != nulls.size() || !nulls.equals(new HashSet<>(missing))) throw wrong("missing does not name exactly what is null");
    }

    private static long count(Map<String, Object> fields, String key) {
        if (fields.get(key) instanceof Long number && number >= 0) return number;
        throw wrong(key + " is not a count");
    }

    private static void label(Map<String, Object> fields, String key) {
        if (fields.get(key) != null && !(fields.get(key) instanceof String text && Tokens.isLabel(text))) throw wrong(key + " is no version, hash or id");
    }

    private static void token(Map<String, Object> fields, String key) {
        if (fields.get(key) != null && !(fields.get(key) instanceof String text && Tokens.isToken(text))) throw wrong(key + " is not a code word");
    }

    private static void tokens(Object value, String key, int most) {
        if (!(value instanceof List<?> list) || list.size() > most) throw wrong(key + " is not a list of at most " + most);
        for (Object item : list) if (!(item instanceof String text && Tokens.isToken(text))) throw wrong(key + " holds something other than code words");
    }

    private static void oneOf(Map<String, Object> fields, String key, Enum<?>[] known) {
        if (Arrays.stream(known).noneMatch(value -> value.name().toLowerCase(Locale.ROOT).equals(fields.get(key)))) throw wrong(key + " is none of those known");
    }

    private static void candidates(Object value) {
        if (value == null) return;
        if (!(value instanceof List<?> list) || list.size() > ExperienceEvent.MAX_CANDIDATES) throw wrong("candidates is not a list of at most " + ExperienceEvent.MAX_CANDIDATES);
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> candidate && candidate.keySet().equals(Set.of("action", "priority", "score"))
                    && candidate.get("action") instanceof String action && Tokens.isToken(action)
                    && (candidate.get("priority") == null || candidate.get("priority") instanceof String priority && Tokens.isToken(priority))
                    && (candidate.get("score") == null || candidate.get("score") instanceof Number))) throw wrong("a malformed candidate");
        }
    }

    /** How many values are in a bundle, as {@link Facts} counts them, each checked. */
    private static int facts(Object value, String where, int depth) {
        if (depth > Facts.MAX_DEPTH) throw wrong(where + " is nested too deep");
        int size = 0;
        for (var fact : ((Map<?, ?>) value).entrySet()) {
            String key = (String) fact.getKey();
            if (!Tokens.isToken(key) || Facts.RESERVED.contains(key)) throw wrong(where + " has a fact that may not be recorded");
            size++;
            switch (fact.getValue()) {
                case null -> { }
                case String text when !Tokens.isToken(text) -> throw wrong(where + " holds something other than a code word");
                case Map<?, ?> inner -> size += facts(inner, where, depth + 1);
                case List<?> list -> {
                    for (Object item : list) {
                        size++;
                        if (item instanceof Map<?, ?> inner) size += facts(inner, where, depth + 1);
                        else if (!(item instanceof String text && Tokens.isToken(text))) throw wrong(where + " holds a list of something else");
                    }
                }
                default -> { }
            }
        }
        return size;
    }
}
