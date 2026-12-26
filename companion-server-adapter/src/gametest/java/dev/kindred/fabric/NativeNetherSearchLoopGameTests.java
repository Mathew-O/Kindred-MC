package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/**
 * The fortress search's explore loop and the clocks that missed it (F-25c6t). In E-40's e40c10 on 606 Echo, on "Find a
 * Nether fortress for blazes", stood within 6 blocks of one place for 44 minutes (16,781 steps): a climb above the lava
 * sea's floor (y 40) and a made way down to two under it completing by turns, its heading flipped by a fallback that
 * forgot the headings it had turned from, and no clock running (the campaign's watchdog held on the End leg, the leg's
 * own paused on a step with no headway).
 *
 * STAGED, every case: the player's goal (the End goal) and kit (stocked for the Nether), its crossing (a lit portal and a
 * pre-staged hall to come out in, as {@link NativeNetherLavaExploreGameTests}), its place, and the mobs (taken away each
 * second). LOOP's ground is a block dump of e40c10 606's Nether round (67, 40, 150), 41 by 20 by 41, read offline by RUNNER
 * 2 from the run's kept world (`claude/corpus-data-e40c10-replays-1221` at `7c53738e`): the ground as saved at the run's
 * end (tick 288000), Echo's own edits and all, not the exact ground at 12:46, and edits after the loop in it too; set at its
 * own heights (the floor rule is a height), its outer layer bedrock, each block in its default state. A first staging from
 * the seed's pristine terrain (an offline generated world) lacked Echo's edits, and from that untouched ground main got
 * out (one run, 16 net in 664 ticks): replaced, at the lead's word, as a staging correction; the pass condition unchanged.
 */
public final class NativeNetherSearchLoopGameTests implements FabricGameTest {
    /** Ticks watched after it is set in place: over one stuck spell's time (3,600). */
    static final int WATCH = 4800;
    /** LOOP's net gain that passes; CONTROL's. */
    static final int LOOP_GAIN = 16, CONTROL_GAIN = 48;
    /** The 606 box: its corner in the seed's coordinates, its size, and the loop's place in it. */
    private static final int BOX_X = 47, BOX_Y = 30, BOX_Z = 130, BOX_W = 41, BOX_H = 20, BOX_D = 41;
    private static final BlockPos LOOP_FEET = new BlockPos(67, 39, 149);
    /**
     * CONTROL's open ground: its floor's top at y 44, so its feet stand at 45, above the lava sea's floor (40). Its shell
     * {@value #OPEN} out each way, beyond far sight (128) and the 16 a frontier is taken past it, from where it starts and
     * from {@link #CONTROL_GAIN} out (amended after br7, F-25c6v: at 120 the far wall was within sight, so to a sight-based
     * search the ground was a box, not open; both sides).
     */
    private static final int OPEN = 200, OPEN_FEET_Y = 45;

    private enum Case { LOOP, CONTROL }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherSearchLoop", tickLimit = WATCH + 2400)
    public void onSeed606sGroundAtTheLavaSeasFloorItGainsGroundOrItsStallIsCounted(TestContext context) {
        nether(context, "Loopy", Case.LOOP);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherSearchOpen", tickLimit = WATCH + 2400)
    public void onOpenGroundTheSearchKeepsOneHeadingAndGainsGround(TestContext context) {
        nether(context, "Opener", Case.CONTROL);
    }

    /**
     * DONE: a player whose End goal is done (it has seen the End portal's frame), standing by, opens no stuck spell and
     * begins no move elsewhere in {@value #WATCH} ticks. STAGED: a lit portal (the campaign's portal done), the frame block
     * three ahead and seen by its own sight ({@code WorldKnowledge.look}).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherSearchDone", tickLimit = WATCH + 1200)
    public void aPlayerDoneWithItsEndGoalStandingByOpensNoStuckSpell(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 1100);
        int[] spellsAt = {-1};
        long[] set = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Waiter"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    // Facing east along the plot's floor, the frame three ahead of it.
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 20);
                    context.getWorld().setBlockState(at.add(3, 0, 0), Blocks.END_PORTAL_FRAME.getDefaultState());
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    BlockPos frame = context.getAbsolutePos(new BlockPos(6, 2, 7));
                    for (int i = 0; i < 40 && campaign.knowledge().count(WorldKnowledge.Kind.END_PORTAL_FRAME) == 0; i++)
                        campaign.knowledge().look(f.player(), frame, 2, 2, WorldKnowledge.Kind.END_PORTAL_FRAME);
                    context.assertTrue(campaign.knowledge().count(WorldKnowledge.Kind.END_PORTAL_FRAME) > 0, "The frame seen");
                })
                .createAndAdd(() -> {
                    String doing = progress(f);
                    context.assertTrue(doing.contains("found the End portal"), "Not done yet: " + doing);
                    spellsAt[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var campaign = f.runtime.campaignForTest(f.id);
                    context.assertTrue(campaign.stuckSpells() == spellsAt[0] && !campaign.relocatingForTest(),
                            "A stuck spell opened standing by: " + campaign.lastEvents(4) + "; " + progress(f));
                    if (context.getTick() - set[0] < WATCH) throw new GameTestException("Standing by");
                    KindredMod.LOGGER.info("Nether search loop (DONE): {} ticks standing by, no spell; {}", WATCH, progress(f));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        return f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(f.id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
    }

    private static void nether(TestContext context, String name, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 2300);
        BlockPos[] stand = new BlockPos[1], start = new BlockPos[1];
        long[] set = {-1};
        int[] spellsAt = {-1};
        List<String> headings = new ArrayList<>();
        var decided = new NativeNetherCoverageGameTests.Decided();
        double[] best = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    // Built before it sets out, where it will come out, with a lit portal to come out by (as the Nether
                    // explore fixture): its first tick in the Nether is in the hall.
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var preNether = context.getWorld().getServer().getWorld(World.NETHER);
                    stand[0] = NativeFortressWalkGameTests.standFor(lit);
                    forced(context, preNether, stand[0], 8);
                    NetherHall.build(context, preNether, stand[0], 4, 4, 1, Blocks.NETHERRACK.getDefaultState(), null, false);
                    NativeFortressWalkGameTests.portal(context, preNether, stand[0]);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + progress(f)))
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    // The scene east of the hall, clear of the crossing's portal, at its own heights.
                    int ox = stand[0].getX() + 40, oz = stand[0].getZ() - 20;
                    BlockPos feet = kase == Case.LOOP ? loopGround(context, nether, ox, oz) : openGround(context, nether, ox, oz);
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.fallDistance = 0;
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), 0);
                    start[0] = feet;
                    spellsAt[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                    set[0] = context.getTick();
                    Box scene = new Box(ox - 4, BOX_Y - 4, oz - 4, ox + Math.max(BOX_W, 2 * OPEN + 1) + 4, 90, oz + Math.max(BOX_D, 2 * OPEN + 1) + 4);
                    context.runAtEveryTick(() -> {
                        if (context.getTick() % 20 != 0) return;
                        for (var mob : nether.getEntitiesByClass(MobEntity.class, scene, m -> true)) mob.discard();
                    });
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    // A decided case gives its outcome first (F-25c6v's amendment): never "died" for a player its stop took away.
                    if (decided.again()) return;
                    context.assertTrue(player != null && player.isAlive(), name + " died");
                    String doing = progress(f);
                    var m = java.util.regex.Pattern.compile("(Explore|Make a way|Cut through) (north|south|east|west)").matcher(doing);
                    if (m.find() && (headings.isEmpty() || !headings.getLast().equals(m.group(2))) && headings.size() < 400) headings.add(m.group(2));
                    double gained = Math.hypot(player.getX() - start[0].getX(), player.getZ() - start[0].getZ());
                    best[0] = Math.max(best[0], gained);
                    var campaign = f.runtime.campaignForTest(f.id);
                    boolean spell = campaign.stuckSpells() > spellsAt[0];
                    long watched = context.getTick() - set[0];
                    boolean done = kase == Case.LOOP ? best[0] >= LOOP_GAIN || spell : best[0] >= CONTROL_GAIN;
                    if (!done && watched < WATCH) throw new GameTestException("Watching: " + doing);
                    KindredMod.LOGGER.info("Nether search loop ({}): best net {} blocks, spell {}, {} heading changes {}, {} ticks; {}",
                            kase, Math.round(best[0]), spell, Math.max(0, headings.size() - 1), headings.size() <= 12 ? headings : headings.subList(0, 12), watched, doing);
                    // Scored once, at its decision point (F-25c6v's amendment: decide once).
                    var headingsNow = List.copyOf(headings);
                    decided.once(() -> {
                        context.assertTrue(done, GameTestMessages.cap(kase + ": in " + WATCH + " ticks best net " + Math.round(best[0])
                                + " blocks (" + (kase == Case.LOOP ? LOOP_GAIN : CONTROL_GAIN) + " needed), spell " + spell + ", headings " + headingsNow + "; " + doing));
                        if (kase == Case.CONTROL) {
                            context.assertTrue(headingsNow.size() <= 2, GameTestMessages.cap("CONTROL turned more than once: " + headingsNow));
                        }
                    });
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Seed 606's ground set with its corner at {@code ox, BOX_Y, oz}, its outer layer bedrock; returns the loop's feet. */
    private static BlockPos loopGround(TestContext context, ServerWorld nether, int ox, int oz) {
        BlockPos min = new BlockPos(ox, BOX_Y, oz), max = new BlockPos(ox + BOX_W - 1, BOX_Y + BOX_H - 1, oz + BOX_D - 1);
        forced(context, nether, new BlockPos(ox + BOX_W / 2, BOX_Y, oz + BOX_D / 2), BOX_W / 2 + 2);
        FixtureGround.keep(context, nether, min, max);
        try (var in = NativeNetherSearchLoopGameTests.class.getResourceAsStream("/fixtures/e40c10-606-nether-box.txt.gz");
             var reader = new BufferedReader(new InputStreamReader(new GZIPInputStream(in), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                int props = line.indexOf('[');
                if (props > 0) line = line.substring(0, props); // The block alone: its properties left to its default state.
                int eq = line.indexOf('=');
                String[] xyz = line.substring(0, eq).split(",");
                int x = Integer.parseInt(xyz[0]) - BOX_X, y = Integer.parseInt(xyz[1]) - BOX_Y, z = Integer.parseInt(xyz[2]) - BOX_Z;
                boolean shell = x == 0 || y == 0 || z == 0 || x == BOX_W - 1 || y == BOX_H - 1 || z == BOX_D - 1;
                BlockState state = shell ? Blocks.BEDROCK.getDefaultState()
                        : Registries.BLOCK.get(Identifier.of("minecraft", line.substring(eq + 1))).getDefaultState();
                nether.setBlockState(min.add(x, y, z), state, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        } catch (java.io.IOException | NullPointerException e) {
            throw new GameTestException("The 606 box could not be read: " + e);
        }
        return min.add(LOOP_FEET.getX() - BOX_X, LOOP_FEET.getY() - BOX_Y, LOOP_FEET.getZ() - BOX_Z);
    }

    /** Open netherrack ground, {@value #OPEN} out each way from its middle, six high, in a bedrock shell; returns the middle's feet. */
    private static BlockPos openGround(TestContext context, ServerWorld nether, int ox, int oz) {
        int size = 2 * OPEN + 1;
        BlockPos min = new BlockPos(ox, OPEN_FEET_Y - 2, oz), max = new BlockPos(ox + size - 1, OPEN_FEET_Y + 7, oz + size - 1);
        forced(context, nether, new BlockPos(ox + OPEN, OPEN_FEET_Y, oz + OPEN), OPEN + 2);
        FixtureGround.keep(context, nether, min, max);
        for (BlockPos c : BlockPos.iterate(min, max)) {
            int x = c.getX() - ox, y = c.getY() - min.getY(), z = c.getZ() - oz;
            boolean shell = x == 0 || z == 0 || x == size - 1 || z == size - 1 || y == 0 || y == max.getY() - min.getY();
            BlockState state = shell ? Blocks.BEDROCK.getDefaultState() : y == 1 ? Blocks.NETHERRACK.getDefaultState() : Blocks.AIR.getDefaultState();
            nether.setBlockState(c, state, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        return new BlockPos(ox + OPEN, OPEN_FEET_Y, oz + OPEN);
    }

    /** The chunks round {@code p}, {@code r} out, held loaded until the case ends. */
    private static void forced(TestContext context, ServerWorld nether, BlockPos p, int r) {
        for (int cx = (p.getX() - r) >> 4; cx <= (p.getX() + r) >> 4; cx++)
            for (int cz = (p.getZ() - r) >> 4; cz <= (p.getZ() + r) >> 4; cz++) nether.setChunkForced(cx, cz, true);
        FixtureGround.whenDone(context, () -> {
            for (int cx = (p.getX() - r) >> 4; cx <= (p.getX() + r) >> 4; cx++)
                for (int cz = (p.getZ() - r) >> 4; cz <= (p.getZ() + r) >> 4; cz++) nether.setChunkForced(cx, cz, false);
        });
    }
}
