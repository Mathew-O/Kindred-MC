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
 * <p>{@link #counts} plays the other scenes of the count, only when asked with {@code -Dkindred.respawnCount}; no play of it fails, each says what came of it in one line.
 */
public final class NativeRespawnUnderAttackGameTests implements FabricGameTest {
    static final int TICKS = 900, OFF = 8;
    private static final int MID = 60, HALF = 40, LEDGE_UP = 9, GONE = 160, BACK_TO_IT = 60;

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
        LEDGE,
        /**
         * In a closed room, five by five inside, with a shut door to the south and three glass windows a side at eye height (two
         * beside the door); a zombie in a helmet outside, its side and distance by play. Passes alive, never out of the room. HOUSE_OPEN: the same with no glass
         * in the windows, so that it sees and is seen. HIDEOUT: shut in one cell two high, one gap at eye height toward the zombie.
         * HOUSE_BREAKER: HOUSE_OPEN with a zombie of the kind that can break doors. It can't on Easy, yet its own paths lead through them shut.
         * HOUSE_STROLL: HOUSE_OPEN with a zombie that only walks to and fro outside the window, the player its target all the while.
         */
        HOUSE, HOUSE_OPEN, HIDEOUT, HOUSE_BREAKER, HOUSE_STROLL,
        /**
         * NORTH, the husk taken away {@value #GONE} ticks on, health and food made full again; UNTOUCHED: no mob at all, the same done at the
         * same tick. In odd plays it is made hungry then, with raw beef, a furnace and coal in its hotbar. Passes if, its walk under way then
         * once over, it begins no step to the end, or, hungry, only eats, and has its furnace still.
         */
        AFTER, UNTOUCHED,
        /** AFTER, hungry in every play; the husk taken away in half, put out of range for good in the others. Passes if it begins to eat within {@value #BACK_TO_IT} ticks. */
        RETURN;

        boolean house() { return this == HOUSE || this == HOUSE_OPEN || this == HOUSE_BREAKER || this == HOUSE_STROLL; }
        boolean shut() { return house() || this == HIDEOUT; }
        boolean later() { return this == AFTER || this == UNTOUCHED || this == RETURN; }
    }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "respawnUnderAttack", tickLimit = TICKS + 600)
    public void withNothingInHandAndNoGoalItOutlivesOneHusk(TestContext context) {
        run(context, Scene.NORTH, 0, false);
    }

    /** In its house, a zombie outside at the open window: it stays in. The first repair walked off from any mob that saw it, out through its own door, 20 times in 20. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "respawnShutIn", tickLimit = TICKS + 600)
    public void shutInItsHouseItStaysInFromAZombieOutside(TestContext context) {
        run(context, Scene.HOUSE_BREAKER, 0, false);
    }

    /** The same, the zombie walking to and fro outside: a path it is on past the window is no way in to the player. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "respawnShutInStroll", tickLimit = TICKS + 600)
    public void shutInItsHouseItStaysInFromAZombieStrollingBy(TestContext context) {
        run(context, Scene.HOUSE_STROLL, 0, false);
    }

    /** {@code kindred.respawnCount}: {@code SCENE:PLAYS} or {@code SCENE:PLAYS:FROM}, the plays numbered from there (a start comes round after two hundred and forty), several parted by commas, played in that order. Nothing when not asked. */
    @CustomTestProvider
    public Collection<TestFunction> counts() {
        var out = new ArrayList<TestFunction>();
        String asked = System.getProperty("kindred.respawnCount", "");
        for (String part : asked.isBlank() ? new String[0] : asked.split(",")) {
            String[] p = part.split(":");
            Scene scene = Scene.valueOf(p[0]);
            for (int i = 0; i < Integer.parseInt(p[1]); i++) {
                int play = i + (p.length > 2 ? Integer.parseInt(p[2]) : 0);
                String name = String.format(Locale.ROOT, "respawncount%s%02d", scene.name().toLowerCase(Locale.ROOT), play);
                out.add(new TestFunction(name, name, FixtureGround.WIDE, TICKS + 600, 0, true, context -> run(context, scene, play, true)));
            }
        }
        return out;
    }

    private static void run(TestContext context, Scene scene, int play, boolean counted) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.EASY, true);
        // Each play of a count begins elsewhere, the mobs a little nearer or farther and later: the same each time that play is asked for.
        int round = play / 20 % 12;
        double sx = play % 5 * 0.7 + round * 0.17, sz = play / 5 % 4 * 0.6 + round * 0.11, off = OFF + play % 4 * 0.5 + round * 0.12;
        int later = play * 7 % 20 + round;
        int floor = scene == Scene.LEDGE ? 2 + LEDGE_UP : 2;
        // Shut in, its start stays within its walls.
        double inX = scene.house() ? (play % 5 - 2) * 0.5 + round % 4 * 0.12 : 0, inZ = scene.house() ? (play / 5 % 4 - 1.5) * 0.6 + round / 4 * 0.1 : 0;
        boolean standsMid = scene == Scene.LEDGE || scene.shut();
        ServerPlayerEntity[] body = {null};
        List<MobEntity> mobs = new ArrayList<>();
        Vec3d[] stood = {null}, mobThen = {null};
        long[] begun = {-1}, joined = {-1};
        int[] struck = {0}, blows = {0}, offs = {0}, hitAt = {-1000}, left = {-1};
        double[] farthest = {0}, taken = {0}, began = {0};
        float[] health = {20}, mobLow = {1000};
        int[] walking = {0}, walkingLate = {0}, seen = {0}, wanted = {0}, eats = {-1}, ended = {-1};
        boolean[] settled = {false};
        List<String> stepsAfter = new ArrayList<>();
        double[] walked = {0};
        Vec3d[] last = {null};
        List<String> hits = new ArrayList<>();
        String[] skill = {"no step"}, broke = {null};
        Map<String, Integer> skills = new TreeMap<>();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    ground(context, scene == Scene.LEDGE);
                    if (scene.shut()) shutIn(context, scene, play % 4);
                    f.runtime.createNative(f.source, "Wokeagain");
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    Vec3d at = context.getAbsolute(new Vec3d(MID + 0.5, floor, MID + 0.5));
                    f.player().refreshPositionAndAngles(at.x + (standsMid ? inX : sx), at.y, at.z + (standsMid ? inZ : sz), 0, 0);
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
                        case QUIET, UNTOUCHED -> { }
                        case HOUSE, HOUSE_OPEN, HIDEOUT, HOUSE_BREAKER, HOUSE_STROLL -> {
                            var side = SIDES[play % 4];
                            double far = (scene.house() ? 5 : 3) + play / 4 % 5 * 0.8 + round % 4 * 0.3 + round / 4 * 0.15, aside = round % 2;
                            var zombie = after(context, player, EntityType.ZOMBIE, new Vec3d(MID + 0.5 + side.getOffsetX() * far + side.getOffsetZ() * aside, 2,
                                    MID + 0.5 + side.getOffsetZ() * far + side.getOffsetX() * aside));
                            zombie.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                            if (scene == Scene.HOUSE_BREAKER) zombie.setCanBreakDoors(true);
                            if (scene == Scene.HOUSE_STROLL) zombie.clearGoals(goal -> true);
                            mobs.add(zombie);
                        }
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
                        if (scene == Scene.HOUSE_STROLL && ticks % 60 == 0) {
                            var side = SIDES[play % 4];
                            double along = ticks % 120 == 0 ? 3 : -3, out = 5.5;
                            Vec3d to = context.getAbsolute(new Vec3d(MID + 0.5 + side.getOffsetX() * out + side.getOffsetZ() * along, 2, MID + 0.5 + side.getOffsetZ() * out + side.getOffsetX() * along));
                            mobs.getFirst().setTarget(player);
                            mobs.getFirst().getNavigation().startMovingTo(to.x, to.y, to.z, 1);
                        }
                        if (!mobs.isEmpty() && mobs.getFirst().isAlive()) {
                            if (player.canSee(mobs.getFirst())) seen[0]++;
                            if (mobs.getFirst().getTarget() == player) wanted[0]++;
                        }
                        if (scene.shut() && broke[0] == null) {
                            Vec3d in = player.getPos().subtract(context.getAbsolute(new Vec3d(MID + 0.5, 2, MID + 0.5)));
                            if (Math.max(Math.abs(in.x), Math.abs(in.z)) > (scene.house() ? 3 : 1)) broke[0] = "out at " + ticks + ", its step " + now;
                        }
                        if (scene.later() && ticks == GONE) {
                            if (scene == Scene.RETURN && play / 2 % 2 == 1) for (var m : mobs) {
                                m.setAiDisabled(true);
                                Vec3d edge = context.getAbsolute(new Vec3d(MID + 0.5, 2, MID - HALF + 1.5));
                                m.refreshPositionAndAngles(edge.x, edge.y, edge.z, 0, 0);
                            } else mobs.forEach(MobEntity::discard);
                            player.setHealth(player.getMaxHealth());
                            boolean hungry = play % 2 == 1 || scene == Scene.RETURN;
                            player.getHungerManager().setFoodLevel(hungry ? 10 : 20);
                            player.getHungerManager().setSaturationLevel(hungry ? 0 : 5);
                            if (hungry) {
                                player.getInventory().setStack(0, new ItemStack(Items.BEEF, 3));
                                player.getInventory().setStack(1, new ItemStack(Items.FURNACE));
                                player.getInventory().setStack(2, new ItemStack(Items.COAL, 2));
                            }
                        } else if (scene.later() && ticks > GONE) {
                            if (eats[0] < 0 && now.equals("native_eat")) eats[0] = ticks - GONE;
                            if (settled[0] && !now.equals(skill[0]) && !now.equals("no step")) stepsAfter.add(now);
                            if (!now.equals("native_goto") && !now.equals("native_retreat")) {
                                if (!settled[0] && !now.equals("no step")) stepsAfter.add(now);
                                if (!settled[0]) ended[0] = ticks - GONE;
                                settled[0] = true;
                            }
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
                        case HOUSE, HOUSE_OPEN, HIDEOUT, HOUSE_BREAKER, HOUSE_STROLL -> !dead;
                        case RETURN -> !dead && eats[0] >= 0 && eats[0] <= BACK_TO_IT;
                        case AFTER, UNTOUCHED -> !dead && settled[0] && (play % 2 == 0 ? stepsAfter.isEmpty()
                                : !stepsAfter.isEmpty() && stepsAfter.stream().allMatch("native_eat"::equals) && player.getInventory().count(Items.FURNACE) == 1);
                    };
                    String said = String.format(Locale.ROOT, "%s %d ticks after the mob was set down, struck %d times for %.1f; its foe at %.1f at the lowest, never more than %.1f blocks off; steps begun %s%s",
                            dead ? "dead" : "alive", ticks, struck[0], taken[0] + (dead ? health[0] : 0), mobLow[0], farthest[0], skills, (left[0] < 0 ? "" : "; left the shelf at " + left[0]) + (broke[0] == null ? "" : "; " + broke[0]));
                    if (counted) KindredMod.LOGGER.info("F-25c4ik count scene={} play={} {}: {}; walked {} blocks, ended {} from where it stood, walking {} of {} ticks, {} of the last 300; hits {}; its foe in sight {} ticks, after it {}; steps after {}, its walk over {} ticks on, eating {} on", scene, play,
                            passes ? "pass" : "FAIL", said, Math.round(walked[0]), last[0] == null ? 0 : Math.round(last[0].subtract(stood[0]).horizontalLength()), walking[0], ticks, walkingLate[0], hits, seen[0], wanted[0], stepsAfter, ended[0], eats[0]);
                    else {
                        KindredMod.LOGGER.info("F-25c4ik scene: {}", said);
                        if (!passes) FixtureGround.failNow(context, (scene == Scene.NORTH ? "Killed by one husk: " : "Out of its house, or dead: ") + said);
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

    private static final net.minecraft.util.math.Direction[] SIDES = {net.minecraft.util.math.Direction.NORTH, net.minecraft.util.math.Direction.EAST,
            net.minecraft.util.math.Direction.WEST, net.minecraft.util.math.Direction.SOUTH};

    /** The walls and roof of {@link Scene#HOUSE} or {@link Scene#HIDEOUT} round the middle, on the ground laid; a hideout's gap toward side {@code toward}. */
    private static void shutIn(TestContext context, Scene scene, int toward) {
        int r = scene.house() ? 3 : 1, roof = scene.house() ? 5 : 4;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = 2; y <= roof; y++) {
            boolean wall = y == roof || Math.abs(x) == r || Math.abs(z) == r;
            boolean window = scene.house() && y == 3 && (Math.abs(x) == r) != (Math.abs(z) == r) && Math.min(Math.abs(x), Math.abs(z)) <= 1;
            if (wall) context.setBlockState(MID + x, y, MID + z, !window ? Blocks.STONE_BRICKS : scene == Scene.HOUSE ? Blocks.GLASS : Blocks.AIR);
        }
        if (scene.house()) {
            var door = Blocks.OAK_DOOR.getDefaultState().with(net.minecraft.block.DoorBlock.FACING, net.minecraft.util.math.Direction.NORTH);
            context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(MID, 2, MID + r)), door, 2);
            context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(MID, 3, MID + r)), door.with(net.minecraft.block.DoorBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.UPPER), 2);
        } else {
            context.setBlockState(MID + SIDES[toward].getOffsetX(), 3, MID + SIDES[toward].getOffsetZ(), Blocks.AIR);
        }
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
