package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * In plain terms: SWORD's scene from {@link NativeTreedStrikeGameTests}, with the hoglin left free to move: is the player
 * ever struck while it stands on its own pillar, two above? Told, never judged.
 *
 * <p>Technical: F-25c6p9 commit 2 part 1, the lead's question before the count (FREE). Counted by hand only and never run
 * by the build: not an entrypoint in {@code fabric.mod.json}, played by narrowing the entrypoints to this class. Its player
 * died once in forty on main's own rule (F-25c6i5 sent it down to fight a free hoglin at 20 health), and a case that dies
 * once in forty turns the trains red, told or not (the lead's ruling, as for Zedtoss). Hurt on its pillar: 0 in 60.
 */
public final class NativeTreedStrikeFreeGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedStrikeFree", tickLimit = 3000)
    public void twoAboveWithASwordAndTheHoglinFreeWhetherItIsHurtOnItsPillarIsTold(TestContext context) {
        NativeTreedStrikeGameTests.flat(context, NativeTreedStrikeGameTests.Ground.FREE);
    }
}
