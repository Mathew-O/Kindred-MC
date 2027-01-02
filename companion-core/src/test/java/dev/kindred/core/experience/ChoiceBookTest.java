package dev.kindred.core.experience;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static dev.kindred.core.experience.ChoiceBook.Source.ASSIGNED;
import static dev.kindred.core.experience.ChoiceBook.Source.DEFAULT_ROUTINE;
import static dev.kindred.core.experience.ChoiceBook.Source.RANKED_FIRST;
import static dev.kindred.core.experience.ChoiceBook.Source.UNKNOWN;
import static dev.kindred.core.experience.ExperienceEvent.GoalOrigin;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChoiceBookTest {
    private final UUID player = UUID.randomUUID();

    @Test
    void aSourceIsSaidOnlyWhereItCanBeTold() {
        assertEquals(ASSIGNED, ChoiceBook.source("goal:step", GoalOrigin.ASSIGNED, null, 2));
        assertEquals(DEFAULT_ROUTINE, ChoiceBook.source("goal:step", GoalOrigin.DEFAULT, null, 2));
        assertEquals(UNKNOWN, ChoiceBook.source("goal:step", GoalOrigin.UNKNOWN, null, 2));
        assertEquals(ASSIGNED, ChoiceBook.source("project:build", GoalOrigin.UNKNOWN, true, 1));
        assertEquals(DEFAULT_ROUTINE, ChoiceBook.source("project:build", GoalOrigin.ASSIGNED, false, 1));
        assertEquals(RANKED_FIRST, ChoiceBook.source("chore:equip", GoalOrigin.ASSIGNED, false, 2));
        assertEquals(UNKNOWN, ChoiceBook.source("project:ranch", GoalOrigin.DEFAULT, null, 2));
        assertEquals(UNKNOWN, ChoiceBook.source(ChoiceBook.kindOf("someOtherMethod"), GoalOrigin.ASSIGNED, false, 2));
    }

    @Test
    void aStartIsAChangeOfKindAndSaysWhatItCutShortAndTakesUp() {
        var open = Set.of("project:build");
        var first = new ChoiceBook();
        var start = first.chose(player, "project:build", open).orElseThrow();
        assertTrue(start.interrupted().isEmpty() && start.resumes() == 0);
        first.started(player, "project:build", 3);
        assertTrue(first.chose(player, "project:build", open).isEmpty(), "A further step of the same thing");
        var other = first.chose(player, "chore:equip", open).orElseThrow();
        assertEquals(3, other.interrupted().orElseThrow().sequence());
        first.started(player, "chore:equip", 5);
        var back = first.chose(player, "project:build", open).orElseThrow();
        assertTrue(back.interrupted().isEmpty(), "Nothing says the chore was still open");
        assertEquals(3, back.resumes());
        first.started(player, "project:build", 7);
        assertEquals(7, first.ended(player, "project:build").orElseThrow().sequence());
        assertTrue(first.ended(player, "project:build").isEmpty());
    }

    @Test
    void whatIsReplacedUnseenIsSaidAndADeathEndsAll() {
        var book = new ChoiceBook();
        book.chose(player, "project:build", Set.of());
        book.started(player, "project:build", 1);
        var next = book.chose(player, "need:night", Set.of()).orElseThrow();
        assertEquals(1, next.unseen().orElseThrow().sequence());
        book.started(player, "need:night", 2);
        book.chose(player, "goal:step", Set.of("need:night"));
        book.started(player, "goal:step", 3);
        assertEquals(2, book.died(player).size());
        assertTrue(book.died(player).isEmpty());
    }

    @Test
    void anotherPurposeOfTheGoalIsAStartAndPassesTheOneBefore() {
        var book = new ChoiceBook();
        book.chose(player, "goal:step", "gather.oak_log", Set.of());
        book.started(player, "goal:step", "gather.oak_log", 1);
        assertTrue(book.chose(player, "goal:step", null, Set.of()).isEmpty());
        var next = book.chose(player, "goal:step", "craft.crafting_table", Set.of()).orElseThrow();
        assertEquals("gather.oak_log", next.passed().orElseThrow().purpose());
        book.started(player, "goal:step", "craft.crafting_table", 2);
        book.chose(player, "chore:equip", null, Set.of("goal:step"));
        book.started(player, "chore:equip", 3);
        var back = book.chose(player, "goal:step", "craft.stone_pickaxe", Set.of()).orElseThrow();
        assertTrue(back.resumes() == 0 && back.passed().orElseThrow().sequence() == 2);
    }
}
