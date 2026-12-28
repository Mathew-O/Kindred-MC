package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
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
 * In plain terms: a player walled in for a minute from mobs it is no match for digs away from them, and doesn't fill the hole it has just dug because
 * they stand higher up than it does.
 *
 * Technical: F-25c4ic, after e40c20's 404 Sol at 65, 50, -55 (two zombies 1.6 to 2.6 across from it and two to three up; it dug six cells at its head and filled
 * all six). STAGED: a dead end two long in solid stone, two zombies in a closed cell of their own by it, their target set on the player each tick; a stone
 * pickaxe and cobblestone, no shield, nothing to eat, 14 health. It shuts itself in or stands shut in, and lives its minute behind the wall through.
 *
 * <p>Each passes when it is {@value #FAR} blocks off within {@value #WITHIN} ticks of its first wait behind the wall, no cell it dug filled again before it had stepped on, and what it
 * leaves behind it, on their side, shut. HIGHER: the zombies two and three across and three up. The guards: LEVEL, they are on its own level; OVERHEAD, as HIGHER, and as it
 * first digs away the cell over its head is broken open (STAGED): that one is shut again within {@value #OPEN_FOR} ticks.
 */
public final class NativeDugAwayGameTests implements FabricGameTest {
    /** Ticks from its first wait behind the wall in which it is {@value #FAR} blocks from there; ticks the opened cell may stand open. */
    static final int WITHIN = 2_600, FAR = 8, OPEN_FOR = 100;
    private static final int REACHES = 20;
    private static final Pattern DIGS = Pattern.compile("Hole up: dig away from the [a-z ]+: clear (-?\\d+), (-?\\d+), (-?\\d+)"), SEALS = Pattern.compile("Hole up: seal (-?\\d+), (-?\\d+), (-?\\d+)");

    enum Scene { HIGHER, OVERHEAD, LEVEL }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dugAwayHigher", tickLimit = WITHIN + 1_500)
    public void fromMobsHigherUpItLeavesWhatItDugOpen(TestContext context) { run(context, "Awaydig", Scene.HIGHER); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dugAwayOverhead", tickLimit = WITHIN + 1_500)
    public void theCellOverItsHeadUnderThemIsShut(TestContext context) { run(context, "Overopen", Scene.OVERHEAD); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dugAwayLevel", tickLimit = WITHIN + 1_500)
    public void fromMobsOnItsLevelTheirSideIsShut(TestContext context) { run(context, "Samelevel", Scene.LEVEL); }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 1_200);
        BlockPos[] origin = new BlockPos[1], opened = new BlockPos[1], from = new BlockPos[1];
        List<MobEntity> mobs = new ArrayList<>();
        java.util.Map<BlockPos, BlockPos> dug = new java.util.HashMap<>(); // The cell, and where it stood as it dug it.
        List<BlockPos> filled = new ArrayList<>(), behind = new ArrayList<>();
        int[] ticks = {-1}, shut = {-1}, away = {-1}, died = {-1}, first = {-1}, openAt = {-1}, closed = {-1}, joined = {0};
        String[] doing = {""};
        boolean[] told = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (joined[0] == 0) joined[0] = context.getWorld().getServer().getTicks();
                    context.assertTrue(context.getWorld().getServer().getTicks() - joined[0] > 80, "Its joining shield over");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).up(80).toImmutable();
                    int r = REACHES, up = scene == Scene.LEVEL ? 0 : 3, by = scene == Scene.LEVEL ? 4 : 2;
                    FixtureGround.keep(context, o.add(-r - 1, -9, -r - 1), o.add(r + 1, 25, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -8, -r), o.add(r, 24, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean room = z == 0 && x >= 0 && x <= 1 && y >= 0 && y <= 1, theirs = z == 0 && x >= by && x <= by + 1 && y >= up && y <= up + 1;
                        world.setBlockState(cell, room || theirs ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState(), 2);
                    }
                    world.getEntitiesByClass(MobEntity.class, new Box(o).expand(r + 32), e -> true).forEach(MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.STONE_PICKAXE));
                    player.setHealth(14);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "In its dead end"))
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    int up = scene == Scene.LEVEL ? 0 : 3, by = scene == Scene.LEVEL ? 4 : 2;
                    for (int x = by; x <= by + 1; x++) mobs.add(zombie(context, origin[0].add(x, up, 0)));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        if (told[0] || died[0] >= 0) return;
                        ticks[0]++;
                        var player = f.player();
                        if (player == null || !player.isAlive()) { died[0] = ticks[0]; return; }
                        var world = context.getWorld();
                        world.setTimeOfDay(1000);
                        mobs.stream().filter(MobEntity::isAlive).forEach(mob -> mob.setTarget(player));
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        BlockPos feet = player.getBlockPos();
                        if (shut[0] < 0 && progress.contains("wait behind the wall")) {
                            shut[0] = ticks[0];
                            from[0] = feet.toImmutable();
                        }
                        if (shut[0] >= 0 && away[0] < 0 && feet.getSquaredDistance(from[0]) >= FAR * FAR) away[0] = ticks[0] - shut[0];
                        if (!progress.equals(doing[0])) {
                            var digs = DIGS.matcher(progress);
                            var seals = SEALS.matcher(progress);
                            if (digs.find()) {
                                dug.put(new BlockPos(Integer.parseInt(digs.group(1)), Integer.parseInt(digs.group(2)), Integer.parseInt(digs.group(3))), feet.toImmutable());
                                if (first[0] < 0) {
                                    first[0] = ticks[0];
                                    if (scene == Scene.OVERHEAD) {
                                        // STAGED: the cell over its head broken open.
                                        opened[0] = feet.up(2);
                                        world.setBlockState(opened[0], Blocks.AIR.getDefaultState());
                                        openAt[0] = ticks[0];
                                    }
                                }
                            } else if (seals.find()) {
                                BlockPos cell = new BlockPos(Integer.parseInt(seals.group(1)), Integer.parseInt(seals.group(2)), Integer.parseInt(seals.group(3)));
                                if (first[0] >= 0) (feet.equals(dug.get(cell)) ? filled : behind).add(cell);
                            }
                        }
                        if (openAt[0] >= 0 && closed[0] < 0 && !world.getBlockState(opened[0]).isAir()) closed[0] = ticks[0] - openAt[0];
                        doing[0] = progress;
                    });
                })
                .createAndAdd(() -> context.assertTrue(died[0] >= 0 || away[0] >= 0 && (openAt[0] < 0 || closed[0] >= 0 || ticks[0] - openAt[0] > OPEN_FOR) || shut[0] < 0 && ticks[0] > 600
                        || shut[0] >= 0 && ticks[0] - shut[0] > WITHIN, "Watched: " + ticks[0]))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("DUGAWAY {}: shut in at {}, first dug away at {}, {} dug, filled again {}, {} shut behind it, {} away after {} ticks, the opened cell shut after {}, died at {} | {}", scene, shut[0], first[0], dug.size(),
                                filled.stream().map(cell -> cell.subtract(from[0]).toShortString()).toList(), behind.size(), FAR, away[0], closed[0], died[0], doing[0]);
                    }
                    mobs.forEach(MobEntity::discard);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    context.assertTrue(shut[0] >= 0 && first[0] - shut[0] > 1_000, name + ": STAGING: shut in at " + shut[0] + ", first dug away at " + first[0]);
                    context.assertTrue(died[0] < 0, name + ": died at " + died[0]);
                    context.assertTrue(filled.isEmpty(), name + ": filled again what it dug: " + filled.stream().map(cell -> cell.subtract(from[0]).toShortString()).toList());
                    if (scene == Scene.OVERHEAD) context.assertTrue(closed[0] >= 0 && closed[0] <= OPEN_FOR, name + ": the opened cell shut after " + closed[0]);
                    context.assertTrue(!behind.isEmpty(), name + ": nothing shut behind it, on their side");
                    context.assertTrue(away[0] >= 0, name + ": not " + FAR + " away in " + WITHIN + " ticks");
                })
                .completeIfSuccessful();
    }

    private static MobEntity zombie(TestContext context, BlockPos at) {
        var mob = EntityType.ZOMBIE.create(context.getWorld());
        mob.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        mob.setBaby(false);
        mob.setPersistent();
        context.getWorld().spawnEntity(mob);
        return mob;
    }
}
