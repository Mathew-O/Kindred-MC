package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.atlas.Atlas;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;

/**
 * Under water, the next air on its way counts once the player has had it in sight; until then its breath must cover the way back
 * (F-25c4eo, the lead's rule of 2026-12-23). Every scene here is STAGED: the causeway of {@link NativeAtlasGameTests}, a channel cut across
 * it with a sheer far side, iron ore seen beyond it with a kit that has no use for it, then the player put 66 blocks off with a kit that wants it.
 */
public final class NativeSeenAirGameTests implements FabricGameTest {
    private static final int AWAY = 66;
    /** What a block costs with the head under, swimming level or up, in ticks: {@code DiveBreath.ALONG_TICKS}. */
    private static final int BLOCK = 12;

    /**
     * TOO LONG: the way on is a flooded tunnel out of the channel, eleven blocks and four round a corner, up a shaft whose air is out of
     * sight until it is all but under it. It turns round while its breath still covers the way back, and does not go in again.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "seenAirTooLong", tickLimit = 4000)
    public void aTunnelWhoseAirItDoesNotSeeInHalfABreathItTurnsBackFrom(TestContext context) {
        run(context, "Turner", true);
    }

    /** ROUND THE CORNER: twelve deep, and a way out under the near wall it sees once it is down there, well within its breath: it goes on, and is out alive. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "seenAirCorner", tickLimit = 3000)
    public void airItSeesRoundTheCornerInTimeItSwimsOnTo(TestContext context) {
        run(context, "Peerer", false);
    }

    private static void run(TestContext context, String name, boolean tunnel) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, tunnel ? 3600 : 2600);
        BlockPos[] at = new BlockPos[1];
        // Ticks since the goal, blocks swum since its last air, the lowest air, ticks since it was back, the most swum, went under.
        int[] n = {0, 0, 300, -1, 0, 0};
        boolean[] saw = {false};
        String[] fault = {null}; // Kept once found: a check that fails is asked again the next tick.
        List<BlockPos> way = new java.util.ArrayList<>(); // Swum since its last air, back over a cell the shorter by what lay between.
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos o = at[0] = context.getAbsolutePos(new BlockPos(16, 22, 60)).toImmutable();
                    chunks(world, o.add(-8, -14, -8), o.add(AWAY + 10, 0, 8), true);
                    build(world, o, tunnel);
                    put(f.player(), o, 0, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "On the causeway"))
                .createAndAdd(() -> context.assertTrue(f.runtime.atlasForFixtures(f.id) != null, "Its atlas read"))
                .createAndAdd(() -> {
                    richKit(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.atlasForFixtures(f.id).lastSeen(Atlas.Resource.IRON).isPresent(), "Its atlas has the iron it saw");
                    context.assertTrue(f.runtime.nativeLifecycle(f.source, "stop", f.id) == 1, "Stopped");
                })
                .createAndAdd(() -> {
                    poorKit(f.player());
                    put(f.player(), at[0], AWAY, 90);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().getX() == at[0].getX() + AWAY, "Put far off"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal again");
                    // The habit of leaving caves alone, as in the atlas's fixture: below the sea's level its causeway is a cave's floor.
                    var advice = dev.kindred.core.survival.StrategyAdvice.validated("PRESS_ON", List.of(),
                            "Leave the caves alone", "", List.of(), null, "NO_CAVES", null).orElseThrow();
                    context.assertTrue(f.runtime.adviseGoal(f.id, advice), "Advice taken");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Drowned or gone after " + n[0] + " ticks: " + seen);
                    BlockPos o = at[0], feet = player.getBlockPos(), rel = feet.subtract(o);
                    boolean under = player.isSubmergedInWater();
                    if (!under) {
                        way.clear();
                        way.add(feet);
                        saw[0] = false;
                    } else {
                        int been = way.indexOf(feet);
                        if (been >= 0) way.subList(been + 1, way.size()).clear();
                        else way.add(feet);
                    }
                    n[1] = 0;
                    for (int k = 1; k < way.size(); k++) n[1] += way.get(k).getManhattanDistance(way.get(k - 1));
                    // Any air ahead: over the tunnel's shaft, or at the foot of the way out under the near wall, where its way next has its head out.
                    if (under) for (BlockPos air : tunnel ? List.of(o.add(9, 0, 0)) : BlockPos.stream(o.add(26, -21, 3), o.add(28, -21, 5)).map(BlockPos::toImmutable).toList()) {
                        if (!saw[0] && context.getWorld().getBlockState(air).isAir()) saw[0] = sees(player, air);
                    }
                    n[2] = Math.min(n[2], player.getAir());
                    n[4] = Math.max(n[4], n[1]);
                    if (under && n[0] % 10 == 0) seen.append(n[0]).append(": ").append(rel.toShortString()).append(" air ").append(player.getAir()).append(" swum ")
                            .append(n[1]).append(saw[0] ? " saw" : "").append("; ");
                    n[0]++;
                    // The point of return: its breath no longer covers the way back, and no air ahead seen.
                    if (fault[0] == null && under && !saw[0] && player.getAir() < n[1] * BLOCK) fault[0] = "Past its point of return, no air ahead seen, at " + rel.toShortString()
                            + ", air " + player.getAir() + ", " + n[1] + " blocks from its last: ";
                    if (fault[0] == null && player.getHealth() < 20) fault[0] = "Hurt; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    if (tunnel) {
                        boolean inside = rel.getY() <= -2 && rel.getX() <= 17 && under;
                        if (inside) {
                            if (fault[0] == null && n[3] >= 0) fault[0] = "In the tunnel again " + n[3] + " ticks after it turned back; ";
                            n[5] = 1;
                        }
                        if (fault[0] == null && n[5] == 1 && !under && n[3] < 0 && rel.getX() < 19) fault[0] = "Out of the far end; ";
                        if (n[5] == 1 && !under && n[3] < 0) n[3] = 0;
                        if (n[3] >= 0) n[3]++;
                        context.assertTrue(n[3] >= 1200, "Back at its own air and not in again for 1,200 ticks; so far " + n[3] + ": " + seen);
                    } else {
                        if (rel.getY() <= -13 && under) n[5] = 1;
                        context.assertTrue(n[5] == 1 && !under && rel.getY() <= -13, "Down, round and out: " + seen);
                    }
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("SEEN AIR {}: done after {} ticks, least air {}, {} blocks at most from its last air: {}", name, n[0], n[2], n[4], seen);
                    chunks(context.getWorld(), at[0].add(-8, -14, -8), at[0].add(AWAY + 10, 0, 8), false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Whether {@code cell} is in the player's sight, through water, nothing solid between. */
    private static boolean sees(ServerPlayerEntity player, BlockPos cell) {
        if (player.getServerWorld().getFluidState(cell).isIn(FluidTags.WATER)) return false;
        return player.getServerWorld().raycast(new RaycastContext(player.getEyePos(), Vec3d.ofCenter(cell), RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private static void build(ServerWorld world, BlockPos o, boolean tunnel) {
        for (int x = -6; x <= AWAY + 8; x++) for (int z = -5; z <= 5; z++) {
            boolean channel = x >= 20 && x <= 28;
            int deep = tunnel ? 4 : 12;
            for (int y = -13; y <= -1; y++) {
                var state = channel && z > -5 && z < 5 && y >= -deep ? Blocks.WATER.getDefaultState()
                        : y >= (tunnel ? -5 : -3) || channel ? Blocks.STONE.getDefaultState() : null;
                if (state != null) world.setBlockState(o.add(x, y, z), state);
            }
            boolean edge = x == -6 || x == AWAY + 8 || z == -5 || z == 5;
            boolean wall = x == 19 && !edge;
            for (int y = 0; y <= 4; y++) {
                world.setBlockState(o.add(x, y, z), edge && y <= 2 || wall && y <= 2 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
            }
        }
        if (tunnel) {
            for (int y = -3; y <= -2; y++) {
                for (int x = 9; x <= 19; x++) world.setBlockState(o.add(x, y, 4), Blocks.WATER.getDefaultState());
                for (int z = 0; z <= 3; z++) world.setBlockState(o.add(9, y, z), Blocks.WATER.getDefaultState());
            }
            world.setBlockState(o.add(9, -1, 0), Blocks.WATER.getDefaultState());
        }
        // Round the corner: only a block of the water open at the near bank, a wall behind it from three over the causeway down to the
        // channel's floor, so that it goes in by the one way down. Without it some runs crossed at the top and never dived.
        else for (int y = -12; y <= 2; y++) for (int z = -4; z <= 4; z++) world.setBlockState(o.add(27, y, z), Blocks.STONE.getDefaultState());
        for (int x = 3; x <= 4; x++) world.setBlockState(o.add(x, 0, 4), Blocks.IRON_ORE.getDefaultState());
    }

    private static void put(ServerPlayerEntity player, BlockPos o, int x, float yaw) {
        player.refreshPositionAndAngles(o.getX() + x + 0.5, o.getY(), o.getZ() + 0.5, yaw, 0);
        player.setVelocity(Vec3d.ZERO);
    }

    /** The diamond stage: iron tools, no use for iron. */
    private static void richKit(ServerPlayerEntity player) {
        give(player, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.BREAD, 16), new ItemStack(Items.WATER_BUCKET),
                new ItemStack(Items.TORCH, 16), new ItemStack(Items.COBBLESTONE, 32), new ItemStack(Items.FLINT_AND_STEEL), new ItemStack(Items.DIAMOND, 2),
                new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.STICK, 8), new ItemStack(Items.COAL, 8), new ItemStack(Items.CRAFTING_TABLE));
        player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
    }

    /** A stone pickaxe and no iron: it wants iron. */
    private static void poorKit(ServerPlayerEntity player) {
        give(player, new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.BREAD, 16), new ItemStack(Items.TORCH, 16),
                new ItemStack(Items.COBBLESTONE, 32), new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.FURNACE), new ItemStack(Items.COAL, 8),
                ItemStack.EMPTY, new ItemStack(Items.STICK, 8));
    }

    private static void give(ServerPlayerEntity player, ItemStack... kit) {
        player.getInventory().clear();
        for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
        for (int i = 0; i < kit.length; i++) player.getInventory().setStack(i, kit[i]);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    private static void chunks(ServerWorld world, BlockPos min, BlockPos max, boolean forced) {
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) world.setChunkForced(cx, cz, forced);
        }
    }
}
