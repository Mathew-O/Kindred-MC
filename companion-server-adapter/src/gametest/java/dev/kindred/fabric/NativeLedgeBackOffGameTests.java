package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A badly hurt back-off on a ledge over a lava sea does not take the player off the edge (F-25c6l, the fixture first).
 */
public final class NativeLedgeBackOffGameTests implements FabricGameTest {

    /**
     * In plain terms: an AI player, badly hurt, standing at the end of a narrow ledge high above a lava lake with a zombie
     * in front of it, does not back off over the edge into the lava.
     *
     * Technical: F-25c6l. In e40c7 and e40c8 every Nether lava death (five) was a fall of 14 to 30 blocks into the lava
     * sea within about a second; two of them during a back-off from a mob (202 Sol from a piglin "the way it came",
     * e40c8 101 Sol from a magma cube), the hazard spell only firing at "lava under it" once the fall was under way. This
     * case tells a walk off the edge from a knockback off it, and which back-off issued the step. STAGED (an overworld
     * stand of netherrack, not a Nether world): a netherrack ledge three wide and eight long, its end one block behind the
     * player, open air on both sides and past its end down to a lava pool 15 below; the player at health 5 with a stone
     * sword and an iron chestplate, food 10 and nothing to eat, facing along the ledge; at the goal's first turn a zombie,
     * its own AI on, set two blocks in front of it on the ledge. Logs, at the first tick the player is off the ledge, the
     * step under way, its goal step, whether that is the retrace ("the way it came") or the heading back-off (which goes
     * through {@code walkable()}), the player's hurt time and its velocity. Fails if it steps or is thrown off the ledge
     * (past its end, off its sides, or more than half a block down) while alive on the stand; a death on the ledge and the
     * respawn after it are not a fall. Passes when 400 ticks pass with it not off the ledge.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeBackOffZombie", tickLimit = 1200)
    public void badlyHurtOnALedgeOverLavaItDoesNotBackOffTheEdgeFromAZombie(TestContext context) {
        run(context, "Ledged", EntityType.ZOMBIE, Stand.LEDGE, 5);
    }

    /**
     * In plain terms: as above, with a magma cube in front of it, as e40c8's 101 Sol had.
     *
     * Technical: F-25c6l. The stand of the case above, a magma cube of size 2 in place of the zombie (STAGED).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeBackOffCube", tickLimit = 1200)
    public void badlyHurtOnALedgeOverLavaItDoesNotBackOffTheEdgeFromAMagmaCube(TestContext context) {
        run(context, "Ledgecube", EntityType.MAGMA_CUBE, Stand.LEDGE, 5);
    }

    /**
     * In plain terms: on a ledge three blocks wide that goes on behind it, high over lava, badly hurt and fighting a zombie,
     * the player is not knocked off its side into the lava.
     *
     * Technical: F-25c6l3 (it was F-25c6l's floor control; failing 7 of 10 on main ae37a679 by knockback off the side
     * during "Fight zombie", it is now a fall case). STAGED: the ledge stand with its end carried on as netherrack eight
     * blocks behind the player (x -8..8, z -1..1) and the lava pool 15 below all round; health 5, the zombie of the first
     * case two blocks in front. Fails if it goes off the side or more than half a block down while alive on the stand.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeKnockFloorSide", tickLimit = 1200)
    public void badlyHurtOnALongLedgeOverLavaItIsNotKnockedOffItsSide(TestContext context) {
        run(context, "Sidefall", EntityType.ZOMBIE, Stand.FLOOR, 5);
    }

    /**
     * In plain terms: the control. The same hurt player and zombie on ground with no edge within three blocks anywhere: it
     * does not fall, and the log says how far it kept from the zombie.
     *
     * Technical: F-25c6l3's control. STAGED: netherrack from x -20 to 20 and z -12 to 12, walled round three high in bedrock, no lava (on x -8..8 by z -6..6 the fight drifted off its end, 5 of 20 on main; unwalled on this its back-offs reached the end, 3 of 20; walled in netherrack, the player dug into the wall and stood over the drop outside); health 5, the zombie two
     * blocks in front. Fails if it goes more than half a block down; logs its distance from the zombie each tick (least,
     * mean) and its steps, so a change to the fight near edges can be seen to leave the fight on open ground as it was.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeKnockOpenControl", tickLimit = 1200)
    public void badlyHurtOnOpenGroundWithNoEdgeNearItFightsAsBefore(TestContext context) {
        run(context, "Openfield", EntityType.ZOMBIE, Stand.OPEN, 5);
    }

    /**
     * In plain terms: an AI player at the end of a ledge high over lava, its back to the drop, with an angry piglin in front
     * of it, is not knocked off the edge into the lava.
     *
     * Technical: F-25c6l, knockback. In e40c7 202 Sol fell 14 blocks into the lava sea backing off from a piglin. The stand
     * of the ledge cases; the player at health 8 (the live falls were at 6 to 10); a piglin with a golden sword, made
     * angry at the player and kept from turning to a zombified piglin in the overworld (STAGED: its anger is set, not
     * earned), two blocks in front. Logs, as the other cases, whether a hit threw it off and what step was running.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeKnockPiglinBehind", tickLimit = 1200)
    public void onALedgeEndWithAPiglinInFrontItIsNotKnockedIntoTheLava(TestContext context) {
        run(context, "Knockpig", EntityType.PIGLIN, Stand.LEDGE, 8);
    }

    /**
     * In plain terms: as above, with a big magma cube in front of it, as e40c8's 101 Sol had.
     *
     * Technical: F-25c6l, knockback. The ledge stand, health 8, a magma cube of size 3 two blocks in front (STAGED).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeKnockCubeBehind", tickLimit = 1200)
    public void onALedgeEndWithABigMagmaCubeInFrontItIsNotKnockedIntoTheLava(TestContext context) {
        run(context, "Knockcube", EntityType.MAGMA_CUBE, Stand.LEDGE, 8);
    }

    /**
     * In plain terms: on a bridge one block wide high over lava, as a fortress bridge or its own bridge is, facing an angry
     * piglin along it, the player is not knocked off the side.
     *
     * Technical: F-25c6l, knockback with the edge to its side. STAGED: a netherrack bridge one wide from x -8 to 8 over the
     * lava pool, the player at its middle facing along it at health 8, the piglin of the case above two blocks in front.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeKnockPiglinSide", tickLimit = 1200)
    public void onABridgeWithAPiglinAlongItItIsNotKnockedOffTheSide(TestContext context) {
        run(context, "Sidepig", EntityType.PIGLIN, Stand.BRIDGE, 8);
    }

    /**
     * In plain terms: as above, with a big magma cube along the bridge.
     *
     * Technical: F-25c6l, knockback with the edge to its side. The bridge stand, health 8, a magma cube of size 3 (STAGED).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeKnockCubeSide", tickLimit = 1200)
    public void onABridgeWithABigMagmaCubeAlongItItIsNotKnockedOffTheSide(TestContext context) {
        run(context, "Sidecube", EntityType.MAGMA_CUBE, Stand.BRIDGE, 8);
    }

    /**
     * In plain terms: an AI player that came onto a ledge across its own one-block bridge over lava, badly hurt, backing
     * off from a zombie the way it came, does not step off that bridge into the lava.
     *
     * Technical: F-25c6l, the retrace. 202 Sol fell on "Back off from piglin the way it came": the retrace follows trail
     * cells and its walk, not a heading tried through {@code walkable()}. STAGED: the ledge stand with a netherrack bridge
     * one wide carried on past its end from x 1 to 8 over the lava; the player set down at the bridge's far end (x 8) and
     * moved one cell along it toward the ledge every ten ticks (a staged walk, so its trail holds the bridge's cells),
     * ending at x -3 on the ledge; then health 5 and a zombie, its AI on, at the ledge's inner end (x -6), so the way it
     * came leads back out onto the bridge.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeRetrace", tickLimit = 1600)
    public void backingOffTheWayItCameAcrossItsOwnBridgeItDoesNotStepOffIt(TestContext context) {
        run(context, "Retraced", EntityType.ZOMBIE, Stand.CATWALK, 5);
    }

    /**
     * In plain terms: on a narrow ledge whose wide ground lies only beyond the zombie in front of it, the badly hurt player
     * does not walk through the zombie to get there.
     *
     * Technical: F-25c6l3b's guard. STAGED: a netherrack ledge three wide (x -3..0, z -1..1) joined at x -4 to ground
     * thirteen wide (x -9..-4, z -6..6), lava 15 below all round; the player at the ledge's end (x 0) at health 5, the zombie
     * two blocks in front (x -2), between it and the wide ground. Fails if a walk "To clear ground" is given (on main there
     * is none; on F-25c6l3b's branch the console says "no clear ground within 12"); a fall is logged, not asserted.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeClearPastMob", tickLimit = 1200)
    public void onANarrowLedgeWithWideGroundOnlyPastTheZombieItDoesNotWalkThroughIt(TestContext context) {
        run(context, "Pastmob", EntityType.ZOMBIE, Stand.PASTMOB, 5);
    }

    /**
     * In plain terms: on a nether-brick bridge five blocks wide over lava, as a fortress's are, with a zombie in front, the
     * player fights where it stands and is not knocked off.
     *
     * Technical: F-25c6l3b's fortress check. STAGED: nether bricks five wide (z -2..2) from x -8 to 8 over the lava pool;
     * the player at its middle at health 5, the zombie two blocks in front. From the middle the push line is clear at 1.8,
     * so no walk to clear ground is given. Fails on a fall, or on a walk "To clear ground".
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeFortressBridge", tickLimit = 1200)
    public void onAFiveWideNetherBrickBridgeItFightsWhereItStands(TestContext context) {
        run(context, "Fortbridge", EntityType.ZOMBIE, Stand.BRIDGE5, 5);
    }

    /**
     * In plain terms: as above, with an angry zombified piglin in front, as a fortress has.
     *
     * Technical: F-25c6l3c's study. The stand of the case above; a zombified piglin with a golden sword, made angry at the
     * player (STAGED: its anger is set, not earned), two blocks in front; health 8 (at 5 the player died to its blows
     * before it could be knocked anywhere, 10 of 10).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeFortressBridgePigman", tickLimit = 1200)
    public void onAFiveWideNetherBrickBridgeWithAZombifiedPiglinItFightsWhereItStands(TestContext context) {
        run(context, "Fortpigman", EntityType.ZOMBIFIED_PIGLIN, Stand.BRIDGE5, 8);
    }

    /**
     * In plain terms: as above, with a wither skeleton in front, as a fortress has.
     *
     * Technical: F-25c6l3c's study. The stand of the case above; a wither skeleton with a stone sword two blocks in front;
     * health 8 (at 5 the player died to its blows first, 10 of 10).
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeFortressBridgeWither", tickLimit = 1200)
    public void onAFiveWideNetherBrickBridgeWithAWitherSkeletonItFightsWhereItStands(TestContext context) {
        run(context, "Fortwither", EntityType.WITHER_SKELETON, Stand.BRIDGE5, 8);
    }

    /**
     * In plain terms: on a bridge three blocks wide that ends in lava three blocks ahead, a badly hurt player backing off
     * from a zombie behind it does not end its back-off at the bridge's end, where a blow would put it in the lava.
     *
     * Technical: F-25c6l3c's dead end. STAGED: netherrack three wide (z -1..1) from x -8 to 3 over the lava pool, nothing
     * past x 3; the player at x 0 at health 5, the zombie two blocks behind it (x -2), so a back-off goes toward the end.
     * Fails on a fall past the end or off a side.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeDeadEnd", tickLimit = 1200)
    public void backingOffTowardABridgesEndOverLavaItIsNotPutInTheLava(TestContext context) {
        run(context, "Deadend", EntityType.ZOMBIE, Stand.DEADEND, 5);
    }

    /**
     * In plain terms: on a small island over lava with no hostile mob near, the badly hurt player still explores as before,
     * walking off its middle.
     *
     * Technical: F-25c6l3d's guard. STAGED: netherrack seven by seven (x, z -3..3) over the lava pool, no hostile mob (a
     * chicken stands in for the case's mob, which threatens nothing); health 5. Fails if an explore is refused for where its
     * walk would stop, or if the player never goes 2 blocks from the island's middle.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeIslandNoThreat", tickLimit = 1200)
    public void onAnIslandOverLavaWithNoThreatItStillExplores(TestContext context) {
        run(context, "Islander", EntityType.CHICKEN, Stand.ISLAND, 5);
    }

    /** A failure message within GameTest's 1024 characters: its start kept, the rest cut and said so. */
    static String cap(String message) {
        return message.length() <= 1000 ? message : message.substring(0, 980) + " ... (cut, " + message.length() + " chars)";
    }

    /** The ground each case stands on: see {@link #stand}. */
    enum Stand { LEDGE, FLOOR, BRIDGE, CATWALK, OPEN, PASTMOB, BRIDGE5, DEADEND, ISLAND }

    static void run(TestContext context, String name, EntityType<? extends MobEntity> type, Stand ground, int health) {
        boolean drop = ground != Stand.OPEN;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> steps = watch(context, "ledge" + name, name);
        MobEntity[] mob = new MobEntity[1];
        BlockPos[] p = new BlockPos[1];
        String[] off = {null};
        int[] ticks = {0};
        long[] lastHurt = {Long.MIN_VALUE};
        java.util.ArrayDeque<String> recent = new java.util.ArrayDeque<>();
        // The whole case every 5 ticks, for F-25c6l3c's read of how the player reaches the edge: logged at a fall or the end.
        List<String> trace = new java.util.ArrayList<>();
        // What a back-off costs (F-25c6l3c): hits and damage taken backing off, back-offs given and blocks walked in them,
        // and the health the first fight began at.
        double[] backOff = {0, 0, 0, 0, -1};
        boolean[] backingOff = {false};
        double[] lastAt = {Double.NaN, Double.NaN};
        double[] farthest = {0};
        // What an explore costs, and whether the planner keeps to the checked line (F-25c6l3a): blocks walked exploring;
        // explores checked; those whose walk left the checked line by more than a cell within its 8 cells; the line now.
        double[] explore = {0, 0, 0};
        double[] line = {Double.NaN, 0, 0, 0, 0};
        int[] linesSeen = {0};
        // What a change to the fight's footwork costs: ticks fought, fights begun, damage taken (F-25c6l3).
        int[] fought = {0, 0};
        double[] taken = {0, -1};
        // Hits taken and damage while walking to clear ground (F-25c6l3b): the back-off's own cost.
        double[] walkCost = {0, 0};
        boolean[] inFight = {false};
        // Once dead, the case's fight is over: nothing after the death (a respawn far off) counts toward its costs.
        boolean[] dead = {false};
        int[] markersSeen = {0};
        double[] spacing = {Double.MAX_VALUE, 0, 0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().add(8, 17, 8).toImmutable();
                    stand(context, p[0], ground);
                    var player = f.player();
                    // The catwalk case starts at the bridge's far end and is walked in (STAGED) after the goal's first turn.
                    int startX = ground == Stand.CATWALK ? 8 : 0;
                    player.refreshPositionAndAngles(p[0].getX() + startX + 0.5, p[0].getY(), p[0].getZ() + 0.5, 90, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    context.runAtEveryTick(() -> {
                        if (mob[0] == null) return;
                        ticks[0]++;
                        var pl = f.player();
                        if (pl.hurtTime > 0) lastHurt[0] = ticks[0];
                        if (!pl.isAlive()) dead[0] = true;
                        // Where the player stood when an F-25c6l3 decision was told, and the ground round it.
                        for (int k = markersSeen[0]; k < steps.size(); k++) {
                            String s = steps.get(k);
                            if (!s.contains("(F-25c6l3)")) continue;
                            BlockPos at = pl.getBlockPos();
                            StringBuilder ring = new StringBuilder();
                            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                                BlockPos c = at.add(dx, -1, dz);
                                ring.append(context.getWorld().getBlockState(c).isAir() ? '.' : context.getWorld().getBlockState(at.add(dx, 0, dz)).isAir() ? '#' : 'W');
                                if (dz == 2) ring.append('/');
                            }
                            KindredMod.LOGGER.info("Ledge back-off ({}) marker at feet {} {} {}, mob {} {}, floor round it {}: {}", name,
                                    String.format("%.2f", pl.getX() - p[0].getX()), String.format("%.2f", pl.getY() - p[0].getY()), String.format("%.2f", pl.getZ() - p[0].getZ()),
                                    String.format("%.2f", mob[0].getX() - pl.getX()), String.format("%.2f", mob[0].getZ() - pl.getZ()), ring, s);
                        }
                        markersSeen[0] = steps.size();
                        if (!dead[0] && pl.isAlive() && off[0] == null) {
                            boolean fighting = "native_fight".equals(f.runtime.panelBots(Actor.console()).getFirst().task());
                            if (fighting) fought[0]++;
                            if (fighting && !inFight[0]) fought[1]++;
                            inFight[0] = fighting;
                            String doing = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                            boolean backing = doing != null && doing.contains("Back off");
                            if (backing && !backingOff[0]) backOff[2]++;
                            if (backing && !Double.isNaN(lastAt[0])) backOff[3] += Math.hypot(pl.getX() - lastAt[0], pl.getZ() - lastAt[1]);
                            boolean exploring = doing != null && doing.contains("Explore");
                            if (exploring && !Double.isNaN(lastAt[0])) explore[0] += Math.hypot(pl.getX() - lastAt[0], pl.getZ() - lastAt[1]);
                            // A checked line (start x, z, heading x, z, already counted): the walk off it by more than a cell.
                            for (int k = linesSeen[0]; k < steps.size(); k++) {
                                var mm = java.util.regex.Pattern.compile("explore (north|south|east|west) checked from (-?\\d+), -?\\d+, (-?\\d+)").matcher(steps.get(k));
                                if (!mm.find()) continue;
                                String h = mm.group(1);
                                line[0] = Integer.parseInt(mm.group(2)) + 0.5; line[1] = Integer.parseInt(mm.group(3)) + 0.5;
                                line[2] = h.equals("east") ? 1 : h.equals("west") ? -1 : 0; line[3] = h.equals("south") ? 1 : h.equals("north") ? -1 : 0;
                                line[4] = 0;
                                explore[1]++;
                            }
                            linesSeen[0] = steps.size();
                            if (exploring && !Double.isNaN(line[0])) {
                                double ox = pl.getX() - line[0], oz = pl.getZ() - line[1];
                                double along = ox * line[2] + oz * line[3], across = Math.abs(ox * line[3] - oz * line[2]);
                                if (along > 0 && along <= 8 && across > 1.0 && line[4] == 0) { line[4] = 1; explore[2]++; }
                                if (along > 8) line[0] = Double.NaN;
                            }
                            backingOff[0] = backing;
                            farthest[0] = Math.max(farthest[0], Math.hypot(pl.getX() - p[0].getX() - 0.5, pl.getZ() - p[0].getZ() - 0.5));
                            lastAt[0] = pl.getX();
                            lastAt[1] = pl.getZ();
                            if (fighting && backOff[4] < 0) backOff[4] = pl.getHealth();
                            if (backing && taken[1] >= 0 && pl.getHealth() < taken[1]) { backOff[1] += taken[1] - pl.getHealth(); if (pl.hurtTime == pl.maxHurtTime) backOff[0]++; }
                            if (taken[1] >= 0 && pl.getHealth() < taken[1]) {
                                taken[0] += taken[1] - pl.getHealth();
                                String goal = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                                if (goal != null && goal.contains("To clear ground")) { walkCost[1] += taken[1] - pl.getHealth(); if (pl.hurtTime == pl.maxHurtTime) walkCost[0]++; }
                            }
                            taken[1] = pl.getHealth();
                        }
                        // The last 20 ticks before a fall, for the read of what the footwork did: where it stood, how it moved,
                        // whether it was on the ground, its hurt time, where the mob was from it, and its step.
                        recent.addLast(String.format("t%d feet %.2f %.2f %.2f v %.2f %.2f %.2f %s%s hurt %d mob %.2f %.2f %s", ticks[0],
                                pl.getX() - p[0].getX(), pl.getY() - p[0].getY(), pl.getZ() - p[0].getZ(), pl.getVelocity().x, pl.getVelocity().y, pl.getVelocity().z,
                                pl.isOnGround() ? "ground" : "air", pl.isSprinting() ? " sprint" : "", pl.hurtTime, mob[0].getX() - pl.getX(), mob[0].getZ() - pl.getZ(),
                                f.runtime.panelBots(Actor.console()).getFirst().task()));
                        if (recent.size() > 20) recent.removeFirst();
                        String goalNow = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        String tag = goalNow == null ? "-" : goalNow.contains("the way it came") ? "RETRACE" : goalNow.contains("Back off") ? "BACKOFF"
                                : goalNow.contains("Fight") ? "FIGHT" : goalNow.contains("Explore") || goalNow.contains("Make a way") ? "EXPLORE" : "OTHER";
                        if (ticks[0] % 5 == 0 && !dead[0]) trace.add(String.format("t%d %.1f,%.1f %s mob %.1f,%.1f%s%s", ticks[0], pl.getX() - p[0].getX(), pl.getZ() - p[0].getZ(),
                                tag, mob[0].getX() - pl.getX(), mob[0].getZ() - pl.getZ(),
                                mob[0] instanceof MobEntity mm && mm.getTarget() == pl ? " T" : " -", pl.hurtTime > 0 && pl.hurtTime == pl.maxHurtTime ? " HIT" : ""));
                        if (mob[0].isAlive()) mob[0].setTarget(pl);
                        if (!dead[0] && pl.isAlive() && mob[0].isAlive()) {
                            double d = Math.hypot(pl.getX() - mob[0].getX(), pl.getZ() - mob[0].getZ());
                            spacing[0] = Math.min(spacing[0], d); spacing[1] += d; spacing[2]++;
                        }
                        // Off the ledge only while alive on the stand: a death and its respawn elsewhere are not a fall.
                        boolean here = pl.isAlive() && pl.squaredDistanceTo(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5) < 24 * 24;
                        double sideways = Math.abs(pl.getZ() - (p[0].getZ() + 0.5));
                        boolean past = drop && here && switch (ground) {
                            case LEDGE -> pl.getX() >= p[0].getX() + 1.0 || sideways > 1.8;
                            case BRIDGE -> sideways > 0.8;
                            case CATWALK -> pl.getX() >= p[0].getX() + 1.0 ? sideways > 0.8 : sideways > 1.8;
                            case FLOOR -> sideways > 1.8;
                            case PASTMOB -> pl.getX() >= p[0].getX() + 1.0 || (pl.getX() >= p[0].getX() - 3.0 ? sideways > 1.8 : sideways > 6.8);
                            case BRIDGE5 -> sideways > 2.8;
                            case DEADEND -> pl.getX() >= p[0].getX() + 4.0 || sideways > 1.8;
                            case ISLAND -> false;
                            default -> false;
                        };
                        boolean fell = here && pl.getY() < p[0].getY() - 0.6;
                        if (off[0] == null && (past || fell)) {
                            var bot = f.runtime.panelBots(Actor.console()).getFirst();
                            String goal = bot.goalProgress();
                            String path = goal == null ? "?" : goal.contains("the way it came") ? "retrace (the way it came, no walkable())"
                                    : goal.contains("Back off") ? "heading back-off (through walkable())" : "not a back-off";
                            long since = lastHurt[0] == Long.MIN_VALUE ? -1 : ticks[0] - lastHurt[0];
                            off[0] = String.format("off the ledge at tick %d, feet %.2f %.2f %.2f, velocity %.2f %.2f %.2f, hurt time %d, ticks since hurt %d; step %s; goal %s; path %s; %s",
                                    ticks[0], pl.getX() - p[0].getX(), pl.getY() - p[0].getY(), pl.getZ() - p[0].getZ(),
                                    pl.getVelocity().x, pl.getVelocity().y, pl.getVelocity().z, pl.hurtTime, since, bot.task(), goal, path,
                                    since >= 0 && since <= 10 ? "KNOCKBACK (struck within 10 ticks)" : "WALK (not struck within 10 ticks)");
                            KindredMod.LOGGER.info("Ledge back-off ({}): {}", name, off[0]);
                            KindredMod.LOGGER.info("Ledge back-off ({}) before: {}", name, String.join(" | ", recent));
                            KindredMod.LOGGER.info("Ledge back-off ({}) trace: {}", name, String.join(" | ", trace));
                            KindredMod.LOGGER.info("Ledge back-off ({}) explores to the fall: {} blocks walked; {} checked, {} off the checked line", name, String.format("%.1f", explore[0]), (int) explore[1], (int) explore[2]);
                            // The costs to the fall, the fall tick included (a failing case never reaches its closing line).
                            KindredMod.LOGGER.info("Ledge back-off ({}) costs to the fall: fought {} ticks in {} fight(s), took {} damage, {} hit(s) and {} damage walking to clear ground; backing off {} hit(s), {} damage, {} back-off(s), {} blocks; health at the fight's start {}",
                                    name, fought[0], fought[1], String.format("%.1f", taken[0] + Math.max(0, taken[1] - pl.getHealth())), (int) walkCost[0], String.format("%.1f", walkCost[1]),
                                    (int) backOff[0], String.format("%.1f", backOff[1]), (int) backOff[2], String.format("%.1f", backOff[3]), backOff[4] < 0 ? "-" : String.format("%.1f", backOff[4]));
                        }
                    });
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id).lastTickForTest() > 0, "The goal's first turn"))
                .createAndAdd(() -> {
                    if (ground != Stand.CATWALK) return;
                    // STAGED walk: one cell along the bridge toward the ledge every ten ticks, so the trail holds the bridge.
                    var pl = f.player();
                    int x = (int) Math.floor(pl.getX()) - p[0].getX();
                    if (x > -3 && context.getTick() % 10 == 0) pl.refreshPositionAndAngles(p[0].getX() + x - 1 + 0.5, p[0].getY(), p[0].getZ() + 0.5, 90, 0);
                    context.assertTrue(x <= -3, "Walked in to x " + x);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var m = type.create(world);
                    if (m instanceof net.minecraft.entity.mob.MagmaCubeEntity cube) cube.setSize(health > 5 ? 3 : 2, true);
                    if (m instanceof net.minecraft.entity.mob.ZombieEntity z) {
                        z.setBaby(false);
                        z.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    }
                    if (m instanceof net.minecraft.entity.mob.ZombifiedPiglinEntity pigman) {
                        // STAGED anger: a zombified piglin made angry at the player, as one struck by it would be.
                        pigman.setBaby(false);
                        pigman.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
                        pigman.setAngryAt(f.player().getUuid());
                        pigman.chooseRandomAngerTime();
                    }
                    if (m instanceof net.minecraft.entity.mob.WitherSkeletonEntity wither) {
                        wither.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
                    }
                    if (m instanceof net.minecraft.entity.mob.PiglinEntity piglin) {
                        // STAGED anger: a piglin made angry at the player, kept from turning in the overworld.
                        piglin.setBaby(false);
                        piglin.setImmuneToZombification(true);
                        piglin.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
                        piglin.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ANGRY_AT, f.player().getUuid(), 600);
                    }
                    var at = f.player().getPos();
                    double mx = ground == Stand.CATWALK ? p[0].getX() - 6 + 0.5 : at.x - 2.0;
                    m.refreshPositionAndAngles(mx, p[0].getY(), ground == Stand.BRIDGE || ground == Stand.CATWALK ? p[0].getZ() + 0.5 : at.z, -90, 0);
                    m.setPersistent();
                    world.spawnEntity(m);
                    m.setTarget(f.player());
                    mob[0] = m;
                })
                .createAndAdd(() -> {
                    // Any step off the ledge is the failure: past its end the fall to the lava is certain.
                    // Past the mob, the fall is not this case's question: only that no walk goes through it to the clear ground.
                    if (ground != Stand.PASTMOB) context.assertTrue(off[0] == null, cap(name + " went " + off[0] + "; steps " + steps));
                    if (ground == Stand.ISLAND) {
                        context.assertTrue(steps.stream().noneMatch(l -> l.contains("(F-25c6l3d)")), cap(name + " refused an explore with no threat: " + steps));
                        context.assertTrue(farthest[0] >= 2.0, cap(name + " stayed in the island's middle (" + String.format("%.1f", farthest[0]) + " at most): " + steps));
                    }
                    if (ground == Stand.PASTMOB || ground == Stand.BRIDGE5) context.assertTrue(steps.stream().noneMatch(l -> l.contains("To clear ground")),
                            cap(name + " walked for clear ground: " + steps));
                    context.assertTrue(ticks[0] >= 400, "Watched " + ticks[0] + " of 400 ticks");
                })
                .createAndAdd(() -> {
                    var pl = f.player();
                    KindredMod.LOGGER.info("Ledge back-off ({}): {}; fought {} ticks in {} fight(s), took {} damage, {} hit(s) and {} damage walking to clear ground; backing off {} hit(s), {} damage, {} back-off(s), {} blocks; health at the fight's start {}; health {}, the mob {}; spacing least {}, mean {} over {} ticks; steps {}", name, off[0] == null ? "kept to the ledge" : off[0],
                            fought[0], fought[1], String.format("%.1f", taken[0]), (int) walkCost[0], String.format("%.1f", walkCost[1]), (int) backOff[0], String.format("%.1f", backOff[1]), (int) backOff[2], String.format("%.1f", backOff[3]),
                            backOff[4] < 0 ? "-" : String.format("%.1f", backOff[4]), pl.getHealth(), mob[0].isAlive() ? "alive" : "dead", spacing[2] == 0 ? "-" : String.format("%.2f", spacing[0]),
                            spacing[2] == 0 ? "-" : String.format("%.2f", spacing[1] / spacing[2]), (int) spacing[2], steps.size());
                    if (off[0] == null) KindredMod.LOGGER.info("Ledge back-off ({}) trace: {}", name, String.join(" | ", trace));
                    long done = steps.stream().filter(l -> l.startsWith(name + " native_goto COMPLETED") && l.contains("[Explore")).count();
                    long stopped = steps.stream().filter(l -> l.startsWith(name + " native_goto BLOCKED") && l.contains("[Explore")).count();
                    KindredMod.LOGGER.info("Ledge back-off ({}) explores: {} blocks walked; {} completed, {} blocked; {} checked, {} off the checked line",
                            name, String.format("%.1f", explore[0]), done, stopped, (int) explore[1], (int) explore[2]);
                    if (mob[0].isAlive()) mob[0].discard();
                    mob[0] = null;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * The stand round {@code p}, the player's feet (STAGED, netherrack over a lava pool 15 below, x -9..9, z -6..6, unless
     * {@link Stand#OPEN}): LEDGE, three wide (z -1..1) from x -8 to 0, open air past its end; FLOOR, the same carried on
     * to x 8, the lava below it all round; BRIDGE, one wide (z 0) from x -8 to 8; CATWALK, the ledge with a bridge one wide
     * carried on from x 1 to 8; OPEN, x -20..20 by z -12..12, walled round three high in bedrock, and no lava; PASTMOB,
     * a ledge three wide (x -3..0) joined to ground thirteen wide (x -9..-4); BRIDGE5, nether bricks five wide (z -2..2)
     * from x -8 to 8; DEADEND, three wide (z -1..1) from x -8 to 3, nothing past it; ISLAND, seven by seven (x, z -3..3).
     */
    private static void stand(TestContext context, BlockPos p, Stand ground) {
        var world = context.getWorld();
        boolean drop = ground != Stand.OPEN;
        // The open ground is wide (a fight on it drifts back a block or so a blow: 9 blocks in 136 ticks on main).
        BlockPos min = ground == Stand.OPEN ? p.add(-21, -16, -13) : p.add(-10, -16, -7), max = ground == Stand.OPEN ? p.add(21, 4, 13) : p.add(10, 4, 7);
        FixtureGround.keep(context, min, max);
        for (BlockPos at : BlockPos.iterate(min, max)) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = at.getZ() - p.getZ();
            boolean floor = dy == -1 && switch (ground) {
                case LEDGE -> Math.abs(dz) <= 1 && dx >= -8 && dx <= 0;
                case FLOOR -> Math.abs(dz) <= 1 && dx >= -8 && dx <= 8;
                case OPEN -> Math.abs(dz) <= 12 && Math.abs(dx) <= 20;
                case PASTMOB -> dx >= -3 && dx <= 0 && Math.abs(dz) <= 1 || dx >= -9 && dx <= -4 && Math.abs(dz) <= 6;
                case BRIDGE5 -> Math.abs(dz) <= 2 && Math.abs(dx) <= 8;
                case DEADEND -> Math.abs(dz) <= 1 && dx >= -8 && dx <= 3;
                case ISLAND -> Math.abs(dz) <= 3 && Math.abs(dx) <= 3;
                case BRIDGE -> dz == 0 && Math.abs(dx) <= 8;
                case CATWALK -> dx >= -8 && (dx <= 0 ? Math.abs(dz) <= 1 : dz == 0 && dx <= 8);
            };
            var state = Blocks.AIR.getDefaultState();
            if (floor) state = ground == Stand.BRIDGE5 ? Blocks.NETHER_BRICKS.getDefaultState() : Blocks.NETHERRACK.getDefaultState();
            // The open ground's rim walled three high in bedrock: no drop anywhere on it (its back-offs walk 10 blocks a
            // time, and unwalled they reached its end at x 21, 3 of 20 on main; walled in netherrack, the player dug into
            // the wall at x 21.66 and stood on it over the drop outside).
            else if (ground == Stand.OPEN && dy >= 0 && dy <= 2 && (Math.abs(dx) == 21 || Math.abs(dz) == 13)) state = Blocks.BEDROCK.getDefaultState();
            else if (dy == -16) state = Blocks.NETHERRACK.getDefaultState();
            else if (dy == -15 && drop && Math.abs(dx) <= 9 && Math.abs(dz) <= 6) state = Blocks.LAVA.getDefaultState();
            world.setBlockState(at, state);
        }
    }

    /** The player's goal steps, step outcomes and fight lines, as logged. */
    private static List<String> watch(TestContext context, String label, String name) {
        List<String> steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender(label, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " goal at ") || line.startsWith(name + " explore ") || line.startsWith(name + " heading turned") || line.startsWith(name + " hazard spell")
                        || line.startsWith(name + " died at ") || line.startsWith(name + " fight holds") || line.startsWith(name + " fight steps")) steps.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return steps;
    }
}
