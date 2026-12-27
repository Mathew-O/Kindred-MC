package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * In plain terms: a player that needs flint goes to gravel it has seen, and does not know of gravel behind rock.
 *
 * Technical: F-22c215 step 1, STAGED, every case: a floor of stone twelve deep under the open sky, by day, the goal at its flint, ten obsidian, an ingot, a
 * diamond pickaxe and its frame's blocks in its pack. The only gravel is the case's own.
 *
 * <p>ROCK: gravel in the floor of a sealed hollow, its nearest cell {@value #ROCK_DOWN} down and {@value #ROCK_ALONG} along, a face to the hollow's air and none to anywhere the player
 * can stand. It passes when {@value #WATCHED} ticks go by with no step of its toward it, and fails at the first. The others pass when it has dug a block of the
 * case's gravel within {@value #WITHIN}: FLOOR, in the open floor {@value #OFF} off, its top alone bare; WALL, in the face of a wall; EDGE, at a
 * pool's rim; LEFT, seen in the open and then walled round, so that it is known and out of its sight. CAST, nine obsidian and a pool of lava: it
 * hardens the tenth itself, knows it, and mines it.
 */
public final class NativeGravelBySightGameTests implements FabricGameTest {
    static final int ROCK_DOWN = 5, ROCK_ALONG = 7, OFF = 20, WATCHED = 600, WITHIN = 1500, DEEP = 12;

    enum Scene { ROCK, FLOOR, WALL, EDGE, LEFT, CAST }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "gravelSightRock", tickLimit = WITHIN + 600)
    public void itKnowsNoGravelBehindRock(TestContext context) { run(context, "Rocky", Scene.ROCK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "gravelSightFloor", tickLimit = WITHIN + 600)
    public void itTakesGravelInTheOpenFloor(TestContext context) { run(context, "Floory", Scene.FLOOR); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "gravelSightWall", tickLimit = WITHIN + 600)
    public void itTakesGravelInAWallsFace(TestContext context) { run(context, "Wally", Scene.WALL); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "gravelSightEdge", tickLimit = WITHIN + 600)
    public void itTakesGravelAtTheWatersEdge(TestContext context) { run(context, "Edgy", Scene.EDGE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "gravelSightLeft", tickLimit = WITHIN + 600)
    public void itGoesBackToGravelItSawOnce(TestContext context) { run(context, "Lefty", Scene.LEFT); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "gravelSightCast", tickLimit = WITHIN + 600)
    public void itMinesTheObsidianItCastItself(TestContext context) { run(context, "Caster", Scene.CAST); }

    private static List<BlockPos> gravel(Scene scene, BlockPos o) {
        return switch (scene) {
            case ROCK -> List.of(o.add(ROCK_ALONG, -ROCK_DOWN - 2, 0), o.add(ROCK_ALONG + 1, -ROCK_DOWN - 2, 0), o.add(ROCK_ALONG, -ROCK_DOWN - 2, 1));
            case FLOOR, LEFT -> List.of(o.add(OFF, -1, 0), o.add(OFF + 1, -1, 0), o.add(OFF, -1, 1), o.add(OFF + 1, -1, 1));
            case WALL -> List.of(o.add(OFF, 1, 0), o.add(OFF, 1, 1), o.add(OFF, 1, -1));
            case EDGE -> List.of(o.add(OFF, -1, 0), o.add(OFF, -1, 1), o.add(OFF, -1, -1));
            case CAST -> List.of();
        };
    }

    private static int obsidian(net.minecraft.server.network.ServerPlayerEntity player) { return player == null ? 0 : player.getInventory().count(Items.OBSIDIAN); }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_", " picked up");
        BlockPos o = context.getAbsolutePos(new BlockPos(36, DEEP + 1, 40)).toImmutable();
        List<BlockPos> gravel = gravel(scene, o);
        long[] began = {-1};
        boolean[] known = {false};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = o.add(-34, -DEEP, -34), high = o.add(38, 12, 34);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos p : BlockPos.iterate(low, high)) world.setBlockState(p, (p.getY() < o.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                    if (scene == Scene.ROCK) for (BlockPos p : BlockPos.iterate(o.add(ROCK_ALONG, -ROCK_DOWN - 1, 0), o.add(ROCK_ALONG + 2, -ROCK_DOWN, 2))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    if (scene == Scene.WALL) for (BlockPos p : BlockPos.iterate(o.add(OFF, 0, -6), o.add(OFF + 2, 4, 6))) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    if (scene == Scene.EDGE) for (BlockPos p : BlockPos.iterate(o.add(OFF + 1, -2, -2), o.add(OFF + 5, -1, 2))) world.setBlockState(p, Blocks.WATER.getDefaultState());
                    if (scene == Scene.CAST) world.setBlockState(o.add(6, -1, 0), Blocks.LAVA.getDefaultState());
                    for (BlockPos p : gravel) world.setBlockState(p, Blocks.GRAVEL.getDefaultState());
                    f.player().requestTeleport(o.getX() + 0.5, o.getY(), o.getZ() + 0.5); // STAGED.
                    world.setTimeOfDay(1000);
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.DIAMOND_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(2, new ItemStack(Items.OBSIDIAN, scene == Scene.CAST ? 9 : 10));
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(4, new ItemStack(Items.BREAD, 16));
                    inventory.setStack(5, new ItemStack(Items.WATER_BUCKET));
                    inventory.setStack(6, new ItemStack(Items.IRON_INGOT));
                    inventory.setStack(7, new ItemStack(Items.CRAFTING_TABLE));
                    inventory.setStack(8, new ItemStack(Items.IRON_SHOVEL));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "On its floor"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.assertTrue(verdict[0] == null, verdict[0]); // Once it has failed, it has failed.
                    var player = f.player();
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    if (began[0] < 0) began[0] = context.getTick();
                    long ticks = context.getTick() - began[0];
                    var knowledge = f.runtime.campaignForTest(f.id) == null ? null : f.runtime.campaignForTest(f.id).knowledge();
                    boolean knows = knowledge != null && gravel.stream().anyMatch(p -> knowledge.knows(WorldKnowledge.Kind.GRAVEL, p));
                    if (scene == Scene.LEFT && knows && !known[0]) for (BlockPos p : BlockPos.iterate(o.add(OFF - 3, 0, -4), o.add(OFF + 4, 4, 5))) // STAGED: out of its sight from now.
                        if (p.getX() == o.getX() + OFF - 3 || p.getX() == o.getX() + OFF + 4 || p.getZ() == o.getZ() - 4 || p.getZ() == o.getZ() + 5) world.setBlockState(p, Blocks.STONE.getDefaultState());
                    known[0] |= knows;
                    boolean dug = gravel.stream().anyMatch(p -> world.getBlockState(p).isAir() || world.getBlockState(p).isOf(Blocks.WATER));
                    boolean toward = lines.stream().anyMatch(l -> gravel.stream().anyMatch(p -> l.contains("gravel at " + p.getX() + ", " + p.getY() + ", " + p.getZ())));
                    String failure = player == null || !player.isAlive() ? "The player died"
                            : scene == Scene.ROCK ? knows || dug || toward ? "Knows gravel it never saw" : ticks >= WATCHED ? "" : null
                            : scene == Scene.CAST ? obsidian(player) >= 10 ? "" : ticks >= WITHIN ? "Its own obsidian not mined" : null
                            : dug ? "" : ticks >= WITHIN ? "The gravel in its sight not dug" : null;
                    if (failure == null) throw new GameTestException("Watching: " + ticks);
                    String told = scene + ": " + ticks + " ticks after its goal, gravel known " + known[0] + ", dug " + dug + ", set out for " + toward + ", obsidian " + obsidian(player);
                    KindredMod.LOGGER.info("Gravel-by-sight fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
                    if (!failure.isEmpty()) verdict[0] = GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.subList(Math.max(0, lines.size() - 8), lines.size())));
                    context.assertTrue(failure.isEmpty(), verdict[0]);
                })
                .createAndAdd(f.runtime::stop)
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
