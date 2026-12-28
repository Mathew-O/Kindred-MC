package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a player called away from iron it had begun to mine walks back to it and gets it.
 *
 * Technical: F-25c6k42. STAGED, after a play of F-25c6k35's case Deeper: the player stood under iron three blocks up in a cave's wall and
 * mined at it when a zombie came; after the fight, some blocks off, its walk back had to end right beside the ore, where there is nothing
 * to stand on. Here a zombie is set in the cave as the player mines at the ore, some ticks after its first walk there has ended, by the
 * player's own count of it, read here and never set. As soon as the player turns to the zombie it is taken away again and the player set six blocks back on the cave's floor, once.
 * The zombie stands for whatever calls a player away.
 */
public final class NativeWalksBackGameTests implements FabricGameTest {
    private static final int WATCH = 1200;
    /** Ticks after the first walk's end by which the guard's ore is let be. */
    private static final int LET_BE = 300;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "walksBack", tickLimit = 5000)
    public void calledAwayFromItsOreItWalksBackAndGetsIt(TestContext context) { run(context, "Backer", false); }

    /**
     * The guard: ore it sees from across the cave, but from no stand under it, is let be after two walks, as before. STAGED: the same ore with a shelf
     * of obsidian under it, which its stone pickaxe takes nothing from. The shelf is two deep, so that the player sees the ore from where it starts: under
     * one three deep its sight line ran five hundredths below the edge, and it saw the ore only in a hop (F-22c255).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "walksBackNoView", tickLimit = 5000)
    public void oreInViewFromNoStandIsLetBeAfterTwoWalks(TestContext context) { run(context, "Viewless", true); }

    private static void run(TestContext context, String name, boolean viewless) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] at = new BlockPos[2];
        MobEntity[] zombie = new MobEntity[1];
        int[] ticks = {-1}, ended = {-1}, begun = {-1}, away = {-1}, got = {-1}, walks = {0}, counted = {0}, last = {-1};
        boolean[] told = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = at[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = 20;
                    FixtureGround.keep(context, o.add(-r - 1, -5, -r - 1), o.add(r + 1, 11, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -4, -r), o.add(r, 10, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean cave = x >= 0 && x <= 12 && Math.abs(z) <= 5 && y >= 0 && y <= 6;
                        world.setBlockState(cell, cave ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    at[1] = o.add(13, 3, 0);
                    world.setBlockState(at[1], Blocks.IRON_ORE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    if (viewless) for (BlockPos cell : BlockPos.iterate(o.add(11, 2, -5), o.add(12, 2, 5))) world.setBlockState(cell, Blocks.OBSIDIAN.getDefaultState());
                    world.getEntitiesByClass(MobEntity.class, new Box(o).expand(r + 32), e -> true).forEach(MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 1.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(4, new ItemStack(Items.FURNACE));
                    inventory.setStack(5, new ItemStack(Items.OAK_PLANKS, 32));
                    inventory.setStack(6, new ItemStack(Items.STICK, 16));
                    inventory.setStack(7, new ItemStack(Items.COAL, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "In its cave"))
                .createAndAdd(() -> {
                    if (ticks[0] >= 0) return;
                    ticks[0] = 0;
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    context.runAtEveryTick(() -> {
                        var player = f.player();
                        if (told[0] || player == null || !player.isAlive()) return;
                        ticks[0]++;
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        int count = walksEnded(f, at[1]);
                        if (count > counted[0]) walks[0]++;
                        counted[0] = count;
                        if (progress.contains("Walk to iron ore at")) last[0] = ticks[0];
                        if (got[0] < 0 && player.getInventory().count(Items.RAW_IRON) + player.getInventory().count(Items.IRON_INGOT) > 0) got[0] = ticks[0];
                        if (ended[0] < 0 && count > 0) ended[0] = ticks[0];
                        if (viewless) return;
                        if (begun[0] < 0 && ended[0] >= 0 && ticks[0] >= ended[0] + 4 && progress.contains("Mine iron ore at")) {
                            begun[0] = ticks[0];
                            var mob = zombie[0] = EntityType.ZOMBIE.create(context.getWorld());
                            mob.refreshPositionAndAngles(player.getX() - 5, player.getY(), player.getZ(), -90, 0);
                            mob.setBaby(false);
                            mob.setPersistent();
                            context.getWorld().spawnEntity(mob);
                            mob.setTarget(player);
                        }
                        if (begun[0] >= 0 && away[0] < 0 && progress.contains("fight back")) {
                            away[0] = ticks[0];
                            zombie[0].discard();
                            player.refreshPositionAndAngles(at[0].getX() + 6.5, at[0].getY(), at[0].getZ() + 3.5, -90, 0);
                            player.setVelocity(Vec3d.ZERO);
                        }
                    });
                })
                .createAndAdd(() -> context.assertTrue(got[0] >= 0 && !viewless || (away[0] >= 0 ? ticks[0] > away[0] + WATCH : ticks[0] > (ended[0] >= 0 ? ended[0] + WATCH : 2 * WATCH)), "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("WALKSBACK {}: its walk ended at {}, mining at {}, called away at {}, iron at {}, {} walk(s) to it ended, the last asked for at {}, {} ticks | {}", name, ended[0], begun[0], away[0], got[0], walks[0], last[0], ticks[0],
                                f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                        if (zombie[0] != null) zombie[0].discard();
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    if (viewless) {
                        context.assertTrue(walks[0] >= 1, name + ": STAGING: no walk to its ore ended");
                        context.assertTrue(walks[0] <= 2 && last[0] <= ended[0] + LET_BE, name + ": " + walks[0] + " walk(s) to ore it can't get at, the last asked for " + (last[0] - ended[0]) + " ticks after the first ended");
                        return;
                    }
                    context.assertTrue(away[0] >= 0, name + ": STAGING: never called away from its ore, its walk ended at " + ended[0] + ", iron at " + got[0]);
                    context.assertTrue(got[0] > away[0], name + ": no iron in " + WATCH + " ticks after it was called away");
                })
                .completeIfSuccessful();
    }

    /** How many ended walks to {@code ore} the campaign counts: read, never set. */
    private static int walksEnded(NativePaidSkillsGameTests.Fixture f, BlockPos ore) {
        try {
            var field = PortalRunCampaign.class.getDeclaredField("approaches");
            field.setAccessible(true);
            return ((java.util.Map<?, ?>) field.get(f.runtime.campaignForTest(f.id))).get(ore.asLong()) instanceof Integer n ? n : 0;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
