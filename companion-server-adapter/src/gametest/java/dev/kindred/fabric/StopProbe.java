package dev.kindred.fabric;

import net.minecraft.util.math.ChunkPos;

import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * F-22c158 (diagnostic, report only): what the stop probe's mixins keep between them. The chunk loaders still at work, for
 * they alone hold a chunk's ref count, and who last asked for each chunk: the ticket and the first of our frames on the
 * stack that added it, or vanilla's own caller.
 */
public final class StopProbe {
    /** A loader at work: where, how far it is to go, and when it began. */
    public record Loader(String dimension, ChunkPos pos, Object target, long began) { }
    /** Who asked for a chunk. */
    public record Asked(String ticket, String by, long when) { }

    private static final StackWalker WALKER = StackWalker.getInstance();
    private static final Map<Object, Loader> LOADERS = new ConcurrentHashMap<>();
    private static final Map<Long, Asked> ASKED = new ConcurrentHashMap<>();

    private static final Map<String, String> REVIVED = new ConcurrentHashMap<>();
    private static final Map<String, Long> REVIVED_AT = new ConcurrentHashMap<>();

    private StopProbe() { }

    public static void revived(String dimension, long pos, int level) {
        REVIVED.merge(dimension + pos, "to level " + level, (a, b) -> b);
        REVIVED_AT.put(dimension + pos, System.currentTimeMillis());
    }

    public static String revivedAt(String dimension, long pos) {
        Long at = REVIVED_AT.get(dimension + pos);
        return at == null ? "never" : (System.currentTimeMillis() - at) + " ms ago " + REVIVED.get(dimension + pos) + " (" + REVIVED.size() + " chunks in all)";
    }

    public static void loaderBegan(Object loader, String dimension, ChunkPos pos, Object target) {
        LOADERS.put(loader, new Loader(dimension, pos, target, System.currentTimeMillis()));
    }

    public static void loaderEnded(Object loader) {
        LOADERS.remove(loader);
    }

    public static void asked(long pos, Object ticket) {
        String by = WALKER.walk(frames -> {
            String vanilla = null;
            for (var frame : (Iterable<StackWalker.StackFrame>) frames::iterator) {
                String name = frame.getClassName();
                String at = name.substring(name.lastIndexOf('.') + 1) + "." + frame.getMethodName() + ":" + frame.getLineNumber();
                if (name.startsWith("dev.kindred.") && !name.contains("StopProbe")) return "ours, " + at;
                if (vanilla == null && !name.contains("ChunkTicketManager") && !name.contains("StopProbe") && !name.endsWith("ServerChunkManager")) vanilla = at;
            }
            return "vanilla, " + vanilla;
        });
        ASKED.put(pos, new Asked(String.valueOf(ticket), by, System.currentTimeMillis()));
    }

    /** The loaders at work, and the asks nearest {@code held}, for the line said when a stop hangs. */
    public static String near(String dimension, ChunkPos held) {
        long now = System.currentTimeMillis();
        var said = new StringBuilder("; loaders at work ").append(LOADERS.size());
        LOADERS.values().stream().filter(l -> l.dimension().equals(dimension))
                .sorted(Comparator.comparingInt(l -> l.pos().getChebyshevDistance(held))).limit(6)
                .forEach(l -> said.append("\n  loader ").append(l.pos()).append(" to ").append(l.target()).append(", ")
                        .append(l.pos().getChebyshevDistance(held)).append(" off, begun ").append(now - l.began()).append(" ms ago"));
        ASKED.entrySet().stream().sorted(Comparator.comparingInt(e -> new ChunkPos(e.getKey()).getChebyshevDistance(held))).limit(8)
                .forEach(e -> said.append("\n  asked ").append(new ChunkPos(e.getKey())).append(", ").append(new ChunkPos(e.getKey()).getChebyshevDistance(held))
                        .append(" off, ").append(now - e.getValue().when()).append(" ms ago, ").append(e.getValue().ticket()).append(" by ").append(e.getValue().by()));
        return said.toString();
    }
}
