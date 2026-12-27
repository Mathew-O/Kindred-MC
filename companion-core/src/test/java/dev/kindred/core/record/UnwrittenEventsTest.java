package dev.kindred.core.record;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

/**
 * In plain terms: checks that what the server asked to be written goes into its facts in the order asked, whichever
 * write is told first and whichever fails (F-22c212). Each case is played on the old way too, which gets it wrong.
 */
class UnwrittenEventsTest {
    private static final String A = "w:0:0", B = "w:1:0";
    private long id = 1;

    /** One way of keeping them: how a write is asked for, told as ended, and read over the facts. */
    private interface Way {
        void asked(List<WorldEvent> drafts, CompletableFuture<List<WorldEvent>> write);
        void told(List<WorldEvent> drafts, CompletableFuture<List<WorldEvent>> write);
        Map<String, String> land();
        List<Long> applied();
    }

    private static final class Now implements Way {
        final UnwrittenEvents events = new UnwrittenEvents();
        Ledgers facts = Ledgers.EMPTY;
        final List<Long> ids = new ArrayList<>();
        @Override public void asked(List<WorldEvent> drafts, CompletableFuture<List<WorldEvent>> write) { events.asked(drafts, write); }
        @Override public void told(List<WorldEvent> drafts, CompletableFuture<List<WorldEvent>> write) {
            events.settle(e -> { facts = facts.apply(e); ids.add(e.id()); });
        }
        @Override public Map<String, String> land() { return events.over(facts).claims(); }
        @Override public List<Long> applied() { return ids; }
    }

    /** As it was in PlayerRuntime: a callback took as many events off the front as its own write had. */
    private static final class Before implements Way {
        final ArrayDeque<WorldEvent> unwritten = new ArrayDeque<>();
        Ledgers facts = Ledgers.EMPTY;
        final List<Long> ids = new ArrayList<>();
        @Override public void asked(List<WorldEvent> drafts, CompletableFuture<List<WorldEvent>> write) { unwritten.addAll(drafts); }
        @Override public void told(List<WorldEvent> drafts, CompletableFuture<List<WorldEvent>> write) {
            for (int i = 0; i < drafts.size(); i++) unwritten.pollFirst();
            if (write.isCompletedExceptionally()) return;
            for (var e : write.join()) { facts = facts.apply(e); ids.add(e.id()); }
        }
        @Override public Map<String, String> land() {
            var state = facts;
            for (var e : unwritten) state = state.apply(e);
            return state.claims();
        }
        @Override public List<Long> applied() { return ids; }
    }

    private static WorldEvent land(String kind, String place, String who) {
        return WorldEvent.recorded(0, 1, "w", kind, null, who, place, Map.of());
    }

    private CompletableFuture<List<WorldEvent>> written(List<WorldEvent> drafts) {
        return CompletableFuture.completedFuture(drafts.stream().map(d -> d.withId(id++)).toList());
    }

    private static CompletableFuture<List<WorldEvent>> refused() {
        return CompletableFuture.failedFuture(new IllegalArgumentException("Unregistered event kind"));
    }

    /** Red claims, then lets go; both are written, and the second is told first. What the facts say in between, and at the end. */
    private List<Object> secondToldFirst(Way way) {
        var claim = List.of(land(ClaimLedger.CLAIM, A, "red"));
        var release = List.of(land(ClaimLedger.UNCLAIM, A, "red"));
        var one = written(claim);
        var two = written(release);
        way.asked(claim, one);
        way.asked(release, two);
        way.told(release, two);
        var between = way.land();
        way.told(claim, one);
        return List.of(between, way.land(), List.copyOf(way.applied()));
    }

    @Test
    void theSecondToldFirstTheyStillGoInAsAsked() {
        List<Object> right = List.of(Map.of(), Map.of(), List.of(1L, 2L));
        assertEquals(right, secondToldFirst(new Now()));
        id = 1;
        assertEquals(List.of(Map.of(), Map.of(A, "red"), List.of(2L, 1L)), secondToldFirst(new Before()), "the old way kept land let go");
    }

    /** The first still being written, the second ended and told: it waits, and the facts have both meanwhile. */
    private List<Object> secondEndedFirst(Way way) {
        var claim = List.of(land(ClaimLedger.CLAIM, A, "red"));
        var other = List.of(land(ClaimLedger.CLAIM, B, "blue"));
        var one = new CompletableFuture<List<WorldEvent>>();
        way.asked(claim, one);
        var two = CompletableFuture.completedFuture(List.of(other.getFirst().withId(2)));
        way.asked(other, two);
        way.told(other, two);
        var between = way.land();
        one.complete(List.of(claim.getFirst().withId(1)));
        way.told(claim, one);
        return List.of(between, way.land(), List.copyOf(way.applied()));
    }

    @Test
    void oneThatEndedWaitsForTheOneAskedBeforeIt() {
        var both = Map.of(A, "red", B, "blue");
        assertEquals(List.of(both, both, List.of(1L, 2L)), secondEndedFirst(new Now()));
        assertEquals(List.of(Map.of(B, "blue"), both, List.of(2L, 1L)), secondEndedFirst(new Before()), "the old way lost the first in between");
    }

    /** The first is refused as it is written, the second is not; the second is told first. */
    private List<Object> firstFails(Way way) {
        var claim = List.of(land(ClaimLedger.CLAIM, A, "red"));
        var other = List.of(land(ClaimLedger.CLAIM, B, "blue"));
        var one = refused();
        var two = written(other);
        way.asked(claim, one);
        way.asked(other, two);
        way.told(other, two);
        var between = way.land();
        way.told(claim, one);
        return List.of(between, way.land());
    }

    @Test
    void theFirstFailedOnlyTheSecondGoesIn() {
        assertEquals(List.of(Map.of(B, "blue"), Map.of(B, "blue")), firstFails(new Now()));
        // The old way came to the same here: it dropped the first's draft for the second's, and the second's for the first's.
        assertEquals(List.of(Map.of(B, "blue"), Map.of(B, "blue")), firstFails(new Before()));
    }

    /** A batch refused at once, behind one still being written. */
    private List<Object> refusedBehindAWrite(Way way) {
        var claim = List.of(land(ClaimLedger.CLAIM, A, "red"));
        var odd = List.of(land("not_a_kind", B, "blue"));
        var one = new CompletableFuture<List<WorldEvent>>();
        way.asked(claim, one);
        var two = refused();
        way.asked(odd, two);
        way.told(odd, two);
        var between = way.land();
        one.complete(List.of(claim.getFirst().withId(1)));
        way.told(claim, one);
        return List.of(between, way.land(), List.copyOf(way.applied()));
    }

    @Test
    void oneRefusedAtOnceTakesNothingFromTheOneBeforeIt() {
        var red = Map.of(A, "red");
        assertEquals(List.of(red, red, List.of(1L)), refusedBehindAWrite(new Now()));
        assertEquals(List.of(Map.of(), red, List.of(1L)), refusedBehindAWrite(new Before()), "the old way lost the first in between");
    }

    /** Three batches of one, three and two events, told last first; the middle one still being written at first. */
    private List<Object> batches(Way way) {
        var one = List.of(land(ClaimLedger.CLAIM, A, "red"));
        var three = List.of(land(ClaimLedger.UNCLAIM, A, "red"), land(ClaimLedger.CLAIM, A, "blue"), land(ClaimLedger.CLAIM, B, "blue"));
        var two = List.of(land(ClaimLedger.CAPTURE, A, "green"), land(ClaimLedger.UNCLAIM, B, "blue"));
        var first = CompletableFuture.completedFuture(List.of(one.getFirst().withId(1)));
        var middle = new CompletableFuture<List<WorldEvent>>();
        var last = CompletableFuture.completedFuture(List.of(two.getFirst().withId(5), two.getLast().withId(6)));
        way.asked(one, first);
        way.asked(three, middle);
        way.asked(two, last);
        way.told(two, last);
        var between = way.land();
        way.told(one, first);
        middle.complete(List.of(three.get(0).withId(2), three.get(1).withId(3), three.get(2).withId(4)));
        way.told(three, middle);
        return List.of(between, way.land(), List.copyOf(way.applied()));
    }

    @Test
    void batchesOfAnySizeGoInWholeAndInOrder() {
        var green = Map.of(A, "green");
        assertEquals(List.of(green, green, List.of(1L, 2L, 3L, 4L, 5L, 6L)), batches(new Now()));
        assertNotEquals(green, batches(new Before()).get(1), "the old way ended with other land");
    }

    @Test
    void toldTwiceOrWithNothingAskedNothingHappens() {
        var way = new Now();
        way.told(List.of(), null);
        var claim = List.of(land(ClaimLedger.CLAIM, A, "red"));
        var one = written(claim);
        way.asked(claim, one);
        way.told(claim, one);
        way.told(claim, one);
        assertEquals(List.of(1L), way.applied());
        assertEquals(Map.of(A, "red"), way.land());
    }
}
