package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: a player that needs stone or wood goes to what it has seen, and does not know of stone or a tree behind the ground.
 *
 * Technical: F-22c215 step 2, STAGED, every case: a floor of dirt over stone under the open sky, by day, on the way to a portal. For stone it has a wooden pickaxe, a
 * table, planks and sticks, and no stone; for wood it has bread alone. The case's own stone or logs are the only ones bare.
 *
 * <p>HOLLOW: stone in the floor of a sealed hollow in the dirt, {@value #HOLLOW_ALONG} along and {@value #HOLLOW_DOWN} down, within the six it takes stone from. It fails at its first step
 * toward it, and passes with {@value #ENOUGH} cobblestone from under the dirt if it doesn't know of it. OPEN: a pillar of stone {@value #PILLAR} off in the open, dug. LEFT: the same, a wall of
 * dirt set before it once it is known, dug. BURIED: a trunk in a sealed hollow under the ground; no step toward it and not known in {@value #WATCHED} ticks. CROWN: a tree with all its logs
 * behind a wall and its leaves over it, cut.
 */
public final class NativeStoneBySightGameTests implements FabricGameTest {
    static final int HOLLOW_ALONG = 4, HOLLOW_DOWN = 4, PILLAR = 5, TREE = 14, ENOUGH = 3, WATCHED = 600, WITHIN = 1500, DEEP = 12, DIRT = 7;

    enum Scene { HOLLOW, OPEN, LEFT, BURIED, CROWN }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stoneSightHollow", tickLimit = WITHIN + 600)
    public void itKnowsNoStoneInAHollowUnderTheGround(TestContext context) { run(context, "Hollis", Scene.HOLLOW); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stoneSightOpen", tickLimit = WITHIN + 600)
    public void itTakesStoneInTheOpen(TestContext context) { run(context, "Openly", Scene.OPEN); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stoneSightLeft", tickLimit = WITHIN + 600)
    public void itTakesStoneItSawOnce(TestContext context) { run(context, "Leftover", Scene.LEFT); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stoneSightBuried", tickLimit = WITHIN + 600)
    public void itKnowsNoTreeUnderTheGround(TestContext context) { run(context, "Buried", Scene.BURIED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stoneSightCrown", tickLimit = WITHIN + 600)
    public void itCutsATreeWhoseCrownItSees(TestContext context) { run(context, "Crowner", Scene.CROWN); }

    private static List<BlockPos> targets(Scene scene, BlockPos o) {
        var at = new ArrayList<BlockPos>();
        switch (scene) {
            case HOLLOW -> { for (int z = 0; z <= 2; z++) at.add(o.add(HOLLOW_ALONG, -HOLLOW_DOWN - 1, z)); }
            case OPEN, LEFT -> { for (int y = 0; y <= 2; y++) for (int z = 0; z <= 1; z++) at.add(o.add(PILLAR, y, z)); }
            case BURIED -> { for (int y = 0; y <= 2; y++) at.add(o.add(TREE, -5 + y, 0)); }
            case CROWN -> { for (int y = 0; y <= 3; y++) at.add(o.add(TREE, y, 0)); }
        }
        return at;
    }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", " picked up");
        BlockPos o = context.getAbsolutePos(new BlockPos(36, DEEP + 1, 40)).toImmutable();
        List<BlockPos> targets = targets(scene, o);
        boolean wood = scene == Scene.BURIED || scene == Scene.CROWN;
        long[] began = {-1};
        boolean[] known = {false};
        String[] verdict = {null};
        double[] nearest = {Double.MAX_VALUE};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = o.add(-34, -DEEP, -34), high = o.add(38, 12, 34);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, (p.getY() >= o.getY() ? Blocks.AIR : p.getY() >= o.getY() - DIRT ? Blocks.DIRT : Blocks.STONE).getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                    var air = Blocks.AIR.getDefaultState();
                    if (scene == Scene.HOLLOW) for (BlockPos p : BlockPos.iterate(o.add(HOLLOW_ALONG, -HOLLOW_DOWN, 0), o.add(HOLLOW_ALONG + 2, -HOLLOW_DOWN + 1, 2))) world.setBlockState(p, air);
                    if (scene == Scene.BURIED) for (BlockPos p : BlockPos.iterate(o.add(TREE - 2, -5, -2), o.add(TREE + 2, -2, 2))) world.setBlockState(p, air);
                    if (scene == Scene.CROWN) {
                        for (BlockPos p : BlockPos.iterate(o.add(TREE - 5, 0, -9), o.add(TREE - 5, 4, 9))) world.setBlockState(p, Blocks.DIRT.getDefaultState());
                        for (BlockPos p : BlockPos.iterate(o.add(TREE - 1, 4, -1), o.add(TREE + 1, 7, 1))) world.setBlockState(p, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));
                    }
                    for (BlockPos p : targets) world.setBlockState(p, (wood ? Blocks.OAK_LOG : Blocks.STONE).getDefaultState());
                    f.player().requestTeleport(o.getX() + 0.5, o.getY(), o.getZ() + 0.5); // STAGED.
                    world.setTimeOfDay(1000);
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    inventory.setStack(4, new ItemStack(Items.BREAD, 16));
                    if (wood) return;
                    inventory.setStack(0, new ItemStack(Items.WOODEN_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(2, new ItemStack(Items.OAK_PLANKS, 16));
                    inventory.setStack(3, new ItemStack(Items.STICK, 8));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "On its floor"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.assertTrue(verdict[0] == null, verdict[0]); // Once it has failed, it has failed.
                    var player = f.player();
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    if (began[0] < 0) began[0] = context.getTick();
                    long ticks = context.getTick() - began[0];
                    var campaign = f.runtime.campaignForTest(f.id);
                    var knowledge = campaign == null ? null : campaign.knowledge();
                    boolean knows = knowledge != null && targets.stream().anyMatch(p -> knowledge.knows(wood ? WorldKnowledge.Kind.LOG : WorldKnowledge.Kind.STONE, p));
                    if (scene == Scene.LEFT && knows && !known[0]) for (BlockPos p : BlockPos.iterate(o.add(PILLAR - 2, 0, -4), o.add(PILLAR - 2, 4, 5))) world.setBlockState(p, Blocks.DIRT.getDefaultState()); // STAGED: out of its sight from now.
                    known[0] |= knows;
                    boolean cut = targets.stream().anyMatch(p -> world.getBlockState(p).isAir());
                    boolean toward = lines.stream().anyMatch(l -> targets.stream().anyMatch(p -> l.contains(" at " + p.getX() + ", " + p.getY() + ", " + p.getZ())));
                    int cobble = player == null ? 0 : player.getInventory().count(Items.COBBLESTONE);
                    boolean hidden = scene == Scene.HOLLOW || scene == Scene.BURIED;
                    String failure = player == null || !player.isAlive() ? "The player died"
                            : hidden && (cut || toward) ? "Makes for what it never saw"
                            : hidden && known[0] && (scene == Scene.HOLLOW ? cobble >= ENOUGH || ticks >= WITHIN : ticks >= WATCHED) ? "Knows what it never saw"
                            : scene == Scene.HOLLOW ? cobble >= ENOUGH ? "" : ticks >= WITHIN ? "No stone from under the dirt" : null
                            : scene == Scene.BURIED ? ticks >= WATCHED ? "" : null
                            : cut ? "" : ticks >= WITHIN ? "What it saw not taken" : null;
                    if (player != null && scene == Scene.HOLLOW) for (BlockPos p : targets) nearest[0] = Math.min(nearest[0], Math.hypot(player.getX() - p.getX() - 0.5, player.getZ() - p.getZ() - 0.5));
                    if (failure == null) throw new GameTestException("Watching: " + ticks);
                    String told = scene + ": " + ticks + " ticks after its goal, known " + known[0] + ", taken " + cut + ", set out for " + toward + ", cobblestone " + cobble + (scene == Scene.HOLLOW ? String.format(java.util.Locale.ROOT, ", at its nearest %.1f along from the hollow's stone", nearest[0]) : "");
                    KindredMod.LOGGER.info("Stone-by-sight fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
                    if (!failure.isEmpty()) verdict[0] = GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.subList(Math.max(0, lines.size() - 8), lines.size())));
                    context.assertTrue(failure.isEmpty(), verdict[0]);
                })
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
