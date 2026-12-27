package dev.kindred.fabric;

import dev.kindred.core.ActionArbiter;
import dev.kindred.core.Companion;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import java.util.Optional;
import java.util.UUID;

/** A drop still coming down when the player asks for its next step (F-22c219). */
public final class NativeDropLandingGameTests implements FabricGameTest {
    /**
     * In plain terms: a thing an AI player wants is still falling into a hole. It waits the moment until it lies there, and then
     * goes for it, and does not ask for a way to a place in the air, be refused, and leave it behind.
     *
     * Technical: F-22c219, from train 79's CI (run 52047586648): obsidian over the hole its lava had left, the water just gone, was
     * asked for in the air ("No walkable route", the goal "standable false, on air") and set aside for two minutes. STAGED: stone, a
     * hole one deep and two long, so that it sees into it, its far end three cells east of the player, raw iron held in the air over it as the player asks for its step, then let
     * fall. Fails when the step is a walk while it hangs there, or when, once it lies in the hole, the step is not a walk to it.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "dropLanding", tickLimit = 200)
    public void aDropStillFallingIntoAHoleIsWaitedForThenWalkedTo(TestContext context) {
        BlockPos p = stage(context);
        BlockPos hole = p.add(3, -1, 0);
        for (BlockPos cell : new BlockPos[] {hole, hole.west()}) context.getWorld().setBlockState(cell, Blocks.AIR.getDefaultState());
        ask(context, p, new Vec3d(hole.getX() + 0.5, p.getY() + 0.05, hole.getZ() + 0.5), true, hole);
    }

    /**
     * The control: the same drop in the air over whole ground, as every drop of a broken block is for a moment. It is walked to at
     * once, as before: no wait is added to a pickup that has somewhere to walk to.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "dropLandingGround", tickLimit = 200)
    public void aDropInTheAirOverWholeGroundIsWalkedToAtOnce(TestContext context) {
        BlockPos p = stage(context);
        ask(context, p, new Vec3d(p.getX() + 3.5, p.getY() + 0.3, p.getZ() + 0.5), false, p.add(3, 0, 0));
    }

    /** The step asked for with the drop held at {@code hung}, a wait or a walk; let fall, and asked again once it lies. */
    private static void ask(TestContext context, BlockPos p, Vec3d hung, boolean waits, BlockPos lies) {
        var world = context.getWorld();
        Companion identity = Companion.create(UUID.randomUUID(), UUID.randomUUID(), "Catcher", UUID.randomUUID(),
                world.getRegistryKey().getValue().toString()).withEntityId(UUID.randomUUID());
        NativePlayerBody body = new NativePlayerBody(world, identity, new Vec3d(p.getX() + 0.5, p.getY(), p.getZ() + 0.5), (lease, intent, target) -> false);
        body.bind(new ActionArbiter(identity, body));
        body.connect(Optional.empty(), false);
        body.entity().getInventory().clear();
        var drop = new ItemEntity(world, hung.x, hung.y, hung.z, new ItemStack(Items.RAW_IRON, 3));
        drop.setVelocity(Vec3d.ZERO);
        drop.setNoGravity(true);
        world.spawnEntity(drop);
        var campaign = new PortalRunCampaign();
        campaign.policy(dev.kindred.core.EditPolicy.ServerPolicy.deferredD4().withEdits(true));
        boolean[] passed = {false};
        context.runAtTick(5, () -> {
            var task = campaign.pickUpLooseForTest(body);
            KindredMod.LOGGER.info("Drop landing: in the air at {}, on the ground {}: {}", drop.getPos(), drop.isOnGround(), said(task));
            passed[0] = task.isPresent() && (waits ? "native_wait" : "native_goto").equals(task.get().skill());
            if (!passed[0]) {
                body.disconnect();
                drop.discard();
                FixtureGround.restore(context);
            }
            context.assertTrue(passed[0], "The drop in the air " + (waits ? "waited for" : "walked to at once") + ", not " + said(task));
            drop.setNoGravity(false);
        });
        context.runAtTick(40, () -> {
            if (!passed[0]) return;
            try {
                var task = campaign.pickUpLooseForTest(body);
                KindredMod.LOGGER.info("Drop landing: lying at {}, on the ground {}: {}", drop.getPos(), drop.isOnGround(), said(task));
                context.assertTrue(drop.isOnGround() && drop.getBlockPos().equals(lies), "Staged: the drop lies at " + lies.toShortString() + ", not " + drop.getPos());
                context.assertTrue(task.isPresent() && "native_goto".equals(task.get().skill()) && String.valueOf(lies.getY()).equals(task.get().args().get("y")),
                        "The drop walked to where it lies, not " + said(task));
                context.complete();
            } finally {
                body.disconnect();
                drop.discard();
                FixtureGround.restore(context);
            }
        });
    }

    private static String said(Optional<PortalRunCampaign.Task> task) {
        return task.map(t -> t.skill() + " " + t.args() + " [" + t.label() + "]").orElse("none");
    }

    /** Stone three deep under open air, the player's feet on it at the place given back. */
    private static BlockPos stage(TestContext context) {
        var world = context.getWorld();
        BlockPos p = context.getAbsolutePos(new BlockPos(20, 5, 20)).toImmutable();
        FixtureGround.keep(context, p.add(-6, -3, -6), p.add(8, 4, 6));
        for (BlockPos c : BlockPos.iterate(p.add(-6, -3, -6), p.add(8, 4, 6))) {
            world.setBlockState(c, (c.getY() < p.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
        }
        return p;
    }
}
