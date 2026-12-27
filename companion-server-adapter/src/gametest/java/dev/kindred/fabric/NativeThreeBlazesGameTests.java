package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * In plain terms: a healthy AI player with a shield among three blazes, as a fortress often has them. Its shield must not stay up for good.
 *
 * Technical: F-25c6i23, the case THREE of {@link NativeBlazeRhythmGameTests}, by whose staging and verdict it is played (STAGED). Kept out of the suite: it is
 * for counts of deaths, a side against another, and no single play of it is sure.
 */
public final class NativeThreeBlazesGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRhythmThree", tickLimit = 3000)
    public void threeBlazesAreFoughtBetweenTheirShots(TestContext context) { NativeBlazeRhythmGameTests.run(context, "Rhythmthree", NativeBlazeRhythmGameTests.Case.THREE); }
}
