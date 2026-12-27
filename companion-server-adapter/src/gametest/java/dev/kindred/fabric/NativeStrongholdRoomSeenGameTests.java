package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: an AI player looking through a stronghold for its portal room walks only to stone bricks it has seen
 * room above, not to a brick's top it cannot see from where it stands (F-25c6n3).
 *
 * Technical, STAGED: the player's memory holds where the eyes' flights crossed (as {@link NativeEndGameTests#remember}
 * stages a run that got that far, here with no End portal found), at the middle of a closed room built round it below
 * sea level: a floor of stone, walls and a roof of stone bricks ({@value #REACH} out each way, the roof {@value #ROOF}
 * up), and over the roof two layers of air (as much as the walk to a brick asks) sealed in stone, so the roof's bricks have room above them that no sight line
 * from inside reaches. Stocked with {@value #EYES} eyes, on the End goal: seeing the bricks near where the flights
 * crossed, below ground, its plan is the portal room's ("Find the portal room"). Inside, the only stone brick with air
 * over it is the roof, whose air it cannot see. {@code findRoom} asked for a walk toward a brick whose two cells above
 * read as air from the world: on main it walks to the roof's unseen top. Asserted over {@value #WATCH} ticks: its plan
 * reaches "Find the portal room" (not vacuous), and, while it stands in the room, never asks "Explore the stronghold for
 * the portal room" (a breach latched, not lost to the runner's retry). The room is kept and put back as the case ends.
 */
public final class NativeStrongholdRoomSeenGameTests implements FabricGameTest {
    /** The floor's reach round where it stands. */
    static final int REACH = 8;
    /** The roof, over its floor. */
    static final int ROOF = 5;
    /** Ticks watched once the goal is begun. */
    static final int WATCH = 800;
    /** Eyes carried: enough that no stage before the portal room asks for more. */
    static final int EYES = 12;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "strongholdRoomSeen", tickLimit = 1600)
    public void aStrongholdBricksUnseenTopIsNotWalkedToForThePortalRoom(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] middle = new BlockPos[1];
        long[] begun = {-1};
        boolean[] room = {false};
        String[] breach = {null};
        StringBuilder steps = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Delver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos feet = context.getAbsolutePos(new BlockPos(3, 2, 3));
                    context.assertTrue(feet.getY() + ROOF + 3 < world.getSeaLevel(), "Below sea level: " + feet.getY());
                    int out = REACH + 2;
                    FixtureGround.keep(context, feet.add(-out, -1, -out), feet.add(out, ROOF + 3, out));
                    for (BlockPos at : BlockPos.iterate(feet.add(-out, -1, -out), feet.add(out, ROOF + 3, out))) {
                        int x = at.getX() - feet.getX(), y = at.getY() - feet.getY(), z = at.getZ() - feet.getZ();
                        boolean ring = Math.abs(x) == out || Math.abs(z) == out;
                        boolean wall = Math.abs(x) == REACH + 1 || Math.abs(z) == REACH + 1;
                        net.minecraft.block.BlockState put;
                        if (y == ROOF + 3 || ring) put = Blocks.STONE.getDefaultState();             // the seal over the roof
                        else if (y > ROOF) put = Blocks.AIR.getDefaultState();                      // the roof's unseen room, two high
                        else if (y == ROOF) put = Blocks.STONE_BRICKS.getDefaultState();           // the roof
                        else if (y == -1) put = Blocks.STONE.getDefaultState();                    // the floor, not brick
                        else if (wall) put = Blocks.STONE_BRICKS.getDefaultState();                // the walls
                        else put = Blocks.AIR.getDefaultState();
                        world.setBlockState(at, put);
                    }
                    middle[0] = feet;
                    remember(f, feet);
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(1, new ItemStack(Items.ENDER_EYE, EYES));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 16));
                    inventory.setStack(3, new ItemStack(Items.IRON_PICKAXE));
                    world.setTimeOfDay(1000);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    begun[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long since = context.getTick() - begun[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(since).append(": ").append(progress).append("; ");
                    }
                    if (!room[0] && progress.contains("Find the portal room")) {
                        room[0] = true;
                        KeptLimit.took("stronghold room seen, its plan at the portal room", since, WATCH);
                    }
                    BlockPos at = player.getBlockPos();
                    boolean inside = Math.abs(at.getX() - middle[0].getX()) <= REACH && Math.abs(at.getZ() - middle[0].getZ()) <= REACH
                            && at.getY() >= middle[0].getY() && at.getY() < middle[0].getY() + ROOF;
                    if (breach[0] == null && inside && progress.contains("Explore the stronghold for the portal room")) {
                        breach[0] = "Asked for a brick's top it cannot see, " + since + " ticks in, at " + at.toShortString() + ": ";
                    }
                    context.assertTrue(breach[0] == null, GameTestMessages.cap(breach[0] + steps));
                    if (since < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + progress);
                    context.assertTrue(room[0], GameTestMessages.cap("Its plan reached the portal room: " + steps));
                    KindredMod.LOGGER.info("Stronghold-room-seen fixture: {} ticks watched, at {}; {}", since, at.toShortString(),
                            GameTestMessages.cap(steps.toString()));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Where the eyes' flights crossed, pinned, and its Overworld portal, as a run that got that far would recall them; no End portal found yet. */
    private static void remember(NativePaidSkillsGameTests.Fixture f, BlockPos at) {
        var memory = new PlayerMemoryStore.Memory();
        // The portal it went through to the Nether and back, far off (as NativeEndGameTests.remember has it): the leg
        // toward the End portal is under way, not the run's first stages.
        memory.overworldPortal = new PlayerMemoryStore.Place("minecraft:overworld", at.getX() - 500, at.getY() + 60, at.getZ());
        memory.stronghold = new double[] {at.getX() + 0.5, at.getZ() + 0.5};
        memory.pinned = true;
        try {
            var folder = f.directory.resolve("memory");
            java.nio.file.Files.createDirectories(folder);
            java.nio.file.Files.writeString(folder.resolve(f.id + ".json"), new com.google.gson.Gson().toJson(memory));
        } catch (java.io.IOException failed) {
            throw new AssertionError("Memory fixture could not be written", failed);
        }
    }
}
