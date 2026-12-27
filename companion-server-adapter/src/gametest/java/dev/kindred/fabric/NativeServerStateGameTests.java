package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;

/**
 * In plain terms: a test that makes the server easy, has players keep what they carry and lets it rain, and ends so,
 * leaves none of that for the test after it.
 *
 * Technical: F-22c205, {@link ServerState}. STAGED: two cases, each in a batch of its own, the same: each asks for the
 * server as the test server is made (normal, keepInventory off, dry), then leaves it easy, keepInventory on and in thunder.
 * Whichever runs second finds what the first left. A third keeps to its own {@code @BeforeBatch}'s rule, which is not taken away.
 */
public final class NativeServerStateGameTests implements FabricGameTest {
    private static final String OWN = "serverStateOwn";

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "serverStateOne", tickLimit = 100)
    public void whatATestLeavesOfTheServersStateIsPutBackBeforeTheNext(TestContext context) { asMadeThenLeft(context); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "serverStateTwo", tickLimit = 100)
    public void andWhatTheOtherLeavesIsPutBackBeforeThis(TestContext context) { asMadeThenLeft(context); }

    private static void asMadeThenLeft(TestContext context) {
        var world = context.getWorld();
        var server = world.getServer();
        var keep = world.getGameRules().get(GameRules.KEEP_INVENTORY);
        context.assertTrue(world.getDifficulty() == Difficulty.NORMAL, "Normal as it begins, not " + world.getDifficulty());
        context.assertFalse(keep.get(), "keepInventory off as it begins");
        context.assertFalse(world.isRaining() || world.isThundering() || world.getLevelProperties().isRaining(), "Dry as it begins");
        server.setDifficulty(Difficulty.EASY, true);
        keep.set(true, server);
        world.setWeather(0, 24_000, true, true);
        world.setRainGradient(1);
        world.setThunderGradient(1);
        context.complete();
    }

    @net.minecraft.test.BeforeBatch(batchId = OWN)
    public void itsOwnRule(net.minecraft.server.world.ServerWorld world) {
        world.getGameRules().get(GameRules.KEEP_INVENTORY).set(true, world.getServer());
    }

    /** Left on as it ends, so the batch after it is what puts it back. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = OWN, tickLimit = 100)
    public void whatABatchSetsForItselfStays(TestContext context) {
        context.assertTrue(context.getWorld().getGameRules().getBoolean(GameRules.KEEP_INVENTORY), "keepInventory on, as its batch set it");
        context.assertTrue(context.getWorld().getDifficulty() == Difficulty.NORMAL, "Normal, not " + context.getWorld().getDifficulty());
        context.complete();
    }
}
