package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a badly hurt AI player with a hoglin on it gets out of the hoglin's reach rather than start a fight it
 * breaks off at once, over and over, until the hoglin kills it; with nowhere to go, it still fights.
 *
 * Technical: F-25c6i, STAGED after e40c6 on 202 Sol. At three health with a hoglin three blocks off, the goal gave
 * "Fight hoglin" and the fight was broken off "Badly hurt" on the next tick, 26 times in two seconds, until the hoglin
 * killed it. The break-off could not see the hoglin as all but finished or the player as cornered: a hoglin is not a
 * {@code HostileEntity}, and those rules searched for nothing else. Staged: health 5, an iron sword, iron armour, blocks to
 * climb with, one hoglin after the player, normal difficulty, level netherrack under the sky with room to climb.
 * <ul>
 *   <li>Close (2.0 and 3.6 off, Sol's distance in the scene; within {@code HOGLIN_CLOSE}): no way up is quick enough there,
 *       so it fights on.</li>
 *   <li>Struck (6 off, just after a blow, STAGED as Sol came to it: the hoglin's toss leaves it a few blocks off): the climb
 *       was skipped for a player just struck and the fight given and broken off; now it goes for the way up.</li>
 * </ul>
 * Each asserts no flip: one fight broken off at most (a toss can put it out of reach for a moment), never two; main gave
 * and broke off 16 to 20. Whether it lives is logged, not asserted: no way tried lives through a hoglin at five health.
 * <ul>
 *   <li>The control: a dead end one cell deep under a roof two high, no blocks, the hoglin at its mouth. It fights, and
 *       does not "back off" on the spot.</li>
 * </ul>
 */
public final class NativeHoglinFlipGameTests implements FabricGameTest {
    /** Watched from the start of the goal. */
    private static final int WATCH = 600;
    /** Two blocks off: it fights on, no flip. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinFlipClose2", tickLimit = 1400)
    public void badlyHurtWithAHoglinTwoBlocksOffItFightsOnRatherThanFlip(TestContext context) {
        run(context, "Hogtwo", false, 2.0, false);
    }

    /** 3.6 off, Sol's distance in the scene: it fights on, no flip. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinFlipClose36", tickLimit = 1400)
    public void badlyHurtWithAHoglinAsCloseAsSolsItFightsOnRatherThanFlip(TestContext context) {
        run(context, "Hogsol", false, 3.6, false);
    }

    /** Six off, just after its blow: it goes for the way up rather than flip. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinFlipStruck", tickLimit = 1400)
    public void badlyHurtJustStruckByAHoglinSixOffItGoesUpRatherThanFlip(TestContext context) {
        run(context, "Hogstruck", false, 6.0, true);
    }

    /** Cornered, no way out: below six it still fights the hoglin, and does not back off on the spot. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinFlipCornered", tickLimit = 1400)
    public void badlyHurtAndCorneredByAHoglinWithNoWayOutItStillFights(TestContext context) {
        run(context, "Hogcorner", true, 1.0, false);
    }

    private static void run(TestContext context, String name, boolean cornered, double off, boolean struck) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        List<String> backOffs = new CopyOnWriteArrayList<>(), breakOffs = new CopyOnWriteArrayList<>(), starts = new CopyOnWriteArrayList<>(), deaths = new CopyOnWriteArrayList<>(),
                steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("hoglinFlip" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_fight CANCELLED: Badly hurt")) breakOffs.add(line);
                if (line.startsWith(name + " fight starts with hoglin")) starts.add(line);
                if (line.startsWith(name + " died at ")) deaths.add(line);
                if (line.startsWith(name + " goal at ") && steps.size() < 40) steps.add(line.substring(line.indexOf(": ") + 2));
                if (line.startsWith(name + " native_goto ") && line.contains("[Back off from hoglin")) backOffs.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        HoglinEntity[] hoglin = new HoglinEntity[1];
        long[] start = {-1};
        float[] startHealth = {0};
        String[] end = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > 80, "Past the join's sixty ticks of grace: " + f.player().age))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-8, 1, -8)), context.getAbsolutePos(new BlockPos(14, 10, 14)));
                    for (int x = -8; x <= 14; x++) for (int z = -8; z <= 14; z++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.NETHERRACK.getDefaultState());
                        for (int y = 2; y <= 10; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    BlockPos stand = new BlockPos(3, 2, 3);
                    if (cornered) {
                        // A dead end one cell deep, its mouth to the south at z 4, two high under a netherrack roof: no way
                        // off but past the hoglin, and no room overhead to get up.
                        for (int x = 2; x <= 4; x++) for (int z = 2; z <= 4; z++) for (int y = 2; y <= 4; y++) {
                            boolean inside = x == 3 && z >= 3 && y <= 3;
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), inside ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState());
                        }
                    }
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(stand);
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    if (!cornered) inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    player.setHealth(5);
                    player.getHungerManager().setFoodLevel(4);
                    player.getHungerManager().setSaturationLevel(0);
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    // Due south of the player, {@code off} blocks: the control's at the dead end's mouth, a step off.
                    BlockPos h = context.getAbsolutePos(new BlockPos(3, 2, 3));
                    hoglin[0].refreshPositionAndAngles(h.getX() + 0.5, h.getY(), h.getZ() + 0.5 + off, 180, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    if (struck) {
                        // STAGED: its blow just landed, as the scene's toss left Sol a few blocks off (a half heart, so the
                        // player stands at five as the others do).
                        player.setHealth(5.5f);
                        player.damage(player.getDamageSources().mobAttack(hoglin[0]), 0.5f);
                        context.assertTrue(player.hurtTime > 0, "The blow landed");
                    }
                    start[0] = world.getTime();
                    startHealth[0] = hoglin[0].getHealth();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    long now = context.getWorld().getTime() - start[0];
                    boolean hurt = hoglin[0].getHealth() < startHealth[0];
                    if (end[0] == null && (!deaths.isEmpty() || !hoglin[0].isAlive() || now >= WATCH || cornered && hurt && !starts.isEmpty())) {
                        end[0] = (deaths.isEmpty() ? "lived, health " + f.player().getHealth() : "died") + " at tick " + now
                                + "; hoglin " + (hoglin[0].isAlive() ? String.format(java.util.Locale.ROOT, "%.0f of %.0f", hoglin[0].getHealth(), hoglin[0].getMaxHealth()) : "dead")
                                + "; " + starts.size() + " hoglin fight(s) started, " + breakOffs.size() + " broken off badly hurt; steps " + steps;
                        KindredMod.LOGGER.info("Hoglin flip ({}): {}", name, end[0]);
                    }
                    context.assertTrue(end[0] != null, "Watching: " + now);
                })
                .createAndAdd(() -> {
                    if (cornered) {
                        context.assertTrue(!starts.isEmpty() && (hoglin[0].getHealth() < startHealth[0] || !hoglin[0].isAlive()),
                                "Cornered with no way out, it fought the hoglin and struck it: " + end[0]);
                        context.assertTrue(backOffs.isEmpty(), "Cornered, it did not back off on the spot: " + backOffs.size() + " back-off(s); " + end[0]);
                    } else {
                        // No flip: one break-off at most (a toss can put it out of reach for a moment), never two. Whether it
                        // lives is logged, not asserted: no way tried lives through a hoglin at five health.
                        context.assertTrue(breakOffs.size() <= 1, "No flip: at most one fight broken off: " + end[0]);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
