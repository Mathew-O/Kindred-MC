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

/** A dig down to its portal with pickaxe enough to finish it, or not (F-25c6k6). */
public final class NativeDigBudgetGameTests implements FabricGameTest {
    /** The portal's foot below the surface: more than twice what one wooden pickaxe digs. */
    static final int DEPTH = 60;
    /** Deeper than one stone pickaxe digs, and less than two; and how far back up is going back up. */
    private static final int DEEP = 85, BACK_UP = 8, PAIR_WATCH = 9000;
    /** The stone's half width: the dig's ring of 12 across, and room for the trees. */
    static final int WIDE = 14;
    /** The watches, in ticks. */
    /** The uses left on a wooden pickaxe nearly worn out. */
    private static final int SPENT = 10;
    private static final int WOODEN_WATCH = 6000, GUARD_WATCH = 6000, GRAVEL_WATCH = 14000;

    /**
     * In plain terms: with one wooden pickaxe and a portal sixty down, a player gets the wood for more pickaxes first, makes
     * them on the way down and gets there, rather than wearing the one out part-way and standing there.
     *
     * Technical: F-25c6k6 (a), after e40c12r's 101 and 202 Sol (one wooden pickaxe, worn out 29 levels down). STAGED: a lit
     * portal {@value #DEPTH} under the player, sealed in stone, two trees at the top; a stone sword, one wooden pickaxe and
     * the trip's food and blocks; its spare pickaxe given up, as 101 Sol's was 600 ticks after it woke, before it had wood.
     * Passes at the portal's level, or through, with a table it set down carried again; fails if it ever stands below ground
     * with no pickaxe.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "digBudgetWooden", tickLimit = WOODEN_WATCH + 200)
    public void withOneWoodenPickaxeItGetsWoodFirstAndReachesThePortal(TestContext context) {
        run(context, "Budgeter", WOODEN_WATCH, false, new ItemStack(Items.WOODEN_PICKAXE));
    }

    /**
     * In plain terms: with pickaxes enough, a player goes straight down to its portal as before, and no slower.
     *
     * Technical: F-25c6k6 (c), the guard's plain half. The same scene with three stone pickaxes and no gravel by the way: its
     * ticks are logged, to be set against main's.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "digBudgetGuard", tickLimit = GUARD_WATCH + 200)
    public void withPickaxesEnoughItGoesStraightDownToThePortal(TestContext context) {
        run(context, "Digger", GUARD_WATCH, false, new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE));
    }

    /**
     * In plain terms: with pickaxes enough and gravel beside the way down, a player gets to its portal, whether it stops for
     * flint or not.
     *
     * Technical: F-25c6k6 (c), the guard's other half, at the lead's word. Gravel beside the way down at every fifth level,
     * flint wanted for the End fight: main leaves its dig for it, the branch does not (rule 4).
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "digBudgetGravel", tickLimit = GRAVEL_WATCH + 200)
    public void withPickaxesEnoughAndGravelByTheWayItGetsToThePortal(TestContext context) {
        run(context, "Gravelly", GRAVEL_WATCH, true, new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE));
    }

    /**
     * In plain terms: with two stone pickaxes, as most players come to it, one worn out half way down does not send a player
     * back up for a spare; it digs on and gets there.
     *
     * Technical: F-25c6k6 (b). The same scene {@value #DEEP} down, so that the first pickaxe wears out on the way, with the
     * spare pickaxe still wanted. Fails if it is ever {@value #BACK_UP} back up from the lowest it has been.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "digBudgetPair", tickLimit = PAIR_WATCH + 200)
    public void withOneOfTwoPickaxesWornOutHalfWayItDigsOn(TestContext context) {
        run(context, "Pairer", PAIR_WATCH, false, DEEP, false, new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE));
    }

    /**
     * In plain terms: with no pickaxe at all and its portal sixty down, a player makes one from the trees by it and gets there.
     *
     * Technical: F-25c6k19 (a), after e40c12r's 606 Sol. STAGED: {@link #withOneWoodenPickaxeItGetsWoodFirstAndReachesThePortal}'s
     * scene with no pickaxe.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "digBudgetNone", tickLimit = WOODEN_WATCH + 200)
    public void withNoPickaxeItMakesOneAndReachesThePortal(TestContext context) {
        run(context, "Unpicked", WOODEN_WATCH, false);
    }

    /**
     * In plain terms: with one wooden pickaxe nearly worn out, and a log and some sticks in hand, a player makes the next ones
     * as it digs and gets to its portal.
     *
     * Technical: F-25c6k19 (b), after e40c12r's 101 Echo, which stood over its portal some 69 minutes. STAGED: the same scene, a
     * wooden pickaxe with {@value #SPENT} uses left, and what Echo held at its spell of tick 211,960: a log, five sticks, 57 cobblestone.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "digBudgetSpent", tickLimit = WOODEN_WATCH + 200)
    public void withAWoodenPickaxeNearlySpentItMakesMoreAndReachesThePortal(TestContext context) {
        ItemStack spent = new ItemStack(Items.WOODEN_PICKAXE);
        spent.setDamage(spent.getMaxDamage() - SPENT);
        run(context, "Spender", WOODEN_WATCH, false, spent, new ItemStack(Items.OAK_LOG), new ItemStack(Items.STICK, 5), new ItemStack(Items.COBBLESTONE, 57));
    }

    /** Uses for {@value #DEPTH} levels of the old shaft (138) and not of stairs that can be climbed (180). */
    private static final int SHORT = 150;

    /**
     * In plain terms: with a pickaxe that would have done for the narrow shaft it used to dig, and not for the stairs it digs now,
     * a player fetches wood for more first and gets to its portal.
     *
     * Technical: F-25c6k24a. STAGED: {@link #withPickaxesEnoughItGoesStraightDownToThePortal}'s scene with one iron pickaxe,
     * {@value #SHORT} uses left. By the old count, 2.3 breaks a level, it begins and is without one below ground.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "digBudgetShort", tickLimit = WOODEN_WATCH + 200)
    public void withAPickaxeTooShortForStairsItGetsMoreFirst(TestContext context) {
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamage(worn.getMaxDamage() - SHORT);
        run(context, "Shorter", WOODEN_WATCH, false, worn);
    }

    private static void run(TestContext context, String name, int watch, boolean gravel, ItemStack... pickaxes) {
        run(context, name, watch, gravel, DEPTH, true, pickaxes);
    }

    private static void run(TestContext context, String name, int watch, boolean gravel, int depth, boolean spareOver, ItemStack... pickaxes) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 100);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], lowest = {0};
        boolean[] hadTable = new boolean[1];
        int[] bare = {-1}, back = {0}, level = {-1};
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).up(100).toImmutable();
                    lay(context, o, gravel, depth);
                    // The portal's foot at DEPTH below the feet, one east of the column under the player.
                    BlockPos frame = o.add(1, -depth - 1, -2);
                    NativeSealedPortalGameTests.litFrame(context.getWorld(), frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    var inventory = f.player().getInventory();
                    inventory.setStack(1, ItemStack.EMPTY);
                    inventory.setStack(2, ItemStack.EMPTY);
                    for (int i = 0; i < pickaxes.length; i++) inventory.setStack(i == 0 ? 1 : 4 + i, pickaxes[i].copy());
                    if (spareOver) spareGivenUp(f.runtime.campaignForTest(f.id).followUps());
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Not met by the watch's end: lowest " + lowest[0] + ", at the portal's level at tick " + level[0] + ", no pickaxe below ground from tick "
                            + bare[0] + ", back up " + back[0] + "; " + trace);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(origin[0]);
                    if (!through && level[0] < 0) lowest[0] = Math.min(lowest[0], at.getY());
                    if (!through && level[0] < 0 && at.getY() > lowest[0] + back[0]) back[0] = at.getY() - lowest[0];
                    if (level[0] < 0 && (through || at.getY() <= -depth + 1)) {
                        level[0] = ticks[0];
                        KindredMod.LOGGER.info("DIGBUDGET {} first at the portal's level at tick {}, back up {}, no pickaxe below ground from tick {}", name, level[0], back[0], bare[0]);
                    }
                    int tables = player.getInventory().count(Items.CRAFTING_TABLE);
                    hadTable[0] |= tables > 0;
                    if (!through && level[0] < 0 && bare[0] < 0 && at.getY() < -3 && StrongholdLegUses.of(player) <= 0) bare[0] = ticks[0];
                    if (ticks[0]++ % 500 == 0) trace.append(ticks[0] - 1).append(": ").append(at.toShortString()).append(" uses ").append(StrongholdLegUses.of(player)).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(ticks[0] <= watch && (through || at.getY() <= -depth + 1) && (!hadTable[0] || tables > 0) && bare[0] < 0 && (spareOver || back[0] < BACK_UP),
                            "At the portal's level, " + depth + " down, in " + watch + " ticks, its table with it: lowest " + lowest[0] + ", a table had " + hadTable[0]
                                    + " and now " + tables + ", no pickaxe below ground from tick " + bare[0] + ", back up " + back[0] + "; " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("DIGBUDGET {} there in {} ticks", name, ticks[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The uses left on its pickaxes, for the trace. */
    private static final class StrongholdLegUses {
        static int of(net.minecraft.server.network.ServerPlayerEntity player) {
            int uses = 0;
            for (int slot = 0; slot < player.getInventory().size(); slot++) {
                ItemStack stack = player.getInventory().getStack(slot);
                if (stack.isIn(net.minecraft.registry.tag.ItemTags.PICKAXES)) uses += stack.getMaxDamage() - stack.getDamage();
            }
            return uses;
        }
    }

    /** STAGED: the spare pickaxe given up, by its own flag; nothing in the game's code is there for this. */
    static void spareGivenUp(FollowUps followUps) {
        try {
            var over = FollowUps.class.getDeclaredField("spareOver");
            over.setAccessible(true);
            over.setBoolean(followUps, true);
        } catch (ReflectiveOperationException changed) {
            throw new AssertionError("The spare's flag has moved", changed);
        }
    }

    private static void lay(TestContext context, BlockPos o, boolean gravel, int depth) {
        FixtureGround.keep(context, o.add(-WIDE, -depth - 3, -WIDE), o.add(WIDE, 8, WIDE));
        ground(context, o, gravel, depth);
    }

    /** The same ground, for a scene that puts its own away. */
    static void ground(TestContext context, BlockPos o, boolean gravel, int depth) {
        var world = context.getWorld();
        int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
        for (int x = -WIDE; x <= WIDE; x++) for (int z = -WIDE; z <= WIDE; z++) for (int y = -depth - 3; y <= 8; y++) {
            // Two of gravel deep on the dig's ring, at every fifth level.
            int ring = Math.max(Math.abs(x - 1), Math.abs(z));
            boolean bed = gravel && y <= -5 && y > -depth + 6 && Math.floorMod(y, 5) == 0 && ring >= 4 && ring <= 7;
            world.setBlockState(o.add(x, y, z), (y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : bed ? Blocks.GRAVEL : Blocks.STONE).getDefaultState(), quiet);
        }
        // The portal's chamber, as tight as the sealed scene's.
        for (int x = 0; x <= 2; x++) for (int z = -2; z <= 1; z++) for (int y = -depth - 1; y <= -depth + 3; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState(), quiet);
        for (int side : new int[] {-10, 11}) for (int y = 0; y <= 4; y++) world.setBlockState(o.add(side, y, 6), Blocks.OAK_LOG.getDefaultState(), quiet);
    }
}
