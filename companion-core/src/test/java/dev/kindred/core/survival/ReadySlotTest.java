package dev.kindred.core.survival;

import dev.kindred.core.survival.ReadySlot.Held;
import dev.kindred.core.survival.ReadySlot.Slot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** F-25c4fr: where a thing made ready goes on the hotbar. */
class ReadySlotTest {
    private static final long NOW = 10_000;

    private static Slot of(Held held) { return new Slot(held, ReadySlot.NEVER, ReadySlot.NEVER, false); }
    private static Slot readied(Held held, long ago) { return new Slot(held, NOW - ago, ReadySlot.NEVER, false); }
    private static Slot used(Held held, long ago) { return new Slot(held, ReadySlot.NEVER, NOW - ago, false); }
    private static Slot spared(Held held) { return new Slot(held, ReadySlot.NEVER, ReadySlot.NEVER, true); }

    /** Nine slots of tools kept to hand, all used just now, with {@code slots} put in from the first. */
    private static List<Slot> hotbar(Slot... slots) {
        var bar = new ArrayList<Slot>();
        for (int s = 0; s < 9; s++) bar.add(s < slots.length ? slots[s] : used(Held.KEPT, 1));
        return bar;
    }

    @Test
    void anEmptySlotFirst() {
        assertEquals(2, ReadySlot.choose(hotbar(of(Held.LOOSE), of(Held.BLOCK), of(Held.EMPTY), of(Held.BLOCK)), NOW));
    }

    @Test
    void thenALooseThingNotJustMadeReady() {
        assertEquals(1, ReadySlot.choose(hotbar(readied(Held.LOOSE, 5), of(Held.LOOSE), of(Held.BLOCK), of(Held.BLOCK)), NOW));
    }

    @Test
    void theTableAndTheGravelNeverShareASlot() {
        // Cobblestone in slot 0, and the table just made ready in slot 1: main gave slot 1 to the gravel, and back.
        assertEquals(0, ReadySlot.choose(hotbar(of(Held.BLOCK), readied(Held.BLOCK, 3)), NOW));
        // Both made ready, one of them now needed: neither goes while a tool not in use can.
        int slot = ReadySlot.choose(hotbar(readied(Held.BLOCK, 3), readied(Held.BLOCK, 6), used(Held.KEPT, 900)), NOW);
        assertEquals(2, slot);
    }

    @Test
    void theLastBlockGoesWhileAnotherStays() {
        assertEquals(1, ReadySlot.choose(hotbar(of(Held.BLOCK), of(Held.BLOCK)), NOW));
        assertNotEquals(0, ReadySlot.choose(hotbar(of(Held.BLOCK)), NOW), "the only block stays while a tool can go");
    }

    @Test
    void aBlockMadeReadyLongAgoIsNoLongerNeeded() {
        assertEquals(1, ReadySlot.choose(hotbar(of(Held.BLOCK), readied(Held.BLOCK, ReadySlot.NEEDED_TICKS + 1)), NOW));
        assertEquals(0, ReadySlot.choose(hotbar(of(Held.BLOCK), readied(Held.BLOCK, ReadySlot.NEEDED_TICKS)), NOW));
    }

    @Test
    void ofWhatIsLeftTheOneUsedLongestAgoTheLastOfEquals() {
        assertEquals(3, ReadySlot.choose(hotbar(used(Held.KEPT, 5), used(Held.KEPT, 50), used(Held.KEPT, 40), used(Held.KEPT, 90)), NOW));
        assertEquals(8, ReadySlot.choose(hotbar(), NOW));
    }

    @Test
    void aTorchOrTheOnlyBlockGoesOnlyWhenNothingElseCan() {
        assertEquals(8, ReadySlot.choose(hotbar(of(Held.TORCH), of(Held.BLOCK)), NOW));
        var bar = new ArrayList<Slot>();
        bar.add(of(Held.TORCH));
        for (int s = 1; s < 9; s++) bar.add(spared(Held.KEPT));
        assertEquals(0, ReadySlot.choose(bar, NOW));
    }

    @Test
    void theOnlyWaterBucketGoesAfterEverythingElseNotSpared() {
        // Used longest ago of all, as a bucket is, and still the last to go: after the tools, a torch and the only block.
        assertEquals(8, ReadySlot.choose(hotbar(of(Held.ONLY_WATER)), NOW));
        var bar = new ArrayList<Slot>();
        bar.add(of(Held.ONLY_WATER));
        bar.add(used(Held.TORCH, 1));
        for (int s = 2; s < 9; s++) bar.add(spared(Held.KEPT));
        assertEquals(1, ReadySlot.choose(bar, NOW), "the torch before the bucket");
        bar.set(1, used(Held.BLOCK, 1));
        assertEquals(1, ReadySlot.choose(bar, NOW), "the last block before the bucket");
    }

    @Test
    void whereWaterDoesNotStayPouredTheBucketGoesFirst() {
        assertEquals(3, ReadySlot.choose(hotbar(used(Held.KEPT, 900), of(Held.KEPT), of(Held.TORCH), used(Held.USELESS_WATER, 1)), NOW));
    }

    @Test
    void theOnlyFoodGoesAfterTheTools() {
        assertEquals(8, ReadySlot.choose(hotbar(of(Held.ONLY_FOOD)), NOW));
        var bar = new ArrayList<Slot>();
        bar.add(of(Held.ONLY_WATER));
        bar.add(of(Held.ONLY_FOOD));
        for (int s = 2; s < 9; s++) bar.add(spared(Held.KEPT));
        assertEquals(1, ReadySlot.choose(bar, NOW), "food can be readied again from the bag; a fall does not wait");
    }

    @Test
    void theBucketFromTheBagTakesAFreeSlotOrWhatIsNotNeeded() {
        assertEquals(2, ReadySlot.forWater(hotbar(of(Held.KEPT), of(Held.TORCH), of(Held.EMPTY)), NOW));
        assertEquals(3, ReadySlot.forWater(hotbar(spared(Held.KEPT), of(Held.ONLY_FOOD), of(Held.TORCH), used(Held.KEPT, 900)), NOW));
    }

    @Test
    void theBucketFromTheBagNeverTakesTheSwordsTheOnlyFoodsOrANeededSlot() {
        var bar = new ArrayList<Slot>();
        bar.add(spared(Held.KEPT));
        bar.add(of(Held.ONLY_FOOD));
        for (int s = 2; s < 9; s++) bar.add(readied(Held.TORCH, s));
        assertEquals(-1, ReadySlot.forWater(bar, NOW));
        bar.set(4, of(Held.TORCH));
        assertEquals(4, ReadySlot.forWater(bar, NOW));
    }

    @Test
    void aToolFetchedPassesOverTheBucketThenTheSwordAndTheOnlyFood() {
        assertEquals(8, ReadySlot.forTool(9, s -> false, s -> s == 8, s -> false), "no bucket there: the last slot, as ever");
        assertEquals(7, ReadySlot.forTool(9, s -> s == 8, s -> false, s -> false));
        assertEquals(5, ReadySlot.forTool(9, s -> s == 8, s -> s == 7, s -> s == 6));
        assertEquals(6, ReadySlot.forTool(9, s -> s == 8, s -> s != 6, s -> s == 6), "all swords but the food: the food, not a sword");
        assertEquals(8, ReadySlot.forTool(9, s -> s == 8, s -> true, s -> false), "swords everywhere: the last after all");
    }

    @Test
    void aSwordOrTheToolInHandIsNeverPutAway() {
        // The spared ones were used longest ago of all, and still stay.
        assertEquals(4, ReadySlot.choose(hotbar(spared(Held.KEPT), spared(Held.KEPT), used(Held.KEPT, 10), used(Held.KEPT, 20), used(Held.KEPT, 30)), NOW));
    }

    @Test
    void withEverythingNeededTheOneMadeReadyLongestAgo() {
        var bar = new ArrayList<Slot>();
        for (int s = 0; s < 9; s++) bar.add(s == 0 ? spared(Held.KEPT) : readied(s == 5 ? Held.BLOCK : Held.TORCH, s == 5 ? 500 : 10 + s));
        assertEquals(5, ReadySlot.choose(bar, NOW));
    }

    @Test
    void freeGivesNothingUpThatIsKeptToHand() {
        assertEquals(-1, ReadySlot.free(hotbar(of(Held.BLOCK)), NOW));
        assertEquals(-1, ReadySlot.free(hotbar(readied(Held.BLOCK, 3), readied(Held.BLOCK, 6)), NOW));
    }
}
