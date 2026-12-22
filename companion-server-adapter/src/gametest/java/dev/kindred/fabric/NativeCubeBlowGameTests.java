package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * In plain terms: a measurement, not a behaviour test. How far one blow from a magma cube carries a player, against a
 * zombie's and a hoglin's, on open flat ground.
 *
 * Technical: for the Nether-arrival deaths (e40c11), at the lead's word: measured before the fight's light/heavy blow
 * model is touched. {@code NativeFightAction.safeFrom} models a light hitter's blow as 1.6 blocks straight back, and a
 * heavy one's (hoglin, zoglin, ravager, iron golem, piglin brute) as 3.6, fanned to ±90°. A magma cube is light there.
 * STAGED: a stone floor 25 across with nothing on it, NORMAL difficulty, day; the player with no goal and no gear, kept
 * at full health; the mob placed 1.5 east, targeting it. Each blow (the player's hurt flash from that mob) is followed for
 * {@link #FOLLOW} ticks or until it lands, and the most horizontal distance it reached from where it stood is recorded.
 * The player is then put back on its mark, and the mob a block and a half off again. Passes once {@link #BLOWS} blows are
 * measured with the player held still: with no goal, its own survival rules still act (a retreat may start within the
 * followed ticks), so a blow during which any action of its own ran is set aside and counted apart, not measured.
 */
public final class NativeCubeBlowGameTests implements FabricGameTest {
    private static final int MID = 30;
    private static final int BLOWS = 12;
    private static final int FOLLOW = 30;
    private static final int LIMIT = 9000;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "cubeBlowBig", tickLimit = LIMIT)
    public void aBigMagmaCubesBlow(TestContext context) {
        measure(context, "Cubebig", EntityType.MAGMA_CUBE, 4);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "cubeBlowMedium", tickLimit = LIMIT)
    public void aMediumMagmaCubesBlow(TestContext context) {
        measure(context, "Cubemid", EntityType.MAGMA_CUBE, 2);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "cubeBlowZombie", tickLimit = LIMIT)
    public void aZombiesBlow(TestContext context) {
        measure(context, "Cubezed", EntityType.ZOMBIE, 0);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "cubeBlowHoglin", tickLimit = LIMIT)
    public void aHoglinsBlow(TestContext context) {
        measure(context, "Cubehog", EntityType.HOGLIN, 0);
    }

    private void measure(TestContext context, String name, EntityType<? extends MobEntity> type, int size) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.NORMAL, true);
        MobEntity[] mob = new MobEntity[1];
        List<Double> blows = new ArrayList<>();
        List<Double> moved = new ArrayList<>();
        boolean[] acted = {false};
        double[] from = {0, 0};
        double[] most = {-1};
        int[] since = {-1};
        boolean[] logged = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 12, 0, MID - 12)), context.getAbsolutePos(new BlockPos(MID + 12, 8, MID + 12)));
                    for (int x = MID - 12; x <= MID + 12; x++) for (int z = MID - 12; z <= MID + 12; z++) {
                        context.setBlockState(x, 1, z, Blocks.STONE);
                        for (int y = 2; y <= 8; y++) context.setBlockState(x, y, z, Blocks.AIR);
                    }
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    place(context, f);
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    player.getInventory().clear();
                    Vec3d at = context.getRelative(player.getPos().add(1.5, 0, 0));
                    var m = context.spawnEntity(type, at);
                    if (m instanceof SlimeEntity cube) cube.setSize(size, true);
                    // Kept as they are by day in the Overworld: a zombie's helmet against the sun; a hoglin kept from turning.
                    if (m instanceof net.minecraft.entity.mob.ZombieEntity) m.equipStack(net.minecraft.entity.EquipmentSlot.HEAD,
                            new net.minecraft.item.ItemStack(net.minecraft.item.Items.LEATHER_HELMET));
                    if (m instanceof net.minecraft.entity.mob.HoglinEntity hoglin) hoglin.setImmuneToZombification(true);
                    m.setPersistent();
                    m.setTarget(player);
                    mob[0] = m;
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var m = mob[0];
                    player.setHealth(player.getMaxHealth());
                    player.getHungerManager().setFoodLevel(20);
                    context.getWorld().setTimeOfDay(6000);
                    if (m.isAlive()) m.setTarget(player);
                    var source = player.getRecentDamageSource();
                    boolean struck = player.hurtTime == player.maxHurtTime && source != null && source.getAttacker() == m;
                    // Held still: a blow during which any action of its own ran is set aside, not measured.
                    boolean running = f.runtime.nativeActivityStatus(dev.kindred.core.Actor.console(), f.id).work().startsWith("Running");
                    if (struck && since[0] < 0) {
                        since[0] = 0;
                        acted[0] = running;
                        most[0] = 0;
                        from[0] = player.getX();
                        from[1] = player.getZ();
                    } else if (since[0] >= 0) {
                        since[0]++;
                        acted[0] |= running;
                        most[0] = Math.max(most[0], Math.hypot(player.getX() - from[0], player.getZ() - from[1]));
                        if (since[0] >= FOLLOW || since[0] > 2 && player.isOnGround()) {
                            (acted[0] ? moved : blows).add(most[0]);
                            since[0] = -1;
                            place(context, f);
                            if (m.isAlive()) {
                                m.refreshPositionAndAngles(player.getX() + 1.5, player.getY(), player.getZ(), 90, 0);
                                m.setVelocity(Vec3d.ZERO);
                            }
                        }
                    }
                    context.assertTrue(m.isAlive(), "The mob alive (" + blows.size() + " blows measured)");
                    context.assertTrue(blows.size() >= BLOWS, "Measuring: " + blows.size() + " of " + BLOWS);
                })
                .createAndAdd(() -> {
                    if (!logged[0]) {
                        logged[0] = true;
                        var sorted = new ArrayList<>(blows);
                        sorted.sort(null);
                        StringBuilder all = new StringBuilder();
                        for (double d : blows) all.append(String.format(Locale.ROOT, " %.2f", d));
                        StringBuilder set = new StringBuilder();
                        for (double d : moved) set.append(String.format(Locale.ROOT, " %.2f", d));
                        KindredMod.LOGGER.info("Cube blow ({}): {} blows held still; median {} max {}; each:{}; set aside, an action of its own running: {}{}", name, blows.size(),
                                String.format(Locale.ROOT, "%.2f", sorted.get(sorted.size() / 2)),
                                String.format(Locale.ROOT, "%.2f", sorted.getLast()), all, moved.size(), set);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The player on its mark at the floor's middle, still. */
    private static void place(TestContext context, NativePaidSkillsGameTests.Fixture f) {
        var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
        f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
        f.player().setVelocity(Vec3d.ZERO);
    }
}
