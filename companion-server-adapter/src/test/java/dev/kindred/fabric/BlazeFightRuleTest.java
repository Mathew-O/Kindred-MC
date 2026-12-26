package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: checks that a player too weak to go on with a blaze fight always leaves it, whatever it found out about
 * hiding places while it fought.
 *
 * Technical: {@link BlazeFightRule} (F-25c4fh): no give-up switches the break-off off in a running fight.
 */
class BlazeFightRuleTest {
    @Test
    void noGiveUpSwitchesTheBreakOffOffInARunningFight() {
        var rule = new BlazeFightRule();
        rule.started(100);
        assertTrue(rule.breaksOff(5, false));
        rule.nothingToGetBehind(110);
        assertTrue(rule.breaksOff(5, false));
        rule.noGain();
        assertTrue(rule.breaksOff(5, false));
        assertFalse(rule.breaksOff(5, true), "one in reach is struck");
        assertFalse(rule.breaksOff(6, false));
        rule.ended();
        assertFalse(rule.breaksOff(5, false));
    }

    @Test
    void aFightBegunWithNothingToGetBehindGoesOnAndTheNextIsAskedAfresh() {
        var rule = new BlazeFightRule();
        rule.nothingToGetBehind(100);
        assertTrue(rule.ruledOut(100 + BlazeWorn.NEITHER_FOR - 1));
        rule.started(101);
        assertFalse(rule.breaksOff(5, false));
        rule.ended();
        assertFalse(rule.ruledOut(100 + BlazeWorn.NEITHER_FOR));
        rule.started(100 + BlazeWorn.NEITHER_FOR);
        assertTrue(rule.breaksOff(5, false));
        rule.ended();
        rule.noGain();
        assertTrue(rule.ruledOut(10_000));
        rule.well();
        assertFalse(rule.ruledOut(10_000));
    }

    @Test
    void itLooksForCoverFortyTicksOnEnd() {
        var rule = new BlazeFightRule();
        assertFalse(rule.openTooLong(100));
        assertFalse(rule.openTooLong(139));
        assertTrue(rule.openTooLong(140));
        rule.sheltered();
        assertFalse(rule.openTooLong(150));
        assertFalse(rule.openTooLong(189));
    }
}
