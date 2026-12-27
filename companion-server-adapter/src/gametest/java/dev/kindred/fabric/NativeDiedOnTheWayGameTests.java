package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * In plain terms: a player that dies on its way to a wall does not hold that against the wall, nor against the cow that stands there after.
 *
 * Technical: F-25c6k27, from #971's CI (run 51883491440). {@code NativeLessonsGameTests}' two hungry deaths each came on a climb's walk to a wall; the walk's end was
 * set aside as refused, F-25c6k23 sent the next life to the next wall, and one of the case's three cows was put in just that cell. An animal in a cell set aside is not
 * counted, so it saw two, the last two of a kind are spared (F-25c4en), and it hunted none. STAGED: that case with its walls laid three off, north and east, each death
 * brought as such a walk is under way, and the cows round the cell the second went to. The walk is the first of its life: a second there was only while it went to the
 * wall and back by turns (F-25c6k33), and the forty ticks waited before the first death ran past the one it now makes.
 */
public final class NativeDiedOnTheWayGameTests implements FabricGameTest {
    private static final int HUNTS_WITHIN = 400;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "diedOnTheWay", tickLimit = 2400)
    public void diedOnItsWayToAWallItStillHuntsTheCowThatStandsThere(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] home = new BlockPos[1], wall = new BlockPos[1];
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        int[] alive = new int[1], hunting = new int[1];
        var runner = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Wallward"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos p = home[0] = f.player().getBlockPos().toImmutable();
                    FixtureGround.keep(context, world, p.add(-4, 0, -4), p.add(4, 3, 4)); // Its walls stand out of its plot.
                    for (int along = -4; along <= 4; along++) for (int up = 0; up <= 3; up++) {
                        world.setBlockState(p.add(along, up, -4), Blocks.STONE.getDefaultState());
                        world.setBlockState(p.add(4, up, along), Blocks.STONE.getDefaultState());
                    }
                    f.player().setSpawnPoint(world.getRegistryKey(), p, 0, true, false);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                });
        for (int life = 0; life < 2; life++) {
            runner.createAndAdd(() -> {
                        BlockPos to = f.runtime.wallWalkForTest(f.id);
                        context.assertTrue(to != null, "On a climb's walk to a wall: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                        wall[0] = to;
                        var player = f.player();
                        context.getWorld().setTimeOfDay(1000);
                        player.getHungerManager().setFoodLevel(3);
                        dead[0] = player;
                        player.kill();
                        context.assertFalse(player.isAlive(), "Killed");
                    })
                    .createAndAdd(() -> {
                        var fresh = f.player();
                        context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned");
                        for (ItemEntity drop : context.getWorld().getEntitiesByClass(ItemEntity.class, new Box(home[0]).expand(10, 6, 10), drop -> true)) drop.discard();
                        alive[0] = 0;
                    })
                    .createAndAdd(() -> context.assertTrue(++alive[0] >= 2, "A moment alive"));
        }
        runner.createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    // Three, one in the very cell: with it left out the other two are the last of their kind.
                    boolean east = wall[0].getX() != home[0].getX();
                    for (int aside = -1; aside <= 1; aside++) {
                        BlockPos at = east ? wall[0].add(0, 0, aside) : wall[0].add(aside, 0, 0);
                        var cow = net.minecraft.entity.EntityType.COW.create(world);
                        cow.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                        cow.setPersistent();
                        cow.setAiDisabled(true);
                        world.spawnEntity(cow);
                    }
                    var inventory = f.player().getInventory();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 6));
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 24));
                    inventory.setStack(4, new ItemStack(Items.STICK, 19));
                    inventory.setStack(7, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(6, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(40, new ItemStack(Items.SHIELD));
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    hunting[0]++;
                    context.assertTrue(ItemMoves.count(f.player().getInventory(), Items.BEEF) >= 1 && hunting[0] <= HUNTS_WITHIN, "It hunted a cow within " + HUNTS_WITHIN
                            + " ticks, one standing where it died on its way to, " + wall[0].subtract(home[0]).toShortString() + ": " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    KindredMod.LOGGER.info("DIEDONTHEWAY Wallward hunted after {} ticks; its second death on the way to {}", hunting[0], wall[0].subtract(home[0]).toShortString());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
