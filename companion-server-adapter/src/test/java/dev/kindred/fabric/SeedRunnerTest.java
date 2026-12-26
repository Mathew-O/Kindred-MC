package dev.kindred.fabric;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What the search for seeds counts as its steps end (F-22c195). */
class SeedRunnerTest {
    private static final BlockPos TUFT = new BlockPos(3, 64, 5), NEXT = new BlockPos(4, 64, 6);

    private static PortalRunCampaign.Task breakAt(BlockPos at) {
        return new PortalRunCampaign.Task("native_break", Map.of("x", String.valueOf(at.getX()), "y", String.valueOf(at.getY()), "z", String.valueOf(at.getZ())),
                "Break grass for seeds");
    }

    @Test
    void aBreakAskedForThreeTimesCountsOnceAsItEnds() {
        var seeds = new SeedRunner(4);
        for (int i = 0; i < 3; i++) seeds.give(breakAt(TUFT), TUFT);
        assertEquals(0, seeds.breaks());
        seeds.finished(breakAt(TUFT), true);
        assertEquals(1, seeds.breaks());
        assertEquals(0, seeds.tries(TUFT));
    }

    @Test
    void aBreakBrokenOffAndAWalkThatDidNotGetThereAreTriesOfTheirTuft() {
        var seeds = new SeedRunner(4);
        seeds.give(breakAt(TUFT), TUFT);
        seeds.finished(breakAt(TUFT), false);
        var walk = new PortalRunCampaign.Task("native_goto", Map.of("x", "3", "y", "64", "z", "5", "range", "2.0"), "To the grass for seeds");
        // Asked again as it walked, the next step was another's: the walk's end is still the walk's.
        seeds.give(walk, TUFT);
        seeds.give(breakAt(NEXT), NEXT);
        seeds.finished(walk, false);
        assertEquals(2, seeds.tries(TUFT));
        assertEquals(0, seeds.tries(NEXT));
        assertEquals(0, seeds.breaks());
    }

    @Test
    void aStepThatIsNotItsOwnIsPassedOver() {
        var seeds = new SeedRunner(4);
        seeds.give(breakAt(TUFT), TUFT);
        // The wheat plot's own: no place in it at all.
        var swap = new PortalRunCampaign.Task("native_swap", Map.of("slot", "3"), "Take the hoe in hand");
        seeds.finished(swap, false);
        seeds.finished(swap, true);
        seeds.finished(breakAt(NEXT), false);
        assertEquals(0, seeds.breaks());
        assertEquals(0, seeds.tries(TUFT));
        assertEquals(0, seeds.tries(NEXT));
    }
}
