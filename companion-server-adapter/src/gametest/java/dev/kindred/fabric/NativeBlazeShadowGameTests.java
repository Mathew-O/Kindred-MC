package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * In plain terms: a badly hurt AI player, hidden from a blaze just past the end of a wall, goes on in the shadow, so that the blaze
 * coming round the wall does not find it; and with nowhere better to go it stays where it is hidden.
 *
 * Technical: F-25c6i3f2, staged from the four strikes of F-25c6i3f4's local plays; the hall, crossing and player as in
 * {@link NativeBlazeInReachGameTests}, whose code plays it.
 * <ul>
 *   <li><b>COMES ROUND</b>: as CLOSE, the player set in the cell the four stood in (STAGED), the blaze held still from the tick the player is hidden from it (STAGED), and once it has been hidden
 *   {@value NativeBlazeInReachGameTests#HIDDEN} ticks the blaze, its target taken from it, is set on the
 *   wall's west face, where it stood unseen in the four, and goes up it at its own walk to where it saw the player in them (STAGED: that
 *   one order; never after the player's new cell); then it is left to itself. Fails on a death, or on being seen within
 *   {@value NativeBlazeInReachGameTests#UNSEEN_NEAR}, within {@value NativeBlazeInReachGameTests#WATCH} ticks of its setting off.</li>
 *   <li><b>STAY</b>, a guard: one hidden cell and no other, the blaze's AI off (STAGED). Fails when, once hidden, the player comes back into
 *   its sight within {@value NativeBlazeInReachGameTests#STAY_WATCH} ticks.</li>
 * </ul>
 */
public final class NativeBlazeShadowGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeShadowRound", tickLimit = 4200)
    public void hiddenPastTheWallsEndItGoesOnInTheShadowBeforeTheBlazeComesRound(TestContext context) {
        NativeBlazeInReachGameTests.run(context, "Blazeround", NativeBlazeInReachGameTests.Case.COMES_ROUND);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeShadowStay", tickLimit = 3800)
    public void withNowhereFurtherFromTheBlazeItStaysHidden(TestContext context) {
        NativeBlazeInReachGameTests.run(context, "Blazestay", NativeBlazeInReachGameTests.Case.STAY);
    }
}
