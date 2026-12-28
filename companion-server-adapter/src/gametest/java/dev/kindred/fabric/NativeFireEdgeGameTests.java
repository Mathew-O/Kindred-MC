package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.test.TimedTaskRunner;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * In plain terms: an AI player standing in the edge of a fire steps out of it. It does not take it for a burn that has only to run
 * out, and stand there until it dies; and one beside a fire that does not touch it goes on with what it is doing.
 *
 * Technical: F-25c6n5d, a fault of F-25c6n5a's. {@code PlayerRuntime.alightOnly}, "alight and nothing more", asked for fire only at
 * the feet's own cell, and by it "no step aside, which puts out nothing". Vanilla burns a body whose box is in a fire's cell. In
 * e40c12r (main 6927f5d8) 303 Sol died twice at 107, 67, -83: fire to the north, west and north-west, its fire ticks rising (218 to
 * 292; 216 to 242), its rest to heal given and called off every tick, the cell to its east free.
 *
 * STAGED in the Nether, a closed room, its floor two of netherrack in a shell of bedrock (F-22c253: alight and nothing more it goes on with its goal since F-25c6i28, and had dug out
 * through the floor into the world's own lava), the cells about it as recorded there: those three fires, on netherrack; no floor to
 * the south, south-east and south-west; ground to the east and north-east. 16 health, food 19, nothing to eat, a goal running.
 * Not as recorded: the goal (its portal's), and where in its cell it stood, which was not kept.
 *
 * Criteria, fixed before any run:
 * <ul>
 * <li>Fireside: a tenth of a block into the west and north fires. Out of every fire within {@value #OUT} ticks, and alive at
 * {@value #WATCH}. Kept if main fails at least 7 of 10; the change at least 19 of 20.</li>
 * <li>Nearby, the guard: in the middle of the same cell, no fire touching it. No hazard spell and not alight while it stands
 * in that cell, over at most {@value #WATCH} ticks. Main at least 9 of 10, the change at least 19 of 20.</li>
 * <li>Cornered, asked for by the lead: Fireside with walls two high to the east and north-east, so no cell of the eight to step to.
 * Judged as Fireside. The change at least 19 of 20; main's count reported. Since F-25c6i28 a guard only: with F-25c6n5d taken out it fails 3 of 10, Fireside 7 (F-22c253).</li>
 * </ul>
 */
public final class NativeFireEdgeGameTests implements FabricGameTest {
    private static final int OUT = 60, WATCH = 400;

    /** What a test stages: the fixture, the Nether, the player's feet cell, its hazard spell lines, and the runner to add to. */
    private record Stage(NativePaidSkillsGameTests.Fixture f, ServerWorld nether, BlockPos feet, List<String> lines, TimedTaskRunner runner) { }

    /**
     * A closed room in the Nether, netherrack in bedrock, round its feet cell; {@code ground} lays the cells about the feet; the
     * player set at the feet cell plus ({@code ox}, {@code oz}), and a goal begun.
     */
    private static Stage stage(TestContext context, String name, BiConsumer<ServerWorld, BlockPos> ground, double ox, double oz) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1300);
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("fireEdge-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " hazard spell") || line.startsWith(name + " alight out of the lava")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
        BlockPos above = context.getAbsolutePos(new BlockPos(3, 3, 3));
        BlockPos feet = new BlockPos(above.getX(), 70, above.getZ());
        var runner = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, nether, feet.add(-6, -3, -6), feet.add(6, 4, 6));
                    for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) for (int dy = -3; dy <= 4; dy++) {
                        boolean shell = Math.abs(dx) == 6 || Math.abs(dz) == 6 || dy == -3 || dy == 4;
                        nether.setBlockState(feet.add(dx, dy, dz), (shell ? Blocks.BEDROCK : dy <= -1 ? Blocks.NETHERRACK : Blocks.AIR).getDefaultState());
                    }
                    ground.accept(nether, feet);
                    int cx = feet.getX() >> 4, cz = feet.getZ() >> 4;
                    nether.setChunkForced(cx, cz, true);
                    FixtureGround.whenDone(context, () -> nether.setChunkForced(cx, cz, false));
                    var body = f.runtime.nativeBody(f.id).orElseThrow();
                    body.setPortalTravelAuthorized(true);
                    nether.getChunkManager().addTicket(net.minecraft.server.world.ChunkTicketType.PORTAL, new net.minecraft.util.math.ChunkPos(feet), 3, feet);
                    context.assertTrue(body.entity().teleport(nether, feet.getX() + ox, feet.getY(), feet.getZ() + oz, java.util.Set.of(), 0, 0),
                            "STAGED into the Nether");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld() == nether && f.player().isOnGround(), "Standing in the Nether"))
                .createAndAdd(() -> {
                    f.runtime.syncNativeDimensionAfterTransit(f.id);
                    var player = f.player();
                    context.assertTrue(player.getBlockPos().equals(feet), "Its middle over the staged cell: " + player.getBlockPos().toShortString());
                    context.assertTrue(!player.isInLava(), "Clear of the lava");
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.NETHERRACK, 32));
                    player.setHealth(16);
                    player.getHungerManager().setFoodLevel(19);
                    player.getHungerManager().setSaturationLevel(0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                });
        return new Stage(f, nether, feet, lines, runner);
    }

    private static void finish(TestContext context, Stage s) {
        s.runner()
                .createAndAdd(() -> s.f().runtime.stop())
                .createAndAdd(() -> context.assertTrue(s.f().runtime.shutdownComplete(), "Stopped"))
                .completeIfSuccessful();
    }

    private static void fires(ServerWorld nether, BlockPos feet) {
        for (int[] c : new int[][] {{0, -1}, {-1, 0}, {-1, -1}}) nether.setBlockState(feet.add(c[0], 0, c[1]), Blocks.FIRE.getDefaultState());
        for (int dx = -1; dx <= 1; dx++) for (int dy = -2; dy <= -1; dy++) nether.setBlockState(feet.add(dx, dy, 1), Blocks.AIR.getDefaultState());
    }

    /** Whether its body is in a fire's cell, as vanilla asks before it burns one. */
    private static boolean inFire(net.minecraft.server.network.ServerPlayerEntity player) {
        return BlockPos.stream(player.getBoundingBox().contract(1.0E-5)).anyMatch(cell -> player.getServerWorld().getBlockState(cell).isOf(Blocks.FIRE));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fireEdge", tickLimit = 1400)
    public void inTheEdgeOfAFireItStepsOutOfIt(TestContext context) { inTheEdge(context, "Fireside", NativeFireEdgeGameTests::fires); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fireEdgeCornered", tickLimit = 1400)
    public void inTheEdgeOfAFireWithNowhereToStepItPutsItOut(TestContext context) {
        inTheEdge(context, "Cornered", (nether, feet) -> {
            fires(nether, feet);
            for (int dz = -1; dz <= 0; dz++) for (int dy = 0; dy <= 1; dy++) nether.setBlockState(feet.add(1, dy, dz), Blocks.NETHERRACK.getDefaultState());
        });
    }

    private static void inTheEdge(TestContext context, String name, BiConsumer<ServerWorld, BlockPos> ground) {
        var s = stage(context, name, ground, 0.2, 0.2);
        int[] watched = {0}, out = {-1};
        boolean[] dead = {false}, told = {false};
        float[] health = {0};
        s.runner()
                .createAndAdd(() -> {
                    var player = s.f().player();
                    watched[0]++;
                    dead[0] |= !player.isAlive();
                    if (!dead[0]) health[0] = player.getHealth();
                    if (out[0] < 0 && !dead[0] && !inFire(player)) out[0] = watched[0];
                    context.assertTrue(dead[0] || watched[0] >= WATCH, "Watched " + watched[0]);
                })
                .createAndAdd(() -> {
                    String said = "out of the fire at " + out[0] + " ticks, dead " + dead[0] + " by " + watched[0] + ", health " + health[0];
                    if (!told[0]) KindredMod.LOGGER.info("Fire edge ({}): {}", name, said);
                    told[0] = true;
                    context.assertTrue(out[0] >= 0 && out[0] <= OUT && !dead[0], said + "; " + s.lines());
                });
        finish(context, s);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fireEdgeNearby", tickLimit = 1400)
    public void besideAFireThatDoesNotTouchItItGoesOn(TestContext context) {
        var s = stage(context, "Nearby", NativeFireEdgeGameTests::fires, 0.5, 0.5);
        int[] watched = {0};
        boolean[] alight = {false}, gone = {false};
        s.runner()
                .createAndAdd(() -> {
                    var player = s.f().player();
                    watched[0]++;
                    gone[0] |= !player.getBlockPos().equals(s.feet());
                    if (!gone[0]) alight[0] |= player.isOnFire();
                    context.assertTrue(gone[0] || watched[0] >= WATCH, "Watched " + watched[0]);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Fire edge (Nearby): went on {} at {} ticks, alight {}, lines {}", gone[0], watched[0], alight[0], s.lines());
                    context.assertTrue(!alight[0] && s.lines().isEmpty(), "No hazard beside a fire that does not touch it: alight " + alight[0] + ", " + s.lines());
                });
        finish(context, s);
    }
}
