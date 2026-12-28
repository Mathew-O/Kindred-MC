package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * In plain terms: a hungry player with a fishing rod throws its line only into water it can see: not at a pool behind rock, but into the
 * pond beyond it, or into the one it saw a moment ago, once it has walked round to it.
 *
 * Technical: F-25c4gn, STAGED, every case, after main-t74's 202 Sol: {@link NativeFishGameTests}' field, the rod in the first slot, food 5
 * and nothing to eat, on its run.
 *
 * <p>ROCK: the field's pond stone, and the player in a short tunnel in a block of stone, open to the west; three blocks on, behind two of
 * stone, a pool with air over it that it has never seen. Passes when in {@value #QUIET} ticks it has not once been given "Fish for food" and has been given something else.
 * PAIR: such a pool walled in stone three blocks off, and a pond in plain sight nine off. BANK: the pond two blocks off behind a wall
 * three high that it can walk round, and the pond's top told to it as water it has seen (STAGED: a player takes notice of water only on its
 * run, and would fish there before a wall could be put up). Within a cast's reach from the start, so that it is not walked nearer first.
 * Both pass when its bobber is on water within {@value #WITHIN} ticks. SHUT, a guard on the rule alone, main not judged by it: BANK's pond
 * walled in all round. After {@value #WITHIN} ticks it has gone to it once or twice, no more, and has been given another step of its run since.
 */
public final class NativeFishSightGameTests implements FabricGameTest {
    static final int QUIET = 200, WITHIN = 600;

    enum Scene {
        ROCK, PAIR, BANK, SHUT;
        boolean told() { return this == BANK || this == SHUT; }
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fishSightRock", tickLimit = 1600)
    public void atAPoolBehindRockItThrowsNoLine(TestContext context) { run(context, "Rocky", Scene.ROCK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fishSightPair", tickLimit = 1600)
    public void pastAPoolBehindRockItFishesInThePondItSees(TestContext context) { run(context, "Pairy", Scene.PAIR); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fishSightBank", tickLimit = 1600)
    public void roundAWallItFishesInThePondItSaw(TestContext context) { run(context, "Banks", Scene.BANK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "fishSightShut", tickLimit = 1600)
    public void atAPondWalledInAllRoundItGivesItUpAfterTwoWalks(TestContext context) { run(context, "Shutty", Scene.SHUT); }

    private static void fill(ServerWorld world, BlockPos o, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (BlockPos pos : BlockPos.iterate(o.add(x0, y0, z0), o.add(x1, y1, z1))) world.setBlockState(pos, state);
    }

    /** The stone round a pool at 14 to 16, 7, 3 to 5, air over it, from {@code o}. */
    private static void pool(ServerWorld world, BlockPos o, int west) {
        fill(world, o, west, 7, 0, 20, 11, 8, Blocks.STONE.getDefaultState());
        fill(world, o, 14, 7, 3, 16, 7, 5, Blocks.WATER.getDefaultState());
        fill(world, o, 14, 8, 3, 16, 8, 5, Blocks.AIR.getDefaultState());
    }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1500);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, " native_fish ", " native_goto ");
        BlockPos o = context.getAbsolutePos(new BlockPos(12, 0, 12));
        long[] began = {-1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeFishGameTests.field(context, o);
                    if (!scene.told()) fill(world, o, 14, 5, 2, 18, 6, 6, Blocks.STONE.getDefaultState());
                    if (scene == Scene.SHUT) {
                        fill(world, o, 12, 7, 0, 20, 9, 8, Blocks.STONE.getDefaultState());
                        fill(world, o, 13, 7, 1, 19, 9, 7, Blocks.AIR.getDefaultState());
                    }
                    if (scene == Scene.ROCK) {
                        pool(world, o, 6);
                        fill(world, o, 6, 7, 4, 11, 8, 4, Blocks.AIR.getDefaultState());
                    }
                    if (scene == Scene.BANK) fill(world, o, 12, 7, 1, 12, 9, 7, Blocks.STONE.getDefaultState());
                    if (scene == Scene.PAIR) {
                        pool(world, o, 12);
                        fill(world, o, 8, 5, 13, 12, 6, 17, Blocks.WATER.getDefaultState());
                    }
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.FISHING_ROD));
                    inventory.selectedSlot = 0;
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(5);
                    player.getHungerManager().setSaturationLevel(0);
                    player.refreshPositionAndAngles(o.getX() + 11.5, o.getY() + 7, o.getZ() + 4.5, -90, 30);
                })
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (scene.told()) {
                        // STAGED: told of this world first, or its first look round would forget it again (F-27a14).
                        var knows = f.runtime.campaignForTest(f.id).knowledge();
                        knows.in(context.getWorld().getRegistryKey().getValue().toString());
                        for (int x = 14; x <= 18; x++) for (int z = 2; z <= 6; z++) knows.remember(WorldKnowledge.Kind.WATER, o.add(x, 6, z));
                    }
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - began[0] < 5) throw new GameTestException("Its first look round");
                    if (scene.told() && verdict[0] == null && f.runtime.campaignForTest(f.id).knowledge().all(WorldKnowledge.Kind.WATER).isEmpty())
                        verdict[0] = "STAGING ERROR: the pond it was told of forgotten";
                })
                .createAndAdd(() -> {
                    // Set once: a later try of this step only repeats it (F-22c181).
                    if (verdict[0] == null) verdict[0] = judge(f.player(), name, scene, lines, context.getTick() - began[0]);
                    if (verdict[0] == null) throw new GameTestException("Watching: " + (context.getTick() - began[0]));
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Null while it is watched, empty when it did as meant, else what went wrong. */
    private static String judge(ServerPlayerEntity player, String name, Scene scene, List<String> lines, long after) {
        long refused = lines.stream().filter(l -> l.contains("could not cast")).count();
        boolean asked = lines.stream().anyMatch(l -> l.startsWith(name + " goal at ") && l.contains("Fish for food"));
        boolean other = lines.stream().anyMatch(l -> l.startsWith(name + " goal at ") && !l.contains("Fish for food"));
        var hook = player.fishHook;
        boolean onWater = hook != null && (hook.getWorld().getFluidState(hook.getBlockPos()).isIn(FluidTags.WATER) || hook.getWorld().getFluidState(hook.getBlockPos().down()).isIn(FluidTags.WATER));
        long walks = lines.stream().filter(l -> l.startsWith(name + " native_goto ") && l.contains(PortalRunCampaign.TO_FISH_BY_MEMORY)).count();
        int last = -1;
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).startsWith(name + " native_goto ") && lines.get(i).contains(PortalRunCampaign.TO_FISH_BY_MEMORY)) last = i;
        boolean since = lines.stream().skip(last + 1).anyMatch(l -> l.startsWith(name + " goal at ") && !l.contains(" to fish") && !l.contains("Fish for food"));
        String failure;
        if (scene == Scene.SHUT) failure = walks > 2 ? "To the water it has seen a third time" : after < WITHIN ? null : walks == 0 ? "STAGING ERROR: never went to the water it has seen" : since ? "" : "Given nothing else since";
        else if (scene == Scene.ROCK) failure = asked || hook != null ? "A line thrown at water it can't see" : after < QUIET ? null : other ? "" : "Given nothing to do";
        else failure = onWater ? "" : after >= WITHIN ? "No line on the water" : null;
        if (failure == null) return null;
        String told = String.format("%s: %d ticks after, %d casts refused, %d walks to water it has seen, at %s, line %s", scene, after, refused, walks, player.getBlockPos().toShortString(), hook == null ? "in" : "out at " + hook.getBlockPos().toShortString());
        KindredMod.LOGGER.info("Fish-sight fixture: {}: {}", failure.isEmpty() ? "AS MEANT" : failure, told);
        return failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told + "; " + String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList()));
    }
}
