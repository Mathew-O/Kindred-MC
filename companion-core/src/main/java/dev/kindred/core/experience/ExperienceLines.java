package dev.kindred.core.experience;

import dev.kindred.core.eval.Json;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * In plain terms: writes a recording's heading, its moments and its closing line as text, one line each.
 *
 * Technical: the JSON lines of {@code kindred.experience.v1}, in a fixed field order. A null field is always named in
 * the line's {@code missing}, and nothing else is ({@code privileged} apart: nobody is owed it). Run on the writer's thread.
 */
final class ExperienceLines {
    /** How a shard came to its end. */
    enum End { ROTATED, CLOSED, SIZE_CAP, TRUNCATED }

    /** One actor's part in a shard: its first and last events there, null for none; how many, and how many were lost. */
    record Span(Long first, Long last, long events, long dropped) { }

    /** Losses by cause over the whole episode. */
    record Losses(long queueFull, long refused, long sizeCap) { }

    private ExperienceLines() { }

    static String header(ExperienceEpisode episode, int shard) {
        var line = new Line("header").text("schema", ExperienceEpisode.SCHEMA).text("recorder", ExperienceEpisode.RECORDER)
                .text("episodeId", episode.episodeId()).raw("shard", shard)
                .text("worldSeed", episode.worldSeed()).text("sourceWorld", episode.sourceWorld())
                .text("build", episode.build()).text("policy", episode.policy()).text("runtime", episode.runtime())
                .text("mode", episode.mode()).text("scenario", episode.scenario())
                .text("provenance", Tokens.lower(episode.provenance())).raw("staged", episode.staged())
                .raw("stagedFlags", value(episode.stagedFlags()));
        return line.end();
    }

    static String event(String episodeId, ExperienceEvent event, long sequence, long droppedBefore) {
        return new Line("event").text("episodeId", episodeId).text("actorId", event.actor.id()).raw("sequence", sequence)
                .raw("droppedBefore", droppedBefore).raw("tick", event.tick).text("dimension", event.dimension)
                .text("kind", Tokens.lower(event.kind)).raw("observation", event.observation == null ? null : value(event.observation))
                .text("goal", event.goal).text("goalOrigin", Tokens.lower(event.goalOrigin))
                .raw("candidates", event.candidates == null ? null : candidates(event.candidates))
                .text("intention", event.intention).text("executed", event.executed)
                .text("result", event.result == null ? null : Tokens.lower(event.result))
                .raw("nextObservation", event.observesResult ? sequence : null).raw("durationTicks", event.durationTicks)
                .raw("skills", event.skills == null ? null : value(event.skills)).text("failure", event.failure)
                .raw("recoveryOf", event.recoveryOf).raw("outcomeOf", event.outcomeOf).text("truncation", event.truncation)
                .end(event.privileged == null ? "null" : value(event.privileged));
    }

    /** {@code losses} is null in every shard but an episode's last, and where a crash left them unknown. */
    static String footer(String episodeId, int shard, End end, Map<String, Span> actors, Losses losses, String sha256) {
        long events = 0, dropped = 0;
        var spans = new StringBuilder("{");
        for (var actor : actors.entrySet()) {
            Span span = actor.getValue();
            events += span.events();
            dropped += span.dropped();
            if (spans.length() > 1) spans.append(',');
            spans.append(Json.string(actor.getKey())).append(":{\"first\":").append(span.first()).append(",\"last\":").append(span.last())
                    .append(",\"events\":").append(span.events()).append(",\"dropped\":").append(span.dropped()).append('}');
        }
        return new Line("footer").text("episodeId", episodeId).raw("shard", shard).text("end", Tokens.lower(end))
                .raw("events", events).raw("dropped", dropped).raw("actors", spans.append('}'))
                .raw("losses", losses == null ? null : "{\"queueFull\":" + losses.queueFull() + ",\"refused\":" + losses.refused()
                        + ",\"sizeCap\":" + losses.sizeCap() + "}")
                .text("sha256", sha256).end();
    }

    private static String candidates(List<ExperienceEvent.Candidate> open) {
        var out = new StringBuilder("[");
        for (var candidate : open) {
            if (out.length() > 1) out.append(',');
            out.append("{\"action\":").append(Json.string(candidate.action())).append(",\"priority\":").append(Json.string(candidate.priority()))
                    .append(",\"score\":").append(value(candidate.score())).append('}');
        }
        return out.append(']').toString();
    }

    private static String value(Object value) {
        return switch (value) {
            case null -> "null";
            case String text -> Json.string(text);
            case Double number -> String.format(Locale.ROOT, "%.3f", number);
            case List<?> list -> {
                var out = new StringBuilder("[");
                for (Object item : list) out.append(out.length() > 1 ? "," : "").append(value(item));
                yield out.append(']').toString();
            }
            case Facts facts -> {
                var out = new StringBuilder("{");
                facts.values().forEach((key, inner) -> out.append(out.length() > 1 ? "," : "").append(Json.string(key)).append(':').append(value(inner)));
                yield out.append('}').toString();
            }
            default -> value.toString();
        };
    }

    /** One line being written, keeping count of what it lacks. */
    private static final class Line {
        private final StringBuilder out = new StringBuilder(512);
        private final List<String> missing = new ArrayList<>();

        Line(String type) { out.append("{\"type\":\"").append(type).append('"'); }

        Line text(String key, String value) { return raw(key, value == null ? null : Json.string(value)); }

        Line raw(String key, Object value) {
            out.append(",\"").append(key).append("\":").append(value);
            if (value == null) missing.add(key);
            return this;
        }

        String end() { return out.append(",\"missing\":").append(value(missing)).append('}').toString(); }

        String end(String privileged) {
            out.append(",\"missing\":").append(value(missing));
            return out.append(",\"privileged\":").append(privileged).append('}').toString();
        }
    }
}
