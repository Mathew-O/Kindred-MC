package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * In plain terms: a player in a hole far over its portal, with no way down to it from there, climbs out of the hole. It does not climb
 * one step, walk back down it toward the portal, and climb it again.
 *
 * Technical: F-35c3, STAGED on real ground, each cut from a kept world, raised, bedrock for its lowest layer, the lit portal handed over where
 * it lay from there, and the bag set out by hand.
 * <ul><li>Circler: over 707's portal, where CI SPEED's tenR6 went round to its end. Nothing is laid but the lowest layer. As there, two digs have
 * met water beside it and its farther starts are used up; it has pickaxes enough, its search for wood being over in the run.
 * <li>Stranded and Pitted: longR1's pit over the same portal (352 climb steps undone), its dig given up in the one, as in the run, and in the
 * other refused at the pit's floor by bedrock laid there, and still to be begun from higher up.
 * <li>Shallow: the same with the ground over it taken off, four deep under the sky, watched to the end for what it does once it is up (the lead's case).
 * Its ground goes on 96 blocks round it (62 north, where the kept world's file ends), the same world's; before, it ended 16 blocks off, over nothing.
 * <li>Sunken: 505's pit, where two of e40c14's players ended their game. A guard: from its ground alone a way up is found on either side.</ul>
 */
public final class NativeKeptClimbGameTests implements FabricGameTest {
    private static final int WATCH = 2400;
    /** Up so many blocks from where it began it is out of the hole. */
    private static final int OUT = 8;
    /** Within so many across of where it began, and no higher, it is at the bottom of its pit; once out, back there at most once (the lead's bar). */
    private static final int SAME = 4;
    /** Shallow's ground round the pit, from where it begins: the first and the last block of climbplain-707, a wider cut of the same kept world. */
    private static final BlockPos PLAIN = new BlockPos(-96, -1, -62), PLAIN_END = new BlockPos(96, 3, 96);

    @GameTest(templateName = FixtureGround.FIELD, batchId = "keptClimbPit", tickLimit = WATCH + 600)
    public void in707sPitOverItsPortalItClimbsOut(TestContext context) {
        run(context, "Pitted", "climbpit-707", new BlockPos(-5 + 21, 57 - 56, 62 - 46), new BlockPos(0, -110, 0), 20, 20, true, false, 0, List.of(),
                List.of(new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.BREAD, 31), new ItemStack(Items.COBBLESTONE, 64)));
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "keptClimbGivenUp", tickLimit = WATCH + 600)
    public void in707sPitWithItsDigGivenUpItClimbsOut(TestContext context) {
        run(context, "Stranded", "climbpit-707", new BlockPos(-5 + 21, 57 - 56, 62 - 46), new BlockPos(0, -110, 0), 20, 20, true, true, 0, List.of(),
                List.of(new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.BREAD, 31), new ItemStack(Items.COBBLESTONE, 64)));
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "keptClimbCircle", tickLimit = WATCH + 600)
    public void over707sPortalWithNoStartLeftItClimbsOut(TestContext context) {
        run(context, "Circler", "climbcircle-707", new BlockPos(-5 + 22, 53 - 46, 62 - 44), new BlockPos(0, -106, 0), 20, 20, false, false, 0, List.of(new BlockPos(-12 + 22, 58 - 46, 62 - 44), new BlockPos(18 + 22, 58 - 46, 76 - 44)),
                List.of(new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.BREAD, 30), new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.WATER_BUCKET)));
    }

    /** Longr1's pit with the ground over it taken off, four deep and open to the sky: led back once, it wants to go farther up than there is. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "keptClimbShallow", tickLimit = WATCH + 600)
    public void outOfAShallowPitItNeitherStandsAndWaitsNorJumpsBackDown(TestContext context) {
        run(context, "Shallow", "climbpit-707", new BlockPos(-5 + 21, 57 - 56, 62 - 46), new BlockPos(0, -110, 0), 20, 20, true, true, 4, List.of(),
                List.of(new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.BREAD, 31), new ItemStack(Items.COBBLESTONE, 64)));
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "keptClimb505", tickLimit = WATCH + 600)
    public void in505sPitWithItsDigGivenUpItClimbsOut(TestContext context) {
        run(context, "Sunken", "climbpit-505", new BlockPos(-79 + 96, 48 - 47, 2 + 14), new BlockPos(-1, -73, 0), 20, 16, false, true, 0, List.of(),
                List.of(new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.STICK, 11), new ItemStack(Items.BREAD, 16)));
    }

    private static void run(TestContext context, String name, String ground, BlockPos start, BlockPos toPortal, float health, int food, boolean deep, boolean givenUp, int open, List<BlockPos> marks, List<ItemStack> bag) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH);
        BlockPos[] origin = new BlockPos[1];
        int[] n = {0, 0, 0, 0, 0}; // Ticks; highest over its start; climb steps asked for; steps undone; the tick it was out.
        int[] idle = {0, 0, 0}; // Ticks on end with nothing under way since its goal began; the most; jumps down asked for once up out of an open pit.
        int[] step = {Integer.MIN_VALUE, 0}; // The height its last climb step was asked at, and whether a way to the portal was asked for from over it since.
        int[] edge = {Integer.MAX_VALUE}; // How near it came to the outer edge of its ground, up to the end of its watch.
        BlockPos[] laid = new BlockPos[2]; // Its ground's first and last block, from where it begins.
        int[] idleEdge = {0}; // How near that edge it was at its longest with nothing under way.
        int[] back = {0, 0}; // Whether it is at the bottom of its pit, and how often it came back there after it was first out.
        String[] was = {""};
        StringBuilder trace = new StringBuilder();
        // Over 707's portal with every farther start used up. F-35c3 by itself has it climb out; with F-25c6k25 it may dig down from where it stands instead, once it has said
        // so: "no farther start left; tries it from where it stands". Then being three down on that dig ends the case as being out does. The other checks are as they were.
        List<String> digsHere = name.equals("Circler") ? lastPlaces(context, name) : List.of();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = new BlockPos(f.player().getBlockPos().getX() + 4000, -57 - toPortal.getY(), f.player().getBlockPos().getZ()).toImmutable();
                    BlockPos corner = o.subtract(start), portal = o.add(toPortal);
                    var cut = world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", ground)).orElseThrow();
                    BlockPos far = corner.add(cut.getSize());
                    BlockPos from = open > 0 ? o.add(PLAIN) : corner, to = open > 0 ? o.add(PLAIN_END).add(1, 1, 1) : far;
                    laid[0] = from.subtract(o);
                    laid[1] = to.add(-1, -1, -1).subtract(o);
                    // Its ground was left standing as it ended, its pools running on: taken away, and what ran out of it (F-22c232).
                    FixtureGround.farGround(context, from, to.add(-1, -1, -1));
                    for (BlockPos[] box : new BlockPos[][] {{from, to}, {portal.add(-8, 0, -8), portal.add(8, 0, 8)}}) {
                        for (int x = box[0].getX() >> 4; x <= box[1].getX() >> 4; x++) for (int z = box[0].getZ() >> 4; z <= box[1].getZ() >> 4; z++) world.setChunkForced(x, z, true);
                        FixtureGround.whenDone(context, () -> {
                            for (int x = box[0].getX() >> 4; x <= box[1].getX() >> 4; x++) for (int z = box[0].getZ() >> 4; z <= box[1].getZ() >> 4; z++) world.setChunkForced(x, z, false);
                        });
                    }
                    if (open > 0) world.getStructureTemplateManager().getTemplate(Identifier.of("kindred_gametest", "climbplain-707")).orElseThrow()
                            .place(world, from, from, new StructurePlacementData(), world.getRandom(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
                    cut.place(world, corner, corner, new StructurePlacementData(), world.getRandom(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
                    // The rock beside the pit's lowest cells as well, so that its dig down is refused from one up too, as in the run, where it was given up.
                    if (deep) for (BlockPos at : BlockPos.iterate(from.up(), to.add(-1, 0, -1).withY(corner.getY() + 1))) {
                        if (world.getBlockState(at).isOpaqueFullCube(world, at)) world.setBlockState(at, Blocks.BEDROCK.getDefaultState());
                    }
                    if (open > 0) for (BlockPos at : BlockPos.iterate(corner.withY(o.getY() + open), far.add(-1, -1, -1))) world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
                    BlockPos frame = portal.add(0, -1, -1);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    for (int slot = 0; slot < bag.size(); slot++) inventory.setStack(slot, bag.get(slot).copy());
                    if (givenUp) f.runtime.campaignForTest(f.id).stronghold().descentGivenUpForTest(portal);
                    if (!marks.isEmpty()) f.runtime.campaignForTest(f.id).stronghold().farStartsSpentForTest(world.getRegistryKey(), portal, marks.stream().map(corner::add).toList());
                    f.player().setHealth(health);
                    f.player().getHungerManager().setFoodLevel(food);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In the hole: at " + f.player().getBlockPos().subtract(origin[0]).toShortString()))
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "Alive after " + n[0] + "; trace " + trace);
                    BlockPos at = player.getBlockPos().subtract(origin[0]);
                    String goal = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    n[1] = Math.max(n[1], at.getY());
                    int here = Math.min(Math.min(at.getX() - laid[0].getX(), laid[1].getX() - at.getX()), Math.min(at.getZ() - laid[0].getZ(), laid[1].getZ() - at.getZ()));
                    edge[0] = Math.min(edge[0], here);
                    boolean bottom = at.getY() <= 0 && Math.abs(at.getX()) <= SAME && Math.abs(at.getZ()) <= SAME;
                    if (n[4] > 0 && bottom && back[0] == 0) back[1]++;
                    back[0] = bottom ? 1 : 0;
                    boolean climbs = goal.contains("Climb to find another way: step up"), way = goal.contains("Walk to the portal") || goal.contains("Make a way to the portal");
                    if (climbs && !goal.equals(was[0])) {
                        n[2]++;
                        if (step[1] == 1 && at.getY() <= step[0]) n[3]++;
                        step[0] = at.getY();
                        step[1] = 0;
                    } else if (way && at.getY() > step[0] && step[0] != Integer.MIN_VALUE) {
                        step[1] = 1;
                    }
                    if (!goal.equals(was[0]) && trace.length() < 3000) trace.append(n[0]).append(": ").append(at.toShortString()).append(' ').append(goal.replaceFirst("End: Nether: ", "")).append("; ");
                    idle[0] = f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("IDLE") ? idle[0] + 1 : 0;
                    if (idle[0] > idle[1]) idleEdge[0] = here;
                    idle[1] = Math.max(idle[1], idle[0]);
                    if (open > 0 && at.getY() >= open && goal.contains("no way on from here") && goal.contains("ump") && !goal.equals(was[0])) idle[2]++;
                    was[0] = goal;
                    n[0]++;
                    boolean out = at.getY() >= (open > 0 ? open : OUT) && player.isOnGround();
                    if (!digsHere.isEmpty() && at.getY() <= -3 && !out) {
                        out = true;
                        KindredMod.LOGGER.info("KEPT CLIMB {}: on its way down after {} ticks, {}", name, n[0], digsHere.getFirst());
                    }
                    if (out && n[4] == 0) n[4] = n[0];
                    if (open > 0) out = false; // Watched to the end, for what it does up there.
                    context.assertTrue(out || n[0] >= WATCH, "In the hole still");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("KEPT CLIMB {}: out at {}, {} ticks watched, {} up at most, {} climb steps asked for, {} undone, at {}", name, n[4], n[0], n[1], n[2], n[3],
                            f.player().getBlockPos().subtract(origin[0]).toShortString());
                    KindredMod.LOGGER.info("KEPT CLIMB {} idle: {} ticks on end at most, then {} from the edge, {} jumps down asked for from up there", name, idle[1], idleEdge[0], idle[2]);
                    KindredMod.LOGGER.info("KEPT CLIMB {} edge: {} blocks from its ground's outer edge at the nearest; back at the bottom {} times once out; past the edge {}, judged at {}", name, edge[0], back[1], edge[0] < 0 ? "yes" : "no",
                            f.player().getBlockPos().subtract(origin[0]).toShortString());
                    KindredMod.LOGGER.info("KEPT CLIMB {} trace: {}", name, trace);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(n[4] > 0, name + ": not out of its hole in " + WATCH + " ticks, " + n[1] + " up at most, " + n[3] + " of " + n[2] + " climb steps undone"))
                .createAndAdd(() -> context.assertTrue(idle[1] <= 40 && idle[2] == 0, name + ": it stood " + idle[1] + " ticks on end with nothing under way, and was asked to jump down " + idle[2] + " times"))
                .createAndAdd(() -> context.assertTrue(back[1] <= 1, name + ": back at the bottom of its pit " + back[1] + " times once it was out"))
                .completeIfSuccessful();
    }

    /** What {@code name} says of a dig from where it stands, no farther start left (F-25c6k25). */
    private static List<String> lastPlaces(TestContext context, String name) {
        var lines = new java.util.concurrent.CopyOnWriteArrayList<String>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("keptClimb", null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " ") && line.contains("no farther start left; tries it from where it stands")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }
}
