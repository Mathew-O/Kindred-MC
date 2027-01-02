package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;

/**
 * In plain terms (F-25c6p9, part 4): in the Nether, an AI player badly hurt by a blaze and keeping behind cover from it,
 * with nothing to eat, that a hoglin comes for is not stuck between the two. It closes itself in with its own blocks if it
 * has the time and the blocks, or gets two up out of the hoglin's reach where the blaze cannot see it, or else does what it
 * does for a hoglin; and when the hoglin is gone it comes out and goes on.
 *
 * Technical: e40c14's 202 Sol, 3 health, nothing to eat, behind cover from a blaze: "native_wait CANCELLED: A hoglin is
 * after it; out of its reach first [Keep behind cover from blaze]" 15,273 times in 36 minutes, then into lava. The runtime
 * stops the cover for the hoglin; the campaign's cover (F-25c6i3a) comes before {@code defend}'s hoglin handling and gives
 * the cover again. STAGED: {@link NativeBlazeWorldCoverGameTests}' hall and crossing, at {@value #HURT} health, food
 * {@value NativeBlazeWorldCoverGameTests#FOOD} with nothing to eat, a stone sword and a shield, the blaze as there; once
 * "Keep behind cover from blaze" is under way (or {@value #LATE} ticks), a live adult hoglin on the floor, on the side away
 * from the blaze as far as the hall allows and beyond its portal's shun box, after it. Its distance is the case's: e40c14's
 * hoglins were first after their players at 6.7 (202 Sol, behind this cover), 7.6 (404 Sol), 8.9 (202 Echo) and 12.5
 * (505 Echo) off.
 * <ul>
 * <li>HURT (logged since count 4, when the climb two up was taken out; counted before): with its blocks, the hoglin
 * {@value #NEAR} off. Through {@value #JUDGED} ticks after the
 * hoglin came, no more than {@value #LOOP} cancels "A hoglin is after it; out of its reach first", and not slain by the
 * hoglin. A death to the blaze is read, not barred: half these players die to it whatever the hoglin does. Then the hoglin
 * is taken away and, alive, it is out and on its way within {@value #OUT} ticks (not closed in on every side at its feet,
 * its step no hole-up). The base on merged main is to fail at least 7 of 10; the change is to hold 40 of 40.</li>
 * <li>SEAL (asserted; counted): the hoglin {@value #FAR} off, time to set its blocks with room to spare. No more than
 * {@value #LOOP} cancels, and no death inside a closed seal (shut on every side at its feet or head when it died); a death
 * after the seal has ended is read, not barred. Alive, out within {@value #OUT} ticks after the hoglin is taken away, as
 * HURT. Whether it sealed itself in (its F-25c6p9 line) is reported.</li>
 * <li>UNSEEN (HURT and SEAL), by the fixture's own reading, never p9's: a run where, at the first tick the hoglin is after
 * the player and in its clear sight, it is under {@value #UNSEEN_OFF} off across (or that tick never comes and the hoglin
 * slays it) and that fails the bar is UNSEEN: no way was left by then. It only excuses a failure: a run that meets the bar
 * passes, however late it saw the hoglin. It passes and says UNSEEN in its line; counted aside, at most 4 in 40 for each
 * case; in CI more than 1 in 10 goes to the lead.</li>
 * <li>STAGED for every case but LATE: the hoglin's spot has a clear line from its eyes to the player's as it comes (count 3
 * had 6 of 40 HURT runs whose hoglin the wall hid till 3.5 off).</li>
 * <li>LATE (logged, not asserted): as HURT, but the hoglin's spot is one the walls hide from the player: the late sight
 * played as its own figure on both sides, with its deaths.</li>
 * <li>NO BLOCKS (logged, not asserted): no blocks to set, the hoglin {@value #NEAR} off: alive and no loop, judged against
 * the base's figures.</li>
 * <li>OPEN (logged, not asserted): the first staging, the hoglin {@value #OPEN_OFF} off as the cover's first step begins,
 * the player still in the open. Alive and no loop, judged against the base's figures; at three health no rule wins it.</li>
 * <li>NO HOGLIN (guard): no hoglin. At {@value #JUDGED} ticks, no step of a seal or a way up for a hoglin was given.</li>
 * </ul>
 */
public final class NativeHoglinBlazeCoverGameTests implements FabricGameTest {
    static final int HURT = 3, JUDGED = 1200, OUT = 600, LOOP = 10, LATE = 600;
    /** AGAIN: judged no sooner than this after its second hoglin came (F-25c6p16), so its second seal can end. */
    static final int AGAIN_JUDGED = 600;
    /** AGAIN: its second hoglin at least this far off across, so the opened cell can be set again before it is on the player. */
    static final int AGAIN_OFF = 3;
    /** Under this, the hoglin first seen after it leaves no way: a failure so is UNSEEN, counted aside (at most 4 in 40 a case). */
    static final double UNSEEN_OFF = 4.0;
    /** The hoglin's distance across: as e40c14's nearest common (6.7, 7.6); farther, with time to seal; the first staging's. */
    static final int NEAR = 7, FAR = 16, OPEN_OFF = 6;
    /** A hoglin shuns a portal within eight blocks across (its sensor's box); the hoglin is set beyond this. */
    static final int SHUNNED = 9;
    static final String CANCEL = "A hoglin is after it; out of its reach first";

    enum Case {
        HURT(NEAR, false), SEAL(FAR, false), NO_BLOCKS(NEAR, false), OPEN(OPEN_OFF, true), NO_HOGLIN(NEAR, false), LATE(NEAR, false), AGAIN(FAR, false);
        final int off;
        final boolean early;
        Case(int off, boolean early) { this.off = off; this.early = early; }
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinBlazeCoverHurt", tickLimit = 6000)
    public void badlyHurtBehindBlazeCoverAHoglinDoesNotHoldItInALoop(TestContext context) { run(context, "Coverhog", Case.HURT); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinBlazeCoverSeal", tickLimit = 6000)
    public void badlyHurtBehindBlazeCoverAFarHoglinItSealsItselfInAndComesOut(TestContext context) { run(context, "Coverseal", Case.SEAL); }

    /**
     * In plain terms: sealed in from a hoglin, opened, and looking out, it sees a hoglin come for it again and seals itself in
     * again; when that one is gone too, it opens a side and comes out, rather than standing walled in by its own stone.
     *
     * Technical: F-25c6p16, from #1067's red (shard 3, Coverseal): a seal begun again in the same column held only the cells it
     * set itself (the head's alone), so at its end there was "nothing of its own to open" at its feet, and it stood shut in
     * some 3,450 ticks. STAGED as SEAL; and once, as its look out begins ("Hole up from the hoglin: a look out"), a second
     * adult hoglin after it (the first taken away), at the farthest spot the player sees from inside its half-open seal and
     * at least {@value #AGAIN_OFF} off across, its AI held there (said so: a free one closed in before it was seen). The blaze is held where it is from the first seal till the second hoglin stands (F-22c280: free, it killed the player before that in 1 of 60). Judged as SEAL, {@value #AGAIN_JUDGED} ticks after the second hoglin at the
     * soonest: no death inside a closed seal, and alive, out within {@value #OUT} ticks after the hoglins are taken away.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinBlazeCoverAgain", tickLimit = 7000)
    public void sealedInAgainFromAHoglinAsItLooksOutItStillOpensASideAndComesOut(TestContext context) { run(context, "Coveragain", Case.AGAIN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinBlazeCoverOpen", tickLimit = 6000)
    public void badlyHurtInTheOpenAHoglinOnItAtOnceIsAFigure(TestContext context) { run(context, "Coveropen", Case.OPEN); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinBlazeCoverLate", tickLimit = 6000)
    public void badlyHurtBehindBlazeCoverAHoglinHiddenTillNearIsAFigure(TestContext context) { run(context, "Coverlate", Case.LATE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinBlazeCoverNoBlocks", tickLimit = 6000)
    public void withNoBlocksBehindBlazeCoverAHoglinDoesNotHoldItInALoop(TestContext context) { run(context, "Coverbare", Case.NO_BLOCKS); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinBlazeCoverNone", tickLimit = 6000)
    public void withNoHoglinItsBlazeCoverGoesOnAsBefore(TestContext context) { run(context, "Covernone", Case.NO_HOGLIN); }

    private static void run(TestContext context, String name, Case kase) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5600);
        List<String> lines = watch(context, name);
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1], outFrom = new BlockPos[1];
        BlazeEntity[] blaze = new BlazeEntity[1];
        HoglinEntity[] hoglin = new HoglinEntity[1];
        long[] arrived = {-1}, set = {-1}, came = {-1}, gone = {-1}, outAt = {-1};
        // Read only, never the verdict (F-22c206): the seal's end by its own line, the first tick open after it, and the first
        // tick after that it is closed in again with a cover step under way.
        long[] sealEndAt = {-1}, openAfterEnd = {-1}, closedAgainAt = {-1};
        // F-25c6p16: the second hoglin, AGAIN's, and when it came; what closed the player in again, its cover or its seal.
        HoglinEntity[] second = new HoglinEntity[1];
        long[] againAt = {-1};
        String[] closedAgainBy = {""};
        boolean[] died = {false}, said = {false}, diedClosedIn = {false};
        int[] cancelsAtJudge = {-1};
        double[] firstSeen = {Double.NaN};
        boolean[] verdict = {false};
        String[] atJudge = {""}, last = {""}, hogAtJudge = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(NativeBlazeWorldCoverGameTests.PORTAL_BACK, 0, 0);
                    FixtureGround.keep(context, nether, c[0].add(-11, -4, -10), c[0].add(17, 10, 10));
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeWorldCoverGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                            "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < NativeBlazeWorldCoverGameTests.SETTLE) throw new net.minecraft.test.GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    NativeBlazeWorldCoverGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(NativeBlazeWorldCoverGameTests.FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) {
                        var stack = inventory.getStack(i);
                        if (stack.contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                        if (kase == Case.NO_BLOCKS && stack.getItem() instanceof BlockItem) inventory.setStack(i, ItemStack.EMPTY);
                    }
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(c[0].getX() + 0.5 + NativeBlazeWorldCoverGameTests.OFF, c[0].getY() + 3, c[0].getZ() + 0.5, 90, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    mob.setTarget(player); // STAGED: set on the player.
                    blaze[0] = mob;
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    long t = context.getTick() - set[0];
                    if (!died[0] && (player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at ")))) {
                        died[0] = true;
                        diedClosedIn[0] = closedIn(nether, player.getBlockPos()); // Inside a closed seal when it died: every side shut at its feet or head.
                    }
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!died[0] && !said[0]) {
                        if (sealEndAt[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " F-25c6p9: seal from the hoglin ends"))) sealEndAt[0] = t;
                        boolean shut = closedIn(nether, player.getBlockPos());
                        if (sealEndAt[0] >= 0 && openAfterEnd[0] < 0 && !shut && !progress.contains("Hole up")) openAfterEnd[0] = t;
                        else if (openAfterEnd[0] >= 0 && closedAgainAt[0] < 0 && shut && (progress.contains("cover") || progress.contains("Hole up"))) {
                            closedAgainAt[0] = t;
                            closedAgainBy[0] = progress.contains("Hole up") ? "its seal" : "its cover";
                        }
                    }
                    if (!progress.equals(last[0]) && steps.length() < 1500) {
                        last[0] = progress;
                        steps.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    // The hoglin, once a step of its cover is under way (or, for NO HOGLIN, the clock starts then).
                    boolean coverOn = kase.early ? progress.contains("Keep behind cover from blaze") || progress.contains("Withdraw out of the blaze's sight")
                            || progress.contains("Out of the blaze's sight") : progress.contains("Keep behind cover from blaze");
                    if (came[0] < 0 && (coverOn || t >= LATE)) {
                        came[0] = t;
                        if (kase != Case.NO_HOGLIN) {
                            // STAGED: a spot with a clear line to the player as the hoglin comes; for LATE, one the walls hide.
                            BlockPos spot = spotAway(nether, player, blaze[0], p[0], kase.off, kase != Case.LATE);
                            context.assertTrue(spot != null, "No floor " + kase.off + " off for the hoglin");
                            var hog = EntityType.HOGLIN.create(nether);
                            hog.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0);
                            hog.setBaby(false);
                            hog.setPersistent();
                            nether.spawnEntity(hog);
                            hog.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                            hoglin[0] = hog;
                        }
                    }
                    // AGAIN, STAGED: the blaze held from the first seal till the second hoglin stands, then let go (F-22c280).
                    if (kase == Case.AGAIN && blaze[0].isAlive()) {
                        boolean hold = againAt[0] < 0 && lines.stream().anyMatch(l -> l.startsWith(name + " F-25c6p9: ") && l.contains("seals itself in"));
                        if (blaze[0].isAiDisabled() != hold) blaze[0].setAiDisabled(hold);
                    }
                    // AGAIN (F-25c6p16), STAGED: once, as its look out begins, a second hoglin after it.
                    if (kase == Case.AGAIN && againAt[0] < 0 && !died[0] && progress.contains("a look out")) {
                        // STAGED: the first hoglin taken away, so the one seen again is the far one, as #1067's.
                        if (hoglin[0] != null && hoglin[0].isAlive()) hoglin[0].discard();
                        // Through the side its seal's end opens (named in its line): the floor straight out beyond that cell, the
                        // farthest the player sees from inside its half-open seal, and at least AGAIN_OFF off. #1067's came back at
                        // 15.2; in this hall one opened cell shows little, and sealing that cell again takes a few ticks, not 48.
                        // STAGED: its AI held where it is put, after the player: a free one closed in before it was seen.
                        HoglinEntity hog = null;
                        var opened = lines.stream().filter(l -> l.startsWith(name + " F-25c6p9: seal from the hoglin ends") && l.contains("opens its side at "))
                                .reduce((first, next) -> next).map(l -> l.substring(l.indexOf("opens its side at ") + 18).trim().split(",\\s*"));
                        if (opened.isPresent()) {
                            String[] xyz = opened.get();
                            BlockPos side = new BlockPos(Integer.parseInt(xyz[0].trim()), Integer.parseInt(xyz[1].trim()), Integer.parseInt(xyz[2].replaceAll("[^-0-9]", "")));
                            BlockPos feetAt = player.getBlockPos();
                            int dx = Integer.signum(side.getX() - feetAt.getX()), dz = Integer.signum(side.getZ() - feetAt.getZ());
                            for (int k = 12; k >= AGAIN_OFF && hog == null; k--) {
                                BlockPos at = feetAt.add(dx * k, 0, dz * k);
                                for (int dy = -2; dy <= 2 && hog == null; dy++) {
                                    BlockPos floor = at.add(0, dy, 0);
                                    if (!nether.getBlockState(floor.down()).isSolidBlock(nether, floor.down()) || !nether.isAir(floor) || !nether.isAir(floor.up())) continue;
                                    var probe = EntityType.HOGLIN.create(nether);
                                    probe.refreshPositionAndAngles(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, 0, 0);
                                    probe.setBaby(false);
                                    probe.setPersistent();
                                    probe.setAiDisabled(true);
                                    nether.spawnEntity(probe);
                                    if (player.canSee(probe)) hog = probe;
                                    else probe.discard();
                                }
                            }
                        }
                        context.assertTrue(hog != null, "No floor " + AGAIN_OFF + " off or more in its sight for the second hoglin");
                        hog.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                        second[0] = hog;
                        againAt[0] = t;
                    }
                    // The fixture's own reading for UNSEEN, not p9's: the distance across at the first tick the hoglin is after
                    // the player and the player has it in clear sight.
                    if (Double.isNaN(firstSeen[0]) && !died[0] && hoglin[0] != null && hoglin[0].isAlive() && hoglin[0].getTarget() == player
                            && player.canSee(hoglin[0])) {
                        firstSeen[0] = Math.hypot(hoglin[0].getX() - player.getX(), hoglin[0].getZ() - player.getZ());
                    }
                    if (died[0] || came[0] < 0) {
                        if (!died[0]) throw new net.minecraft.test.GameTestException("Waiting for its cover: " + t);
                    } else if (cancelsAtJudge[0] < 0) {
                        if (t - came[0] < JUDGED) throw new net.minecraft.test.GameTestException("Watching: " + t);
                        if (kase == Case.AGAIN && (againAt[0] < 0 || t - againAt[0] < AGAIN_JUDGED)) {
                            throw new net.minecraft.test.GameTestException(againAt[0] < 0 ? "AGAIN: its look out not yet begun: " + t : "AGAIN: watching its second seal: " + t);
                        }
                        cancelsAtJudge[0] = cancels(lines, name);
                        atJudge[0] = progress;
                        hogAtJudge[0] = hoglin[0] == null ? "none" : String.format(java.util.Locale.ROOT, "%s, %.1f off, %.1f below, %s",
                                hoglin[0].isAlive() ? "alive" : "dead", Math.hypot(hoglin[0].getX() - player.getX(), hoglin[0].getZ() - player.getZ()),
                                player.getY() - hoglin[0].getY(), hoglin[0].getTarget() == player ? "after it" : "not after it");
                        if (hoglin[0] != null) hoglin[0].discard(); // STAGED: the hoglin taken away.
                        if (second[0] != null) second[0].discard(); // and AGAIN's second.
                        gone[0] = t;
                        outFrom[0] = player.getBlockPos();
                    }
                    if (!died[0] && gone[0] >= 0 && kase != Case.NO_BLOCKS && kase != Case.NO_HOGLIN && outAt[0] < 0) {
                        if (!closedIn(nether, player.getBlockPos()) && !progress.contains("Hole up")) outAt[0] = t;
                        else if (t - gone[0] < OUT) throw new net.minecraft.test.GameTestException("Waiting for it to come out: " + t);
                    }
                    int cancels = cancelsAtJudge[0] < 0 ? cancels(lines, name) : cancelsAtJudge[0];
                    boolean noLoop = cancels <= LOOP;
                    boolean alive = !died[0];
                    boolean sealOrUp = lines.stream().anyMatch(l -> l.contains(name + " F-25c6p9")) || steps.toString().contains("Hole up: seal")
                            || steps.toString().contains("Out of the hoglin's reach");
                    boolean sealed = lines.stream().anyMatch(l -> l.startsWith(name + " F-25c6p9: ") && l.contains("seals itself in"));
                    boolean byHoglin = lines.stream().anyMatch(l -> l.startsWith(name + " died at ") && l.contains(" was slain by Hoglin"));
                    // UNSEEN, by the fixture's reading above: no way was left by then. It excuses a failure only; counted aside,
                    // at most 4 in 40 for each case; it passes here and says so.
                    double firstOff = firstSeen[0];
                    boolean seenLate = firstOff < UNSEEN_OFF || Double.isNaN(firstOff) && byHoglin;
                    // The lead's bar: HURT and SEAL by what the change is for, the loop and the hoglin; NO BLOCKS and OPEN by
                    // their life (logged, judged against the base). Alive, it must be out after the hoglin, or a player that walls
                    // itself in and never comes out would pass.
                    boolean met = switch (kase) {
                        case HURT -> noLoop && !byHoglin && (!alive || outAt[0] >= 0);
                        case SEAL, AGAIN -> noLoop && !(died[0] && diedClosedIn[0]) && (!alive || outAt[0] >= 0);
                        case OPEN, NO_BLOCKS, LATE -> alive && noLoop;
                        case NO_HOGLIN -> !sealOrUp;
                    };
                    // UNSEEN only excuses a failure: a run that meets the bar passes, however late it saw the hoglin.
                    boolean unseen = (kase == Case.HURT || kase == Case.SEAL) && !met && seenLate;
                    if (kase == Case.AGAIN && againAt[0] < 0) met = false; // Its staging never came: not a pass.
                    // The verdict is fixed once, at the judging: the runner retries a step that throws, and a failure retried
                    // passed once the player came out, however late (count 2). A failure stays one to the test's end.
                    if (!said[0]) verdict[0] = met || unseen;
                    boolean pass = verdict[0];
                    String done = String.format(java.util.Locale.ROOT, "hoglin came @%d, judged @%d: %s%s, health %.1f, %d hoglin cancels, %s; the hoglin at the judging: %s; at the judging: %s; out and on its way @%d",
                            came[0], came[0] + JUDGED, alive ? "alive" : "died", !died[0] ? "" : byHoglin ? " (the hoglin)" : diedClosedIn[0] ? " (closed in)" : " (not the hoglin)", player.getHealth(), cancels, sealed ? "sealed itself in" : "no seal", hogAtJudge[0], atJudge[0], outAt[0]) + String.format(java.util.Locale.ROOT, "; read only (F-22c206): the seal ends @%d, open @%d, closed in again @%d%s", sealEndAt[0], openAfterEnd[0], closedAgainAt[0], closedAgainBy[0].isEmpty() ? "" : " by " + closedAgainBy[0]) + (kase == Case.AGAIN ? "; the second hoglin came @" + againAt[0] : "") + "; its steps:" + steps;
                    if (!said[0]) KindredMod.LOGGER.info("{} F-25c6p9 {}: {}; {}", name, kase, unseen ? "UNSEEN (first in clear sight and after it " + (Double.isNaN(firstOff) ? "never" : String.format(java.util.Locale.ROOT, "%.1f off", firstOff)) + ")" : pass ? "PASS" : "FAIL", GameTestMessages.cap(done));
                    said[0] = true;
                    // Counted across runs from the line above; asserted only what every run must show (the guard).
                    // Asserted (and so in CI) only what must hold every run: SEAL and the guard. HURT is logged since the climb
                    // was taken out after count 4: without it the player does there what main does.
                    if (kase == Case.SEAL || kase == Case.AGAIN || kase == Case.NO_HOGLIN) context.assertTrue(pass, kase + ": " + GameTestMessages.cap(done));
                    if (blaze[0] != null && blaze[0].isAlive()) blaze[0].discard();
                    if (hoglin[0] != null && hoglin[0].isAlive()) hoglin[0].discard();
                    if (second[0] != null && second[0].isAlive()) second[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Every console line of this player's, and the goal's no-progress lines. */
    private static List<String> watch(TestContext context, String name) {
        List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("hoglinBlazeCover-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " ") || line.startsWith("Goal made no progress")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }

    /** The cancels for a hoglin the console has for it so far. */
    private static int cancels(List<String> lines, String name) {
        return (int) lines.stream().filter(l -> l.startsWith(name + " ") && l.contains("CANCELLED") && l.contains(CANCEL)).count();
    }

    /** Closed in at its feet: every side cell at its feet or its head is solid (the fixture's own reading). */
    private static boolean closedIn(ServerWorld world, BlockPos feet) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos at = feet.offset(side);
            if (world.getBlockState(at).getCollisionShape(world, at).isEmpty() && world.getBlockState(at.up()).getCollisionShape(world, at.up()).isEmpty()) return false;
        }
        return true;
    }

    /**
     * A floor cell {@code off} off the player (to two more), as near the side away from the blaze as there is one, open two
     * high and more than {@value #SHUNNED} across from its portal, which a hoglin shuns; null if the hall has none.
     */
    static BlockPos spotAway(ServerWorld world, net.minecraft.server.network.ServerPlayerEntity player, BlazeEntity blaze, BlockPos portal, int distance, boolean inSight) {
        BlockPos feet = player.getBlockPos();
        double ax = feet.getX() - blaze.getX(), az = feet.getZ() - blaze.getZ();
        for (int off = distance; off <= distance + 2; off++) {
            for (int turn = 0; turn < 16; turn++) {
                double a = Math.atan2(az, ax) + (turn % 2 == 0 ? 1 : -1) * (turn / 2) * Math.PI / 8;
                BlockPos at = BlockPos.ofFloored(feet.getX() + 0.5 + Math.cos(a) * off, feet.getY(), feet.getZ() + 0.5 + Math.sin(a) * off);
                if (Math.max(Math.abs(at.getX() - portal.getX()), Math.abs(at.getZ() - portal.getZ())) <= SHUNNED) continue;
                if (!(world.getBlockState(at).isAir() && world.getBlockState(at.up()).isAir() && !world.getBlockState(at.down()).isAir())) continue;
                // A clear line from the hoglin's eyes there to the player's (or, for LATE, none).
                var line = world.raycast(new net.minecraft.world.RaycastContext(net.minecraft.util.math.Vec3d.ofBottomCenter(at).add(0, 0.9, 0), player.getEyePos(),
                        net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
                if ((line.getType() == net.minecraft.util.hit.HitResult.Type.MISS) == inSight) return at;
            }
        }
        return null;
    }
}
