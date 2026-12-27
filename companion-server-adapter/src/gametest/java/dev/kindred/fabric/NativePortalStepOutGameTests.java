package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Hurt and unfed in the portal it has just come through, a player gets out of it so that it may cross back, whatever lies
 * round the portal (F-25c6k3m).
 *
 * <p>STAGED, all of them: the player goes through a lit portal of the plot's on its own End goal, stocked with two stone
 * pickaxes and 64 cobblestone; as it arrives, a closed bedrock hall is built round it ({@link NetherHall#build}, the portal
 * it came by kept), filled as the case says, its food taken, its health set to 5 and its food to 10. A portal takes no one
 * back who has not stepped out of it. Passes once it is home, within {@link #HOME_IN} ticks.
 */
public final class NativePortalStepOutGameTests implements FabricGameTest {
    /** Four digs with a stone pickaxe or one block laid, a step out and back in and the crossing, several times over. */
    private static final int HOME_IN = 800;

    /**
     * In plain terms: the portal comes out inside solid rock. The player digs itself a cell to step out to, and goes home.
     *
     * Technical: F-25c6k3m. Netherrack on every side of the portal, to the hall's walls.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stepOutWalled", tickLimit = 3000)
    public void inAPortalWalledInItDigsACellToStepOutToAndGoesHome(TestContext context) {
        play(context, "Walledin", (x, y, z) -> y >= 0 && y < ROOF && inside(x, z) ? Blocks.NETHERRACK.getDefaultState() : null);
    }

    /**
     * In plain terms: the portal comes out over a drop on both sides. The player lays a block to step out onto, and goes home.
     *
     * Technical: F-25c6k3m. Air on every side of the portal, seven deep.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stepOutDrop", tickLimit = 3000)
    public void inAPortalOverADropItLaysABlockToStepOutToAndGoesHome(TestContext context) {
        play(context, "Overdrop", (x, y, z) -> y < 0 && y > -DEPTH && inside(x, z) ? Blocks.AIR.getDefaultState() : null);
    }

    /**
     * In plain terms: the ground round the portal lies a step below it. The player steps down and goes home.
     *
     * Technical: F-25c6k3m. The hall's floor one lower than the portal's foot, as round the plot's own portal.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stepOutDown", tickLimit = 3000)
    public void inAPortalAStepAboveTheGroundItStepsDownAndGoesHome(TestContext context) {
        play(context, "Stepdown", (x, y, z) -> y == -1 && inside(x, z) ? Blocks.AIR.getDefaultState() : null);
    }

    /**
     * In plain terms: the portal comes out inside rock with lava behind the wall on one side. The player digs out on the
     * other, and no lava comes in.
     *
     * Technical: F-25c6k3m. What this shows is the dig's own rule, that no block is broken that would let lava out: the step
     * out itself does not ask about lava behind a wall, which a player could not see. As the first case, with lava two cells off on the side it would
     * try first (north, or east), closed in by the rock. Fails too if any of that lava's wall is dug.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stepOutLava", tickLimit = 3000)
    public void withLavaBehindTheWallOnOneSideItDigsOutOnTheOther(TestContext context) {
        play(context, "Lavawall", (x, y, z) -> y < 0 || y >= ROOF || !inside(x, z) ? null
                : (z == -2 && Math.abs(x) <= 1 || x == 2 && Math.abs(z) <= 1) && y <= 1 ? Blocks.LAVA.getDefaultState() : Blocks.NETHERRACK.getDefaultState());
    }

    /**
     * In plain terms: a second guard. The only cell beside the portal is at the edge of a lava pool, and nothing can be dug
     * or laid. The player steps there and goes home, as before, rather than wait in the portal for good.
     *
     * Technical: F-25c6k3m, the lead's. Bedrock on every side but one cell in front of the portal and the cell beside that,
     * whose floor is lava.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stepOutPool", tickLimit = 3000)
    public void withOnlyACellByALavaPoolItStepsThereAsBefore(TestContext context) {
        play(context, "Poolside", (x, y, z) -> {
            if (!inside(x, z) || y >= ROOF) return null;
            if (x == 1 && z == 1 && y == -1) return Blocks.LAVA.getDefaultState();
            boolean open = y >= 0 && y <= 2 && (x == 0 && z == 1 || x == 1 && z == 0 || x == 1 && z == 1);
            return (open ? Blocks.AIR : Blocks.BEDROCK).getDefaultState();
        });
    }

    /**
     * In plain terms: the guard. With level ground beside the portal the player steps out onto it and goes home, as before.
     *
     * Technical: F-25c6k3i's case, unchanged by F-25c6k3m. The hall's floor level with the portal's foot. Fails too if it digs
     * or lays anything.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stepOutLevel", tickLimit = 3000)
    public void withLevelGroundBesideItItStepsOutAsBefore(TestContext context) {
        play(context, "Levelout", null);
    }

    private static final int REACH = 5, ROOF = 6, DEPTH = 7;

    private static boolean inside(int x, int z) {
        return Math.abs(x) <= REACH && Math.abs(z) <= REACH;
    }

    /**
     * The obsidian the hall kept that is not the portal's own put as the case has it: over open air vanilla lays an obsidian
     * ledge before a portal it makes, and the player stepped out onto it with a drop on every side beyond (a trial run).
     */
    private static void frameOnly(net.minecraft.server.world.ServerWorld nether, BlockPos feet, NetherHall.Fill fill) {
        var axis = nether.getBlockState(feet).get(net.minecraft.block.NetherPortalBlock.AXIS);
        for (BlockPos at : BlockPos.iterate(feet.add(-REACH, -DEPTH, -REACH), feet.add(REACH, ROOF, REACH))) {
            int x = at.getX() - feet.getX(), y = at.getY() - feet.getY(), z = at.getZ() - feet.getZ();
            if ((axis == net.minecraft.util.math.Direction.Axis.X ? z : x) == 0 || !nether.getBlockState(at).isOf(Blocks.OBSIDIAN)) continue;
            var put = fill == null ? null : fill.at(x, y, z);
            nether.setBlockState(at, put != null ? put : (y < 0 || y == ROOF ? Blocks.BEDROCK : Blocks.AIR).getDefaultState(),
                    net.minecraft.block.Block.NOTIFY_LISTENERS | net.minecraft.block.Block.FORCE_STATE);
        }
    }

    private static void play(TestContext context, String name, NetherHall.Fill fill) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2900);
        long[] at = {-1};
        BlockPos[] portal = new BlockPos[1];
        var axis = new net.minecraft.util.math.Direction.Axis[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NetherHall.ownWayOut(context, NativeStrongholdGameTests.litPortal(context));
                    context.getWorld().setTimeOfDay(1000);
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    f.player().refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER, "Through to the Nether");
                    var player = f.player();
                    context.assertTrue(player.getServerWorld().getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL), "In its portal");
                    NetherHall.build(context, player, REACH, ROOF, DEPTH, Blocks.BEDROCK.getDefaultState(), fill, true);
                    frameOnly(player.getServerWorld(), player.getBlockPos(), fill);
                    portal[0] = player.getBlockPos().toImmutable();
                    axis[0] = player.getServerWorld().getBlockState(portal[0]).get(net.minecraft.block.NetherPortalBlock.AXIS);
                    var inventory = player.getInventory();
                    for (int slot = 0; slot < inventory.size(); slot++) {
                        if (inventory.getStack(slot).contains(DataComponentTypes.FOOD)) inventory.setStack(slot, ItemStack.EMPTY);
                    }
                    player.setHealth(5);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    long since = context.getTick() - at[0];
                    boolean home = f.player().getServerWorld().getRegistryKey() == World.OVERWORLD;
                    if (since > HOME_IN) throw new net.minecraft.test.GameTestException("Not home in " + HOME_IN + " ticks, "
                            + (home ? "home after " + since : "at " + f.player().getBlockPos().toShortString() + ": " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()));
                    context.assertTrue(home, "Home again through its portal");
                    var made = f.runtime.campaignForTest(f.id).completedForTest().stream().filter(l -> l.startsWith("Step out of the portal to cross back: ")).toList();
                    KindredMod.LOGGER.info("Step out {}: home {} ticks after, health {}, made {}", name, since, f.player().getHealth(), made);
                    if (name.equals("Lavawall")) {
                        var nether = context.getWorld().getServer().getWorld(World.NETHER);
                        BlockPos wall = axis[0] == net.minecraft.util.math.Direction.Axis.X ? portal[0].north() : portal[0].east();
                        context.assertTrue(nether.getBlockState(wall).isOf(Blocks.NETHERRACK) && nether.getBlockState(wall.up()).isOf(Blocks.NETHERRACK),
                                "The wall before the lava still stands: " + made);
                    }
                    if (fill == null) context.assertTrue(made.isEmpty(), "Nothing dug or laid with a level cell beside it: " + made);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
