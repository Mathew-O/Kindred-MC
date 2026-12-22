package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a badly hurt player with no way back, taking cover from a mob coming at it, puts its block where a block
 * can go, not into the space its own body stands in, again and again, while the mob closes.
 *
 * Technical: F-25c4eb. In NETHER LAVA's e40c10 census, 3 of 4 deaths: "Take cover from …" ended native_place BLOCKED "Block
 * placement produced no effect or was obstructed" 2 to 4 times in three seconds while the mob closed, then a fight at 1 to 6
 * health (31102026 Sol, minute 29; 404 Echo, minute 49; 202 Kindred, minute 62). That message, without "(the cell will not
 * take this block)", is vanilla refusing a block into a cell a living body's box is in. {@code PortalRunCampaign.cover} puts
 * the block in the first open cell on the line from its eyes to the mob, half a block to a block and three quarters out,
 * passing over only its own two cells: standing within 0.3 of that cell's edge its own box is in it, and the next decision
 * builds the same line to the same cell.
 *
 * STAGED: a stone corridor one wide and two high, east from a dead end, open to nothing behind it, so a way back is refused
 * and cover taken; the player in the dead end's cell, {@value #EDGE} from its east edge, health {@value #HURT}, food 16, a
 * stone sword and cobblestone in its hotbar. ZOMBIE: a zombie {@value #ZOMBIE_OFF} east down the corridor, set on it, slowed
 * (STAGED) so it stays more than three off, beyond the reach at which a mob is fought, for the watch. SKELETON: a skeleton
 * with a bow {@value #SKELETON_OFF} east, set on it. (A zombie at 1.2 or a skeleton at 1.8, as first proposed, is a mob in
 * reach: fought, never covered from.) Watches {@value #WATCH} ticks from the mob set.
 *
 * Each case fails on a death; on {@value #REFUSED_MAX} or more "Take cover from …" placements refused "produced no effect or
 * was obstructed" (without "the cell will not take this block") in the watch; or on no "Take cover from …" block placed in
 * the watch. It logs its placements, each refusal and the steps.
 */
public final class NativeCoverCellGameTests implements FabricGameTest {
    static final int HURT = 5, WATCH = 80, REFUSED_MAX = 2;
    /** How far its feet stand from the dead end cell's east edge: its box, 0.3 to a side, is in the next cell east. */
    static final double EDGE = 0.25;
    static final double ZOMBIE_OFF = 6.0, SKELETON_OFF = 5.0;
    private static final int MID = 30, LONG = 14;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "coverCellZombie", tickLimit = 600)
    public void inADeadEndTakingCoverFromAZombieItPutsItsBlockWhereABlockCanGo(TestContext context) {
        run(context, "Coverzed", false);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "coverCellSkeleton", tickLimit = 600)
    public void inADeadEndTakingCoverFromASkeletonItPutsItsBlockWhereABlockCanGo(TestContext context) {
        run(context, "Coverskel", true);
    }

    /** Solid stone round a corridor at y 2 and 3, z MID, from x MID (the dead end) east to MID + LONG. */
    private static void corridor(TestContext context) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 4, 0, MID - 4)), context.getAbsolutePos(new BlockPos(MID + LONG + 4, 6, MID + 4)));
        for (int x = MID - 4; x <= MID + LONG + 4; x++) for (int z = MID - 4; z <= MID + 4; z++) for (int y = 0; y <= 6; y++)
            context.setBlockState(x, y, z, Blocks.STONE);
        for (int x = MID; x <= MID + LONG; x++) for (int y = 2; y <= 3; y++) context.setBlockState(x, y, MID, Blocks.AIR);
    }

    private static void run(TestContext context, String name, boolean skeleton) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        long[] since = {-1};
        StringBuilder steps = new StringBuilder();
        String[] last = {""}, verdict = {null};
        boolean[] died = {false};
        List<String> placed = new CopyOnWriteArrayList<>(), refused = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("coverCell" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name + " ")) return;
                if (line.startsWith(name + " died at ")) died[0] = true;
                if (!line.contains("[Take cover from ")) return;
                if (line.startsWith(name + " native_place COMPLETED")) placed.add(line);
                if (line.startsWith(name + " native_place BLOCKED: " + NativePlaceAction.NO_EFFECT) && !line.contains("the cell will not take this block")) refused.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    corridor(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    // STAGED: its feet EDGE from the dead end cell's east edge, its box in the next cell east.
                    f.player().refreshPositionAndAngles(at.getX() + 1 - EDGE, at.getY(), at.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 2, MID))), "Standing in the dead end"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(14000);
                    Vec3d at = context.getRelative(new Vec3d(player.getX() + (skeleton ? SKELETON_OFF : ZOMBIE_OFF), player.getY(), player.getZ()));
                    if (skeleton) {
                        var s = context.spawnEntity(net.minecraft.entity.EntityType.SKELETON, at);
                        s.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                        s.setPersistent();
                        s.setTarget(player);
                    } else {
                        var z = context.spawnEntity(net.minecraft.entity.EntityType.ZOMBIE, at);
                        z.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                        // STAGED: slowed, so it stays beyond the reach at which a mob is fought for the watch.
                        z.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20 * 60, 6));
                        z.setPersistent();
                        z.setTarget(player);
                    }
                    placed.clear();
                    refused.clear();
                    since[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(14000);
                    long t = context.getTick() - since[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    if (player.isDead() || player.getHealth() <= 0) died[0] = true;
                    if (!died[0] && t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    if (verdict[0] == null) {
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; cover placed %d, refused (no effect) %d",
                                name, t, died[0], player.getHealth(), placed.size(), refused.size());
                        KindredMod.LOGGER.info("Cover-cell fixture: {}; its steps:{}", counts, GameTestMessages.cap(steps.toString()));
                        String failure = died[0] ? "Died"
                                : refused.size() >= REFUSED_MAX ? refused.size() + " cover placements refused"
                                : placed.isEmpty() ? "No cover placed" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; its steps:" + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
