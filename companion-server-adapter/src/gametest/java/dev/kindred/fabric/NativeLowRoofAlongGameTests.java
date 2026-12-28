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
 * In plain terms: under a roof of its own longer than its arm, a player goes along under it to where it reaches the enderman at its end;
 * and never to a place less covered than the one it leaves.
 *
 * Technical: F-25c6i17d. STAGED, after a play of {@link NativeLowRoofGameTests} from 9 health: the passage of those cases, shut four blocks
 * east of the player's middle, its roof up already over the player and three cells west of it, the enderman beyond that roof and after the
 * player, brought back there when it blinks out; on easy, a stone sword, an iron chestplate, cobblestone, food 17 and nothing to eat.
 */
public final class NativeLowRoofAlongGameTests implements FabricGameTest {
    static final int WATCH = 900;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofAlong", tickLimit = 2600)
    public void underALongerRoofItGoesAlongToWhereItReachesTheEnderman(TestContext context) { run(context, "Alonger", false); }

    /** The guard: the roof has a hole one cell on, so the next cell west isn't as covered. It stays where it is. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofHole", tickLimit = 2600)
    public void itNeverStepsToACellLessCovered(TestContext context) { run(context, "Holed", true); }

    private static String at(net.minecraft.entity.Entity e, BlockPos o) {
        return String.format("%.1f/%.1f/%.1f", e.getX() - o.getX() - 0.5, e.getY() - o.getY(), e.getZ() - o.getZ() - 0.5);
    }

    private static void run(TestContext context, String name, boolean hole) {
        float health = 9;
        int[] less = {0}, moved = {0};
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
                        boolean roof = z == 0 && y == 2 && x >= -1 && x <= 3 && !(hole && x == 0);
                        boolean open = z == 0 && x >= -8 && x <= 3 && y >= 0 && y <= 2 && !roof;
                        world.setBlockState(cell, open ? Blocks.AIR.getDefaultState() : roof ? Blocks.COBBLESTONE.getDefaultState() : Blocks.STONE.getDefaultState());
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
                    player.refreshPositionAndAngles(o.getX() + 2.5, o.getY(), o.getZ() + 0.5, 90, 0);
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
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].east(2)), "In its passage"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0];
                    var enderman = EntityType.ENDERMAN.create(world);
                    enderman.refreshPositionAndAngles(o.getX() - 1.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    enderman.setPersistent();
                    enderman.setTarget(f.player());
                    enderman.setAngryAt(f.player().getUuid());
                    enderman.setAngerTime(600);
                    world.spawnEntity(enderman);
                    mob[0] = enderman;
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
                        if (mob[0].isAlive() && !new net.minecraft.util.math.Box(origin[0]).expand(9, 1, 0.5).contains(mob[0].getPos()) && ticks[0] % 20 == 0) {
                            back[0]++;
                            double side = -1.5;
                            mob[0].refreshPositionAndAngles(origin[0].getX() + side, origin[0].getY(), origin[0].getZ() + 0.5, -90, 0);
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
                        // Along under its roof, never onto a cell with an opening an enderman could see in by: read from the ground itself.
                        if (f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("Low roof: along")) {
                            moved[0]++;
                            BlockPos under = SupportLevel.standsIn(player);
                            for (int x = -1; x <= 1; x++) {
                                BlockPos cell = under.add(x, 0, 0);
                                if (context.getWorld().getBlockState(cell).isAir() && context.getWorld().getBlockState(cell.up(2)).isAir()) less[0]++;
                            }
                        }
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
                        KindredMod.LOGGER.info("LOWROOFALONG {} {}: along {} ticks, less covered in {}, killed at {}, died at {}, {} blow(s) taken, lowest {}, the enderman's health {}, brought back {} times | {}", name, (int) health, moved[0], less[0], killedAt[0], diedAt[0], blows[0],
                                lowest[0], mob[0].isAlive() ? mob[0].getHealth() : 0, back[0], f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    mob[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    context.assertTrue(less[0] == 0, name + ": less covered in " + less[0] + " ticks of its way along");
                    context.assertTrue(diedAt[0] < 0, name + ": died at " + diedAt[0]);
                    if (hole) context.assertTrue(moved[0] == 0, name + ": went along for " + moved[0] + " ticks toward the hole");
                    else context.assertTrue(killedAt[0] > 0, name + ": the enderman still alive, " + blows[0] + " blow(s) taken, along " + moved[0] + " ticks");
                })
                .completeIfSuccessful();
    }
}
