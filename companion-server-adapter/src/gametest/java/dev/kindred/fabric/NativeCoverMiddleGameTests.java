package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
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
 * In plain terms: a badly hurt player under a skeleton's arrows, standing near the edge of its block, steps to the middle of it and puts its cover up
 * beside it, rather than aim a block at the space its own body stands in.
 *
 * Technical: F-25c6i12. {@code PortalRunCampaign.cover} aims at the first open cell on the line from its eyes to the shooter; within 0.3 of that cell's edge
 * its own body is in it, and vanilla refuses the block. e40c13 has 62 such refusals; of the 58 that could be followed 28 had no block up two seconds on.
 *
 * STAGED: open stone ground 29 across, NORMAL, night; a player at health {@value #HURT}, food 16, a stone sword and cobblestone in its hotbar; a skeleton with a
 * bow {@value #OFF} east, set on it. Offmiddle: its feet {@value #EDGE} from its block's east edge. Inmiddle, the guard: in the middle.
 *
 * Criteria, fixed before any counted run. From its first step of cover, within {@value #WITHIN} ticks: a "Take cover from" block up, or the skeleton without a line
 * to it; and it does not die in the watch. A skeleton draws its bow {@value #WITHIN} ticks before it looses ({@code BowAttackGoal}), so one covered by then is not shot by that draw. Inmiddle passes only
 * with no line of F-25c6i12's before that as well; later in the watch it has moved, and may step.
 * <ul>
 * <li>Offmiddle: kept if main fails at least 7 of 10; the change at least 19 of 20.</li>
 * <li>Inmiddle: main at least 9 of 10; the change at least 19 of 20.</li>
 * </ul>
 * Reported, not judged: the arrows that struck it and its health {@value #AFTER} ticks after that first step.
 */
public final class NativeCoverMiddleGameTests implements FabricGameTest {
    static final int HURT = 5, WITHIN = 20, WATCH = 160, AFTER = 100;
    static final double EDGE = 0.2, OFF = 8.0;
    private static final int MID = 30;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "coverMiddleOff", tickLimit = 700)
    public void nearItsBlocksEdgeUnderArrowsItsCoverGoesUp(TestContext context) { run(context, "Offmiddle", 1 - EDGE); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "coverMiddleIn", tickLimit = 700)
    public void inItsBlocksMiddleNothingChanges(TestContext context) { run(context, "Inmiddle", 0.5); }

    private static void ground(TestContext context) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 14, 0, MID - 14)), context.getAbsolutePos(new BlockPos(MID + 14, 8, MID + 14)));
        for (int x = MID - 14; x <= MID + 14; x++) for (int z = MID - 14; z <= MID + 14; z++) for (int y = 0; y <= 8; y++)
            context.setBlockState(x, y, z, y <= 1 ? Blocks.STONE : Blocks.AIR);
    }

    private static void run(TestContext context, String name, double east) {
        // Preserve the original timing of both cover fixtures after divergent survival in #1283.
        // Diagnostic only: compare both actual tick floors without the candidate exception.
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        long[] since = {-1};
        StringBuilder trace = new StringBuilder();
        FixtureGround.whenDone(context, () -> KindredMod.LOGGER.info("PACE TRACE {}\n{}", name, trace));
        StringBuilder steps = new StringBuilder();
        String[] last = {""}, verdict = {null};
        boolean[] died = {false};
        long[] begun = {-1}, up = {-1};
        int[] struck = {0};
        net.minecraft.entity.mob.MobEntity[] archer = {null};
        List<String> placed = new CopyOnWriteArrayList<>(), refused = new CopyOnWriteArrayList<>(), said = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("coverMiddle" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name + " ")) return;
                if (line.startsWith(name + " died at ")) died[0] = true;
                if (line.contains("(F-25c6i12)") && up[0] < 0) said.add(line);
                if (begun[0] < 0 && since[0] >= 0 && (line.contains("[Take cover from ") || line.contains("(F-25c6i12)"))) begun[0] = context.getTick();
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
                    ground(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + east, at.getY(), at.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 2, MID))), "Standing on its block"))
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
                    var s = context.spawnEntity(net.minecraft.entity.EntityType.SKELETON, context.getRelative(new Vec3d(player.getX() + OFF, player.getY(), player.getZ())));
                    s.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    s.setPersistent();
                    s.setTarget(player);
                    long seed = Long.getLong("kindred.paceSeed", 1L);
                    s.getRandom().setSeed(seed);
                    player.getRandom().setSeed(seed + 1L);
                    trace.append("seed=").append(seed).append(" world=").append(context.getWorld().getSeed()).append(" origin=").append(context.getAbsolutePos(new BlockPos(MID, 2, MID))).append('\n');
                    archer[0] = s;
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
                    trace.append(t).append(' ').append(player.getPos()).append(' ').append(archer[0].getPos()).append(" hp=").append(player.getHealth()).append(" sight=").append(archer[0].canSee(player)).append(" placed=").append(placed.size()).append(" hurt=").append(player.hurtTime).append(" io=").append(dev.kindred.persistence.SqliteCompanionStore.workInFlight()).append(' ').append(progress).append('\n');
                    if (player.isDead() || player.getHealth() <= 0) died[0] = true;
                    var source = player.getRecentDamageSource();
                    if (player.hurtTime > 0 && player.hurtTime == player.maxHurtTime && source != null && source.getSource() instanceof net.minecraft.entity.projectile.PersistentProjectileEntity) struck[0]++;
                    if (begun[0] >= 0 && up[0] < 0 && !died[0] && (!placed.isEmpty() || !archer[0].canSee(player))) up[0] = context.getTick() - begun[0];
                    long on = begun[0] < 0 ? -1 : context.getTick() - begun[0];
                    if (!died[0] && (begun[0] < 0 ? t < WATCH : on < AFTER)) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    if (verdict[0] == null) {
                        String counts = String.format(java.util.Locale.ROOT, "%s, %d ticks in: died %s; health %.1f; cover begun at %d, up or out of sight %d ticks after; placed %d, refused %d %s; said %s; %d arrows struck it",
                                name, t, died[0], player.getHealth(), begun[0] < 0 ? -1 : begun[0] - since[0], up[0], placed.size(), refused.size(),
                                refused.stream().map(l -> l.replaceFirst("^.*obstructed", "").replaceFirst(" \\[.*", "")).toList(), said.size(), struck[0]);
                        KindredMod.LOGGER.info("Cover-middle fixture: {}; its steps:{}", counts, GameTestMessages.cap(steps.toString()));
                        String failure = died[0] ? "Died" : up[0] < 0 || up[0] > WITHIN ? "No cover up in " + WITHIN + " ticks" : name.equals("Inmiddle") && !said.isEmpty() ? "It stepped from the middle" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + counts + "; its steps:" + steps);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
