package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: on its way to the stronghold, a player that can never get any nearer to where its eyes pointed, or
 * can never dig down to it, is counted stuck once after a while of getting nowhere, sets aside the line it was taking
 * or the spot it was digging round, and tries elsewhere; it is not counted stuck again and again for the same stall.
 *
 * Technical: F-25c6k3, slice e. The travel to the stronghold ({@code StrongholdLeg.travel}: its walk legs, its made way,
 * its crossing by boat) and the dig down to it ({@code StrongholdLeg.descend}: its dig down, its tunnel toward, inland,
 * its tunnel round the spot) had no bound of their own, and on the way to the End the campaign's watchdog is off; now
 * the leg's headway clock ({@link LegHeadwayClock}) counts each, one spell a stall (the clock spent until headway), and
 * the time it goes on with no headway after that is latched, still stuck time
 * ({@link PortalRunCampaign#legLatchedTicks}). What each asks for: a stuck spell on its stage, counted where the metrics
 * see it, within {@link PortalRunCampaign#STUCK_TICKS} and some of the goal; then, watched for two more clocks, no second
 * spell, one set-aside and one move elsewhere; never through the portal.
 *
 * STAGED, in both: the scene raised 105 above the test's floor, on stone, inside a closed shell of barrier (floor, walls,
 * roof), which nothing may dig or earn and no mob spawns on; a lit portal handed over as its own inside it (the leg is
 * under way from a lit portal on); the End fight's kit handed over, so its gate is not due; and the stronghold's
 * estimate set as if two eyes thrown earlier had crossed there ({@code StrongholdLeg.strongholdEstimateForTest}), since
 * the test world has no stronghold. Every block set is put back as the case ends ({@link FixtureGround#keep}).
 */
public final class NativeStrongholdTravelGameTests implements FabricGameTest {
    /** The tick limit: the goal, its first spell within {@code STUCK_TICKS} and some, then two more clocks. */
    static final int TICKS = 14000;
    /** Half the inside of the shell, each way across: its walls one past this. */
    static final int REACH = 6;
    /** How far west the travel test's estimate lies: well past {@code StrongholdLeg.NEAR}, short of 300. */
    static final int FAR = 200;

    /** Travel: the estimate far west, past the shell's wall. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "strongholdTravel", tickLimit = TICKS)
    public void aStrongholdItCanNeverTravelNearerStillEndsInOneStuckSpell(TestContext context) {
        run(context, "Wayfarer", StrongholdLeg.TRAVEL_TO_STRONGHOLD, "the leg end at ", -FAR, 0);
    }

    /**
     * The dig: the estimate a dozen off, within {@code StrongholdLeg.NEAR}, so it is there and digs down; the shell's
     * barrier floor refuses every step down and its walls every tunnel.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "strongholdDig", tickLimit = TICKS)
    public void aStrongholdItCanNeverDigDownToStillEndsInOneStuckSpell(TestContext context) {
        run(context, "Delver", StrongholdLeg.DIG_TO_STRONGHOLD, "the spot dug round at ", -12, -12);
    }

    private static void run(TestContext context, String name, String stage, String setAsidePrefix, int estimateX, int estimateZ) {
        // Its runtime kept on to the limit, not stopped at the fixtures' default 8,000: two clocks after the first spell.
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, TICKS - 200);
        java.util.List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        watch(context, name, lines);
        BlockPos[] origin = new BlockPos[1];
        int[] spellsBefore = {-1};
        long[] latchedBefore = {-1}, latchedAtSpell = {-1};
        int[] ticks = {-1};
        int[] firstSpell = {-1};
        boolean[] across = {false};
        String spellLine = name + " leg made no headway: " + stage + ", ";
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = REACH + 1;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 8, r + 1));
                    var barrier = Blocks.BARRIER.getDefaultState();
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 7, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean face = y == -2 || y == 7 || Math.abs(x) == r || Math.abs(z) == r;
                        world.setBlockState(cell, face ? barrier : y == -1 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
                    }
                    // Its own lit portal, east inside the shell, away from either estimate: the leg under way.
                    BlockPos frame = o.add(5, -1, -2);
                    litFrame(world, frame);
                    var site = new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1));
                    world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, new net.minecraft.util.math.Box(o).expand(r + 16), e -> true)
                            .forEach(net.minecraft.entity.mob.MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.getInventory().clear();
                    stockedForTheEnd(player);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.portalSiteForTest(site);
                    campaign.stronghold().strongholdEstimateForTest(o.getX() + 0.5 + estimateX, o.getZ() + 0.5 + estimateZ);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its shell"))
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    spellsBefore[0] = campaign.stuckSpells();
                    latchedBefore[0] = campaign.legLatchedTicks();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || ticks[0] < 0) return;
                        ticks[0]++;
                        if (pl.getServerWorld().getRegistryKey() != World.OVERWORLD) across[0] = true;
                    });
                })
                .createAndAdd(() -> {
                    // At the batch's tick limit its body is taken away before this last pass: a failure, not a crash.
                    context.assertTrue(f.player() != null, "Its body still there, " + ticks[0] + " ticks after the goal");
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(!across[0], "Never across: the shell is closed");
                    context.assertTrue(count(lines, spellLine) > 0, "A stuck spell on " + stage + ", within " + (PortalRunCampaign.STUCK_TICKS + 2400)
                            + " ticks of the goal: " + ticks[0] + " so far, stage " + f.runtime.campaignForTest(f.id).stronghold().stage() + ", lines " + lines
                            + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    firstSpell[0] = ticks[0];
                    latchedAtSpell[0] = f.runtime.campaignForTest(f.id).legLatchedTicks();
                })
                .createAndAdd(() -> {
                    context.assertTrue(firstSpell[0] <= PortalRunCampaign.STUCK_TICKS + 2400, "Within the bound: " + firstSpell[0] + " ticks");
                    context.assertTrue(f.player() != null, "Its body still there, " + (ticks[0] - firstSpell[0]) + " ticks after its first spell");
                    context.getWorld().setTimeOfDay(1000);
                    // Two more clocks after the first spell: one spell a stall, not one every clock.
                    context.assertTrue(count(lines, spellLine) == 1, "One spell on " + stage + ", not one every clock: " + lines);
                    context.assertTrue(ticks[0] - firstSpell[0] >= 2 * PortalRunCampaign.STUCK_TICKS, "Watching on: "
                            + (ticks[0] - firstSpell[0]) + " of " + 2 * PortalRunCampaign.STUCK_TICKS + " ticks after the first spell");
                })
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    long setAside = count(lines, name + " sets aside " + setAsidePrefix);
                    long rescues = lines.stream().filter(l -> l.startsWith("Goal made no progress for ") && near(l, origin[0])).count();
                    long stillLines = count(lines, name + " leg still without headway ");
                    int counted = campaign.stuckSpells() - spellsBefore[0];
                    long latched = campaign.legLatchedTicks() - latchedAtSpell[0];
                    KindredMod.LOGGER.info("Stronghold {} spells ({}): first at {} ticks of the goal, watched {} more; {} spell(s), {} counted in stuckSpells, "
                                    + "{} set aside, {} move(s) elsewhere, {} latched tick(s) after the spell ({} before it), {} still-without-headway line(s); lines {}",
                            stage, name, firstSpell[0], ticks[0] - firstSpell[0], count(lines, spellLine), counted, setAside, rescues, latched,
                            latchedAtSpell[0] - latchedBefore[0], stillLines, lines);
                    context.assertTrue(counted == 1, "One stuck spell counted in stuckSpells over the three clocks: " + counted);
                    context.assertTrue(setAside == 1, "Set aside once: " + lines);
                    context.assertTrue(rescues == counted, "One move elsewhere for each spell: " + rescues + " for " + counted);
                    context.assertTrue(stillLines <= 1, "The stall past its spell logged at most once: " + lines);
                    context.assertTrue(!across[0], "Never across");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The End fight's kit (bow, arrows, blocks, water, food, a bed), so its gate is not due, with a sword and two pickaxes. */
    static void stockedForTheEnd(net.minecraft.server.network.ServerPlayerEntity player) {
        var inventory = player.getInventory();
        inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
        inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(3, new ItemStack(Items.BREAD, 32));
        inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
        inventory.setStack(5, new ItemStack(Items.BOW));
        inventory.setStack(6, new ItemStack(Items.ARROW, 64));
        inventory.setStack(7, new ItemStack(Items.WATER_BUCKET));
        inventory.setStack(8, new ItemStack(Items.WHITE_BED));
        inventory.setStack(9, new ItemStack(Items.COBBLESTONE, 64));
    }

    /** A 4x5 obsidian frame along Z from {@code frame}, its portal lit. */
    private static void litFrame(net.minecraft.server.world.ServerWorld world, BlockPos frame) {
        for (int a = 0; a <= 3; a++) {
            world.setBlockState(frame.south(a), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(a).up(4), Blocks.OBSIDIAN.getDefaultState());
        }
        for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.up(up), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(3).up(up), Blocks.OBSIDIAN.getDefaultState());
        }
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.south(a).up(up), portal, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    private static long count(java.util.List<String> lines, String prefix) {
        return lines.stream().filter(l -> l.startsWith(prefix)).count();
    }

    /** Whether a "Goal made no progress for N ticks near X, Y, Z" line (which names no player) is this test's: near its shell. */
    private static boolean near(String line, BlockPos shell) {
        var m = java.util.regex.Pattern.compile(" near (-?\\d+), (-?\\d+), (-?\\d+) ").matcher(line);
        if (!m.find()) return false;
        BlockPos at = new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
        return at.getSquaredDistance(shell) <= (REACH + 4) * (REACH + 4);
    }

    /** {@code name}'s F-25c6k3 lines, and the campaign's "Goal made no progress … on its way to the End" lines, as logged. */
    private static void watch(TestContext context, String name, java.util.List<String> lines) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("strongholdLeg-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " leg ") || line.startsWith(name + " sets aside ")
                        || line.startsWith("Goal made no progress for ") && line.contains(" on its way to the End")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }
}
