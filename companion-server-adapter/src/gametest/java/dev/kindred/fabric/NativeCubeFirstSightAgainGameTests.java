package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * {@link NativeCubeFirstSightGameTests}' second place, asked for by its marks: 101 Echo's came out at 4 of 10. ECHO303 is
 * e40c21's 303 Echo as it first had the cube 8 off, some 518 ticks before its death at 122280. Ten plays; 7 or more dead
 * by the cube, its split or in lava from one: a stage; else the cubes rest. STAGED as there: the ground from the seed, 48
 * by 36 by 43 with a wall round it, the cells it had dug its way through open; 20 health, food 16, and the things of its
 * kept moment, its leggings and chestplate with the fight's own six blows taken off their wear (in a first, uncounted play the leggings broke).
 */
public final class NativeCubeFirstSightAgainGameTests implements FabricGameTest {
    @GameTest(templateName = "kindred_gametest:f25c6w3/echo-303", batchId = "cubeFirstSightAgain", tickLimit = NativeCubeFirstSightGameTests.TICKS + 1200)
    public void echo303(TestContext context) { NativeCubeFirstSightGameTests.play(context, "ECHO303", "echo-303", new double[] {-239.6, 40, -191.8}); }
}
