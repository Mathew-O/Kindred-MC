package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * In plain terms: nearly starved, with the makings of a rod and the only water it knows a long walk off: is it alive at the end?
 *
 * Technical: F-25c4ey3's extra case, STAGED, told and with no bar: {@link NativeFishingErrandGameTests}' field, health 5, food 0, the pond 60
 * off. Played on main and on the branch alike; what is compared is who is alive.
 * Not in the suite: {@code tools/run-apart.sh NativeFishingFamishedGameTests}.
 */
public final class NativeFishingFamishedGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fishingFamished", tickLimit = NativeFishingErrandGameTests.LONG + 900)
    public void nearlyStarvedWithWaterFarOffWhatBecomesOfItIsTold(TestContext context) {
        NativeFishingErrandGameTests.run(context, "Famished", NativeFishingErrandGameTests.Kind.FAMISHED);
    }
}
