package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a player that has come up to an animal it hunts strikes it, or takes the last step it needs to; it does not
 * stand beside it, sent again and again on a walk that is over.
 *
 * Technical: F-25c4ff; the criteria in {@code docs/evidence/F-25c4ff.md}. STAGED: a level field, a player with a stone sword and
 * no food, and one animal that cannot move, two blocks along at the far corner of its block, where the walk to within 2 of that block
 * has ended and the two are more than the hunt's old 2.8 apart.
 * <ul>
 *   <li><b>Chicken</b>: 2.91 off; a blow reaches it from there.</li>
 *   <li><b>Rabbit</b>: 3.11 off, 3.07 from the eyes to its body; a blow does not, so the player must go closer.</li>
 * </ul>
 * Judged, each: the animal dead within {@value #WITHIN} ticks of the goal's start.
 */
public final class NativeHuntCornerGameTests implements FabricGameTest {
    static final int WITHIN = 200;
    private static final int MID = 60, FIELD = 12;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "huntCornerChicken", tickLimit = WITHIN + 700)
    public void aChickenItsBlowReachesPastTheOldMeasureIsStruck(TestContext context) {
        run(context, "Huntnear", EntityType.CHICKEN, 0.1);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "huntCornerRabbit", tickLimit = WITHIN + 700)
    public void aRabbitItsBlowDoesNotReachIsGoneCloserToAndStruck(TestContext context) {
        run(context, "Huntfar", EntityType.RABBIT, 0.02);
    }

    /** The two {@code in} from the outer corners of their blocks. */
    private static void run(TestContext context, String name, EntityType<? extends PassiveEntity> kind, double in) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 600);
        PassiveEntity[] animal = {null};
        int[] ticks = {0};
        String[] verdict = {null}, stood = {null};
        BlockPos o = context.getAbsolutePos(new BlockPos(MID, 8, MID));
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeFoodStockGameTests.ground(context, world, o.add(-FIELD, 0, -FIELD), o.add(FIELD, 0, FIELD));
                    var game = animal[0] = kind.create(world);
                    game.refreshPositionAndAngles(o.getX() + 3 - in, o.getY(), o.getZ() + 1 - in, 0, 0);
                    game.setAiDisabled(true);
                    game.setPersistent();
                    world.spawnEntity(game);
                    FixtureGround.whenDone(context, () -> { if (game.isAlive()) game.discard(); });
                    var player = f.player();
                    NativeFoodStockGameTests.set(player, o);
                    player.refreshPositionAndAngles(o.getX() + in, o.getY(), o.getZ() + in, -90, 0);
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.isOnGround(), "Set in place");
                    stood[0] = String.format(java.util.Locale.ROOT, "%.2f off, %.2f from its eyes", Math.sqrt(player.squaredDistanceTo(animal[0])),
                            Math.sqrt(animal[0].getBoundingBox().squaredMagnitude(player.getEyePos())));
                    context.assertTrue(player.squaredDistanceTo(animal[0]) > 2.8 * 2.8 && animal[0].getBlockPos().equals(o.add(2, 0, 0)), "NOT TESTED: staged " + stood[0]);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    if (verdict[0] == null) {
                        ticks[0]++;
                        boolean dead = !animal[0].isAlive();
                        if (!dead && ticks[0] < WITHIN) throw new GameTestException("Watching: " + ticks[0]);
                        var player = f.player();
                        String told = "staged " + stood[0] + "; " + (dead ? "dead" : "alive") + " after " + ticks[0] + " ticks, the player "
                                + String.format(java.util.Locale.ROOT, "%.2f", Math.sqrt(player.squaredDistanceTo(animal[0]))) + " off ("
                                + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + ")";
                        verdict[0] = dead ? "" : GameTestMessages.cap("Never struck down: " + told);
                        KindredMod.LOGGER.info("Hunt corner fixture ({}): {}; {}", name, dead ? "ok" : "wrong", told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
