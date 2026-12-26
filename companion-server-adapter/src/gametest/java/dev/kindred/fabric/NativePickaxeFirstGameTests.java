package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * In plain terms: a player shut in rock on its way to its portal, its last pickaxe gone, with the wood and stone for another in
 * its pack. It makes one, rather than dig on with its bare hands.
 *
 * Technical: F-25c4fz, STAGED after e40c14's 202 Sol, whose pack at tick 128,560 held two oak logs, seventeen sticks and a hundred
 * cobblestone; it made its pickaxe at 172,998, once it had come over its portal. Staged: a pocket five by five and three high in a
 * block of stone, the lit portal in a chamber of its own on the same level twenty along, no way between them. The goal starts
 * with the crossing kit, so that its Prepare is over; as it first makes for the portal the pickaxes are taken, the case's own pack is
 * given, and its spare pickaxe is given up for the trip, as 202 Sol's was 440 ticks before ("gathering for a spare pickaxe has stalled;
 * goes on without"). Not given up, Prepare makes one from the pack by itself.
 */
public final class NativePickaxeFirstGameTests implements FabricGameTest {
    /** A pickaxe within this of its last one gone. */
    private static final int WITHIN = 200;
    /** Its table back in its pack within this after. */
    private static final int TABLE_WITHIN = 200;
    /** How long a player that is to make none is watched. */
    private static final int WATCH = 400;

    /** STAGED (e): two logs, thirteen sticks, a stack of cobblestone, no pickaxe. One made within {@value #WITHIN} ticks, its table taken along. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxeFirst", tickLimit = 2000)
    public void withTheMakingsInItsPackItMakesItsPickaxeFirst(TestContext context) {
        scene(context, "Maker", player -> {
            player.getInventory().setStack(6, new ItemStack(Items.OAK_LOG, 2));
            player.getInventory().setStack(7, new ItemStack(Items.STICK, 13));
        }, true);
    }

    /** STAGED, a guard: two sticks and three planks, a plank short of its table. It begins nothing: its wood stays as it is. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxeFirstShort", tickLimit = 2000)
    public void aPlankShortItDoesNotBegin(TestContext context) {
        scene(context, "Shorter", player -> {
            player.getInventory().setStack(6, new ItemStack(Items.OAK_PLANKS, 3));
            player.getInventory().setStack(7, new ItemStack(Items.STICK, 2));
        }, false);
    }

    /** STAGED, a guard: the same makings and a stone pickaxe with a hundred uses left. It makes no other. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "pickaxeFirstHeld", tickLimit = 2000)
    public void withAPickaxeThatHasUsesLeftItMakesNoOther(TestContext context) {
        scene(context, "Holder", player -> {
            player.getInventory().setStack(6, new ItemStack(Items.OAK_LOG, 2));
            player.getInventory().setStack(7, new ItemStack(Items.STICK, 13));
            var worn = new ItemStack(Items.STONE_PICKAXE);
            worn.setDamage(worn.getMaxDamage() - 100);
            player.getInventory().setStack(1, worn);
        }, false);
    }

    private static int count(ServerPlayerEntity player, java.util.function.Predicate<ItemStack> of) {
        int n = 0;
        for (int s = 0; s < player.getInventory().size(); s++) if (of.test(player.getInventory().getStack(s))) n += player.getInventory().getStack(s).getCount();
        return n;
    }

    /** What the case watches in its pack: pickaxes, logs, planks, sticks, tables. */
    private static java.util.List<Integer> held(ServerPlayerEntity player) {
        return java.util.List.of(count(player, s -> s.isIn(ItemTags.PICKAXES)), count(player, s -> s.isIn(ItemTags.LOGS)), count(player, s -> s.isIn(ItemTags.PLANKS)),
                count(player, s -> s.isOf(Items.STICK)), count(player, s -> s.isOf(Items.CRAFTING_TABLE)));
    }

    private static void scene(TestContext context, String name, java.util.function.Consumer<ServerPlayerEntity> pack, boolean makes) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], made = {-1};
        java.util.List<?>[] given = new java.util.List<?>[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (origin[0] != null) return; // A step is asked again until it passes: the rock is laid once.
                    var world = context.getWorld();
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(12, 11, 12)).toImmutable();
                    BlockPos low = o.add(-8, -8, -8), high = o.add(30, 14, 8);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    for (BlockPos p : BlockPos.iterate(o.add(-2, 0, -2), o.add(2, 2, 2))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    for (BlockPos p : BlockPos.iterate(o.add(19, 0, -2), o.add(21, 3, 1))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    BlockPos frame = o.add(20, -1, -2);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its pocket"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> context.assertTrue(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("Through the portal"),
                        "Its Prepare over and on its way to the portal: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    if (given[0] != null) return;
                    f.runtime.campaignForTest(f.id).followUps().spareGivenUpForTest();
                    var inventory = f.player().getInventory();
                    for (int s = 0; s < inventory.size(); s++) {
                        var stack = inventory.getStack(s);
                        if (stack.isIn(ItemTags.PICKAXES) || stack.isIn(ItemTags.LOGS) || stack.isIn(ItemTags.PLANKS) || stack.isOf(Items.STICK) || stack.isOf(Items.CRAFTING_TABLE)) inventory.setStack(s, ItemStack.EMPTY);
                    }
                    pack.accept(f.player());
                    given[0] = held(f.player());
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    int at = ticks[0]++;
                    String now = " at tick " + at + ", " + player.getBlockPos().subtract(origin[0]).toShortString() + ", pickaxes, logs, planks, sticks, tables " + held(player) + ", given " + given[0]
                            + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!makes) {
                        if (made[0] < 0 && !held(player).equals(given[0])) made[0] = at;
                        context.assertTrue(made[0] < 0, "Its wood and its pickaxes as they were given, changed at " + made[0] + now);
                        context.assertTrue(at >= WATCH, "Watched " + WATCH + " ticks" + now);
                        return;
                    }
                    if (made[0] < 0 && count(player, s -> s.isIn(ItemTags.PICKAXES)) > 0) made[0] = at;
                    context.assertTrue(made[0] >= 0 && made[0] <= WITHIN, "A pickaxe within " + WITHIN + " ticks, made at " + made[0] + now);
                    context.assertTrue(at <= made[0] + TABLE_WITHIN && count(player, s -> s.isOf(Items.CRAFTING_TABLE)) == 1, "Its table back within " + TABLE_WITHIN + " more" + now);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("PICKAXEFIRST {} made at {}, over at {}, held {}", name, made[0], ticks[0], f.player() == null ? "-" : held(f.player()));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
