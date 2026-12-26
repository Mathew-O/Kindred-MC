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
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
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
 * In plain terms: where a low roof is not the answer to an enderman, a player does as it did; and too hurt to hunt one for its
 * pearl, it gets the pearl from under a roof.
 *
 * Technical: F-25c6i17a's guards and F-25c6i17b. STAGED as {@link NativeLowRoofGameTests}: the passage in solid stone, or a cave
 * room of the same length, on easy; the endermen's AI on, one that blinks out of it brought back to where it stood.
 */
public final class NativeLowRoofElseGameTests implements FabricGameTest {
    /**
     * The room, the player's health, whether the enderman is nearly dead (STAGED: 10 of its 40 left, the player knowing it by
     * blows it is told it landed, and its own health then set to {@link #LOW}), the sword, pearls held, and who is there.
     */
    private record Scene(String name, boolean room, float health, boolean nearlyDead, Item sword, int pearls, boolean after, int endermen, boolean piglin) {}

    private static final float LOW = 9;

    /** What was seen: ticks watched, the player's death, the first enderman killed, a roof ever its answer, and that beside another mob. */
    private static final class Seen {
        int ticks = -1, died = -1, killed = -1, roofed = -1, roofedBeside, beside;
        float lowest = 20, roofedAt;
        boolean turned;
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofFinish", tickLimit = 2600)
    public void twoBlowsFromItsEndTheEndermanIsFinished(TestContext context) {
        run(context, new Scene("Finisher", false, 12, true, Items.STONE_SWORD, 16, true, 1, false), 400, (seen, name) -> {
            context.assertTrue(seen.roofed < 0 && seen.died < 0 && seen.killed > 0, name + ": under a roof at " + seen.roofed + ", died at " + seen.died + ", killed it at " + seen.killed);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofWins", tickLimit = 2600)
    public void aFightItWinsIsNotCutShort(TestContext context) {
        run(context, new Scene("Winner", false, 20, false, Items.IRON_SWORD, 16, true, 1, false), 600, (seen, name) -> {
            context.assertTrue(seen.roofed < 0 || seen.roofedAt < 10, name + ": under a roof at " + seen.roofed + " with " + seen.roofedAt + " health");
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofOpen", tickLimit = 2600)
    public void onOpenGroundItDoesAsItDid(TestContext context) {
        run(context, new Scene("Opener", true, 9, false, Items.STONE_SWORD, 16, true, 1, false), 400, (seen, name) -> {
            context.assertTrue(seen.roofed < 0, name + ": under a roof at " + seen.roofed);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofPiglin", tickLimit = 2600)
    public void withAZombifiedPiglinInReachItDoesAsItDid(TestContext context) {
        run(context, new Scene("Besider", false, 9, false, Items.STONE_SWORD, 16, true, 1, true), 400, (seen, name) -> {
            context.assertTrue(seen.beside > 0, name + ": the piglin never in reach");
            context.assertTrue(seen.roofedBeside == 0, name + ": under a roof for " + seen.roofedBeside + " ticks with the piglin in reach");
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lowRoofPearl", tickLimit = 3600)
    public void tooHurtToHuntItGetsAPearlsEndermanFromUnderARoof(TestContext context) {
        run(context, new Scene("Pearler", false, 13, false, Items.STONE_SWORD, 0, false, 2, false), 1200, (seen, name) -> {
            context.assertTrue(seen.died < 0 && seen.killed > 0, name + ": died at " + seen.died + ", an enderman killed at " + seen.killed);
        });
    }

    private interface Judge { void of(Seen seen, String name); }

    private static void run(TestContext context, Scene scene, int watch, Judge judge) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = scene.name();
        BlockPos[] origin = new BlockPos[1];
        List<EndermanEntity> mobs = new ArrayList<>();
        ZombifiedPiglinEntity[] piglin = new ZombifiedPiglinEntity[1];
        Seen seen = new Seen();
        int[] back = {0}, near = {0};
        boolean[] told = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = 23;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 9, r + 1));
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 8, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean open = (z == 0 || scene.room() && Math.abs(z) <= 8) && Math.abs(x) <= 8 && y >= 0 && y <= 2;
                        world.setBlockState(cell, open ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    BlockPos frame = o.add(-20, -1, -20);
                    NativeHurtPearlGameTests.litFrame(world, frame);
                    world.getEntitiesByClass(MobEntity.class, new Box(o).expand(r + 32), e -> true).forEach(MobEntity::discard);
                    world.setTimeOfDay(1000);
                    world.getServer().setDifficulty(net.minecraft.world.Difficulty.EASY, true);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(scene.sword()));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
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
                    if (scene.piglin()) {
                        var other = piglin[0] = EntityType.ZOMBIFIED_PIGLIN.create(world);
                        other.refreshPositionAndAngles(origin[0].getX() - 0.9, origin[0].getY(), origin[0].getZ() + 0.5, -90, 0);
                        other.setPersistent();
                        other.setTarget(f.player());
                        other.setAngryAt(f.player().getUuid());
                        other.setAngerTime(2000);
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
                        seen.lowest = Math.min(seen.lowest, player.getHealth());
                        boolean roof = f.runtime.panelBots(Actor.console()).getFirst().goalProgress().toLowerCase(java.util.Locale.ROOT).contains("low roof");
                        if (roof && seen.roofed < 0) {
                            seen.roofed = seen.ticks;
                            seen.roofedAt = player.getHealth();
                        }
                        var other = piglin[0];
                        near[0] = other != null && other.isAlive() && other.getTarget() == player && other.distanceTo(player) < 2.9 && player.canSee(other) ? near[0] + 1 : 0;
                        if (near[0] > 0) seen.beside++;
                        // Its answer is changed at its next decision: a second for that.
                        if (roof && near[0] > 20) seen.roofedBeside++;
                        if (seen.killed < 0 && mobs.stream().anyMatch(mob -> !mob.isAlive())) seen.killed = seen.ticks;
                    });
                })
                .createAndAdd(() -> context.assertTrue(seen.died >= 0 || seen.killed > 0 || seen.ticks > watch, "Watched: " + seen.ticks))
                .createAndAdd(() -> {
                    if (!told[0]) {
                        told[0] = true;
                        KindredMod.LOGGER.info("LOWROOFELSE {}: killed at {}, died at {}, under a roof first at {}, with {} health, beside another mob {} ticks and under a roof then {}, lowest {}, brought back {} times, {} ticks | {}", name, seen.killed,
                                seen.died, seen.roofed, seen.roofedAt, seen.beside, seen.roofedBeside, seen.lowest, back[0], seen.ticks, f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    mobs.forEach(EndermanEntity::discard);
                    if (piglin[0] != null) piglin[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> judge.of(seen, name))
                .completeIfSuccessful();
    }

    /** One after the player beside it; one of two not after it at either end. */
    private static void place(EndermanEntity mob, BlockPos o, Scene scene, int i) {
        double off = scene.after() ? 1 : i == 0 ? 7 : -7;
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
