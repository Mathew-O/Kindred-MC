package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * In plain terms: losing to an enderman in a cave room, a player puts up a low roof of nine blocks and kills it from under there.
 *
 * Technical: F-25c6i17a's cave-room case, STAGED as the others in {@link NativeLowRoofElseGameTests}. PARKED, not in CI: counted
 * at 77 of 80 where its bar allows one dead, the three a block or two short of a whole roof (on main all ten die there). It joins CI
 * once F-25c6i17h has mended that and it is at its bar.
 */
public final class NativeLowRoofRoomGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofOpen", tickLimit = 2600)
    public void inACaveRoomItKillsTheEndermanFromUnderALowRoof(TestContext context) {
        NativeLowRoofElseGameTests.run(context, new NativeLowRoofElseGameTests.Scene("Opener", true, 9, false, Items.STONE_SWORD, 16, true, 1), 900, NativeLowRoofElseGameTests::killedAndAlive);
    }
}
