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
 * In plain terms: losing to an enderman in a passage, a player puts a low roof over itself and kills the enderman from under it.
 *
 * Technical: F-25c6i17a. STAGED: a passage one wide and three high in solid stone, two ways open, an enderman beside the player and
 * after it, its AI on, brought back beside it a second after it blinks out, as it was back in the recorded scene
 * 606-kindred-176897; a stone sword, an iron chestplate, cobblestone, food 17 and nothing to eat; on easy, as every recorded game is.
 */
public final class NativeLowRoofGameTests implements FabricGameTest {
    static final int WATCH = 900;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoof5", tickLimit = 2600)
    public void losingAtFiveItKillsTheEndermanFromUnderALowRoof(TestContext context) { run(context, "Roofed", 5, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoof9", tickLimit = 2600)
    public void losingAtNineItKillsTheEndermanFromUnderALowRoof(TestContext context) { run(context, "Roofier", 9, false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoof13", tickLimit = 2600)
    public void fromThirteenItKillsTheEndermanAndLives(TestContext context) { run(context, "Roofen", 13, false); }

    /**
     * F-25c6i17e. STAGED further, after a play of the case above: as the first block over the player's head is about to go up, the enderman
     * is put in that cell for {@value #BARGE} ticks, so that the block is refused, and then at the passage's west end, as after its blink there.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofBarged", tickLimit = 2600)
    public void withTheEndermanInItsHeadsCellItRoofsThatCellAgain(TestContext context) { run(context, "Barged", 13, true); }

    private static final int BARGE = 8;

    private static void inItsHeadsCell(EndermanEntity mob, net.minecraft.entity.player.PlayerEntity player) {
        mob.refreshPositionAndAngles(Vec3d.ofBottomCenter(player.getBlockPos()), 90, 0);
    }

    private static String at(net.minecraft.entity.Entity e, BlockPos o) {
        return String.format("%.1f/%.1f/%.1f", e.getX() - o.getX() - 0.5, e.getY() - o.getY(), e.getZ() - o.getZ() - 0.5);
    }

    private static void run(TestContext context, String name, float health, boolean barge) {
        int[] barged = {0, 0};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        int[] joined = {0};
        EndermanEntity[] mob = new EndermanEntity[1];
        int[] back = {0}, ticks = {-1}, blows = {0, 0}, killedAt = {-1}, diedAt = {-1}, kept = {0, 0, 0};
        float[] last = {health}, lowest = {health};
        boolean[] told = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                // The game lets nothing hurt a player for 60 ticks after it joins: begun before that, no blow counts while it builds its roof.
                .createAndAdd(() -> {
                    if (joined[0] == 0) joined[0] = context.getWorld().getServer().getTicks();
                    context.assertTrue(context.getWorld().getServer().getTicks() - joined[0] > 80, "Its joining shield over");
                })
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
                    var server = world.getServer();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true)); // The server's own, for the tests after this one.
                    server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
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
                    f.player().setHealth(health);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    ticks[0] = 0;
                    if (barge) {
                        FixtureGround.whenDone(context, () -> NativePlaceAction.snapshotTakenForTest = null);
                        NativePlaceAction.snapshotTakenForTest = who -> {
                            if (!name.equals(who.getName().getString()) || !f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains(LowRoofStand.ROOF + "its head")) return;
                            NativePlaceAction.snapshotTakenForTest = null;
                            barged[0] = Math.max(1, ticks[0]);
                            inItsHeadsCell(mob[0], f.player());
                        };
                    }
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
                        if (barged[0] > 0 && barged[1] == 0) {
                            barged[1] = ticks[0] - barged[0] >= BARGE ? ticks[0] : 0;
                            if (barged[1] == 0) inItsHeadsCell(mob[0], player);
                            else mob[0].refreshPositionAndAngles(origin[0].getX() - 6.5, origin[0].getY(), origin[0].getZ() + 0.5, -90, 0);
                            mob[0].setTarget(player);
                        }
                        float now = player.getHealth();
                        if (now < last[0] - 1) {
                            blows[0]++;
                            var w = context.getWorld();
                            StringBuilder roof = new StringBuilder();
                            for (int x = -2; x <= 2; x++) roof.append(w.getBlockState(origin[0].add(x, 2, 0)).isAir() ? '.' : '#');
                            KindredMod.LOGGER.info("LOWROOF BLOW {} at tick {}: player {} {}, enderman {} off along, {} up; roof -2..2 {}; {}", name, ticks[0], String.format("%.2f", player.getX() - origin[0].getX() - 0.5), String.format("%.2f", player.getY() - origin[0].getY()),
                                    String.format("%.2f", mob[0].getX() - player.getX()), String.format("%.2f", mob[0].getY() - player.getY()), roof, f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                        }
                        if (ticks[0] % 40 == 0 && mob[0].isAlive()) KindredMod.LOGGER.info("LOWROOF AT {} tick {}: player {}, enderman {} {} (health {}), after it {}, sees it {}, stared at {}, its way {}", name, ticks[0],
                                at(player, origin[0]), at(mob[0], origin[0]), String.format("%.1f off", mob[0].distanceTo(player)), mob[0].getHealth(), mob[0].getTarget() == player, mob[0].canSee(player), mob[0].isProvoked(),
                                mob[0].getNavigation().isIdle() ? "none" : mob[0].getNavigation().getCurrentPath().getTarget().subtract(origin[0]).toShortString());
                        last[0] = now;
                        lowest[0] = Math.min(lowest[0], now);
                        if (killedAt[0] < 0 && !mob[0].isAlive()) killedAt[0] = ticks[0];
                        for (int k = 0; k < 3; k++) if (ticks[0] == 300 * (k + 1) - (k == 2 ? 20 : 0)) kept[k] = mob[0].isAlive() && mob[0].getTarget() == player ? 1 : 0;
                    });
                })
                .createAndAdd(() -> context.assertTrue(diedAt[0] >= 0 || killedAt[0] > 0 && ticks[0] > killedAt[0] + 40 || ticks[0] > WATCH, "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("LOWROOF {} {}: killed at {}, died at {}, {} blow(s) taken, lowest {}, the enderman's health {}, brought back {} times | {}", name, (int) health, killedAt[0], diedAt[0], blows[0],
                                lowest[0], mob[0].isAlive() ? mob[0].getHealth() : 0, back[0], f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> context.assertTrue(!barge || barged[0] > 0, name + ": no block ever on its way over its head"))
                .createAndAdd(() -> context.assertTrue(diedAt[0] < 0 && killedAt[0] > 0, name + ": died at " + diedAt[0] + ", the enderman killed at " + killedAt[0] + ", " + blows[0] + " blow(s) taken"))
                .completeIfSuccessful();
    }
}
