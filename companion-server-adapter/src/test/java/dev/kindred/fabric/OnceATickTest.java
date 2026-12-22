package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6j8: the plan's answer kept for its tick, planned afresh after an event. */
class OnceATickTest {
    @Test
    void askedTwiceInATickItPlansOnce() {
        var once = new OnceATick<String>();
        var plans = new AtomicInteger();
        assertEquals("a1", once.decide(100, () -> "a" + plans.incrementAndGet()));
        assertEquals("a1", once.decide(100, () -> "a" + plans.incrementAndGet()));
        assertEquals(1, plans.get());
        assertEquals("a2", once.decide(101, () -> "a" + plans.incrementAndGet()), "a new tick plans afresh");
    }

    /** The shape seen on 77681695: a task finishes, then the runtime evaluates twice in that tick. */
    @Test
    void aTaskFinishedThenTwoAsksInThatTickPlanOnceAfterTheFinish() {
        var once = new OnceATick<String>();
        var plans = new AtomicInteger();
        once.decide(358, () -> "before" + plans.incrementAndGet());
        assertEquals(1, plans.get());
        once.bump(); // the task finished, in the same tick
        assertEquals("after2", once.decide(358, () -> "after" + plans.incrementAndGet()));
        assertEquals("after2", once.decide(358, () -> "after" + plans.incrementAndGet()));
        assertEquals(2, plans.get(), "planned once after the finish, and not again");
    }

    @Test
    void eachEventPlansAfresh() {
        var once = new OnceATick<Integer>();
        var plans = new AtomicInteger();
        once.decide(5, plans::incrementAndGet);
        for (int event = 1; event <= 3; event++) {
            once.bump();
            assertFalse(once.kept(5));
            once.decide(5, plans::incrementAndGet);
            assertTrue(once.kept(5));
            once.decide(5, plans::incrementAndGet);
        }
        assertEquals(4, plans.get());
    }

    @Test
    void lookingNeverPlans() {
        var once = new OnceATick<String>();
        assertEquals(Optional.empty(), once.last(), "nothing kept yet: none");
        once.decide(7, () -> "seven");
        for (int i = 0; i < 20; i++) assertEquals(Optional.of("seven"), once.last());
        once.bump();
        assertEquals(Optional.of("seven"), once.last(), "the last answer, not a new plan");
    }

    @Test
    void anEmptyAnswerIsKeptToo() {
        var once = new OnceATick<Optional<String>>();
        var plans = new AtomicInteger();
        once.decide(9, () -> { plans.incrementAndGet(); return Optional.empty(); });
        once.decide(9, () -> { plans.incrementAndGet(); return Optional.of("x"); });
        assertEquals(1, plans.get());
    }
}
