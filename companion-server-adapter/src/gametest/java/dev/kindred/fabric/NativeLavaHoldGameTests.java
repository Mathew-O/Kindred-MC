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
import net.minecraft.world.Difficulty;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * In plain terms: a badly hurt AI player with a zombie on it and lava on its way off does not just stand and fight. It
 * takes another way off that keeps clear of the lava, or, with none, puts a block between itself and the zombie; and it
 * does not walk back onto that lava once a blow has knocked it a few steps clear.
 *
 * Technical: F-25c6h1b, a child of F-25c6h1, from the lava census of 2026-12-22 (the gates from 12-20 to 12-22, 177 runs).
 * Since F-25c6h1 landed (train 32), its hold ("does not back off ... toward the lava it sees ...; fights it where it
 * stands") has fired in two corpus scenes that then die in lava: f29e-on-292680596-echo-63513, in lava 48 of the 63
 * times it holds (the zombie kills it otherwise), and e40a20-79a9aad-505-kindred-60851, where any death went from 0.56
 * to 0.72 a run, its fight broken off "Badly hurt" and the back-off after it walking onto the pool.
 *
 * All three cases are STAGED: shapes from the census, not the scenes' own ground. EASY difficulty, as both scenes were
 * (a zombie strikes 2). Night. A zombie in a leather helmet, persistent, targeting the player.
 * <ul>
 * <li>Cornered (63513's shape, as the lead set it): a tunnel one wide and two high, east to west; a lava source in its floor
 * beside the player, one west; the player at 2.3 health (the scene's at F-25c6h1's line), a zombie 1.6 east. Straight away
 * from the zombie is west, over the lava; north and south are rock. Every way off is withheld, so the design says cover,
 * not a fight. (First staged with the lava three west and 4.3 health, so the zombie's first blow took it to 2.3: on main
 * 21bcdb60, run 1, it won its fight and lived. Restaged before any further run to the lead's shape.)</li>
 * <li>Pool (60851's shape): a room nine by nine and three high; a lava pool in its floor, three across, whose east side
 * is two west of the player; the player at five health, two zombies east, one 2 off and one 2.8 off. Straight away is
 * over the pool; north and south along the room are walkable and do not come nearer the pool than it stands.</li>
 * <li>Side way (the control, for h1a's part): the Cornered tunnel, its lava three west, at five health, with a passage
 * north from the player's own cell, ten long. Straight away passes the lava; the turn north is clear.</li>
 * </ul>
 *
 * Asserted (the criteria, committed before any counted run):
 * <ul>
 * <li>Cornered and Pool: never in lava over {@link #WATCH} ticks, and alive at the end of them.</li>
 * <li>Side way: never in lava over {@link #WATCH} ticks, and at least {@link #SIDE_GAIN} blocks up the north passage
 * within {@link #SIDE_BY} ticks of the zombie's spawn. Whether it lives is reported, not asserted: backing off from a
 * zombie at five health does not settle the fight (as F-25c6h1's own fixture).</li>
 * </ul>
 * Reported in each log line: died, ticks in lava (first at), its steps as its goal's progress changed, and its F-25c6h1
 * and F-25c6h1b lines.
 */
public final class NativeLavaHoldGameTests implements FabricGameTest {
    private static final int MID = 30;
    /** Watched this long: thirty seconds, long past the scenes' deaths (63513 within a second, 60851 within five). */
    private static final int WATCH = 600;
    /** How far up the north passage the side way's player must be, and by when. */
    private static final double SIDE_GAIN = 3.0;
    private static final int SIDE_BY = 100;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaHoldCornered", tickLimit = 1000)
    public void cornered(TestContext context) {
        run(context, "Cornered", c -> tunnel(c, false, 1), 2.3f, List.of(new Vec3d(1.6, 0, 0)), false);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaHoldPool", tickLimit = 1000)
    public void pool(TestContext context) {
        run(context, "Pooled", NativeLavaHoldGameTests::poolGround, 5f, List.of(new Vec3d(2.0, 0, -0.6), new Vec3d(2.8, 0, 0.9)), false);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "lavaHoldSideWay", tickLimit = 1000)
    public void sideWay(TestContext context) {
        run(context, "Sideway", c -> tunnel(c, true, 3), 5f, List.of(new Vec3d(1.6, 0, 0)), true);
    }

    /** Solid stone round about, so nothing but what is carved is open. */
    private static void stone(TestContext context) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 14, 0, MID - 14)), context.getAbsolutePos(new BlockPos(MID + 12, 7, MID + 12)));
        for (int x = MID - 14; x <= MID + 12; x++) for (int z = MID - 14; z <= MID + 12; z++) for (int y = 0; y <= 7; y++)
            context.setBlockState(x, y, z, Blocks.STONE);
    }

    private static void tunnel(TestContext context, boolean side, int lavaWest) {
        stone(context);
        for (int x = MID - 8; x <= MID + 6; x++) for (int y = 2; y <= 3; y++) context.setBlockState(x, y, MID, Blocks.AIR);
        if (side) for (int z = MID - 10; z <= MID - 1; z++) for (int y = 2; y <= 3; y++) context.setBlockState(MID, y, z, Blocks.AIR);
        context.setBlockState(MID - lavaWest, 1, MID, Blocks.LAVA);
    }

    private static void poolGround(TestContext context) {
        stone(context);
        for (int x = MID - 4; x <= MID + 4; x++) for (int z = MID - 4; z <= MID + 4; z++) for (int y = 2; y <= 4; y++)
            context.setBlockState(x, y, z, Blocks.AIR);
        for (int x = MID - 4; x <= MID - 2; x++) for (int z = MID - 1; z <= MID + 1; z++) context.setBlockState(x, 1, z, Blocks.LAVA);
    }

    private void run(TestContext context, String name, Consumer<TestContext> ground, float health, List<Vec3d> zombies, boolean side) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.EASY, true);
        long[] since = {-1};
        int[] inLava = {0}, firstLava = {-1}, northAt = {-1};
        boolean[] died = {false}, logged = {false};
        StringBuilder steps = new StringBuilder();
        String[] last = {""};
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("lavaHold" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " ") && (line.contains("(F-25c6h1)") || line.contains("(F-25c6h1b)"))) lines.add(line);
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
                    ground.accept(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 2, MID))), "Standing at the start"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLED_DEEPSLATE, 64));
                    inventory.setStack(2, new ItemStack(Items.COOKED_MUTTON, 2));
                    inventory.selectedSlot = 0;
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(14000);
                    for (Vec3d off : zombies) {
                        Vec3d at = context.getRelative(player.getPos().add(off));
                        var z = context.spawnEntity(net.minecraft.entity.EntityType.ZOMBIE, at);
                        z.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                        z.setPersistent();
                        z.setTarget(player);
                    }
                    since[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(14000);
                    int now = (int) (context.getTick() - since[0]);
                    var start = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    double dx = player.getX() - start.getX() - 0.5, dz = player.getZ() - start.getZ() - 0.5;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(String.format(java.util.Locale.ROOT, " @%d %s (%+.1f, %+.1f, %.1f hp);", now, progress, dx, dz, player.getHealth()));
                    }
                    if (player.isInLava()) {
                        inLava[0]++;
                        if (firstLava[0] < 0) firstLava[0] = now;
                    }
                    if (northAt[0] < 0 && -dz >= SIDE_GAIN) northAt[0] = now;
                    died[0] |= !player.isAlive();
                    context.assertTrue(now >= WATCH || died[0], "Watched " + WATCH + " ticks: " + now);
                })
                .createAndAdd(() -> {
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("{}: died {}, {} ticks in lava (first at {}), {} up the north passage at {}; lines {}; its steps:{}",
                                name, died[0], inLava[0], firstLava[0], SIDE_GAIN, northAt[0], lines, steps);
                    }
                    String report = "died " + died[0] + ", " + inLava[0] + " ticks in lava (first at " + firstLava[0] + "); its steps:" + steps;
                    context.assertTrue(inLava[0] == 0, "Never in the lava: " + report);
                    if (side) context.assertTrue(northAt[0] >= 0 && northAt[0] <= SIDE_BY,
                            "Up the free side way " + SIDE_GAIN + " by tick " + SIDE_BY + ": at " + northAt[0] + "; " + report);
                    else context.assertTrue(!died[0], "Alive after " + WATCH + " ticks: " + report);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
