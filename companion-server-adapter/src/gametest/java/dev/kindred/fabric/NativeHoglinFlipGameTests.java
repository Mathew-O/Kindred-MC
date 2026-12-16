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
 * climb with; one hoglin two blocks off, after the player; normal difficulty. Open: level netherrack under the sky, room
 * to climb. The control: a one-wide dead end under a roof two high, no blocks, the hoglin at its mouth; it must fight.
 */
public final class NativeHoglinFlipGameTests implements FabricGameTest {
    /** Watched from the start of the goal. */
    private static final int WATCH = 600;
    /** At most this many fights given and broken off "Badly hurt": a flip is many in a few seconds. */
    private static final int MAX_BREAK_OFFS = 3;

    /** Open netherrack, room to climb: it gets out of reach (or away), with no flip, and lives. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinFlipOpen", tickLimit = 1400)
    public void badlyHurtWithAHoglinOnItOnOpenGroundItGetsOutOfReachRatherThanFlipAndDie(TestContext context) {
        run(context, "Hogopen", false);
    }

    /** Cornered, no way out: below six it still fights the hoglin, as any mob in reach with no way off. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinFlipCornered", tickLimit = 1400)
    public void badlyHurtAndCorneredByAHoglinWithNoWayOutItStillFights(TestContext context) {
        run(context, "Hogcorner", true);
    }

    private static void run(TestContext context, String name, boolean cornered) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        List<String> breakOffs = new CopyOnWriteArrayList<>(), starts = new CopyOnWriteArrayList<>(), deaths = new CopyOnWriteArrayList<>(),
                steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("hoglinFlip" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_fight CANCELLED: Badly hurt")) breakOffs.add(line);
                if (line.startsWith(name + " fight starts with hoglin")) starts.add(line);
                if (line.startsWith(name + " died at ")) deaths.add(line);
                if (line.startsWith(name + " goal at ") && steps.size() < 40) steps.add(line.substring(line.indexOf(": ") + 2));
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
                        // A dead end one wide running north from its mouth at z 5, two high under a netherrack roof: no way
                        // off but past the hoglin, and no room overhead to get up.
                        for (int x = 2; x <= 4; x++) for (int z = 1; z <= 5; z++) for (int y = 2; y <= 4; y++) {
                            boolean inside = x == 3 && z >= 2 && y <= 3;
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), inside ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState());
                        }
                        for (int y = 2; y <= 3; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(3, y, 5)), Blocks.AIR.getDefaultState());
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
                    BlockPos h = context.getAbsolutePos(cornered ? new BlockPos(3, 2, 5) : new BlockPos(3, 2, 5));
                    hoglin[0].refreshPositionAndAngles(h.getX() + 0.5, h.getY(), h.getZ() + 0.5, 180, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    start[0] = world.getTime();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    long now = context.getWorld().getTime() - start[0];
                    boolean hurt = hoglin[0].getHealth() < hoglin[0].getMaxHealth();
                    if (end[0] == null && (!deaths.isEmpty() || !hoglin[0].isAlive() || now >= WATCH || cornered && hurt)) {
                        end[0] = (deaths.isEmpty() ? "lived, health " + f.player().getHealth() : "died") + " at tick " + now
                                + "; hoglin " + (hoglin[0].isAlive() ? String.format(java.util.Locale.ROOT, "%.0f of %.0f", hoglin[0].getHealth(), hoglin[0].getMaxHealth()) : "dead")
                                + "; " + starts.size() + " hoglin fight(s) started, " + breakOffs.size() + " broken off badly hurt; steps " + steps;
                        KindredMod.LOGGER.info("Hoglin flip ({}): {}", name, end[0]);
                    }
                    context.assertTrue(end[0] != null, "Watching: " + now);
                })
                .createAndAdd(() -> {
                    if (cornered) {
                        context.assertTrue(hoglin[0].getHealth() < hoglin[0].getMaxHealth() || !hoglin[0].isAlive(),
                                "Cornered with no way out, it fought the hoglin: " + end[0]);
                    } else {
                        context.assertTrue(deaths.isEmpty(), "Lived: " + end[0]);
                        context.assertTrue(breakOffs.size() <= MAX_BREAK_OFFS, "No flip: at most " + MAX_BREAK_OFFS + " fights broken off: " + end[0]);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
