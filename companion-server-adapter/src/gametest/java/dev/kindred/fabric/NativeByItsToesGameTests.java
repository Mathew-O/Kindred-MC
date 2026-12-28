package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a player in a fight that stands with only its toes on a block, over the Nether's lava, steps back onto the block and doesn't walk off it. On open ground it fights as before.
 *
 * Technical: F-25c6n46. STAGED in the Nether, by hand. The three deaths' grounds are laid by their own measures, round the player's block, from the Nether the games' seeds give; the player begins in
 * the state its recording has at that tick, and its foe, a real mob held, is moved as the recording has it. The criteria are in docs/evidence/F-25c6n46.md, committed before any code.
 * <ul>
 * <li>Toeland: e40c19, 606 Sol, from tick 76329: coming down on a fortress bridge's parapet, a blaze 10 off.</li>
 * <li>Toeshut: e40c18, 303 Sol, from tick 89336: on a parapet by a wall, a piglin behind the wall. Unseen, its place was not recorded: it is reckoned from the distance, which was, and
 * the way the player steered.</li>
 * <li>Toestair: e40c20, 303 Echo, from tick 160738: on its own stair a block from a fortress's side, a wither skeleton on the deck over it.</li>
 * <li>Toeblock, a guard: a single block over the drop, a piglin 9 off on a ledge; the fight is to be given up.</li>
 * <li>Toeflat, a guard: Toeland's landing with ground all round, a piglin 7 off; the player is to come within reach of it.</li>
 * </ul>
 * The first three and Toeblock pass when after {@value #WATCH} ticks it is alive and never went over, nor stood by its toes for more than {@value #TOES} ticks on end.
 */
public final class NativeByItsToesGameTests implements FabricGameTest {
    static final int WATCH = 100, TOES = 20;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "byItsToesLand", tickLimit = WATCH + 600)
    public void comingDownByItsToesItStepsBackOntoTheParapet(TestContext context) { run(context, Case.TOELAND); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "byItsToesShut", tickLimit = WATCH + 600)
    public void besideAWallItDoesNotSlideOffTheParapet(TestContext context) { run(context, Case.TOESHUT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "byItsToesStair", tickLimit = WATCH + 600)
    public void onItsOwnStairItDoesNotWalkOffAfterItsFoe(TestContext context) { run(context, Case.TOESTAIR); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "byItsToesBlock", tickLimit = WATCH + 600)
    public void onASingleBlockItGivesTheFightUp(TestContext context) { run(context, Case.TOEBLOCK); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "byItsToesFlat", tickLimit = WATCH + 600)
    public void onOpenGroundItGoesForItsFoe(TestContext context) { run(context, Case.TOEFLAT); }

    /** A stage round the block the player stands on: its state at the first tick, and its foe tick by tick, the last kept. */
    private enum Case {
        TOELAND("Toeland", new Vec3d(1.104, 0.305, 0.919), new Vec3d(0.028, -0.305, 0.031), 8.6f, 11, Items.IRON_SWORD, EntityType.BLAZE, new double[][] {
                {0.158, 0.934, 11.182}, {0.139, 0.87, 11.317}, {0.122, 0.784, 11.441}, {0.107, 0.688, 11.552}, {0.092, 0.583, 11.654}}),
        TOESHUT("Toeshut", new Vec3d(0.222, 0, -0.047), new Vec3d(-0.049, -0.0784, -0.073), 20, 20, Items.STONE_SWORD, EntityType.PIGLIN, new double[][] {
                {2.39, -1, 3.04}, {2.5, -1, 2.88}, {2.61, -1, 2.78}, {2.86, -1, 2.59}, {3.06, -1, 2.49}, {3.26, -1, 2.43}, {3.52, -1, 2.36}, {3.64, -1, 2.36}, {3.8, -1, 2.28}, {3.94, -1, 2.31},
                {4.09, -1, 2.26}, {4.18, -1, 2.2}, {4.22, -1, 2.18}}),
        TOESTAIR("Toestair", new Vec3d(0.444, 0, -0.084), new Vec3d(0, -0.0784, 0), 20, 20, Items.IRON_SWORD, EntityType.WITHER_SKELETON, new double[][] {
                {1.068, 2.583, -3.274}, {1.09, 2.305, -3.385}, {1.109, 1.954, -3.486}, {1.128, 1.531, -3.577}, {1.15, 1, -3.7}}),
        TOEBLOCK("Toeblock", new Vec3d(1.1, 0, 0.5), Vec3d.ZERO, 20, 20, Items.IRON_SWORD, EntityType.PIGLIN, new double[][] {{9.5, 0, 0.5}}),
        TOEFLAT("Toeflat", new Vec3d(1.104, 0.305, 0.919), new Vec3d(0.028, -0.305, 0.031), 20, 20, Items.IRON_SWORD, EntityType.PIGLIN, new double[][] {{1.1, 0, 8}});

        final String name;
        final Vec3d at, push;
        final float health;
        final int food;
        final Item sword;
        final EntityType<? extends MobEntity> foe;
        final double[][] way;

        Case(String name, Vec3d at, Vec3d push, float health, int food, Item sword, EntityType<? extends MobEntity> foe, double[][] way) {
            this.name = name;
            this.at = at;
            this.push = push;
            this.health = health;
            this.food = food;
            this.sword = sword;
            this.foe = foe;
            this.way = way;
        }
    }

    private static final int SIDE = 16, DOWN = 18, UP = 10, LAVA = -14;

    /** What stands at x, y, z from the player's own cell. */
    private static BlockState block(Case stage, int x, int y, int z) {
        BlockState brick = Blocks.NETHER_BRICKS.getDefaultState(), fence = Blocks.NETHER_BRICK_FENCE.getDefaultState(), air = Blocks.AIR.getDefaultState();
        if (stage == Case.TOEFLAT) return y < 0 ? Blocks.NETHERRACK.getDefaultState() : air;
        if (y <= LAVA) return Blocks.LAVA.getDefaultState();
        return switch (stage) {
            // A bridge along z, five wide, its parapets one over its deck; the player on the east one's top.
            case TOELAND -> x < -4 || x > 0 || y > -1 || y < -5 ? air : y == -1 ? x == -4 || x == 0 ? brick : air : (x == -4 || x == 0) && Math.floorMod(z, 3) == 1 ? fence : brick;
            // A bridge along x that comes in through a wall east of the player, who is on its south parapet; past the wall a deck to the south.
            case TOESHUT -> {
                if (x == 1 && (z <= 0 && z >= -4) && (z == 0 || z == -4 || y >= 3)) yield y >= -5 && y <= 5 ? brick : air;
                if (z <= 0 && z >= -4) yield y >= -5 && y < -1 || y == -1 && x < 1 && (z == 0 || z == -4) ? brick : air;
                if (z == 1 && x >= 1) yield y >= -5 && y < -1 || x <= 2 && y <= 5 && y >= -1 ? brick : air;
                yield z > 1 && x >= 2 && y >= -5 && (y < -1 || y == -1 && x == 2) ? brick : air;
            }
            // Its own stair, a filler under each step, and the side of a bridge along x a block from its top.
            case TOESTAIR -> {
                if (x == 0 && z >= 0 && z <= 3 && (y == -1 - z || y == -2 - z)) yield Blocks.COBBLESTONE.getDefaultState();
                boolean rail = z == -2 || z == -6;
                yield x < 0 || z > -2 || z < -6 || y < -5 || y > (rail ? 1 : 0) ? air : rail && y < 1 && Math.floorMod(x, 3) == 1 ? fence : brick;
            }
            default -> y == -1 && (x == 0 && z == 0 || x >= 8 && x <= 12 && Math.abs(z) <= 2) ? brick : air;
        };
    }

    /** The ground round {@code o}, the player's own cell; {@code clear} puts air back. */
    private static void ground(ServerWorld world, BlockPos o, Case stage, boolean clear) {
        for (int x = -SIDE; x <= SIDE; x++) for (int z = -SIDE; z <= SIDE; z++) for (int y = -DOWN; y <= UP; y++) {
            boolean shell = Math.abs(x) == SIDE || Math.abs(z) == SIDE || y == -DOWN || y == UP;
            world.setBlockState(o.add(x, y, z), clear ? Blocks.AIR.getDefaultState() : shell ? Blocks.BEDROCK.getDefaultState() : block(stage, x, y, z), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }

    private static void run(TestContext context, Case stage) {
        String name = stage.name;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.EASY, true);
        ServerWorld nether = server.getWorld(World.NETHER);
        BlockPos[] o = {null};
        MobEntity[] foe = {null};
        int[] tick = {-1}, toes = {0}, longest = {0}, given = {-1};
        double[] nearest = {99}, lowest = {0};
        String[] verdict = {null};
        var trail = new StringBuilder();
        List<String> said = watch(context, name);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    o[0] = NativeFortressWalkGameTests.standFor(player.getBlockPos()).withY(84);
                    FixtureGround.keep(context, nether, o[0].add(-SIDE, -DOWN, -SIDE), o[0].add(SIDE, UP, SIDE));
                    ground(nether, o[0], stage, false);
                    FixtureGround.whenDone(context, () -> ground(nether, o[0], stage, true));
                    // On its feet in the middle of its block until its fight runs.
                    player.teleport(nether, o[0].getX() + 0.5, o[0].getY(), o[0].getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(stage.sword));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(stage.health);
                    player.getHungerManager().setFoodLevel(stage.food);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld() == nether && f.player().isOnGround(), "In the Nether, standing: " + f.player().getPos()))
                // Its ground ticks before a mob is put on it: laid and entered that very tick it doesn't yet, the mob isn't found for its fight, and the player takes it on by itself meanwhile (F-22c273).
                .createAndAdd(() -> context.assertTrue(nether.shouldTickEntity(o[0]), "Its ground ticks"))
                .createAndAdd(() -> {
                    if (foe[0] == null) { // Once: the step runs again until the fight is taken up (F-22c273).
                        foe[0] = stage.foe.create(nether);
                        foe[0].setPersistent();
                        foe[0].setAiDisabled(true);
                        foe[0].setNoGravity(true);
                        foe[0].setInvulnerable(true);
                        if (foe[0] instanceof net.minecraft.entity.mob.PiglinEntity piglin) piglin.setImmuneToZombification(true);
                        place(foe[0], o[0], stage.way[0]);
                        context.assertTrue(nether.spawnEntity(foe[0]), "Set");
                    }
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, foe[0].getUuid(), 0) == 1, "Fight requested");
                })
                .createAndAdd(() -> {
                    if (verdict[0] != null) return;
                    var player = f.player();
                    boolean fights = f.runtime.nativeActivityStatus(Actor.console(), f.id).work().startsWith("Running");
                    if (tick[0] < 0) {
                        context.assertTrue(fights, "Its fight runs");
                        player.teleport(nether, o[0].getX() + stage.at.x, o[0].getY() + stage.at.y, o[0].getZ() + stage.at.z, 180, 0);
                        player.setVelocity(stage.push);
                        player.setOnGround(stage.at.y == 0);
                        player.fallDistance = 0;
                        tick[0] = 0;
                    } else tick[0]++;
                    place(foe[0], o[0], stage.way[Math.min(tick[0], stage.way.length - 1)]);
                    context.assertTrue(tick[0] > 0, "Set");
                    double x = player.getX() - o[0].getX(), y = player.getY() - o[0].getY(), z = player.getZ() - o[0].getZ();
                    boolean byToes = player.isOnGround() && overADrop(nether, BlockPos.ofFloored(player.getX(), player.getY() - 0.01, player.getZ()));
                    toes[0] = byToes ? toes[0] + 1 : 0;
                    longest[0] = Math.max(longest[0], toes[0]);
                    nearest[0] = Math.min(nearest[0], player.distanceTo(foe[0]));
                    lowest[0] = Math.min(lowest[0], y);
                    if (!fights && given[0] < 0) given[0] = tick[0];
                    if (tick[0] <= 60) trail.append(String.format(Locale.ROOT, "%d:%.2f/%.2f/%.2f%s ", tick[0], x, y, z, byToes ? "T" : player.isOnGround() ? "g" : "a"));
                    boolean died = !player.isAlive(), over = !died && (y < -3.5 || player.isInLava()), there = stage == Case.TOEFLAT && nearest[0] < 3;
                    context.assertTrue(died || over || there || tick[0] >= WATCH, "It goes on: " + tick[0]);
                    String report = String.format(Locale.ROOT, "died %s, over %s; %d ticks, by its toes %d on end at most; its fight ended at %d; foe nearest %.1f; at %.2f %.2f %.2f, lowest %.2f; %d lines%s", died, over,
                            tick[0], longest[0], given[0], nearest[0], x, y, z, lowest[0], said.size(), said.isEmpty() ? "" : ": " + String.join(" | ", said.stream().distinct().limit(6).toList()));
                    KindredMod.LOGGER.info("By its toes ({}): {}", name, report);
                    KindredMod.LOGGER.info("By its toes trail ({}): {}", name, trail);
                    String failure = died ? "Died" : over ? "Over the edge" : longest[0] > TOES ? "Stood by its toes"
                            : stage == Case.TOEBLOCK && given[0] < 0 ? "Its fight not given up" : stage == Case.TOEFLAT && !there ? "Not by its foe" : "";
                    verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + report);
                })
                .createAndAdd(() -> {
                    foe[0].discard();
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void place(MobEntity foe, BlockPos o, double[] at) {
        foe.refreshPositionAndAngles(o.getX() + at[0], o.getY() + at[1], o.getZ() + at[2], 0, 0);
    }

    /** Whether nothing stands at {@code at} or in the three cells under it: deeper than a safe drop. A step of its own stair one down is none. */
    private static boolean overADrop(ServerWorld world, BlockPos at) {
        for (int k = 0; k < 4; k++) if (!world.getBlockState(at.down(k)).getCollisionShape(world, at.down(k)).isEmpty()) return false;
        return true;
    }

    /** Its own lines the cases tell, as they are logged, until the fixture ends. */
    private static List<String> watch(TestContext context, String name) {
        var said = new CopyOnWriteArrayList<String>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("byItsToes" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("F-25c6n46: " + name + " ") || line.startsWith("F-25c6i20: " + name + " ") || line.startsWith(name + " fight ends")) said.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return said;
    }
}
