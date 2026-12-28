package dev.kindred.fabric;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntFunction;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c4hp: which frame let go is remembered, and when it is taken up again. */
class KeptFramesTest {
    private static final String HERE = "minecraft:overworld", THERE = "minecraft:the_nether";
    private static final BlockPos FROM = new BlockPos(10, 0, 2);

    private static PortalRunCampaign.PortalSite site(int x) {
        return new PortalRunCampaign.PortalSite(new BlockPos(x, 0, 0), Direction.EAST, Direction.NORTH, new BlockPos(x + 1, 0, 2));
    }

    private static KeptFrames.Kept kept(int x, KeptFrames.Cause cause) { return new KeptFrames.Kept(site(x), HERE, FROM, cause, "why", null); }

    private static ToIntFunction<KeptFrames.Kept> standing(int cast) { return k -> cast; }

    private static Optional<KeptFrames.Kept> ask(KeptFrames frames, String world, BlockPos feet, int now, int there, boolean walk) {
        return frames.again(world, feet, now, standing(there), state -> false, k -> walk);
    }

    @Test
    void rememberedWithSixCastAndTakenUpFromElsewhereNearIt() {
        var frames = new KeptFrames();
        assertTrue(frames.letGo(kept(0, KeptFrames.Cause.PLACE), 5, standing(5)).isEmpty());
        assertTrue(frames.letGo(kept(0, KeptFrames.Cause.PLACE), 8, standing(8)).orElseThrow().startsWith("keeps"));
        assertTrue(ask(frames, HERE, new BlockPos(9, 0, 2), 0, 8, true).isEmpty(), "Two from where it let it go");
        assertTrue(ask(frames, HERE, new BlockPos(1, 0, 11), 0, 8, true).isEmpty(), "Nine from its stand");
        assertTrue(ask(frames, THERE, new BlockPos(1, 0, 4), 0, 8, true).isEmpty(), "The same numbers in another world");
        assertTrue(ask(frames, HERE, new BlockPos(1, 0, 4), 8, 8, true).isEmpty(), "As many in the one it works on");
        assertTrue(ask(frames, HERE, new BlockPos(1, 0, 4), 0, 5, true).isEmpty(), "Its obsidian counted again: five");
        assertEquals(site(0), ask(frames, HERE, new BlockPos(1, 0, 4), 7, 8, true).orElseThrow().site());
        assertTrue(frames.all().isEmpty());
    }

    @Test
    void onceAndThenForgotten() {
        var frames = new KeptFrames();
        frames.letGo(kept(0, KeptFrames.Cause.PLACE), 8, standing(8));
        assertTrue(ask(frames, HERE, new BlockPos(1, 0, 4), 0, 8, true).isPresent());
        assertTrue(frames.letGo(kept(0, KeptFrames.Cause.PLACE), 8, standing(8)).orElseThrow().startsWith("forgets"));
        assertTrue(frames.all().isEmpty());
        assertTrue(frames.cells(HERE).isEmpty(), "Its moulds with it");
    }

    @Test
    void aWalkNotFoundIsNotLookedForAgainFromThere() {
        var frames = new KeptFrames();
        frames.letGo(kept(0, KeptFrames.Cause.PLACE), 8, standing(8));
        int[] asked = {0};
        java.util.function.Predicate<KeptFrames.Kept> none = k -> { asked[0]++; return false; };
        for (int z : new int[]{4, 4, 5, 6}) assertTrue(frames.again(HERE, new BlockPos(1, 0, z), 0, standing(8), state -> false, none).isEmpty());
        assertEquals(1, asked[0]);
        assertTrue(frames.again(HERE, new BlockPos(1, 0, 7), 0, standing(8), state -> false, none).isEmpty());
        assertEquals(2, asked[0]);
    }

    @Test
    void waterForGoodAndABlockOnlyWithAToolForIt() {
        var frames = new KeptFrames();
        assertTrue(frames.letGo(kept(0, KeptFrames.Cause.FOR_GOOD), 9, standing(9)).orElseThrow().startsWith("forgets"));
        frames.letGo(kept(0, KeptFrames.Cause.BLOCK), 9, standing(9));
        assertTrue(ask(frames, HERE, new BlockPos(1, 0, 4), 0, 9, true).isEmpty());
        assertTrue(frames.again(HERE, FROM.add(-4, 0, 0), 0, standing(9), state -> true, k -> true).isPresent());
    }

    @Test
    void twoAtMostTheOneWithLeastCastGoes() {
        var frames = new KeptFrames();
        Map<PortalRunCampaign.PortalSite, Integer> cast = Map.of(site(0), 7, site(20), 6, site(40), 9);
        ToIntFunction<KeptFrames.Kept> standing = k -> cast.get(k.site());
        for (int x : new int[]{0, 20, 40}) frames.letGo(kept(x, KeptFrames.Cause.PLACE), cast.get(site(x)), standing);
        assertEquals(java.util.List.of(site(0), site(40)), frames.all().stream().map(KeptFrames.Kept::site).toList());
    }

    @Test
    void noNewSiteAcrossItTillNoRoomIsFoundForAMinute() {
        var frames = new KeptFrames();
        frames.letGo(kept(0, KeptFrames.Cause.PLACE), 8, standing(8));
        var behind = site(0).origin().offset(Direction.NORTH);
        var across = new PortalRunCampaign.PortalSite(behind, Direction.EAST, Direction.SOUTH, behind.add(1, 0, -2));
        assertTrue(KeptFrames.across(across, frames.cells(HERE)));
        assertFalse(KeptFrames.across(across, frames.cells(THERE)));
        assertFalse(KeptFrames.across(site(6), frames.cells(HERE)));
        assertFalse(frames.looked(false, HERE, 100));
        assertFalse(frames.looked(false, HERE, 100 + KeptFrames.NO_ROOM - 1));
        assertTrue(frames.looked(false, HERE, 100 + KeptFrames.NO_ROOM));
        assertFalse(KeptFrames.across(across, frames.cells(HERE)), "The moulds free");
        assertTrue(KeptFrames.across(site(0), frames.cells(HERE)), "The obsidian not");
    }

    @Test
    void takenFromItsOtherSideItHasHadItsTime() {
        var frames = new KeptFrames();
        frames.letGo(kept(0, KeptFrames.Cause.PLACE), 8, standing(8));
        frames.letGo(kept(20, KeptFrames.Cause.PLACE), 8, standing(8));
        var behind = new PortalRunCampaign.PortalSite(new BlockPos(3, 0, 0), Direction.WEST, Direction.SOUTH, new BlockPos(2, 0, -2));
        assertEquals(java.util.List.of(site(0)), frames.takenBy(behind, HERE).stream().map(KeptFrames.Kept::site).toList());
        assertEquals(java.util.List.of(site(20)), frames.all().stream().map(KeptFrames.Kept::site).toList());
        assertTrue(frames.letGo(kept(0, KeptFrames.Cause.PLACE), 9, standing(9)).orElseThrow().startsWith("forgets"));
    }
}
