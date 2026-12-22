package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a GameTest that the player's plan is asked once per decision (F-25c6j8). The runtime evaluates a
 * player's candidates more than once in a tick (the attention scheduler's ROUTINE_GOALS and EQUIPMENT_READINESS
 * slices, the refresh before its native tick) and inspection evaluates them too, and each evaluation called the
 * campaign's stateful {@code next}: state counted per call was lost or counted twice. The sharpest case: the dig down
 * to a portal far below is given up after {@code MAX_DESCENT_REFUSALS} (2) refusals, so one refusal asked twice in a
 * tick gave it up.
 *
 * Technical: F-25c6j8, STAGED. The sealed scene of {@link NativeSealedPortalGameTests} (a lit portal 48 straight below,
 * no way down to it, the portal handed over as its own, the crossing kit and two iron picks, not earned here), with a
 * layer of barrier under the surface it stands on, which nothing may dig: every dig down to the portal is refused. The
 * player goes through the real runtime and scheduler ({@code startGoal}); nothing calls the campaign directly.
 *
 * Criteria (committed before any run; this commit is named in F-25c6j8's evidence), over {@value #WATCH} ticks:
 * <ul>
 *   <li>(a) Asker: at least two F-25c6k refusal lines ("dig down to the portal: not begun at …, refused" or
 *   "… refused (…); back to the walk and the made way") are logged for it, so the scene is exercised; and no two of
 *   them in the same server tick (one decision, one refusal).</li>
 *   <li>(b) Looker: once its first refusal is logged, its candidates are inspected {@value #LOOKS} times in one tick
 *   (the operator's {@code nativeCandidates}). In that tick no F-25c6k line is logged for it, and its campaign's
 *   progress line and stuck spells are the same after the looks as before them.</li>
 * </ul>
 */
public final class NativeAskedTwiceGameTests implements FabricGameTest {
    static final int WATCH = 2400;
    static final int LOOKS = 20;
    /** The chamber's floor below the surface, as the sealed scene's. */
    static final int DEPTH = 48;

    /** (a) Each refusal of the dig down is one decision's: never two in one tick. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "askedTwiceAsker", tickLimit = WATCH + 1200)
    public void eachRefusalOfTheDigDownIsOneDecision(TestContext context) {
        run(context, "Asker", false);
    }

    /** (b) Looking at its candidates does not advance its plan. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "askedTwiceLooker", tickLimit = WATCH + 1200)
    public void lookingAtItsCandidatesDoesNotAdvanceItsPlan(TestContext context) {
        run(context, "Looker", true);
    }

    private static void run(TestContext context, String name, boolean look) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        // Each F-25c6k refusal line of its own, with the server tick it was said in (said on the server thread).
        List<long[]> refusals = new CopyOnWriteArrayList<>();
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("askedTwice" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name + " dig down to the portal") || !line.contains("(F-25c6k)")) return;
                lines.add(server.getTicks() + ": " + line);
                if (line.contains("refused")) refusals.add(new long[] {server.getTicks()});
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = {0};
        long[] lookedAt = {-1};
        String[] lookSaid = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> scene(context, f, origin))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    // (b): the looks, in the tick after its first refusal.
                    if (look && lookedAt[0] < 0 && !refusals.isEmpty() && server.getTicks() > refusals.getFirst()[0]) {
                        var campaign = f.runtime.campaignForTest(f.id);
                        String before = campaign.progress() + " | spells " + campaign.stuckSpells();
                        int linesBefore = lines.size();
                        lookedAt[0] = server.getTicks();
                        for (int i = 0; i < LOOKS; i++) f.runtime.nativeCandidates(Actor.console(), f.id);
                        String after = campaign.progress() + " | spells " + campaign.stuckSpells();
                        List<String> during = lines.subList(linesBefore, lines.size()).stream()
                                .filter(l -> l.startsWith(lookedAt[0] + ": ")).toList();
                        lookSaid[0] = (before.equals(after) ? "" : "changed: " + before + " -> " + after + "; ")
                                + (during.isEmpty() ? "" : "said while looked at: " + during);
                    }
                    context.assertTrue(ticks[0] >= WATCH || look && lookedAt[0] >= 0, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    String summary = "Asked-twice fixture " + name + ": refusals at ticks "
                            + refusals.stream().map(r -> String.valueOf(r[0])).toList() + (look ? "; looked at " + lookedAt[0] + " " + lookSaid[0] : "");
                    KindredMod.LOGGER.info("{}", summary);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    if (look) {
                        context.assertTrue(lookedAt[0] >= 0, "Looked at once refused (none refused in " + WATCH + " ticks): " + lines);
                        context.assertTrue(lookSaid[0].isEmpty(), "Looking at its candidates " + LOOKS + " times left its plan as it was: " + lookSaid[0]);
                    } else {
                        context.assertTrue(refusals.size() >= 2, "Refused at least twice (the scene exercised): " + lines);
                        long distinct = refusals.stream().mapToLong(r -> r[0]).distinct().count();
                        context.assertTrue(distinct == refusals.size(), "One refusal a tick, each its own decision: " + lines);
                    }
                })
                .completeIfSuccessful();
    }

    /**
     * The sealed scene: a block of stone raised clear of the world's floor, the chamber and the frame lit in it
     * {@value #DEPTH} below the surface, no way down to it; under the surface a layer of barrier across the whole block.
     */
    private static void scene(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos[] origin) {
        var world = context.getWorld();
        BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
        int floor = o.getY() - DEPTH;
        FixtureGround.keep(context, new BlockPos(o.getX() - 6, floor - 2, o.getZ() - 6), new BlockPos(o.getX() + 6, o.getY() + 3, o.getZ() + 6));
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            for (int y = floor - 2; y <= o.getY() - 2; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.STONE.getDefaultState());
            // STAGED: the layer it stands on is barrier, which nothing may dig: every dig down is refused.
            world.setBlockState(new BlockPos(o.getX() + x, o.getY() - 1, o.getZ() + z), Blocks.BARRIER.getDefaultState());
            for (int y = o.getY(); y <= o.getY() + 3; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
        }
        for (int x = 0; x <= 2; x++) for (int z = -2; z <= 1; z++) for (int y = floor; y <= floor + 4; y++) {
            world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
        }
        BlockPos frame = new BlockPos(o.getX() + 1, floor, o.getZ() - 2);
        for (int a = 0; a <= 3; a++) {
            world.setBlockState(frame.south(a), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(a).up(4), Blocks.OBSIDIAN.getDefaultState());
        }
        for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.up(up), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(3).up(up), Blocks.OBSIDIAN.getDefaultState());
        }
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.south(a).up(up), portal, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        world.setTimeOfDay(1000);
        var player = f.player();
        player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
        player.setVelocity(Vec3d.ZERO);
        player.getInventory().clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        // STAGED: two iron picks, as the sealed scene's.
        player.getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
        player.getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
        var campaign = f.runtime.campaignForTest(f.id);
        campaign.portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
        campaign.digHeading(Direction.WEST);
    }
}
