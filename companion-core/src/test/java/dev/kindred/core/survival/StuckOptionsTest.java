package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class StuckOptionsTest {
    private static final UnaryOperator<String> AS_IS = UnaryOperator.identity();
    private final StuckOptions options = new StuckOptions();

    private static StuckOptions.Moment at(int spell) {
        return new StuckOptions.Moment("Echo", spell, 120526, 116926, -121, 20, 43, "overworld", "End: Prepare", 11.9f, 12, true, "waiting for a feasible step");
    }

    @Test void theWholeLineAsItsReadersTakeIt() {
        options.begin();
        options.refused("SEEK_FOOD", "look for animals", StuckOptions.Refused.NIGHT, "", 120526);
        options.noTask("CRAFT", "shield", "", 120526);
        options.gave("MINE_IRON", "iron", 120526);
        options.notAsked("GATHER_STONE", "stone", 120526);
        options.failed("Back to where it saw iron ore at -51, -28, -72", "No walkable route toward -74, -13, -34", 120400);
        assertEquals("stuck options: {\"v\":1,\"player\":\"Echo\",\"spell\":7,\"tick\":120526,\"since\":116926,\"at\":[-121,20,43],\"world\":\"overworld\","
                + "\"stage\":\"End: Prepare\",\"health\":11.9,\"food\":12,\"night\":true,\"running\":\"waiting for a feasible step\",\"options\":["
                + "{\"step\":\"SEEK_FOOD\",\"for\":\"look for animals\",\"refused\":\"night\",\"told\":120526},"
                + "{\"step\":\"CRAFT\",\"for\":\"shield\",\"refused\":\"no_task\",\"told\":120526},"
                + "{\"step\":\"MINE_IRON\",\"for\":\"iron\",\"refused\":null,\"told\":120526},"
                + "{\"step\":\"GATHER_STONE\",\"for\":\"stone\",\"refused\":\"not_asked\",\"told\":120526}],\"tried\":["
                + "{\"step\":\"Back to where it saw iron ore at -51, -28, -72\",\"refused\":\"no_route\",\"detail\":\"No walkable route toward -74, -13, -34\",\"told\":120400,\"times\":1}],\"complete\":false}",
                options.spell(at(7), AS_IS));
    }

    @Test void wordsToldTodayHaveTheirCode() {
        assertEquals(StuckOptions.Refused.NO_ROUTE, StuckOptions.of("No walkable route toward 1, 2, 3"));
        assertEquals(StuckOptions.Refused.NO_ROUTE, StuckOptions.of("Route to 1, 2, 3 lost"));
        assertEquals(StuckOptions.Refused.MAY_NOT_DIG, StuckOptions.of("EAST can't be broken from here, by tool or hand, 1, 2, 3"));
        assertEquals(StuckOptions.Refused.MAY_NOT_DIG, StuckOptions.of("the block over its head one it may not dig"));
        assertEquals(StuckOptions.Refused.OTHER, StuckOptions.of("Another faction's land, or a safe zone"));
        options.begin();
        options.noTask("DIG", "down", "WEST can't be broken from here", 5);
        assertTrue(options.spell(at(1), AS_IS).contains("\"refused\":\"may_not_dig\""));
    }

    @Test void aStepThatFailsAgainIsKeptOnceAndOnlyTheLatestEight() {
        for (int i = 0; i < 500; i++) options.failed("Walk to iron at " + i + ", 5, 6", "No walkable route toward " + i + ", 5, 6", i);
        String once = options.spell(at(1), AS_IS);
        assertEquals(1, once.split("no_route", -1).length - 1);
        assertTrue(once.contains("\"told\":499,\"times\":500"));
        for (char c = 'a'; c < 'k'; c++) options.failed("Step " + c, "refused", 600 + c);
        String line = options.spell(at(2), AS_IS);
        assertEquals(StuckOptions.TRIED, line.split("\"step\"", -1).length - 1);
        assertTrue(line.contains("Step j") && line.contains("Step c") && !line.contains("Step b"), line);
    }

    @Test void aNewPlanForgetsTheStepsAndNotTheFailures() {
        options.begin();
        options.refused("HUNT", "food", StuckOptions.Refused.NIGHT, "", 1);
        options.failed("Walk to iron", "No walkable route", 2);
        options.begin();
        String line = options.spell(at(1), AS_IS);
        assertTrue(line.contains("\"options\":[]") && line.contains("Walk to iron"), line);
    }

    @Test void aLongLineLosesWholeEntriesAndSaysHowMany() {
        options.begin();
        for (int i = 0; i < 60; i++) options.refused("STEP_" + i, "w".repeat(300), StuckOptions.Refused.OTHER, "\"".repeat(300), i);
        for (char c = 'a'; c < 'i'; c++) options.failed(c + "x".repeat(300), "y".repeat(300), c);
        String line = options.spell(at(1), AS_IS);
        assertTrue(line.length() <= StuckOptions.LONGEST + StuckOptions.PREFIX.length(), "" + line.length());
        assertTrue(line.matches(".*\"cut\":[1-9]\\d*}"), line);
        assertTrue(line.contains("\"told\":104"), "The latest failure is the last to go");
    }

    @Test void whatWasNeverAskedGoesFirstThenTheOldestFailures() {
        options.begin();
        options.refused("HUNT", "food", StuckOptions.Refused.NIGHT, "", 1);
        for (int i = 0; i < 20; i++) options.notAsked("LATER_" + i, "w".repeat(100), 1);
        for (char c = 'a'; c < 'i'; c++) options.failed("Step " + c, "y".repeat(100), c);
        String line = options.spell(at(1), AS_IS);
        for (char c = 'a'; c < 'i'; c++) assertTrue(line.contains("Step " + c), "Every failure kept while a step never asked is there to drop");
        assertTrue(line.contains("HUNT") && line.contains("LATER_0") && !line.contains("LATER_19"), line);
        options.begin();
        for (char c = 'a'; c < 'i'; c++) options.failed("Step " + c + "x".repeat(150), "y".repeat(150), c);
        for (int i = 0; i < 6; i++) options.refused("KEPT_" + i, "w".repeat(100), StuckOptions.Refused.NO_TASK, "", 1);
        line = options.spell(at(2), AS_IS);
        assertTrue(line.contains("KEPT_5") && line.contains("Step h") && !line.contains("Step a"), line);
    }

    @Test void failuresAreCountedFromWhereTheClockBegan() {
        options.failed("Walk to iron", "No walkable route", 1);
        options.over("Echo", 2, "gain");
        options.failed("Walk to iron", "No walkable route", 3);
        options.failed("Walk to iron", "No walkable route", 4);
        assertTrue(options.spell(at(1), AS_IS).contains("\"times\":2"));
        assertTrue(options.spell(at(2), AS_IS).contains("\"tried\":[]"));
    }

    @Test void itsEndIsSaidOnceAndNeverWithoutASpell() {
        assertNull(options.over("Echo", 10, "gain"));
        options.spell(at(7), AS_IS);
        assertEquals("stuck options: {\"v\":1,\"player\":\"Echo\",\"spell\":7,\"end\":true,\"tick\":130000,\"by\":\"gain\"}", options.over("Echo", 130000, "gain"));
        assertNull(options.over("Echo", 130001, "gain"));
    }

    @Test void peoplesNamesAreTakenOutOfEveryFreeWord() {
        options.begin();
        options.refused("FOLLOW_UP", "bread for Alex", StuckOptions.Refused.OTHER, "Alex is away", 1);
        options.failed("Walk to Alex", "Alex moved", 2);
        var moment = new StuckOptions.Moment("Echo", 1, 2, 1, 0, 0, 0, "overworld", "Iron", 20, 20, false, "Hand it to Alex");
        assertFalse(options.spell(moment, text -> text.replace("Alex", "a person")).contains("Alex"));
    }
}
