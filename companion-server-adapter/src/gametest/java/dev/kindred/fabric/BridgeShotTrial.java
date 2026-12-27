package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.*;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import java.util.Locale;

/** TRIAL, local only (F-25c6n37): a ghast's fireball at a player at the tip of a one-wide bridge. */
public final class BridgeShotTrial implements FabricGameTest {
    static final int SHOTS = 20, Y = 16, MID = 20, TIP = 24;

    static double AT;
    @GameTest(templateName = FixtureGround.WIDE, batchId = "bo0", tickLimit = 8000) public void o0(TestContext c) { AT = 0.3; run(c, "Cob30", true, false, Blocks.COBBLESTONE, new Vec3d(0, 6, 14), 1); }
    @GameTest(templateName = FixtureGround.WIDE, batchId = "bo1", tickLimit = 8000) public void o1(TestContext c) { AT = 0.5; run(c, "Cob50", true, false, Blocks.COBBLESTONE, new Vec3d(0, 6, 14), 1); }
    @GameTest(templateName = FixtureGround.WIDE, batchId = "bo2", tickLimit = 8000) public void o2(TestContext c) { AT = 0.6; run(c, "Cob60", true, false, Blocks.COBBLESTONE, new Vec3d(0, 6, 14), 1); }
    @GameTest(templateName = FixtureGround.WIDE, batchId = "bo3", tickLimit = 8000) public void o3(TestContext c) { AT = 0.65; run(c, "Cob65", true, false, Blocks.COBBLESTONE, new Vec3d(0, 6, 14), 1); }
    @GameTest(templateName = FixtureGround.WIDE, batchId = "bo4", tickLimit = 8000) public void o4(TestContext c) { AT = 0.7; run(c, "Cob70", true, false, Blocks.COBBLESTONE, new Vec3d(0, 6, 14), 1); }
    @GameTest(templateName = FixtureGround.WIDE, batchId = "bo5", tickLimit = 8000) public void o5(TestContext c) { AT = 0.75; run(c, "Cob75", true, false, Blocks.COBBLESTONE, new Vec3d(0, 6, 14), 1); }
    @GameTest(templateName = FixtureGround.WIDE, batchId = "bo6", tickLimit = 8000) public void o6(TestContext c) { AT = 0.8; run(c, "Cob80", true, false, Blocks.COBBLESTONE, new Vec3d(0, 6, 14), 1); }

    private static void bridge(TestContext c, Block sides) {
        for (int x = MID - 8; x <= MID + 12; x++) for (int z = MID - 4; z <= MID + 4; z++) for (int y = Y - 3; y <= Y + 4; y++) {
            boolean way = x <= TIP && z == MID && y == Y, wall = sides != null && x <= TIP && Math.abs(z - MID) == 1 && y == Y + 1;
            c.setBlockState(x, y, z, way ? Blocks.COBBLESTONE : wall ? sides : Blocks.AIR);
        }
    }

    private static void run(TestContext c, String name, boolean crouch, boolean shield, Block sides, Vec3d gun, int times) {
        boolean side = true;
        int[] again = {0};
        var f = new NativePaidSkillsGameTests.Fixture(c, writer -> writer, true);
        GhastEntity[] ghast = {null};
        FireballEntity[] ball = {null};
        int[] shot = {0}, t = {0}, held = {0}, offSide = {0}, offEnd = {0}, hits = {0}, broken = {0}, sneaks = {0}, blocks = {0};
        double[] far = {0};
        float[] before = {20};
        boolean[] hit = {false};
        var r = new java.util.Random(name.hashCode());
        c.createTimedTaskRunner()
                .createAndAdd(() -> c.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    FixtureGround.keep(c, c.getAbsolutePos(new BlockPos(MID - 9, 0, MID - 14)), c.getAbsolutePos(new BlockPos(MID + 16, Y + 8, MID + 14)));
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(c))
                .createAndAdd(() -> {
                    bridge(c, sides);
                    for (int x = TIP - 4; x <= TIP; x++) f.runtime.nativeBodyForTest(f.id).footing.placed(c.getAbsolutePos(new BlockPos(x, Y, MID)));
                    ghast[0] = EntityType.GHAST.create(c.getWorld());
                    ghast[0].setAiDisabled(true);
                    Vec3d g = c.getAbsolute(new Vec3d(TIP + .5 + gun.x, Y + gun.y, MID + .5 + gun.z));
                    ghast[0].refreshPositionAndAngles(g.x, g.y, g.z, 0, 0);
                    ghast[0].setNoGravity(true);
                    c.getWorld().spawnEntity(ghast[0]);
                    if (shield) f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    t[0] = -90; // Past the ticks in which nothing hurts a player just made.
                })
                .createAndAdd(() -> {
                    var p = f.player();
                    Vec3d at = c.getAbsolute(new Vec3d(TIP + .5, Y + 1, MID + .5));
                    t[0]++;
                    if (t[0] < 0) {
                        place(p, at, 0, crouch, shield, side);
                        throw new GameTestException("Waiting");
                    }
                    p.setSneaking(crouch);
                    if (shield) { p.setYaw(0); p.setHeadYaw(0); if (t[0] == 1) f.runtime.nativeBlock(f.source, f.id, 60); }
                    if (t[0] == 0) {
                        bridge(c, sides);
                        // At the tip as it bridges, its middle up to 0.29 past the block's; the last wall beside it.
                        place(p, at, AT, crouch, shield, side);
                        hit[0] = false;
                    }
                    if (t[0] == 12) {
                        sneaks[0] += p.isSneaking() ? 1 : 0;
                        blocks[0] += p.isBlocking() ? 1 : 0;
                        before[0] = p.getHealth();
                        Vec3d from = ghast[0].getPos().add(0, 2, 0), to = p.getPos().add(0, p.getHeight() * 0.5, 0);
                        // As the ghast's own goal shoots: from its middle, at the middle of its target.
                        Vec3d way = to.subtract(from).normalize();
                        ball[0] = new FireballEntity(c.getWorld(), ghast[0], way, 1);
                        Vec3d start = to.subtract(way.multiply(9));
                        ball[0].setPosition(start.x, start.y, start.z);
                        c.getWorld().spawnEntity(ball[0]);
                    }
                    if (t[0] > 12) {
                        if (p.hurtTime > 0 || !ball[0].isAlive()) hit[0] = true;
                        double dx = p.getX() - at.x, dz = p.getZ() - at.z;
                        far[0] = Math.max(far[0], Math.hypot(dx, dz));
                        if (times > 1 && again[0] == 0 && t[0] == 45 && p.getY() > at.y - 0.6) {
                            again[0] = 1;
                            place(p, at, AT, crouch, shield, side);
                            t[0] = 11;
                            throw new GameTestException("Again");
                        }
                        boolean off = p.getY() < at.y - 0.6;
                        if (t[0] >= 60) {
                            if (hit[0]) hits[0]++;
                            int walls = 0;
                            if (sides != null) for (int x = TIP - 2; x <= TIP; x++) for (int z : new int[] {MID - 1, MID + 1}) if (c.getBlockState(new BlockPos(x, Y + 1, z)).isAir()) walls++;
                            broken[0] += walls;
                            String how = !off ? "held" : Math.abs(dz) > 0.5 && Math.abs(dz) >= dx - 0.5 ? "off the side" : "off the end";
                            if (!off) held[0]++; else if (how.endsWith("side")) offSide[0]++; else offEnd[0]++;
                            KindredMod.LOGGER.info(String.format(Locale.ROOT, "Shot (%s) %d: %s at %d, %.2f along %.2f across, hit %s, health %.1f to %.1f, walls gone %d", name, shot[0] + 1, how, t[0], dx, dz, hit[0], before[0], p.getHealth(), walls));
                            shot[0]++;
                            t[0] = -30;
                            again[0] = 0;
                            if (ball[0] != null && ball[0].isAlive()) ball[0].discard();
                            bridge(c, sides);
                        }
                    }
                    if (shot[0] < SHOTS) throw new GameTestException("Shot " + shot[0]);
                    KindredMod.LOGGER.info(String.format(Locale.ROOT, "Bridge shots (%s): held %d of %d, off the side %d, off the end %d; hit %d; crouched %d, blocking %d; farthest %.2f; walls gone %d", name, held[0], shot[0], offSide[0], offEnd[0], hits[0], sneaks[0], blocks[0], far[0], broken[0]));
                    ghast[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> c.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void place(net.minecraft.server.network.ServerPlayerEntity p, Vec3d at, double along, boolean crouch, boolean shield, boolean side) {
        p.refreshPositionAndAngles(at.x + along, at.y, at.z, side ? 0 : -90, 0);
        p.setVelocity(Vec3d.ZERO);
        p.fallDistance = 0;
        p.setHealth(20);
        p.extinguish();
        p.getHungerManager().setFoodLevel(20);
        p.getInventory().clear();
        if (shield) p.getInventory().offHand.set(0, new ItemStack(Items.SHIELD));
        // The armour the five had: about six points.
        p.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        p.setSneaking(crouch);
    }
}
