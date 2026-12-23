package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * In plain terms: a player that cannot get at the mob it is fighting hits the one that is on it meanwhile.
 *
 * Technical: F-25c4fc. A fight strikes its own foe alone, so while the player closed in on one out of reach, another after it
 * struck it unanswered, its swing full.
 *
 * STAGED, all cases alike: a walled floor of stone, a fence across it 3 blocks east of the player, and 6 east, over the fence, the
 * foe: a zombie held still, seen and never in reach. NORMAL difficulty, 20 health, food 20, an iron sword, iron armour, no shield.
 * The fight is asked for directly, on the foe, and again whenever it ends: nothing else decides.
 * <ul>
 * <li>Nearone: a zombie 2 west of the player, after it.</li>
 * <li>Nearcubes: three small magma cubes after it, round the place at the fence where it comes to a stand. (Set down behind it at
 * first: it walked away from them, and in 1 of 24 runs one had not hopped within reach in time.)</li>
 * <li>Nearedge: as Nearone, on a way two blocks wide with lava along its north side, a block from the player's.</li>
 * <li>Nearcreeper: a creeper 2 west, after it.</li>
 * <li>Nearpiglin: a zombified piglin at peace, held still by the place at the fence the player comes to.</li>
 * <li>Alone: no fence and nothing near, the foe let go.</li>
 * </ul>
 * Asserted, within {@link #LIMIT} ticks of the fight's start (the criteria, committed before any run):
 * <ul>
 * <li>Nearone, Nearcubes, Nearedge: every near mob dead, the player alive, and never in lava. Main fails at least 7 of 10, the
 * change passes 40 of 40.</li>
 * <li>Nearcreeper, Nearpiglin: the near one never struck by the player. Alone: the foe dead, and the player alive. Main passes at
 * least 9 of 10, the change 40 of 40.</li>
 * </ul>
 * Reported: the tick of the first blow at a near one, and the player's health at the end.
 */
public final class NativeNearFoeGameTests implements FabricGameTest {
    private static final int MID = 30, LIMIT = 200;

    private enum Near { ZOMBIE, CUBES, EDGE, CREEPER, PIGLIN, NONE }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "nearFoeOne", tickLimit = LIMIT + 500)
    public void withItsFoeOutOfReachItKillsTheZombieThatIsOnIt(TestContext context) { run(context, "Nearone", Near.ZOMBIE); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "nearFoeCubes", tickLimit = LIMIT + 500)
    public void withItsFoeOutOfReachItKillsTheSmallCubesThatAreOnIt(TestContext context) { run(context, "Nearcubes", Near.CUBES); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "nearFoeEdge", tickLimit = LIMIT + 500)
    public void besideLavaItKillsTheZombieThatIsOnItAndKeepsOutOfTheLava(TestContext context) { run(context, "Nearedge", Near.EDGE); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "nearFoeCreeper", tickLimit = LIMIT + 500)
    public void aCreeperInReachIsNotStruckOnTheWay(TestContext context) { run(context, "Nearcreeper", Near.CREEPER); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "nearFoePiglin", tickLimit = LIMIT + 500)
    public void aPiglinAtPeaceInReachIsNotStruckOnTheWay(TestContext context) { run(context, "Nearpiglin", Near.PIGLIN); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "nearFoeAlone", tickLimit = LIMIT + 500)
    public void withNothingElseNearItKillsItsFoeAsBefore(TestContext context) { run(context, "Nearalone", Near.NONE); }

    private static void run(TestContext context, String name, Near kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        MobEntity[] foe = {null};
        List<MobEntity> near = new ArrayList<>();
        int[] tick = {0}, first = {-1}, asked = {0};
        double[] nearest = {99};
        // Ticks with a near one in a blow's reach, the first of them, and the longest run of them with no blow landed.
        int[] within = {0}, since = {-1}, waited = {0}, longest = {0}, alive = {0};
        float[] health = {20};
        String[] verdict = {""};
        boolean[] burned = {false}, died = {false}, struck = {false}, logged = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 6, 0, MID - 5)), context.getAbsolutePos(new BlockPos(MID + 9, 7, MID + 5)));
                    for (int x = MID - 6; x <= MID + 9; x++) for (int z = MID - 5; z <= MID + 5; z++) {
                        boolean wall = x == MID - 6 || x == MID + 9 || Math.abs(z - MID) == 5;
                        boolean lava = kind == Near.EDGE && !wall && z < MID;
                        boolean walled = wall || kind == Near.EDGE && z > MID + 1;
                        context.setBlockState(x, 0, z, Blocks.STONE);
                        context.setBlockState(x, 1, z, lava ? Blocks.LAVA : Blocks.STONE);
                        for (int y = 2; y <= 7; y++) context.setBlockState(x, y, z, walled && y <= 4 ? Blocks.STONE : Blocks.AIR);
                    }
                    if (kind != Near.NONE) for (int z = MID - 4; z <= MID + 4; z++) {
                        if (context.getBlockState(new BlockPos(MID + 3, 2, z)).isAir()) {
                            context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(MID + 3, 2, z)), Blocks.OAK_FENCE.getDefaultState()
                                    .with(net.minecraft.block.FenceBlock.NORTH, true).with(net.minecraft.block.FenceBlock.SOUTH, true));
                        }
                    }
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 2, MID))), "Standing at its place"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.getWorld().setTimeOfDay(6000);
                    foe[0] = spawn(context, EntityType.ZOMBIE, player.getPos().add(6, 0, 0));
                    foe[0].setAiDisabled(kind != Near.NONE);
                    switch (kind) {
                        case ZOMBIE, EDGE -> near.add(spawn(context, EntityType.ZOMBIE, player.getPos().add(-2, 0, 0)));
                        case CREEPER -> near.add(spawn(context, EntityType.CREEPER, player.getPos().add(-2, 0, 0)));
                        case PIGLIN -> {
                            near.add(spawn(context, EntityType.ZOMBIFIED_PIGLIN, player.getPos().add(1.5, 0, 1.2)));
                            near.getFirst().setAiDisabled(true);
                        }
                        case CUBES -> {
                            for (double[] by : new double[][]{{2.2, 1.6}, {2.2, -1.6}, {0.6, 1.6}}) {
                                MagmaCubeEntity cube = context.spawnEntity(EntityType.MAGMA_CUBE, context.getRelative(player.getPos().add(by[0], 0, by[1])));
                                cube.setSize(1, true);
                                cube.setPersistent();
                                near.add(cube);
                            }
                        }
                        case NONE -> { }
                    }
                    if (kind == Near.NONE) foe[0].setTarget(player);
                    else if (kind != Near.PIGLIN) near.forEach(mob -> mob.setTarget(player));
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, foe[0].getUuid(), 0) == 1, "Fight requested");
                    asked[0] = 1;
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    tick[0]++;
                    burned[0] |= player.isInLava();
                    died[0] |= !player.isAlive();
                    if (!died[0]) health[0] = player.getHealth();
                    boolean inReach = near.stream().anyMatch(mob -> mob.isAlive() && player.canInteractWithEntity(mob, 0) && player.canSee(mob));
                    int left = (int) near.stream().filter(MobEntity::isAlive).count();
                    boolean landed = left < alive[0] || near.stream().anyMatch(mob -> mob.hurtTime == mob.maxHurtTime && mob.hurtTime > 0);
                    alive[0] = left;
                    if (inReach) {
                        within[0]++;
                        if (since[0] < 0) since[0] = tick[0];
                    }
                    waited[0] = inReach && !landed ? waited[0] + 1 : 0;
                    longest[0] = Math.max(longest[0], waited[0]);
                    for (var mob : near) {
                        if (mob.isAlive()) nearest[0] = Math.min(nearest[0], player.distanceTo(mob));
                        var source = mob.getRecentDamageSource();
                        if (source != null && source.getAttacker() == player) {
                            struck[0] = true;
                            if (first[0] < 0) first[0] = tick[0];
                        }
                    }
                    if (!died[0] && foe[0].isAlive() && !f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("ACTIVE")
                            && f.runtime.nativeFight(f.source, f.id, foe[0].getUuid(), 0) == 1) asked[0]++;
                    boolean done = kind == Near.NONE ? !foe[0].isAlive() : kind != Near.CREEPER && kind != Near.PIGLIN && near.stream().noneMatch(MobEntity::isAlive);
                    context.assertTrue(done || died[0] || burned[0] || tick[0] >= LIMIT, "The fight goes on: " + tick[0]);
                })
                .createAndAdd(() -> {
                    // Judged once, on the tick the watch ended: this step is asked again each tick after a failure, while the fight goes on.
                    if (logged[0]) throw new net.minecraft.test.GameTestException("Judged already: " + verdict[0]);
                    long left = near.stream().filter(MobEntity::isAlive).count();
                    String report = String.format(Locale.ROOT, "%d ticks, %d of %d near alive, the nearest it came %.1f, first struck at %d, foe dead %s, player alive %s at %.1f health, in lava %s, fights asked %d; one in reach from %d, %d ticks in all, %d at the longest with no blow landed",
                            tick[0], left, near.size(), nearest[0], first[0], !foe[0].isAlive(), !died[0], health[0], burned[0], asked[0], since[0], within[0], longest[0]);
                    logged[0] = true;
                    verdict[0] = report;
                    KindredMod.LOGGER.info("Near foe ({}): {}", name, report);
                    switch (kind) {
                        case ZOMBIE, CUBES, EDGE -> {
                            context.assertTrue(!died[0] && !burned[0], "Alive and never in the lava: " + report);
                            context.assertTrue(left == 0, "Those on it killed: " + report);
                        }
                        case CREEPER, PIGLIN -> {
                            context.assertTrue(nearest[0] <= 2.8, "Staged: the near one came in reach: " + report);
                            context.assertTrue(!struck[0], "The near one not struck: " + report);
                        }
                        case NONE -> context.assertTrue(!died[0] && !foe[0].isAlive(), "Its foe killed: " + report);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static MobEntity spawn(TestContext context, EntityType<? extends MobEntity> type, Vec3d at) {
        MobEntity mob = context.spawnEntity(type, context.getRelative(at));
        // A cap, so the day does not burn it, and nothing in its hand.
        mob.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        mob.setPersistent();
        return mob;
    }
}
