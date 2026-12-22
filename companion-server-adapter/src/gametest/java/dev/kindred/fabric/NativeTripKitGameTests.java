package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a GameTest that a player back from a death does not go through to the Nether again without a shield
 * (F-25c6k7). In e40c12 pair 1 all five re-crossings after a Nether death went with armour 0 and no shield, each dying 0.7 to
 * 4.1 minutes later: the Nether trip wants food and blocks only, and the first crossing's shield and chestplate came from
 * the portal run's Iron stage, which a respawn with the portal known never enters again.
 *
 * Technical: F-25c6k7, STAGED, copied from e40c12 202 Kindred's respawn at 12:29:41 (its portal known, iron it had seen about
 * 41 off, back with nothing, through again 12.5 minutes later with armour 0 and no shield). The lit portal of
 * {@link NativeStrongholdGameTests#litPortal}; the stronghold goal. Its respawn point set on the plot. STAGED in sight on
 * the plot (its own memory as it would have it): a crafting table at (7, 2, 6) and two iron ore at (0, 2, 5) and (0, 2, 6),
 * the ore to be mined, smelted and made into a shield: iron is earned. STAGED in the body after the respawn, what Kindred
 * had re-made by its re-crossing on main less any armour: a stone sword, two stone pickaxes (so the spare is met), 12
 * cooked beef (the trip's food), 56 cobblestone (the trip's 48 blocks and a furnace's 8), and four oak logs (a shield's
 * planks and fuel; the End fight's sticks, a follow-up at hand, take six planks first, and the gametest world has no trees).
 * The table is its own (only a table it set down counts as one at hand), as one set down before its death. Staging
 * amended after the criteria (the criteria unchanged): the first staging's three logs and a table not its own left no
 * planks for the shield in a dev run on the branch, so base was run again on this staging. Criteria (committed before any run; this commit is named in F-25c6k7's evidence):
 * <ul>
 *   <li>(a) Respawned: killed with nothing held, respawned on the plot, then staged. Pass: through to the Nether within
 *   {@value #WATCH} ticks holding a shield, or with a line "goes on without, for the Nether trip: ... a shield ...
 *   (F-25c6k7)" before it went through. Main is expected to go through at once without one (main at least 7 of 10 fail;
 *   the branch at least 19 of 20).</li>
 *   <li>(b) First, a guard: the same scene and kit with no death. Pass: through within {@value #FIRST_WATCH} ticks, and no
 *   F-25c6k7 line (the first crossing's gate unchanged). It must pass on main too.</li>
 * </ul>
 */
public final class NativeTripKitGameTests implements FabricGameTest {
    /** (a): the firm tier's 36,000-tick deadline and the crossing, with room. */
    static final int WATCH = 40000;
    /** (b): the j5 and j6 fixtures' watch. */
    static final int FIRST_WATCH = 2400;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "tripKitRespawned", tickLimit = WATCH + 1600)
    public void backFromADeathItGoesThroughAgainWithAShield(TestContext context) {
        run(context, "Rearmed", true, WATCH, (crossed, shield, firmLine, lines, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(shield || firmLine >= 0 && firmLine <= crossed,
                    "Through with a shield, or its shield given up by the firm tier's line before it went: " + done);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "tripKitFirst", tickLimit = FIRST_WATCH + 1200)
    public void onItsFirstCrossingTheGateIsAsBefore(TestContext context) {
        run(context, "Firstcomer", false, FIRST_WATCH, (crossed, shield, firmLine, lines, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + FIRST_WATCH + " ticks: " + done);
            context.assertTrue(lines.isEmpty(), "No F-25c6k7 line on a first crossing: " + done);
        });
    }

    interface Check {
        void check(int crossed, boolean shield, int firmLine, List<String> lines, String done);
    }

    private static void stage(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        inventory.clear();
        // STAGED: what Kindred had re-made by its re-crossing on main, less any armour.
        inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
        inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(3, new ItemStack(Items.COOKED_BEEF, 12));
        inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 56));
        // Four logs: the gametest world has no trees, and the End fight's sticks (a follow-up at hand) take six planks first.
        inventory.setStack(5, new ItemStack(Items.OAK_LOG, 4));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    private static void run(TestContext context, String name, boolean respawned, int watch, Check check) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 900);
        List<String> lines = new CopyOnWriteArrayList<>();
        int[] ticks = {0}, crossed = {-1}, firmLine = {-1};
        boolean[] shield = {false};
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        var appender = new AbstractAppender("tripKit" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name) || !line.contains("(F-25c6k7)")) return;
                lines.add("@" + ticks[0] + " " + line);
                if (firmLine[0] < 0 && line.contains("goes on without, for the Nether trip:") && line.contains("a shield")) firmLine[0] = ticks[0];
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        StringBuilder trail = new StringBuilder();
        String[] last = {""}, summary = {""};
        BlockPos[] stand = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeStrongholdGameTests.litPortal(context);
                    // STAGED, in sight on the plot: a crafting table and two iron ore, its own memory as it would have it.
                    world.setBlockState(context.getAbsolutePos(new BlockPos(7, 2, 6)), Blocks.CRAFTING_TABLE.getDefaultState());
                    world.setBlockState(context.getAbsolutePos(new BlockPos(0, 2, 5)), Blocks.IRON_ORE.getDefaultState());
                    world.setBlockState(context.getAbsolutePos(new BlockPos(0, 2, 6)), Blocks.IRON_ORE.getDefaultState());
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    stand[0] = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand[0].getX() + 0.5, stand[0].getY(), stand[0].getZ() + 0.5, 180, 0);
                    player.setSpawnPoint(world.getRegistryKey(), stand[0], 180, true, false);
                    if (respawned) player.getInventory().clear();
                    else stage(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    // STAGED: the table is its own, as one it set down before its death (only its own count as a table at hand).
                    f.runtime.campaignForTest(f.id).placedWorkstation(context.getAbsolutePos(new BlockPos(7, 2, 6)));
                })
                // A look at the plot before the death, as Kindred had its portal and its ore in memory.
                .createAndAdd(() -> context.assertTrue(++ticks[0] >= 20, "Twenty ticks before the death"))
                .createAndAdd(() -> {
                    if (!respawned) return;
                    dead[0] = f.player();
                    dead[0].getInventory().clear();
                    dead[0].kill();
                    context.assertFalse(dead[0].isAlive(), "Killed");
                })
                .createAndAdd(() -> {
                    ticks[0] = 0;
                    if (!respawned) return;
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned as a fresh body");
                    stage(fresh);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    if (crossed[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) {
                        crossed[0] = ticks[0];
                        shield[0] = player.getInventory().count(Items.SHIELD) > 0 || player.getOffHandStack().isOf(Items.SHIELD);
                    }
                    context.assertTrue(crossed[0] >= 0 || ticks[0] >= watch, "Watching for the crossing: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    summary[0] = "crossed at " + crossed[0] + ", a shield " + shield[0] + ", the firm line at " + firmLine[0]
                            + "; its lines " + lines + "; its steps:" + trail;
                    KindredMod.LOGGER.info("Trip kit fixture {}: {}", name, GameTestMessages.cap(summary[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> check.check(crossed[0], shield[0], firmLine[0], lines, GameTestMessages.cap(summary[0])))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
