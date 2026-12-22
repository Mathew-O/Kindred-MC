package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Woken with nothing at night in the open, mobs coming: it does not die there (F-25c4di1h).
 */
public final class NativeWakeInTheOpenGameTests implements FabricGameTest {
    /** The field's half-width: 41 by 41, so that mobs set down 14 off stand on it. */
    private static final int FIELD = 20;
    /** How far off the mobs are set down. */
    private static final int OFF = 14;
    /** How long after the mobs come it must still be alive, the night held throughout. */
    private static final int ALIVE_FOR = 4000;
    /** How long after the mobs come one of them must be within 8 of it and after it, or the scene was not staged. */
    private static final int STAGED_WITHIN = 200;

    /**
     * In plain terms: an AI player that has just woken with nothing, at night, on open grass, with two zombies and a
     * skeleton coming for it, gets itself out of their way rather than being chased round the field until they kill it.
     *
     * Technical: F-25c4di1h, from e40c10's consoles (`claude/corpus-data-e40c10-consoles-1221` at `d21e944c`): 606 Sol,
     * woken twice with nothing at night under the sky, had its dig-in for the night cut by the first mob after it before any
     * was in reach ("A hostile mob is attacking; fight back first"), backed off out of what it had dug, and was dead within
     * 72 s and then 27 s. STAGED: a 41 by 41 field of grass over five of dirt over stone, open to the sky, the night held at
     * 18000 and the difficulty normal; the player at its middle as if just woken, its inventory empty, no armour, health
     * 20, food 20, the End goal (find the End portal) started. 40 ticks after the goal starts, two zombies and a skeleton are set down 14 off
     * on three sides, their own AI on, persistent, their target kept on the player. The staging check: within 200 ticks of
     * their coming one of them is within 8 of the player and after it, or the run fails "STAGING" and counts neither way.
     * Passes when the player is alive 4,000 ticks after they came; fails on its death.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wakeInTheOpen", tickLimit = 6000)
    public void wokenWithNothingAtNightInTheOpenWithMobsComingItLives(TestContext context) {
        scene(context, Variant.PLAIN);
    }

    /**
     * In plain terms: the same, but it is still walking when the mobs come; it stops before it digs, rather than digging
     * a pit it then slides out of.
     *
     * Technical: F-25c4di1i, from F-25c4di1h's gate (run 50949479417): 6 of its 8 live pits were begun while the player was
     * still moving, and it left its own column 5 to 40 ticks later ("out of its column"), the pit given up. STAGED: the
     * scene above; from the tick the mobs are set down, for 10 ticks, the player's velocity is set to 0.2 blocks a tick along
     * X (about two blocks of walking). Pass and fail as above.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wakeInTheOpenMoving", tickLimit = 6000)
    public void stillWalkingWhenTheMobsComeItStopsThenHolesUpAndLives(TestContext context) {
        scene(context, Variant.MOVING);
    }

    /**
     * In plain terms: the same, on snowy ground; it clears the snow at its feet before it digs.
     *
     * Technical: F-25c4di1i, from F-25c4di1h's gate: a dig refused for sight, "the line to its middle meets
     * Block{minecraft:snow}[layers=1]", the pit given up at once. STAGED: the scene above with a snow layer (layers 1) on
     * every cell of the field's grass, the player's own cell included. Pass and fail as above.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wakeInTheOpenSnow", tickLimit = 6000)
    public void onSnowyGroundItClearsTheSnowAtItsFeetThenHolesUpAndLives(TestContext context) {
        scene(context, Variant.SNOW);
    }

    /**
     * In plain terms: the same, among ferns; it clears the fern in its own cell before it digs.
     *
     * Technical: F-25c4di1i, from F-25c4di1h's gate: a dig refused for sight, "the line to its middle meets
     * Block{minecraft:fern}", the pit given up at 0 ticks. STAGED: the scene above with a fern on every cell of the field's
     * grass, the player's own cell included. Pass and fail as above.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wakeInTheOpenFern", tickLimit = 6000)
    public void amongFernsItClearsTheFernInItsOwnCellThenHolesUpAndLives(TestContext context) {
        scene(context, Variant.FERN);
    }

    /** The scene's variants: as F-25c4di1h staged it, still moving as the mobs come, a snow layer over the grass, ferns on it. */
    private enum Variant { PLAIN, MOVING, SNOW, FERN }

    /** How long the moving case keeps its walking speed, and the speed, along X (F-25c4di1i). */
    private static final int MOVING_TICKS = 10;
    private static final double MOVING_SPEED = 0.2;

    private static void scene(TestContext context, Variant variant) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 6000);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int surface = o.getY() + 7;
        ServerPlayerEntity[] woken = {null};
        List<HostileEntity> mobs = new ArrayList<>();
        int[] since = {-1};
        boolean[] staged = {false};
        int[] goalTicks = {-1};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Waker"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> stage(context, f, o, surface, variant))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockY() == surface, "On the grass"))
                .createAndAdd(() -> {
                    woken[0] = f.player();
                    context.runAtEveryTick(() -> {
                        context.getWorld().setTimeOfDay(18000);
                        if (goalTicks[0] >= 0) goalTicks[0]++;
                        for (var mob : mobs) if (mob.isAlive() && woken[0].isAlive()) mob.setTarget(woken[0]);
                        // Still walking as the mobs come (F-25c4di1i), for MOVING_TICKS from their coming.
                        if (variant == Variant.MOVING && since[0] >= 0 && since[0] < MOVING_TICKS && woken[0].isAlive()) {
                            var v = woken[0].getVelocity();
                            woken[0].setVelocity(MOVING_SPEED, v.y, v.z);
                            woken[0].velocityModified = true;
                        }
                    });
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    goalTicks[0] = 0;
                })
                .createAndAdd(() -> context.assertTrue(goalTicks[0] >= 40, "40 ticks into the goal"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var at = woken[0].getPos();
                    List<Vec3d> offs = List.of(new Vec3d(OFF, 0, 0), new Vec3d(-OFF, 0, 0), new Vec3d(0, 0, OFF));
                    List<EntityType<? extends HostileEntity>> kinds = List.of(EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.SKELETON);
                    for (int i = 0; i < 3; i++) {
                        var mob = kinds.get(i).create(world);
                        Vec3d p = at.add(offs.get(i));
                        mob.refreshPositionAndAngles(Math.floor(p.x) + 0.5, surface, Math.floor(p.z) + 0.5, 0, 0);
                        if (mob instanceof net.minecraft.entity.mob.ZombieEntity zombie) zombie.setBaby(false);
                        mob.setPersistent();
                        world.spawnEntity(mob);
                        mobs.add(mob);
                        FixtureGround.whenDone(context, mob::discard);
                    }
                    since[0] = 0;
                })
                .createAndAdd(() -> {
                    var player = woken[0];
                    String goal = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    context.assertTrue(player.isAlive() && f.player() == player, "Died " + since[0] + " ticks after the mobs came, at "
                            + player.getBlockPos().toShortString() + ": " + seen);
                    if (!staged[0]) {
                        staged[0] = mobs.stream().anyMatch(mob -> mob.isAlive() && mob.getTarget() == player && mob.squaredDistanceTo(player) <= 8 * 8);
                        context.assertTrue(staged[0] || since[0] < STAGED_WITHIN, "STAGING: no mob within 8 and after it in " + STAGED_WITHIN + " ticks");
                    }
                    if (since[0] % 200 == 0) seen.append(since[0]).append(": ").append(goal).append(" @ ").append(player.getBlockPos().toShortString())
                            .append(" h").append(Math.round(player.getHealth())).append("; ");
                    context.assertTrue(++since[0] >= ALIVE_FOR, "Alive through " + ALIVE_FOR + " ticks");
                })
                .createAndAdd(() -> {
                    long alive = mobs.stream().filter(HostileEntity::isAlive).count();
                    KindredMod.LOGGER.info("Woken in the open: alive {} ticks after the mobs came, at {}, health {}, {} of 3 mobs alive (tick {})",
                            ALIVE_FOR, woken[0].getBlockPos().toShortString(), Math.round(woken[0].getHealth()), alive,
                            context.getWorld().getServer().getTicks());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The scene: a field of grass over dirt over stone, open to the sky, the player at its middle with nothing, at night. */
    private static void stage(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos o, int surface, Variant variant) {
        var world = context.getWorld();
        var server = world.getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        world.setWeather(12_000, 0, false, false);
        FixtureGround.keep(context, o.add(-FIELD, -2, -FIELD), o.add(FIELD, 20, FIELD));
        FixtureGround.simulated(context, o.add(-FIELD, 0, -FIELD), o.add(FIELD, 0, FIELD));
        for (int x = -FIELD; x <= FIELD; x++) for (int z = -FIELD; z <= FIELD; z++) for (int y = -2; y <= 20; y++) {
            var state = y <= 0 ? Blocks.STONE : y <= 5 ? Blocks.DIRT : y == 6 ? Blocks.GRASS_BLOCK : Blocks.AIR;
            world.setBlockState(o.add(x, y, z), state.getDefaultState());
        }
        // Ground cover over the grass (F-25c4di1i), the player's own cell included.
        if (variant == Variant.SNOW || variant == Variant.FERN) {
            var cover = variant == Variant.SNOW ? Blocks.SNOW.getDefaultState() : Blocks.FERN.getDefaultState();
            for (int x = -FIELD; x <= FIELD; x++) for (int z = -FIELD; z <= FIELD; z++) world.setBlockState(o.add(x, 7, z), cover);
        }
        var player = f.player();
        player.refreshPositionAndAngles(o.getX() + 0.5, surface, o.getZ() + 0.5, 0, 0);
        player.setVelocity(Vec3d.ZERO);
        player.getInventory().clear();
        for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        world.setTimeOfDay(18000);
    }
}
