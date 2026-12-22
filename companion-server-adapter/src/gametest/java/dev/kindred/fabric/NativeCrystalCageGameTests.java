package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player in the End still comes to know a crystal in its iron cage, and goes to open the cage, as it
 * walks up to the pillar.
 *
 * Technical, STAGED (F-22c135k1, the lead's measurement): in the End, a corridor cleared along z 70 (x -25 to 25, z 65
 * to 75, Y 71 to 100) over an obsidian floor at Y 70, kept and put back; on it one vanilla caged pillar
 * ({@link NativeEndGameTests#cagedPillar}: obsidian of radius two, 16 high, a 5×5 cage of bars four high, bedrock and a
 * crystal) at (-20, 71, 70). The player holds 64 cobblestone (blocks to pillar up beside a cage) and, STAGED, a bow and 64
 * arrows (rung e's kit, standing in for the earned one; the criteria amendment below). It waits forty
 * ticks in the End first, then stands in turn at five vantages, two ticks each:
 * 40 off (x 20), 20 off (x 0), 10 off (x -10), the pillar's foot (x -16), and atop a column of its own beside the cage
 * (x -17, one above the cage's floor, as its own pillar-up leaves it). At each it records the vanilla
 * {@code canSee} to the staged crystal, whether the crystals its decisions read hold it
 * ({@link EndFightLeg#crystalsForTest}), and whether they count it caged ({@link EndFightLeg#cagedForTest}); at the end, the
 * fight's plan ({@link EndFightLeg#planForTest}).
 * Pass (amended, the lead's ruling of 2026-12-22, before any run of it): after the walk the staged crystal is read, and the
 * plan holds SHOOT_CRYSTAL or OPEN_CAGE. A guard: main at least 9 of 10, the branch at least 19 of 20. The vantage table
 * is a report, not a criterion.
 * Why amended: the first criterion (read, counted caged, OPEN_CAGE) was disproved by main's own path, 3 of 3 at
 * {@code 15e23062}: main counts no crystal caged ({@code caged()} takes a cage for open once {@code standFor} finds an arc,
 * and {@code clearAlong} accepts an arc's last segment unraycast, F-22c135k3), so it shoots a caged crystal and finds the
 * cage by its misses ({@code forceCage}), then opens it. With no bow it held ground. The guard is the start of that path:
 * the crystal read, and a shot or the cage chosen.
 */
public final class NativeCrystalCageGameTests implements FabricGameTest {
    static final BlockPos PILLAR = new BlockPos(-20, 71, 70);
    static final int HEIGHT = 16;

    private static void box(ServerWorld world, BlockPos a, BlockPos b, BlockState state) {
        for (BlockPos cell : BlockPos.iterate(a, b)) world.setBlockState(cell, state);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "crystalCage", tickLimit = 600)
    public void aCagedCrystalIsKnownAndItsCageOpenedAsItWalksUp(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 400);
        List<String> seen = new ArrayList<>();
        List<String> plan = new ArrayList<>();
        boolean[] last = {false, false};
        Vec3d[] home = new Vec3d[1];
        EndCrystalEntity[] crystal = new EndCrystalEntity[1];
        int[] settled = {0}, at = {0}, held = {0};
        int top = PILLAR.getY() + HEIGHT;
        // The vantages: x, feet Y.
        int[][] vantages = {{20, 71}, {0, 71}, {-10, 71}, {-16, 71}, {-17, top + 1}};
        String[] names = {"40 off", "20 off", "10 off", "the foot", "atop its column"};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Caver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var end = context.getWorld().getServer().getWorld(World.END);
                    context.assertTrue(end != null, "The End");
                    BlockPos low = new BlockPos(-25, 70, 65), high = new BlockPos(25, 100, 75);
                    FixtureGround.keep(context, end, low, high);
                    NativeEndGameTests.forceChunks(end, PILLAR, true);
                    NativeEndGameTests.forceChunks(end, new BlockPos(20, 71, 70), true);
                    box(end, low.up(), high, Blocks.AIR.getDefaultState());
                    box(end, low, new BlockPos(25, 70, 75), Blocks.OBSIDIAN.getDefaultState());
                    // Its own column beside the cage, as its pillar-up leaves one.
                    box(end, new BlockPos(-17, 71, 70), new BlockPos(-17, top, 70), Blocks.OBSIDIAN.getDefaultState());
                    var player = f.player();
                    home[0] = player.getPos();
                    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 64));
                    // STAGED: rung e's bow and arrows, standing in for the earned kit (the criteria amendment).
                    player.getInventory().setStack(1, new ItemStack(Items.BOW));
                    player.getInventory().setStack(2, new ItemStack(Items.ARROW, 64));
                    player.teleport(end, 20.5, 71, 70.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getWorld().getRegistryKey() == World.END, "In the End"))
                .createAndAdd(() -> context.assertTrue(++settled[0] >= 40, "Forty ticks in the End before the cage"))
                .createAndAdd(() -> {
                    crystal[0] = NativeEndGameTests.cagedPillar(f.player().getServerWorld(), PILLAR, HEIGHT);
                    KindredMod.LOGGER.info("Crystal cage fixture: one caged pillar, the crystal at {}", crystal[0].getBlockPos().toShortString());
                })
                .createAndAdd(() -> context.assertTrue(crystal[0].isAlive(), "The staged crystal"))
                .createAndAdd(() -> {
                    // Each vantage: put there, two ticks, then asked; until the last.
                    var player = f.player();
                    var end = player.getServerWorld();
                    if (held[0] == 0) {
                        int[] v = vantages[at[0]];
                        player.teleport(end, v[0] + 0.5, v[1], 70.5, 90, 0);
                        player.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES, crystal[0].getPos());
                        player.setVelocity(Vec3d.ZERO);
                    }
                    if (++held[0] < 3) throw new net.minecraft.test.GameTestException("Holding at " + names[at[0]]);
                    var body = f.runtime.nativeBodyForTest(f.id);
                    var leg = f.runtime.campaignForTest(f.id).endFightForTest();
                    UUID id = crystal[0].getUuid();
                    boolean read = leg.crystalsForTest(body).contains(id);
                    boolean caged = leg.cagedForTest(body).contains(id);
                    seen.add(names[at[0]] + ": canSee " + player.canSee(crystal[0]) + ", read " + read + ", caged " + caged);
                    last[0] = read;
                    last[1] = caged;
                    held[0] = 0;
                    if (++at[0] < vantages.length) throw new net.minecraft.test.GameTestException("Next vantage");
                    plan.addAll(leg.planForTest(body));
                    KindredMod.LOGGER.info("Crystal cage fixture: {}; plan {}", String.join("; ", seen), plan);
                    if (crystal[0].isAlive()) crystal[0].discard();
                    player.teleport(context.getWorld(), home[0].x, home[0].y, home[0].z, 0, 0);
                    NativeEndGameTests.forceChunks(end, PILLAR, false);
                    NativeEndGameTests.forceChunks(end, new BlockPos(20, 71, 70), false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    context.assertTrue(last[0], "After the walk, the caged crystal read: " + seen);
                    context.assertTrue(plan.contains("SHOOT_CRYSTAL") || plan.contains("OPEN_CAGE"), "The plan shoots a crystal or opens a cage: " + plan);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
