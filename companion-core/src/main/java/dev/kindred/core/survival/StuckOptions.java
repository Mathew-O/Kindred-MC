package dev.kindred.core.survival;

import dev.kindred.core.eval.Json;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;

/**
 * In plain terms: when a player has been stuck for a while, one line in the log says what it had on offer and why each came to nothing.
 *
 * Technical: F-22c281. Log only: written to by the plan as it goes, read by nothing but the line. {@link #begin} clears the list as the plan starts
 * on its steps; each step it comes to is {@link #gave} or {@link #refused}, the rest {@link #notAsked}: no step is asked for the line's sake. A step
 * given out that then failed is {@link #failed}, the latest {@value #TRIED} different ones kept, each with how often, since the stuck clock last began
 * ({@link #spell} and {@link #over} start that afresh). {@link #spell} makes the line as a stuck spell is counted, {@link #over} the short one as it ends.
 * {@code complete} is always false: the plan leaves out a step it has no use or no means for without a word, so no reader can say there was nothing
 * else. Nothing is put into words before the line is made. Not safe for more than one thread.
 */
public final class StuckOptions {
    /** What the line begins with; then one JSON object. */
    public static final String PREFIX = "stuck options: ";
    /** The longest a line may be, its prefix left out; the failed steps kept; the longest free words; the steps of a plan kept. */
    public static final int LONGEST = 2_000, TRIED = 8, WORDS = 120, STEPS = 24;

    /** Why a step came to nothing. A fixed list: readers go by it, so a name here is not changed, only added to. */
    public enum Refused {
        NIGHT, SET_ASIDE, REFUSED_HERE, HELD_PIGLIN, HELD_DESCENT, NO_ROUTE, MAY_NOT_DIG, NO_TASK, NOT_ASKED, OTHER;

        String code() { return name().toLowerCase(Locale.ROOT); }
    }

    /** Where the player stood as the spell was counted. {@code since} is the tick its clock had run from. */
    public record Moment(String player, int spell, long tick, long since, int x, int y, int z, String world, String stage, float health, int food, boolean night, String running) { }

    private record Entry(String step, String why, Refused refused, String detail, long told, int times) { }

    private final List<Entry> options = new ArrayList<>();
    private final ArrayDeque<Entry> tried = new ArrayDeque<>();
    /** The spell whose line was said and whose end was not, or 0. */
    private int open;

    /** The plan starts on its steps: what it came to last time is forgotten, what failed is not. */
    public void begin() { options.clear(); }

    /** This step was given. */
    public void gave(String step, String why, long tick) { add(step, why, null, "", tick); }

    /** The step it was given is set aside for now, so that the plan goes on without it. */
    public void givenSetAside(String detail) {
        options.replaceAll(e -> e.refused() == null ? new Entry(e.step(), e.why(), Refused.SET_ASIDE, detail, e.told(), 0) : e);
    }

    public void refused(String step, String why, Refused code, String detail, long tick) { add(step, why, code, detail, tick); }

    /** As {@link #refused}, the code found in the digger's own words; none of them is no task. */
    public void noTask(String step, String why, String detail, long tick) {
        Refused code = of(detail);
        add(step, why, code == Refused.OTHER ? Refused.NO_TASK : code, detail, tick);
    }

    /** The plan stopped before this step. */
    public void notAsked(String step, String why, long tick) { add(step, why, Refused.NOT_ASKED, "", tick); }

    private void add(String step, String why, Refused code, String detail, long tick) {
        if (options.size() < STEPS) options.add(new Entry(step, why, code, detail == null ? "" : detail, tick, 0));
    }

    /** A step given out did not go, {@code detail} the words for it: kept once a step and reason, the latest last. */
    public void failed(String step, String detail, long tick) {
        if (step == null || detail == null || detail.isEmpty()) return;
        // The same step to another place is the same step.
        String words = bare(step);
        Refused code = of(detail);
        int times = 1;
        for (var all = tried.iterator(); all.hasNext(); ) {
            var old = all.next();
            if (old.refused() != code || !bare(old.step()).equals(words)) continue;
            times += old.times();
            all.remove();
        }
        if (tried.size() >= TRIED) tried.removeFirst();
        tried.addLast(new Entry(step, null, code, detail, tick, times));
    }

    private static String bare(String step) { return step.replaceAll("-?\\d+", "N"); }

    /** The code for words told today. */
    static Refused of(String detail) {
        if (detail == null) return Refused.OTHER;
        if (detail.startsWith("No walkable route") || detail.startsWith("Route to ")) return Refused.NO_ROUTE;
        if (detail.contains("may not dig") || detail.contains("can't be broken")) return Refused.MAY_NOT_DIG;
        return Refused.OTHER;
    }

    /** The line for a spell just counted. {@code clean} takes people's names out of free words. */
    public String spell(Moment at, UnaryOperator<String> clean) {
        open = at.spell();
        String head = "{\"v\":1,\"player\":" + Json.string(at.player()) + ",\"spell\":" + at.spell() + ",\"tick\":" + at.tick() + ",\"since\":" + at.since()
                + ",\"at\":[" + at.x() + "," + at.y() + "," + at.z() + "],\"world\":" + Json.string(at.world()) + ",\"stage\":" + Json.string(at.stage())
                + String.format(Locale.ROOT, ",\"health\":%.1f", at.health()) + ",\"food\":" + at.food() + ",\"night\":" + at.night()
                + ",\"running\":" + words(at.running(), clean);
        // The latest failures first. Too long, it loses the steps never asked, then the oldest failures, then the plan's last steps.
        var failed = new ArrayList<String>();
        for (var all = tried.descendingIterator(); all.hasNext(); ) failed.add(json(all.next(), clean));
        var asked = new ArrayList<String>();
        int never = 0;
        for (var entry : options) {
            asked.add(json(entry, clean));
            if (entry.refused() == Refused.NOT_ASKED) never++; // They are the plan's last.
        }
        tried.clear();
        int cut = 0;
        while (true) {
            String line = head + ",\"options\":[" + String.join(",", asked) + "],\"tried\":[" + String.join(",", failed) + "],\"complete\":false" + (cut == 0 ? "" : ",\"cut\":" + cut) + "}";
            if (line.length() <= LONGEST || asked.isEmpty() && failed.isEmpty()) return PREFIX + line;
            (never-- > 0 || failed.size() <= 1 && !asked.isEmpty() ? asked : failed).removeLast();
            cut++;
        }
    }

    /** The line for the end of the spell last told, or null with none open. */
    public String over(String player, long tick, String by) {
        tried.clear();
        if (open == 0) return null;
        String line = PREFIX + "{\"v\":1,\"player\":" + Json.string(player) + ",\"spell\":" + open + ",\"end\":true,\"tick\":" + tick + ",\"by\":" + Json.string(by) + "}";
        open = 0;
        return line;
    }

    private static String json(Entry e, UnaryOperator<String> clean) {
        return "{\"step\":" + words(e.step(), clean) + (e.why() == null ? "" : ",\"for\":" + words(e.why(), clean))
                + ",\"refused\":" + (e.refused() == null ? "null" : Json.string(e.refused().code()))
                + (e.detail().isEmpty() ? "" : ",\"detail\":" + words(e.detail(), clean)) + ",\"told\":" + e.told() + (e.times() == 0 ? "" : ",\"times\":" + e.times()) + "}";
    }

    private static String words(String text, UnaryOperator<String> clean) {
        String said = clean.apply(text == null ? "" : text);
        return Json.string(said.length() <= WORDS ? said : said.substring(0, WORDS - 3) + "...");
    }
}
