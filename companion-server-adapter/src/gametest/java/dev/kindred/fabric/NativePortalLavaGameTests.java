package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Come out of its portal with a thin layer of lava along both sides of it, a player sets a block into the lava, steps up
 * on to it and down on the dry side (F-25c6n26).
 *
 * <p>STAGED, all of them: the player goes through a lit portal of the plot's on its own End goal, stocked with 64
 * cobblestone and 16 bread; as it arrives, seed 606's ground round the portal it was penned in in main-t74 (run
 * 51981105459, kept moment Sol-105780: {@code portal-lava-606.txt}) is laid round the portal it came by, in a closed
 * bedrock hall ({@link NetherHall#build}), and it is set in the portal's column the case names, unhurt and fed. Passes
 * once it stands on the ground out of the portal within {@link #OUT_IN} ticks, and fails if it burns or is hurt on the way.
 */
public final class NativePortalLavaGameTests implements FabricGameTest {
    private static final int OUT_IN = 1_200;
    static final int REACH = 9, ROOF = 6, DEPTH = 3;

    /**
     * In plain terms: lava lies on the floor along both sides of the portal, and the dry ground is just west of it. The player
     * sets one block into the lava, goes over it and is out.
     *
     * Technical: F-25c6n26. 606's own ground, the player in the portal's column at x 42, where Sol stood.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalLava606", tickLimit = 3_000)
    public void withLavaAlongBothSidesOfItsPortalItSetsABlockInItAndIsOut(TestContext context) {
        play(context, "Pennedin", false, false, 0);
    }

    /**
     * In plain terms: the same ground the other way round, the dry ground just east. The player, in the portal's half away from
     * it, goes to the near half, sets its block and is out.
     *
     * Technical: F-25c6n26. 606's ground mirrored in x about the portal; the player in the column farther from the dry ground.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalLavaMirror", tickLimit = 3_000)
    public void withTheDryGroundOnlyEastItGoesToThatHalfOfThePortalFirst(TestContext context) {
        play(context, "Penneast", true, false, 0);
    }

    /**
     * In plain terms: the guard. One side of the portal is dry: the player walks out there and sets no block.
     *
     * Technical: F-25c6n26 changes nothing where a walk leaves the portal. 606's ground with the row south of the portal dry, a
     * dam of netherrack holding the lava east of it and beyond it back.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalLavaDry", tickLimit = 3_000)
    public void withOneSideDryItWalksOutThereAndSetsNothing(TestContext context) {
        play(context, "Dryside", false, true, 0);
    }

    private static void play(TestContext context, String name, boolean mirror, boolean dry, int column) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2_900);
        long[] at = {-1};
        int[] cobble = new int[1];
        BlockPos[] portal = new BlockPos[1];
        String[] burnt = new String[1];
        context.runAtEveryTick(() -> {
            if (at[0] < 0 || burnt[0] != null || f.player() == null) return;
            if (f.player().isOnFire() || f.player().isInLava()) burnt[0] = "at " + f.player().getPos() + " after " + (context.getTick() - at[0]);
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    // Its own portal to come out by: one it only finds there stood at y 117 once, too near the Nether's roof for the hall (F-22c203).
                    NetherHall.ownWayOut(context, NativeStrongholdGameTests.litPortal(context));
                    context.getWorld().setTimeOfDay(1000);
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    f.player().refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    var nether = player.getServerWorld();
                    context.assertTrue(nether.getRegistryKey() == World.NETHER, "Through to the Nether");
                    context.assertTrue(nether.getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL), "In its portal");
                    var axis = nether.getBlockState(player.getBlockPos()).get(NetherPortalBlock.AXIS);
                    Direction along = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
                    portal[0] = lay(context, nether, player.getBlockPos(), axis, ground("606", mirror, dry ? 1 : 0));
                    BlockPos stand = portal[0].offset(along, column);
                    context.assertTrue(nether.getBlockState(stand).isOf(Blocks.NETHER_PORTAL) && nether.getBlockState(portal[0].offset(along)).isOf(Blocks.NETHER_PORTAL)
                            && !nether.getBlockState(portal[0].offset(along, 2)).isOf(Blocks.NETHER_PORTAL), "A portal two wide");
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, player.getYaw(), 0);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    cobble[0] = player.getInventory().count(Items.COBBLESTONE);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    long since = context.getTick() - at[0];
                    if (burnt[0] != null) throw new GameTestException("In lava or on fire " + burnt[0]);
                    BlockPos feet = player.getBlockPos();
                    boolean out = nether.getRegistryKey() == World.NETHER && !nether.getBlockState(feet).isOf(Blocks.NETHER_PORTAL)
                            && player.isOnGround() && feet.getY() == portal[0].getY() && !nether.getFluidState(feet).isIn(FluidTags.LAVA);
                    if (since > OUT_IN) throw new GameTestException("Not out in " + OUT_IN + " ticks" + (out ? ", out after " + since : "") + ": at "
                            + feet.subtract(portal[0]).toShortString() + " from its portal's west cell: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    context.assertTrue(out, "Out of its portal");
                    int laid = cobble[0] - player.getInventory().count(Items.COBBLESTONE);
                    KindredMod.LOGGER.info("Portal lava {}: out {} ticks after, at {} from its portal's west cell, health {}, blocks set {}", name, since,
                            feet.subtract(portal[0]).toShortString(), player.getHealth(), laid);
                    context.assertTrue(player.getHealth() >= 20, "Unhurt: " + player.getHealth());
                    context.assertTrue(laid == (dry ? 0 : 1), dry ? "No block set where a side is dry: " + laid : "One block is enough: " + laid);
                    at[0] = -1;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The ground laid in a closed hall round the portal {@code in} is a cell of. Returns its lower west cell (north, for one along z), the ground's middle. */
    static BlockPos lay(TestContext context, ServerWorld nether, BlockPos in, Direction.Axis axis, BlockState[][][] ground) {
        Direction back = axis == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
        BlockPos first = in;
        while (nether.getBlockState(first.down()).isOf(Blocks.NETHER_PORTAL)) first = first.down();
        while (nether.getBlockState(first.offset(back)).isOf(Blocks.NETHER_PORTAL)) first = first.offset(back);
        NetherHall.build(context, nether, first, REACH, ROOF, DEPTH, Blocks.BEDROCK.getDefaultState(), (x, y, z) -> {
            int a = axis == Direction.Axis.X ? x : z, b = axis == Direction.Axis.X ? z : x;
            return Math.abs(a) > REACH || Math.abs(b) > REACH || y < -2 || y > 5 ? null : ground[y + 2][b + REACH][a + REACH];
        }, true);
        frameOnly(nether, first, axis, ground);
        int lava = 0, other = 0;
        for (BlockPos at : BlockPos.iterate(first.add(-REACH, -2, -REACH), first.add(REACH, 5, REACH))) {
            int x = at.getX() - first.getX(), y = at.getY() - first.getY(), z = at.getZ() - first.getZ();
            int a = axis == Direction.Axis.X ? x : z, b = axis == Direction.Axis.X ? z : x;
            if (b == 0 && a >= -1 && a <= 2 && y >= -1 && y <= 3) continue;
            if (nether.getFluidState(at).isIn(FluidTags.LAVA)) lava++;
            if (nether.getBlockState(at) != ground[y + 2][b + REACH][a + REACH]) other++;
        }
        KindredMod.LOGGER.info("Portal ground: its west cell at y {}, along {}, {} cells of lava, {} cells not as the ground's file has them", first.getY(), axis, lava, other);
        context.assertTrue(other == 0, "The ground as its file has it: " + other + " cells are not");
        return first.toImmutable();
    }

    /** The obsidian the hall kept that is not the portal's own frame (the ledge vanilla lays) put as the ground has it. */
    static void frameOnly(ServerWorld nether, BlockPos first, Direction.Axis axis, BlockState[][][] ground) {
        for (BlockPos at : BlockPos.iterate(first.add(-REACH, -2, -REACH), first.add(REACH, 5, REACH))) {
            int x = at.getX() - first.getX(), y = at.getY() - first.getY(), z = at.getZ() - first.getZ();
            int a = axis == Direction.Axis.X ? x : z, b = axis == Direction.Axis.X ? z : x;
            if (b == 0 && a >= -1 && a <= 2 && y >= -1 && y <= 3 || !nether.getBlockState(at).isOf(Blocks.OBSIDIAN)) continue;
            nether.setBlockState(at, ground[y + 2][b + REACH][a + REACH], Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }

    /** Seed 606's ground by layer, row and column, the portal's west cell in the middle of layer 2; mirrored about the portal, or one side dry, 1 the south, -1 the north. */
    static BlockState[][][] ground(String of, boolean mirror, int dry) {
        var ground = new BlockState[8][2 * REACH + 1][2 * REACH + 1];
        try (var in = NativePortalLavaGameTests.class.getResourceAsStream("/kindred_gametest/portal-lava-" + of + ".txt")) {
            int layer = -1, row = 0;
            for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().toList()) {
                if (line.startsWith("#")) continue;
                if (line.startsWith("Y ")) {
                    layer++;
                    row = 0;
                    continue;
                }
                for (int i = 0; i < line.length(); i++) {
                    // Mirrored, the portal's two cells change places: 0 and 1, so the column past the edge is the edge's own again.
                    int from = mirror ? Math.min(2 * REACH, 2 * REACH + 1 - i) : i;
                    char c = line.charAt(from);
                    if (dry != 0 && layer == 2 && (row - REACH) * dry > 0 && Character.isDigit(c)) c = row == REACH + dry && i <= REACH + 1 ? '.' : 'n';
                    ground[layer][row][i] = state(c);
                }
                row++;
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return ground;
    }

    private static BlockState state(char c) {
        if (Character.isDigit(c)) return Blocks.LAVA.getDefaultState().with(FluidBlock.LEVEL, c - '0');
        Block block = switch (c) {
            case '.' -> Blocks.AIR;
            case 'P', 'O' -> Blocks.OBSIDIAN; // The portal it came by stands there and is kept.
            case 'w' -> Blocks.WARPED_NYLIUM;
            case 'C' -> Blocks.COBBLESTONE;
            case 'b' -> Blocks.BASALT;
            case 'k' -> Blocks.BLACKSTONE;
            case 'M' -> Blocks.MAGMA_BLOCK;
            case 'Q' -> Blocks.NETHER_QUARTZ_ORE;
            case 'G' -> Blocks.NETHER_GOLD_ORE;
            case 'S' -> Blocks.WARPED_STEM;
            case 'W' -> Blocks.WARPED_WART_BLOCK;
            case 'r' -> Blocks.WARPED_ROOTS;
            case 'f' -> Blocks.WARPED_FUNGUS;
            case 'c' -> Blocks.CRIMSON_FUNGUS;
            case 'T' -> Blocks.CRAFTING_TABLE;
            default -> Blocks.NETHERRACK;
        };
        return block.getDefaultState();
    }
}
