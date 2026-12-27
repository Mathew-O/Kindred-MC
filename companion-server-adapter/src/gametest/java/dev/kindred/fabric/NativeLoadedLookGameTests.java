package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * In plain terms: hurt and unfed, a player looks for its portal, or for the blaze that hurt it, only as far as there is ground loaded
 * to look over.
 *
 * Technical: F-25c4eo2. STAGED, over the Nether's roof, where nothing stands in a line: the player on a platform with its goal's
 * portal {@code own} put in its memory, five health and nothing to eat, a blaze without its wits in plain sight until the hurt spell has
 * noted it; then, but for the first, the blaze taken away and the player set elsewhere. On main each decision after that cast a line to the remembered place from wherever the player was, and
 * loaded or made every chunk between.
 */
public final class NativeLoadedLookGameTests implements FabricGameTest {
    private static final int ROOF = 140, FAR = 320, WATCH = 60;

    /** The blaze still in sight, its portal 320 off: no ground on the way there is loaded for a look. It stands as remembered, and the player goes home to it, as ever. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "loadedLookPortal", tickLimit = 1_500)
    public void farFromItsPortalItLoadsNoGroundToLookForIt(TestContext context) {
        run(context, "Farportal", new Scene(FAR, true, 0, false), "goes home for food to its portal");
    }

    /** The place it last saw the blaze 320 off, its portal by it: no ground on the way back there is loaded for a look. It goes home. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "loadedLookBlaze", tickLimit = 1_500)
    public void farFromWhereItSawTheBlazeItLoadsNoGroundToLookForIt(TestContext context) {
        run(context, "Farblaze", new Scene(12, true, FAR, false), "goes home for food to its portal");
    }

    /** A guard: in the blaze's sight with no cover, a wall just west hides its portal 320 off from the blaze. It goes home, as ever; no ground loaded for it. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "loadedLookWall", tickLimit = 1_500)
    public void withAWallBetweenTheBlazeAndItsFarPortalItGoesHome(TestContext context) {
        run(context, "Wallbetween", new Scene(FAR, true, 0, true), "no ground seen out of the blaze's sight, its portal out of it");
    }

    /** A guard: the place it last saw the blaze 40 off in plain sight, and empty. It sees that, as ever. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "loadedLookNear", tickLimit = 1_500)
    public void nearWhereItSawTheBlazeItSeesThatItIsGone(TestContext context) {
        run(context, "Nearblaze", new Scene(12, true, 40, false), "it sees the blaze gone from where it was");
    }

    /** A guard: that place behind a wall, its portal 12 off in plain sight and out. It sees that, as ever, and does not go home to it. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "loadedLookGone", tickLimit = 1_500)
    public void nearItsPortalItSeesThatItIsGone(TestContext context) {
        run(context, "Neargone", new Scene(12, false, 64, true), "keeps its cover: its portal in the blaze's sight or gone");
    }

    /** {@code portal}, how far west of where it stands in the end, lit or gone; {@code moved}, how far west it is set of where it saw the blaze, a wall by it or none. */
    private record Scene(int portal, boolean lit, int moved, boolean wall) { }

    private static void run(TestContext context, String name, Scene scene, String says) {
        int portal = scene.portal, moved = scene.moved;
        boolean lit = scene.lit;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1_400);
        List<String> lines = watch(context, name);
        var loaded = LOADED;
        BlockPos[] stand = new BlockPos[1], own = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] at = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    BlockPos in = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    f.player().refreshPositionAndAngles(in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER, "Through to the Nether");
                    var nether = player.getServerWorld();
                    BlockPos first = player.getBlockPos().withY(ROOF);
                    stand[0] = first.west(moved);
                    own[0] = stand[0].west(portal);
                    platform(context, nether, first);
                    if (moved > 0) platform(context, nether, stand[0]);
                    if (scene.wall) {
                        // East of it, between it and the blaze's place; or, the blaze still there, west past its platform, no ground behind it.
                        int at0 = moved > 0 ? 6 : -9;
                        FixtureGround.keep(context, nether, stand[0].add(at0, 0, -4), stand[0].add(at0, 5, 4));
                        for (BlockPos p : BlockPos.iterate(stand[0].add(at0, 0, -4), stand[0].add(at0, 5, 4))) nether.setBlockState(p, Blocks.STONE.getDefaultState());
                    }
                    FixtureGround.keep(context, nether, own[0].add(-1, -1, -2), own[0].add(1, 3, 2));
                    if (lit) for (int y = 0; y <= 2; y++) nether.setBlockState(own[0].up(y), Blocks.NETHER_PORTAL.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
                    set(f, first);
                    f.runtime.campaignForTest(f.id).ownNetherPortalForTest(own[0]);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.setAiDisabled(true);
                    mob.setNoGravity(true);
                    mob.setPersistent();
                    mob.refreshPositionAndAngles(first.getX() + 6.5, first.getY() + 1, first.getZ() + 0.5, 90, 0);
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    FixtureGround.whenDone(context, mob::discard);
                    blaze[0] = mob;
                    lines.clear();
                    loaded.clear();
                })
                .createAndAdd(() -> context.assertTrue(lines.stream().anyMatch(l -> l.contains("of the blaze's sight")), "The blaze noted: " + lines.stream().skip(Math.max(0, lines.size() - 6)).toList()))
                .createAndAdd(() -> {
                    if (moved > 0) {
                        blaze[0].discard();
                        set(f, stand[0]);
                    }
                    lines.clear();
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - at[0] < WATCH) throw new GameTestException("Watching");
                })
                .createAndAdd(() -> {
                    // Between where it stood, or stands, and the far place, but for what stands about each.
                    int from = own[0].getX() + 48, to = stand[0].getX() + moved - 48, z = stand[0].getZ() >> 4;
                    var between = loaded.stream().map(ChunkPos::new).filter(p -> p.z == z && p.getStartX() >= from && p.getEndX() <= to).distinct().toList();
                    String said = String.join("; ", lines.stream().filter(l -> l.contains("F-25c4eo2") || l.contains("food to its portal") || l.contains("keeps its cover") || l.contains("sees the blaze gone") || l.contains("sight or gone")).distinct().toList());
                    KindredMod.LOGGER.info("LOADEDLOOK {}: {} chunks loaded past its view; {}", name, between.size(), said);
                    context.assertTrue(between.isEmpty(), "Ground loaded for a look: " + between.size() + " chunks past its view; " + said);
                    context.assertTrue(lines.stream().anyMatch(l -> l.contains(says)), "It says \"" + says + "\": " + said);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Every line of the log that names the player. */
    private static List<String> watch(TestContext context, String name) {
        List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("loadedLook-" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.contains(name) && !line.startsWith("LOADEDLOOK")) lines.add(line);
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

    /** The Nether's chunks loaded or made further from every player there than its view. */
    private static final ConcurrentLinkedQueue<Long> LOADED = new ConcurrentLinkedQueue<>();

    static {
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            if (world.getRegistryKey() != World.NETHER || world.getPlayers().isEmpty()) return;
            int view = world.getServer().getPlayerManager().getViewDistance() + 2;
            if (world.getPlayers().stream().noneMatch(p -> p.getChunkPos().getChebyshevDistance(chunk.getPos()) <= view)) LOADED.add(chunk.getPos().toLong());
        });
    }

    private static void platform(TestContext context, ServerWorld nether, BlockPos at) {
        FixtureGround.keep(context, nether, at.add(-4, -1, -4), at.add(8, -1, 4));
        for (BlockPos p : BlockPos.iterate(at.add(-4, -1, -4), at.add(8, -1, 4))) nether.setBlockState(p, Blocks.STONE.getDefaultState());
    }

    private static void set(NativePaidSkillsGameTests.Fixture f, BlockPos at) {
        var player = f.player();
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
        player.setHealth(5);
        player.getHungerManager().setFoodLevel(10);
        player.getHungerManager().setSaturationLevel(0);
    }
}
