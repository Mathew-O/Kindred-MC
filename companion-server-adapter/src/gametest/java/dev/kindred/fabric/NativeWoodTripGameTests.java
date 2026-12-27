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

/**
 * Away for the wood its dig down to its portal lacks, and back (F-25c6k6a), after 707's kept world: there the leg's clock went by
 * how near the portal a player had been before the trip, and broke off its dig or sent it elsewhere in 9 of 11 runs. STAGED: a lit
 * portal {@value #DEPTH} under the player in stone, by day, one iron pickaxe and the trip's food and blocks, no spare wanted.
 */
public final class NativeWoodTripGameTests implements FabricGameTest {
    private static final int DEPTH = 60, WIDE = 14;
    /** The watches, in ticks. */
    private static final int BACK_WATCH = 7000, NEAR_WATCH = 3000, GUARD_WATCH = 8000;

    /** The trees far enough for a trip there and back longer than what is left of the clock. */
    private static final int TREES = 48, SHORT = 100;
    /** STAGED: how far the leg's clock has run when the trip begins, of its 3,600. */
    private static final int CLOCK = 3300;

    /**
     * In plain terms: a player that was away a while for wood comes back and digs down to its portal, not sent off elsewhere for
     * having got no nearer meanwhile.
     *
     * Technical: F-25c6k6a (1). STAGED: a pickaxe with {@value #SHORT} uses, the trees {@value #TREES} across, and the leg's clock
     * put at {@value #CLOCK} as the trip begins, for a trip with a long climb out of the ground. Fails if it is ever sent elsewhere.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "woodTripBack", tickLimit = BACK_WATCH + 200)
    public void backWithTheWoodItDigsDownToItsPortal(TestContext context) {
        run(context, "Returner", Scene.BACK, BACK_WATCH);
    }

    /** Uses for a near miss at {@value #DEPTH} levels (135 to 180) that are none three levels higher; the near tree, the far ones, and how high the hill they are on. */
    private static final int NEARLY = 138, NEAR_TREE = 30, FAR_TREES = 85, HILL = 4;
    /** Past what is near, 64, by a few steps. */
    private static final int TOO_FAR = 72;

    /**
     * In plain terms: a player with nearly pickaxe enough, that set out for a tree close by and finds it gone, digs with what it has
     * rather than go on to trees far off.
     *
     * Technical: F-25c6k6a (2). STAGED: {@value #NEARLY} uses, a tree {@value #NEAR_TREE} off on a hill {@value #HILL} up, taken away as
     * the player comes up there, as another player would have it, and a grove {@value #FAR_TREES} off; it remembers both, as one that came
     * by them. Up there the budget's answer is no near miss any more. Passes with its dig begun and never {@value #TOO_FAR} from where it set out.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "woodTripNear", tickLimit = NEAR_WATCH + 200)
    public void aNearMissDoesNotSendItToTreesFarOff(TestContext context) {
        run(context, "Nearer", Scene.NEAR, NEAR_WATCH);
    }

    /** How soon a player that gets nowhere is sent elsewhere: the leg's 3,600, and the passes round it. */
    private static final int STUCK = 4400;

    /**
     * In plain terms: a player back from its trip for wood that then gets no nearer its portal for another reason is still sent
     * elsewhere after three minutes.
     *
     * Technical: F-25c6k6a's guard. The first case's scene, its clock left alone; back by the portal's column with the wood, it is shut in
     * bedrock. Passes when it is sent elsewhere within {@value #STUCK} ticks of that.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "woodTripStuck", tickLimit = GUARD_WATCH + 200)
    public void backWithTheWoodAndShutInItIsStillSentElsewhere(TestContext context) {
        run(context, "Shutter", Scene.STUCK, GUARD_WATCH);
    }

    private enum Scene { BACK, NEAR, STUCK }

    private static void run(TestContext context, String name, Scene scene, int watch) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 100);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], out = {-1}, had = {-1}, dug = {-1}, level = {-1}, elsewhere = {-1}, shut = {-1}, gone = {-1}, knew = {-1};
        double[] far = {0};
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    // Far off the test grid, wider than its structures: its chunks are let go at the end.
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).add(4000, 100, 0).toImmutable();
                    lay(context, o, scene == Scene.NEAR);
                    BlockPos frame = o.add(1, -DEPTH - 1, -2);
                    NativeSealedPortalGameTests.litFrame(context.getWorld(), frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    var inventory = f.player().getInventory();
                    ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
                    worn.setDamage(worn.getMaxDamage() - (scene == Scene.NEAR ? NEARLY : SHORT));
                    inventory.setStack(1, worn);
                    inventory.setStack(2, ItemStack.EMPTY);
                    NativeDigBudgetGameTests.spareGivenUp(f.runtime.campaignForTest(f.id).followUps());
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, (knew[0] == 0 ? "STAGING: it did not know the near tree as it set out. " : "") + "Not met by the watch's end: " + said(out, had, dug, level, elsewhere, shut, gone, far) + "; " + trace);
                    var campaign = f.runtime.campaignForTest(f.id);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(origin[0]);
                    // Until it sets out: its goal forgets what it knew before as it begins, at its first pass and not at once.
                    if (scene == Scene.NEAR && out[0] < 0 && ticks[0] < 40) for (int x : new int[] {NEAR_TREE, FAR_TREES}) for (int y = 0; y < 5; y++) {
                        campaign.knowledge().remember(WorldKnowledge.Kind.LOG, origin[0].add(x, HILL + y, x == FAR_TREES ? 5 : 0));
                    }
                    String goal = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!through) far[0] = Math.max(far[0], Math.hypot(at.getX(), at.getZ()));
                    if (out[0] < 0 && goal.contains("logs")) {
                        out[0] = ticks[0];
                        if (scene == Scene.BACK) clockAt(campaign.legClockForTest(), CLOCK);
                    }
                    if (out[0] >= 0 && had[0] < 0 && wood(player) > 0) had[0] = ticks[0];
                    if (dug[0] < 0 && campaign.stronghold().descentOpenForTest()) dug[0] = ticks[0];
                    // STAGING: whether it knew the near tree as it set out, or began its dig without setting out.
                    if (scene == Scene.NEAR && knew[0] < 0 && (out[0] >= 0 || dug[0] >= 0)) {
                        knew[0] = campaign.knowledge().nearest(player.getServerWorld(), WorldKnowledge.Kind.LOG, player.getBlockPos(),
                                p -> p.getSquaredDistance(origin[0]) <= 64 * 64).isPresent() ? 1 : 0;
                    }
                    if (level[0] < 0 && (through || at.getY() <= -DEPTH + 1)) level[0] = ticks[0];
                    if (elsewhere[0] < 0 && goal.contains("tried elsewhere")) elsewhere[0] = ticks[0];
                    if (scene == Scene.NEAR && gone[0] < 0 && at.getY() >= HILL) {
                        gone[0] = ticks[0];
                        for (int y = 0; y < 5; y++) context.getWorld().setBlockState(origin[0].add(NEAR_TREE, HILL + y, 0), Blocks.AIR.getDefaultState());
                    }
                    if (scene == Scene.STUCK && shut[0] < 0 && had[0] >= 0 && Math.hypot(at.getX(), at.getZ()) <= 10 && player.isOnGround()) {
                        shut[0] = ticks[0];
                        BlockPos feet = player.getBlockPos();
                        player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), player.getPitch());
                        for (BlockPos p : BlockPos.iterate(feet.add(-1, -1, -1), feet.add(1, 2, 1))) {
                            if (p.getX() == feet.getX() && p.getZ() == feet.getZ() && (p.getY() == feet.getY() || p.getY() == feet.getY() + 1)) continue;
                            context.getWorld().setBlockState(p, Blocks.BEDROCK.getDefaultState());
                        }
                    }
                    if (ticks[0]++ % 500 == 0) trace.append(ticks[0] - 1).append(": ").append(at.toShortString()).append(' ').append(goal).append("; ");
                    boolean met = switch (scene) {
                        case BACK -> out[0] >= 0 && had[0] >= 0 && level[0] >= 0 && elsewhere[0] < 0;
                        case NEAR -> knew[0] == 1 && out[0] >= 0 && gone[0] >= 0 && dug[0] > gone[0] && far[0] < TOO_FAR;
                        case STUCK -> shut[0] >= 0 && elsewhere[0] >= shut[0] && elsewhere[0] - shut[0] <= STUCK;
                    };
                    context.assertTrue(ticks[0] <= watch && met, (knew[0] == 0 ? "STAGING: it did not know the near tree as it set out. " : "") + "In " + watch + " ticks: " + said(out, had, dug, level, elsewhere, shut, gone, far) + "; " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("WOODTRIP {} met in {} ticks: {}", name, ticks[0], said(out, had, dug, level, elsewhere, shut, gone, far));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static String said(int[] out, int[] had, int[] dug, int[] level, int[] elsewhere, int[] shut, int[] gone, double[] far) {
        return "out for wood at " + out[0] + ", some had at " + had[0] + ", its dig begun at " + dug[0] + ", at the portal's level at " + level[0] + ", sent elsewhere at " + elsewhere[0]
                + ", shut in at " + shut[0] + ", the near tree gone at " + gone[0] + ", at most " + String.format(java.util.Locale.ROOT, "%.0f", far[0]) + " off";
    }

    private static int wood(net.minecraft.server.network.ServerPlayerEntity player) {
        int wood = 0;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isIn(net.minecraft.registry.tag.ItemTags.LOGS)) wood += stack.getCount();
        }
        return wood;
    }

    /** STAGED: the leg's clock run this far; nothing in the game's code is there for this. */
    private static void clockAt(LegHeadwayClock clock, long worked) {
        try {
            var field = LegHeadwayClock.class.getDeclaredField("worked");
            field.setAccessible(true);
            field.setLong(clock, worked);
        } catch (ReflectiveOperationException changed) {
            throw new AssertionError("The clock's field has moved", changed);
        }
    }

    private static void lay(TestContext context, BlockPos o, boolean hill) {
        var world = context.getWorld();
        int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS, east = hill ? FAR_TREES + 10 : TREES + 10;
        BlockPos low = o.add(-WIDE, -DEPTH - 3, -WIDE), high = o.add(east, HILL + 8, WIDE);
        for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) world.setChunkForced(x, z, true);
        FixtureGround.whenDone(context, () -> {
            for (BlockPos p : BlockPos.iterate(low, high)) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
            for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) world.setChunkForced(x, z, false);
        });
        for (BlockPos p : BlockPos.iterate(low, high)) {
            int x = p.getX() - o.getX(), y = p.getY() - o.getY();
            // The hill goes up a block at every second step.
            int top = hill ? Math.max(0, Math.min(HILL, (x - 14) / 2)) : 0;
            world.setBlockState(p, (y >= top ? Blocks.AIR : y == top - 1 ? Blocks.GRASS_BLOCK : Blocks.STONE).getDefaultState(), quiet);
        }
        for (int x = 0; x <= 2; x++) for (int z = -2; z <= 1; z++) for (int y = -DEPTH - 1; y <= -DEPTH + 3; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState(), quiet);
        if (hill) tree(context, o.add(NEAR_TREE, HILL, 0));
        for (int z : new int[] {-5, 5}) tree(context, o.add(hill ? FAR_TREES : TREES, hill ? HILL : 0, z));
    }

    private static void tree(TestContext context, BlockPos foot) {
        for (int y = 0; y < 5; y++) context.getWorld().setBlockState(foot.up(y), Blocks.OAK_LOG.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
    }
}
