package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** F-22c156c: a row not asked to go against the shore ends at land ahead as every row did before; one asked to does not. */
class NativeRowShoreTest {
    private static final boolean[] EITHER = {false, true};

    @Test
    void everyOtherRowEndsAtLandAheadAsBefore() {
        for (boolean land : EITHER) for (boolean fromLand : EITHER) for (boolean afloat : EITHER) {
            boolean before = land && (!fromLand || afloat);
            assertEquals(before, NativeRowSkill.endsAtShore(land, fromLand, afloat, false), "land " + land + ", from land " + fromLand + ", afloat " + afloat);
        }
    }

    @Test
    void aRowAgainstTheShoreIsNotEndedByLandAhead() {
        for (boolean land : EITHER) for (boolean fromLand : EITHER) for (boolean afloat : EITHER) {
            assertFalse(NativeRowSkill.endsAtShore(land, fromLand, afloat, true));
        }
    }

    @Test
    void theSettingIsOffUnlessAsked() {
        var described = NativePlayerSkills.descriptor("native_row");
        assertEquals(java.util.Set.of("x", "z"), described.requiredArguments());
        assertEquals(java.util.Set.of("range", "seconds", "land", "against"), described.optionalArguments());
    }
}
