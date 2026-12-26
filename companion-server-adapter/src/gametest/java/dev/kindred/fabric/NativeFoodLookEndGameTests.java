package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
 * In plain terms: a look for animals that ended in a death or in a fight is not walked again to the same place
 * (F-25c6k10). On e40c12r (6927f5d8) seed 20261030, Kindred set out for the same cell, 60, 88, 11, in every life from its
 * second respawn on, and died in six of them between ticks 243,162 and 255,092; four met the same zombie on the way.
 *
 * Technical: F-25c6k10, STAGED. The End goal with its own lit portal in the field's corner and the player bare, so it stands
 * in End: Prepare under the food floor (F-25c4ea) with nothing, as Kindred did. A flat field of grass over stone,
 * {@value #FIELD} each way, open to the sky, day held, no animals, no trees. Its look's target is read by the campaign's own
 * test accessor. Since F-25c6k11 it holds a stone sword (STAGED), so that arming itself does not come first. Criteria (committed before any run; this commit is named in F-25c6k10's evidence). A target is another
 * place when it lies at least {@value #APART} blocks from the first look's cell.
 * <ul>
 *   <li>(a) Death: once {@value #OUT} out on its first look, a zombie is set down as in (b); the look broken off, it is
 *   killed by a mob's blow (STAGED damage), and respawned in the field's middle. Pass: within {@value #AFTER} ticks it looks again, every look in that time is to another place, and none is
 *   the first look's cell.</li>
 *   <li>(b) Fight: once {@value #OUT} out on its first look, a zombie is set down {@value #AHEAD} ahead on that look's line
 *   (STAGED), and taken away, the player healed, {@value #FOUGHT} ticks after the look is broken off. Pass: as (a), within
 *   {@value #AFTER} ticks of that.</li>
 *   <li>(c) Undisturbed, a guard: one whole look, then on with its work. Changed with F-25c4ej's slice B, whose look goes along
 *   up to two headings, by the lead's ruling: before, no look but the first was allowed at all. It fails if it takes a third
 *   heading; or a second before the first is walked to its end or refused (it stands within {@value #THERE} of that target, or
 *   at the field's wall that way); or any look in the {@value #AFTER} ticks after "its one look for animals ended"; or that
 *   line comes twice, or not within {@value #CAP} ticks of the first look, a look's cap before the first iron
 *   pickaxe (two minutes until F-25c4ej's slice E gave each life three of its own, the lead's).</li>
 * </ul>
 * Staging of (a) amended before any counted run, the criteria unchanged: killed on its walk with no fight first, main's walk
 * ended with the body and its cell was set aside, so main never walked there again. Kindred died in the fights that had
 * broken its look off, its cell not set aside. How near it comes to the first look's cell is logged too.
 * Criterion changed 2026-12-22 by the lead's ruling, after (b) passed 17 of 20 on 50d0a47c: "another way" was at least 45
 * degrees round from the field's middle. In the three that failed the fight had driven the player to within 3 of the first
 * cell, and its new look, square to the first from where it stood, was 39 to 44 degrees round from the middle and 26 to 29
 * blocks off. Both counts are run again in full.
 */
public final class NativeFoodLookEndGameTests implements FabricGameTest {
    static final int FIELD = 36, OUT = 8, AHEAD = 4, FOUGHT = 40, AFTER = 600, APART = 16, FIRST = 600, THERE = 5, CAP = 3600;
    private static final int DEATH = 0, FIGHT = 1, UNDISTURBED = 2;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "foodLookDeath", tickLimit = 2600)
    public void aLookThatEndedInADeathIsNotWalkedAgain(TestContext context) {
        run(context, "Relooker", DEATH);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "foodLookFight", tickLimit = 2600)
    public void aLookBrokenOffByAFightGoesAnotherWay(TestContext context) {
        run(context, "Waylaid", FIGHT);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "foodLookUndisturbed", tickLimit = 4000)
    public void anUndisturbedLookIsWalkedToItsEndOnce(TestContext context) {
        run(context, "Stroller", UNDISTURBED);
    }

    private static void run(TestContext context, String name, int kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, kind == UNDISTURBED ? 3900 : 2500);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 15, 40));
        List<String> lines = new CopyOnWriteArrayList<>();
        List<BlockPos> looks = new ArrayList<>();
        int[] ticks = {0}, ended = {0};
        double[] nearest = {999};
        BlockPos[] first = new BlockPos[1];
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        ZombieEntity[] zombie = new ZombieEntity[1];
        String[] progress = {""}, summary = {""};
        var whole = new WholeLook(o);
        var appender = new AbstractAppender("foodLook" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name) || !line.contains("one look for animals") && !line.contains("(F-25c6k10)")) return;
                if (line.contains("one look for animals ended")) ended[0]++;
                if (lines.size() < 12) lines.add("@" + ticks[0] + " " + line);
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
            if (zombie[0] != null && zombie[0].isAlive()) zombie[0].discard();
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-FIELD, -14, -FIELD), o.add(FIELD, 8, FIELD));
                    FixtureGround.simulated(context, o.add(-FIELD, 0, -FIELD), o.add(FIELD, 0, FIELD));
                    field(world, o);
                    BlockPos frame = o.add(26, -1, 26);
                    litFrame(world, frame);
                    var player = f.player();
                    bare(player, o);
                    player.setSpawnPoint(world.getRegistryKey(), o, 0, true, false);
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Set in place"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                // The first look, OUT out on its way.
                .createAndAdd(() -> {
                    ticks[0]++;
                    context.getWorld().setTimeOfDay(1000);
                    progress[0] = f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress();
                    var look = f.runtime.campaignForTest(f.id).floorLookForTest();
                    if (look != null && first[0] == null) first[0] = look.toImmutable();
                    whole.see(look, f.player().getBlockPos(), ended[0]);
                    boolean out = first[0] != null && f.player().getBlockPos().getSquaredDistance(o) >= OUT * OUT;
                    context.assertTrue(out || ticks[0] >= FIRST, "Watching its first look: " + progress[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(first[0] != null, "It looks for animals within " + FIRST + " ticks: " + progress[0]);
                    var world = context.getWorld();
                    var player = f.player();
                    if (kind != UNDISTURBED) {
                        // STAGED: a zombie on its way, helmeted against the day.
                        Vec3d way = Vec3d.ofBottomCenter(first[0]).subtract(player.getPos()).multiply(1, 0, 1).normalize().multiply(AHEAD);
                        zombie[0] = EntityType.ZOMBIE.create(world);
                        zombie[0].refreshPositionAndAngles(player.getX() + way.x, o.getY(), player.getZ() + way.z, 0, 0);
                        zombie[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                        zombie[0].setPersistent();
                        world.spawnEntity(zombie[0]);
                    }
                    ticks[0] = 0;
                })
                .createAndAdd(() -> {
                    if (kind != DEATH) return;
                    progress[0] = f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress();
                    context.assertTrue(progress[0].contains("fight back") || progress[0].contains("outmatched"), "Its look broken off by the zombie: " + progress[0]);
                    // STAGED: a mob's blow that kills.
                    dead[0] = f.player();
                    dead[0].getInventory().clear();
                    dead[0].damage(context.getWorld().getDamageSources().mobAttack(zombie[0]), 1000);
                    context.assertFalse(dead[0].isAlive(), "Killed");
                    zombie[0].discard();
                })
                .createAndAdd(() -> {
                    if (kind == DEATH) {
                        var fresh = f.player();
                        context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned as a fresh body");
                        bare(fresh, fresh.getBlockPos());
                    } else if (kind == FIGHT) {
                        progress[0] = f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress();
                        boolean broken = progress[0].contains("fight back") || progress[0].contains("outmatched");
                        if (broken && ticks[0] == 0) ticks[0] = 1;
                        else if (ticks[0] > 0) ticks[0]++;
                        context.assertTrue(ticks[0] > FOUGHT, "Its look broken off by the zombie: " + progress[0]);
                        zombie[0].discard();
                        f.player().setHealth(20);
                        f.player().getHungerManager().setFoodLevel(20);
                    }
                    ticks[0] = 0;
                })
                .createAndAdd(() -> {
                    ticks[0]++;
                    context.getWorld().setTimeOfDay(1000);
                    var look = f.runtime.campaignForTest(f.id).floorLookForTest();
                    if (look != null && (looks.isEmpty() || !looks.getLast().equals(look))) looks.add(look.toImmutable());
                    nearest[0] = Math.min(nearest[0], Math.sqrt(f.player().getBlockPos().getSquaredDistance(first[0])));
                    whole.see(look, f.player().getBlockPos(), ended[0]);
                    context.assertTrue(kind == UNDISTURBED ? whole.over() : ticks[0] >= AFTER, "Watching its looks: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    summary[0] = "first look " + first[0].subtract(o).toShortString() + ", then " + looks.stream().map(l -> l.subtract(o).toShortString()).toList()
                            + " from the middle; nearest it then came to the first " + Math.round(nearest[0]) + "; looks walked to an end " + ended[0] + "; lines " + lines;
                    KindredMod.LOGGER.info("Food look fixture {}: {}", name, GameTestMessages.cap(summary[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    String done = GameTestMessages.cap(summary[0]);
                    if (kind == UNDISTURBED) {
                        context.assertTrue(whole.wrong == null, GameTestMessages.cap(whole.wrong + ": " + summary[0]));
                        return;
                    }
                    context.assertTrue(!looks.isEmpty(), "It looks again within " + AFTER + " ticks: " + done);
                    context.assertTrue(looks.stream().noneMatch(l -> l.equals(first[0])), "Not to the same cell again: " + done);
                    context.assertTrue(looks.stream().allMatch(l -> l.getSquaredDistance(first[0]) >= APART * APART), "Another place each time: " + done);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** One whole look as it is walked, a tick at a time: what of the guard's criteria it breaks first, or null (F-25c4ej). */
    private static final class WholeLook {
        private final BlockPos middle;
        private int ticks = -1, endedAt = -1, headings;
        private BlockPos target;
        private FoodLook.Way way;
        private String wrong;

        WholeLook(BlockPos middle) { this.middle = middle; }

        void see(BlockPos look, BlockPos feet, int ended) {
            if (wrong != null || look == null && ticks < 0) return;
            ticks++;
            if (ended > 1) wrong = "A second whole look ended at " + ticks;
            else if (endedAt >= 0 && look != null) wrong = "A new look " + (ticks - endedAt) + " ticks after the last ended";
            else if (ended == 1 && endedAt < 0) endedAt = ticks;
            else if (endedAt < 0 && ticks > CAP) wrong = "Still looking past its cap";
            if (look == null || look.equals(target) || wrong != null) return;
            var now = FoodLook.way(feet.getX(), feet.getZ(), look.getX(), look.getZ());
            if (now != way) {
                if (++headings > 2) wrong = "A third heading, " + now + ", at " + ticks;
                else if (target != null && !there(feet)) wrong = "A second heading, " + now + ", at " + ticks + " before the first was walked out";
                way = now;
            }
            target = look.toImmutable();
        }

        /** At its last target, or at the field's wall that way. */
        private boolean there(BlockPos feet) {
            int dx = feet.getX() - middle.getX(), dz = feet.getZ() - middle.getZ();
            int along = switch (way) { case NORTH -> -dz; case SOUTH -> dz; case EAST -> dx; case WEST -> -dx; };
            return feet.getSquaredDistance(target) <= THERE * THERE || along >= FIELD - 2;
        }

        boolean over() { return wrong != null || endedAt >= 0 && ticks - endedAt >= AFTER; }
    }

    /**
     * STAGED: nothing worn, a stone sword held, well and fed, at {@code at}. The sword since F-25c6k11: with no weapon after a
     * death it arms itself before any look for animals, so this case's look would not come in its time.
     */
    private static void bare(ServerPlayerEntity player, BlockPos at) {
        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        player.getInventory().clear();
        player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    /** Grass over dirt over stone to 12 below, bedrock under; air over it; the field's edge walled. */
    private static void field(ServerWorld world, BlockPos o) {
        for (int x = -FIELD; x <= FIELD; x++) for (int z = -FIELD; z <= FIELD; z++) {
            boolean edge = Math.max(Math.abs(x), Math.abs(z)) == FIELD;
            for (int y = -14; y <= 8; y++) {
                var state = y == -14 ? Blocks.BEDROCK.getDefaultState()
                        : y < -3 ? Blocks.STONE.getDefaultState()
                        : y < -1 ? Blocks.DIRT.getDefaultState()
                        : y == -1 ? Blocks.GRASS_BLOCK.getDefaultState()
                        : edge && y < 4 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState();
                world.setBlockState(o.add(x, y, z), state);
            }
        }
    }

    /** A 4x5 obsidian frame along Z from {@code frame}, its portal lit. */
    static void litFrame(ServerWorld world, BlockPos frame) {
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
