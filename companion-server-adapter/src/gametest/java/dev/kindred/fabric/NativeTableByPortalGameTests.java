package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * In plain terms: a player that has given up on a pickaxe, for want of a table it could get to, comes by another table right by its portal, and makes one there before it goes.
 *
 * Technical: F-25c6n31, STAGED, as e40c21's 303 Kindred, on the ground of {@link NativeKnownWayGameTests}: its portal {@value NativeKnownWayGameTests#DEPTH} down, stairs of its own to it that it knows, 64 stone and ten sticks
 * in its pack, no pickaxe. Its table stands {@value NativeKnownWayGameTests#POST} up on a post, where it can't get to, so that it gives its pickaxe up at the top. The criteria are in {@code docs/evidence/F-25c6n31.md}.
 */
public final class NativeTableByPortalGameTests implements FabricGameTest {
    /** Another table of its own in the wall behind the portal: in reach only on its last steps, its walk into the portal under way. It comes through with a pickaxe. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "tableByPortal", tickLimit = NativeKnownWayGameTests.KNOWN_WATCH + 500)
    public void givenUpItMakesItsPickaxeAtTheTableByItsPortal(TestContext context) { NativeKnownWayGameTests.run(context, "Stairtable", NativeKnownWayGameTests.Case.TABLED); }

    /** The guard: that table is in the rock, {@value NativeKnownWayGameTests#WALLED_OFF} from its stairs' foot, with no way to it. It gives its pickaxe up once, and goes through without. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "tableByPortalWalled", tickLimit = NativeKnownWayGameTests.KNOWN_WATCH + 500)
    public void aTableWithNoWayToItIsGivenUpOnce(TestContext context) { NativeKnownWayGameTests.run(context, "Stairniche", NativeKnownWayGameTests.Case.WALLED); }
}
