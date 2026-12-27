package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * Two of F-25c4fm's four cases, STAGED as {@link NativeWalkOrClimbGameTests}, run apart from the suite: main passed both before
 * F-35c3 too, only with many changes between the climb and the way to the portal, so their result guards nothing its two do not.
 */
public final class NativeWalkOrClimbApartGameTests implements FabricGameTest {
    /** STAGED (b): no pickaxe and no makings, its portal above it and along. Up and out under the sky by hand, the changes only logged. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkOrClimbBare", tickLimit = 5_400)
    public void bareHandedBelowItsPortalItClimbsOut(TestContext context) {
        NativeWalkOrClimbGameTests.scene(context, "Barehand", 24, 5, false, false, Blocks.DIRT, true, Integer.MAX_VALUE);
    }

    /** STAGED (d): with pickaxes, seven blocks of rock between it and its portal's chamber. Through them, not up. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkOrClimbOpens", tickLimit = 5_400)
    public void aFewBlocksFromItsPortalItGoesThroughNotUp(TestContext context) {
        NativeWalkOrClimbGameTests.scene(context, "Opener", 12, 0, true, false, Blocks.STONE, false, Integer.MAX_VALUE);
    }
}
