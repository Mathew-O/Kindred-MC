package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: in the Nether with no pickaxe, a player whose climb has come up under the roof climbs no more: it digs down and away by hand.
 *
 * Technical: F-25c4ir, after e40c21's and e40c22's three players who stood under the roof for 391 minutes.
 * <ul>
 * <li>ROOF: the moment 202 Echo was kept in at tick 206,740, played again by the replay harness, its mobs as kept. The kept box ends eight blocks under its feet; STAGED under it,
 * {@value #UNDER_IT} more of netherrack, walled. {@value #DOWN} or more below where it began, alive, within {@value #WITHIN} ticks of its climb's end,
 * and no climb away after that. With no end said, within that and {@value #WAITS} more: a whole spell
 * with no headway runs out before its move begins.</li>
 * <li>UNDER, STAGED: shut in netherrack {@value #BEGINS} under a flat bedrock roof, no pickaxe, 64 netherrack; its leg's move elsewhere begun as after a spell with no headway, and
 * again as each ends. {@value #DOWN} or more below where its climb ended, alive, within {@value #WITHIN} ticks, and no climb away between.</li>
 * <li>LAKE, a guard: as UNDER, begun {@value #LAKE_BEGINS} under the roof, with a lake of lava {@value #LAKE} below that and {@value #LAKE_OUT} out every way, and single sources
 * shut in rock about it. Never in lava, and alive, at {@value #WITHIN} ticks.</li>
 * </ul>
 */
public final class NativeNetherRoofGameTests implements FabricGameTest {
    static final int DOWN = 16, WITHIN = 6000, WAITS = 4200, BEGINS = 12, LAKE_BEGINS = 4, LAKE = 8, LAKE_OUT = 10, UNDER_IT = 14, OUT = 20, DEEP = 32;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherRoofUnder", tickLimit = 7000)
    public void underTheRoofItDigsDownAndAway(TestContext context) { run(context, "Roofed", false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherRoofLake", tickLimit = 7000)
    public void overALakeOfLavaItDigsIntoNone(TestContext context) { run(context, "Laked", true); }

    /** e40c22, seed 202, {@code replays/world/Echo-206740}: as kept, with its ground. */
    @GameTest(templateName = "kindred_gametest:f25c4ir/echo-206740", batchId = "netherRoofEcho", tickLimit = 11000)
    public void whereEchoStoodUnderTheRoofItDigsDown(TestContext context) {
        com.google.gson.JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest")
                    .flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/f25c4ir/echo-206740.json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The kept moment could not be read", unreadable);
        }
        int[] t = {0}, from = {0}, low = {999}, high = {0}, ended = {-1};
        String[] verdict = {null};
        List<String> lines = watch(context);
        ReplayGameTests.play(context, replay, "f25c4ir-echo-206740", 1, WAITS + WITHIN + 200, body -> {
            from[0] = body.getBlockY();
            BlockPos corner = body.getBlockPos().add(-16, -8, -16);
            var world = body.getServerWorld();
            FixtureGround.keep(context, world, corner.add(-1, -UNDER_IT - 1, -1), corner.add(33, -1, 33));
            for (int x = -1; x <= 33; x++) for (int y = -UNDER_IT - 1; y < 0; y++) for (int z = -1; z <= 33; z++) {
                boolean wall = x < 0 || z < 0 || x == 33 || z == 33 || y == -UNDER_IT - 1;
                world.setBlockState(corner.add(x, y, z), (wall ? Blocks.BARRIER : Blocks.NETHERRACK).getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
            FixtureGround.whenDone(context, () -> FixtureGround.restore(context));
        }, body -> {
            if (verdict[0] != null) return verdict[0];
            t[0]++;
            boolean died = body.isDead() || body.getHealth() <= 0;
            low[0] = Math.min(low[0], body.getBlockY());
            high[0] = Math.max(high[0], body.getBlockY());
            if (ended[0] < 0 && lines.stream().anyMatch(l -> l.contains("can climb no higher"))) ended[0] = t[0];
            boolean again = climbedAgain(lines), late = ended[0] < 0 ? t[0] >= WAITS + WITHIN : t[0] - ended[0] >= WITHIN, down = from[0] - body.getBlockY() >= DOWN;
            if (!died && !again && !down && !late) return null;
            verdict[0] = died ? "Died" : again ? "Climbed away again" : down ? "" : "Not " + DOWN + " down";
            KindredMod.LOGGER.info("Nether roof fixture (ECHO): {}: {} ticks, its climb over at {}, began at {}, highest {}, lowest {}, health {}; {}", verdict[0].isEmpty() ? "AS MEANT" : verdict[0], t[0], ended[0], from[0], high[0],
                    low[0], died ? 0 : body.getHealth(), ours(lines));
            return verdict[0];
        });
    }

    /** Every line of this change's own, and of a climb away it takes up: one player plays in each of these batches. */
    private static List<String> watch(TestContext context) {
        List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("netherRoof", null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("F-25c4ir") || line.contains(" goal at ") && line.contains(" - climb away from here")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }

    private static String ours(List<String> lines) { return String.join("; ", lines.stream().filter(l -> l.startsWith("F-25c4ir")).limit(6).toList()); }

    /** A climb away taken up after the climb's end was said and before it was said that it may climb again. */
    private static boolean climbedAgain(List<String> lines) {
        boolean over = false;
        for (String line : List.copyOf(lines)) {
            if (line.startsWith("F-25c4ir")) over = line.contains("can climb no higher");
            else if (over && line.contains("climb away from here")) return true;
        }
        return false;
    }

    private static BlockState at(boolean lake, int x, int y, int z, int begins) {
        if (Math.abs(x) == OUT || Math.abs(z) == OUT || y >= 0 || y == -DEEP) return Blocks.BEDROCK.getDefaultState();
        int feet = -begins;
        if (x == 0 && z == 0 && (y == feet || y == feet + 1)) return Blocks.AIR.getDefaultState();
        if (lake) {
            int top = feet - LAKE;
            if (y <= top && y > top - 3 && Math.abs(x) <= LAKE_OUT && Math.abs(z) <= LAKE_OUT) return Blocks.LAVA.getDefaultState();
            // Single sources shut in rock: every fifth cell each way, two and five under the feet, none beside where it begins.
            if ((y == feet - 2 || y == feet - 5) && Math.floorMod(x + (y == feet - 2 ? 0 : 2), 5) == 3 && Math.floorMod(z, 5) == 0) return Blocks.LAVA.getDefaultState();
        }
        return Blocks.NETHERRACK.getDefaultState();
    }

    private static void run(TestContext context, String name, boolean lake) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 6900);
        List<String> lines = watch(context);
        int begins = lake ? LAKE_BEGINS : BEGINS;
        BlockPos[] roof = {null};
        long[] set = {-1};
        int[] ended = {999}, high = {0}, low = {999}, moves = {0};
        boolean[] lava = {false};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    ServerWorld nether = context.getWorld().getServer().getWorld(World.NETHER);
                    BlockPos plot = context.getAbsolutePos(BlockPos.ORIGIN);
                    BlockPos r = roof[0] = new BlockPos(plot.getX(), 100, plot.getZ());
                    for (int x = (r.getX() - OUT) >> 4; x <= (r.getX() + OUT) >> 4; x++) for (int z = (r.getZ() - OUT) >> 4; z <= (r.getZ() + OUT) >> 4; z++) nether.setChunkForced(x, z, true);
                    FixtureGround.keep(context, nether, r.add(-OUT, -DEEP, -OUT), r.add(OUT, 1, OUT));
                    FixtureGround.whenDone(context, () -> {
                        FixtureGround.restore(context);
                        for (int x = (r.getX() - OUT) >> 4; x <= (r.getX() + OUT) >> 4; x++) for (int z = (r.getZ() - OUT) >> 4; z <= (r.getZ() + OUT) >> 4; z++) nether.setChunkForced(x, z, false);
                    });
                    for (int x = -OUT; x <= OUT; x++) for (int y = -DEEP; y <= 1; y++) for (int z = -OUT; z <= OUT; z++)
                        nether.setBlockState(r.add(x, y, z), at(lake, x, y, z, begins), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
                    var player = f.player();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    var inventory = player.getInventory();
                    for (int s = 0; s < 36; s++) inventory.setStack(s, ItemStack.EMPTY);
                    inventory.insertStack(new ItemStack(Items.NETHERRACK, 64));
                    inventory.insertStack(new ItemStack(Items.COOKED_BEEF, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos feet = r.down(begins);
                    player.teleport(nether, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> { if (f.player().age <= 80 || f.player().getServerWorld().getRegistryKey() != World.NETHER || !f.player().isOnGround()) throw new GameTestException("Settling"); })
                .createAndAdd(() -> {
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - set[0];
                    boolean dead = player == null || !player.isAlive();
                    if (!dead) {
                        for (var other : player.getServerWorld().getEntitiesByClass(MobEntity.class, new Box(roof[0]).expand(48), m -> true)) other.discard();
                        lava[0] |= player.isInLava();
                        high[0] = Math.max(high[0], player.getBlockY());
                        low[0] = Math.min(low[0], player.getBlockY());
                        var campaign = f.runtime.campaignForTest(f.id);
                        if (!campaign.movingElsewhereForTest()) {
                            campaign.legMoveForTest(player, roof[0].add(OUT - 4, -begins, 3));
                            moves[0]++;
                        }
                        if (ended[0] == 999 && lines.stream().anyMatch(l -> l.contains("can climb no higher"))) ended[0] = player.getBlockY();
                    }
                    if (verdict[0] == null) {
                        boolean down = !dead && (ended[0] != 999 ? ended[0] : roof[0].getY() - begins) - player.getBlockY() >= DOWN;
                        String failure = dead ? "Died" : lava[0] ? "In the lava" : climbedAgain(lines) ? "Climbed away again" : !lake && down ? "" : t < WITHIN ? null : lake ? "" : "Not " + DOWN + " down";
                        if (failure == null) throw new GameTestException("Watching: " + t);
                        String told = String.format(Locale.ROOT, "%d ticks, %d moves; began at %d, highest %d, its climb ended at %d, lowest %d; %s; %s", t, moves[0], roof[0].getY() - begins, high[0], ended[0],
                                low[0], dead ? "-" : player.getBlockPos().subtract(roof[0]).toShortString() + " " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress(), ours(lines));
                        KindredMod.LOGGER.info("Nether roof fixture ({}): {}: {}", lake ? "LAKE" : "UNDER", failure.isEmpty() ? "AS MEANT" : failure, told);
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
