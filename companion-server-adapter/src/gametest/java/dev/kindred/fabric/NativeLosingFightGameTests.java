package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * MEASURE ONLY (F-25c6i17a), never to be merged. A passage one wide in solid stone, three high, two
 * ways open, an enderman beside it and after the player, its AI on; stone sword, iron chestplate, cobblestone in hand's reach, food 17 and
 * nothing to eat; easy. What each arm does from the first tick is given by PortalRunCampaign.LOSING. STAGED.
 */
public final class NativeLosingFightGameTests implements FabricGameTest {
    static final int WATCH = 900;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losinglowstrike5", tickLimit = 2600)
    public void measureLoselows5(TestContext context) { run(context, "Loselows5", "lowstrike", 5); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losinglowstrike9", tickLimit = 2600)
    public void measureLoselows9(TestContext context) { run(context, "Loselows9", "lowstrike", 9); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losinglowstrike13", tickLimit = 2600)
    public void measureLoselows13(TestContext context) { run(context, "Loselows13", "lowstrike", 13); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingroof3x5", tickLimit = 2600)
    public void measureLoserooff5(TestContext context) { run(context, "Loserooff5", "roofstill", 5); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingroof3x9", tickLimit = 2600)
    public void measureLoserooff9(TestContext context) { run(context, "Loserooff9", "roofstill", 9); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingroof3x13", tickLimit = 2600)
    public void measureLoserooff13(TestContext context) { run(context, "Loserooff13", "roofstill", 13); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingnow5", tickLimit = 2600)
    public void measureLosenow5(TestContext context) { run(context, "Losenow5", "now", 5); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingnow9", tickLimit = 2600)
    public void measureLosenow9(TestContext context) { run(context, "Losenow9", "now", 9); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingnow13", tickLimit = 2600)
    public void measureLosenow13(TestContext context) { run(context, "Losenow13", "now", 13); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingfight5", tickLimit = 2600)
    public void measureLosefight5(TestContext context) { run(context, "Losefight5", "fight", 5); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingfight9", tickLimit = 2600)
    public void measureLosefight9(TestContext context) { run(context, "Losefight9", "fight", 9); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingfight13", tickLimit = 2600)
    public void measureLosefight13(TestContext context) { run(context, "Losefight13", "fight", 13); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingwall5", tickLimit = 2600)
    public void measureLosewall5(TestContext context) { run(context, "Losewall5", "wall", 5); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingwall9", tickLimit = 2600)
    public void measureLosewall9(TestContext context) { run(context, "Losewall9", "wall", 9); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingwall13", tickLimit = 2600)
    public void measureLosewall13(TestContext context) { run(context, "Losewall13", "wall", 13); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingroof5", tickLimit = 2600)
    public void measureLoseroof5(TestContext context) { run(context, "Loseroof5", "roof", 5); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingroof9", tickLimit = 2600)
    public void measureLoseroof9(TestContext context) { run(context, "Loseroof9", "roof", 9); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "losingroof13", tickLimit = 2600)
    public void measureLoseroof13(TestContext context) { run(context, "Loseroof13", "roof", 13); }

    private static void run(TestContext context, String name, String arm, float health) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        EndermanEntity[] mob = new EndermanEntity[1];
        int[] back = {0}, ticks = {-1}, blows = {0, 0}, closedAt = {-1}, killedAt = {-1}, diedAt = {-1}, kept = {0, 0, 0};
        float[] last = {health}, lowest = {health};
        boolean[] told = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = 23;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 9, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 8, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean open = z == 0 && Math.abs(x) <= 8 && y >= 0 && y <= 2;
                        world.setBlockState(cell, open ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    BlockPos frame = o.add(-20, -1, -20);
                    NativeHurtPearlGameTests.litFrame(world, frame);
                    world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, new net.minecraft.util.math.Box(o).expand(r + 32), e -> true)
                            .forEach(net.minecraft.entity.mob.MobEntity::discard);
                    world.setTimeOfDay(1000);
                    world.getServer().setDifficulty(net.minecraft.world.Difficulty.EASY, true);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(5, new ItemStack(Items.BLAZE_ROD, 6));
                    inventory.selectedSlot = 0;
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(17);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its passage"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0];
                    var enderman = EntityType.ENDERMAN.create(world);
                    enderman.refreshPositionAndAngles(o.getX() + 1.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    enderman.setPersistent();
                    enderman.setTarget(f.player());
                    enderman.setAngryAt(f.player().getUuid());
                    enderman.setAngerTime(600);
                    world.spawnEntity(enderman);
                    mob[0] = enderman;
                    if (!arm.equals("now")) PortalRunCampaign.LOSING.put(name, arm);
                    FixtureGround.whenDone(context, () -> PortalRunCampaign.LOSING.remove(name));
                    f.player().setHealth(health);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        if (ticks[0] < 0 || diedAt[0] >= 0 || told[0]) return;
                        ticks[0]++;
                        var player = f.player();
                        if (player == null || !player.isAlive()) { diedAt[0] = ticks[0]; return; }
                        context.getWorld().setTimeOfDay(1000);
                        // STAGED: out of the passage by a blink, it is back beside the player a second later, as in the recorded scene.
                        if (mob[0].isAlive() && mob[0].squaredDistanceTo(player) > 10 * 10 && ticks[0] % 20 == 0) {
                            back[0]++;
                            double side = context.getWorld().random.nextBoolean() ? 2.5 : -1.5;
                            mob[0].refreshPositionAndAngles(origin[0].getX() + side, origin[0].getY(), origin[0].getZ() + 0.5, side > 0 ? 90 : -90, 0);
                            mob[0].setTarget(player);
                        }
                        float now = player.getHealth();
                        if (now < last[0] - 1) { blows[0]++; if (closedAt[0] < 0) blows[1]++; }
                        last[0] = now;
                        lowest[0] = Math.min(lowest[0], now);
                        if (closedAt[0] < 0 && (arm.equals("wall") || (arm.startsWith("roof") || arm.startsWith("low"))) && PortalRunCampaign.wantedForTest(context.getWorld(), player.getBlockPos(), arm).isEmpty()) closedAt[0] = ticks[0];
                        if (killedAt[0] < 0 && !mob[0].isAlive()) killedAt[0] = ticks[0];
                        for (int k = 0; k < 3; k++) if (ticks[0] == 300 * (k + 1) - (k == 2 ? 20 : 0)) kept[k] = mob[0].isAlive() && mob[0].getTarget() == player ? 1 : 0;
                    });
                })
                .createAndAdd(() -> context.assertTrue(diedAt[0] >= 0 || ticks[0] > WATCH, "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("LOSING {} {} closed {} blows {} beforeClosed {} killed {} died {} lowest {} left {} kept {}/{}/{} foe {} at {} | back {} | {}", arm, (int) health, closedAt[0], blows[0], blows[1],
                                killedAt[0], diedAt[0], lowest[0], diedAt[0] >= 0 ? 0 : f.player().getHealth(), kept[0], kept[1], kept[2], mob[0].isAlive() ? mob[0].getHealth() : 0,
                                mob[0].getBlockPos().subtract(origin[0]).toShortString(), back[0], f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
