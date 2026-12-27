package dev.kindred.fabric;

import dev.kindred.core.construction.Houses;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * In plain terms: a player with its cabin standing and nothing more to build yet sees a pair of cows nearby, holds wheat
 * and wood, and starts a ranch of its own: it picks flat ground by its cabin, builds the pen from its own wood, leads the
 * pair in, breeds them, and remembers the ranch as done.
 *
 * Technical: M-01a, the ranch chosen by the player itself. Staged, as the fixture says: the ground laid; the cabin's
 * blocks set and recorded as the player's own complete cabin; its stone tools, logs and wheat given, as though earned;
 * two cows put in sight. Nothing tells it to ranch: the bases' leave is on, as an operator gives it.
 */
public final class NativeOwnRanchGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanch", tickLimit = 9000)
    public void withItsCabinStandingItKeepsAPairOfCowsItHasSeen(TestContext context) {
        ownRanch(context, false);
    }

    /**
     * As the first, staged (F-22c109) as on train 2's CI (`562601a3`, job 156205376039), where three wheat were fed: the first
     * tick it is breeding the pair with one of them fed (seven wheat held), the other, unfed, set once just outside the shut
     * gate (a move). On CI one cow was fed, the other was led in again, and both were fed after: the first one's feed spent.
     * Held: the same as the first, two wheat fed in all.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchRefetch", tickLimit = 9000)
    public void itsSecondCowOutAsItBreedsTheFirstFedIsNotFedAgain(TestContext context) {
        ownRanch(context, true);
    }

    private static void ownRanch(TestContext context, boolean refetch) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 8500);
        BlockPos o = NativeBaseGameTests.origin(context);
        BlockPos[] trunks = {o.add(34, 7, 10), o.add(34, 7, 22)};
        BlockPos home = o.add(16, 7, 16);
        BlockPos cabinAt = home.add(-3, 0, -3);
        java.util.UUID[] cows = new java.util.UUID[2];
        long[] doneAt = {-1};
        // The check of the pen last logged while it had not passed (F-22c109), and when: see below.
        String[] lastShort = {null};
        long[] lastShortAt = {-1};
        // F-22c109: the unfed cow set outside the shut gate as it breeds with the other fed (null until then).
        String[] outAsBred = {null};
        // F-22c109: each wheat it feeds, against the pair's love: the wheat held last tick, each cow's love last tick and how
        // often it has come into love; a wheat gone with no cow come newly into love is a wrong feed.
        int[] lastWheat = {-1}, wrongFeeds = {0}, feeds = {0}, refeeds = {0};
        java.util.Map<java.util.UUID, Boolean> wasInLove = new java.util.HashMap<>();
        java.util.Map<java.util.UUID, Integer> loves = new java.util.HashMap<>();
        // Every task it ends says where it came from (M-01): its label, or the routine that proposed it.
        var unlabelled = new java.util.ArrayList<String>();
        int[] ended = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    f.runtime.observeRun(new RunObserver() {
                        @Override public void ended(String player, String skill, String state, String label) {
                            ended[0]++;
                            if (label == null || label.isEmpty()) unlabelled.add(skill + " " + state);
                        }
                    });
                    f.runtime.createNative(f.source, "Drover");
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeBaseGameTests.ground(context, trunks);
                    walled(context);
                    world.setTimeOfDay(1000);
                    // Staged: its cabin standing, block for block on the first plan in oak.
                    var cabin = Houses.of(Houses.Stage.CABIN, "oak", "cobblestone");
                    for (var b : cabin.placed(BuildRunner.pos(cabinAt), 0)) {
                        try {
                            world.setBlockState(BuildRunner.blockPos(b.at()),
                                    BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), b.spec().toString(), false).blockState());
                        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failure) {
                            throw new RuntimeException(failure);
                        }
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    // Stone tools (so a house waits for iron), fourteen logs and eight wheat, as though cut and grown.
                    ItemStack[] held = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_AXE), new ItemStack(Items.OAK_LOG, 14),
                            new ItemStack(Items.WHEAT, 8), new ItemStack(Items.BREAD, 16)};
                    for (int slot = 0; slot < held.length; slot++) inventory.setStack(slot, held[slot]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos stand = home.add(8, 0, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    // Staged: a pair of cows in sight, east of its cabin.
                    BlockPos rel = home.add(12, 0, 4).subtract(context.getAbsolutePos(BlockPos.ORIGIN));
                    cows[0] = context.spawnEntity(EntityType.COW, rel).getUuid();
                    cows[1] = context.spawnEntity(EntityType.COW, rel.add(1, 0, 2)).getUuid();
                })
                .createAndAdd(lookRound(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    f.runtime.fixBaseStyle(f.id, dev.kindred.core.construction.BuildStyle.CLASSIC);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.stageBaseForTest(f.id,
                        new PlayerMemoryStore.Base("cabin", "minecraft:overworld", cabinAt.getX(), cabinAt.getY(), cabinAt.getZ(), true)), "Its cabin recorded"))
                .createAndAdd(() -> context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on"))
                .createAndAdd(() -> {
                    var pen = f.runtime.ownRanch(f.id);
                    context.assertTrue(pen.isPresent() && pen.get().kind().equals("COW") && f.runtime.ranchStatus(f.id).isPresent(),
                            "A cow ranch of its own begun: " + pen + " / " + f.runtime.ranchNote(f.id) + " / " + f.runtime.baseNote(f.id));
                    // By its cabin: the pen's middle within a site's reach of the cabin's middle.
                    var p = pen.get();
                    context.assertTrue(Math.abs(p.x() + 3 - (cabinAt.getX() + 3)) <= 24 && Math.abs(p.z() + 3 - (cabinAt.getZ() + 3)) <= 24,
                            "By its cabin: " + p);
                })
                .createAndAdd(() -> {
                    var pen = f.runtime.ownRanch(f.id).orElseThrow();
                    // Each wheat fed watched (F-22c109): a wheat gone must have brought a cow of the pair newly into love; one that
                    // comes into love again (its love run out before its mate was back) is a re-feed, logged, not wrong.
                    {
                        var w = context.getWorld();
                        int wheat = held(f, Items.WHEAT), cameIn = 0;
                        for (var cow : w.getEntitiesByClass(CowEntity.class, new Box(new BlockPos(pen.x(), pen.y(), pen.z())).expand(48),
                                c -> c.getUuid().equals(cows[0]) || c.getUuid().equals(cows[1]))) {
                            boolean now = cow.isInLove();
                            if (now && !wasInLove.getOrDefault(cow.getUuid(), false)) {
                                cameIn++;
                                int n = loves.merge(cow.getUuid(), 1, Integer::sum);
                                if (n > 1) refeeds[0]++;
                            }
                            wasInLove.put(cow.getUuid(), now);
                        }
                        if (lastWheat[0] >= 0 && wheat < lastWheat[0]) {
                            int spent = lastWheat[0] - wheat;
                            feeds[0] += spent;
                            if (spent > cameIn) {
                                wrongFeeds[0] += spent - cameIn;
                                KindredMod.LOGGER.info("Own ranch: a wheat fed with no cow come newly into love, tick {}", w.getTime());
                            }
                        }
                        lastWheat[0] = wheat;
                    }
                    // Staged (F-22c109): the first tick it is breeding with one wheat fed and the gate shut, the pair's unfed cow set
                    // once just outside the gate, so that it is led in again with the other fed.
                    var world = context.getWorld();
                    BlockPos post = new BlockPos(pen.x(), pen.y(), pen.z());
                    BlockPos gate = post.add(3, 0, 6);
                    if (refetch && outAsBred[0] == null && f.runtime.ranchStatus(f.id).orElse("").contains("breeding")
                            && held(f, Items.WHEAT) == 7 && world.getBlockState(gate).isOf(Blocks.OAK_FENCE_GATE)
                            && !world.getBlockState(gate).get(net.minecraft.block.FenceGateBlock.OPEN)) {
                        for (var cow : world.getEntitiesByClass(CowEntity.class, new Box(post).expand(8),
                                c -> (c.getUuid().equals(cows[0]) || c.getUuid().equals(cows[1])) && !c.isInLove())) {
                            cow.refreshPositionAndAngles(gate.getX() + 0.5, gate.getY(), gate.getZ() + 1.5, 0, 0);
                            cow.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                            outAsBred[0] = "cow " + cow.getUuidAsString().substring(0, 8) + " at " + cow.getBlockPos().subtract(post).toShortString()
                                    + " from the pen's post, tick " + world.getTime();
                            KindredMod.LOGGER.info("Own ranch: STAGED (F-22c109), the unfed cow set outside the shut gate as it breeds, {}", outAsBred[0]);
                            break;
                        }
                    }
                    context.assertTrue(pen.complete() && f.runtime.ranchStatus(f.id).isEmpty(), "Ranch run: " + f.runtime.ranchStatus(f.id).orElse("")
                            + " / " + f.runtime.buildStatus(f.id).orElse(""));
                    doneAt[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var pen = f.runtime.ownRanch(f.id).orElseThrow();
                    BlockPos post = new BlockPos(pen.x(), pen.y(), pen.z());
                    int fences = 0;
                    for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
                        if (x != 0 && x != 6 && z != 0 && z != 6) continue;
                        if (world.getBlockState(post.add(x, 0, z)).isOf(Blocks.OAK_FENCE)) fences++;
                    }
                    context.assertTrue(fences == 23 && world.getBlockState(post.add(3, 0, 6)).isOf(Blocks.OAK_FENCE_GATE), "Its pen built: " + fences + " fences");
                    var penned = world.getEntitiesByClass(CowEntity.class, new Box(post).expand(8),
                            c -> c.getBlockX() > post.getX() && c.getBlockX() < post.getX() + 6 && c.getBlockZ() > post.getZ() && c.getBlockZ() < post.getZ() + 6);
                    long adults = penned.stream().filter(c -> !c.isBaby()).count(), calves = penned.stream().filter(CowEntity::isBaby).count();
                    KindredMod.LOGGER.info("Own ranch: {} at {}, {}, {}; {} fences; {} cows and {} calves penned", pen.kind(), pen.x(), pen.y(), pen.z(),
                            fences, adults, calves);
                    var where = new StringBuilder();
                    for (var cow : world.getEntitiesByClass(CowEntity.class, new Box(post).expand(48), c -> true)) {
                        where.append(cow.getUuid().equals(cows[0]) || cow.getUuid().equals(cows[1]) ? "pair " : "other ").append(cow.getBlockPos().subtract(post).toShortString())
                                .append(cow.isBaby() ? " young" : "").append(cow.isInLove() ? " in love" : "").append("; ");
                    }
                    // Diagnostic (F-22c109): CI saw 30 s of "2 cows and 0 calves penned" after a calf was born in the pen, then
                    // a second breeding, and the run failed on the wheat, the cows' places lost with the earlier message
                    // (main run 44855124187). Each new count short of the pair and a calf is logged with where every cow
                    // stands, and again every ten seconds while it lasts.
                    long now = world.getTime();
                    if (!(adults == 2 && calves == 1)) {
                        String counts = adults + " cows, " + calves + " calves, " + held(f, Items.WHEAT) + " wheat";
                        if (!counts.equals(lastShort[0]) || now - lastShortAt[0] >= 200) {
                            lastShort[0] = counts;
                            lastShortAt[0] = now;
                            KindredMod.LOGGER.info("Own ranch not yet as it should be, {} ticks after its run: {}; the gate {}; cows from the pen's post: {}",
                                    now - doneAt[0], counts, world.getBlockState(post.add(3, 0, 6)).get(net.minecraft.block.FenceGateBlock.OPEN) ? "open" : "shut", where);
                        }
                    }
                    context.assertTrue(adults == 2 && calves == 1, "The pair penned and a calf: " + adults + " and " + calves + "; cows from the pen's post: " + where);
                    if (refetch) context.assertTrue(outAsBred[0] != null, "Staged: the unfed cow outside the shut gate as it bred");
                    // Every wheat fed brought a cow of the pair newly into love, and a calf was born (above): not "two wheat",
                    // which assumed a cow's love never runs out before its mate is back. On train 2's CI (job 156205376039) one
                    // cow's love ran out while the other was led in again, and it was rightly fed a second time (F-22c109).
                    KindredMod.LOGGER.info("Own ranch: {} wheat fed ({} held), {} re-fed after its love ran out, {} with no cow come into love",
                            feeds[0], held(f, Items.WHEAT), refeeds[0], wrongFeeds[0]);
                    context.assertTrue(wrongFeeds[0] == 0 && feeds[0] >= 2 && feeds[0] == 8 - held(f, Items.WHEAT),
                            "Each wheat fed to a cow not in love: " + feeds[0] + " fed, " + wrongFeeds[0] + " with no cow come into love, "
                                    + refeeds[0] + " re-fed; " + held(f, Items.WHEAT) + " held");
                })
                // Ten seconds on, no second ranch begun.
                .createAndAdd(() -> {
                    context.assertTrue(context.getWorld().getTime() - doneAt[0] >= 200, "Ten seconds on");
                    context.assertTrue(f.runtime.ranchStatus(f.id).isEmpty(), "Not begun twice: " + f.runtime.ranchStatus(f.id).orElse(""));
                    KindredMod.LOGGER.info("Own ranch: {} tasks ended, {} with no label or routine: {}", ended[0], unlabelled.size(), unlabelled);
                    context.assertTrue(ended[0] > 0 && unlabelled.isEmpty(), "Every task it ended says where it came from: " + unlabelled.size() + " of " + ended[0]
                            + " did not: " + unlabelled.subList(0, Math.min(8, unlabelled.size())));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * Its food earned in play (M-01a): a pair of chickens in sight and no seeds at all, grass about. It breaks the grass
     * for seeds, as players do, then keeps the chickens: the pen built, the pair led in and bred with the seeds it
     * earned. Staged as the cow fixture is, with no seeds given and grass set about the field.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchSeeds", tickLimit = 12000)
    public void withNoSeedsItEarnsThemFromTheGrassThenKeepsAPairOfChickens(TestContext context) {
        seedRanch(context, Grass.AS_IT_FALLS);
    }

    /**
     * STAGED (F-22c195), as six of CI's shards had it: the grass gives two seeds, then none till the fortieth tuft. It looks on, to its ninety-six
     * breaks if it must, and begins its pen with four in hand: the pair's two, and two to bring one back with. Main gave up after some thirty.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchSeedsLate", tickLimit = 12000)
    public void withTwoSeedsFromThirtyTuftsItLooksOnForTheTwoToBringOneBackWith(TestContext context) {
        seedRanch(context, Grass.LATE);
    }

    /** STAGED (F-22c195): eight tufts of grass, two seeds in them. No more to be had, it breeds the pair with the two all the same. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchSeedsFew", tickLimit = 12000)
    public void withNoMoreGrassThanGaveTwoSeedsItBreedsThePairAllTheSame(TestContext context) {
        seedRanch(context, Grass.FEW);
    }

    /** STAGED (F-22c195): the first tuft it goes to break is refused each time, before the break begins. Three tries, and it goes on to the next. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchSeedsRefused", tickLimit = 12000)
    public void aTuftRefusedEachTimeIsPassedOverAfterThreeTries(TestContext context) {
        seedRanch(context, Grass.REFUSED);
    }

    /** How the grass about the chickens' field gives its seeds: as it falls, or staged, by how many tufts it has broken when each seed drops. */
    private enum Grass {
        AS_IT_FALLS(), LATE(5, 10, 40, 45), FEW(3, 6), REFUSED(3, 5, 7, 9);

        final int[] at;

        Grass(int... at) { this.at = at; }
    }

    private static void seedRanch(TestContext context, Grass grass) {
        int[] broke = {0}, given = {0}, refused = {0}, begunWith = {-1};
        String[] first = {null};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 11500);
        BlockPos o = NativeBaseGameTests.origin(context);
        BlockPos[] trunks = {o.add(34, 7, 10), o.add(34, 7, 22)};
        BlockPos home = o.add(16, 7, 16);
        BlockPos cabinAt = home.add(-3, 0, -3);
        boolean[] seeding = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    f.runtime.observeRun(new RunObserver() {
                        @Override public void ended(String player, String skill, String state, String label) {
                            if ("native_break".equals(skill) && "COMPLETED".equals(state) && "Break grass for seeds".equals(label)) broke[0]++;
                        }
                    });
                    if (grass == Grass.REFUSED) f.runtime.refusedForTest = (skill, args) -> {
                        if (!"native_break".equals(skill)) return false;
                        String tuft = args.get("x") + " " + args.get("y") + " " + args.get("z");
                        if (first[0] == null) first[0] = tuft;
                        if (!first[0].equals(tuft)) return false;
                        refused[0]++;
                        return true;
                    };
                    f.runtime.createNative(f.source, "Henwife");
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeBaseGameTests.ground(context, trunks);
                    walled(context);
                    world.setTimeOfDay(1000);
                    var cabin = Houses.of(Houses.Stage.CABIN, "oak", "cobblestone");
                    for (var b : cabin.placed(BuildRunner.pos(cabinAt), 0)) {
                        try {
                            world.setBlockState(BuildRunner.blockPos(b.at()),
                                    BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), b.spec().toString(), false).blockState());
                        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failure) {
                            throw new RuntimeException(failure);
                        }
                    }
                    // Staged: tufts of grass about the field east and south of the cabin, as grass grows on a plain.
                    for (int x = 6; x <= 14; x++) for (int z = -6; z <= 10; z++) {
                        if ((x + z) % 2 != 0) continue;
                        if (grass == Grass.FEW && (x > 9 || z < -1 || z > 2)) continue;
                        BlockPos at = home.add(x, 0, z);
                        if (world.getBlockState(at.down()).isOf(Blocks.GRASS_BLOCK) && world.getBlockState(at).isAir()) {
                            world.setBlockState(at, Blocks.SHORT_GRASS.getDefaultState());
                        }
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    // Stone tools, fourteen logs and no seeds at all.
                    ItemStack[] held = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_AXE), new ItemStack(Items.OAK_LOG, 14),
                            new ItemStack(Items.BREAD, 16)};
                    for (int slot = 0; slot < held.length; slot++) inventory.setStack(slot, held[slot]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos stand = home.add(8, 0, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    BlockPos rel = home.add(12, 0, 4).subtract(context.getAbsolutePos(BlockPos.ORIGIN));
                    context.spawnEntity(EntityType.CHICKEN, rel);
                    context.spawnEntity(EntityType.CHICKEN, rel.add(1, 0, 2));
                })
                .createAndAdd(lookRound(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    f.runtime.fixBaseStyle(f.id, dev.kindred.core.construction.BuildStyle.CLASSIC);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.stageBaseForTest(f.id,
                        new PlayerMemoryStore.Base("cabin", "minecraft:overworld", cabinAt.getX(), cabinAt.getY(), cabinAt.getZ(), true)), "Its cabin recorded"))
                .createAndAdd(() -> context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on"))
                .createAndAdd(() -> {
                    if (f.runtime.ranchNote(f.id).contains("seeds first")) seeding[0] = true;
                    if (grass != Grass.AS_IT_FALLS) seedsAsStaged(context, f, home, grass, broke[0], given);
                    var pen = f.runtime.ownRanch(f.id);
                    context.assertTrue(pen.isPresent() && pen.get().kind().equals("CHICKEN"),
                            "A chicken ranch of its own begun: " + pen + " / " + f.runtime.ranchNote(f.id) + " / " + f.runtime.baseNote(f.id)
                                    + " / seeds " + (f.player() == null ? "-" : f.player().getInventory().count(Items.WHEAT_SEEDS)));
                    context.assertTrue(seeding[0], "Seeds earned first, from the grass: " + f.runtime.ranchNote(f.id));
                    begunWith[0] = held(f, Items.WHEAT_SEEDS);
                    KindredMod.LOGGER.info("Own ranch, grass {}: begun with {} seeds after {} tufts broken, {} given; its first tuft refused {} times",
                            grass, begunWith[0], broke[0], given[0], refused[0]);
                })
                .createAndAdd(() -> {
                    if (grass == Grass.LATE || grass == Grass.REFUSED) {
                        if (begunWith[0] < 4) throw new net.minecraft.test.GameTestException("Begun with four seeds in hand, two to bring one back with: " + begunWith[0]
                                + " after " + broke[0] + " tufts broken");
                        context.assertTrue(grass != Grass.REFUSED || refused[0] == 3, "Its first tuft refused three times, then passed over: " + refused[0]);
                    }
                    context.assertTrue(grass != Grass.FEW || begunWith[0] == 2, "Staged: begun with the two seeds there were: " + begunWith[0]);
                })
                .createAndAdd(() -> {
                    // What these two ask is settled as the pen begins.
                    if (grass == Grass.LATE || grass == Grass.REFUSED) return;
                    var pen = f.runtime.ownRanch(f.id).orElseThrow();
                    context.assertTrue(pen.complete() && f.runtime.ranchStatus(f.id).isEmpty(), "Ranch run: " + f.runtime.ranchStatus(f.id).orElse(""));
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var pen = f.runtime.ownRanch(f.id).orElseThrow();
                    BlockPos post = new BlockPos(pen.x(), pen.y(), pen.z());
                    var penned = world.getEntitiesByClass(ChickenEntity.class, new Box(post).expand(8),
                            c -> c.getBlockX() > post.getX() && c.getBlockX() < post.getX() + 6 && c.getBlockZ() > post.getZ() && c.getBlockZ() < post.getZ() + 6);
                    long adults = penned.stream().filter(c -> !c.isBaby()).count(), chicks = penned.stream().filter(ChickenEntity::isBaby).count();
                    KindredMod.LOGGER.info("Own ranch with earned seeds: {} chickens and {} chicks penned; {} seeds left", adults, chicks,
                            held(f, Items.WHEAT_SEEDS));
                    if (grass == Grass.LATE || grass == Grass.REFUSED) {
                        f.runtime.stop();
                        return;
                    }
                    if (grass == Grass.FEW) {
                        // With none left to bring one back with, one may be out: what's asked is that it bred them.
                        long young = world.getEntitiesByClass(ChickenEntity.class, new Box(post).expand(16), ChickenEntity::isBaby).size();
                        context.assertTrue(young == 1, "The pair bred with the two seeds there were: " + young + " chicks; " + fromPost(world, ChickenEntity.class, pen));
                        f.runtime.stop();
                        return;
                    }
                    // Bred with two seeds, and it was given none: the seeds were earned.
                    context.assertTrue(adults == 2 && chicks == 1, "The pair penned and a chick: " + adults + " and " + chicks + "; "
                            + fromPost(world, ChickenEntity.class, pen));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The grass's own seeds taken away as they drop, and one put at the player's feet as each of the staging's tufts is broken. */
    private static void seedsAsStaged(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos home, Grass grass, int broke, int[] given) {
        var world = context.getWorld();
        for (var drop : world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new Box(home).expand(24), e -> e.getStack().isOf(Items.WHEAT_SEEDS)
                && !e.getCommandTags().contains("staged"))) drop.discard();
        while (given[0] < grass.at.length && broke >= grass.at[given[0]]) {
            var player = f.player();
            var seed = new net.minecraft.entity.ItemEntity(world, player.getX(), player.getY(), player.getZ(), new ItemStack(Items.WHEAT_SEEDS));
            seed.addCommandTag("staged");
            world.spawnEntity(seed);
            given[0]++;
        }
    }

    /**
     * Its crafting table never set down in its own pen (F-22c91): the chicken ranch as above, with Henwife set at the middle
     * of its pen's site as it turns to the pen's gate, so that the table it sets down for the gate's craft goes down within
     * reach of the pen's middle. Set inside, the table was a step a penned chicken hopped onto and over the fence by; the
     * pair were found outside the shut pen (1 run in 6 of the class on main). Staged: the player's position at that moment
     * only; nothing is given.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchTable", tickLimit = 12000)
    public void itsCraftingTableIsNeverSetDownInItsOwnPen(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 11500);
        BlockPos o = NativeBaseGameTests.origin(context);
        BlockPos[] trunks = {o.add(34, 7, 10), o.add(34, 7, 22)};
        BlockPos home = o.add(16, 7, 16);
        BlockPos cabinAt = home.add(-3, 0, -3);
        boolean[] moved = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Henwife"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeBaseGameTests.ground(context, trunks);
                    walled(context);
                    world.setTimeOfDay(1000);
                    var cabin = Houses.of(Houses.Stage.CABIN, "oak", "cobblestone");
                    for (var b : cabin.placed(BuildRunner.pos(cabinAt), 0)) {
                        try {
                            world.setBlockState(BuildRunner.blockPos(b.at()),
                                    BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), b.spec().toString(), false).blockState());
                        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failure) {
                            throw new RuntimeException(failure);
                        }
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    // Stone tools, fourteen logs and seeds enough: no table near, none held.
                    ItemStack[] held = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_AXE), new ItemStack(Items.OAK_LOG, 14),
                            new ItemStack(Items.BREAD, 16), new ItemStack(Items.WHEAT_SEEDS, 4)};
                    for (int slot = 0; slot < held.length; slot++) inventory.setStack(slot, held[slot]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos stand = home.add(8, 0, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    BlockPos rel = home.add(12, 0, 4).subtract(context.getAbsolutePos(BlockPos.ORIGIN));
                    context.spawnEntity(EntityType.CHICKEN, rel);
                    context.spawnEntity(EntityType.CHICKEN, rel.add(1, 0, 2));
                })
                .createAndAdd(lookRound(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    f.runtime.fixBaseStyle(f.id, dev.kindred.core.construction.BuildStyle.CLASSIC);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.stageBaseForTest(f.id,
                        new PlayerMemoryStore.Base("cabin", "minecraft:overworld", cabinAt.getX(), cabinAt.getY(), cabinAt.getZ(), true)), "Its cabin recorded"))
                .createAndAdd(() -> context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on"))
                .createAndAdd(() -> {
                    // Staged: the moment the ranch turns to its gate, Henwife at the middle of its pen's site.
                    var pen = f.runtime.ownRanch(f.id);
                    String status = f.runtime.ranchStatus(f.id).orElse("");
                    context.assertTrue(pen.isPresent() && status.contains("pen's gate"), "Turned to the pen's gate: " + status + " / " + pen);
                    BlockPos middle = new BlockPos(pen.get().x() + 3, pen.get().y(), pen.get().z() + 3);
                    f.player().refreshPositionAndAngles(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0, 0);
                    moved[0] = true;
                })
                .createAndAdd(() -> {
                    var pen = f.runtime.ownRanch(f.id).orElseThrow();
                    context.assertTrue(pen.complete() && f.runtime.ranchStatus(f.id).isEmpty(), "Ranch run: " + f.runtime.ranchStatus(f.id).orElse(""));
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var pen = f.runtime.ownRanch(f.id).orElseThrow();
                    BlockPos post = new BlockPos(pen.x(), pen.y(), pen.z());
                    var tables = new StringBuilder();
                    // In the pen, at its fence a block round, or in the gate's approach two out.
                    for (int x = -1; x <= 7; x++) for (int z = -1; z <= 8; z++) for (int y = -1; y <= 1; y++) {
                        if (z == 8 && (x < 2 || x > 4)) continue;
                        if (world.getBlockState(post.add(x, y, z)).isOf(Blocks.CRAFTING_TABLE)) tables.append(' ').append(new BlockPos(x, y, z).toShortString()).append(';');
                    }
                    context.assertTrue(moved[0] && tables.isEmpty(), "No crafting table in or at its own pen; from the post:" + tables);
                    var penned = world.getEntitiesByClass(ChickenEntity.class, new Box(post).expand(8),
                            c -> c.getBlockX() > post.getX() && c.getBlockX() < post.getX() + 6 && c.getBlockZ() > post.getZ() && c.getBlockZ() < post.getZ() + 6);
                    long adults = penned.stream().filter(c -> !c.isBaby()).count(), chicks = penned.stream().filter(ChickenEntity::isBaby).count();
                    context.assertTrue(adults == 2 && chicks == 1, "The pair penned and a chick: " + adults + " and " + chicks + "; "
                            + fromPost(world, ChickenEntity.class, pen));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * The cows' wheat grown (M-01a): a pair of cows in sight and no wheat, seeds or hoe; grass about and logs held. It
     * sites a wheat plot by its cabin, makes a wooden hoe, tills, breaks grass for seeds, sows, and leaves the plot to
     * grow; ripe, it harvests it and sows again, then keeps the cows, bred with the wheat it grew. Staged as the cow
     * fixture is, with no wheat or seeds given, grass set about the field, and the wheat ripened by the fixture once
     * sown, as days passing ripen it.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchWheat", tickLimit = 16000)
    public void withNoWheatItGrowsItThenKeepsAPairOfCows(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 15500);
        BlockPos o = NativeBaseGameTests.origin(context);
        BlockPos[] trunks = {o.add(34, 7, 10), o.add(34, 7, 22)};
        BlockPos home = o.add(16, 7, 16);
        BlockPos cabinAt = home.add(-3, 0, -3);
        boolean[] ripened = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Granger"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeBaseGameTests.ground(context, trunks);
                    walled(context);
                    world.setTimeOfDay(1000);
                    var cabin = Houses.of(Houses.Stage.CABIN, "oak", "cobblestone");
                    for (var b : cabin.placed(BuildRunner.pos(cabinAt), 0)) {
                        try {
                            world.setBlockState(BuildRunner.blockPos(b.at()),
                                    BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), b.spec().toString(), false).blockState());
                        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failure) {
                            throw new RuntimeException(failure);
                        }
                    }
                    // Staged: tufts of grass about the field east and south of the cabin.
                    for (int x = 6; x <= 14; x++) for (int z = -6; z <= 10; z++) {
                        if ((x + z) % 2 != 0) continue;
                        BlockPos at = home.add(x, 0, z);
                        if (world.getBlockState(at.down()).isOf(Blocks.GRASS_BLOCK) && world.getBlockState(at).isAir()) {
                            world.setBlockState(at, Blocks.SHORT_GRASS.getDefaultState());
                        }
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    // Stone tools, eighteen logs (a hoe, a table, the pen); no wheat, seeds or hoe.
                    ItemStack[] held = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_AXE), new ItemStack(Items.OAK_LOG, 18),
                            new ItemStack(Items.BREAD, 16)};
                    for (int slot = 0; slot < held.length; slot++) inventory.setStack(slot, held[slot]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos stand = home.add(8, 0, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    BlockPos rel = home.add(12, 0, 4).subtract(context.getAbsolutePos(BlockPos.ORIGIN));
                    context.spawnEntity(EntityType.COW, rel);
                    context.spawnEntity(EntityType.COW, rel.add(1, 0, 2));
                })
                .createAndAdd(lookRound(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    f.runtime.fixBaseStyle(f.id, dev.kindred.core.construction.BuildStyle.CLASSIC);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.stageBaseForTest(f.id,
                        new PlayerMemoryStore.Base("cabin", "minecraft:overworld", cabinAt.getX(), cabinAt.getY(), cabinAt.getZ(), true)), "Its cabin recorded"))
                .createAndAdd(() -> context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on"))
                // Its plot sited, tilled and sown with seeds it broke from the grass, with a hoe it made.
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var plot = f.runtime.plot(f.id);
                    int sown = 0;
                    if (plot.isPresent()) {
                        BlockPos corner = new BlockPos(plot.get().x(), plot.get().y(), plot.get().z());
                        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
                            BlockPos at = corner.add(dx, 0, dz);
                            if (world.getBlockState(at).isOf(Blocks.FARMLAND) && world.getBlockState(at.up()).isOf(Blocks.WHEAT)) sown++;
                        }
                    }
                    StringBuilder cells = new StringBuilder();
                    if (plot.isPresent()) {
                        BlockPos corner = new BlockPos(plot.get().x(), plot.get().y(), plot.get().z());
                        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
                            BlockPos at = corner.add(dx, 0, dz);
                            cells.append(dx).append(',').append(dz).append(' ').append(world.getBlockState(at).getBlock().getTranslationKey().replace("block.minecraft.", ""))
                                    .append(" under ").append(world.getBlockState(at.up()).getBlock().getTranslationKey().replace("block.minecraft.", "")).append("; ");
                        }
                    }
                    context.assertTrue(sown == 4, "Its plot sown: " + plot + ", " + sown + " of 4 (" + cells + ") / " + f.runtime.ranchNote(f.id) + " / "
                            + (f.player() == null ? "-" : "hoe " + f.player().getInventory().count(Items.WOODEN_HOE) + ", seeds " + f.player().getInventory().count(Items.WHEAT_SEEDS)
                            + ", planks " + f.player().getInventory().count(Items.OAK_PLANKS) + ", sticks " + f.player().getInventory().count(Items.STICK)
                            + ", tables held " + f.player().getInventory().count(Items.CRAFTING_TABLE) + ", tables about " + tablesAbout(world, f.player().getBlockPos())
                            + " at " + f.player().getBlockPos().toShortString()));
                    context.assertTrue(f.runtime.ownRanch(f.id).isEmpty(), "No ranch before the wheat: " + f.runtime.ownRanch(f.id));
                })
                .createAndAdd(() -> {
                    // Staged: days pass, and the wheat ripens.
                    var world = context.getWorld();
                    var plot = f.runtime.plot(f.id).orElseThrow();
                    BlockPos corner = new BlockPos(plot.x(), plot.y(), plot.z());
                    for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
                        BlockPos crop = corner.add(dx, 1, dz);
                        if (world.getBlockState(crop).isOf(Blocks.WHEAT)) world.setBlockState(crop, ((net.minecraft.block.CropBlock) Blocks.WHEAT).withAge(7));
                    }
                    ripened[0] = true;
                })
                .createAndAdd(() -> {
                    var pen = f.runtime.ownRanch(f.id);
                    context.assertTrue(pen.isPresent() && pen.get().kind().equals("COW") && pen.get().complete(),
                            "A cow ranch of its own, run, after the harvest: " + pen + " / " + f.runtime.ranchNote(f.id) + " / " + f.runtime.ranchStatus(f.id).orElse(""));
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var pen = f.runtime.ownRanch(f.id).orElseThrow();
                    BlockPos post = new BlockPos(pen.x(), pen.y(), pen.z());
                    var penned = world.getEntitiesByClass(CowEntity.class, new Box(post).expand(8),
                            c -> c.getBlockX() > post.getX() && c.getBlockX() < post.getX() + 6 && c.getBlockZ() > post.getZ() && c.getBlockZ() < post.getZ() + 6);
                    long adults = penned.stream().filter(c -> !c.isBaby()).count(), calves = penned.stream().filter(CowEntity::isBaby).count();
                    var plot = f.runtime.plot(f.id).orElseThrow();
                    BlockPos corner = new BlockPos(plot.x(), plot.y(), plot.z());
                    int resown = 0;
                    for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) if (world.getBlockState(corner.add(dx, 1, dz)).isOf(Blocks.WHEAT)) resown++;
                    KindredMod.LOGGER.info("Own ranch with grown wheat: {} cows and {} calves penned; plot sown again {} of 4", adults, calves, resown);
                    context.assertTrue(adults == 2 && calves == 1, "The pair penned and a calf, fed wheat it grew: " + adults + " and " + calves + "; "
                            + fromPost(world, CowEntity.class, pen));
                    var cells = new StringBuilder();
                    for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
                        cells.append(Registries.BLOCK.getId(world.getBlockState(corner.add(dx, 0, dz)).getBlock()).getPath()).append('/')
                                .append(Registries.BLOCK.getId(world.getBlockState(corner.add(dx, 1, dz)).getBlock()).getPath()).append(' ');
                    }
                    context.assertTrue(resown == 4, "The plot sown again after the harvest: " + resown + "; cells " + cells + "/ " + f.runtime.ranchNote(f.id));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * The pigs' carrots grown (M-01a): a pair of pigs in sight and one carrot in hand, as though found (a pig is bred with
     * two, one each). It sites its plot by its cabin, makes a wooden hoe, tills and plants the one carrot, and leaves it
     * to grow; ripe, it harvests it and plants again only while it has fewer than it wants, then keeps the pigs, bred with
     * carrots it grew. Staged as the cow fixture is, with the one carrot given as though found, and what it planted
     * ripened by the fixture, as days passing ripen it.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchCarrots", tickLimit = 16000)
    public void withOneCarrotItGrowsMoreThenKeepsAPairOfPigs(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 15500);
        BlockPos o = NativeBaseGameTests.origin(context);
        BlockPos[] trunks = {o.add(34, 7, 10), o.add(34, 7, 22)};
        BlockPos home = o.add(16, 7, 16);
        BlockPos cabinAt = home.add(-3, 0, -3);
        int[] ripened = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Swineherd"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeBaseGameTests.ground(context, trunks);
                    walled(context);
                    world.setTimeOfDay(1000);
                    var cabin = Houses.of(Houses.Stage.CABIN, "oak", "cobblestone");
                    for (var b : cabin.placed(BuildRunner.pos(cabinAt), 0)) {
                        try {
                            world.setBlockState(BuildRunner.blockPos(b.at()),
                                    BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), b.spec().toString(), false).blockState());
                        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failure) {
                            throw new RuntimeException(failure);
                        }
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    // Stone tools, eighteen logs (a hoe, a table, the pen); one carrot, as though found; no hoe.
                    ItemStack[] held = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_AXE), new ItemStack(Items.OAK_LOG, 18),
                            new ItemStack(Items.BREAD, 16), new ItemStack(Items.CARROT, 1)};
                    for (int slot = 0; slot < held.length; slot++) inventory.setStack(slot, held[slot]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos stand = home.add(8, 0, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    BlockPos rel = home.add(12, 0, 4).subtract(context.getAbsolutePos(BlockPos.ORIGIN));
                    context.spawnEntity(EntityType.PIG, rel);
                    context.spawnEntity(EntityType.PIG, rel.add(1, 0, 2));
                })
                .createAndAdd(lookRound(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    f.runtime.fixBaseStyle(f.id, dev.kindred.core.construction.BuildStyle.CLASSIC);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.stageBaseForTest(f.id,
                        new PlayerMemoryStore.Base("cabin", "minecraft:overworld", cabinAt.getX(), cabinAt.getY(), cabinAt.getZ(), true)), "Its cabin recorded"))
                .createAndAdd(() -> context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on"))
                // Its one carrot planted in its plot, with a hoe it made; no ranch before it has the carrots.
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var plot = f.runtime.plot(f.id);
                    int planted = 0;
                    if (plot.isPresent()) {
                        BlockPos corner = new BlockPos(plot.get().x(), plot.get().y(), plot.get().z());
                        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
                            if (world.getBlockState(corner.add(dx, 1, dz)).isOf(Blocks.CARROTS)) planted++;
                        }
                    }
                    context.assertTrue(planted == 1, "Its one carrot planted: " + plot + ", " + planted + " / " + f.runtime.ranchNote(f.id) + " / "
                            + (f.player() == null ? "-" : "hoe " + f.player().getInventory().count(Items.WOODEN_HOE) + ", carrots " + held(f, Items.CARROT)));
                    context.assertTrue(held(f, Items.CARROT) == 0, "The one it had is in the ground");
                    context.assertTrue(f.runtime.ownRanch(f.id).isEmpty(), "No ranch before the carrots: " + f.runtime.ownRanch(f.id));
                })
                .createAndAdd(() -> {
                    // Staged: days pass, and what it planted ripens, each time, until it keeps the pigs.
                    var world = context.getWorld();
                    var plot = f.runtime.plot(f.id).orElseThrow();
                    BlockPos corner = new BlockPos(plot.x(), plot.y(), plot.z());
                    for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
                        BlockPos crop = corner.add(dx, 1, dz);
                        var state = world.getBlockState(crop);
                        if (state.isOf(Blocks.CARROTS) && !((net.minecraft.block.CropBlock) Blocks.CARROTS).isMature(state)) {
                            world.setBlockState(crop, ((net.minecraft.block.CropBlock) Blocks.CARROTS).withAge(7));
                            ripened[0]++;
                        }
                    }
                    var pen = f.runtime.ownRanch(f.id);
                    context.assertTrue(pen.isPresent() && pen.get().kind().equals("PIG") && pen.get().complete(),
                            "A pig ranch of its own, run, after the harvest: " + pen + " / " + f.runtime.ranchNote(f.id) + " / " + f.runtime.ranchStatus(f.id).orElse("")
                            + " / carrots " + held(f, Items.CARROT) + ", ripened " + ripened[0]);
                })
                .createAndAdd(() -> {
                    pigsPenned(context, f, f.runtime.ownRanch(f.id).orElseThrow(), ripened[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * What a pen check found, for its failure message (F-22c91): the pen as its player records it (kind, post, complete),
     * its fences and gate as they stand, and each animal of the kind within 48 blocks of its post, by its block's offset
     * from the post (inside is 1 to 5 each way), young or not.
     */
    private static String fromPost(net.minecraft.server.world.ServerWorld world, Class<? extends net.minecraft.entity.passive.AnimalEntity> kind,
                                   PlayerMemoryStore.Pen pen) {
        BlockPos post = new BlockPos(pen.x(), pen.y(), pen.z());
        int fences = 0;
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
            if (x != 0 && x != 6 && z != 0 && z != 6) continue;
            if (world.getBlockState(post.add(x, 0, z)).isOf(Blocks.OAK_FENCE)) fences++;
        }
        var gate = world.getBlockState(post.add(3, 0, 6));
        var where = new StringBuilder("the pen " + pen.kind() + " at " + post.toShortString() + (pen.complete() ? " complete" : " not complete")
                + ", " + fences + " fences, the gate " + (gate.isOf(Blocks.OAK_FENCE_GATE)
                        ? (gate.get(net.minecraft.block.FenceGateBlock.OPEN) ? "open" : "shut") : "not there") + "; from its post:");
        for (var animal : world.getEntitiesByClass(kind, new Box(post).expand(48), a -> true)) {
            where.append(' ').append(animal.getBlockPos().subtract(post).toShortString()).append(animal.isBaby() ? " young" : "").append(';');
        }
        return where.toString();
    }

    /** The pig ranch's last check, retried till it holds: the pair penned and a piglet, and planted only for what it wanted. */
    private static void pigsPenned(TestContext context, NativePaidSkillsGameTests.Fixture f, PlayerMemoryStore.Pen pen, int ripened) {
        var world = context.getWorld();
        BlockPos post = new BlockPos(pen.x(), pen.y(), pen.z());
        var penned = world.getEntitiesByClass(net.minecraft.entity.passive.PigEntity.class, new Box(post).expand(8),
                c -> c.getBlockX() > post.getX() && c.getBlockX() < post.getX() + 6 && c.getBlockZ() > post.getZ() && c.getBlockZ() < post.getZ() + 6);
        long adults = penned.stream().filter(c -> !c.isBaby()).count(), young = penned.stream().filter(c -> c.isBaby()).count();
        KindredMod.LOGGER.info("Own ranch with grown carrots: {} pigs and {} piglets penned; ripened {} times; {} carrots left",
                adults, young, ripened, held(f, Items.CARROT));
        context.assertTrue(adults == 2 && young == 1, "The pair penned and a piglet, fed carrots it grew: " + adults + " and " + young + "; "
                + fromPost(world, net.minecraft.entity.passive.PigEntity.class, pen));
        // Planted only until it had the few it wanted (the first version farmed a fast-ripening plot 43 times).
        context.assertTrue(ripened <= 6, "Planted only for what it wanted: ripened " + ripened + " times, "
                + held(f, Items.CARROT) + " carrots left");
    }

    /**
     * The pig ranch's last check with its player's body gone from the server (F-22c92): it fails as a test's assertion, never
     * as an exception out of the step. On #357's CI (run 43722834395, attempt 2) the check's log line read the inventory of a
     * player no longer there, the NullPointerException left the retried step and the game-test server crashed, taking every
     * test after it. Staged: a player established, then the fixture's handle on it pointed at no body, a pig pen with no pigs.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownRanchNoBody", tickLimit = 400)
    public void withItsPlayerGoneTheRanchCheckFailsAsAnAssertionNotACrash(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Gone"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    java.util.UUID body = f.nativeId;
                    f.nativeId = java.util.UUID.randomUUID();
                    String outcome;
                    try {
                        context.assertTrue(f.player() == null, "Staged: no body for the fixture's player");
                        BlockPos at = context.getAbsolutePos(BlockPos.ORIGIN);
                        pigsPenned(context, f, new PlayerMemoryStore.Pen("minecraft:overworld", at.getX(), at.getY(), at.getZ(), "PIG", true, 0), 0);
                        outcome = "passed with no pigs";
                    } catch (net.minecraft.test.GameTestException failed) {
                        outcome = "failed: " + failed.getMessage();
                    } catch (RuntimeException crash) {
                        outcome = "threw " + crash;
                    } finally {
                        f.nativeId = body;
                    }
                    KindredMod.LOGGER.info("Ranch check with no body: {}", outcome);
                    context.assertTrue(outcome.startsWith("failed: The pair penned"), "The check failed as an assertion, not by throwing: " + outcome);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * A pen per kind (M-01a): its cow ranch already run, the cows penned, and a pair of sheep in sight. It does not keep
     * cows twice: it sites a second pen by its cabin, clear of the first, builds it from its own wood and keeps the sheep,
     * bred with its wheat. Staged as the cow fixture is, and its cow pen laid down and recorded as run, its cows in it.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchPens", tickLimit = 9000)
    public void withItsCowsPennedItKeepsAPairOfSheepInAPenOfTheirOwn(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 8500);
        BlockPos o = NativeBaseGameTests.origin(context);
        BlockPos[] trunks = {o.add(34, 7, 10), o.add(34, 7, 22)};
        BlockPos home = o.add(16, 7, 16);
        BlockPos cabinAt = home.add(-3, 0, -3);
        BlockPos cowPen = o.add(22, 7, 27);
        java.util.UUID[] sheep = new java.util.UUID[2];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Shepherd"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeBaseGameTests.ground(context, trunks);
                    walled(context);
                    world.setTimeOfDay(1000);
                    // Staged: its cabin standing, block for block on the first plan in oak.
                    var cabin = Houses.of(Houses.Stage.CABIN, "oak", "cobblestone");
                    for (var b : cabin.placed(BuildRunner.pos(cabinAt), 0)) {
                        try {
                            world.setBlockState(BuildRunner.blockPos(b.at()),
                                    BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), b.spec().toString(), false).blockState());
                        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failure) {
                            throw new RuntimeException(failure);
                        }
                    }
                    // Staged: its cow pen, seven by seven with the gate shut on its south side, and two cows in it.
                    for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
                        if (x != 0 && x != 6 && z != 0 && z != 6) continue;
                        world.setBlockState(cowPen.add(x, 0, z), x == 3 && z == 6 ? Blocks.OAK_FENCE_GATE.getDefaultState() : Blocks.OAK_FENCE.getDefaultState());
                    }
                    BlockPos inPen = cowPen.add(2, 0, 2).subtract(context.getAbsolutePos(BlockPos.ORIGIN));
                    context.spawnEntity(EntityType.COW, inPen);
                    context.spawnEntity(EntityType.COW, inPen.add(2, 0, 2));
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    ItemStack[] held = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_AXE), new ItemStack(Items.OAK_LOG, 14),
                            new ItemStack(Items.WHEAT, 8), new ItemStack(Items.BREAD, 16)};
                    for (int slot = 0; slot < held.length; slot++) inventory.setStack(slot, held[slot]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos stand = home.add(8, 0, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    // Staged: a pair of sheep in sight, east of its cabin.
                    BlockPos rel = home.add(12, 0, 4).subtract(context.getAbsolutePos(BlockPos.ORIGIN));
                    sheep[0] = context.spawnEntity(EntityType.SHEEP, rel).getUuid();
                    sheep[1] = context.spawnEntity(EntityType.SHEEP, rel.add(1, 0, 2)).getUuid();
                })
                .createAndAdd(lookRound(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    f.runtime.fixBaseStyle(f.id, dev.kindred.core.construction.BuildStyle.CLASSIC);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.stageBaseForTest(f.id,
                        new PlayerMemoryStore.Base("cabin", "minecraft:overworld", cabinAt.getX(), cabinAt.getY(), cabinAt.getZ(), true)), "Its cabin recorded"))
                .createAndAdd(() -> context.assertTrue(f.runtime.stagePenForTest(f.id,
                        new PlayerMemoryStore.Pen("minecraft:overworld", cowPen.getX(), cowPen.getY(), cowPen.getZ(), "COW", true,
                                context.getWorld().getTime())), "Its cow pen recorded as run just now"))
                .createAndAdd(() -> context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on"))
                .createAndAdd(() -> {
                    var pens = f.runtime.ownPens(f.id);
                    context.assertTrue(pens.size() == 2 && f.runtime.ranchStatus(f.id).isPresent(),
                            "A second pen begun: " + pens + " / " + f.runtime.ranchNote(f.id) + " / " + f.runtime.baseNote(f.id));
                    var second = pens.get(1);
                    context.assertTrue(second.kind().equals("SHEEP"), "For the sheep, not cows twice: " + second);
                    // Clear of the cow pen, and by its cabin.
                    context.assertTrue(second.x() + 6 < cowPen.getX() || second.x() > cowPen.getX() + 6 || second.z() + 6 < cowPen.getZ() || second.z() > cowPen.getZ() + 6,
                            "Clear of the cow pen: " + second);
                    context.assertTrue(Math.abs(second.x() + 3 - (cabinAt.getX() + 3)) <= 24 && Math.abs(second.z() + 3 - (cabinAt.getZ() + 3)) <= 24, "By its cabin: " + second);
                })
                .createAndAdd(() -> {
                    var pens = f.runtime.ownPens(f.id);
                    context.assertTrue(pens.size() == 2 && pens.get(1).complete() && f.runtime.ranchStatus(f.id).isEmpty(),
                            "Sheep ranch run: " + f.runtime.ranchStatus(f.id).orElse("") + " / " + pens);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var pens = f.runtime.ownPens(f.id);
                    var pen = pens.get(1);
                    BlockPos post = new BlockPos(pen.x(), pen.y(), pen.z());
                    int fences = 0;
                    for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
                        if (x != 0 && x != 6 && z != 0 && z != 6) continue;
                        if (world.getBlockState(post.add(x, 0, z)).isOf(Blocks.OAK_FENCE)) fences++;
                    }
                    context.assertTrue(fences == 23 && world.getBlockState(post.add(3, 0, 6)).isOf(Blocks.OAK_FENCE_GATE), "Its sheep pen built: " + fences + " fences");
                    var penned = world.getEntitiesByClass(net.minecraft.entity.passive.SheepEntity.class, new Box(post).expand(8),
                            c -> c.getBlockX() > post.getX() && c.getBlockX() < post.getX() + 6 && c.getBlockZ() > post.getZ() && c.getBlockZ() < post.getZ() + 6);
                    long adults = penned.stream().filter(c -> !c.isBaby()).count(), lambs = penned.stream().filter(c -> c.isBaby()).count();
                    KindredMod.LOGGER.info("Own pens: {}; {} sheep and {} lambs penned", pens, adults, lambs);
                    context.assertTrue(adults == 2 && lambs == 1, "The sheep penned and a lamb: " + adults + " and " + lambs);
                    context.assertTrue(pens.get(0).kind().equals("COW") && pens.get(0).complete(), "Its cow pen as it was: " + pens.get(0));
                    long cows = world.getEntitiesByClass(CowEntity.class, new Box(cowPen).expand(8), c -> c.getBlockX() > cowPen.getX()
                            && c.getBlockX() < cowPen.getX() + 6 && c.getBlockZ() > cowPen.getZ() && c.getBlockZ() < cowPen.getZ() + 6).size();
                    context.assertTrue(cows == 2, "Its cows still penned: " + cows);
                    context.assertTrue(held(f, Items.WHEAT) == 6, "Two wheat fed: " + held(f, Items.WHEAT));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * More than a pair (M-01a): its cow pen run once more than five minutes ago, two cows and their calf in it, and wheat in
     * hand. Nothing new to keep, it takes the pen up again and breeds the pair once more: two calves in the pen, its run
     * recorded, two wheat fed; and not again before the next breeding wait. Staged as the pen-per-kind fixture is, with
     * the calf put in the pen and no other animals about.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchHerd", tickLimit = 6000)
    public void itsCowPenRunOnceItBreedsThePairAgainAfterTheWait(TestContext context) {
        herdAgain(context, false, false, false, false, false);
    }

    /**
     * As the last, staged (F-22c86): as it steps into the pen through the open gate, the pen's calf is set once on the grass
     * just outside the gate, as one slipped out in CI on #344 (`ad8e28a`, run 43688229639) and was left there, the run said
     * done ("A young cow born in the pen") with the pair and one calf penned. Held: the calf it began with is brought back in
     * before it is done, the pair and two calves penned.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchHerdCalfOut", tickLimit = 6000)
    public void aCalfThatSlipsOutAsItGoesInIsBroughtBackBeforeItIsDone(TestContext context) {
        herdAgain(context, true, false, false, false, false);
    }

    /**
     * As the first, staged (F-22c129) as the calf left on main's CI (`1b6b2f9d`'s branch, run 45143611807): its cow pen run
     * again, as it has left the pen and shut the gate, its calf is set once just outside the gate, so it turns back to bring
     * it in; and the first tick it is bringing the calf back, the gate still shut, the player is set once in the gate's own
     * cell, where CI's stood. On CI its walk round to the gate's front had no route from there, was refused twice more and
     * the calf given up ("its walk refused"), the run done "No cows in sight to bring in; 1 got out". Held: the pair and the
     * calves penned before it is done, as the first.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchHerdGateway", tickLimit = 6000)
    public void inTheShutGatesCellAsItTurnsBackForACalfItStillBringsTheCalfIn(TestContext context) {
        herdAgain(context, false, true, false, false, false);
    }

    /**
     * As the first, staged (F-22c129) as the pig ranch on main's CI (`0ca2d9c9`, run 45277563010), where a piglet in the
     * open gateway kept the pig behind it out: once it has left and shut the gate, one cow set once just outside the gate,
     * so it turns back for it; then, the player inside with the gate open, the calf held in the gateway's cell each tick
     * (STAGED) until the player acts on it (the ranch leading it), and released then. On CI the pig behind was given up as
     * one that "would not come in", the run done "Only one pig in the pen; ... 2 got out": that give-up fails this at once,
     * as CI's reason. No act on the calf within the ranch's wait to come in and 200 ticks more fails it outright: only
     * acting on the one in the gateway can pass, not a longer wait. Held: the pair and the calves penned before it is done.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchHerdGatewayBlocked", tickLimit = 6000)
    public void aCalfInTheGatewayIsBroughtInFirstAndTheCowBehindItAfter(TestContext context) {
        herdAgain(context, false, false, true, false, false);
    }

    /**
     * As the one before, staged (F-22c88b) as the run left on main's CI (`c9559a07`, job 155957352529): the first tick it
     * is leaving the pen, the gate shut (shut by the fixture if it stood open), the player set once on the east
     * fence's top, where CI's stood when the
     * run was done (the pen's (6,+1,3), from (5,0,4) inside in the same second). A stand on the fence is out, as the ranch
     * has it; the cow set outside the shut gate as it leaves from there, as from south of the gate. Held: the same as the one
     * before.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchHerdGatewayFence", tickLimit = 6000)
    public void leftOverTheFenceTopTheCowOutsideIsStillBroughtInAfterTheCalf(TestContext context) {
        herdAgain(context, false, false, true, true, false);
    }

    /**
     * As the one with the calf in the gateway, staged (F-22c88b) as #548's CI ran it (`81b579ce`, job 153976436148): the cow
     * set outside the shut gate as it leaves, and then, the first tick it is bringing that cow back with the gate still shut,
     * the player set once on the cell four before the gate, outside, where its lead round to the front makes for: so the gate
     * is opened from outside,
     * where #548's opened it ("Lead the cow round to the front of the gate", "Open the gate", the cow in by itself). The calf is
     * then held in the gateway as in the one before, wherever the player stands. Held: the same.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchHerdGatewayOutside", tickLimit = 6000)
    public void openedFromOutsideTheCalfInTheGatewayIsStillBroughtInFirst(TestContext context) {
        herdAgain(context, false, false, true, false, true);
    }

    /**
     * As the one with the calf in the gateway, staged (F-22c217) as #994's CI ran it (run 52034641008, gametests (3)): for one tick as
     * it is leaving, the gate shut, the player stands on the east fence's top, and is back where it stood the tick after, still
     * leaving. The cow was set outside in that tick; the player opened the gate later to leave, the cow walked in by itself (STAGED here,
     * if it stands outside then), and the test failed on its own staging. Held: the same as the one with the calf in the gateway.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchHerdGatewayPushed", tickLimit = 6000)
    public void pushedUpOntoTheFenceForATickTheCowIsSetOutsideAgainAsItLeaves(TestContext context) {
        herdAgain(context, false, false, true, false, false, true, false);
    }

    /**
     * In plain terms: a test of a player's cow pen puts one cow outside once the player has left. It knows a player that leans on the fence
     * inside from one that is out.
     *
     * Technical: F-22c217 again, on #1112's CI (run 52097344994, gametests (3)). As the last, the player set back, not where it stood, but
     * against the fence one block east of the gate, inside: its middle is then in the fence's own row of blocks, which counted as out. The
     * cow stayed outside, walked in as the gate was opened to leave, and was not set again. Once all that is done, the calves are kept from
     * the gate as it leaves: one that slips out then is F-22c88b1's, and not asked here. Held: the same as the last.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "ownRanchHerdGatewayLeaning", tickLimit = 6000)
    public void leaningOnTheFenceByTheGateItIsNotOutYet(TestContext context) {
        herdAgain(context, false, false, true, false, false, true, true);
    }

    /** The ranch's wait for a led animal to come in ({@code Ranch.COME_IN}), and the margin a blocked gateway is held past it. */
    private static final long COME_IN = 300, HOLD_MARGIN = 200;

    private static void herdAgain(TestContext context, boolean calfOut, boolean gateway, boolean blocked, boolean fenceTop, boolean fromOutside) {
        herdAgain(context, calfOut, gateway, blocked, fenceTop, fromOutside, false, false);
    }

    private static void herdAgain(TestContext context, boolean calfOut, boolean gateway, boolean blocked, boolean fenceTop, boolean fromOutside, boolean pushed,
                                  boolean leaning) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5500);
        BlockPos o = NativeBaseGameTests.origin(context);
        BlockPos[] trunks = {o.add(34, 7, 10), o.add(34, 7, 22)};
        BlockPos home = o.add(16, 7, 16);
        BlockPos cabinAt = home.add(-3, 0, -3);
        BlockPos cowPen = o.add(22, 7, 27);
        long[] staged = {0}, doneAt = {-1};
        CowEntity[] calf = new CowEntity[1];
        CowEntity[] pair = new CowEntity[2];
        String[] slipped = {null}, calfSet = {null}, inGate = {null}, cowSet = {null}, heldAt = {null}, released = {null}, failed = {null};
        long[] heldFrom = {-1};
        String[] onFence = {null};
        int[] calvesKept = {0};
        long[] leanedAt = {-1};
        boolean[] walkedIn = {false};
        net.minecraft.util.math.Vec3d[] pushedFrom = {null}, cowWas = {null};
        String[] heldOutside = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Herder"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeBaseGameTests.ground(context, trunks);
                    walled(context);
                    world.setTimeOfDay(1000);
                    // Staged: its cabin standing, block for block on the first plan in oak.
                    var cabin = Houses.of(Houses.Stage.CABIN, "oak", "cobblestone");
                    for (var b : cabin.placed(BuildRunner.pos(cabinAt), 0)) {
                        try {
                            world.setBlockState(BuildRunner.blockPos(b.at()),
                                    BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), b.spec().toString(), false).blockState());
                        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failure) {
                            throw new RuntimeException(failure);
                        }
                    }
                    // Staged: its cow pen, the gate shut, the pair and their calf in it.
                    for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
                        if (x != 0 && x != 6 && z != 0 && z != 6) continue;
                        world.setBlockState(cowPen.add(x, 0, z), x == 3 && z == 6 ? Blocks.OAK_FENCE_GATE.getDefaultState() : Blocks.OAK_FENCE.getDefaultState());
                    }
                    BlockPos inPen = cowPen.add(2, 0, 2).subtract(context.getAbsolutePos(BlockPos.ORIGIN));
                    pair[0] = context.spawnEntity(EntityType.COW, inPen);
                    pair[1] = context.spawnEntity(EntityType.COW, inPen.add(2, 0, 2));
                    calf[0] = context.spawnEntity(EntityType.COW, inPen.add(2, 0, 0));
                    calf[0].setBaby(true);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    ItemStack[] held = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_AXE), new ItemStack(Items.OAK_LOG, 14),
                            new ItemStack(Items.WHEAT, 8), new ItemStack(Items.BREAD, 16)};
                    for (int slot = 0; slot < held.length; slot++) inventory.setStack(slot, held[slot]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos stand = home.add(8, 0, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                })
                .createAndAdd(lookRound(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    f.runtime.fixBaseStyle(f.id, dev.kindred.core.construction.BuildStyle.CLASSIC);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.stageBaseForTest(f.id,
                        new PlayerMemoryStore.Base("cabin", "minecraft:overworld", cabinAt.getX(), cabinAt.getY(), cabinAt.getZ(), true)), "Its cabin recorded"))
                .createAndAdd(() -> {
                    // Staged: its run recorded as over the breeding wait ago.
                    staged[0] = context.getWorld().getTime() - dev.kindred.core.survival.RanchChoice.AGAIN - 1;
                    context.assertTrue(f.runtime.stagePenForTest(f.id,
                            new PlayerMemoryStore.Pen("minecraft:overworld", cowPen.getX(), cowPen.getY(), cowPen.getZ(), "COW", true, staged[0])),
                            "Its cow pen recorded as run, over the wait ago");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on"))
                .createAndAdd(() -> context.assertTrue(f.runtime.ranchStatus(f.id).isPresent(),
                        "Its cow pen taken up again: " + f.runtime.ownPens(f.id) + " / " + f.runtime.ranchNote(f.id) + " / " + f.runtime.baseNote(f.id)))
                .createAndAdd(() -> {
                    // Staged: the first tick it stands in the pen's interior with the gate open, the calf it began with set
                    // on the grass two blocks outside the gate.
                    var world = context.getWorld();
                    var player = f.player();
                    BlockPos gate = cowPen.add(3, 0, 6);
                    if (calfOut && slipped[0] == null && player != null && inPen(cowPen, player.getBlockPos())
                            && world.getBlockState(gate).getOrEmpty(net.minecraft.block.FenceGateBlock.OPEN).orElse(false)) {
                        calf[0].refreshPositionAndAngles(gate.getX() + 0.5, gate.getY(), gate.getZ() + 2.5, 0, 0);
                        calf[0].setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        slipped[0] = "at " + calf[0].getBlockPos().toShortString() + ", tick " + world.getTime();
                        KindredMod.LOGGER.info("Own herd: the calf set outside the gate as it went in, {}", slipped[0]);
                    }
                    // Staged (F-22c129): once it has left the pen and shut the gate behind it, its calf set once just outside the
                    // gate; then the first tick it is bringing the calf back, the gate still shut, the player set once in the
                    // gate's own cell, as CI's stood there.
                    boolean gateOpen = world.getBlockState(gate).getOrEmpty(net.minecraft.block.FenceGateBlock.OPEN).orElse(false);
                    String status = f.runtime.ranchStatus(f.id).orElse("");
                    if (gateway && calfSet[0] == null && player != null && !inPen(cowPen, player.getBlockPos()) && !gateOpen
                            && player.getBlockPos().getZ() > gate.getZ() && status.contains("leaving the pen")) {
                        calf[0].refreshPositionAndAngles(gate.getX() + 0.5, gate.getY(), gate.getZ() + 1.5, 0, 0);
                        calf[0].setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        calfSet[0] = "at " + calf[0].getBlockPos().toShortString() + ", tick " + world.getTime();
                        KindredMod.LOGGER.info("Own herd: STAGED, the calf set just outside the shut gate as it left, {}", calfSet[0]);
                    }
                    if (gateway && calfSet[0] != null && inGate[0] == null && player != null && !gateOpen && status.contains("bringing a cow back")) {
                        player.refreshPositionAndAngles(gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5, player.getYaw(), player.getPitch());
                        player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        inGate[0] = "the player at " + player.getBlockPos().toShortString() + ", the calf at " + calf[0].getBlockPos().toShortString() + ", tick " + world.getTime();
                        KindredMod.LOGGER.info("Own herd: STAGED, the player set in the shut gate's cell as it turned back for the calf, {}", inGate[0]);
                    }
                    // Staged (F-22c129): once it has left and shut the gate, one cow set once just outside it; then, the player
                    // inside with the gate open, the calf held in the gateway's cell each tick until the ranch leads it, at most
                    // its wait to come in and HOLD_MARGIN more.
                    // Staged (F-22c88b): the first tick it is leaving the pen, before any cow is set outside, the gate shut (shut here
                    // if it stood open) and the player set once on the east fence's top, as CI's stood when its run was done.
                    // Wherever it stands that tick (F-22c88b: in 1 of 10 runs the first tick seen leaving had the player already out
                    // through the gate, and set the cow first; the staging, not the ranch, failed), as long as no cow is set yet.
                    if (fenceTop && onFence[0] == null && cowSet[0] == null && player != null
                            && status.contains("leaving the pen")) {
                        if (gateOpen) {
                            world.setBlockState(gate, world.getBlockState(gate).with(net.minecraft.block.FenceGateBlock.OPEN, false));
                            gateOpen = false;
                        }
                        BlockPos top = cowPen.add(6, 0, 3);
                        player.refreshPositionAndAngles(top.getX() + 0.5, top.getY() + 1.5, top.getZ() + 0.5, player.getYaw(), player.getPitch());
                        player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        onFence[0] = "the player at " + player.getPos() + ", on " + world.getBlockState(top) + ", tick " + world.getTime();
                        KindredMod.LOGGER.info("Own herd: STAGED (F-22c88b), the player set on the fence's top as it left, {}", onFence[0]);
                    }
                    // Staged (F-22c217): for one tick as it is leaving, the gate shut and the player still inside, it stands on the east
                    // fence's top, and is back where it stood the tick after.
                    if (pushed && player != null && pushedFrom[0] != null && onFence[0] == null) {
                        // Leaning: against the fence, half its width from the fence's own quarter of a block, as CI's stood (z .075 into the row).
                        var back = leaning ? new net.minecraft.util.math.Vec3d(gate.getX() + 1.5, pushedFrom[0].y, gate.getZ() + 0.075) : pushedFrom[0];
                        player.refreshPositionAndAngles(back.x, back.y, back.z, player.getYaw(), player.getPitch());
                        player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        leanedAt[0] = world.getTime();
                        onFence[0] = "back at " + player.getBlockPos().toShortString() + ", tick " + world.getTime();
                        KindredMod.LOGGER.info("Own herd: STAGED (F-22c217), the player on the fence's top for a tick, {}, {}", onFence[0], status);
                    } else if (pushed && player != null && pushedFrom[0] == null && !gateOpen && inPen(cowPen, player.getBlockPos()) && status.contains("leaving the pen")) {
                        pushedFrom[0] = player.getPos();
                        BlockPos top = cowPen.add(6, 0, 3);
                        player.refreshPositionAndAngles(top.getX() + 0.5, top.getY() + 1.5, top.getZ() + 0.5, player.getYaw(), player.getPitch());
                        player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    }
                    // Staged (F-22c217): a cow outside as it opens the gate to leave walks in by itself, as on #994's CI.
                    if (pushed && onFence[0] != null && !walkedIn[0] && gateOpen && status.contains("leaving the pen") && !inPen(cowPen, pair[1].getBlockPos())) {
                        walkedIn[0] = true;
                        pair[1].refreshPositionAndAngles(gate.getX() + 0.5, gate.getY(), gate.getZ() - 0.5, 180, 0);
                        KindredMod.LOGGER.info("Own herd: STAGED (F-22c217), the cow outside walks in as it opens the gate to leave, tick {}", world.getTime());
                    }
                    if (blocked && player != null) {
                        String diagnosis = f.runtime.ranchDiagnosisForTest(f.id).orElse("");
                        String cow = pair[1].getUuidAsString().substring(0, 8), young = calf[0].getUuidAsString().substring(0, 8);
                        // Out of the pen however it left, through the gate or over a fence (F-22c88b: on main's CI, c9559a07, it stood
                        // on the east fence's top as it left, never south of the gate, and nothing was set); not in the gate's own cell,
                        // which is neither in nor out.
                        boolean inGateCell = player.getBlockX() == gate.getX() && player.getBlockZ() == gate.getZ();
                        // Back inside and still leaving before it has turned for the cow, it was not out: the cow goes back in, and is set again
                        // the next time (F-22c217).
                        if (cowSet[0] != null && cowWas[0] != null && heldFrom[0] < 0 && !leftPen(cowPen, player.getPos()) && status.contains("leaving the pen")) {
                            pair[1].refreshPositionAndAngles(cowWas[0].x, cowWas[0].y, cowWas[0].z, 0, 0);
                            pair[1].setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                            KindredMod.LOGGER.info("Own herd: the cow set back in, the player inside again at {} and still leaving, tick {} (F-22c217)", player.getPos(), world.getTime());
                            cowSet[0] = null;
                            cowWas[0] = null;
                        }
                        if (cowSet[0] == null && leftPen(cowPen, player.getPos()) && !inGateCell && !gateOpen
                                && status.contains("leaving the pen")) {
                            cowWas[0] = pair[1].getPos();
                            pair[1].refreshPositionAndAngles(gate.getX() + 0.5, gate.getY(), gate.getZ() + 1.5, 0, 0);
                            pair[1].setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                            cowSet[0] = "cow " + cow + " at " + pair[1].getBlockPos().toShortString() + ", tick " + world.getTime();
                            KindredMod.LOGGER.info("Own herd: STAGED, a cow set just outside the shut gate as it left, {}, the player at {}", cowSet[0], player.getPos());
                        }
                        // Leaning (F-22c217): asked in the tick it leans there. Left to the end, another animal that slipped out had the ranch
                        // bring one back all the same, and a play passed though the player had been taken for out.
                        if (leaning && leanedAt[0] == world.getTime() && heldFrom[0] < 0 && failed[0] == null) {
                            if (cowSet[0] != null) failed[0] = "leaning on the fence inside, at " + player.getPos() + ", the player is taken for out: a cow stays outside, " + cowSet[0];
                            else KindredMod.LOGGER.info("Own herd: leaning on the fence inside, the player isn't taken for out, tick {} (F-22c217)", world.getTime());
                        }
                        // Staged (F-22c88b), from outside: the first tick it brings the cow back with the gate still shut, the player
                        // set once on the cell its lead round to the gate's front makes for, outside, four before the gate: so the gate
                        // is opened from outside, as #548's CI opened it. Set once and let go: held there each tick, its own walk to
                        // that cell had no progress and the cow was given up (a first version; not counted).
                        if (fromOutside && heldOutside[0] == null && cowSet[0] != null && heldFrom[0] < 0 && !gateOpen && status.contains("bringing a cow back")) {
                            BlockPos before = gate.south(4);
                            player.refreshPositionAndAngles(before.getX() + 0.5, before.getY(), before.getZ() + 0.5, 0, 0);
                            player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                            {
                                heldOutside[0] = "the player at " + player.getBlockPos().toShortString() + ", tick " + world.getTime();
                                KindredMod.LOGGER.info("Own herd: STAGED (F-22c88b), the player set outside before the shut gate as it brings the cow back, {}", heldOutside[0]);
                            }
                        }
                        // The calf held from the first tick the gate is open while it brings the cow back, wherever the player stands
                        // (F-22c88b: on #548's CI, 81b579ce, it opened the gate from outside and the cow walked in by itself; the hold,
                        // asked only of a player inside, never began, and the test failed on its own staging with all four penned).
                        if (cowSet[0] != null && released[0] == null && failed[0] == null && heldFrom[0] < 0 && gateOpen
                                && status.contains("bringing a cow back")) heldFrom[0] = world.getTime();
                        if (heldFrom[0] >= 0 && released[0] == null && failed[0] == null) {
                            if (diagnosis.contains(cow + " would not come in")) {
                                failed[0] = "the cow behind the gateway's calf given up as one that would not come in, CI's reason: " + diagnosis;
                            } else if (diagnosis.endsWith("leading " + young) && heldAt[0] != null) {
                                // Released only once held (F-22c88b: with the hold begun wherever the player stands, in 1 of 10 runs the
                                // ranch was already leading the calf the tick the gate opened, and it was "released" before ever held).
                                released[0] = "tick " + world.getTime() + ", " + (world.getTime() - heldFrom[0]) + " ticks held: " + diagnosis;
                                KindredMod.LOGGER.info("Own herd: the calf in the gateway released, the player acting on it, {}", released[0]);
                            } else if (world.getTime() - heldFrom[0] > COME_IN + HOLD_MARGIN) {
                                failed[0] = "no act on the gateway's calf within " + COME_IN + " + " + HOLD_MARGIN + " ticks; released at the cap: " + diagnosis;
                            } else {
                                calf[0].refreshPositionAndAngles(gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5, 0, 0);
                                calf[0].setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                                if (heldAt[0] == null) {
                                    heldAt[0] = "tick " + world.getTime() + ", the player at " + player.getBlockPos().toShortString();
                                    KindredMod.LOGGER.info("Own herd: STAGED, the calf held in the gateway's cell, {}", heldAt[0]);
                                }
                            }
                            if (failed[0] != null) KindredMod.LOGGER.info("Own herd: {}", failed[0]);
                        }
                    }
                    // Leaning only (F-22c217): what is staged done, the calves in the pen are kept at its north end, away from the gate, as it leaves.
                    // One that slips out past it then is the ranch's own fault (F-22c88b1), asked by the cases before this one, not here.
                    if (leaning && released[0] != null && status.contains("leaving the pen")) {
                        int kept = 0;
                        for (var young : world.getEntitiesByClass(CowEntity.class, new net.minecraft.util.math.Box(cowPen).expand(8), c -> c.isBaby() && inPen(cowPen, c.getBlockPos()))) {
                            young.refreshPositionAndAngles(cowPen.getX() + (kept++ % 2 == 0 ? 1.5 : 5.5), cowPen.getY(), cowPen.getZ() + 1.5, 0, 0);
                            young.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                        }
                        if (kept > 0 && calvesKept[0]++ == 0) KindredMod.LOGGER.info("Own herd: STAGED (F-22c217), {} calves kept from the gate as it leaves, tick {}", kept, world.getTime());
                    }
                    if (failed[0] != null) throw new net.minecraft.test.GameTestException(failed[0]);
                    var pens = f.runtime.ownPens(f.id);
                    context.assertTrue(pens.size() == 1 && pens.get(0).ranAt() > staged[0] && f.runtime.ranchStatus(f.id).isEmpty(),
                            "Run again: " + f.runtime.ranchStatus(f.id).orElse("") + " / " + pens);
                    doneAt[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var penned = world.getEntitiesByClass(CowEntity.class, new Box(cowPen).expand(8), c -> c.getBlockX() > cowPen.getX()
                            && c.getBlockX() < cowPen.getX() + 6 && c.getBlockZ() > cowPen.getZ() && c.getBlockZ() < cowPen.getZ() + 6);
                    long adults = penned.stream().filter(c -> !c.isBaby()).count(), calves = penned.stream().filter(CowEntity::isBaby).count();
                    KindredMod.LOGGER.info("Own herd: {}; {} cows and {} calves penned", f.runtime.ownPens(f.id), adults, calves);
                    if (calfOut) context.assertTrue(slipped[0] != null, "The calf set outside the gate as it went in");
                    if (failed[0] != null) throw new net.minecraft.test.GameTestException(failed[0]);
                    if (fenceTop || pushed) context.assertTrue(onFence[0] != null, "Staged: the player on the fence's top as it left");
                    if (fromOutside) context.assertTrue(heldOutside[0] != null && heldAt[0] != null,
                            "Staged: the player set outside before the shut gate (" + heldOutside[0] + ") and the calf held as the gate opened (" + heldAt[0] + ")");
                    if (blocked) context.assertTrue(heldAt[0] != null && released[0] != null, "Staged: a cow outside the shut gate (" + cowSet[0]
                            + "), the calf held in the gateway (" + heldAt[0] + ") and released as the player acted on it (" + released[0] + ")");
                    if (gateway) context.assertTrue(inGate[0] != null, "Staged: the calf outside the shut gate (" + calfSet[0] + ") and the player in the gate's cell as it turned back");
                    // Every cow about, where, and whether in the pen's interior (F-22c86: #335's "1 and 2" had all four in at
                    // its run's end).
                    String herd = world.getEntitiesByClass(CowEntity.class, new Box(cowPen).expand(24), CowEntity::isAlive).stream()
                            .map(c -> (c.isBaby() ? "calf " : "cow ") + c.getUuidAsString().substring(0, 8) + " at " + c.getBlockPos().toShortString()
                                    + (inPen(cowPen, c.getBlockPos()) ? " in" : " OUT")).toList().toString();
                    context.assertTrue(adults == 2 && calves == 2, "The pair and two calves penned: " + adults + " and " + calves + "; cows about " + herd);
                    context.assertTrue(held(f, Items.WHEAT) == 6, "Two wheat fed: " + held(f, Items.WHEAT));
                })
                // Ten seconds on, not bred again before the next wait.
                .createAndAdd(() -> {
                    context.assertTrue(context.getWorld().getTime() - doneAt[0] >= 200, "Ten seconds on");
                    context.assertTrue(f.runtime.ranchStatus(f.id).isEmpty() && held(f, Items.WHEAT) == 6,
                            "Not again before the wait: " + f.runtime.ranchStatus(f.id).orElse("") + " / " + f.runtime.ranchNote(f.id));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Within the pen's interior: its fences' cells excluded. */
    /**
     * Whether a player at {@code at} has left the pen at {@code pen}: past the middle of its fence, or up on it. One that leans on the fence
     * inside has its middle in the fence's row of blocks, and is in no cell of the pen's, but it isn't out (F-22c217).
     */
    private static boolean leftPen(BlockPos pen, net.minecraft.util.math.Vec3d at) {
        double x = at.x - pen.getX(), z = at.z - pen.getZ();
        return x < 0.5 || x > 6.5 || z < 0.5 || z > 6.5 || at.y >= pen.getY() + 1 && (x < 1 || x >= 6 || z < 1 || z >= 6);
    }

    private static boolean inPen(BlockPos pen, BlockPos at) {
        return at.getX() > pen.getX() && at.getX() < pen.getX() + 6 && at.getZ() > pen.getZ() && at.getZ() < pen.getZ() + 6;
    }

    /**
     * Staged: a low wall round the laid field's edge, where the ground drops three blocks to the stone beyond. Animals
     * that wander off it can no longer be fetched back (no walk the player or they can climb back up), and in suite runs
     * a chicken or a cow wandered off one run in four or so.
     */
    /**
     * Staged (F-35m1): {@value NativeTradingHallGameTests#LOOK_ROUND} ticks stood by its cabin before it plays, its sweep
     * looking round there, as a player that built the cabin has seen the ground round it. Sited only on ground it has
     * seen, its pen waited on that look; the routine work it did meanwhile used the wood its fences take.
     */
    static Runnable lookRound(TestContext context) {
        int[] looked = {0};
        return () -> context.assertTrue(++looked[0] >= NativeTradingHallGameTests.LOOK_ROUND, "Looking round its cabin");
    }

    static void walled(TestContext context) {
        var world = context.getWorld();
        BlockPos o = NativeBaseGameTests.origin(context);
        for (int i = -12; i <= 44; i++) for (int y = 7; y <= 8; y++) {
            world.setBlockState(o.add(i, y, -12), Blocks.STONE.getDefaultState());
            world.setBlockState(o.add(i, y, 44), Blocks.STONE.getDefaultState());
            world.setBlockState(o.add(-12, y, i), Blocks.STONE.getDefaultState());
            world.setBlockState(o.add(44, y, i), Blocks.STONE.getDefaultState());
        }
    }

    private static String tablesAbout(net.minecraft.server.world.ServerWorld world, BlockPos feet) {
        var found = new StringBuilder();
        for (BlockPos pos : BlockPos.iterate(feet.add(-8, -3, -8), feet.add(8, 3, 8))) {
            if (world.getBlockState(pos).isOf(Blocks.CRAFTING_TABLE)) found.append(pos.subtract(feet).toShortString()).append(' ');
        }
        return found.length() == 0 ? "none" : found.toString().trim();
    }

    /** How many of {@code item} the fixture's player holds; -1 once it is gone (its runtime stopped). */
    private static int held(NativePaidSkillsGameTests.Fixture f, net.minecraft.item.Item item) {
        return f.player() == null ? -1 : f.player().getInventory().count(item);
    }
}
