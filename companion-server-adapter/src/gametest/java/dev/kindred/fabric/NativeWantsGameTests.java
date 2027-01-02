package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a player with no goal and nothing to fight with, a tree in sight, gets itself a sword when wants are
 * switched on, and does as it always did when they are not.
 *
 * Technical: E-73 slice 2's first staged pair. Authored choices, not goals of the player's own. Everything placed and
 * given is the fixture's.
 */
public final class NativeWantsGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsOn", tickLimit = 6000)
    public void switchedOnAnUnarmedPlayerWithNoGoalGetsItselfASword(TestContext context) {
        play(context, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "wantsOff", tickLimit = 2000)
    public void switchedOffItMakesNothing(TestContext context) {
        play(context, false);
    }

    private static void play(TestContext context, boolean on) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, on ? 5800 : 1800);
        long[] from = {0};
        ExperienceTap[] tap = new ExperienceTap[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Wanter"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos o = context.getAbsolutePos(new BlockPos(8, 0, 8));
                    FixtureGround.keep(context, o.add(-8, -1, -8), o.add(20, 12, 20));
                    for (int x = -8; x <= 20; x++) for (int z = -8; z <= 20; z++) {
                        world.setBlockState(o.add(x, -1, z), Blocks.GRASS_BLOCK.getDefaultState());
                        for (int y = 0; y <= 12; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    for (int y = 0; y <= 3; y++) world.setBlockState(o.add(6, y, 2), Blocks.OAK_LOG.getDefaultState());
                    for (BlockPos leaf : BlockPos.iterate(o.add(4, 3, 0), o.add(8, 4, 4))) {
                        if (world.getBlockState(leaf).isAir()) world.setBlockState(leaf, Blocks.OAK_LEAVES.getDefaultState());
                    }
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(3, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 2.5, -90, 0);
                    f.runtime.wantsForTest(on);
                    if (on) tap[0] = NativeExperienceGameTests.record(f, "staged_unarmed");
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    from[0] = world.getTime();
                })
                .createAndAdd(() -> {
                    var inventory = f.player().getInventory();
                    boolean sword = false;
                    for (int slot = 0; slot < inventory.size(); slot++) if (inventory.getStack(slot).isIn(ItemTags.SWORDS)) sword = true;
                    if (on) context.assertTrue(sword, "A sword: " + inventory.main + "; " + f.runtime.nativeLastResult(f.id));
                    else {
                        context.assertTrue(!sword, "Nothing made unasked: " + inventory.main);
                        context.assertTrue(context.getWorld().getTime() - from[0] >= 1200, "Watching");
                    }
                })
                .createAndAdd(() -> context.assertTrue(!on || !f.runtime.wantBegunForTest(f.id).equals("defence"), "Armed, it holds that want no longer"))
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("E-73 wants {}: {}; {}", on ? "on" : "off", f.player().getInventory().main.stream().filter(s -> !s.isEmpty()).toList(),
                            f.runtime.nativeLastResult(f.id));
                    if (on) {
                        f.runtime.recordExperience(null);
                        var events = NativeExperienceGameTests.readBack(context, f, tap[0], "Wanter");
                        // Every want begun has an ending or says it is unknown, but the last, still open as the record closes.
                        var begins = events.stream().filter(e -> e.get("kind").getAsString().equals("decision") && e.get("intention").getAsString().startsWith("want:")).toList();
                        var ends = events.stream().filter(e -> e.get("kind").getAsString().equals("outcome") && !e.get("outcomeOf").isJsonNull()).toList();
                        long silent = begins.stream().filter(b -> ends.stream().noneMatch(e -> e.get("outcomeOf").getAsLong() == b.get("sequence").getAsLong())).count();
                        context.assertTrue(silent <= 1, "At most the last left open: " + silent + " of " + begins.size());
                        context.assertTrue(ends.stream().anyMatch(e -> e.get("intention").getAsString().equals("want:defence") && !e.get("result").isJsonNull()
                                && e.get("result").getAsString().equals("completed")), "The sword's want ends met: " + ends);
                        KindredMod.LOGGER.info("E-73 wants endings: {} begun, {} silent; {}", begins.size(), silent,
                                ends.stream().filter(e -> e.get("intention").getAsString().startsWith("want:")).map(e -> e.get("intention").getAsString() + " " + e.get("result")).toList());
                        var started = events.stream()
                                .filter(e -> e.has("privileged") && e.getAsJsonObject("privileged").has("choice"))
                                .map(e -> e.getAsJsonObject("privileged").getAsJsonObject("choice"))
                                .filter(c -> c.get("kind").getAsString().equals("want:defence")).findFirst().orElse(null);
                        context.assertTrue(started != null && started.getAsJsonArray("wants").asList().stream()
                                .allMatch(w -> w.getAsJsonObject().get("source").getAsString().equals("own_state"))
                                && started.getAsJsonArray("wants").asList().stream().map(w -> w.getAsJsonObject())
                                .anyMatch(w -> w.get("outcome").getAsString().equals("taken") && w.get("want").getAsString().equals("defence")),
                                "The want written down, with every offer and what became of it: " + started);
                        KindredMod.LOGGER.info("E-73 wants recorded: {}", started);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
