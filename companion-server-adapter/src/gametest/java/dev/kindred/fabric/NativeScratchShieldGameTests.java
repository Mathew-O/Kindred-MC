package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class NativeScratchShieldGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sh1", tickLimit = 1500) public void a(TestContext c) { run(c, "Shone", 1.6, true); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sh2", tickLimit = 1500) public void b(TestContext c) { run(c, "Shtwo", 4, true); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sh3", tickLimit = 1500) public void d(TestContext c) { run(c, "Shthree", 9, true); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sh4", tickLimit = 1500) public void e(TestContext c) { run(c, "Bareone", 1.6, false); }
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sh5", tickLimit = 1500) public void g(TestContext c) { run(c, "Baretwo", 4, false); }

    private static void run(TestContext context, String name, double off, boolean up) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        BlazeEntity[] blaze = {null};
        long[] set = {-1}; float[] last = {20}; int[] hits = {0}, burn = {0}, fire = {0}, wear = {0}; float[] lost = {0}; double[] near = {99}; int[] guarded = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var w = context.getWorld(); var p = f.player();
                    BlockPos o = context.getAbsolutePos(new BlockPos(3, 2, 3));
                    FixtureGround.keep(context, o.add(-5, -1, -5), o.add(14, 6, 5));
                    for (BlockPos c : BlockPos.iterate(o.add(-5, -1, -5), o.add(14, 6, 5))) {
                        boolean edge = c.getX() == o.getX() - 5 || c.getX() == o.getX() + 14 || Math.abs(c.getZ() - o.getZ()) == 5 || c.getY() == o.getY() - 1 || c.getY() == o.getY() + 6;
                        w.setBlockState(c, (edge ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                    p.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    p.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    var b = new BlazeEntity(EntityType.BLAZE, w);
                    b.refreshPositionAndAngles(o.getX() + 0.5 + off, o.getY(), o.getZ() + 0.5, 90, 0);
                    b.setPersistent(); w.spawnEntity(b); b.setTarget(p); blaze[0] = b; set[0] = context.getTick(); p.setHealth(20);
                })
                .createAndAdd(() -> {
                    var p = f.player(); long t = context.getTick() - set[0];
                    if (up) { p.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES, blaze[0].getEyePos()); p.setHeadYaw(p.getYaw()); if (!p.isUsingItem() && t % 10 == 0) { int r = f.runtime.nativeBlock(f.source, f.id, 100); if (t < 60) KindredMod.LOGGER.info("SHASK {} {} {} {}", name, t, r, f.runtime.nativeActivityStatus(dev.kindred.core.Actor.console(), f.id)); } if (p.isBlocking()) guarded[0]++; }
                    near[0] = Math.min(near[0], p.distanceTo(blaze[0]));
                    if (p.getHealth() < last[0] - 0.01) { lost[0] += last[0] - p.getHealth(); hits[0]++; KindredMod.LOGGER.info("SHREC {} {} lost {} fire {} blocking {} off {} by {}", name, t, last[0] - p.getHealth(), p.getFireTicks(), p.isBlocking(), String.format("%.1f", p.distanceTo(blaze[0])), p.getRecentDamageSource() == null ? "-" : p.getRecentDamageSource().getName()); }
                    if (p.getFireTicks() > 0) burn[0]++;
                    p.setHealth(20); last[0] = 20; p.getHungerManager().setFoodLevel(16);
                    if (t < 600) throw new net.minecraft.test.GameTestException("on " + t);
                    KindredMod.LOGGER.info("SHSUM {} off {} shield {}: lost {} in {} hits, {} ticks alight, nearest {}, shield wear {}, guarding {} ticks", name, off, up, lost[0], hits[0], burn[0], String.format("%.1f", near[0]), p.getOffHandStack().getDamage(), guarded[0]);
                    blaze[0].discard(); f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
