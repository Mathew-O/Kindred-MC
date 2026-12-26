package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Its first pickaxe before gravel for flint (F-25c6k15a). */
public final class NativeToolsFirstGameTests implements FabricGameTest {
    /** The recorded box: its least corner in the run's own coordinates, and its size. */
    private static final int X0 = 20, Y0 = 84, Z0 = 24, NX = 88, NY = 39, NZ = 60;
    private static final String BOX = "/fixtures/e40c12-303-gravel-hole";
    /** Where it began to dig (13:08:49 in the run), and the foot of the tree it had been walking to. */
    private static final BlockPos START = new BlockPos(42, 96, 50), TREE = new BlockPos(91, 99, 41);
    /** The watch, in ticks, and what the first pickaxe is to be made in (the lead's ruling after the first ten; see the evidence). */
    private static final int WATCH = 3000, SOON = 1200;
    /** The guard's: a flint drops from one gravel in ten, so its time is chance's (52 to 1,971 ticks in the trials). */
    private static final int FLINT_WATCH = 6000;

    /**
     * In plain terms: a player with one log in its first minute makes its first pickaxe, rather than going down a cave for
     * gravel and digging itself into a pit it has no tool to leave.
     *
     * Technical: F-25c6k15a, e40c12's 303 Kindred (build 6927f5d8). STAGED: the run's own ground as it left it, with the
     * tree at 91, 99, 41 put back (Sol felled it 14 seconds after Kindred turned off for the gravel); the player where it
     * began to dig, one log in hand, by day, the End goal. Watched until it holds a wooden pickaxe or
     * for {@value #WATCH} ticks, its time logged either way; passes with one made in {@value #SOON}.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "toolsFirst", tickLimit = WATCH + 200)
    public void withOneLogItMakesItsPickaxeBeforeGoingForGravel(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        BlockPos[] shift = new BlockPos[1];
        watch(context, f, "Firster", true, WATCH, SOON, () -> {
            BlockPos p = f.player().getBlockPos();
            // Far off the test grid, as the boat's sea is, the run's own heights kept.
            shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - X0, 0, (p.getZ() >> 4 << 4) - Z0);
            lay(context, shift[0]);
            stand(context, f, START.add(shift[0]), new ItemStack(Items.OAK_LOG));
            return shift[0];
        }, player -> player.getInventory().count(Items.WOODEN_PICKAXE) + player.getInventory().count(Items.STONE_PICKAXE) > 0, "A wooden pickaxe made");
    }

    /**
     * In plain terms: with a pickaxe in hand, a player passing gravel still digs it for flint.
     *
     * Technical: F-25c6k15a's guard, the lead's. A flat field with a bed of gravel four off, a stone pickaxe and a sword,
     * by day, the End goal. Passes once it holds flint.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "toolsFirstFlint", tickLimit = FLINT_WATCH + 200)
    public void withAPickaxeItStillTakesFlintFromTheGravelAtHand(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, FLINT_WATCH + 100);
        watch(context, f, "Flinter", false, FLINT_WATCH, FLINT_WATCH, () -> {
            var world = context.getWorld();
            BlockPos o = context.getAbsolutePos(new BlockPos(40, 6, 40)).toImmutable();
            FixtureGround.keep(context, o.add(-16, -4, -16), o.add(16, 6, 16));
            for (BlockPos p : BlockPos.iterate(o.add(-16, -4, -16), o.add(16, 6, 16))) {
                int x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
                boolean gravel = x >= 4 && x <= 7 && Math.abs(z) <= 2 && y == -1;
                world.setBlockState(p, (y >= 0 ? Blocks.AIR : gravel ? Blocks.GRAVEL : y == -1 ? Blocks.GRASS_BLOCK : Blocks.STONE).getDefaultState(),
                        Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
            stand(context, f, o, new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.BREAD, 16),
                    new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.OAK_LOG, 8), new ItemStack(Items.CRAFTING_TABLE));
            return o;
        }, player -> player.getInventory().count(Items.FLINT) > 0, "Flint dug from the gravel at hand");
    }

    /**
     * In plain terms: come back from a death with nothing, its portal lit and gravel close by, a player makes a pickaxe before
     * it digs flint for the End fight.
     *
     * Technical: F-25c6k15a, after STRONGHOLD's reading of e40c12r's 303 Sol. The End fight's flint comes up in Prepare by the
     * same "at hand" as an errand on the way, under its own label. A flat field, a lit portal of its own twelve off, a bed of
     * gravel four off and a tree fourteen off; nothing held; by day, the End goal. Passes with a pickaxe held in
     * {@value #WATCH} ticks. Its time, and whether flint was asked for before it, are logged: reported, not a criterion.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "toolsFirstAfterDeath", tickLimit = WATCH + 200)
    public void withNothingAfterADeathItMakesItsPickaxeBeforeTheEndFightsFlint(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        boolean[] flint = new boolean[1];
        watch(context, f, "Returner", false, WATCH, WATCH, () -> {
            var world = context.getWorld();
            BlockPos o = context.getAbsolutePos(new BlockPos(40, 6, 40)).toImmutable();
            FixtureGround.keep(context, o.add(-18, -4, -18), o.add(18, 10, 18));
            for (BlockPos p : BlockPos.iterate(o.add(-18, -4, -18), o.add(18, 10, 18))) {
                int x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
                boolean gravel = x >= 4 && x <= 7 && Math.abs(z) <= 2 && y == -1;
                world.setBlockState(p, (y >= 0 ? Blocks.AIR : gravel ? Blocks.GRAVEL : y == -1 ? Blocks.GRASS_BLOCK : Blocks.STONE).getDefaultState(),
                        Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
            for (int y = 0; y <= 4; y++) world.setBlockState(o.add(0, y, 14), Blocks.OAK_LOG.getDefaultState());
            BlockPos frame = o.add(-12, -1, -1);
            for (int a = 0; a <= 3; a++) for (int up = 0; up <= 4; up++) {
                boolean inside = a >= 1 && a <= 2 && up >= 1 && up <= 3;
                world.setBlockState(frame.south(a).up(up), inside ? Blocks.NETHER_PORTAL.getDefaultState().with(net.minecraft.block.NetherPortalBlock.AXIS,
                        net.minecraft.util.math.Direction.Axis.Z) : Blocks.OBSIDIAN.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
            stand(context, f, o);
            f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, net.minecraft.util.math.Direction.SOUTH,
                    net.minecraft.util.math.Direction.EAST, frame.south().west()));
            return o;
        }, player -> {
            String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
            if (!flint[0] && progress.contains("flint")) {
                flint[0] = true;
                KindredMod.LOGGER.info("TOOLSFIRST Returner asked for flint with no pickaxe: {}", progress);
            }
            return player.getInventory().containsAny(stack -> stack.isIn(net.minecraft.registry.tag.ItemTags.PICKAXES));
        }, "A pickaxe made");
    }

    /** The shut-in case's: how long it is watched, and the most ticks it may stand waiting for a step before its errand. */
    private static final int SHUT_WATCH = 600, IDLE_MOST = 20;

    /**
     * In plain terms: shut in with no tool, no way to make one and no way out, a player with gravel beside it digs that rather
     * than standing about.
     *
     * Technical: F-25c6k15a, the lead's rule after the corpus's 303-kindred-234510: an errand is left for want of a pickaxe only
     * where there is something else to do. STAGED: a room of bedrock nine across and four high, so that every climb, cut and
     * walk out is refused; a bed of gravel four off; nothing held; by day, the End goal. Passes when it has gone for the gravel
     * in {@value #SHUT_WATCH} ticks with at most {@value #IDLE_MOST} spent "waiting for a feasible step" before it.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "toolsFirstShutIn", tickLimit = SHUT_WATCH + 200)
    public void shutInWithNothingElseToDoItTakesTheGravel(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, SHUT_WATCH + 100);
        int[] idle = new int[1];
        boolean[] went = new boolean[1];
        watch(context, f, "Shutin", true, SHUT_WATCH, SHUT_WATCH, () -> {
            var world = context.getWorld();
            BlockPos o = context.getAbsolutePos(new BlockPos(40, 6, 40)).toImmutable();
            FixtureGround.keep(context, o.add(-7, -4, -7), o.add(7, 7, 7));
            for (BlockPos p : BlockPos.iterate(o.add(-7, -4, -7), o.add(7, 7, 7))) {
                int x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
                boolean room = Math.abs(x) <= 4 && Math.abs(z) <= 4 && y >= 0 && y <= 3;
                boolean gravel = x >= 3 && x <= 4 && Math.abs(z) <= 1 && y == -1;
                world.setBlockState(p, (room ? Blocks.AIR : gravel ? Blocks.GRAVEL : Blocks.BEDROCK).getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
            world.setBlockState(o.add(-4, 2, 0), Blocks.GLOWSTONE.getDefaultState());
            stand(context, f, o);
            return o;
        }, player -> {
            String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
            if (!went[0] && progress.contains("gravel")) {
                went[0] = true;
                KindredMod.LOGGER.info("TOOLSFIRST Shutin goes for the gravel, {} ticks of waiting before it: {}", idle[0], progress);
            }
            if (!went[0] && progress.contains("waiting for a feasible step") && ++idle[0] % 100 == 0) {
                KindredMod.LOGGER.info("TOOLSFIRST Shutin has waited {} ticks for a step", idle[0]);
            }
            return went[0] && idle[0] <= IDLE_MOST;
        }, "Gone for the gravel with at most " + IDLE_MOST + " ticks of waiting");
    }

    private static void watch(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, boolean roof, int ticksGiven, int soon, java.util.function.Supplier<BlockPos> scene,
            java.util.function.Predicate<net.minecraft.server.network.ServerPlayerEntity> done, String what) {
        BlockPos[] from = new BlockPos[1];
        int[] ticks = new int[1];
        long[] laid = new long[1];
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    from[0] = scene.get();
                    laid[0] = context.getTick();
                })
                // Under a roof just laid the goal's first tick could still see sky, and take its start for daylight (F-25c6k16d).
                .createAndAdd(() -> { if (roof) FixtureGround.roofed(context, f.player().getBlockPos().up(), laid[0]); })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its body still there, " + ticks[0] + " ticks after the goal; " + trace);
                    if (ticks[0]++ % 300 == 0) trace.append(ticks[0] - 1).append(": ").append(player.getBlockPos().subtract(from[0]).toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(ticks[0] <= ticksGiven && done.test(player), what + " in " + ticksGiven + " ticks: " + trace);
                })
                .createAndAdd(() -> KindredMod.LOGGER.info("TOOLSFIRST {} done in {} ticks", name, ticks[0]))
                .createAndAdd(() -> {
                    context.assertTrue(ticks[0] <= soon, what + " in " + soon + " ticks: done in " + ticks[0] + "; " + trace);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void stand(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos at, ItemStack... held) {
        context.getWorld().setTimeOfDay(1000);
        var player = f.player();
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -110, 0);
        player.setVelocity(Vec3d.ZERO);
        player.getInventory().clear();
        for (int i = 0; i < held.length; i++) player.getInventory().setStack(i, held[i]);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    /** The recorded ground, three of stone under it, and the tree the run had. */
    private static void lay(TestContext context, BlockPos shift) {
        var world = context.getWorld();
        BlockPos min = new BlockPos(X0, Y0 - 3, Z0).add(shift), max = new BlockPos(X0 + NX - 1, Y0 + NY - 1, Z0 + NZ - 1).add(shift);
        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, true);
        int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
        FixtureGround.whenDone(context, () -> {
            for (BlockPos p : BlockPos.iterate(min, max)) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
            for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, false);
        });
        for (BlockPos p : BlockPos.iterate(min, max.withY(Y0 - 1))) world.setBlockState(p, Blocks.STONE.getDefaultState(), quiet);
        try (var names = NativeToolsFirstGameTests.class.getResourceAsStream(BOX + ".txt");
             var cells = new java.util.zip.InflaterInputStream(NativeToolsFirstGameTests.class.getResourceAsStream(BOX + ".bin"))) {
            var states = new String(names.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().map(NativeToolsFirstGameTests::state).toArray(BlockState[]::new);
            byte[] b = cells.readAllBytes();
            var at = new BlockPos.Mutable();
            int i = 0;
            for (int y = 0; y < NY; y++) for (int z = 0; z < NZ; z++) for (int x = 0; x < NX; x++, i += 2) {
                var state = states[(b[i] & 255) << 8 | b[i + 1] & 255];
                at.set(X0 + x + shift.getX(), Y0 + y, Z0 + z + shift.getZ());
                if (world.getBlockState(at) != state) world.setBlockState(at, state, quiet);
            }
        } catch (java.io.IOException failed) {
            throw new AssertionError("The recorded ground could not be read", failed);
        }
        // The gravel it dug out of its own pit, and the tree, as they were when it turned off.
        for (BlockPos p : new BlockPos[] {new BlockPos(42, 95, 54), new BlockPos(41, 95, 54), new BlockPos(42, 94, 54), new BlockPos(41, 94, 54),
                new BlockPos(43, 94, 54), new BlockPos(43, 94, 55), new BlockPos(42, 94, 55), new BlockPos(41, 94, 55), new BlockPos(40, 94, 54)}) {
            world.setBlockState(p.add(shift), Blocks.GRAVEL.getDefaultState(), quiet);
        }
        BlockPos foot = TREE.add(shift);
        var leaves = Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true).with(LeavesBlock.DISTANCE, 1);
        for (int y = 2; y <= 5; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            int wide = y <= 3 ? 2 : 1;
            BlockPos p = foot.add(x, y, z);
            if (Math.abs(x) <= wide && Math.abs(z) <= wide && world.getBlockState(p).isAir()) world.setBlockState(p, leaves, quiet);
        }
        for (int y = 0; y <= 4; y++) world.setBlockState(foot.up(y), Blocks.OAK_LOG.getDefaultState(), quiet);
    }

    private static BlockState state(String name) {
        try {
            return BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), "minecraft:" + name, true).blockState();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failed) {
            throw new AssertionError(name, failed);
        }
    }
}
