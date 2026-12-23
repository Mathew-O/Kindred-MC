package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-25c6p3: which part of the turn-back rule holds, three turn backs a visit, and each one's line as it ends. */
final class PiglinTurnBackTest {
    @Test
    void noArmourOrUnderTwelveHealthTurnsBackAndNothingElse() {
        assertEquals(PiglinTurnBack.Part.NO_ARMOUR, PiglinTurnBack.part(0, 20));
        assertEquals(PiglinTurnBack.Part.UNDER_12, PiglinTurnBack.part(6, 11.8f));
        assertEquals(PiglinTurnBack.Part.BOTH, PiglinTurnBack.part(0, 8.1f));
        assertNull(PiglinTurnBack.part(6, 18));
        assertNull(PiglinTurnBack.part(1, 12));
    }

    @Test
    void threeTurnBacksAVisitAndTheCountStartsAgainOutOfTheNether() {
        var turn = new PiglinTurnBack();
        long now = 0;
        for (int i = 0; i < PiglinTurnBack.PER_VISIT; i++) {
            assertTrue(turn.allowed());
            turn.turned(now, PiglinTurnBack.Part.NO_ARMOUR, 20, 0, 0, "seen within 8 1", "3.0");
            // Its steps within the gap are the same turn back.
            turn.turned(now + 40, PiglinTurnBack.Part.NO_ARMOUR, 18, 0, 0, "seen within 8 1", "5.0");
            assertTrue(turn.allowed(), "a turn back under way goes on");
            now += 40 + PiglinTurnBack.SPELL_GAP + 1;
            String line = turn.tick(now, true, 0, 18, () -> "seen within 8 0", () -> "9.0");
            assertTrue(line.contains("from its entry 3.0 at the start, 9.0 at the end; ended after 40 ticks, alive at 18.0 health"), line);
        }
        assertEquals(PiglinTurnBack.PER_VISIT, turn.turns());
        assertFalse(turn.allowed());
        assertNull(turn.tick(now + 1, false, 0, 20, () -> "", () -> ""));
        assertTrue(turn.allowed());
        assertEquals(0, turn.turns());
    }

    @Test
    void aTurnBackItDiedInOrThatEndedInAFightSaysSo() {
        var turn = new PiglinTurnBack();
        turn.turned(10, PiglinTurnBack.Part.UNDER_12, 9.5f, 6, 2, "seen within 8 2", "unknown");
        String died = turn.tick(30, true, 3, 0, () -> "", () -> "");
        assertTrue(died.startsWith("turn back 1 of 3 this visit (under 12 health): health 9.5, armour 6; seen within 8 2; from its entry unknown"), died);
        assertTrue(died.endsWith("ended after 20 ticks, died"), died);
        turn.turned(500, PiglinTurnBack.Part.NO_ARMOUR, 15, 0, 3, "seen within 8 1", "4.0");
        assertTrue(turn.end(520, "in a fight at 12.0 health", "6.0").endsWith("in a fight at 12.0 health"));
        assertNull(turn.end(521, "again", ""), "told once");
    }

    /** Armoured, begun at 11.8 and healed to 12.1 on the way: it goes on, and the next blow does not begin a second. */
    @Test
    void oneUnderWayGoesOnAtTwelveOrMoreAndKeepsItsFirstPart() {
        var turn = new PiglinTurnBack();
        turn.turned(0, PiglinTurnBack.part(6, 11.8f), 11.8f, 6, 0, "seen within 8 1", "2.0");
        assertNull(PiglinTurnBack.part(6, 12.1f), "the rule alone no longer holds at 12.1");
        assertTrue(turn.underWay());
        assertTrue(turn.allowed(), "one under way goes on whatever its health");
        turn.turned(60, null, 12.1f, 6, 0, "", "");
        assertEquals(1, turn.turns(), "its later steps are the same turn back");
        String line = turn.end(80, "in a fight at 11.0 health", "8.0");
        assertTrue(line.startsWith("turn back 1 of 3 this visit (under 12 health): health 11.8, armour 6"), line);
    }

    /** With none under way, at 12 or more and armoured nothing begins one. */
    @Test
    void aNewOneIsNotBegunAtTwelveOrMoreArmoured() {
        var turn = new PiglinTurnBack();
        assertFalse(turn.underWay());
        assertNull(PiglinTurnBack.part(6, 12));
        assertNull(PiglinTurnBack.part(15, 20));
        assertEquals(0, turn.turns());
    }
}
