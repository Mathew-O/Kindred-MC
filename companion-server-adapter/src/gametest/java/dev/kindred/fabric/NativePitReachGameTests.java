package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * What a zombie can do to a player three down in a 1×1 pit (F-25c4di1h's open edge, the lead's measure before any change):
 * in 1.21.1 a mob strikes when its attack box, its own box widened sideways only ({@code MobEntity.getAttackBox}, by
 * {@code ATTACK_RANGE}, vertically not at all), meets the target's hitbox ({@code MobEntity.isInAttackRange}). These are
 * measures, not the slice's bar.
 */
public final class NativePitReachGameTests implements FabricGameTest {
    /** How long each case is watched. */
    private static final int WATCH = 200;

    /**
     * In plain terms: a zombie standing right over the top of a 1×1 pit, with the player three blocks down in it, cannot hit
     * the player.
     *
     * Technical: STAGED. A column of stone with a 1×1 pit three deep and its floor; the player (no goal, standing still) on
     * the floor, health 20, no armour; night, difficulty normal. A zombie, its AI on, its target the player, is held each tick
     * at the middle of the pit's top cell (the cell the cap goes in), its feet at the cell's floor, so above the top of the
     * player's hitbox. Passes when the player takes no damage in {@value #WATCH} ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "pitReachHeld", tickLimit = WATCH + 400)
    public void aZombieHeldInThePitsTopCannotStrikeAPlayerThreeDown(TestContext context) {
        measure(context, "Held", true);
    }

    /**
     * In plain terms: a zombie that steps off the rim into the open pit, onto the player three down: where it ends up, and
     * whether it then hits the player.
     *
     * Technical: STAGED as above, the zombie set down on the rim beside the pit's top and let fall in, its AI on, its target the
     * player. A measure: it logs whether the zombie ends overlapping the player and whether the player was struck within
     * {@value #WATCH} ticks; it asserts only that the zombie went into the pit (the staging).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "pitReachDropped", tickLimit = WATCH + 400)
    public void aZombieThatDropsIntoTheOpenPitOntoThePlayer(TestContext context) {
        measure(context, "Dropped", false);
    }

    private static void measure(TestContext context, String name, boolean held) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 300);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        // The ground's top at o.up(6); the pit three deep from the cell its feet were in, o.up(7): floor at o.up(3).
        BlockPos floor = o.up(3), top = o.up(6);
        ZombieEntity[] zombie = {null};
        int[] watched = {0}, struck = {0};
        float[] health = {20};
        boolean[] inPit = {false}, overlapped = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var server = world.getServer();
                    var difficulty = server.getSaveProperties().getDifficulty();
                    FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
                    server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                    FixtureGround.keep(context, o.add(-4, 0, -4), o.add(4, 12, 4));
                    FixtureGround.simulated(context, o.add(-4, 0, -4), o.add(4, 0, 4));
                    for (BlockPos cell : BlockPos.iterate(o.add(-4, 0, -4), o.add(4, 12, 4))) {
                        world.setBlockState(cell, (cell.getY() <= top.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                    for (int y = floor.getY() + 1; y <= top.getY(); y++) world.setBlockState(new BlockPos(o.getX(), y, o.getZ()), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    player.getInventory().clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + 0.5, floor.getY() + 1, o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    world.setTimeOfDay(18000);
                    var z = EntityType.ZOMBIE.create(world);
                    z.setBaby(false);
                    z.setPersistent();
                    // Held: at the middle of the pit's top cell. Dropped: on the rim beside it, to step or fall in.
                    if (held) z.refreshPositionAndAngles(top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 0, 0);
                    else z.refreshPositionAndAngles(top.getX() + 1.5, top.getY() + 1, top.getZ() + 0.5, 90, 0);
                    world.spawnEntity(z);
                    zombie[0] = z;
                    FixtureGround.whenDone(context, z::discard);
                    context.runAtEveryTick(() -> {
                        world.setTimeOfDay(18000);
                        var p = f.player();
                        if (zombie[0] == null || !zombie[0].isAlive() || p == null) return;
                        zombie[0].setTarget(p);
                        if (held) {
                            zombie[0].refreshPositionAndAngles(top.getX() + 0.5, top.getY(), top.getZ() + 0.5, zombie[0].getYaw(), 0);
                            zombie[0].setVelocity(Vec3d.ZERO);
                        }
                    });
                })
                .createAndAdd(() -> {
                    var p = f.player();
                    var z = zombie[0];
                    if (p.getHealth() < health[0]) struck[0]++;
                    health[0] = p.getHealth();
                    inPit[0] |= z.getBlockY() <= top.getY() - 1 && z.getBlockX() == o.getX() && z.getBlockZ() == o.getZ();
                    overlapped[0] |= z.getBoundingBox().intersects(p.getBoundingBox());
                    context.assertTrue(++watched[0] >= WATCH, "Watching");
                })
                .createAndAdd(() -> {
                    var p = f.player();
                    var z = zombie[0];
                    KindredMod.LOGGER.info("Pit reach ({}): {} ticks, the player struck {} times, health {}; the zombie into the pit {}, overlapping the player {}, its feet at {} (the player's top at {})",
                            name, WATCH, struck[0], p.getHealth(), inPit[0], overlapped[0], String.format(java.util.Locale.ROOT, "%.2f", z.getY()),
                            String.format(java.util.Locale.ROOT, "%.2f", p.getBoundingBox().maxY));
                    if (held) context.assertTrue(struck[0] == 0, "Held in the pit's top, the zombie struck the player " + struck[0] + " times");
                    else context.assertTrue(inPit[0], "STAGING: the zombie never went into the pit");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
