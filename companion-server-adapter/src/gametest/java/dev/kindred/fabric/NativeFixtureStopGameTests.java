package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/** F-22c243: a test's player is not stopped before the test's own time is up. */
public final class NativeFixtureStopGameTests implements FabricGameTest {
    /**
     * In plain terms: a long test keeps its AI player for as long as the test may run.
     *
     * <p>Technical: F-22c243, from CI on #1153: a test of 12,500 ticks whose fixture was given no stop time had its runtime stopped at 8,000, and
     * a slow play then read a player that was gone. Fails when a fixture given none stops before its test's {@code tickLimit}.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fixtureStop", tickLimit = 12_500)
    public void aLongTestKeepsItsPlayerTillItsOwnTimeIsUp(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        context.assertTrue(f.stopsAt >= 12_500, "The runtime's stop at tick " + f.stopsAt + ", before the test's own end at 12500");
        f.runtime.stop();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
