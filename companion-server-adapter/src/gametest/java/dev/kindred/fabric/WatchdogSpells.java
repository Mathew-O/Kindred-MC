package dev.kindred.fabric;

import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * The campaign watchdog's own stuck spells on the End leg, as logged (F-25c6t1), for the fixtures that count spells there.
 * Every spell counted in {@code stuckSpells} logs one "Goal made no progress for N ticks near X, Y, Z" line: the leg's
 * (F-25c6k3) say " on its way to the End"; the watchdog's do not ("; trying …", "with nowhere else to go …", "; its move
 * elsewhere toward … goes on"). Since F-25c6t1 the watchdog times an End-leg step that gives out no headway, as the search
 * after a set-aside is: sealed in there, it counts one spell a clock. Each line is kept with the case's tick when logged.
 * A line names no player: it is this case's when the cell it was logged "near" is within {@value #SAME_CELL} of where this
 * case's body stands as it is logged (the campaign logs it from the body's own last feet, in the same tick), so a move
 * along of any length is followed, and no other case's body can stand there.
 */
final class WatchdogSpells {
    record Spell(int tick, String line) {}

    /** How far the logged cell may be from the body's block as it is logged: its last feet, at most a step behind. */
    static final int SAME_CELL = 2;

    private static final Pattern NEAR = Pattern.compile(" near (-?\\d+), (-?\\d+), (-?\\d+)[ ;]");
    private static final Pattern TARGET = Pattern.compile("(?:; trying|elsewhere toward) (-?\\d+), (-?\\d+), (-?\\d+) ");

    private final List<Spell> spells = new CopyOnWriteArrayList<>();
    private final List<Integer> setAside = new CopyOnWriteArrayList<>();
    private final List<Spell> moveEnds = new CopyOnWriteArrayList<>();

    private WatchdogSpells() {}

    /**
     * The watchdog's spell lines, and {@code name}'s "sets aside" lines, from now until the case ends, each stamped with
     * {@code tick} as it is logged.
     */
    static WatchdogSpells watch(TestContext context, String name, IntSupplier tick, Supplier<net.minecraft.entity.Entity> body) {
        var watched = new WatchdogSpells();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("watchdogSpells-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("Goal made no progress for ") && !line.contains(" on its way to the End")) {
                    var self = body.get();
                    BlockPos at = pos(NEAR, line);
                    if (self != null && at != null && at.getSquaredDistance(self.getBlockPos()) <= SAME_CELL * SAME_CELL) {
                        watched.spells.add(new Spell(tick.getAsInt(), line));
                    }
                } else if (line.startsWith(name + " sets aside ")) {
                    watched.setAside.add(tick.getAsInt());
                } else if (line.startsWith(name + " leg's move elsewhere to ") && line.contains(" ends after ")) {
                    watched.moveEnds.add(new Spell(tick.getAsInt(), line));
                }
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return watched;
    }

    /** This case's watchdog spells, in the order logged. */
    List<Spell> spells() {
        return List.copyOf(spells);
    }

    /** The tick of the first "sets aside" line, or -1. */
    int firstSetAside() {
        return setAside.isEmpty() ? -1 : setAside.getFirst();
    }

    /**
     * (iii) One a clock: the first of {@code dog} after the first set-aside, and no two closer than {@code clock} ticks of
     * the case.
     */
    void assertOneAClock(TestContext context, List<Spell> dog, long clock) {
        if (dog.isEmpty()) return;
        int aside = firstSetAside();
        context.assertTrue(aside >= 0 && dog.getFirst().tick() > aside, "The watchdog's first spell after the set-aside (at "
                + aside + "): " + describe(dog));
        for (int i = 1; i < dog.size(); i++) {
            context.assertTrue(dog.get(i).tick() - dog.get(i - 1).tick() >= clock, "No two watchdog spells closer than " + clock
                    + " ticks: " + describe(dog));
        }
    }

    /**
     * (iv) Each of {@code dog}'s moves along where it is, never home (F-25c6t1): its target at the spell's own height and
     * within {@link PortalRunCampaign#RELOCATE_SHORE} across of where the spell was, so never a place in another world. A
     * spell with nowhere else to go has no move, and no target to check.
     */
    static void assertAlong(TestContext context, List<Spell> dog) {
        for (Spell s : dog) {
            BlockPos at = pos(NEAR, s.line()), to = pos(TARGET, s.line());
            if (s.line().contains(" with nowhere else to go")) continue;
            context.assertTrue(at != null && to != null, "A watchdog move with a place and a target: " + s.line());
            double across = Math.hypot(to.getX() - at.getX(), to.getZ() - at.getZ());
            context.assertTrue(to.getY() == at.getY() && across <= PortalRunCampaign.RELOCATE_SHORE,
                    "The watchdog's move along where it is, never home: " + s.line());
        }
    }

    /**
     * The watchdog's moves on the End leg carried on by the leg for their clock (F-25c6t1): each "leg's move elsewhere …
     * ends" line comes at least {@code clock} ticks of the case after the watchdog's spell that began the move (the last of
     * {@code dog} before it). A move whose start the leg never took ended on its next pass, a tick or so after its spell.
     */
    void assertMovesRunTheirClock(TestContext context, List<Spell> dog, long clock) {
        for (Spell end : moveEnds) {
            Spell began = null;
            for (Spell s : dog) if (s.tick() <= end.tick()) began = s;
            if (began == null) continue;
            context.assertTrue(end.tick() - began.tick() >= clock, "The watchdog's move carried on for its clock: ended "
                    + (end.tick() - began.tick()) + " ticks after its spell, " + clock + " wanted; " + end.line() + " after " + began.line());
        }
    }

    /** The "leg's move elsewhere … ends" lines, each with its tick. */
    String describeMoveEnds() {
        return describe(moveEnds);
    }

    private static BlockPos pos(Pattern pattern, String line) {
        var m = pattern.matcher(line);
        return m.find() ? new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))) : null;
    }

    static String describe(List<Spell> dog) {
        return dog.stream().map(s -> s.tick() + ": " + s.line()).toList().toString();
    }

    /** One line: each spell's tick and line, and the set-asides' ticks. */
    String describe() {
        return "set aside at " + setAside + "; watchdog spells " + describe(spells());
    }
}
