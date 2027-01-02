package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * In plain terms: a GameTest: a player may use a furnace or a chest it can see, and not one behind a wall,
 * however close it is.
 *
 * Technical: E-75a. Each of {@code smelt}, {@code takeFromContainer} and {@code applyChestMove} twice: the block
 * within 4.5 of the eyes with a solid wall between, which must move nothing, and the same with no wall, which
 * must work.
 */
public final class NativeThroughWallGameTests implements FabricGameTest {
    private static final BlockPos TARGET = new BlockPos(6, 2, 3);
    private static final int SETTLE = 60;
    /** How long a case is watched on after it first holds: well past the player's next decisions. */
    static final int WATCH = 200;

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 750)
    public void aFurnaceBehindAWallIsNotUsed(TestContext context) { furnace(context, true, "WallSmelt"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 750)
    public void aFurnaceInSightIsUsed(TestContext context) { furnace(context, false, "SeenSmelt"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 750)
    public void aChestBehindAWallIsNotTakenFrom(TestContext context) { take(context, true, "WallTake"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 750)
    public void aChestInSightIsTakenFrom(TestContext context) { take(context, false, "SeenTake"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 750)
    public void aChestBehindAWallIsNotSorted(TestContext context) { sort(context, true, "WallSort"); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 750)
    public void aChestInSightIsSorted(TestContext context) { sort(context, false, "SeenSort"); }

    // The campaign's way to its furnace (E-75a): what it asks for is asked of the body, as its goal would.

    /** A wall one block this side of the furnace, open past its end: it goes round and uses it. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1100)
    public void behindAWallWithAWayRoundItGoesRound(TestContext context) {
        atFurnace(context, "Rounder", () -> {
            for (int z = 2; z <= 4; z++) for (int y = 2; y <= 5; y++) context.setBlockState(5, y, z, Blocks.STONE);
        }, (f, asked) -> {
            context.assertTrue(f.player().getInventory().count(Items.IRON_INGOT) == 1, "Not yet: " + asked);
            context.assertTrue(asked.stream().anyMatch(task -> task.startsWith("native_goto")), "No walk: " + asked);
        });
    }

    /** Walled in on every side: no walk is asked, nothing is taken, and the furnace is set aside. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 800)
    public void walledInOnEverySideItIsSetAside(TestContext context) {
        atFurnace(context, "Giver", () -> {
            BlockPos at = context.getAbsolutePos(TARGET);
            for (var side : net.minecraft.util.math.Direction.values()) {
                if (side != net.minecraft.util.math.Direction.DOWN) context.getWorld().setBlockState(at.offset(side), Blocks.STONE.getDefaultState());
            }
        }, (f, asked) -> {
            context.assertTrue(context.getTick() > 100, "Watching");
            context.assertTrue(asked.isEmpty(), "Asked: " + asked);
        });
    }

    /** In view and in reach it asks for the use at once, and for nothing else. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 800)
    public void inViewItIsUsedAtOnce(TestContext context) {
        atFurnace(context, "Viewer", () -> { }, (f, asked) -> {
            context.assertTrue(f.player().getInventory().count(Items.IRON_INGOT) == 1, "Not yet: " + asked);
            context.assertTrue(asked.size() == 1 && asked.getFirst().startsWith("native_smelt"), "Asked: " + asked);
        });
    }

    /** A block on the floor before the chest hides its middle, its top's far edge still in view: a person opens it, and so does it. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 750)
    public void aChestWithItsMiddleCoveredIsTakenFrom(TestContext context) {
        takeAt(context, "EdgeTake", f -> { }, at -> {
            context.getWorld().setBlockState(at, Blocks.CHEST.getDefaultState());
            context.setBlockState(5, 2, 3, Blocks.STONE);
        });
    }

    /** A double chest whose asked half is behind a wall and whose other half is in view: one click opens both. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 750)
    public void aDoubleChestSeenByItsOtherHalfIsTakenFrom(TestContext context) {
        // It stands to the south, where the wall hides the asked half and not the other.
        takeAt(context, "HalfTake", f -> {
            Vec3d stand = context.getAbsolute(new Vec3d(4.5, 2, 6.5));
            f.player().refreshPositionAndAngles(stand.x, stand.y, stand.z, -90f, 0f);
        }, at -> {
            var half = Blocks.CHEST.getDefaultState().with(net.minecraft.block.ChestBlock.FACING, net.minecraft.util.math.Direction.EAST);
            context.getWorld().setBlockState(at, half.with(net.minecraft.block.ChestBlock.CHEST_TYPE, net.minecraft.block.enums.ChestType.LEFT), 2);
            context.getWorld().setBlockState(at.south(), half.with(net.minecraft.block.ChestBlock.CHEST_TYPE, net.minecraft.block.enums.ChestType.RIGHT), 2);
            for (int z = 0; z <= 4; z++) for (int y = 2; y <= 5; y++) context.setBlockState(5, y, z, Blocks.STONE);
        });
    }

    private void takeAt(TestContext context, String name, Consumer<NativePaidSkillsGameTests.Fixture> stand, Consumer<BlockPos> stage) {
        run(context, false, name, true,
                (world, at) -> {
                    stage.accept(at);
                    ((ChestBlockEntity) world.getBlockEntity(at)).setStack(0, new ItemStack(Items.COBBLESTONE, 3));
                },
                f -> {
                    stand.accept(f);
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_take",
                            Map.of("item", "minecraft:cobblestone", "count", "3")) == 1, "Take requested");
                },
                f -> context.assertTrue(f.player().getInventory().count(Items.COBBLESTONE) == 3,
                        "Cobblestone not taken, eyes " + f.player().getEyePos().subtract(Vec3d.of(context.getAbsolutePos(BlockPos.ORIGIN))) + " / " + f.runtime.nativeActivityStatus(Actor.console(), f.id).work()));
    }

    /** Left to its own choices, it does not ask again and again for a furnace it cannot see. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 900)
    public void leftToItselfItDoesNotAskForAFurnaceBehindAWall(TestContext context) {
        int[] refused = {0};
        String[] last = {""};
        long[] from = {-1};
        run(context, true, "OwnChoice", false,
                (world, at) -> {
                    world.setBlockState(at, Blocks.FURNACE.getDefaultState());
                    ((AbstractFurnaceBlockEntity) world.getBlockEntity(at)).setStack(2, new ItemStack(Items.IRON_INGOT, 1));
                },
                f -> { },
                f -> {
                    String work = f.runtime.nativeActivityStatus(Actor.console(), f.id).work();
                    if (!work.equals(last[0]) && work.contains("out of sight")) refused[0]++;
                    last[0] = work;
                    if (from[0] < 0) from[0] = context.getTick();
                    context.assertTrue(context.getTick() - from[0] >= 300, "Watching: " + work);
                    context.assertTrue(refused[0] == 0, "Refused " + refused[0] + " times, last: " + work);
                });
    }

    /** Hungry, its store's bread behind a wall in reach: it does not stand asking for it. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 900)
    public void hungryItDoesNotAskForBreadBehindAWall(TestContext context) {
        hungry(context, true, "OwnBread");
    }

    /** The control: the same store in view, and it takes its bread, so the case above does reach the fetch. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 900)
    public void hungryItTakesBreadInView(TestContext context) {
        hungry(context, false, "OwnBreadSeen");
    }

    private void hungry(TestContext context, boolean walled, String name) {
        int[] refused = {0};
        String[] last = {""};
        long[] from = {-1};
        run(context, walled, name, true,
                (world, at) -> {
                    world.setBlockState(at, Blocks.CHEST.getDefaultState());
                    ((ChestBlockEntity) world.getBlockEntity(at)).setStack(0, new ItemStack(Items.BREAD, 8));
                },
                f -> {
                    f.player().getHungerManager().setFoodLevel(8);
                    f.player().getHungerManager().setSaturationLevel(0);
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id,
                            dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on");
                },
                f -> {
                    String work = f.runtime.nativeActivityStatus(Actor.console(), f.id).work();
                    if (!work.equals(last[0]) && work.contains("out of sight")) refused[0]++;
                    last[0] = work;
                    if (from[0] < 0) from[0] = context.getTick();
                    String seen = work + " / " + f.runtime.lifeNote(f.id) + " / " + f.runtime.nativeLastResult(f.id);
                    context.assertTrue(context.getTick() - from[0] >= 300, "Watching: " + seen);
                    context.assertTrue(refused[0] == 0, "Refused " + refused[0] + " times, last: " + work);
                    var chest = (ChestBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(TARGET));
                    context.assertTrue(walled ? chest.getStack(0).getCount() == 8 : chest.getStack(0).getCount() < 8,
                            "Bread left " + chest.getStack(0).getCount() + " / " + seen);
                });
    }

    /** A wall between it and the block, three wide, with the way open at either end. */
    private static void corner(TestContext context) {
        for (int z = 2; z <= 4; z++) for (int y = 2; y <= 5; y++) context.setBlockState(5, y, z, Blocks.STONE);
    }

    /** Stone on every side of the block but the floor. */
    private static void walledIn(net.minecraft.server.world.ServerWorld world, BlockPos at) {
        for (var side : net.minecraft.util.math.Direction.values()) {
            if (side != net.minecraft.util.math.Direction.DOWN) world.setBlockState(at.offset(side), Blocks.STONE.getDefaultState());
        }
    }

    /**
     * Left to itself for 400 ticks: never refused for sight, and {@code done} by then. With nowhere to see the block from,
     * {@code done} is that nothing came of it.
     */
    private void left(TestContext context, String name, boolean storage,
                      BiConsumer<net.minecraft.server.world.ServerWorld, BlockPos> place,
                      Consumer<NativePaidSkillsGameTests.Fixture> ask, java.util.function.Predicate<NativePaidSkillsGameTests.Fixture> done,
                      boolean patient) {
        int[] refused = {0};
        String[] last = {""};
        long[] from = {-1};
        run(context, false, name, storage, place, ask, f -> {
            String work = f.runtime.nativeActivityStatus(Actor.console(), f.id).work();
            if (!work.equals(last[0]) && work.contains("out of sight")) refused[0]++;
            last[0] = work;
            if (from[0] < 0) from[0] = context.getTick();
            String seen = work + " / " + f.runtime.lifeNote(f.id) + " / " + f.runtime.nativeLastResult(f.id)
                    + " / " + f.runtime.buildStatus(f.id).orElse("") + " / at " + f.player().getPos().subtract(Vec3d.of(context.getAbsolutePos(BlockPos.ORIGIN)));
            context.assertTrue(refused[0] == 0, "Refused for sight: " + seen);
            context.assertTrue(!patient || context.getTick() - from[0] >= 400, "Watching: " + seen);
            context.assertTrue(done.test(f), "Not done: " + seen);
        });
    }

    private static ChestBlockEntity chestAt(TestContext context) {
        return (ChestBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(TARGET));
    }

    private static void stockedChest(net.minecraft.server.world.ServerWorld world, BlockPos at, ItemStack stack) {
        world.setBlockState(at, Blocks.CHEST.getDefaultState());
        ((ChestBlockEntity) world.getBlockEntity(at)).setStack(0, stack);
    }

    private static void hungryPlayer(TestContext context, NativePaidSkillsGameTests.Fixture f) {
        f.player().getHungerManager().setFoodLevel(8);
        f.player().getHungerManager().setSaturationLevel(0);
        context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id,
                dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
        context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on");
    }

    // Each asker (E-75a): the block round a corner, it walks and uses it; walled in, it gives up and is never refused.

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1100)
    public void itsOwnChoiceOfFurnaceRoundACorner(TestContext context) {
        left(context, "OwnCorner", false, (world, at) -> {
            furnaceWithIngot(world, at);
            corner(context);
        }, f -> { }, f -> f.player().getInventory().count(Items.IRON_INGOT) == 1, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1100)
    public void itsOwnChoiceOfFurnaceWalledIn(TestContext context) {
        left(context, "OwnShut", false, (world, at) -> {
            furnaceWithIngot(world, at);
            walledIn(world, at);
        }, f -> { }, f -> f.player().getInventory().count(Items.IRON_INGOT) == 0, true);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1100)
    public void hungryItWalksRoundToItsBread(TestContext context) {
        left(context, "OwnRound", true, (world, at) -> {
            stockedChest(world, at, new ItemStack(Items.BREAD, 8));
            corner(context);
        }, f -> hungryPlayer(context, f), f -> chestAt(context).getStack(0).getCount() < 8, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1100)
    public void hungryItsBreadWalledIn(TestContext context) {
        boolean[] said = {false};
        left(context, "OwnStarve", true, (world, at) -> {
            stockedChest(world, at, new ItemStack(Items.BREAD, 8));
            walledIn(world, at);
        }, f -> {
            hungryPlayer(context, f);
            context.forEachRemainingTick(() -> said[0] |= f.runtime.lifeNote(f.id).contains("cannot see into my store"));
        }, f -> chestAt(context).getStack(0).getCount() == 8 && said[0], false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void aBuildWalksRoundToItsStorage(TestContext context) {
        build(context, "OwnMason", () -> corner(context), false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void aBuildWithItsStorageWalledIn(TestContext context) {
        build(context, "OwnBlind", () -> walledIn(context.getWorld(), context.getAbsolutePos(TARGET)), true);
    }

    /** A one-block build of cobblestone it has only in its storage. */
    private void build(TestContext context, String name, Runnable walls, boolean shut) {
        var pad = new dev.kindred.core.construction.Blueprint("sight pad", "E-75a fixture", "Kindred", "CC0-1.0",
                java.util.List.of(new dev.kindred.core.construction.Blueprint.Block(new dev.kindred.core.construction.Pos(0, 0, 0),
                        dev.kindred.core.construction.BlockSpec.of("minecraft:cobblestone"))));
        BlockPos cell = context.getAbsolutePos(new BlockPos(2, 2, 6));
        left(context, name, true, (world, at) -> {
            stockedChest(world, at, new ItemStack(Items.COBBLESTONE, 4));
            walls.run();
        }, f -> context.assertTrue(f.runtime.startBuild(f.source, f.id, pad, cell, 0) == 1, "Build started"),
                f -> shut ? chestAt(context).getStack(0).getCount() == 4
                        : context.getWorld().getBlockState(cell).isOf(Blocks.COBBLESTONE), shut);
    }

    /**
     * Its storage walled in, then opened: what it holds is built meanwhile, the take is asked again once the chest has been
     * let be its while, and the build is finished from it.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 4500)
    public void aBuildResumesOnceItsStorageCanBeSeenAgain(TestContext context) {
        keptOpen(context, "OwnResume", true, false);
    }

    /** Never opened: after its one more look the build ends saying what it wants, and does not wait for ever. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 4500)
    public void aBuildWhoseStorageStaysWalledInEnds(TestContext context) {
        keptOpen(context, "OwnImmured", false, false);
    }

    /** With a goal given: while the build stands back the goal's steps run, and the build is then taken up and finished. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 7000)
    public void aGoalGoesOnWhileTheBuildStandsBack(TestContext context) {
        keptOpen(context, "OwnErrand", true, true);
    }

    /** With a goal given and the storage left walled: the goal's steps run meanwhile, and the build ends. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 7000)
    public void aGoalGoesOnAndTheWalledBuildEnds(TestContext context) {
        keptOpen(context, "OwnBarred", false, true);
    }

    private void keptOpen(TestContext context, String name, boolean opens, boolean goal) {
        var pad = new dev.kindred.core.construction.Blueprint("sight pad", "E-75a fixture", "Kindred", "CC0-1.0",
                java.util.List.of(new dev.kindred.core.construction.Blueprint.Block(new dev.kindred.core.construction.Pos(0, 0, 0),
                                dev.kindred.core.construction.BlockSpec.of("minecraft:dirt")),
                        new dev.kindred.core.construction.Blueprint.Block(new dev.kindred.core.construction.Pos(1, 0, 0),
                                dev.kindred.core.construction.BlockSpec.of("minecraft:bricks"))));
        BlockPos first = context.getAbsolutePos(new BlockPos(2, 2, 6));
        long[] from = {-1};
        boolean[] opened = {false};
        String[] last = {""};
        int[] tries = {0}; // The most give-ups on a sight of its storage.
        java.util.function.IntSupplier[] counter = {null}; // Read after the build ends too: the last give-up and the end can fall together.
        boolean[] said = {false};
        int[] waited = {0, 0}; // Ticks it waited on the set-aside, and of those with no task running.
        int[] longest = {0, 0}; // The stretch with no task now, and the longest, while it waited.
        var did = new java.util.LinkedHashSet<String>();
        boolean[] told = {false};
        run(context, false, name, true, (world, at) -> {
            stockedChest(world, at, new ItemStack(Items.BRICKS, 4)); // Nothing else gets it bricks: no cobblestone gathered on the way.
            // Bedrock, under it too: nothing it mines for its goal opens the chest for it, from a side or from below.
            for (var side : net.minecraft.util.math.Direction.values()) world.setBlockState(at.offset(side), Blocks.BEDROCK.getDefaultState());
            // Work for the goal: trunks to fell, iron and coal to mine.
            if (goal) {
                // Solid ground under the floor, so a hole it digs is a hole (F-25c4it): the floor had an empty layer one block high
                // under it, and dropped into, two holes could leave a gap no player walks through. Dirt: the approved patch is stone.
                for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) context.setBlockState(x, 0, z, Blocks.DIRT);
                context.assertTrue(!context.getBlockState(new BlockPos(3, -1, 3)).isAir(), "Nothing under the ground it was given");
                for (int x : new int[] {0, 1, 3}) for (int y = 2; y <= 4; y++) context.setBlockState(x, y, 0, Blocks.OAK_LOG);
                for (int x = 0; x <= 4; x += 2) context.setBlockState(x, 2, 1, Blocks.IRON_ORE);
                context.setBlockState(5, 2, 0, Blocks.COAL_ORE);
                context.setBlockState(6, 2, 0, Blocks.COAL_ORE);
            }
        }, f -> {
            f.player().getInventory().setStack(0, new ItemStack(Items.DIRT, 1));
            context.assertTrue(f.runtime.startBuild(f.source, f.id, pad, first, 0) == 1, "Build started");
            if (goal) context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
            context.forEachRemainingTick(() -> {
                String status = f.runtime.buildStatus(f.id).orElse("");
                if (counter[0] == null) counter[0] = f.runtime.storageGiveUps(f.id).orElse(null);
                if (counter[0] != null) tries[0] = Math.max(tries[0], counter[0].getAsInt());
                String line = f.runtime.lastSaid(f.id);
                said[0] |= line != null && line.contains("built but for 1 bricks");
                if (status.contains("waiting to see into its storage")) {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    waited[0]++;
                    if (java.util.Set.of("IDLE", "UNLOADED").contains(activity.phase())) {
                        waited[1]++;
                        longest[1] = Math.max(longest[1], ++longest[0]);
                    } else {
                        longest[0] = 0;
                        if (did.size() < 8) did.add(activity.work());
                    }
                } else if (waited[0] > 0 && !told[0]) {
                    told[0] = true;
                    KindredMod.LOGGER.info("{} WAITED {} ticks, {} of them with no task, {} the longest stretch; else: {}; then: {}", name, waited[0], waited[1], longest[1], did, status);
                }
            });
        }, f -> {
            var world = context.getWorld();
            var at = context.getAbsolutePos(TARGET);
            if (from[0] < 0) from[0] = context.getTick();
            String status = f.runtime.buildStatus(f.id).orElse("no build");
            if (!status.equals(last[0])) {
                last[0] = status;
                KindredMod.LOGGER.info("{} @{} opened={}: {}", name, context.getTick() - from[0], opened[0], status);
            }
            if (opens && !opened[0] && context.getTick() - from[0] >= 400) {
                opened[0] = true;
                for (var side : net.minecraft.util.math.Direction.values()) {
                    if (side != net.minecraft.util.math.Direction.DOWN) world.setBlockState(at.offset(side), Blocks.AIR.getDefaultState());
                }
            }
            // Ended: the build is gone from it. Walled in, only after the set-aside and one more look.
            boolean ended = f.runtime.buildStatus(f.id).isEmpty() && world.getBlockState(first).isOf(Blocks.DIRT);
            boolean whole = world.getBlockState(first.east()).isOf(Blocks.BRICKS);
            int kept = chestAt(context).getStack(0).getCount();
            context.assertTrue(!goal || longest[1] < 100, "Stood " + longest[1] + " ticks with no task");
            context.assertTrue(opens ? opened[0] && ended && whole && kept == 3 && context.getTick() - from[0] >= 2000 && tries[0] == 1
                    : ended && !whole && context.getTick() - from[0] >= 2000 && kept == 4 && tries[0] == 2 && said[0],
                    "Not over: " + status + " / tries " + tries[0] + ", said " + said[0] + " / " + f.runtime.lifeNote(f.id));
        });
    }

    // A step to a sight refused as it is sent out, every time: the block is set aside within the helper's six tries.

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void itsStepToAFurnaceRefusedItGivesItUp(TestContext context) {
        refused(context, "OwnRefusedFire", false, (world, at) -> {
            furnaceWithIngot(world, at);
            corner(context);
        }, f -> { }, f -> true);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void itsStepToItsBreadRefusedItSaysSoAndGoesOn(TestContext context) {
        boolean[] said = {false};
        refused(context, "OwnRefusedBread", true, (world, at) -> {
            stockedChest(world, at, new ItemStack(Items.BREAD, 8));
            corner(context);
        }, f -> {
            hungryPlayer(context, f);
            // Said early and soon said over: read every tick from the start.
            context.forEachRemainingTick(() -> said[0] |= f.runtime.lifeNote(f.id).contains("cannot see into my store"));
        }, f -> {
            return said[0]; // It goes on, and may well reach its bread from a side it can see it from.
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void aBuildsStepToItsStorageRefusedItGoesWithoutIt(TestContext context) {
        var pad = new dev.kindred.core.construction.Blueprint("sight pad", "E-75a fixture", "Kindred", "CC0-1.0",
                java.util.List.of(new dev.kindred.core.construction.Blueprint.Block(new dev.kindred.core.construction.Pos(0, 0, 0),
                        dev.kindred.core.construction.BlockSpec.of("minecraft:cobblestone"))));
        refused(context, "OwnRefusedMason", true, (world, at) -> {
            stockedChest(world, at, new ItemStack(Items.COBBLESTONE, 4));
            corner(context);
        }, f -> context.assertTrue(f.runtime.startBuild(f.source, f.id, pad, context.getAbsolutePos(new BlockPos(2, 2, 6)), 0) == 1, "Build started"),
                f -> true);
    }

    /** Left 500 ticks with every step to a sight refused: between one and six asked, and {@code done} holds. */
    private void refused(TestContext context, String name, boolean storage,
                         BiConsumer<net.minecraft.server.world.ServerWorld, BlockPos> place,
                         Consumer<NativePaidSkillsGameTests.Fixture> ask, java.util.function.Predicate<NativePaidSkillsGameTests.Fixture> done) {
        int[] walks = {0};
        long[] from = {-1};
        boolean[] held = {false};
        run(context, false, name, storage, place, f -> {
            f.runtime.refuseForTest = (id, args) -> {
                if (!id.equals(f.id) || !"0.5".equals(args.get("range"))) return false; // A step to a sight, no other.
                walks[0]++;
                return true;
            };
            ask.accept(f);
        }, f -> {
            if (from[0] < 0) from[0] = context.getTick();
            held[0] = done.test(f);
            context.assertTrue(context.getTick() - from[0] >= 500, "Watching: " + walks[0] + " walks");
            context.assertTrue(walks[0] >= 1 && walks[0] <= 6 && held[0], "Walks refused " + walks[0] + ", done " + held[0] + " / "
                    + f.runtime.lifeNote(f.id) + " / " + f.runtime.buildStatus(f.id).orElse(""));
        });
    }

    private static void furnaceWithIngot(net.minecraft.server.world.ServerWorld world, BlockPos at) {
        world.setBlockState(at, Blocks.FURNACE.getDefaultState());
        ((AbstractFurnaceBlockEntity) world.getBlockEntity(at)).setStack(2, new ItemStack(Items.IRON_INGOT, 1));
    }

    /**
     * Once {@code check} first holds, watched on for {@value #WATCH} ticks: it must hold at every one. No case ends at its
     * first good sign.
     */
    static net.minecraft.test.TimedTaskRunner watched(TestContext context, net.minecraft.test.TimedTaskRunner steps, Runnable check) {
        long[] since = {-1};
        String[] broke = {null};
        return steps.createAndAdd(check)
                .createAndAdd(() -> {
                    if (since[0] < 0) since[0] = context.getTick();
                    try {
                        check.run();
                    } catch (RuntimeException e) {
                        if (broke[0] == null) broke[0] = e.getMessage();
                    }
                    context.assertTrue(context.getTick() - since[0] >= WATCH, "Watching on");
                })
                .createAndAdd(() -> context.assertTrue(broke[0] == null, "Broke while watched: " + broke[0]));
    }

    /** A dig swings the arm and keeps the attack's charge down while it lasts; a placement swings it too. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 800)
    public void miningAndPlacingSwingTheArm(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var min = context.getAbsolutePos(new BlockPos(0, 0, 0));
        var max = context.getAbsolutePos(new BlockPos(7, 5, 7));
        BlockPos stone = context.getAbsolutePos(new BlockPos(5, 2, 3));
        BlockPos floor = context.getAbsolutePos(new BlockPos(3, 1, 5));
        boolean[] swung = {false, false};
        var steps = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Swinger"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.getWorld().setBlockState(stone, Blocks.STONE.getDefaultState());
                    f.player().getInventory().setStack(0, new ItemStack(Items.DIRT, 4));
                    f.runtime.nativePatch(f.source, f.id, min, max, "minecraft:stone");
                })
                .createAndAdd(() -> context.assertTrue(!f.runtime.nativeSetupStatus(Actor.console(), f.id).pending(), "Patch acknowledged"))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    f.runtime.holdAutonomyForTest(f.id, 2000);
                    context.assertTrue(f.runtime.nativeBreak(f.source, f.id, stone, false) == 1, "Break requested");
                })
                .createAndAdd(() -> {
                    swung[0] |= f.player().handSwinging && f.player().getAttackCooldownProgress(0.5f) < 0.5f;
                    context.assertTrue(context.getWorld().getBlockState(stone).isAir(), "Digging");
                })
                .createAndAdd(() -> context.assertTrue(swung[0], "Broke it with no swing of the arm"))
                .createAndAdd(() -> context.assertTrue(!f.player().handSwinging
                        && java.util.Set.of("IDLE", "UNLOADED").contains(f.runtime.nativeActivityStatus(Actor.console(), f.id).phase()), "The dig over"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_place",
                        Map.of("x", String.valueOf(floor.getX()), "y", String.valueOf(floor.getY()), "z", String.valueOf(floor.getZ()),
                                "side", "up", "slot", "0")) == 1, "Place requested / " + f.runtime.nativeLastResult(f.id)))
                .createAndAdd(() -> {
                    swung[1] |= f.player().handSwinging;
                    context.assertTrue(context.getWorld().getBlockState(floor.up()).isOf(Blocks.DIRT), "Placing / " + f.runtime.nativeLastResult(f.id));
                })
                .createAndAdd(() -> context.assertTrue(swung[1], "Placed with no swing of the arm"));
        watched(context, steps, () -> context.assertTrue(context.getWorld().getBlockState(stone).isAir()
                        && context.getWorld().getBlockState(floor.up()).isOf(Blocks.DIRT), "The dig or the placement undone"))
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private void atFurnace(TestContext context, String name, Runnable walls,
                           BiConsumer<NativePaidSkillsGameTests.Fixture, java.util.List<String>> check) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var campaign = new PortalRunCampaign();
        var asked = new java.util.ArrayList<String>();
        var min = context.getAbsolutePos(new BlockPos(0, 0, 0));
        var max = context.getAbsolutePos(new BlockPos(7, 5, 7));
        BlockPos at = context.getAbsolutePos(TARGET);
        boolean[] going = {false};
        long[] askedAt = {-100}; // A task asked shows in its phase only some ticks on: none asked again at once.
        var steps = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.getWorld().setBlockState(at, Blocks.FURNACE.getDefaultState());
                    ((AbstractFurnaceBlockEntity) context.getWorld().getBlockEntity(at)).setStack(2, new ItemStack(Items.IRON_INGOT, 1));
                    walls.run();
                    f.runtime.nativePatch(f.source, f.id, min, max, "minecraft:stone");
                })
                .createAndAdd(() -> context.assertTrue(!f.runtime.nativeSetupStatus(Actor.console(), f.id).pending(), "Patch acknowledged"))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    // Its own choices held off: only what the campaign asks is done.
                    f.runtime.holdAutonomyForTest(f.id, 2000);
                    going[0] = true;
                });
        watched(context, steps, () -> {
                    var furnace = (AbstractFurnaceBlockEntity) context.getWorld().getBlockEntity(at);
                    if (going[0] && !furnace.getStack(2).isEmpty() && context.getTick() - askedAt[0] >= 20
                            && java.util.Set.of("IDLE", "UNLOADED").contains(f.runtime.nativeActivityStatus(Actor.console(), f.id).phase())) {
                        var use = new PortalRunCampaign.Task("native_smelt", Map.of("x", String.valueOf(at.getX()),
                                "y", String.valueOf(at.getY()), "z", String.valueOf(at.getZ()), "action", "extract"), "Take smelted iron");
                        campaign.atWorkstation(f.player(), at, use).ifPresent(task -> {
                            askedAt[0] = context.getTick();
                            asked.add(task.skill() + " " + task.args());
                            f.runtime.nativeTaskForFixtures(f.source, f.id, task.skill(), task.args());
                        });
                    }
                    check.accept(f, asked);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private void furnace(TestContext context, boolean walled, String name) {
        run(context, walled, name, false,
                (world, at) -> {
                    world.setBlockState(at, Blocks.FURNACE.getDefaultState());
                    ((AbstractFurnaceBlockEntity) world.getBlockEntity(at)).setStack(2, new ItemStack(Items.IRON_INGOT, 1));
                },
                f -> context.assertTrue(f.runtime.nativeSmelt(f.source, f.id, context.getAbsolutePos(TARGET), "extract") == 1, "Extract requested"),
                f -> {
                    var furnace = (AbstractFurnaceBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(TARGET));
                    int held = f.player().getInventory().count(Items.IRON_INGOT);
                    context.assertTrue(walled ? held == 0 && furnace.getStack(2).getCount() == 1 : held == 1 && furnace.getStack(2).isEmpty(),
                            "Ingots held " + held + ", left " + furnace.getStack(2).getCount() + " / " + f.runtime.nativeLastResult(f.id));
                    if (walled) refused(context, f, "Furnace is out of sight");
                });
    }

    private void take(TestContext context, boolean walled, String name) {
        run(context, walled, name, true,
                (world, at) -> {
                    world.setBlockState(at, Blocks.CHEST.getDefaultState());
                    ((ChestBlockEntity) world.getBlockEntity(at)).setStack(0, new ItemStack(Items.COBBLESTONE, 3));
                },
                f -> context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_take",
                        Map.of("item", "minecraft:cobblestone", "count", "3")) == 1, "Take requested"),
                f -> {
                    int held = f.player().getInventory().count(Items.COBBLESTONE);
                    context.assertTrue(held == (walled ? 0 : 3), "Cobblestone held " + held + " / " + f.runtime.nativeLastResult(f.id));
                    if (walled) refused(context, f, "The storage is out of sight");
                });
    }

    private void sort(TestContext context, boolean walled, String name) {
        run(context, walled, name, true,
                (world, at) -> {
                    world.setBlockState(at, Blocks.CHEST.getDefaultState());
                    var chest = (ChestBlockEntity) world.getBlockEntity(at);
                    chest.setStack(5, new ItemStack(Items.COBBLESTONE, 10));
                    chest.setStack(9, new ItemStack(Items.COBBLESTONE, 10));
                },
                f -> {
                    BlockPos at = context.getAbsolutePos(TARGET);
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_organize_chest",
                            Map.of("x", String.valueOf(at.getX()), "y", String.valueOf(at.getY()), "z", String.valueOf(at.getZ()))) == 1, "Sort requested");
                },
                f -> {
                    var chest = (ChestBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(TARGET));
                    boolean untouched = chest.getStack(5).getCount() == 10 && chest.getStack(9).getCount() == 10;
                    context.assertTrue(untouched == walled, "Slots 5 and 9 hold " + chest.getStack(5).getCount() + " and "
                            + chest.getStack(9).getCount() + " / " + f.runtime.nativeLastResult(f.id));
                    if (walled) refused(context, f, "Chest is out of sight");
                });
    }

    /** The refusal says why, so that a caller can act on it. */
    private void refused(TestContext context, NativePaidSkillsGameTests.Fixture f, String reason) {
        var status = f.runtime.nativeActivityStatus(Actor.console(), f.id);
        context.assertTrue(status.work().contains(reason), "Said: " + status.work());
    }

    private void run(TestContext context, boolean walled, String name, boolean storage,
                     BiConsumer<net.minecraft.server.world.ServerWorld, BlockPos> place,
                     Consumer<NativePaidSkillsGameTests.Fixture> ask, Consumer<NativePaidSkillsGameTests.Fixture> check) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var min = context.getAbsolutePos(new BlockPos(0, 0, 0));
        var max = context.getAbsolutePos(new BlockPos(7, 5, 7));
        long[] asked = {0};
        var steps = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    place.accept(context.getWorld(), context.getAbsolutePos(TARGET));
                    if (walled) {
                        for (int z = 0; z <= 7; z++) for (int y = 2; y <= 5; y++) context.setBlockState(5, y, z, Blocks.STONE);
                    }
                    f.runtime.nativePatch(f.source, f.id, min, max, "minecraft:stone");
                })
                .createAndAdd(() -> context.assertTrue(!f.runtime.nativeSetupStatus(Actor.console(), f.id).pending(), "Patch acknowledged"));
        if (storage) {
            steps.createAndAdd(() -> context.assertTrue(f.runtime.nativeStorage(f.source, f.id, context.getAbsolutePos(TARGET)) == 1, "Storage given"))
                    .createAndAdd(() -> context.assertTrue(!f.runtime.nativeSetupStatus(Actor.console(), f.id).pending(), "Storage acknowledged"));
        }
        steps = steps.createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    ask.accept(f);
                    // But for the case that watches its own choices, only what is asked here is done.
                    if (!name.startsWith("Own")) f.runtime.holdAutonomyForTest(f.id, 2000);
                    asked[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - asked[0] >= SETTLE, "Settling"));
        watched(context, steps, () -> check.accept(f))
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
