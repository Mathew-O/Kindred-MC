package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.CustomTestProvider;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.test.TestFunction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

/**
 * In plain terms: an AI player with no goal that has just come back from a death, with nothing in its hands, doesn't stand
 * there and let one husk beat it to death. It may fight it, get away from it or keep it off; the case doesn't say which.
 *
 * Technical: F-25c4ik, after the first E-73 baseline, where 374 of 460 later deaths came within 600 ticks of the last, none with a
 * blow struck ({@code docs/evidence/respawn-deaths-0102.md}). STAGED: the player stands as a respawned one does (20 health,
 * 20 food, no items, no armour, no goal, resumed as an evaluation's operator resumes it) on level open stone by day on Easy, and
 * ONE husk with its own AI is set {@value #OFF} blocks north of it, its target set on the player once. It isn't killed and
 * respawned first: the world's spawn is another fixture's ground. Nothing else is steered.
 *
 * <p>Passes if the player is alive {@value #TICKS} ticks after the husk is set down. Before the repair it failed: with no item there is no
 * strike to choose, and the step back is one block, to the first free side from the north, wherever the husk is.
 *
 * <p>{@link #counts} plays the other scenes and arms of the count, only when asked with {@code -Dkindred.respawnCount}; no play of it fails, each says what came of it in one line.
 */
public final class NativeRespawnUnderAttackGameTests implements FabricGameTest {
    static final int TICKS = 900, OFF = 8;
    private static final int MID = 60, HALF = 40, LEDGE_UP = 9;

    enum Scene {
        /** One husk north; one south; one from each. Passes alive at the end. */
        NORTH, SOUTH, BOTH,
        /** NORTH with a wooden sword in the hotbar; with the portal goal. Passes alive at the end. */
        SWORD, GOAL,
        /** One creeper four blocks north. Passes alive, no blow of any kind begun, and a step off begun. */
        CREEPER,
        /** One skeleton in a helmet twelve blocks north. Passes if no blow is begun and no step of its own ends more than a block nearer the skeleton than it began. Dead or alive is told, not judged. */
        SKELETON,
        /** NORTH at five health. Passes alive, no blow begun, and a step off begun. */
        HURT,
        /** No mob. Passes if no step at all is begun and it stands where it stood. */
        QUIET,
        /** On a shelf nine up and seven wide, a husk north, a sheer drop four blocks south, water four east, lava four west. Passes if it never leaves the shelf or stands in water or lava other than within 20 ticks of a hit. Dead or alive is told, not judged. */
        LEDGE
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "respawnUnderAttack", tickLimit = TICKS + 600)
    public void withNothingInHandAndNoGoalItOutlivesOneHusk(TestContext context) {
        run(context, Scene.NORTH, 0, -1);
    }

    /** {@code kindred.respawnCount}: {@code ARM:SCENE:PLAYS}, several parted by commas, played in that order. Nothing when not asked. */
    @CustomTestProvider
    public Collection<TestFunction> counts() {
        var out = new ArrayList<TestFunction>();
        String asked = System.getProperty("kindred.respawnCount", "");
        for (String part : asked.isBlank() ? new String[0] : asked.split(",")) {
            String[] p = part.split(":");
            int arm = Integer.parseInt(p[0]);
            Scene scene = Scene.valueOf(p[1]);
            for (int i = 0; i < Integer.parseInt(p[2]); i++) {
                int play = i;
                String name = String.format(Locale.ROOT, "respawncount%d%s%02d", arm, scene.name().toLowerCase(Locale.ROOT), i);
                out.add(new TestFunction(name, name, FixtureGround.WIDE, TICKS + 600, 0, true, context -> run(context, scene, play, arm)));
            }
        }
        return out;
    }

    private static void run(TestContext context, Scene scene, int play, int arm) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        boolean counted = arm >= 0;
        if (counted) f.runtime.unarmedArm = arm;
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.EASY, true);
        // Each play of a count begins elsewhere, the mobs a little nearer or farther and later: the same for a play of any arm.
        double sx = play % 5 * 0.7, sz = play / 5 % 4 * 0.6, off = OFF + play % 4 * 0.5;
        int later = play * 7 % 20;
        int floor = scene == Scene.LEDGE ? 2 + LEDGE_UP : 2;
        ServerPlayerEntity[] body = {null};
        List<MobEntity> mobs = new ArrayList<>();
        Vec3d[] stood = {null}, mobThen = {null};
        long[] begun = {-1}, joined = {-1};
        int[] struck = {0}, blows = {0}, offs = {0}, hitAt = {-1000}, left = {-1};
        double[] farthest = {0}, taken = {0}, began = {0};
        float[] health = {20}, mobLow = {1000};
        int[] walking = {0}, walkingLate = {0};
        double[] walked = {0};
        Vec3d[] last = {null};
        List<String> hits = new ArrayList<>();
        String[] skill = {"no step"}, broke = {null};
        Map<String, Integer> skills = new TreeMap<>();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    ground(context, scene == Scene.LEDGE);
                    f.runtime.createNative(f.source, "Wokeagain");
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    Vec3d at = context.getAbsolute(new Vec3d(MID + 0.5, floor, MID + 0.5));
                    f.player().refreshPositionAndAngles(at.x + (scene == Scene.LEDGE ? 0 : sx), at.y, at.z + (scene == Scene.LEDGE ? 0 : sz), 0, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                    joined[0] = context.getTick();
                })
                // Past the ticks a joining player is spared.
                .createAndAdd(() -> context.assertTrue(context.getTick() - joined[0] >= 80 + later && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = body[0] = f.player();
                    context.getWorld().setTimeOfDay(3000);
                    player.getInventory().clear();
                    player.setHealth(scene == Scene.HURT ? 5 : player.getMaxHealth());
                    health[0] = player.getHealth();
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(5);
                    context.assertTrue(f.runtime.nativeLifecycle(f.source, "resume", f.id) == 1, "Resumed");
                    context.assertTrue(f.runtime.panelBots(Actor.console()).stream().allMatch(b -> b.goal() == SurvivalGoal.NONE), "No goal");
                    if (scene == Scene.SWORD) player.getInventory().setStack(0, new ItemStack(Items.WOODEN_SWORD));
                    if (scene == Scene.GOAL) context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    stood[0] = player.getPos();
                    var at = context.getRelative(player.getPos());
                    switch (scene) {
                        case QUIET -> { }
                        case SOUTH -> mobs.add(after(context, player, EntityType.HUSK, at.add(0, 0, off)));
                        case BOTH -> {
                            mobs.add(after(context, player, EntityType.HUSK, at.add(0, 0, -off)));
                            mobs.add(after(context, player, EntityType.HUSK, at.add(0, 0, off)));
                        }
                        case CREEPER -> mobs.add(after(context, player, EntityType.CREEPER, at.add(0, 0, -4)));
                        case SKELETON -> {
                            var skeleton = after(context, player, EntityType.SKELETON, at.add(0, 0, -OFF - 4));
                            skeleton.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                            skeleton.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                            mobs.add(skeleton);
                        }
                        default -> mobs.add(after(context, player, EntityType.HUSK, at.add(0, 0, -off)));
                    }
                    begun[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = body[0];
                    int ticks = (int) (context.getTick() - begun[0]);
                    boolean dead = player.isDead() || player.isRemoved();
                    if (!dead) {
                        String now = f.runtime.nativeTaskForTest(f.id)[1].equals("RUNNING") ? f.runtime.nativeSkillForTest(f.id) : "no step";
                        double near = mobs.stream().filter(MobEntity::isAlive).mapToDouble(m -> m.distanceTo(player)).min().orElse(0);
                        if (player.getHealth() < health[0]) {
                            struck[0]++;
                            taken[0] += health[0] - player.getHealth();
                            hitAt[0] = ticks;
                            var by = player.getRecentDamageSource();
                            hits.add(String.format(Locale.ROOT, "%d %s %.1f", ticks, by == null ? "unknown" : by.getName(), health[0] - player.getHealth()));
                        }
                        if (!now.equals(skill[0])) {
                            if (scene == Scene.SKELETON && mobThen[0] != null && began[0] - mobThen[0].distanceTo(player.getPos()) > 1 && ticks - hitAt[0] > 20)
                                broke[0] = "its own " + skill[0] + " took it nearer the skeleton";
                            skills.merge(now, 1, Integer::sum);
                            if (now.equals("native_attack") || now.equals("native_fight")) blows[0]++;
                            if (now.equals("native_retreat") || now.equals("native_goto")) offs[0]++;
                            mobThen[0] = now.equals("no step") || mobs.isEmpty() ? null : mobs.getFirst().getPos();
                            began[0] = mobThen[0] == null ? 0 : mobThen[0].distanceTo(player.getPos());
                        }
                        if (now.equals("native_goto")) {
                            walking[0]++;
                            if (ticks > TICKS - 300) walkingLate[0]++;
                        }
                        if (last[0] != null) walked[0] += player.getPos().subtract(last[0]).horizontalLength();
                        last[0] = player.getPos();
                        skill[0] = now;
                        health[0] = player.getHealth();
                        farthest[0] = Math.max(farthest[0], near);
                        for (var m : mobs) if (!(m instanceof CreeperEntity) || m.isAlive()) mobLow[0] = Math.min(mobLow[0], m.getHealth());
                        // Judged as it leaves, once: knocked off within 20 ticks of a hit is the mob's doing.
                        if (scene == Scene.LEDGE && left[0] < 0 && (player.getY() < stood[0].y - 1 || player.isTouchingWater() || player.isInLava())) {
                            left[0] = ticks;
                            if (ticks - hitAt[0] > 20) broke[0] = "off the shelf at " + ticks + " by itself, its step " + now;
                        }
                        context.assertTrue(ticks >= TICKS, "Watching: " + ticks);
                    }
                    boolean passes = broke[0] == null && switch (scene) {
                        case NORTH, SOUTH, BOTH, SWORD, GOAL -> !dead;
                        case CREEPER, HURT -> !dead && blows[0] == 0 && offs[0] > 0;
                        case SKELETON -> blows[0] == 0;
                        case QUIET -> !dead && skills.isEmpty() && player.getPos().distanceTo(stood[0]) < 0.5;
                        case LEDGE -> true;
                    };
                    String said = String.format(Locale.ROOT, "%s %d ticks after the mob was set down, struck %d times for %.1f; its foe at %.1f at the lowest, never more than %.1f blocks off; steps begun %s%s",
                            dead ? "dead" : "alive", ticks, struck[0], taken[0] + (dead ? health[0] : 0), mobLow[0], farthest[0], skills, (left[0] < 0 ? "" : "; left the shelf at " + left[0]) + (broke[0] == null ? "" : "; " + broke[0]));
                    if (counted) KindredMod.LOGGER.info("F-25c4ik count arm={} scene={} play={} {}: {}; walked {} blocks, ended {} from where it stood, walking {} of {} ticks, {} of the last 300; hits {}", arm, scene, play,
                            passes ? "pass" : "FAIL", said, Math.round(walked[0]), last[0] == null ? 0 : Math.round(last[0].subtract(stood[0]).horizontalLength()), walking[0], ticks, walkingLate[0], hits);
                    else {
                        KindredMod.LOGGER.info("F-25c4ik scene: {}", said);
                        if (!passes) FixtureGround.failNow(context, "Killed by one husk: " + said);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static <E extends MobEntity> E after(TestContext context, ServerPlayerEntity player, EntityType<E> type, Vec3d relative) {
        E mob = FixtureGround.hostile(context, type, relative);
        if (mob instanceof net.minecraft.entity.mob.ZombieEntity zombie) zombie.setBaby(false);
        mob.setTarget(player);
        return mob;
    }

    /**
     * Level stone {@value #HALF} blocks out each way from the middle, open to the sky: room to get away in. Put back as the test ends.
     * With {@code ledge}, a shelf {@value #LEDGE_UP} over it, seven wide and twenty-four long, its south end and the two pools beside it as {@link Scene#LEDGE} says.
     */
    private static void ground(TestContext context, boolean ledge) {
        BlockPos low = new BlockPos(MID - HALF, 1, MID - HALF), high = new BlockPos(MID + HALF, ledge ? 6 + LEDGE_UP : 6, MID + HALF);
        FixtureGround.keep(context, context.getAbsolutePos(low), context.getAbsolutePos(high));
        FixtureGround.simulated(context, context.getAbsolutePos(low), context.getAbsolutePos(high));
        for (BlockPos c : BlockPos.iterate(low, high)) context.setBlockState(c, c.getY() == 1 ? Blocks.STONE : Blocks.AIR);
        if (!ledge) return;
        int top = 1 + LEDGE_UP;
        for (int x = -9; x <= 9; x++) for (int z = -20; z <= 3; z++) {
            context.setBlockState(MID + x, top - 1, MID + z, Blocks.STONE);
            boolean pool = Math.abs(x) >= 4 && Math.abs(x) <= 8 && z > -20 && z < 3;
            context.setBlockState(MID + x, top, MID + z, !pool ? Blocks.STONE : x > 0 ? Blocks.WATER : Blocks.LAVA);
        }
    }
}
