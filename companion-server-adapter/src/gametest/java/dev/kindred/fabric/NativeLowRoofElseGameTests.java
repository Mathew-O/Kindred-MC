package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a player goes under its low roof in a cave room, on soul sand and for a pearl too; where a roof is not the answer to
 * an enderman, it does as it did.
 *
 * Technical: F-25c6i17a's guards and F-25c6i17b. STAGED as {@link NativeLowRoofGameTests}: the passage in solid stone, or a cave
 * room of the same length, on easy; the endermen's AI on, one that blinks out of it brought back to where it stood.
 */
public final class NativeLowRoofElseGameTests implements FabricGameTest {
    /**
     * The room, the player's health, whether the enderman is nearly dead (STAGED: 10 of its 40 left, the player knowing it by
     * blows it is told it landed, and its own health then set to {@link #LOW}), the sword, pearls held, and who is there; the
     * floor soul sand or not, and the cobblestone it holds.
     */
    record Scene(String name, boolean room, float health, boolean nearlyDead, Item sword, int pearls, boolean after, int endermen, EntityType<? extends MobEntity> other, boolean soulSand, int blocks) {
        Scene(String name, boolean room, float health, boolean nearlyDead, Item sword, int pearls, boolean after, int endermen) {
            this(name, room, health, nearlyDead, sword, pearls, after, endermen, null, false, 64);
        }
    }

    private static final float LOW = 9;
    /** Ticks in which one that steps near as it is looked at is to be struck (F-25c6i17i): a swing takes 13, a look is given up after 100. */
    private static final int STRUCK_IN = 60;

    /** What was seen: ticks watched, the player's death, the first enderman killed, a roof ever its answer, and that beside another mob. */
    static final class Seen {
        int ticks = -1, died = -1, killed = -1, roofed = -1, roofedBeside, beside, harmed = -1, stepped = -1, struck = -1, off = -1, came = -1;
        Vec3d harmedAt;
        float lowest = 20, roofedAt;
        boolean turned;
    }

    /** A guard: main kills it too in 8 of 10, and loses 1. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofFinish", tickLimit = 2600)
    public void anEndermanNearlyDeadIsKilledAndItLives(TestContext context) {
        run(context, new Scene("Finisher", false, 12, true, Items.STONE_SWORD, 16, true, 1), 400, NativeLowRoofElseGameTests::killedAndAlive);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofSand", tickLimit = 2600)
    public void onSoulSandItKillsTheEndermanFromUnderALowRoof(TestContext context) {
        run(context, new Scene("Sander", false, 9, false, Items.STONE_SWORD, 16, true, 1, null, true, 64), 900, NativeLowRoofElseGameTests::killedAndAlive);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofPearl", tickLimit = 3600)
    public void tooHurtToHuntItGetsAPearlsEndermanFromUnderARoof(TestContext context) {
        run(context, new Scene("Pearler", false, 13, false, Items.STONE_SWORD, 0, false, 2), 1200, NativeLowRoofElseGameTests::killedAndAlive);
    }

    /** F-25c6i17f. STAGED: the two some two and a half blocks off, not after it, where its roof hides their eyes from it. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofPearlNear", tickLimit = 3600)
    public void oneTooNearToBeLookedInTheEyeIsStruckForItsPearl(TestContext context) {
        run(context, new Scene("Nearpearl", false, 13, false, Items.STONE_SWORD, 0, false, 2), 1200, NativeLowRoofElseGameTests::killedAndAlive);
    }

    /**
     * F-25c6i17i. STAGED: as Pearler with one enderman, and two ticks after its look at it has begun that one stands 3 blocks off, where its
     * roof hides its eyes, its AI off till it is struck, 300 ticks at most: seen in a full CI run, where one stood there by itself. Struck
     * within {@link #STRUCK_IN} ticks of that, before the look is given up.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofPearlStep", tickLimit = 3600)
    public void oneThatStepsNearAsItIsLookedAtIsStruck(TestContext context) {
        run(context, new Scene("Steppearl", false, 13, false, Items.STONE_SWORD, 0, false, 1), 1200, (context1, seen, name) -> {
            context1.assertTrue(seen.stepped > 0, "STAGING: " + name + ": none stepped near while looked at");
            context1.assertTrue(seen.struck > 0 && seen.struck - seen.stepped <= STRUCK_IN, name + ": near at " + seen.stepped + ", struck at " + seen.struck);
            killedAndAlive(context1, seen, name);
        });
    }

    /**
     * F-25c6i17i's other way. STAGED: as Steppearl, and with the first blow landed the enderman stands 5 off in its sight, its AI on and not after
     * the player: looked at again, it comes. It is after the player within 120 ticks: 60 of a fight with none in reach, and a look.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofPearlOff", tickLimit = 3600)
    public void oneThatStepsOffAgainIsLookedAtAgain(TestContext context) {
        run(context, new Scene("Offpearl", false, 13, false, Items.STONE_SWORD, 0, false, 1), 1200, (context1, seen, name) -> {
            context1.assertTrue(seen.stepped > 0 && seen.off > 0, "STAGING: " + name + ": near at " + seen.stepped + ", off again at " + seen.off);
            context1.assertTrue(seen.came > 0 && seen.came - seen.off <= 120, name + ": off again at " + seen.off + ", after it at " + seen.came);
            killedAndAlive(context1, seen, name);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofWins", tickLimit = 2600)
    public void aFightItWinsIsNotCutShort(TestContext context) {
        run(context, new Scene("Winner", false, 20, false, Items.IRON_SWORD, 16, true, 1), 600, (context1, seen, name) ->
                context1.assertTrue(seen.roofed < 0 || seen.roofedAt < 10, name + ": under a roof at " + seen.roofed + " with " + seen.roofedAt + " health"));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofPiglin", tickLimit = 2600)
    public void withAZombifiedPiglinInReachItDoesAsItDid(TestContext context) {
        run(context, new Scene("Besider", false, 9, false, Items.STONE_SWORD, 16, true, 1, EntityType.ZOMBIFIED_PIGLIN, false, 64), 400, NativeLowRoofElseGameTests::noneBesideTheOther);
    }

    /** STAGED: hurt by one point of magic, a stand-in for a shot, 15 ticks after it first goes under. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofHarm", tickLimit = 2600)
    public void hurtUnderItsRoofBySomethingElseItLeavesItThere(TestContext context) {
        run(context, new Scene("Harmed", false, 9, false, Items.STONE_SWORD, 16, true, 1), 400, (context1, seen, name) -> {
            context1.assertTrue(seen.harmed > 0, name + ": never under a roof to be hurt there");
            context1.assertTrue(seen.roofedBeside == 0, name + ": under a roof for " + seen.roofedBeside + " ticks where it was hurt");
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofShot", tickLimit = 2600)
    public void withASkeletonShootingAtItItDoesAsItDid(TestContext context) {
        run(context, new Scene("Shotat", false, 9, false, Items.STONE_SWORD, 16, true, 1, EntityType.SKELETON, false, 64), 400, NativeLowRoofElseGameTests::noneBesideTheOther);
    }

    /** Three blocks: the cave room has nine cells to cover, four in its corner. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofScant", tickLimit = 2600)
    public void withTooFewBlocksForAWholeRoofItDoesAsItDid(TestContext context) {
        run(context, new Scene("Scanter", true, 9, false, Items.STONE_SWORD, 16, true, 1, null, false, 3), 400, (context1, seen, name) ->
                context1.assertTrue(seen.roofed < 0, name + ": under a roof at " + seen.roofed));
    }

    static void killedAndAlive(TestContext context, Seen seen, String name) {
        context.assertTrue(seen.died < 0 && seen.killed > 0, name + ": died at " + seen.died + ", an enderman killed at " + seen.killed);
    }

    private static void noneBesideTheOther(TestContext context, Seen seen, String name) {
        context.assertTrue(seen.beside > 0, name + ": the other mob never by");
        context.assertTrue(seen.roofedBeside == 0, name + ": under a roof for " + seen.roofedBeside + " ticks with the other mob by");
    }

    interface Judge { void of(TestContext context, Seen seen, String name); }

    static void run(TestContext context, Scene scene, int watch, Judge judge) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = scene.name();
        BlockPos[] origin = new BlockPos[1];
        int[] joined = {0};
        List<EndermanEntity> mobs = new ArrayList<>();
        MobEntity[] others = new MobEntity[1];
        Seen seen = new Seen();
        int[] back = {0}, near = {0}, looks = {0};
        boolean[] told = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                // The game lets nothing hurt a player for 60 ticks after it joins: begun before that, no blow counts while it builds its roof.
                .createAndAdd(() -> {
                    if (joined[0] == 0) joined[0] = context.getWorld().getServer().getTicks();
                    context.assertTrue(context.getWorld().getServer().getTicks() - joined[0] > 80, "Its joining shield over");
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = 23;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 9, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 8, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean open = (z == 0 || scene.room() && Math.abs(z) <= 8) && Math.abs(x) <= 8 && y >= 0 && y <= 2;
                        if (scene.soulSand() && y == -1 && z == 0 && Math.abs(x) <= 8) world.setBlockState(cell, Blocks.SOUL_SAND.getDefaultState());
                        else world.setBlockState(cell, open ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    BlockPos frame = o.add(-20, -1, -20);
                    NativeHurtPearlGameTests.litFrame(world, frame);
                    world.getEntitiesByClass(MobEntity.class, new Box(o).expand(r + 32), e -> true).forEach(MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var server = world.getServer();
                    var difficulty = world.getDifficulty();
                    FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true)); // The server's own, for the tests after this one.
                    server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(scene.sword()));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, scene.blocks()));
                    if (scene.blocks() == 64) inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE)); // None with few blocks: it would dig itself more.
                    inventory.setStack(5, new ItemStack(Items.BLAZE_ROD, 6));
                    if (scene.pearls() > 0) inventory.setStack(6, new ItemStack(Items.ENDER_PEARL, scene.pearls()));
                    inventory.selectedSlot = 0;
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    if (scene.health() >= 20) {
                        player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                        player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                        player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    }
                    player.setHealth(scene.health());
                    player.getHungerManager().setFoodLevel(17);
                    player.getHungerManager().setSaturationLevel(0);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its place"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    for (int i = 0; i < scene.endermen(); i++) {
                        var enderman = EntityType.ENDERMAN.create(world);
                        place(enderman, origin[0], scene, i);
                        enderman.setPersistent();
                        if (scene.nearlyDead()) enderman.setHealth(10);
                        if (scene.after()) rouse(enderman, f);
                        world.spawnEntity(enderman);
                        mobs.add(enderman);
                    }
                    if (scene.other() != null) {
                        var other = others[0] = scene.other().create(world);
                        boolean shoots = other instanceof net.minecraft.entity.mob.SkeletonEntity;
                        other.refreshPositionAndAngles(origin[0].getX() + (shoots ? -6.5 : -0.9), origin[0].getY(), origin[0].getZ() + 0.5, -90, 0);
                        if (shoots) other.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                        other.setPersistent();
                        other.setTarget(f.player());
                        if (other instanceof net.minecraft.entity.mob.Angerable angry) {
                            angry.setAngryAt(f.player().getUuid());
                            angry.setAngerTime(2000);
                        }
                        world.spawnEntity(other);
                    }
                    f.player().setHealth(scene.health());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    seen.ticks = 0;
                    context.runAtEveryTick(() -> {
                        if (seen.ticks < 0 || seen.died >= 0 || told[0]) return;
                        seen.ticks++;
                        var player = f.player();
                        if (player == null || !player.isAlive()) { seen.died = seen.ticks; return; }
                        context.getWorld().setTimeOfDay(1000);
                        // STAGED: out of its ground by a blink, it is back where it stood a second later.
                        for (int i = 0; i < mobs.size(); i++) {
                            var mob = mobs.get(i);
                            if (!mob.isAlive() || seen.ticks % 20 != 0 || within(mob, origin[0], scene)) continue;
                            back[0]++;
                            boolean after = mob.getTarget() == player;
                            place(mob, origin[0], scene, i);
                            if (after) mob.setTarget(player);
                        }
                        if (!seen.turned && scene.nearlyDead()) {
                            // STAGED: its blows of 25 and of 5 already landed, told to it as a blow of its own is.
                            if (seen.ticks == 3 || seen.ticks == 5) f.runtime.nativeBody(f.id).orElseThrow().beliefs().hit(mobs.getFirst().getUuid(), 40, false, seen.ticks == 3 ? 25 : 5, context.getWorld().getTime());
                            if (seen.ticks == 6) player.setHealth(LOW);
                            seen.turned = seen.ticks >= 6;
                        }
                        if (name.equals("Steppearl") || name.equals("Offpearl")) stepsNear(scene, f, mobs.getFirst(), seen, looks);
                        seen.lowest = Math.min(seen.lowest, player.getHealth());
                        boolean roof = f.runtime.panelBots(Actor.console()).getFirst().goalProgress().toLowerCase(java.util.Locale.ROOT).contains("low roof");
                        if (roof && seen.roofed < 0) {
                            seen.roofed = seen.ticks;
                            seen.roofedAt = player.getHealth();
                        }
                        if (name.equals("Harmed") && seen.roofed > 0 && seen.ticks == seen.roofed + 15) {
                            seen.harmed = seen.ticks;
                            seen.harmedAt = player.getPos();
                            player.hurtTime = 0;
                            player.timeUntilRegen = 0;
                            boolean hurt = player.damage(player.getDamageSources().magic(), 1);
                            KindredMod.LOGGER.info("LOWROOFELSE Harmed at tick {}: {}, health {}", seen.ticks, hurt, player.getHealth());
                        }
                        if (roof && seen.harmed > 0 && seen.ticks > seen.harmed + 20 && player.getPos().isInRange(seen.harmedAt, 1.4)) seen.roofedBeside++;
                        var other = others[0];
                        near[0] = other != null && other.isAlive() && other.getTarget() == player && (other instanceof net.minecraft.entity.mob.SkeletonEntity || other.distanceTo(player) < 2.9) && player.canSee(other) ? near[0] + 1 : 0;
                        if (near[0] > 0) seen.beside++;
                        // Its answer is changed at its next decision: a second for that.
                        if (roof && near[0] > 20) seen.roofedBeside++;
                        if (seen.killed < 0 && mobs.stream().anyMatch(mob -> !mob.isAlive())) seen.killed = seen.ticks;
                    });
                })
                .createAndAdd(() -> context.assertTrue(seen.died >= 0 || seen.killed > 0 && seen.ticks > seen.killed + 40 || seen.ticks > watch, "Watched: " + seen.ticks))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("LOWROOFELSE {}: killed at {}, died at {}, under a roof first at {}, with {} health, beside another mob {} ticks and under a roof then {}, lowest {}, brought back {} times, {} ticks | {}", name, seen.killed,
                                seen.died, seen.roofed, seen.roofedAt, seen.beside, seen.roofedBeside, seen.lowest, back[0], seen.ticks, f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    mobs.forEach(EndermanEntity::discard);
                    if (others[0] != null) others[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> judge.of(context, seen, name))
                .completeIfSuccessful();
    }

    /** STAGED (F-25c6i17i): once, two ticks into its fight from under its roof and the enderman not after it yet, that stands 3 off with its AI off till struck. */
    private static void stepsNear(Scene scene, NativePaidSkillsGameTests.Fixture f, EndermanEntity mob, Seen seen, int[] looks) {
        var player = f.player();
        if (seen.stepped < 0) {
            looks[0] = f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains(LowRoofStand.FIGHT) && mob.getTarget() == null ? looks[0] + 1 : 0;
            if (looks[0] < 2) return;
            seen.stepped = seen.ticks;
            double side = mob.getX() > player.getX() ? 1 : -1;
            mob.setAiDisabled(true);
            mob.refreshPositionAndAngles(player.getX() + side * 3, player.getY(), player.getZ(), side > 0 ? 90 : -90, 0);
            KindredMod.LOGGER.info("LOWROOFELSE Stepped at tick {}: one steps to {} off, its eyes {}", seen.ticks, String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(mob)), player.canSee(mob) ? "in sight" : "hidden");
            return;
        }
        if (seen.struck < 0 && mob.getHealth() < mob.getMaxHealth()) seen.struck = seen.ticks;
        if (scene.name().equals("Offpearl") && seen.struck > 0 && seen.off < 0) {
            seen.off = seen.ticks;
            double side = mob.getX() > player.getX() ? 1 : -1;
            mob.refreshPositionAndAngles(player.getX() + side * 5, player.getY(), player.getZ(), side > 0 ? 90 : -90, 0);
            mob.setAttacker(null); // Not after it for the blow: struck out of its sight one doesn't turn on the player.
            mob.setTarget(null);
            KindredMod.LOGGER.info("LOWROOFELSE Offpearl at tick {}: it steps off to {}, its eyes {}", seen.ticks, String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(mob)), player.canSee(mob) ? "in sight" : "hidden");
        } else if (seen.off > 0 && seen.came < 0 && mob.getTarget() == player) {
            seen.came = seen.ticks;
            KindredMod.LOGGER.info("LOWROOFELSE Offpearl at tick {}: it is after the player", seen.ticks);
        }
        if (mob.isAlive() && mob.isAiDisabled() && (seen.struck > 0 || seen.ticks > seen.stepped + 300)) {
            mob.setAiDisabled(false);
            KindredMod.LOGGER.info("LOWROOFELSE Stepped at tick {}: its AI on again, {} health", seen.ticks, mob.getHealth());
        }
    }

    /** One after the player beside it; one of two not after it at either end. */
    private static void place(EndermanEntity mob, BlockPos o, Scene scene, int i) {
        double off = scene.after() ? 1 : (i == 0 ? 1 : -1) * (scene.name().equals("Nearpearl") ? 2.6 : 7);
        mob.refreshPositionAndAngles(o.getX() + 0.5 + off, o.getY(), o.getZ() + 0.5, off > 0 ? 90 : -90, 0);
    }

    private static boolean within(EndermanEntity mob, BlockPos o, Scene scene) {
        return new Box(o).expand(9, 1, scene.room() ? 9 : 0.5).expand(0, 1, 0).contains(mob.getPos());
    }

    private static void rouse(EndermanEntity mob, NativePaidSkillsGameTests.Fixture f) {
        mob.setTarget(f.player());
        mob.setAngryAt(f.player().getUuid());
        mob.setAngerTime(600);
    }
}
