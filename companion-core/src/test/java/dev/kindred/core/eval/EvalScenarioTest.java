package dev.kindred.core.eval;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvalScenarioTest {
    @Test
    void theDesignsExampleReadsAsWritten() {
        var s = EvalScenario.parse("starters=Kindred,Sol,Echo; goal=nether; edits=on; ticks=144000; sprint=on; strategist=off; voice=off; keep=none");
        assertEquals(List.of("Kindred", "Sol", "Echo"), s.starters());
        assertEquals(EvalScenario.Goal.NETHER, s.goal());
        assertTrue(s.edits());
        assertEquals(144_000, s.ticks());
        assertTrue(s.sprint());
        assertFalse(s.strategist());
        assertFalse(s.voice());
        assertEquals(EvalScenario.Keep.NONE, s.keep());
        assertTrue(s.earned(), "Nothing handed out or kept: the earned scenario");
    }

    @Test
    void missingKeysTakeTheirDefaultsAndSpacesAndCaseDoNotMatter() {
        var s = EvalScenario.parse(" goal = END ;starters= sol , echo ;");
        assertEquals(List.of("Sol", "Echo"), s.starters());
        assertEquals(EvalScenario.Goal.END, s.goal());
        assertEquals(EvalScenario.DEFAULT_TICKS, s.ticks());
        assertTrue(s.edits() && s.sprint() && !s.strategist() && !s.voice());
        assertTrue(s.lessons(), "Its own lessons are on unless the scenario turns them off (E-46)");
        assertFalse(EvalScenario.parse("lessons=off").lessons());
        assertTrue(EvalScenario.parse("lessons=off").earned(), "Lessons off hand nothing out either");
        assertTrue(s.atlas() && !EvalScenario.parse("atlas=off").atlas(), "The atlas is on unless the scenario turns it off (F-30)");
        assertTrue(s.rescue() && !EvalScenario.parse("rescue=off").rescue(), "Rescue plans are on unless the scenario turns them off (F-29)");
        assertTrue(s.advice() && !EvalScenario.parse("strategist=on; advice=off").advice(), "Advice off asks for rescues alone");
    }

    @Test
    void editsOffOrKeptInventoryIsStaged() {
        assertFalse(EvalScenario.parse("edits=off").earned());
        assertFalse(EvalScenario.parse("keep=inventory").earned());
        assertTrue(EvalScenario.parse("goal=dragon; strategist=on; voice=on").earned(), "The model players hand nothing out");
    }

    @Test
    void whatItCannotSayIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse(""));
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("seed=12"), "an unknown key");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("goal=wither"), "an unknown goal");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("edits=yes"), "on or off only");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("ticks=lots"));
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("ticks=0"));
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("ticks=10000001"));
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("starters=Kindred,Steve"), "only the canonical three");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("starters=Sol,sol"), "a starter twice");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("goal=end; goal=nether"), "a key twice");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("starters="), "no starters");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("goal"), "not a pair");
    }

    @Test
    void itsTextReadsBackAsTheSameScenario() {
        var s = EvalScenario.parse("starters=Echo; goal=none; edits=off; ticks=200; sprint=off; strategist=on; voice=on; keep=inventory; lessons=off; atlas=off;"
                + " rescue=off; advice=off");
        assertEquals("starters=Echo; goal=none; edits=off; ticks=200; sprint=off; strategist=on; voice=on; keep=inventory; lessons=off; atlas=off;"
                + " rescue=off; advice=off", s.asText());
        assertEquals(s, EvalScenario.parse(s.asText()));
    }

    @Test
    void aResumeIsAskedForOpenlyAndOffUnlessSaid() {
        String before = "starters=Kindred; goal=none; edits=on; ticks=288000; sprint=on; strategist=off; voice=off; keep=none; lessons=on; atlas=on;"
                + " rescue=on; advice=on; cap=24";
        assertFalse(EvalScenario.parse(before).resume(), "Off unless the scenario says so (E-73)");
        assertEquals(before, EvalScenario.parse(before).asText(), "A line without the key reads back to the letter");
        assertEquals(EvalScenario.parse(before), EvalScenario.parse(before + "; resume=off"), "Said off is the same scenario");
        var s = EvalScenario.parse(before + "; resume=on");
        assertTrue(s.resume());
        assertEquals(EvalScenario.Goal.NONE, s.goal(), "It sets no goal");
        assertTrue(s.earned(), "It hands nothing out");
        assertEquals(before + "; resume=on", s.asText());
        assertEquals(s, EvalScenario.parse(s.asText()));
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("resume=yes"), "on or off only");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("resume=OPTIMAL_SURVIVAL"), "no playstyle is chosen here");
    }

    @Test
    void aFactionWorldIsAModeOfItsOwnAndReadsBack() {
        var s = EvalScenario.parse("goal=none; mode=factions; ticks=288000");
        assertEquals(EvalScenario.Mode.FACTIONS, s.mode());
        assertEquals(s, EvalScenario.parse(s.asText()));
        assertTrue(s.asText().endsWith("; mode=factions"), s.asText());
        assertTrue(s.earned(), "nothing handed out: a faction world is earned like any other");
        assertEquals(EvalScenario.Mode.SURVIVAL, EvalScenario.parse("goal=nether").mode(), "survival unless said");
        assertFalse(EvalScenario.parse("goal=nether").asText().contains("mode="), "a survival run's text as before");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("mode=skyblock"));
    }

    @Test
    void morePlayersByNameAndFoundersReadBack() {
        var s = EvalScenario.parse("starters=Kindred; players=Ada,Bram,Cleo; founders=2; mode=factions; goal=none");
        assertEquals(java.util.List.of("Kindred", "Ada", "Bram", "Cleo"), s.everyone());
        assertEquals(2, s.founders());
        assertEquals(s, EvalScenario.parse(s.asText()));
        assertTrue(s.asText().endsWith("; mode=factions; players=Ada,Bram,Cleo; founders=2"), s.asText());
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("players=Sol; mode=factions"), "a starter is named in starters");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("players=Ada,ada; mode=factions"), "a player twice");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("players=A!; mode=factions"), "not a name");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("starters=Kindred; founders=2; mode=factions"), "more founders than players");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("founders=1"), "founders only in a faction world");
    }

    @Test
    void nightsInBedAreOnUnlessSaidAndOffReadsBack() {
        assertTrue(EvalScenario.parse("goal=nether").sleep());
        var off = EvalScenario.parse("goal=nether; sleep=off");
        assertFalse(off.sleep());
        assertTrue(off.asText().endsWith("; sleep=off"), off.asText());
        assertEquals(off, EvalScenario.parse(off.asText()));
        assertFalse(EvalScenario.parse("goal=nether").asText().contains("sleep"), "the default is not written");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("sleep=maybe"));
    }

    @Test
    void theVoiceAndTheStrategistAreSeparateSwitches() {
        // RUNNER 2's keyed run (2026-11-14): strategist=off with voice=on consulted on the stance all the same.
        var voiceAlone = EvalScenario.parse("goal=none; mode=factions; strategist=off; voice=on");
        assertTrue(voiceAlone.voice());
        assertFalse(voiceAlone.askAdvice(), "No stance or question asked with the strategist off");
        assertFalse(voiceAlone.askRescue(), "No rescue asked with the strategist off");
        var both = EvalScenario.parse("goal=none; strategist=on; voice=on");
        assertTrue(both.askAdvice() && both.askRescue());
        var strategistAlone = EvalScenario.parse("goal=none; strategist=on; voice=off; advice=off");
        assertFalse(strategistAlone.askAdvice(), "advice=off still asks for rescues alone");
        assertTrue(strategistAlone.askRescue());
        assertFalse(EvalScenario.parse("goal=none").askAdvice(), "Neither, by default");
    }

    @Test
    void theDailyActivityCapIsOneToTwentyFourHoursAndOnlyWhenGiven() {
        // E-40c12a: the eval's operator policy, set openly; the same range the operator's command takes.
        var none = EvalScenario.parse("goal=dragon; ticks=288000");
        assertFalse(none.capSet(), "No key, no cap set: the product default stands");
        assertEquals(EvalScenario.NO_CAP, none.capHours());
        assertFalse(none.asText().contains("cap"), "an unset cap is not written");
        for (int hours : new int[] {1, 12, 24}) {
            var set = EvalScenario.parse("goal=dragon; cap=" + hours);
            assertTrue(set.capSet());
            assertEquals(hours, set.capHours());
            assertTrue(set.asText().endsWith("; cap=" + hours), set.asText());
            assertEquals(set, EvalScenario.parse(set.asText()), "reads back");
        }
        assertEquals(24, EvalScenario.parse("cap = 24 ; goal=dragon").capHours(), "spaces round it ignored");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("cap=0"), "under the range");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("cap=25"), "over the range");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("cap=-1"), "negative");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("cap=two"), "not a number");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("cap=2.5"), "whole hours only");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("cap=24h"), "no unit");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("cap="), "empty");
        assertThrows(IllegalArgumentException.class, () -> EvalScenario.parse("cap=24; cap=24"), "given twice");
    }
}
