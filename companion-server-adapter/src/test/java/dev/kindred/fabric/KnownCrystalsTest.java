package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** F-22c135k1: the crystals seen this visit, dropped once a place is seen empty, cleared on leaving or dying. */
class KnownCrystalsTest {
    private static final KnownCrystals.Place AT = new KnownCrystals.Place(40.5, 85, 0.5);

    @Test
    void aPlaceSeenEmptyDropsItsCrystal() {
        var store = new KnownCrystals();
        UUID one = UUID.randomUUID(), two = UUID.randomUUID();
        store.seen(one, AT);
        store.seen(two, new KnownCrystals.Place(-40.5, 90, 3.5));
        assertTrue(store.seenEmpty(one));
        assertFalse(store.knows(one));
        assertTrue(store.knows(two), "the other kept");
        assertFalse(store.seenEmpty(one), "dropped once");
    }

    @Test
    void aDroppedCrystalIsNotChosenAgainUntilSeen() {
        var store = new KnownCrystals();
        UUID gone = UUID.randomUUID(), other = UUID.randomUUID();
        store.seen(gone, AT);
        store.seenEmpty(gone);
        store.seen(other, new KnownCrystals.Place(0.5, 90, 42.5));
        assertFalse(store.known().containsKey(gone), "not among the decisions' crystals after the drop");
        assertEquals(1, store.size());
        store.seen(gone, AT);
        assertTrue(store.knows(gone), "only a new sight brings it back");
    }

    @Test
    void leavingTheEndOrDyingForgetsThemAll() {
        var store = new KnownCrystals();
        for (int i = 0; i < 5; i++) store.seen(UUID.randomUUID(), AT);
        store.clear();
        assertEquals(0, store.size());
        assertTrue(store.known().isEmpty());
    }

    @Test
    void itHoldsAtMostItsBoundTheEldestFirstOut() {
        var store = new KnownCrystals();
        UUID first = UUID.randomUUID();
        store.seen(first, AT);
        for (int i = 0; i < KnownCrystals.MAX; i++) store.seen(UUID.randomUUID(), AT);
        assertEquals(KnownCrystals.MAX, store.size());
        assertFalse(store.knows(first));
    }

    @Test
    void seenAgainItsPlaceIsUpToDate() {
        var store = new KnownCrystals();
        UUID one = UUID.randomUUID();
        store.seen(one, AT);
        var moved = new KnownCrystals.Place(41.5, 85, 0.5);
        store.seen(one, moved);
        assertEquals(moved, store.known().get(one));
        assertEquals(1, store.size());
    }
}
