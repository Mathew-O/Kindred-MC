package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/**
 * The End leg's watchdog (F-25c6t1). On the way to the End the campaign's watchdog was held at 0, and the leg's own clock
 * paused on any step that gives out no headway, the fortress search's explore among them: in E-40's e40c10 on 606 Echo
 * stood within 6 blocks of one place 44 minutes with no stuck spell ({@code docs/evidence/F-25c6t.md}). Now the watchdog
 * is held only while the leg reports a headway, or its plan is done.
 *
 * STALL, STAGED: the player's goal (the End goal) and kit (stocked for the Nether), its crossing (a lit portal and a hall to
 * come out in, as {@link NativeNetherLavaExploreGameTests}), then its place: a sealed room of bedrock in the Nether, 5 by 3
 * by 5 inside, its feet at y {@value #FEET_Y} (above the lava sea's floor, 40, so no climb), the inside within one of the
 * watchdog's 8-block cells; mobs taken away each second. Nothing there can be gained, dug or walked out of, and no fortress
 * is known, so the leg is on "Find a Nether fortress", whose explore gives out no headway. It passes when a stuck spell is
 * counted within {@value #WATCH} ticks of being set there (the spell's {@code STUCK_TICKS}, 3,600, and 1,200 over).
 */
public final class NativeEndLegWatchdogGameTests implements FabricGameTest {
    /** Ticks watched after it is set in place: the stuck spell's time (3,600) and 1,200 over. */
    static final int WATCH = 4800;
    /** The sealed room's feet, inside its one cell (y 40 to 47). */
    static final int FEET_Y = 45;

    /** THIRD: the watchdog's clock, shortened for the case ({@code stuckTicksForTest}); the spells it waits for. */
    static final int THIRD_CLOCK = 300, THIRD_SPELLS = 3;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "endLegWatchdogStall", tickLimit = WATCH + 2400)
    public void sealedInOnTheFortressSearchItsStallIsCounted(TestContext context) {
        sealed(context, "Sealed", false);
    }

    /**
     * THIRD: as STALL, the watchdog's clock {@value #THIRD_CLOCK} ticks (STAGED, {@code stuckTicksForTest}), watched for
     * {@value #THIRD_SPELLS} of its spells. Every third spell the watchdog's move went home, which on the End leg is in
     * another world (the Overworld's place, walked to in the Nether). Asked: each move along where it is, never home
     * ({@link WatchdogSpells#assertAlong}); each carried on by the leg for its clock, not ended on its next pass
     * ({@link WatchdogSpells#assertMovesRunTheirClock}); and no two spells closer than its clock.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "endLegWatchdogThird", tickLimit = WATCH + 2400)
    public void sealedInOnTheEndLegItsThirdSpellMovesAlongNotHome(TestContext context) {
        sealed(context, "Thirded", true);
    }

    private static void sealed(TestContext context, String name, boolean third) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 2300);
        BlockPos[] stand = new BlockPos[1];
        long[] set = {-1};
        int[] spellsAt = {-1};
        int[] ticks = {-1};
        boolean[] logged = {false};
        BlockPos[] room = new BlockPos[1];
        var watchdog = WatchdogSpells.watch(context, name, () -> ticks[0], () -> f.player());
        var limit = new KeptLimit();
        var limit2 = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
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
                    // East of the hall, clear of the crossing's portal; the inside's corner on a cell's corner.
                    int ix = ((stand[0].getX() + 40) >> 3) << 3, iz = ((stand[0].getZ() - 16) >> 3) << 3;
                    BlockPos feet = sealedRoom(context, nether, ix, iz);
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.fallDistance = 0;
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), 0);
                    room[0] = feet;
                    if (third) f.runtime.campaignForTest(f.id).stuckTicksForTest(THIRD_CLOCK);
                    spellsAt[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                    set[0] = context.getTick();
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> { if (ticks[0] >= 0) ticks[0]++; });
                    Box scene = new Box(ix - 24, FEET_Y - 24, iz - 24, ix + 29, FEET_Y + 24, iz + 29);
                    context.runAtEveryTick(() -> {
                        if (context.getTick() % 20 != 0) return;
                        for (var mob : nether.getEntitiesByClass(MobEntity.class, scene, m -> true)) mob.discard();
                    });
                })
                .createAndAdd(() -> {
                    if (!third) return;
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), name + " died");
                    var dog = watchdog.spells();
                    if (dog.size() < THIRD_SPELLS && ticks[0] < WATCH) throw new GameTestException("Watching: " + dog.size() + " spell(s)");
                    KindredMod.LOGGER.info("End leg watchdog (THIRD): {} spell(s) in {} ticks: {}; moves ended {}", dog.size(), ticks[0],
                            WatchdogSpells.describe(dog), watchdog.describeMoveEnds());
                    limit2.holds(context, dog.size() == THIRD_SPELLS, GameTestMessages.cap("THIRD: " + dog.size() + " watchdog spell(s) in " + WATCH
                            + " ticks, " + THIRD_SPELLS + " wanted: " + WatchdogSpells.describe(dog) + "; " + progress(f)));
                    WatchdogSpells.assertAlong(context, dog);
                    watchdog.assertMovesRunTheirClock(context, dog, THIRD_CLOCK);
                    for (int i = 1; i < dog.size(); i++) {
                        context.assertTrue(dog.get(i).tick() - dog.get(i - 1).tick() >= THIRD_CLOCK, "No two spells closer than its clock: "
                                + WatchdogSpells.describe(dog));
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    if (third) return;
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), name + " died");
                    var campaign = f.runtime.campaignForTest(f.id);
                    boolean spell = campaign.stuckSpells() > spellsAt[0];
                    long watched = context.getTick() - set[0];
                    String doing = progress(f);
                    if (!spell && watched < WATCH) throw new GameTestException("Watching: " + doing);
                    if (!logged[0]) KindredMod.LOGGER.info("End leg watchdog (STALL): spell {}, {} ticks; {}", spell, watched, doing);
                    logged[0] = true;
                    limit.holds(context, spell, GameTestMessages.cap("STALL: no stuck spell in " + WATCH + " ticks sealed in; "
                            + campaign.lastEvents(4) + "; " + doing));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * DONE: a player whose End goal is done (it has seen the End portal's frame), standing by, opens no stuck spell and
     * begins no move elsewhere in {@value #WATCH} ticks. STAGED: a lit portal (the campaign's portal done), the frame block
     * three ahead and seen by its own sight ({@code WorldKnowledge.look}).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "endLegWatchdogDone", tickLimit = WATCH + 1200)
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
                    KindredMod.LOGGER.info("End leg watchdog (DONE): {} ticks standing by, no spell; {}", WATCH, progress(f));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        return f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(f.id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
    }

    /** A sealed bedrock room, 5 by 3 by 5 inside, its inside's corner at {@code ix, FEET_Y, iz}; returns its middle's feet. */
    private static BlockPos sealedRoom(TestContext context, ServerWorld nether, int ix, int iz) {
        BlockPos min = new BlockPos(ix - 1, FEET_Y - 1, iz - 1), max = new BlockPos(ix + 5, FEET_Y + 3, iz + 5);
        forced(context, nether, new BlockPos(ix + 2, FEET_Y, iz + 2), 8);
        FixtureGround.keep(context, nether, min, max);
        for (BlockPos c : BlockPos.iterate(min, max)) {
            boolean shell = c.getX() == min.getX() || c.getX() == max.getX() || c.getY() == min.getY() || c.getY() == max.getY()
                    || c.getZ() == min.getZ() || c.getZ() == max.getZ();
            BlockState state = shell ? Blocks.BEDROCK.getDefaultState() : Blocks.AIR.getDefaultState();
            nether.setBlockState(c, state, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        return new BlockPos(ix + 2, FEET_Y, iz + 2);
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
