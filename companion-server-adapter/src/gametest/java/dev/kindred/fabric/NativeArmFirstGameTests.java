package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a player that wakes with nothing after a death makes itself a weapon before it goes anywhere else
 * (F-25c6k11). In five games of build 6927f5d8, at least 18 of 30 repeat Overworld deaths came with no weapon held, on other
 * errands: a look for animals, gravel for flint, what it had dropped (`docs/evidence/e40c12-overworld-deaths.md`).
 *
 * Technical: F-25c6k11, STAGED. The Dragon goal; killed with nothing held and respawned in the middle of a flat field of grass
 * over stone, {@value #FIELD} each way, open to the sky, day held, no animals. Three oaks {@value #TREES} off on one diagonal.
 * On the other errands' ways a zombie each, its AI off so that it stands for the danger there and never comes: {@value #OUT}
 * out north, east, south and west, where a look for animals goes, and one by the gravel on the opposite diagonal,
 * {@value #GRAVEL} off each way. Meeting one is coming within {@value #MEETS} of it. A weapon is a sword or an axe of stone or
 * better in its inventory. Criteria (committed before any run and before the code; this commit is named in F-25c6k11's
 * evidence):
 * <ul>
 *   <li>(a) Prepare: its own lit portal known, as Kindred's on e40c12r 20261030. Pass: armed within {@value #ARM} ticks,
 *   before it meets any zombie and before it is more than {@value #FAR} from where it woke.</li>
 *   <li>(c) No tree: as (a) with no tree anywhere. Pass: within {@value #GIVEN_UP} ticks of waking a line of its with "goes on
 *   without a weapon" and "(F-25c6k11)", then a step of its plan that is not under
 *   "a weapon first", alive. Not a guard for main,
 *   which has no such line.</li>
 *   <li>(d) Wood: as (a) with no portal, from 202 Kindred #3 (tick 111,632), in the Wood stage. Pass: as (a), and within
 *   {@value #ARM_WOOD} ticks. Amended before any counted run: with a tree in sight main's Wood stage goes for logs, not for the
 *   gravel (six trials), so it meets no zombie; what it puts before its sword is the stone pickaxe, sticks and the trip's logs,
 *   and it was armed at 1,603 to 2,077. 202 Kindred #3 had no tree in sight; that is not staged here.</li>
 *   <li>(e) Armed, a guard: as (a) with a stone sword held as it wakes. Pass: its first look for animals comes within
 *   {@value #LOOKS} ticks, and no line with "(F-25c6k11)". It must pass on main too.</li>
 *   <li>(f) Lost: as (a), but in its first life: armed with a stone sword it holds for {@value #HELD} ticks and then has no more (STAGED: taken
 *   out of its inventory, as one worn out), set back in the field's middle. Counted from then. Pass: as (a). Amended 2026-12-22 by the lead's ruling, before any counted run.</li>
 *   <li>(g) Struck: as (a), but the death is a zombie's blow (STAGED: dealt by one of the standing ones, wherever it stands),
 *   {@value #STRUCK} each way toward the trees, set there on the blow's own tick: over 12 from the trees, which main keeps it from
 *   nearer than that, and within 24 of where it digs. Pass: as (a), and no step of its is a walk out for stone. Added after run 5
 *   of the first count on {@code 756c4fb6} failed (a): a mob met on the grass within two dozen blocks kept it from digging down.
 *   Its first form had no word on stone, and the code before the fix passed it 6 of 6; a second set the blow at the trees'
 *   foot, which ruled the trees out for every version. This third by the lead's ruling, after an uncounted trial of three runs
 *   each (the code before the fix failed 3, the branch passed 3), committed before any counted run.</li>
 * </ul>
 * (b), the night, is F-25c6k13's. The Dragon goal is switched on for the test (amended with (f): the first trial, uncounted,
 * ended at "Goal accepted"). Two more amendments after the second trial, uncounted too, before any counted run: the zombies on
 * the looks' lines stand at {@value #OUT}, not 20, since the walk to the trees itself passed within {@value #MEETS} of the one at
 * 20 (at 26 too, in the third trial; a look goes 28, so it still meets them); and (c)'s "on with its plan" is told by the step's own words, since with nothing
 * held its plan's next step is for logs too, as on main. And after the third, uncounted: the gravel lies {@value #GRAVEL} off each
 * way, not 9, inside the 12 a detour for it goes; at 9 main never took it and (d) passed on main. Its zombie stands
 * beside it, not behind it (the fourth and fifth trials): main dug the gravel from just over {@value #MEETS} off. And the
 * gravel is laid as it wakes (the sixth trial): laid before, its walk there was cut off by the staged death and the cell set aside.
 */
public final class NativeArmFirstGameTests implements FabricGameTest {
    static final int FIELD = 52, TREES = 24, OUT = 32, GRAVEL = 7, MEETS = 8, FAR = 48, ARM = 3000, GIVEN_UP = 6600, LOOKS = 600, ARM_WOOD = 1200, HELD = 40, STRUCK = 8;
    private static final int PREPARE = 0, NO_TREE = 1, WOOD = 2, ARMED = 3, LOST = 4, STRUCK_DOWN = 5;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "armFirstPrepare", tickLimit = ARM + 900)
    public void inPrepareWithNothingItArmsItselfBeforeAnyErrand(TestContext context) {
        run(context, "Barehand", PREPARE, ARM);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "armFirstNoTree", tickLimit = GIVEN_UP + 900)
    public void withNoTreeItGoesOnWithoutAWeaponInTheEnd(TestContext context) {
        run(context, "Treeless", NO_TREE, GIVEN_UP);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "armFirstWood", tickLimit = ARM + 900)
    public void inTheWoodStageWithNothingItArmsItselfBeforeAnyErrand(TestContext context) {
        run(context, "Woodless", WOOD, ARM_WOOD);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "armFirstArmed", tickLimit = LOOKS + 900)
    public void armedItsErrandsAreAsBefore(TestContext context) {
        run(context, "Swordbearer", ARMED, LOOKS);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "armFirstLost", tickLimit = ARM + 900)
    public void withItsWeaponGoneItArmsItselfBeforeAnyErrand(TestContext context) {
        run(context, "Bladelost", LOST, ARM);
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "armFirstStruck", tickLimit = ARM + 900)
    public void killedByAMobNearTheTreesItArmsItselfBeforeAnyErrand(TestContext context) {
        run(context, "Struck", STRUCK_DOWN, ARM);
    }

    private static void run(TestContext context, String name, int kind, int watch) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 800);
        BlockPos o = context.getAbsolutePos(new BlockPos(60, 15, 60));
        List<String> lines = new CopyOnWriteArrayList<>();
        List<ZombieEntity> zombies = new ArrayList<>();
        int[] ticks = {0}, armedAt = {-1}, metAt = {-1}, farAt = {-1}, givenUpAt = {-1}, onAt = {-1}, lookAt = {-1}, stoneAt = {-1};
        double[] farthest = {0};
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        BlockPos[] woke = new BlockPos[1];
        String[] last = {""}, met = {""}, summary = {""};
        StringBuilder trail = new StringBuilder();
        var appender = new AbstractAppender("armFirst" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name) || !line.contains("(F-25c6k11)")) return;
                if (lines.size() < 12) lines.add("@" + ticks[0] + " " + line);
                if (givenUpAt[0] < 0 && line.contains("goes on without a weapon")) givenUpAt[0] = ticks[0];
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> {
            root.removeAppender(appender.getName());
            logContext.updateLoggers();
            appender.stop();
            for (var zombie : zombies) if (zombie.isAlive()) zombie.discard();
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-FIELD, -9, -FIELD), o.add(FIELD, 8, FIELD));
                    FixtureGround.simulated(context, o.add(-FIELD, 0, -FIELD), o.add(FIELD, 0, FIELD));
                    field(world, o);
                    int trees = (int) Math.round(TREES / Math.sqrt(2));
                    if (kind != NO_TREE) for (int i = -1; i <= 1; i++) oak(world, o.add(trees + 5 * i, 0, trees - 5 * i));
                    for (Direction side : Direction.Type.HORIZONTAL) zombies.add(still(world, o.offset(side, OUT)));
                    zombies.add(still(world, o.add(-GRAVEL + 2, 0, -GRAVEL - 2)));
                    if (kind != WOOD) {
                        BlockPos frame = o.add(28, -1, -32);
                        litFrame(world, frame);
                        f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    }
                    var player = f.player();
                    place(player, o);
                    player.setSpawnPoint(world.getRegistryKey(), o, 0, true, false);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Set in place"))
                .createAndAdd(() -> f.runtime.setDragonFightForTest(true))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.DRAGON) == 1, "Goal accepted"))
                // A look about before the death, as a player that has lived there has its trees and its gravel in memory.
                .createAndAdd(() -> {
                    if (kind == LOST && ticks[0] == 0) f.player().getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    context.assertTrue(++ticks[0] >= (kind == LOST ? HELD : 20), "Before the death, or its weapon gone");
                })
                .createAndAdd(() -> {
                    if (kind == LOST) return;
                    dead[0] = f.player();
                    dead[0].getInventory().clear();
                    if (kind == STRUCK_DOWN) place(dead[0], o.add(STRUCK, 0, STRUCK));
                    if (kind == STRUCK_DOWN) dead[0].damage(context.getWorld().getDamageSources().mobAttack(zombies.getFirst()), 1000);
                    else dead[0].kill();
                    context.assertFalse(dead[0].isAlive(), "Killed");
                })
                .createAndAdd(() -> {
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned as a fresh body");
                    place(fresh, o);
                    for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) context.getWorld().setBlockState(o.add(-GRAVEL - x, -1, -GRAVEL - z), Blocks.GRAVEL.getDefaultState());
                    if (kind == ARMED) fresh.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    woke[0] = o;
                    ticks[0] = 0;
                })
                .createAndAdd(() -> {
                    ticks[0]++;
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (trail.length() < 1200) trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    if (lookAt[0] < 0 && progress.contains("for animals")) lookAt[0] = ticks[0];
                    if (stoneAt[0] < 0 && progress.contains("Explore ") && progress.endsWith(" for stone")) stoneAt[0] = ticks[0];
                    boolean arming = progress.contains("a weapon first");
                    if (givenUpAt[0] >= 0 && onAt[0] < 0 && !arming) onAt[0] = ticks[0];
                    if (armedAt[0] < 0 && armed(player)) armedAt[0] = ticks[0];
                    double off = Math.sqrt(player.getBlockPos().getSquaredDistance(woke[0].getX(), player.getBlockY(), woke[0].getZ()));
                    farthest[0] = Math.max(farthest[0], off);
                    if (farAt[0] < 0 && off > FAR) farAt[0] = ticks[0];
                    for (var zombie : zombies) {
                        if (metAt[0] < 0 && zombie.isAlive() && zombie.distanceTo(player) <= MEETS) {
                            metAt[0] = ticks[0];
                            met[0] = zombie.getBlockPos().subtract(o).toShortString() + " while " + progress;
                        }
                    }
                    boolean settled = switch (kind) {
                        case NO_TREE -> onAt[0] >= 0;
                        case ARMED -> lookAt[0] >= 0;
                        default -> armedAt[0] >= 0 || metAt[0] >= 0 || farAt[0] >= 0;
                    };
                    context.assertTrue(settled || ticks[0] >= watch, "Watching: " + ticks[0] + " " + progress);
                })
                .createAndAdd(() -> {
                    summary[0] = "armed at " + armedAt[0] + ", met a zombie at " + metAt[0] + (met[0].isEmpty() ? "" : " (" + met[0] + ")") + ", over " + FAR + " out at "
                            + farAt[0] + ", farthest " + Math.round(farthest[0]) + ", given up at " + givenUpAt[0] + ", on with its plan at " + onAt[0]
                            + ", a look for animals at " + lookAt[0] + ", out for stone at " + stoneAt[0] + ", alive " + f.player().isAlive() + "; lines " + lines + "; steps:" + trail;
                    KindredMod.LOGGER.info("Arm first fixture {}: {}", name, GameTestMessages.cap(summary[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    String done = GameTestMessages.cap(summary[0]);
                    switch (kind) {
                        case NO_TREE -> {
                            context.assertTrue(givenUpAt[0] >= 0, "It goes on without a weapon, and says so, within " + GIVEN_UP + " ticks: " + done);
                            context.assertTrue(onAt[0] >= 0, "On with its plan: " + done);
                        }
                        case ARMED -> {
                            context.assertTrue(lookAt[0] >= 0, "Its look for animals within " + LOOKS + " ticks: " + done);
                            context.assertTrue(lines.isEmpty(), "No F-25c6k11 line when armed: " + done);
                        }
                        default -> {
                            context.assertTrue(armedAt[0] >= 0, "Armed before it meets a zombie or is more than " + FAR + " out, within " + watch + " ticks: " + done);
                            context.assertTrue(metAt[0] < 0 && farAt[0] < 0, "Armed first: " + done);
                            if (kind == STRUCK_DOWN) context.assertTrue(stoneAt[0] < 0, "Dug for its stone, never a walk out for it: " + done);
                        }
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A sword or an axe of stone or better held. */
    private static boolean armed(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if ((stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES)) && PortalRunCampaign.tier(stack.getItem()) >= 2) return true;
        }
        return false;
    }

    private static void place(ServerPlayerEntity player, BlockPos at) {
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        player.getInventory().clear();
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    /** STAGED: a zombie that stands where it is set, its AI off, in the day's light unburnt. */
    private static ZombieEntity still(ServerWorld world, BlockPos at) {
        ZombieEntity zombie = EntityType.ZOMBIE.create(world);
        zombie.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        zombie.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        zombie.setAiDisabled(true);
        zombie.setPersistent();
        world.spawnEntity(zombie);
        return zombie;
    }

    /** Grass over dirt over stone, bedrock under; the field's edge walled. The structure over it is air. */
    private static void field(ServerWorld world, BlockPos o) {
        for (int x = -FIELD; x <= FIELD; x++) for (int z = -FIELD; z <= FIELD; z++) {
            boolean edge = Math.max(Math.abs(x), Math.abs(z)) == FIELD;
            for (int y = -9; y < (edge ? 4 : 0); y++) {
                world.setBlockState(o.add(x, y, z), y == -9 ? Blocks.BEDROCK.getDefaultState() : y < -3 || y >= 0 ? Blocks.STONE.getDefaultState()
                        : y < -1 ? Blocks.DIRT.getDefaultState() : Blocks.GRASS_BLOCK.getDefaultState());
            }
        }
    }

    /** An oak: five logs and its leaves. */
    private static void oak(ServerWorld world, BlockPos trunk) {
        var leaves = Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 3; y <= 6; y++) {
            if (Math.abs(x) + Math.abs(z) <= (y >= 5 ? 1 : 3)) world.setBlockState(trunk.add(x, y, z), leaves);
        }
        for (int y = 0; y <= 4; y++) world.setBlockState(trunk.up(y), Blocks.OAK_LOG.getDefaultState());
    }

    /** A 4x5 obsidian frame along Z from {@code frame}, its portal lit. */
    private static void litFrame(ServerWorld world, BlockPos frame) {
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
    }
}
