package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * In plain terms: a badly hurt AI player hides behind a wall, a blaze comes round it to within reach, and the player hides again
 * and lives.
 *
 * Technical: F-25c6i3f4's CLOSE, its staging and judgement in {@link NativeBlazeInReachGameTests}. With F-25c6i3f4 alone, in 5
 * of 40 plays the blaze, unseen, came round the end of the one-block wall and struck the hidden player or kept it in
 * sight, so it was run apart from the suite until F-25c6i3f2 answered that: 40 of 40.
 */
public final class NativeBlazeRoundWallGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRoundWall", tickLimit = 3800)
    public void hiddenBehindAWallWithTheBlazeComeRoundItToWithinReachItHidesAgainAndLives(TestContext context) {
        NativeBlazeInReachGameTests.run(context, "Blazeclose", NativeBlazeInReachGameTests.Case.CLOSE);
    }
}
