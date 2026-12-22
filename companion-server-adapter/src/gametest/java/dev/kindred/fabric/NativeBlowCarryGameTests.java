package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;

import java.util.Locale;

/**
 * In plain terms: an AI player fighting with a lava trench behind it does not get knocked into the lava because it misjudged
 * how far a blow carries it; with the trench far off it still fights normally, jumping for critical hits.
 *
 * Technical: E-07e4, "safeFrom underestimates a blow's toss". The fight's edge guards ({@code KnockbackGuard}, since
 * E-07e2) read a light hitter's blow as 1.6 blocks and a heavy one's as 3.6. Measured held still on flat stone, a zombie's
 * carried the player up to 1.97 and a hoglin's up to 5.81 (NativeCubeBlowGameTests, edbd04eb).
 *
 * STAGED, every case alike: a stone floor; a lava trench three wide and two deep across it behind the player (to its
 * west), its near edge {@code d} blocks from the player's centre, set exactly by placing the player within its cell;
 * NORMAL difficulty, day; full iron armour, a stone sword. The mob 2 east of the player, after it, and the fight requested
 * on it (as in E-07e2's control).
 * <ul>
 * <li>(1) Zombie, the trench's edge 1.8 behind: the light reading (1.6) calls it safe; a blow measured up to 1.97.</li>
 * <li>(2) Hoglin, the edge 4.5 behind: the heavy reading (3.6) calls it safe; a toss measured up to 5.81.</li>
 * <li>(3) The controls: a zombie and a hoglin with the edge 7 behind; safe by any reading.</li>
 * </ul>
 * Asserted (the criteria, committed before any counted run), over {@link #WATCH} ticks from the fight's request or until
 * the mob dies: never in lava, and alive. The controls also: the mob killed, and at least one critical struck (a blow the
 * mob takes while the player is off the ground and falling). Reported: blows, criticals, the least distance to the edge.
 */
public final class NativeBlowCarryGameTests implements FabricGameTest {
    private static final int MID = 30;
    private static final int WATCH = 600;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "blowCarryZombie", tickLimit = WATCH + 400)
    public void aZombiesBlowWithLavaJustBeyondTheLightReadingNeverPutsItIn(TestContext context) {
        run(context, "Carryzed", EntityType.ZOMBIE, 1.8, false);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "blowCarryHoglin", tickLimit = WATCH + 400)
    public void aHoglinsTossWithLavaJustBeyondTheHeavyReadingNeverPutsItIn(TestContext context) {
        run(context, "Carryhog", EntityType.HOGLIN, 4.5, false);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "blowCarryZombieFar", tickLimit = WATCH + 400)
    public void withTheLavaFarBehindItStillFightsAZombieWithCriticals(TestContext context) {
        run(context, "Carryzedfar", EntityType.ZOMBIE, 7.0, true);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "blowCarryHoglinFar", tickLimit = WATCH + 400)
    public void withTheLavaFarBehindItStillFightsAHoglinWithCriticals(TestContext context) {
        run(context, "Carryhogfar", EntityType.HOGLIN, 7.0, true);
    }

    private void run(TestContext context, String name, EntityType<? extends MobEntity> type, double d, boolean control) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        MobEntity[] mob = new MobEntity[1];
        int[] criticals = {0}, blows = {0}, lastHurt = {0}, tick = {0}, inLava = {0};
        double[] edgeX = {0}, least = {99};
        boolean[] logged = {false};
        // The trench's near edge as a whole x: the player stands at (edge + d) in x, inside its cell.
        int edge = MID - 3;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(edge - 4, 0, MID - 5)), context.getAbsolutePos(new BlockPos(edge + 16, 6, MID + 5)));
                    for (int x = edge - 4; x <= edge + 16; x++) for (int z = MID - 5; z <= MID + 5; z++) {
                        boolean trench = x >= edge - 3 && x <= edge - 1;
                        for (int y = 0; y <= 1; y++) context.setBlockState(x, y, z, trench ? Blocks.LAVA : Blocks.STONE);
                        for (int y = 2; y <= 6; y++) context.setBlockState(x, y, z, Blocks.AIR);
                    }
                    var player = f.player();
                    edgeX[0] = context.getAbsolute(new net.minecraft.util.math.Vec3d(edge, 0, 0)).x;
                    var stand = context.getAbsolute(new net.minecraft.util.math.Vec3d(edge + d, 2, MID + 0.5));
                    player.refreshPositionAndAngles(stand.x, stand.y, stand.z, -90, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    player.setHealth(player.getMaxHealth());
                    world.setTimeOfDay(6000);
                    var m = type.create(world);
                    var at = context.getAbsolute(new net.minecraft.util.math.Vec3d(edge + d + 2, 2, MID + 0.5));
                    m.refreshPositionAndAngles(at.x, at.y, at.z, 90, 0);
                    m.setPersistent();
                    if (m instanceof HoglinEntity hoglin) hoglin.setImmuneToZombification(true);
                    if (m instanceof net.minecraft.entity.mob.ZombieEntity) m.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    world.spawnEntity(m);
                    if (m instanceof HoglinEntity hoglin) hoglin.getBrain().remember(MemoryModuleType.ATTACK_TARGET, player);
                    else m.setTarget(player);
                    mob[0] = m;
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeFight(f.source, f.id, mob[0].getUuid(), 0) == 1, "Fight requested"))
                .createAndAdd(() -> {
                    var player = f.player();
                    tick[0]++;
                    context.getWorld().setTimeOfDay(6000);
                    int hurt = mob[0].hurtTime;
                    if (hurt > lastHurt[0]) {
                        blows[0]++;
                        if (!player.isOnGround() && player.fallDistance > 0) criticals[0]++;
                    }
                    lastHurt[0] = hurt;
                    if (player.isInLava()) inLava[0]++;
                    if (player.isAlive()) least[0] = Math.min(least[0], player.getX() - edgeX[0]);
                    boolean over = tick[0] >= WATCH || !mob[0].isAlive() || !player.isAlive() || inLava[0] > 0;
                    context.assertTrue(over, "Watching: tick " + tick[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    String report = String.format(Locale.ROOT, "%s: in lava %d ticks, alive %s, mob dead %s, ticks %d, blows %d, criticals %d, least to the edge %.2f (edge %.1f behind)",
                            name, inLava[0], player.isAlive(), !mob[0].isAlive(), tick[0], blows[0], criticals[0], least[0], d);
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Blow carry: {}", report);
                    }
                    context.assertTrue(inLava[0] == 0, "Never in the lava: " + report);
                    context.assertTrue(player.isAlive(), "Alive: " + report);
                    if (control) {
                        context.assertTrue(!mob[0].isAlive(), "The mob killed: " + report);
                        context.assertTrue(criticals[0] >= 1, "At least one critical: " + report);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
