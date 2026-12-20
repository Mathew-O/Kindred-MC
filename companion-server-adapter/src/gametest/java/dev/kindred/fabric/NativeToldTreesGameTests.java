package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import dev.kindred.persistence.StoredNativePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/** Told by a teammate where it found trees, a player with no wood in a desert walks there for its logs (F-25c4cc). */
public final class NativeToldTreesGameTests implements FabricGameTest {
    private static final int FAR = 300;

    private static ServerPlayerEntity player(NativePaidSkillsGameTests.Fixture f, UUID nativeId) {
        return f.source.getServer().getPlayerManager().getPlayer(nativeId);
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f, UUID id) {
        return f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
    }

    /**
     * Two players on the Nether portal goal, three hundred blocks apart along a strip of desert: Cutter beside a stand of
     * oaks, Dune at the far end with no tree within its sight or its exploring's reach round where it started. Cutter cuts
     * its first logs and tells the team where; Dune walks there and cuts its own. In E-40's iteration 12
     * (`e40a12-66a7c0a`) on the desert seed 31102026, Echo cut its first logs 150 blocks from spawn in the first minute,
     * and Kindred looked for trees for the whole run and never made a table. Staged: a strip of sand eleven wide on stone,
     * laid flush with the floor beside it (F-22c89), open to the sky, daylight held; eight oaks at its far end; both players with bread and nothing else. Passes once
     * Dune holds a log it cut.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "toldTrees", tickLimit = 4000)
    public void toldWhereATeammateFoundTreesAPlayerWithNoWoodWalksThereForItsLogs(TestContext context) {
        scene(context, false);
    }

    /**
     * As above, with Dune set down 31 blocks off the strip's south edge as its goal starts, where its own exploring took it
     * on main's run 43688149140 (F-22c89): it explored south, walked off the strip, then two blocks over the floor, and
     * never reached a log. Passes,
     * as above, once Dune holds a log it cut.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "toldTreesOffEdge", tickLimit = 4000)
    public void setDownOffTheStripsEdgeAPlayerToldOfTreesStillWalksThereForItsLogs(TestContext context) {
        scene(context, true);
    }

    /**
     * STAGED (F-22c90): as above, off the edge, with the strip raised two over the floor beside it, its sides a bank of stone
     * under sand. On main `b2918e0d`, with no pickaxe and nothing to place, Dune came along the floor to the trees, found its
     * way up to them refused, and walked back the way it came 9 to 23 times a run: in 12 of 20 copies its wood came at 3,470
     * ticks or later, one never. Passes once Dune holds a log it cut within 3,000 ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "toldTreesNotch", tickLimit = 4000)
    public void atATwoHighSandBankItCutsANotchRatherThanWalkingBack(TestContext context) {
        scene(context, true, 2, false);
    }

    /**
     * The control (F-22c90): as above, with one more block of sand all round the strip's rim, resting on the bank's top
     * block, so that every notch cut in the bank has sand over it that would come down into the cell it steps into. It must
     * cut none such: passes if, by the time it has its wood or 3,800 ticks are out, Dune was never in a block.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "toldTreesNotchSand", tickLimit = 4000)
    public void sandOverTheNotchItNeverCutsUnderIt(TestContext context) {
        scene(context, true, 2, true);
    }

    /** The height of the topmost block with a collision shape in the column at {@code at}, looking down from {@code from}. */
    private static int floorBeside(net.minecraft.server.world.ServerWorld world, BlockPos at, int from) {
        BlockPos c = new BlockPos(at.getX(), from, at.getZ());
        while (c.getY() > world.getBottomY() && world.getBlockState(c).getCollisionShape(world, c).isEmpty()) c = c.down();
        return c.getY();
    }

    private static void scene(TestContext context, boolean offEdge) {
        scene(context, offEdge, 0, false);
    }

    private static void scene(TestContext context, boolean offEdge, int raised, boolean rim) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3900);
        UUID[] ids = new UUID[2], players = new UUID[2]; // Dune, Cutter
        BlockPos[] at = new BlockPos[1];
        boolean[] walkedThere = new boolean[1];
        int[] inWall = new int[1];
        int[] watched = new int[1];
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Dune"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeStatuses(Actor.console()).size() == 1, "Dune allocated"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Cutter"))
                .createAndAdd(() -> {
                    var statuses = f.runtime.nativeStatuses(Actor.console());
                    context.assertTrue(statuses.size() == 2 && statuses.stream().allMatch(s -> s.phase() == StoredNativePlayer.Phase.ESTABLISHED && s.connected()),
                            "Both established");
                    for (var status : statuses) {
                        int i = player(f, status.nativeId()).getName().getString().equals("Dune") ? 0 : 1;
                        ids[i] = status.id();
                        players[i] = status.nativeId();
                    }
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    var dune = player(f, players[0]);
                    // The strip is laid flush with the floor beside it (F-22c89): built two over it, its long sides were
                    // a drop a player with nothing to place could not climb back, and a player whose exploring took it
                    // off the strip never reached the trees.
                    BlockPos spawn = dune.getBlockPos().toImmutable();
                    int floor = floorBeside(world, spawn.add(0, 0, 6), spawn.getY() + 3);
                    for (int x = 0; x <= FAR + 12; x += 24) {
                        for (int side : new int[] {-6, 6}) {
                            int there = floorBeside(world, spawn.add(x, 0, side), spawn.getY() + 3);
                            context.assertTrue(there == floor, "The floor beside the strip is level: " + there + " at " + spawn.add(x, 0, side).toShortString() + ", not " + floor);
                        }
                    }
                    BlockPos p = at[0] = new BlockPos(spawn.getX(), floor + 1 + raised, spawn.getZ());
                    int top = Math.max(spawn.getY(), p.getY()) + 12 - p.getY();
                    FixtureGround.keep(context, p.add(-8, -2, -5), p.add(FAR + 12, top, 5));
                    FixtureGround.simulated(context, p.add(-8, 0, -5), p.add(FAR + 12, 0, 5));
                    for (BlockPos c : BlockPos.iterate(p.add(-8, -2, -5), p.add(FAR + 12, top, 5))) {
                        int dy = c.getY() - p.getY();
                        world.setBlockState(c, (dy == -2 ? Blocks.STONE : dy == -1 ? Blocks.SAND : Blocks.AIR).getDefaultState());
                    }
                    // Raised two (F-22c90), its stone straight on the floor: a bank of stone under sand. With the rim, one more sand on
                    // the bank's top block all round.
                    if (rim) for (BlockPos c : BlockPos.iterate(p.add(-8, 0, -5), p.add(FAR + 12, 0, 5))) {
                        int x = c.getX() - p.getX(), z = c.getZ() - p.getZ();
                        if (x == -8 || x == FAR + 12 || z == -5 || z == 5) world.setBlockState(c, Blocks.SAND.getDefaultState());
                    }
                    // A stand of eight oaks at the far end, five logs high under a crown of leaves.
                    for (int t = 0; t < 8; t++) {
                        BlockPos foot = p.add(FAR + (t % 4) * 3, 0, t < 4 ? -3 : 3);
                        world.setBlockState(foot.down(), Blocks.DIRT.getDefaultState());
                        for (int y = 0; y < 5; y++) world.setBlockState(foot.up(y), Blocks.OAK_LOG.getDefaultState());
                        for (BlockPos c : BlockPos.iterate(foot.add(-1, 3, -1), foot.add(1, 6, 1))) {
                            if (world.getBlockState(c).isAir()) world.setBlockState(c, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));
                        }
                    }
                    var cutter = player(f, players[1]);
                    dune.refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                    dune.setVelocity(Vec3d.ZERO);
                    cutter.refreshPositionAndAngles(p.getX() + FAR - 4 + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                    cutter.setVelocity(Vec3d.ZERO);
                    for (var who : new ServerPlayerEntity[] {dune, cutter}) {
                        var inventory = who.getInventory();
                        inventory.clear();
                        inventory.setStack(0, new ItemStack(Items.BREAD, 8));
                        who.setHealth(20);
                        who.getHungerManager().setFoodLevel(20);
                    }
                })
                .createAndAdd(() -> context.assertTrue(player(f, players[0]).isOnGround() && player(f, players[1]).isOnGround(), "Both on the sand"))
                .createAndAdd(() -> {
                    if (!offEdge) return;
                    // 31 blocks off the strip's south edge, where CI's explore south ended, on the floor beside the strip.
                    var world = context.getWorld();
                    BlockPos out = at[0].add(0, 3, 31);
                    while (out.getY() > world.getBottomY() && world.getBlockState(out.down()).getCollisionShape(world, out.down()).isEmpty()) out = out.down();
                    var dune = player(f, players[0]);
                    dune.refreshPositionAndAngles(out.getX() + 0.5, out.getY(), out.getZ() + 0.5, 0, 0);
                    dune.setVelocity(Vec3d.ZERO);
                    KindredMod.LOGGER.info("Told trees off the edge: Dune set down at {} from the strip's floor at {}", out.toShortString(), at[0].toShortString());
                })
                .createAndAdd(() -> context.assertTrue(player(f, players[0]).isOnGround(), "Dune on the ground"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, ids[0], SurvivalGoal.NETHER_PORTAL) == 1, "Dune's goal accepted");
                    context.assertTrue(f.runtime.startGoal(f.source, ids[1], SurvivalGoal.NETHER_PORTAL) == 1, "Cutter's goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var dune = player(f, players[0]);
                    context.assertTrue(dune != null, "Its time out with no wood: " + seen);
                    String doing = progress(f, ids[0]);
                    walkedThere[0] |= doing.contains("Walk to the trees Cutter found");
                    if (dune.isInsideWall()) inWall[0]++;
                    context.assertTrue(inWall[0] == 0, "Dune in a block at " + dune.getBlockPos().subtract(at[0]).toShortString() + ": " + seen);
                    if (watched[0]++ % 300 == 0) seen.append(watched[0]).append(": ").append(doing).append(" @ ").append(dune.getBlockPos().subtract(at[0]).toShortString()).append("; ");
                    var inventory = dune.getInventory();
                    boolean logs = false;
                    for (int slot = 0; slot < inventory.size(); slot++) logs |= inventory.getStack(slot).isIn(ItemTags.LOGS) || inventory.getStack(slot).isIn(ItemTags.PLANKS);
                    context.assertTrue(logs || rim && watched[0] >= 3800, "Dune has no wood: " + seen + " now " + doing + "; Cutter: " + progress(f, ids[1]));
                })
                .createAndAdd(() -> {
                    context.assertTrue(walkedThere[0], "Its wood from the trees it was told of: " + seen);
                    KindredMod.LOGGER.info("Told trees{}: Dune {} after {} ticks, at {}, in a block {} ticks", raised > 0 ? (rim ? " raised, sand rim" : " raised") : "",
                            watched[0] >= 3800 ? "has no wood" : "has wood", watched[0], player(f, players[0]).getBlockPos().subtract(at[0]).toShortString(), inWall[0]);
                    context.assertTrue(raised == 0 || rim || watched[0] < 3000, "STAGED (F-22c90): its wood at " + watched[0] + " ticks, not within 3000: " + seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
