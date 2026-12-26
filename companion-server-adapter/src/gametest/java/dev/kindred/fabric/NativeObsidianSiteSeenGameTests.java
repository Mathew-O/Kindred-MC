package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player choosing where to make obsidian from lava chooses only a spot it can see, never the far side
 * of a pool it sees from one side; and a pool whose obsidian's drop it saw lost (a pool more than one deep) is given up
 * after one try, its obsidian made elsewhere.
 *
 * Technical, STAGED (F-22c135i): a stone floor, a lava source {@code L} recessed in it, remembered as seen, the player
 * four west of it on the floor. Each of {@code L}'s four sides is a site for the recessed pool's cast (water poured on the
 * shore beside the cell over the lava, the stand beyond); east and south are walled off, and a wall along x one west of
 * {@code L}, open only in {@code L}'s row, hides the north site's cells from the player. NEAR: the west site, in plain
 * view, chosen as before. FAR: the west site unsafe (lava under its stand), so the only site left is the north one, behind
 * the wall: on main it was chosen, judged by cells it never saw; asserted, no site. Asked through the campaign's fixture
 * hook. DEEP and LOST: the goal run (a diamond pickaxe, a water bucket), the nearest pool in view, and another pool one
 * deep further on, in view. DEEP: the nearest pool two deep (more lava under {@code L}); on main its source was skipped
 * for what is under it, read unseen. LOST: one deep, its obsidian's drop taken away as it is made (STAGED: a drop falling
 * into lava or down a shaft), so the recovery is exercised. Asserted within the time: at most one mine at the nearest pool
 * that gained no obsidian before the next mine began, obsidian gained from the second pool, and in LOST the nearest pool
 * set aside. HELD (F-22c180): CANCEL's scene, and the obsidian's drop, STAGED, put to rest in the mined cell's corner, where
 * CI's lay, and kept from pick-up until its mine has given up collecting it. Asserted: it has the obsidian within
 * {@value #HELD_WITHIN} ticks of the cancel; before, the cancel had set the cell aside for 2,400 and the drop was left there.
 * WET (F-22c180): HELD, the drop kept {@value #WET_FOR} ticks, and {@value #DIPS} times, as it sets out for its stand, it is put, STAGED, in
 * the mined cell, its own poured water over it, as a stumble left it in CI's job 160719810860. Asserted as HELD, all {@value #DIPS} staged.
 * EVERY, its guard: every mine of the nearest pool's obsidian cancelled, another pool in view. Asserted: that cell set aside,
 * after {@value #EVERY_MOST} mines at the most, and obsidian gained from the second pool.
 */
public final class NativeObsidianSiteSeenGameTests implements FabricGameTest {
    /** The pool's cell, and where the player stands, relative to the test. */
    static final BlockPos L = new BlockPos(10, 1, 6), P = new BlockPos(6, 2, 6), SECOND = new BlockPos(10, 1, 12);
    /** HELD: the drop's own wait for pick-up, past the 70 ticks a mine collects for; and the time it has from the cancel. */
    static final int HELD_FOR = 90, WET_FOR = 200, DIPS = 3, HELD_WITHIN = 600, EVERY_MOST = 4;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "obsidianSiteNear", tickLimit = 400)
    public void aSiteInPlainViewIsChosenAsBefore(TestContext context) {
        choose(context, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "obsidianSiteFar", tickLimit = 400)
    public void aSiteOnThePoolsUnseenFarSideIsNotChosen(TestContext context) {
        choose(context, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "obsidianSiteDeep", tickLimit = 3600)
    public void aDeepPoolIsGivenUpAfterOneLostDropAndItsObsidianMadeElsewhere(TestContext context) {
        deep(context, Under.LAVA);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "obsidianSiteLost", tickLimit = 3600)
    public void aPoolWhoseDropItSawLostIsSetAsideAndItsObsidianMadeElsewhere(TestContext context) {
        deep(context, Under.LOST);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "obsidianSiteCancel", tickLimit = 3600)
    public void itsMineOfHardenedObsidianCancelledTheObsidianIsStillMined(TestContext context) {
        deep(context, Under.CANCEL);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "obsidianSiteHeld", tickLimit = 3600)
    public void itsMineCancelledTheObsidianItsNextMineLeavesLyingIsPickedUp(TestContext context) {
        deep(context, Under.HELD);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "obsidianSiteWet", tickLimit = 3600)
    public void itsWalksEndingInItsOwnPouredWaterTheObsidianIsStillPickedUp(TestContext context) {
        deep(context, Under.WET);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "obsidianSiteEvery", tickLimit = 3600)
    public void itsEveryMineCancelledTheObsidianIsGivenUpAndMadeElsewhere(TestContext context) {
        deep(context, Under.EVERY);
    }

    /**
     * The nearest pool: two deep (more lava under its source); one deep with its obsidian's drop taken away (LOST,
     * STAGED); or one deep, the only pool, its mine of the hardened obsidian cancelled as it begins (CANCEL, STAGED: as
     * a lease lost mid-skill cancels it, "authority lost" on #646's CI, run 50715785622).
     */
    enum Under {
        LAVA, LOST, CANCEL, /** As CANCEL, the drop kept from pick-up a while (F-22c180). */ HELD, /** Every mine of the first cancelled. */ EVERY, /** As HELD, and three walks to its stand end in its own water. */ WET;

        boolean cancels() { return this == CANCEL || holds(); }

        boolean holds() { return this == HELD || this == WET; }
    }

    /** The floor, the pool, the walls; with {@code far}, lava under the west stand. */
    private static void ground(TestContext context, boolean far, boolean deep) {
        ground(context, far, deep ? Under.LAVA : null);
    }

    private static void ground(TestContext context, boolean far, Under under) {
        boolean deep = under != null;
        var world = context.getWorld();
        BlockPos low = context.getAbsolutePos(new BlockPos(0, -2, 0)), high = context.getAbsolutePos(new BlockPos(20, 8, 16));
        FixtureGround.keep(context, low, high);
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            int y = cell.getY() - context.getAbsolutePos(BlockPos.ORIGIN).getY();
            world.setBlockState(cell, y <= 1 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
        }
        world.setBlockState(context.getAbsolutePos(L), Blocks.LAVA.getDefaultState());
        if (under == Under.LAVA) world.setBlockState(context.getAbsolutePos(L.down()), Blocks.LAVA.getDefaultState());
        // East and south of the pool walled off: only west and north are sites.
        for (int y = 2; y <= 3; y++) {
            world.setBlockState(context.getAbsolutePos(new BlockPos(L.getX() + 1, y, L.getZ())), Blocks.STONE.getDefaultState());
            world.setBlockState(context.getAbsolutePos(new BlockPos(L.getX(), y, L.getZ() + 1)), Blocks.STONE.getDefaultState());
        }
        // A wall along x = L.x - 1, open only in the pool's own row, hides the north site from the player.
        for (int z = 0; z <= 9; z++) for (int y = 2; y <= 5; y++) {
            if (z == L.getZ()) continue;
            world.setBlockState(context.getAbsolutePos(new BlockPos(L.getX() - 1, y, z)), Blocks.STONE.getDefaultState());
        }
        if (far) world.setBlockState(context.getAbsolutePos(new BlockPos(L.getX() - 2, 1, L.getZ())), Blocks.LAVA.getDefaultState());
        if (deep && !under.cancels()) world.setBlockState(context.getAbsolutePos(SECOND), Blocks.LAVA.getDefaultState());
        world.setTimeOfDay(1_000);
    }

    private static void choose(TestContext context, boolean far) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 380);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Caster"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    ground(context, far, false);
                    var player = f.player();
                    BlockPos feet = context.getAbsolutePos(P);
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 20);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var campaign = f.runtime.campaignForTest(f.id);
                    BlockPos lava = context.getAbsolutePos(L);
                    campaign.knowledge().remember(WorldKnowledge.Kind.LAVA, lava);
                    var site = campaign.obsidianSiteForTest(player);
                    String chosen = site.map(s -> "lava " + s[0].toShortString() + ", water " + s[1].toShortString() + ", stand " + s[2].toShortString()).orElse("none");
                    BlockPos west = lava.up().west();
                    KindredMod.LOGGER.info("Obsidian-site fixture ({}): chosen {}", far ? "FAR" : "NEAR", chosen);
                    if (far) context.assertTrue(site.isEmpty(), "No site where every cell was not seen: the only one left is behind the wall, chosen " + chosen);
                    else context.assertTrue(site.isPresent() && site.get()[1].equals(west), "The west site, in plain view: chosen " + chosen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void deep(TestContext context, Under under) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3500);
        // Each obsidian mine, by its cell: the obsidian held as it began, and whether it gained any before the next began.
        List<String> cells = new ArrayList<>();
        List<Integer> starts = new ArrayList<>();
        List<Boolean> gained = new ArrayList<>();
        String[] lastMine = {""};
        boolean[] staged = {false}, cancelled = {false};
        int[] sinceCancel = {0}, every = {0}, dips = {0};
        boolean[] ashore = {true};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Caster"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    ground(context, false, under);
                    var player = f.player();
                    BlockPos feet = context.getAbsolutePos(P);
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 20);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.setStack(0, new ItemStack(Items.DIAMOND_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.WATER_BUCKET));
                    inventory.setStack(2, new ItemStack(Items.IRON_INGOT));
                    inventory.setStack(3, new ItemStack(Items.BREAD, 5));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var player = f.player();
                    int now = ItemMoves.count(player.getInventory(), Items.OBSIDIAN);
                    BlockPos second = context.getAbsolutePos(SECOND), nearest = context.getAbsolutePos(L);
                    // LOST, STAGED: the nearest pool's obsidian drop taken away as it is made, as one falling into lava is.
                    if (under == Under.LOST && !staged[0] && !world.getBlockState(nearest).isOf(Blocks.OBSIDIAN) && !world.getFluidState(nearest).isIn(net.minecraft.registry.tag.FluidTags.LAVA)) {
                        for (var item : world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(nearest).expand(1, 3, 1),
                                i -> i.isAlive() && i.getStack().isOf(Items.OBSIDIAN))) {
                            item.discard();
                            staged[0] = true;
                            KindredMod.LOGGER.info("Obsidian-site fixture (LOST): STAGED, the nearest pool's obsidian drop taken away as it was made");
                        }
                    }
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    // CANCEL, STAGED: its first mine of the hardened obsidian cancelled as it begins, autonomy going on.
                    if (under.cancels() && !cancelled[0] && progress.contains("Obsidian: mine " + nearest.toShortString())
                            && world.getBlockState(nearest).isOf(Blocks.OBSIDIAN) && f.runtime.revokeBreakLeaseForTest(f.id, "Obsidian: mine " + nearest.toShortString())) {
                        cancelled[0] = true;
                        KindredMod.LOGGER.info("Obsidian-site fixture ({}): STAGED, its mine of the hardened obsidian at {} cancelled", under, nearest.toShortString());
                    }
                    if (under == Under.EVERY && world.getBlockState(nearest).isOf(Blocks.OBSIDIAN)
                            && f.runtime.revokeBreakLeaseForTest(f.id, "Obsidian: mine " + nearest.toShortString())) {
                        every[0]++;
                        KindredMod.LOGGER.info("Obsidian-site fixture (EVERY): STAGED, its mine at {} cancelled, {} so far", nearest.toShortString(), every[0]);
                    }
                    if (cancelled[0]) sinceCancel[0]++;
                    // HELD, STAGED: the drop of the mine after the cancel kept from pick-up past that mine's own collecting.
                    if (under.holds() && cancelled[0] && !staged[0]) {
                        for (var item : world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(nearest).expand(1, 3, 1),
                                i -> i.isAlive() && i.getStack().isOf(Items.OBSIDIAN))) {
                            item.setPickupDelay(under == Under.WET ? WET_FOR : HELD_FOR);
                            item.setVelocity(Vec3d.ZERO);
                            item.setPosition(nearest.getX() + 0.875, nearest.getY(), nearest.getZ() + 0.875);
                            staged[0] = true;
                            KindredMod.LOGGER.info("Obsidian-site fixture ({}): STAGED, the obsidian's drop kept from pick-up {} ticks, {} after the cancel", under,
                                    under == Under.WET ? WET_FOR : HELD_FOR, sinceCancel[0]);
                        }
                    }
                    // WET, STAGED: set out for its stand, it is in the mined cell again, its own water over it; once for each such walk.
                    if (under == Under.WET && staged[0] && dips[0] < DIPS) {
                        if (progress.contains("Get out of the water")) ashore[0] = true;
                        else if (ashore[0] && progress.contains("Obsidian: stand beside lava at " + nearest.toShortString())) {
                            ashore[0] = false;
                            dips[0]++;
                            f.player().refreshPositionAndAngles(nearest.getX() + 0.5, nearest.getY(), nearest.getZ() + 0.5, f.player().getYaw(), 0);
                            KindredMod.LOGGER.info("Obsidian-site fixture (WET): STAGED, in its own water at {}, {} so far, {} after the cancel", nearest.toShortString(), dips[0], sinceCancel[0]);
                        }
                    }
                    int mark = progress.indexOf("Obsidian: mine ");
                    if (mark >= 0 && !progress.equals(lastMine[0])) {
                        lastMine[0] = progress;
                        if (!cells.isEmpty() && gained.size() < cells.size()) gained.add(now > starts.getLast());
                        cells.add(progress.substring(mark + "Obsidian: mine ".length()).trim());
                        starts.add(now);
                    }
                    var mines = new ArrayList<String>();
                    for (int i = 0; i < cells.size(); i++) {
                        boolean got = i < gained.size() ? gained.get(i) : now > starts.get(i);
                        mines.add(cells.get(i) + (got ? " gained" : i < gained.size() ? " none" : " so far none"));
                    }
                    long wasted = mines.stream().filter(m -> m.startsWith(nearest.toShortString()) && m.endsWith(" none")).count();
                    boolean fromSecond = mines.stream().anyMatch(m -> m.startsWith(second.toShortString()) && m.endsWith(" gained"));
                    if (under.cancels()) {
                        // Asserted at every tick from then on: once over, it stays so.
                        context.assertTrue(!under.holds() || sinceCancel[0] <= HELD_WITHIN, GameTestMessages.cap("Its obsidian not in hand within "
                                + HELD_WITHIN + " ticks of the cancel, its drop held " + staged[0] + ": " + mines + "; " + progress));
                        // The cancel lands while the cell is still obsidian and this is the only pool: obsidian held, the cell broken, is a later mine's.
                        boolean minedAfter = cancelled[0] && now > 0 && !world.getBlockState(nearest).isOf(Blocks.OBSIDIAN);
                        if (!minedAfter) throw new net.minecraft.test.GameTestException("Not yet its hardened obsidian mined after the cancel"
                                + (cancelled[0] ? "" : " (the cancel not yet staged)") + ": " + mines + "; " + progress);
                        context.assertTrue(!under.holds() || staged[0], "Staging: the drop kept from pick-up");
                        context.assertTrue(under != Under.WET || dips[0] == DIPS, "Staging: in its own water " + dips[0] + " times");
                        KindredMod.LOGGER.info("Obsidian-site fixture ({}): mines {}; obsidian held {}, {} ticks after the cancel", under, mines, now, sinceCancel[0]);
                        f.runtime.stop();
                        return;
                    }
                    if (under == Under.EVERY) {
                        context.assertTrue(every[0] <= EVERY_MOST, "Its mine cancelled each time, given up: " + every[0] + " mines");
                        if (!fromSecond) throw new net.minecraft.test.GameTestException("Not yet obsidian from the second pool: " + mines + "; " + progress);
                        context.assertTrue(every[0] > 0 && f.runtime.campaignForTest(f.id).blocked(nearest), "Let go " + every[0] + " times, the obsidian set aside");
                        KindredMod.LOGGER.info("Obsidian-site fixture (EVERY): {} mines cancelled, obsidian from the second pool: {}", every[0], mines);
                        f.runtime.stop();
                        return;
                    }
                    if (wasted > 1) context.assertTrue(false, "At most one cast lost at the nearest pool: " + mines);
                    if (!fromSecond) throw new net.minecraft.test.GameTestException("Not yet obsidian from the second pool: " + mines + "; " + progress);
                    if (under == Under.LOST) {
                        context.assertTrue(staged[0], "Staging: the nearest pool's drop taken away: " + mines);
                        context.assertTrue(f.runtime.campaignForTest(f.id).blocked(nearest), "Its drop lost, the pool set aside: " + mines);
                    }
                    KindredMod.LOGGER.info("Obsidian-site fixture ({}): mines {}; lost at the nearest pool {}", under, mines, wasted);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
