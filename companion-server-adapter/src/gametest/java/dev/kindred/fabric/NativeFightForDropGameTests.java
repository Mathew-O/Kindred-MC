package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: in the Nether, short of blaze rods, a player that sees a blaze it can never get at, or waits by a
 * blaze spawner whose blazes never come, is counted stuck after a while of getting no rod and landing no blow, and
 * gives that blaze or that spawner up, rather than closing on it or waiting by it for the rest of the run.
 *
 * Technical: F-25c6k3, slice d. The leg's fight steps (FIGHT_BLAZE with its close, FIGHT_ENDERMAN) come before the
 * stage's own whenever such a mob is in sight and the item is short, and the spawner's wait ("Wait by the blaze
 * spawner") had no count; on the way to the End the campaign's watchdog is off. Now the leg's clock
 * ({@link LegHeadwayClock}) counts them: headway is a rod (a pearl or eye) newly held or a blow that takes the mob
 * fought to a new low, one clock an item and dimension; a spell sets aside the spawner waited by (for the session) and
 * the mobs fought or closed on (until one's health falls, from any blow: the lead's ruling D).
 *
 * STAGED, every case: across on its own End goal through a lit portal, stocked as
 * {@link NativeStrongholdGameTests#stockedForTheNether} stocks it; in the Nether a closed hall built round where it came
 * out ({@link NetherHall}: at the height it came out at, its portal cleared, every block put back as the case ends);
 * the hall's own mobs taken away, and every mob but the staged blaze taken away each tick after.
 */
public final class NativeFightForDropGameTests implements FabricGameTest {
    /** The tick limit: across, its first spell within {@code STUCK_TICKS} and some, then two more clocks. */
    static final int TICKS = 14000;
    /** The first spell's bound, from the scene's staging. */
    static final int FIRST = PortalRunCampaign.STUCK_TICKS + 2400;
    /** The moat hall's reach round its feet, and its roof. */
    static final int MOAT_HALL = 32, MOAT_ROOF = 9;
    /**
     * The island it stands on: this far out each way from its feet, the rest of the hall's floor lava. Wide enough that a
     * fresh blaze's drop lands on it: at 2 out, eight fresh blazes killed in one run left no rod held.
     */
    static final int ISLAND = 4;
    /** Ticks after the first spell before a wait or close counts against it: the progress line is a plan pass behind it. */
    static final int GRACE = 200;
    /**
     * The blaze, east of its feet and three up, over the islet: within the fight's reach (24), with ground it sees within
     * strike range of it (F-25c6m2's {@code strikeGround}), so its plan asks "Fight blaze", pass after pass, and the fight
     * can never get there. On main from F-25c6m2 on a blaze over open lava is neither fought nor closed on, and one beyond
     * reach over ground it cannot get to is closed on until the stands are found unreachable: those end of themselves.
     */
    static final int NEAR = 16;
    /**
     * The islet under the blaze, this far out each way from its column: netherrack (ground it sees; a sight line passes
     * through barrier), across the lava from the island, no way there.
     */
    static final int ISLET = 3;
    /** The drifting case: the blaze taken out of the fight's reach, over open lava, then back over the islet. */
    static final int FAR = 28;
    /** The drifting, struck and fresh cases: what each stages, this long after the first spell (the drift for this long). */
    static final int DRIFT_AT = 1200, DRIFT_FOR = 600;
    /** The struck case: what the staged blow takes off the blaze set aside. */
    static final float BLOW = 4;
    /** The fresh case: fresh blazes set one at a time (a blaze drops a rod about half the time), at most this many. */
    static final int FRESH_MAX = 8;
    /** The fresh case: ticks from the first fresh blaze within which a rod is held. */
    static final int FRESH_BOUND = 3000;

    /** What the moat cases stage after the first spell. */
    enum Moat { HELD, DRIFT, STRUCK, FRESH }
    /** The spawner hall's reach and roof; the spawner east of its feet, in a solid cap of barrier round it. */
    static final int SPAWNER_HALL = 12, SPAWNER_ROOF = 7, SPAWNER_OFF = 6, CAP = 4;

    /**
     * A blaze it sees across a lava moat it cannot cross, {@value #NEAR} off over an islet it cannot get to, held there
     * (STAGED: its AI off, nothing in its kit to bridge with). Asked: a stuck spell in the fight for blaze rods within
     * {@link #FIRST} ticks of the blaze being set; then, two more clocks, that one spell only, the blaze set aside once,
     * one move elsewhere, no fight or close on it again; never struck. The spells are the leg's (F-25c6k3). Since F-25c6t1
     * the campaign's watchdog times an End-leg step with no headway, as what follows the set-aside here is: each spell
     * counted in {@code stuckSpells} is the leg's or the watchdog's ({@link WatchdogSpells}), the watchdog's first after
     * the set-aside, no two closer than a clock, each a move along, never home. That the watchdog fires at all is
     * F-25c6t1's own fixture's to ask ({@link NativeEndLegWatchdogGameTests}); the moat and spawner cases ask the same.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightForRodsMoat", tickLimit = TICKS)
    public void aBlazeItCanNeverGetAtEndsInOneStuckSpell(TestContext context) {
        moat(context, "Moated", Moat.HELD);
    }

    /**
     * As the moat case, the blaze taken out of the fight's reach ({@value #FAR} off, over open lava) {@value #DRIFT_AT}
     * ticks after the first spell for {@value #DRIFT_FOR}, then back within it over the islet. The fight is melee only: in
     * its reach is not where it can strike. Asked (the lead's ruling D): not taken up as it comes back in; over the two
     * clocks, one spell only.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightForRodsDrift", tickLimit = TICKS)
    public void aBlazeDriftingIntoReachOverLavaIsNotTakenUpAgain(TestContext context) {
        moat(context, "Drifted", Moat.DRIFT);
    }

    /**
     * As the moat case, the blaze set aside losing {@value #BLOW} health {@value #DRIFT_AT} ticks after the first spell
     * (STAGED: its health set lower, as a blow from elsewhere would). Asked: taken up again, once.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightForRodsStruck", tickLimit = TICKS)
    public void aBlazeSetAsideWhoseHealthFallsIsTakenUpAgain(TestContext context) {
        moat(context, "Struck", Moat.STRUCK);
    }

    /**
     * As the moat case, {@value #DRIFT_AT} ticks after the first spell a fresh blaze (a new one) on the island beside it,
     * two up, in reach over ground it stands on, and another each time one dies with no rod held, up to {@value #FRESH_MAX}
     * (STAGED, AI off). Asked: fresh blazes fought and a rod held within {@value #FRESH_BOUND} ticks; the one set aside
     * never taken up; one spell only. The set-aside blocks no new mob.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightForRodsFresh", tickLimit = TICKS)
    public void aFreshBlazeAfterTheSetAsideIsFoughtForItsRod(TestContext context) {
        moat(context, "Freshed", Moat.FRESH);
    }

    /**
     * A blaze spawner by the fortress whose blazes never come: STAGED, the spawner (of blazes) set in a solid cap of
     * barrier {@value #CAP} each way round it, so no blaze has room to come out, and written into its knowledge as seen
     * ({@code WorldKnowledge.remember}), the cap cutting every sight line. The hall's floor is nether bricks, the fortress
     * it is by; its walls and roof barrier. Asked: a stuck spell in the fight for blaze rods within {@link #FIRST} ticks of the scene; then, two more
     * clocks, that one spell only, the spawner set aside once, one move elsewhere, no wait by it again. As the moat case
     * since F-25c6t1: each spell counted is the leg's or the watchdog's ({@link WatchdogSpells}).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightForRodsSpawner", tickLimit = TICKS)
    public void aBlazeSpawnerWhoseBlazesNeverComeEndsInOneStuckSpell(TestContext context) {
        String name = "Capped";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, TICKS - 200);
        List<String> lines = new CopyOnWriteArrayList<>();
        watch(context, name, lines);
        BlockPos[] at = new BlockPos[2];
        int[] spellsBefore = {-1}, ticks = {-1}, first = {-1}, waitsAfter = {0}, waitsBefore = {0};
        var watchdog = WatchdogSpells.watch(context, name, () -> ticks[0], () -> f.player());
        boolean[] across = {false};
        lead(context, f, name)
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null, "Its body there to stage the scene");
                    ServerWorld nether = player.getServerWorld();
                    roomFor(player, SPAWNER_ROOF, 2);
                    // A barrier hall, closed: in one run of five a hall walled in nether bricks was dug out of, and the walk
                    // back to its bricks as a fortress earned a spell of slice c's own. Its floor nether bricks (the fortress
                    // it is by), over a layer of barrier.
                    BlockPos feet = at[0] = NetherHall.build(context, player, SPAWNER_HALL, SPAWNER_ROOF, 2, Blocks.BARRIER.getDefaultState(),
                            // The cap: every cell within CAP of the spawner, from the floor up, barrier (STAGED).
                            (x, y, z) -> y >= 0 && y <= 1 + CAP && Math.abs(x - SPAWNER_OFF) <= CAP && Math.abs(z) <= CAP
                                    ? Blocks.BARRIER.getDefaultState()
                                    : y == -1 && Math.abs(x) <= SPAWNER_HALL && Math.abs(z) <= SPAWNER_HALL ? Blocks.NETHER_BRICKS.getDefaultState() : null, false);
                    BlockPos spawner = at[1] = feet.add(SPAWNER_OFF, 1, 0);
                    nether.setBlockState(spawner, Blocks.SPAWNER.getDefaultState());
                    if (nether.getBlockEntity(spawner) instanceof MobSpawnerBlockEntity be) be.setEntityType(EntityType.BLAZE, nether.getRandom());
                    f.runtime.campaignForTest(f.id).knowledge().remember(WorldKnowledge.Kind.SPAWNER, spawner);
                    spellsBefore[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || ticks[0] < 0) return;
                        ticks[0]++;
                        if (pl.getServerWorld().getRegistryKey() != World.NETHER) across[0] = true;
                        else clearMobs(pl.getServerWorld(), at[0], SPAWNER_HALL);
                        if (progress(f).contains(" - Wait by the blaze spawner")) {
                            if (first[0] >= 0 && ticks[0] - first[0] > GRACE) waitsAfter[0]++;
                            else waitsBefore[0]++;
                        }
                    });
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player() != null, "Its body still there, " + ticks[0] + " ticks after the scene");
                    context.assertTrue(rodSpells(lines, name) > 0, "A stuck spell in the fight for blaze rods by the spawner at " + at[1].toShortString()
                            + ", within " + FIRST + " ticks: " + ticks[0] + " so far, lines " + lines + " - " + progress(f));
                    first[0] = ticks[0];
                })
                .createAndAdd(() -> after(context, f, first, ticks, lines, name))
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    long setAside = lines.stream().filter(l -> l.startsWith(name + " sets aside the blaze spawner at " + at[1].toShortString())).count();
                    // Its move elsewhere: the point it names is its feet as the leg's spell fires, by the spawner it waits by,
                    // within SPAWNER_WAIT of it (F-25c6k3k), not near the scene's start.
                    long rescues = lines.stream().filter(l -> l.startsWith("Goal made no progress for ") && bySpawner(l, at[1])).count();
                    int counted = campaign.stuckSpells() - spellsBefore[0];
                    KindredMod.LOGGER.info("Spawner spells ({}): first at {} ticks of the scene, watched {} more; {} spell(s), {} counted in stuckSpells, "
                                    + "{} set aside, {} move(s) elsewhere; {} wait pass(es) before the first spell, {} after its grace; lines {}", name, first[0], ticks[0] - first[0],
                            rodSpells(lines, name), counted, setAside, rescues, waitsBefore[0], waitsAfter[0], lines);
                    context.assertTrue(rodSpells(lines, name) == 1, "One spell in the fight for blaze rods, not one every clock: " + lines);
                    context.assertTrue(setAside == 1, "The spawner set aside once: " + lines);
                    // F-25c6t1: the leg's spells exact, and each spell counted in stuckSpells is the leg's or the watchdog's.
                    long legSpells = lines.stream().filter(l -> l.startsWith(name + " leg made no headway: ")).count();
                    var dog = watchdog.spells();
                    context.assertTrue(legSpells == 1, "One leg spell over the three clocks: " + legSpells + ", " + lines);
                    context.assertTrue(counted == legSpells + dog.size(), "Each spell counted in stuckSpells, the leg's or the watchdog's: "
                            + counted + " for " + legSpells + " + " + dog.size() + ", " + WatchdogSpells.describe(dog));
                    context.assertTrue(rescues == legSpells, "One move elsewhere for each leg spell: " + rescues + " for " + legSpells);
                    watchdog.assertOneAClock(context, dog, PortalRunCampaign.STUCK_TICKS);
                    WatchdogSpells.assertAlong(context, dog);
                    context.assertTrue(waitsAfter[0] == 0, "No wait by the spawner set aside: " + waitsAfter[0] + " pass(es)");
                    context.assertTrue(!across[0], "Never back across");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void moat(TestContext context, String name, Moat mode) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, TICKS - 200);
        List<String> lines = new CopyOnWriteArrayList<>();
        watch(context, name, lines);
        BlockPos[] at = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[2];
        int[] spellsBefore = {-1}, ticks = {-1}, first = {-1}, closesAfter = {0}, closesBefore = {0}, staged = {0}, fresh = {0}, freshHurt = {0}, rodAt = {-1};
        var watchdog = WatchdogSpells.watch(context, name, () -> ticks[0], () -> f.player());
        boolean[] across = {false}, hurtNow = {false};
        lead(context, f, name)
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null, "Its body there to stage the scene");
                    ServerWorld nether = player.getServerWorld();
                    roomFor(player, MOAT_ROOF, 2);
                    // STAGED: nothing to bridge the moat with.
                    var inventory = player.getInventory();
                    for (int slot = 0; slot < inventory.size(); slot++) {
                        if (inventory.getStack(slot).isOf(net.minecraft.item.Items.COBBLESTONE)) inventory.setStack(slot, ItemStack.EMPTY);
                    }
                    // A barrier hall, its floor lava but for the island it stands on and the islet under the blaze: no brick,
                    // so no fortress.
                    BlockPos feet = at[0] = NetherHall.build(context, player, MOAT_HALL, MOAT_ROOF, 2, Blocks.BARRIER.getDefaultState(),
                            // The island's and the islet's floor netherrack, ground it can see (a sight line passes through
                            // barrier): F-25c6m2 fights a blaze only over ground it sees within strike range.
                            (x, y, z) -> y != -1 ? null
                                    : Math.abs(x - NEAR) <= ISLET && Math.abs(z) <= ISLET || Math.abs(x) <= ISLAND && Math.abs(z) <= ISLAND
                                    ? Blocks.NETHERRACK.getDefaultState() : Blocks.LAVA.getDefaultState(), false);
                    blaze[0] = blaze(context, nether, feet, NEAR, 3);
                    spellsBefore[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || ticks[0] < 0) return;
                        ticks[0]++;
                        if (pl.getServerWorld().getRegistryKey() != World.NETHER) {
                            across[0] = true;
                            return;
                        }
                        clearMobs(pl.getServerWorld(), at[0], MOAT_HALL, blaze[0], blaze[1]);
                        boolean closing = progress(f).contains(" - Close on the blaze") || progress(f).contains(" - Fight blaze");
                        if (first[0] < 0) {
                            if (closing) closesBefore[0]++;
                            return;
                        }
                        if (closing && ticks[0] - first[0] > GRACE) closesAfter[0]++;
                        int since = ticks[0] - first[0];
                        switch (mode) {
                            case HELD -> { }
                            case DRIFT -> {
                                // STAGED: taken out of the fight's reach for a while, over open lava, then back over the islet.
                                double x = since >= DRIFT_AT && since < DRIFT_AT + DRIFT_FOR ? FAR : NEAR;
                                if (since == DRIFT_AT) staged[0]++;
                                if (blaze[0].isAlive() && Math.abs(blaze[0].getX() - (at[0].getX() + 0.5 + x)) > 0.1) {
                                    blaze[0].refreshPositionAndAngles(at[0].getX() + 0.5 + x, at[0].getY() + 3, at[0].getZ() + 0.5, 0, 0);
                                }
                            }
                            case STRUCK -> {
                                // STAGED: its health set lower, as a blow from elsewhere would.
                                if (since == DRIFT_AT && blaze[0].isAlive()) {
                                    blaze[0].setHealth(blaze[0].getHealth() - BLOW);
                                    staged[0]++;
                                }
                            }
                            case FRESH -> {
                                // Each fresh blaze counted once when its health first falls (dead, its health is 0).
                                if (blaze[1] != null && !hurtNow[0] && blaze[1].getHealth() < blaze[1].getMaxHealth()) {
                                    freshHurt[0]++;
                                    hurtNow[0] = true;
                                }
                                if (rodAt[0] < 0 && pl.getInventory().count(net.minecraft.item.Items.BLAZE_ROD) > 0) rodAt[0] = since;
                                // STAGED: held over the island, its blows' knockback taken off: knocked out over the lava (its AI
                                // off, no gravity), a fresh blaze died there and its rod burned (8 fresh, no rod, on main 19e8ea3c
                                // merged in).
                                if (blaze[1] != null && blaze[1].isAlive()) {
                                    blaze[1].setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                                    if (blaze[1].squaredDistanceTo(at[0].getX() + 1.5, at[0].getY() + 2, at[0].getZ() + 0.5) > 0.25) {
                                        blaze[1].refreshPositionAndAngles(at[0].getX() + 1.5, at[0].getY() + 2, at[0].getZ() + 0.5, 0, 0);
                                    }
                                }
                                // STAGED: a fresh blaze beside it on the island, two up, and another each time one dies with no rod held.
                                boolean due = since == DRIFT_AT || since > DRIFT_AT && rodAt[0] < 0 && (blaze[1] == null || !blaze[1].isAlive());
                                if (due && fresh[0] < FRESH_MAX) {
                                    blaze[1] = blaze(context, pl.getServerWorld(), at[0], 1, 2);
                                    hurtNow[0] = false;
                                    fresh[0]++;
                                    staged[0]++;
                                }
                            }
                        }
                    });
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player() != null, "Its body still there, " + ticks[0] + " ticks after the blaze");
                    context.assertTrue(rodSpells(lines, name) > 0, "A stuck spell in the fight for blaze rods, the blaze " + NEAR + " off across the lava, within "
                            + FIRST + " ticks: " + ticks[0] + " so far, lines " + lines + " - " + progress(f));
                    first[0] = ticks[0];
                })
                .createAndAdd(() -> after(context, f, first, ticks, lines, name))
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    long setAside = lines.stream().filter(l -> l.startsWith(name + " sets aside 1 blaze(s) it could not get at")).count();
                    long takenUp = lines.stream().filter(l -> l.startsWith(name + " takes up the blaze it set aside: struck")).count();
                    long rescues = lines.stream().filter(l -> l.startsWith("Goal made no progress for ") && near(l, at[0])).count();
                    int counted = campaign.stuckSpells() - spellsBefore[0];
                    long spells = rodSpells(lines, name);
                    float health = blaze[0].getHealth(), max = blaze[0].getMaxHealth();
                    KindredMod.LOGGER.info("Blaze spells ({}, {}): first at {} ticks of the blaze, watched {} more; {} spell(s), {} counted in stuckSpells, "
                                    + "{} set aside, {} taken up, {} move(s) elsewhere, {} staged; {} fight or close pass(es) before the first spell, {} after its grace; "
                                    + "the blaze set aside at {} of {}; fresh blazes {}, {} of them hurt, a rod held {} ticks after the first spell; lines {}",
                            name, mode, first[0], ticks[0] - first[0], spells, counted, setAside, takenUp, rescues, staged[0], closesBefore[0], closesAfter[0], health, max,
                            fresh[0], freshHurt[0], rodAt[0], lines);
                    context.assertTrue(setAside == spells, "The blaze set aside at each spell: " + setAside + " for " + spells + ", " + lines);
                    // F-25c6t1: the leg's spells exact, and each spell counted in stuckSpells is the leg's or the watchdog's.
                    long legSpells = lines.stream().filter(l -> l.startsWith(name + " leg made no headway: ")).count();
                    var dog = watchdog.spells();
                    context.assertTrue(legSpells == spells, "Every leg spell in the fight for blaze rods: " + legSpells + " for " + spells + ", " + lines);
                    context.assertTrue(counted == legSpells + dog.size(), "Each spell counted in stuckSpells, the leg's or the watchdog's: "
                            + counted + " for " + legSpells + " + " + dog.size() + ", " + WatchdogSpells.describe(dog));
                    context.assertTrue(rescues == legSpells, "One move elsewhere for each leg spell: " + rescues + " for " + legSpells);
                    watchdog.assertOneAClock(context, dog, PortalRunCampaign.STUCK_TICKS);
                    WatchdogSpells.assertAlong(context, dog);
                    switch (mode) {
                        case HELD, DRIFT -> {
                            context.assertTrue(spells == 1, "One spell in the fight for blaze rods over the two clocks: " + lines);
                            context.assertTrue(takenUp == 0, "Not taken up: its health never fell, " + health + " of " + max);
                            context.assertTrue(closesAfter[0] == 0, "No fight or close on the blaze set aside: " + closesAfter[0] + " pass(es)");
                            context.assertTrue(health >= max, "Never struck: " + health + " of " + max);
                        }
                        case STRUCK -> context.assertTrue(takenUp == 1, "Taken up again once its health fell: " + takenUp + " time(s), " + lines);
                        case FRESH -> {
                            context.assertTrue(spells == 1, "One spell in the fight for blaze rods over the two clocks: " + lines);
                            context.assertTrue(takenUp == 0, "The one set aside not taken up: " + lines);
                            context.assertTrue(freshHurt[0] >= 1, "A fresh blaze fought: " + freshHurt[0] + " of " + fresh[0] + " hurt");
                            context.assertTrue(rodAt[0] >= 0 && rodAt[0] - DRIFT_AT <= FRESH_BOUND, "A rod held within " + FRESH_BOUND
                                    + " ticks of the first fresh blaze: " + (rodAt[0] < 0 ? "none" : (rodAt[0] - DRIFT_AT) + " ticks") + ", " + fresh[0] + " fresh");
                        }
                    }
                    context.assertTrue(!across[0], "Never back across");
                    for (var b : blaze) if (b != null && b.isAlive()) b.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A blaze {@code east} of {@code feet} and {@code up} above it, held in place (STAGED: AI off, no gravity). */
    private static BlazeEntity blaze(TestContext context, ServerWorld nether, BlockPos feet, int east, int up) {
        var mob = new BlazeEntity(EntityType.BLAZE, nether);
        mob.refreshPositionAndAngles(feet.getX() + 0.5 + east, feet.getY() + up, feet.getZ() + 0.5, 0, 0);
        mob.setAiDisabled(true);
        mob.setNoGravity(true);
        mob.setPersistent();
        context.assertTrue(nether.spawnEntity(mob), "Blaze set");
        return mob;
    }

    /** Where it is set when it came out too near the bedrock roof or floor for the hall: the Nether's middle height. */
    static final int ROOM_Y = 64;

    /**
     * STAGED: when it came out where the hall would not fit between the bedrock floor and roof (a portal another test left
     * high: in CI it came out at y 119, and the hall's height check failed every tick until its body was gone, then the
     * scene's step met no body and the server crashed), set where it stands, at {@value #ROOM_Y}, before the hall is built
     * round it. Otherwise where it came out, as {@link NetherHall} builds.
     */
    private static void roomFor(net.minecraft.server.network.ServerPlayerEntity player, int roof, int depth) {
        var nether = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (feet.getY() - depth > nether.getBottomY() + NetherHall.BEDROCK && feet.getY() + roof < nether.getLogicalHeight() - NetherHall.BEDROCK) return;
        KindredMod.LOGGER.info("{} came out at y {}, too near the bedrock for the hall; set at y {} (STAGED)", player.getName().getString(), feet.getY(), ROOM_Y);
        player.refreshPositionAndAngles(feet.getX() + 0.5, ROOM_Y, feet.getZ() + 0.5, player.getYaw(), 0);
    }

    /** Across on its own End goal through a lit portal, stocked for the Nether, to the Nether. */
    private static net.minecraft.test.TimedTaskRunner lead(TestContext context, NativePaidSkillsGameTests.Fixture f, String name) {
        return context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos start = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + progress(f)));
    }

    /** The first spell within its bound; then watched on two more clocks with its body there. */
    private static void after(TestContext context, NativePaidSkillsGameTests.Fixture f, int[] first, int[] ticks, List<String> lines, String name) {
        context.assertTrue(first[0] <= FIRST, "Within the bound: " + first[0] + " ticks");
        context.assertTrue(f.player() != null, "Its body still there, " + (ticks[0] - first[0]) + " ticks after its first spell");
        context.assertTrue(ticks[0] - first[0] >= 2 * PortalRunCampaign.STUCK_TICKS, "Watching on: " + (ticks[0] - first[0]) + " of "
                + 2 * PortalRunCampaign.STUCK_TICKS + " ticks after the first spell; " + rodSpells(lines, name) + " spell(s) so far");
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        return progressOf(f.runtime.panelBots(Actor.console()));
    }

    /**
     * The first panel line's goal progress; with no panel line (its runtime stopped, or the player not joined yet), the
     * test fails saying so, where {@code getFirst} would throw a bare {@link java.util.NoSuchElementException} (F-22c155).
     */
    static String progressOf(List<PlayerRuntime.PanelBot> bots) {
        if (bots.isEmpty()) {
            throw new net.minecraft.test.GameTestException("No panel line to read its goal progress from: the runtime lists no player "
                    + "(stopped, or not joined yet)");
        }
        return bots.getFirst().goalProgress();
    }

    /** Every mob in the hall but those in {@code keep} taken away (STAGED: the Nether's own spawns are not the case). */
    private static void clearMobs(ServerWorld nether, BlockPos feet, int reach, MobEntity... keep) {
        var kept = java.util.Arrays.asList(keep);
        nether.getEntitiesByClass(MobEntity.class, new Box(feet).expand(reach + 8, 16, reach + 8), e -> !kept.contains(e)).forEach(MobEntity::discard);
    }

    /** How many of {@code lines} are {@code name}'s stuck spells in the fight for blaze rods. */
    private static long rodSpells(List<String> lines, String name) {
        return lines.stream().filter(l -> l.startsWith(name + " leg made no headway: the fight for blaze rods")).count();
    }

    /** Whether a "Goal made no progress for N ticks near X, Y, Z" line is this test's: near its feet (it names no player). */
    /**
     * How far from the spawner the leg waits by it: {@code StrongholdLeg.seekBlaze} walks to a spawner farther than
     * {@code 7 * 7} (squared) and waits within it. A literal there; the two must agree (F-25c6k3k).
     */
    static final int SPAWNER_WAIT = 7;

    /**
     * Whether a "Goal made no progress … near X, Y, Z …" line names a point within {@link #SPAWNER_WAIT} of the spawner
     * (F-25c6k3k). Its point is the campaign's last feet as the leg's spell fires, during "Wait by the blaze spawner", so
     * by design within the leg's wait of the spawner, on whichever side of its cap the wait is; the scene's start is 6 off
     * the spawner, and in CI the point lay 11.0 to 11.4 from it (squared 27 to 35 from the spawner) and was not counted.
     */
    static boolean bySpawner(String line, BlockPos spawner) {
        BlockPos at = point(line);
        return at != null && withinWait(at, spawner);
    }

    static boolean withinWait(BlockPos at, BlockPos spawner) {
        return at.getSquaredDistance(spawner) <= SPAWNER_WAIT * SPAWNER_WAIT;
    }

    private static BlockPos point(String line) {
        var m = java.util.regex.Pattern.compile(" near (-?\\d+), (-?\\d+), (-?\\d+) ").matcher(line);
        if (!m.find()) return null;
        return new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
    }

    /**
     * The spawner bound against the points CI recorded (F-25c6k3k), as logged: the spawner and the rescue's point in jobs
     * 156794487444, 157212720179 and 157285790167, each 11.0 to 11.4 from its scene's start, all within the wait; and a point
     * past it (the cap's far side seen from the west, 8 off) refused. No world: the check alone.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightForRodsSpawnerBound")
    public void theSpawnerCasesRescueIsCountedWithinTheLegsWaitOfTheSpawner(TestContext context) {
        BlockPos[][] recorded = {
                {new BlockPos(1278887, 34, 169848), new BlockPos(1278892, 33, 169845)},
                {new BlockPos(616909, 39, -1560227), new BlockPos(616914, 38, -1560226)},
                {new BlockPos(-662814, 37, -1648301), new BlockPos(-662809, 36, -1648304)}};
        int[] squared = {35, 27, 35};
        for (int i = 0; i < recorded.length; i++) {
            BlockPos spawner = recorded[i][0], at = recorded[i][1];
            context.assertTrue((int) at.getSquaredDistance(spawner) == squared[i], "Recorded point " + i + " at squared " + at.getSquaredDistance(spawner));
            String line = "Goal made no progress for 3600 ticks near " + at.toShortString() + " on its way to the End; trying x (attempt 1)";
            context.assertTrue(bySpawner(line, spawner), "Recorded point " + i + " within the wait of the spawner");
            // The old bound, ten round the scene's start (6 west of the spawner, a block down), refused it: the CI failure.
            context.assertTrue(at.getSquaredDistance(spawner.add(-SPAWNER_OFF, -1, 0)) > 10 * 10, "Recorded point " + i + " past the old bound");
        }
        BlockPos spawner = new BlockPos(0, 1, 0);
        context.assertTrue(!bySpawner("Goal made no progress for 3600 ticks near -8, 0, 0 on its way to the End; trying x (attempt 1)", spawner),
                "A point 8 west of the spawner (squared 65) refused");
        context.assertTrue(!withinWait(new BlockPos(5, 0, 5), spawner), "Squared 51 refused");
        context.assertTrue(withinWait(new BlockPos(4, 0, 4), spawner) && withinWait(new BlockPos(7, 1, 0), spawner), "Squared 33 and 49 within");
        context.assertTrue(!bySpawner("no near here", spawner), "A line naming no point refused");
        context.complete();
    }

    private static boolean near(String line, BlockPos feet) {
        var m = java.util.regex.Pattern.compile(" near (-?\\d+), (-?\\d+), (-?\\d+) ").matcher(line);
        if (!m.find()) return false;
        BlockPos at = new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
        return at.getSquaredDistance(feet) <= 10 * 10;
    }

    /**
     * {@code name}'s "leg made no headway", "sets aside" and "takes up" lines (F-25c6k3), and the campaign's "Goal made no
     * progress … on its way to the End" lines (its move elsewhere, which names no player: {@link #near} picks this
     * test's), as logged, until the case ends. Literal text, so the same test runs unchanged on a build without slice d.
     */
    private static void watch(TestContext context, String name, List<String> lines) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("fightForDrop-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " leg made no headway: ") || line.startsWith(name + " sets aside ") || line.startsWith(name + " takes up ")
                        || line.startsWith("Goal made no progress for ") && line.contains(" on its way to the End")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }
}
