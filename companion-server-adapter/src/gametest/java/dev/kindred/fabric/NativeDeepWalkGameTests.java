package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** The walk to a portal far below and off to the side (F-25c6k5): out of a flooded cave, and down an open hillside. */
public final class NativeDeepWalkGameTests implements FabricGameTest {
    /** The recorded box: its least corner in the run's own coordinates, and its size. */
    static final int X0 = -170, Y0 = -60, Z0 = -137, NX = 116, NY = 186, NZ = 150;
    private static final String BOX = "/fixtures/e40c12-20261030-deep-walk";
    /** The run's portal (its foot, the western of two), and the flooded cave's cell its players were held at. */
    static final BlockPos PORTAL = new BlockPos(-154, -50, -121), CAVE = new BlockPos(-72, 40, -7);
    /** The hillside's portal: this far across and below. */
    private static final int HILL_ACROSS = 60, HILL_BELOW = 22;

    /**
     * In plain terms: a player in a flooded cave deep under the hills, its portal far below and off to the side, finds its
     * way out and over to the portal, rather than being drawn back into the water each time it climbs out.
     *
     * Technical: F-25c6k5, e40c12's seed 20261030 (build 6927f5d8), where Kindred and Echo were held here for the rest of
     * the run, 140 across from a portal 90 below. STAGED: the run's own ground as it left it, from Y -60 up, its portal
     * lit in it (cut off at Y 20, main's player gets out: its leg's end is then in the open, not in rock); the player put at the cave's cell with two iron picks,
     * bread, and the End fight's bow and arrows, by day. Passes once it is within the dig down's reach across
     * ({@link StrongholdLeg#PORTAL_BELOW_ACROSS}) of the portal, inside 5,000 ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "deepWalkCave", tickLimit = 5200)
    public void outOfAFloodedCaveItComesOverToThePortalFarBelow(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5100);
        BlockPos[] shift = new BlockPos[1];
        run(context, f, "Caver", 5000, () -> {
            BlockPos p = f.player().getBlockPos();
            // Far off the test grid, as the boat's sea is, the run's own heights kept.
            shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - X0, 0, (p.getZ() >> 4 << 4) - Z0);
            layCave(context, shift[0]);
            BlockPos frame = PORTAL.add(shift[0]).west().down();
            stand(context, f, CAVE.add(shift[0]), new PortalRunCampaign.PortalSite(frame, Direction.EAST, Direction.NORTH, frame.east().south()));
            return PORTAL.add(shift[0]);
        }, true);
    }

    /**
     * In plain terms: from a hilltop, with its portal down in the open valley, a player walks down to it and through as
     * before.
     *
     * Technical: F-25c6k5's guard, the lead's. The portal {@value #HILL_BELOW} below and {@value #HILL_ACROSS} across, on
     * open ground down a hillside of one down for two across: its column at the player's own height is a point in the air.
     * Passes once it is through to the Nether; its ticks are logged, to be set against main's.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "deepWalkHill", tickLimit = 3200)
    public void downAnOpenHillsideItWalksToThePortalInTheValley(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3100);
        run(context, f, "Hiller", 3000, () -> {
            var world = context.getWorld();
            BlockPos o = context.getAbsolutePos(new BlockPos(8, 6, 40)).up(60).toImmutable();
            FixtureGround.keep(context, o.add(-6, -HILL_BELOW - 3, -12), o.add(HILL_ACROSS + 8, 6, 12));
            for (int x = -6; x <= HILL_ACROSS + 8; x++) {
                int ground = -Math.min(HILL_BELOW, Math.max(0, (x - 4) / 2)) - 1;
                for (int z = -12; z <= 12; z++) for (int y = -HILL_BELOW - 3; y <= 6; y++) {
                    world.setBlockState(o.add(x, y, z), (y > ground ? Blocks.AIR : y == ground ? Blocks.GRASS_BLOCK : Blocks.STONE).getDefaultState(),
                            Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
                }
            }
            BlockPos frame = o.add(HILL_ACROSS, -HILL_BELOW - 1, -1);
            NativeSealedPortalGameTests.litFrame(world, frame);
            stand(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south().west()));
            return frame.south().up();
        }, false);
    }

    /** The scene laid and the player on it, its goal, and the watch: within the dig's reach across, or through. */
    private static void run(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, int watch,
            java.util.function.Supplier<BlockPos> scene, boolean across) {
        BlockPos[] portal = new BlockPos[1];
        int[] ticks = new int[1];
        double[] least = {Double.MAX_VALUE};
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> portal[0] = scene.get())
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its body still there, " + ticks[0] + " ticks after the goal; trace " + trace);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(portal[0]);
                    if (!through) least[0] = Math.min(least[0], Math.hypot(at.getX(), at.getZ()));
                    if (ticks[0]++ % 500 == 0) trace.append(ticks[0] - 1).append(": ").append(at.toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(ticks[0] <= watch && (through || across && least[0] <= StrongholdLeg.PORTAL_BELOW_ACROSS),
                            (across ? "Over to the portal, within the dig's reach across" : "Down to the portal and through") + ", in " + watch + " ticks: nearest "
                                    + String.format(java.util.Locale.ROOT, "%.1f", least[0]) + " across; from the portal " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("DEEPWALK {} there in {} ticks, least across {}", name, ticks[0], String.format(java.util.Locale.ROOT, "%.1f", least[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    static void stand(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos at, PortalRunCampaign.PortalSite site) {
        NativeSealedPortalGameTests.stage(context, f, at, site);
        var inventory = f.player().getInventory();
        inventory.setStack(1, new ItemStack(Items.IRON_PICKAXE));
        inventory.setStack(2, new ItemStack(Items.IRON_PICKAXE));
        // The End fight's own errands, which are not this scene's: without them it digs gravel for flint.
        inventory.setStack(5, new ItemStack(Items.BOW));
        inventory.setStack(6, new ItemStack(Items.ARROW, 64));
        inventory.setStack(7, new ItemStack(Items.FLINT, 16));
    }

    /** The recorded ground, its portal with it. */
    static void layCave(TestContext context, BlockPos shift) { layCave(context, shift, BOX, 0); }

    /** The same ground from {@code box}, recorded {@code wider} on each side: the inside is this one cell for cell. */
    static void layCave(TestContext context, BlockPos shift, String box, int wider) {
        var world = context.getWorld();
        int x0 = X0 - wider, z0 = Z0 - wider, nx = NX + 2 * wider, nz = NZ + 2 * wider;
        BlockPos min = new BlockPos(x0, Y0, z0).add(shift), max = new BlockPos(x0 + nx - 1, Y0 + NY - 1, z0 + nz - 1).add(shift);
        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, true);
        FixtureGround.whenDone(context, () -> {
            var air = Blocks.AIR.getDefaultState();
            for (BlockPos p : BlockPos.iterate(min, max)) if (!world.getBlockState(p).isAir()) world.setBlockState(p, air, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, false);
        });
        try (var names = NativeDeepWalkGameTests.class.getResourceAsStream(box + ".txt");
             var cells = new java.util.zip.InflaterInputStream(NativeDeepWalkGameTests.class.getResourceAsStream(box + ".bin"))) {
            var states = new String(names.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().map(NativeDeepWalkGameTests::state).toArray(BlockState[]::new);
            byte[] b = cells.readAllBytes();
            var at = new BlockPos.Mutable();
            int i = 0;
            for (int y = 0; y < NY; y++) for (int z = 0; z < nz; z++) for (int x = 0; x < nx; x++, i += 2) {
                var state = states[(b[i] & 255) << 8 | b[i + 1] & 255];
                at.set(x0 + x + shift.getX(), Y0 + y, z0 + z + shift.getZ());
                if (world.getBlockState(at) != state) world.setBlockState(at, state, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
        } catch (java.io.IOException failed) {
            throw new AssertionError("The recorded ground could not be read", failed);
        }
    }

    private static BlockState state(String name) {
        try {
            return BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), "minecraft:" + name, true).blockState();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failed) {
            throw new AssertionError(name, failed);
        }
    }
}
