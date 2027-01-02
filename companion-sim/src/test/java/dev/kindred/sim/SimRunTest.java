package dev.kindred.sim;

import dev.kindred.core.atlas.Priors;
import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: the simulator plays the same game from the same seed, and writes its log and result as the server
 * writes its own, so that the evaluation's scorer reads them unchanged.
 *
 * Technical: F-28. The line forms are {@code RunMetrics}'s own patterns, copied here (the module depends on
 * {@code companion-core} only); {@code tools/eval/score.py} running {@code RunMetrics} over the packs' logs is the
 * check that they agree.
 */
class SimRunTest {
    private static final Pattern STAMP = Pattern.compile("^\\[(\\d\\d):(\\d\\d):(\\d\\d)\\] \\[[^\\]]*\\](?: \\(Kindred\\)|:) (.*)$");
    private static final Pattern OUTCOME = Pattern.compile("^(\\S+) (native_\\w+) (COMPLETED|BLOCKED|CANCELLED)(?:: (.*?))?(?: \\[(.*)\\])?$");
    private static final Pattern GOAL = Pattern.compile("^(\\S+) goal at -?\\d+ -?\\d+ -?\\d+: ([^:]+)(?::.*)?$");

    private static SimRun.Result play(SimRun.Start start, long seed, long ticks) {
        return new SimRun(new SimRun.Config("test", seed, ticks, start, "Kindred"), Priors.standard()).run();
    }

    @Test
    void theSameSeedPlaysTheSameGame() {
        var first = play(SimRun.Start.FRESH, 7, 24_000);
        var second = play(SimRun.Start.FRESH, 7, 24_000);
        assertEquals(first.log(), second.log());
        assertEquals(first.json(), second.json());
        assertTrue(!play(SimRun.Start.FRESH, 8, 24_000).log().equals(first.log()), "another seed, another game");
    }

    @Test
    void itsLogIsInTheServersForms() {
        for (var start : SimRun.Start.values()) {
            var result = play(start, 3, 12_000);
            int goals = 0, outcomes = 0;
            for (String line : result.log().split("\n")) {
                var stamped = STAMP.matcher(line);
                assertTrue(stamped.matches(), "a server line: " + line);
                String text = stamped.group(4);
                if (text.contains(" goal at ")) {
                    assertTrue(GOAL.matcher(text).matches(), "a goal line: " + text);
                    goals++;
                } else if (text.matches("^\\S+ native_\\w+ .*")) {
                    assertTrue(OUTCOME.matcher(text).matches(), "a task's end: " + text);
                    outcomes++;
                }
            }
            assertTrue(goals > 0 && outcomes > 0, start + ": goals " + goals + ", task ends " + outcomes);
        }
    }

    @Test
    void itsResultIsAnEarnedEvaluationRecord() {
        var result = play(SimRun.Start.FRESH, 5, 24_000);
        String json = result.json();
        assertTrue(json.contains("\"kind\": \"earned\""), json);
        assertTrue(json.contains("\"Kindred\""), json);
        assertTrue(json.contains("\"wooden_tool\""), "a fresh start gets its first pickaxe within a game day: " + json);
        assertTrue(json.contains("\"complete\": true"), json);
    }

    /** The join shield is the native replay's unless it is switched off by name. */
    @Test
    void theJoinShieldIsTheReplaysUnlessSwitchedOff() {
        assertEquals(SimCorpus.JOIN_SHIELD, SimCorpus.joinShield(null));
        assertEquals(SimCorpus.JOIN_SHIELD, SimCorpus.joinShield("replay"));
        assertEquals(0, SimCorpus.joinShield("none"));
        assertThrows(IllegalArgumentException.class, () -> SimCorpus.joinShield("off"));
    }

    /** Hunger stops at ten health on Easy and at one on Normal; only on Hard does it kill. */
    @Test
    void hungerKillsOnlyOnHard() {
        var run = new SimRun(new SimRun.Config("hunger", 1, 100, SimRun.Start.FRESH, "Kindred"), Priors.standard());
        run.difficulty("easy");
        assertEquals(10, run.hungerFloor());
        run.difficulty("normal");
        assertEquals(1, run.hungerFloor());
        run.difficulty("hard");
        assertEquals(0, run.hungerFloor());
    }

    /** A hole's rim counts from two blocks over its feet: what the climb for water or logs goes on up to. */
    @Test
    void aRimIsGroundTwoOrMoreOverItsFeet() {
        assertEquals(0, rimAt(61), "on the flat");
        assertEquals(0, rimAt(60), "one down, a step it walks up");
        assertEquals(4, rimAt(59), "two down, open to the sky");
    }

    private static int rimAt(int y) {
        var world = SimWorld.staged(1);
        for (int x = 0; x < SimWorld.SIZE; x++) for (int z = 0; z < SimWorld.SIZE; z++) for (int h = 50; h <= 60; h++) world.set(x, h, z, SimWorld.Block.STONE);
        for (int h = y; h <= 60; h++) world.set(40, h, 40, SimWorld.Block.AIR);
        return new SimRun(new SimRun.Config("rim", 1, 100, SimRun.Start.FRESH, "Kindred"), Priors.standard(), world, new int[] {40, y, 40}, java.util.Map.of()).rimSides();
    }

    /**
     * Day ends and begins for the mobs as it does for the game's beds, known to open from 12542 to 23459 in clear weather and from 12010 to 23991 in rain.
     * At dusk the formula is a tick earlier: the game works the darkness out a tick before it is asked for.
     */
    @Test
    void dayIsTheGames() {
        for (long time : new long[] {0, 6000, 12_540, 23_460}) assertTrue(SimRun.daylight(time, 0) > 0, "clear, day at " + time);
        for (long time : new long[] {12_541, 18_000, 23_459}) assertEquals(0, SimRun.daylight(time, 0), "clear, no day at " + time);
        for (long time : new long[] {6000, 12_008, 23_992}) assertTrue(SimRun.daylight(time, 1) > 0, "rain, day at " + time);
        for (long time : new long[] {12_009, 23_991}) assertEquals(0, SimRun.daylight(time, 1), "rain, no day at " + time);
        assertEquals(0, SimRun.daylight(6000, 2), "thunder, no day at noon");
        assertEquals(1, SimRun.daylight(6000, 0));
    }

    /** A zombie in the sun lasts twenty seconds and more, not ten ticks; one under a roof, in the rain or a husk isn't touched. */
    @Test
    void aZombieInTheSunBurnsForManySeconds() {
        long sun = burnedAfter(0, 0, false);
        assertTrue(sun >= 200 && sun <= 600, "in the sun: " + sun);
        assertEquals(-1, burnedAfter(0, 1, false), "in the rain");
        assertEquals(-1, burnedAfter(-1, 0, false), "a husk");
        assertEquals(-1, burnedAfter(0, 0, true), "under a roof");
    }

    /** The tick at which a zombie walled in ten blocks off is gone, or -1 within a thousand. */
    private static long burnedAfter(int fire, int weather, boolean roofed) {
        var world = SimWorld.staged(1);
        world.tick = 3000;
        for (int x = 0; x < SimWorld.SIZE; x++) for (int z = 0; z < SimWorld.SIZE; z++) for (int h = 50; h <= 60; h++) world.set(x, h, z, SimWorld.Block.STONE);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int h = 61; h <= 63; h++) {
            if (dx != 0 || dz != 0) world.set(50 + dx, h, 40 + dz, SimWorld.Block.STONE);
        }
        if (roofed) world.set(50, 63, 40, SimWorld.Block.STONE);
        var run = new SimRun(new SimRun.Config("sun", 1, 2000, SimRun.Start.FRESH, "Kindred"), Priors.standard(), world, new int[] {40, 61, 40}, java.util.Map.of());
        run.mob("zombie", 50.5, 61, 40.5, 20, fire);
        run.weather(weather);
        for (long gone = 5; gone <= 1000; gone += 5) {
            run.mobsForTest(5);
            if (!run.hasMobForTest("zombie", 50, 40)) return gone;
        }
        return -1;
    }

    /** A drowned swims up at a player in the water by day or night, and by day leaves one on dry ground be (measured natively: mend-drowned.md). */
    @Test
    void aDrownedSwimsAtAPlayerInTheWaterAndSparesADryOneByDay() {
        long day = reachedAfter(3000, true), night = reachedAfter(18_000, true);
        assertTrue(day >= 200 && day <= 400, "by day, in the water, 14 blocks off and 8 down: " + day);
        assertTrue(night >= 200 && night <= 400, "by night: " + night);
        assertEquals(-1, reachedAfter(3000, false), "by day, on dry ground");
    }

    /** The tick at which a drowned on a tank's floor, 14 off and 8 down, is within two blocks of the player, or -1 within six hundred. */
    private static long reachedAfter(long time, boolean wet) {
        var world = SimWorld.staged(1);
        world.tick = time;
        for (int x = 30; x <= 60; x++) for (int z = 35; z <= 45; z++) for (int h = 50; h <= 61; h++) {
            boolean wall = x == 30 || x == 60 || z == 35 || z == 45 || h == 50;
            world.set(x, h, z, wall ? SimWorld.Block.STONE : SimWorld.Block.WATER);
        }
        if (!wet) for (int x = 31; x <= 42; x++) for (int z = 36; z <= 44; z++) world.set(x, 61, z, SimWorld.Block.STONE);
        var run = new SimRun(new SimRun.Config("tank", 1, 2000, SimRun.Start.FRESH, "Kindred"), Priors.standard(), world, new int[] {40, wet ? 60 : 62, 40}, java.util.Map.of());
        run.mob("drowned", 54.5, 52, 40.5, 20);
        for (long gone = 5; gone <= 600; gone += 5) {
            run.mobsForTest(5);
            if (run.nearestForTest() <= 2) return gone;
        }
        return -1;
    }
}
