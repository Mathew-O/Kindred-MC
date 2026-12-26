package dev.kindred.fabric;

import dev.kindred.core.factions.FactionPlay;
import dev.kindred.core.factions.FactionSettings;
import dev.kindred.core.factions.Territory;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a founder down a tunnel, its first claim out past the spawn exclusion, asks no faction walk from there:
 * a walk's leg ends 48 blocks on at its own height, inside the rock, where no route ends. Once it is up at the surface
 * a walk toward the claim is asked. On Factions seed 20261030 (M-06i2c) 919 faction legs were refused for no route in
 * the two arms of M-06i2a's seed comparison, and 15 of them ended where it could stand; with bases on, Kindred's refused
 * legs began below Y 50 215 times of 235, from its branch mine, and it held no land.
 *
 * Technical: staged 200 blocks from the world's spawn, inside a 250-block spawn exclusion, in a lit tunnel, sealed, four
 * blocks up a hill of stone 29 high that runs on 60 blocks past it toward its claim: 24 blocks of stone over it. It
 * has seen the sky on the hill's top first, as a player has before it goes down its mine. Its staged
 * inventory: 16 bread. No goal of its own. Asserted: its faction's choice is a claim outside the exclusion; in 1,200
 * ticks in the tunnel from its first faction decision there no faction walk is refused, and its faction decisions go on there; then, set at the surface above, a faction walk is asked within ten ticks of its first decision there.
 */
public final class NativeFactionUndergroundGameTests implements FabricGameTest {
    private static final FactionSettings PACK = FactionSettings.parse(Map.of("border", "60000000", "spawnExclusion", "250"));
    /** In the tunnel this long, as a founder in its branch mine is between its goal's steps. */
    private static final int BELOW = 1200;
    /** At the surface, a faction walk asked within this of its first faction decision there. */
    private static final int ASKED = 10;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "factionUnderground", tickLimit = 3000)
    public void downATunnelItAsksNoFactionWalkIntoTheRockAndAtTheSurfaceItDoes(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2900);
        var world = context.getWorld();
        var server = world.getServer();
        world.getChunk(200 >> 4, 8 >> 4);
        int ground = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, 200, 8);
        int floor = ground + 4;
        BlockPos stand = new BlockPos(200, floor, 8);
        long[] start = {-1};
        int[] walks = {-1};
        var limit = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Mason"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, new BlockPos(176, ground - 1, 0), new BlockPos(262, ground + 32, 16));
                    // A hill of stone on the flat ground, 29 high, running on 60 blocks east, toward its claim: the tunnel inside it.
                    for (int x = 178; x <= 260; x++) for (int z = 2; z <= 14; z++) for (int y = ground; y <= ground + 28; y++) {
                        world.setBlockState(new BlockPos(x, y, z), Blocks.STONE.getDefaultState());
                    }
                    // The tunnel, two high, running north and south, sealed at its ends, lit so that nothing spawns in it.
                    for (int z = 4; z <= 12; z++) for (int y = floor; y <= floor + 1; y++) world.setBlockState(new BlockPos(200, y, z), Blocks.AIR.getDefaultState());
                    for (int z = 4; z <= 12; z += 4) world.setBlockState(new BlockPos(200, floor, z), Blocks.TORCH.getDefaultState());
                })
                // The light settled: no sky's light in the sealed tunnel, the sky's on the hill's top.
                .createAndAdd(() -> context.assertTrue(world.getLightLevel(net.minecraft.world.LightType.SKY, stand) == 0
                        && world.getLightLevel(net.minecraft.world.LightType.SKY, new BlockPos(200, ground + 29, 8)) > 0, "The light settled"))
                .createAndAdd(() -> {
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.BREAD, 16));
                    // What it mined: four stacks of cobblestone, of which it keeps 64 and the rest is spare to sell.
                    for (int slot = 1; slot <= 4; slot++) player.getInventory().setStack(slot, new ItemStack(Items.COBBLESTONE, 64));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    // On the hill's top first, under the sky, as a player is before it goes down its mine: there it founds
                    // Red and chooses its first claim, a walk out of the exclusion.
                    player.refreshPositionAndAngles(200.5, ground + 29, 8.5, 0, 0);
                    context.assertTrue(!f.runtime.factionSawForTest(f.id), "Under the sky on the hill's top");
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NONE) == 1, "No goal");
                    f.runtime.factionsWorldForTest(PACK);
                    f.runtime.factionsTickForTest();
                    f.runtime.factions().clockForTest(-50 * 3_600_000L);
                    context.assertTrue(f.runtime.faction(f.source, player.getUuid(), "create", List.of("Red", "RED")).accepted(), "Mason founds Red");
                    f.runtime.factions().clockForTest(0);
                    var choice = f.runtime.factionChooseForTest(f.id);
                    context.assertTrue(choice != null && choice.kind() == FactionPlay.Kind.CLAIM, "A first claim chosen: " + choice);
                    context.assertTrue(Territory.Chunk.of(choice.target()).nearestToSpawn() >= PACK.spawnExclusion(),
                            "Its first claim outside the spawn exclusion: " + choice);
                    // Then down in the tunnel, its claim's walk chosen.
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.factionSawForTest(f.id), "Deep below the surface, by what it saw: 25 below where it saw the sky");
                    start[0] = server.getTicks();
                })
                .createAndAdd(() -> {
                    // Its first decision below comes at the decision interval; the watch is from there. From when it was set there, the second
                    // came at 1,201 ticks of 1,200, and the step tried again passed it (F-22c182).
                    var first = f.runtime.factionDecisionsForTest(f.id).stream().filter(t -> t > start[0]).findFirst();
                    limit.holds(context, first.isPresent() || server.getTicks() - start[0] <= BELOW, "A faction decision below within " + BELOW + " ticks");
                    context.assertTrue(first.isPresent() && server.getTicks() - first.get() >= BELOW, BELOW + " ticks in the tunnel from its first decision there");
                    int[] blocked = f.runtime.factionBlockedForTest(f.id);
                    if (walks[0] == -1) KindredMod.LOGGER.info("Underground fixture: {} faction walks refused, {} ended, in {} ticks below; move {}, at {}",
                            blocked[0], f.runtime.factionOverWaterForTest(f.id)[1], BELOW, f.runtime.factionMoveForTest(f.id), f.player().getBlockPos().toShortString());
                    context.assertTrue(blocked[0] == 0, "No faction walk refused into the rock: " + blocked[0] + " refused, at "
                            + f.player().getBlockPos().toShortString());
                    // Its faction play goes on below, decision after decision, though it asks no walk there: a sale or a claim
                    // where it stands is not held up while it mines (on seed 20261030, held so, its founders sold nothing).
                    var decisions = f.runtime.factionDecisionsForTest(f.id).stream().filter(t -> t >= first.get() && t <= first.get() + BELOW).toList();
                    int below = decisions.size();
                    if (walks[0] == -1) KindredMod.LOGGER.info("Underground fixture: its decisions below, ticks after it was set there: {}",
                            decisions.stream().map(t -> t - start[0]).toList());
                    walks[0] = -2;
                    limit.holds(context, below >= 2, "Its faction decisions go on below, after its first: " + below + " in " + BELOW + " ticks, every "
                            + FactionsPlayer.DECIDE_TICKS + " due");
                    int cobblestone = f.player().getInventory().count(Items.COBBLESTONE);
                    context.assertTrue(cobblestone == 64, "It sold its spare where it stands, below, and kept 64: " + cobblestone + " held");
                    // Up at the surface above, where it may walk on.
                    var player = f.player();
                    int top = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, 200, 8);
                    player.refreshPositionAndAngles(200.5, top, 8.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    walks[0] = f.runtime.factionOverWaterForTest(f.id)[1];
                    start[0] = server.getTicks();
                })
                .createAndAdd(() -> {
                    // Asked: under way now, or ended (done or refused) since it was set at the surface. Within a moment of its first faction
                    // decision there, which comes at the decision interval: counted from when it was set there, an interval's 600 ticks, the
                    // walk came at 602 in every play, and the step tried again passed it (F-22c181).
                    int[] blocked = f.runtime.factionBlockedForTest(f.id);
                    boolean asked = f.runtime.factionWalkingForTest(f.id) || f.runtime.factionOverWaterForTest(f.id)[1] > walks[0];
                    long now = server.getTicks();
                    var decided = f.runtime.factionDecisionsForTest(f.id).stream().filter(t -> t > start[0]).findFirst();
                    limit.holds(context, asked || decided.isEmpty() || now - decided.get() <= ASKED, "At the surface, a faction walk asked within " + ASKED
                            + " ticks of its first decision there, " + decided.map(t -> t - start[0]).orElse(-1L) + " ticks after it was up: none; move "
                            + f.runtime.factionMoveForTest(f.id) + ", " + blocked[0] + " refused, at " + f.player().getBlockPos().toShortString());
                    context.assertTrue(asked, "A faction walk asked at the surface");
                    KindredMod.LOGGER.info("Underground fixture: at the surface, its first decision {} ticks after it was up, its walk asked {} after it was up",
                            decided.map(t -> t - start[0]).orElse(-1L), now - start[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
