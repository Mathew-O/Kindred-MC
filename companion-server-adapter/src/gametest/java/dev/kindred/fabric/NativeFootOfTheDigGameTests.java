package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** From the foot of its dig on into the portal, not back up for a spare pickaxe (F-25c6k24b). */
public final class NativeFootOfTheDigGameTests implements FabricGameTest {
    /** The portal's foot under the ground, and under the cell the player stands in; the watch. */
    private static final int UNDER = 40, OVER = 12, WIDE = 16, WATCH = 2400;

    /**
     * In plain terms: a player that has dug down to its portal with its last pickaxe goes the last blocks into it, and doesn't turn
     * round there and climb back up for the wood of a spare.
     *
     * Technical: F-25c6k24b, after CI SPEED's staged runs on 707's kept world: Sol ended a dig some six from its portal and climbed for
     * logs for the rest of the run, in 2 of 6. STAGED: solid stone, a lit portal {@value #UNDER} down in a chamber of its own, the
     * player in a cell cut {@value #OVER} over the portal's level, two iron pickaxes and no wood, none about; one is taken once its dig is
     * under way, as one worn out on the way down (with one from the start it gives the spare up before it digs). Its dig is its own. Through the
     * portal within {@value #WATCH} ticks, never more than 6 back up once it is at the portal's level.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "footOfTheDig", tickLimit = WATCH + 200)
    public void withItsLastPickaxeItGoesOnIntoThePortal(TestContext context) {
        run(context, "Footer", false);
    }

    /**
     * The guard: on the ground by its portal with one pickaxe, trees by it, it still gets its spare before it goes through.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "footOfTheDigTop", tickLimit = WATCH + 200)
    public void onTheGroundByItsPortalItStillGetsItsSpare(TestContext context) {
        run(context, "Topper", true);
    }

    private static void run(TestContext context, String name, boolean top) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], level = {-1}, back = {0}, most = {0};
        boolean[] said = new boolean[1], worn = new boolean[1];
        StringBuilder trace = new StringBuilder();
        // The portal's foot is at the origin's column, one east, as the sealed scene's.
        int foot = top ? 0 : -UNDER;
        BlockPos begin = top ? new BlockPos(6, 0, 6) : new BlockPos(5, -UNDER + OVER, 3);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).up(100).toImmutable();
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    FixtureGround.keep(context, o.add(-WIDE, -UNDER - 3, -WIDE), o.add(WIDE, 8, WIDE));
                    for (int x = -WIDE; x <= WIDE; x++) for (int z = -WIDE; z <= WIDE; z++) for (int y = -UNDER - 3; y <= 8; y++) {
                        boolean chamber = !top && x >= 0 && x <= 2 && z >= -2 && z <= 1 && y >= -UNDER - 1 && y <= -UNDER + 3;
                        world.setBlockState(o.add(x, y, z), (y >= 0 || chamber ? Blocks.AIR : Blocks.STONE).getDefaultState(), quiet);
                    }
                    if (top) for (int side : new int[] {-10, 11}) for (int y = 0; y <= 4; y++) world.setBlockState(o.add(side, y, 6), Blocks.OAK_LOG.getDefaultState(), quiet);
                    else for (int y = 0; y <= 1; y++) world.setBlockState(o.add(begin).up(y), Blocks.AIR.getDefaultState(), quiet);
                    BlockPos frame = o.add(1, foot - 1, -2);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o.add(begin), new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, top ? ItemStack.EMPTY : new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].add(begin)), "In its place"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Not through by the watch's end: at the portal's level at " + level[0] + ", back up " + back[0] + ", pickaxes " + most[0] + "; " + trace);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(origin[0]);
                    ticks[0]++;
                    if (!top && !worn[0] && at.getY() < begin.getY() - 2 && f.runtime.campaignForTest(f.id).stronghold().descentOpenForTest()) {
                        for (int i = 0, kept = 0; i < player.getInventory().size(); i++) {
                            if (player.getInventory().getStack(i).isOf(Items.IRON_PICKAXE) && kept++ > 0) player.getInventory().setStack(i, ItemStack.EMPTY);
                        }
                        worn[0] = true;
                    }
                    if (!through && level[0] < 0 && at.getY() <= foot + 1) level[0] = ticks[0];
                    if (!through && level[0] >= 0) back[0] = Math.max(back[0], at.getY() - foot);
                    int picks = 0;
                    for (int i = 0; i < player.getInventory().size(); i++) if (player.getInventory().getStack(i).isIn(net.minecraft.registry.tag.ItemTags.PICKAXES)) picks++;
                    if (!through) most[0] = Math.max(most[0], picks);
                    if (ticks[0] % 200 == 1 && !through) trace.append(ticks[0]).append(": ").append(at.toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(through && ticks[0] <= WATCH, "Through the portal within " + WATCH + " ticks: at its level at " + level[0] + ", back up " + back[0] + ", pickaxes " + most[0] + "; " + trace);
                })
                .createAndAdd(() -> {
                    if (!said[0]) KindredMod.LOGGER.info("FOOT {} through in {} ticks, at the portal's level at {}, back up {}, pickaxes at most {}", name, ticks[0], level[0], back[0], most[0]);
                    said[0] = true;
                    context.assertTrue(top || worn[0] && level[0] >= 0, "STAGING: one pickaxe worn on its way down " + worn[0] + ", at the portal's level at " + level[0]);
                    context.assertTrue(top || back[0] <= 6, "Not back up from the foot of its dig: " + back[0]);
                    context.assertTrue(!top || most[0] >= 2, "Its spare got before it went through: " + most[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
