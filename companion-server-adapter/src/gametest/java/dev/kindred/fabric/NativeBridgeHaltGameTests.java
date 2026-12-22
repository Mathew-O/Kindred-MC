package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionRecord;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In plain terms (F-25c6n5c): an AI player bridging out over a drop is stopped while it waits crouched at the tip of its
 * bridge, as a fight back or a piglin's stop cancels a bridge in the Nether. Stopped there, it stays on its bridge: the
 * stop does not let go of the crouch while its feet hang over the open edge, so the way it was going does not carry it
 * off. Stopped on the middle of a block, away from any edge, the stop is as it always was: it stands up at once.
 *
 * Technical: {@code native_bridge} east over a twenty-one-deep pit, the record of the fourth block held back by the
 * writer, so after three blocks the player waits crouched at the third's edge, pushing backward into vanilla's edge
 * rule, as it waits on a slow writer in play. Ten ticks into that wait it is stopped ({@code nativeLifecycle stop}, a
 * synchronous cancel of the bridge's lease, as a campaign's cancel is). Counted ({@code EDGE}): no fall below the bridge
 * within sixty ticks of the stop, and on the bridge at their end. Guard ({@code MID}): a timed run stopped upright on the
 * third block short of its edge is upright two ticks after the stop and on the bridge sixty ticks after. From Echo's
 * fall on seed 101 (a fight back's cancel mid-bridge over the lava sea, 59 to 30) and the F-25c6p2 diagnostic's runs 1
 * and 8 (a piglin stop cancelling {@code native_bridge} at its tip; the controls let go, no lease, falling).
 */
public final class NativeBridgeHaltGameTests implements FabricGameTest {
    private static final int GAP = 12;
    /** The pit's depth under the gap: a fall it would not walk away from in play. */
    private static final int DEPTH = 21;
    /** Ticks it waits crouched at the edge before it is stopped. */
    private static final int WAIT = 10;
    /** Ticks watched after the stop. */
    private static final int WATCH = 60;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bridgeHaltEdge", tickLimit = 1600)
    public void stoppedCrouchedAtTheTipOfItsBridgeItStaysOnIt(TestContext context) {
        var run = new Run(context, 4);
        run.f.runnerAwaitingReady(context, "Ready")
                .createAndAdd(() -> run.f.runtime.createNative(run.f.source, "HaltEdge"))
                .createAndAdd(() -> run.f.established(context))
                .createAndAdd(() -> context.assertTrue(run.f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> run.build())
                .createAndAdd(() -> context.assertTrue(run.f.player().isOnGround(), "On the pad"))
                .createAndAdd(() -> run.start("held"))
                .createAndAdd(() -> {
                    // Waiting crouched past the third block's edge, the fourth block's record held back.
                    var player = run.f.player();
                    boolean waiting = run.placed() == 3 && player.isSneaking() && player.isOnGround() && run.along() >= 3.5 + 0.2;
                    if (waiting) run.waited++;
                    else run.waited = 0;
                    if (run.waited < WAIT) context.assertTrue(false, "Waiting at the third block's edge: " + run.along() + " placed " + run.placed());
                    run.stop("EDGE");
                })
                .createAndAdd(() -> run.watch())
                .createAndAdd(() -> {
                    run.report("EDGE");
                    context.assertTrue(!run.fell && run.onBridgeAtEnd, "F-25c6n5c EDGE: stopped at the tip of its bridge, it stays on it: fell "
                            + run.fell + ", at " + run.f.player().getPos());
                    run.f.runtime.stop();
                })
                .completeIfSuccessful();
    }

    /**
     * EDGE-FIGHT (the lead's and NETHER LAVA's review of #824, criteria committed before any run): as EDGE, but the stop is
     * a goal's interrupt for a fight back, and a real {@code native_fight} takes over as soon as the runtime takes it, as
     * Echo's did on seed 101, its target a zombie (AI off) on the far pad, out of reach as Echo's was. Amended before any
     * valid run: the runtime takes no new task until the cancelled bridge's runner and records settle, so the fight is
     * asked for from the interrupt's tick on, every tick, as a goal asks, until it is taken; the delay is logged. Counted: no fall below the bridge
     * within sixty ticks of the interrupt, and on the bridge at their end. Main must fail on at least 7 of 10; then x10 on
     * #824's head as it is (c88fd52a): holding on 9 of 10 or more means the hold outlasts the fight's first acts. Logged:
     * the interrupt's tick, the fight's first act (its sword drawn), and each of the ten ticks after, moved or not.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bridgeHaltFight", tickLimit = 1600)
    public void interruptedAtTheTipOfItsBridgeForAFightItStaysOnIt(TestContext context) {
        var run = new Run(context, 4);
        run.f.runnerAwaitingReady(context, "Ready")
                .createAndAdd(() -> run.f.runtime.createNative(run.f.source, "HaltFight"))
                .createAndAdd(() -> run.f.established(context))
                .createAndAdd(() -> context.assertTrue(run.f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    run.build();
                    run.f.player().getInventory().setStack(1, new ItemStack(Items.STONE_SWORD));
                    run.zombie();
                })
                .createAndAdd(() -> context.assertTrue(run.f.player().isOnGround(), "On the pad"))
                .createAndAdd(() -> run.start("held"))
                .createAndAdd(() -> {
                    var player = run.f.player();
                    boolean waiting = run.placed() == 3 && player.isSneaking() && player.isOnGround() && run.along() >= 3.5 + 0.2;
                    if (waiting) run.waited++;
                    else run.waited = 0;
                    if (run.waited < WAIT) context.assertTrue(false, "Waiting at the third block's edge: " + run.along() + " placed " + run.placed());
                    run.fightBack();
                })
                .createAndAdd(() -> {
                    run.takeFight();
                    run.followFight();
                    run.watch();
                })
                .createAndAdd(() -> {
                    run.report("EDGE-FIGHT");
                    context.assertTrue(run.fightTakenAt >= 0, "The fight taken up: " + run.fightLog);
                    context.assertTrue(!run.fell && run.onBridgeAtEnd, "F-25c6n5c EDGE-FIGHT: interrupted for a fight at the tip of its bridge, it stays on it: fell "
                            + run.fell + ", at " + run.f.player().getPos() + "; " + run.fightLog);
                    run.target.discard();
                    run.f.runtime.stop();
                })
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bridgeHaltMid", tickLimit = 1600)
    public void stoppedUprightAwayFromTheEdgeItStandsUpAsBefore(TestContext context) {
        var run = new Run(context, -1);
        run.f.runnerAwaitingReady(context, "Ready")
                .createAndAdd(() -> run.f.runtime.createNative(run.f.source, "HaltMid"))
                .createAndAdd(() -> run.f.established(context))
                .createAndAdd(() -> context.assertTrue(run.f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> run.build())
                .createAndAdd(() -> context.assertTrue(run.f.player().isOnGround(), "On the pad"))
                .createAndAdd(() -> run.start("timed"))
                .createAndAdd(() -> {
                    // Upright on the third block, short of its edge.
                    var player = run.f.player();
                    double along = run.along();
                    boolean mid = run.placed() == 3 && !player.isSneaking() && player.isOnGround() && along >= 2.6 && along <= 3.0;
                    if (!mid) context.assertTrue(false, "Upright on the third block: " + along + " placed " + run.placed());
                    run.stop("MID");
                })
                .createAndAdd(() -> {
                    context.assertTrue(context.getTick() >= run.stoppedAt + 2, "Two ticks after the stop");
                    run.uprightAfter = !run.f.player().isSneaking();
                })
                .createAndAdd(() -> run.watch())
                .createAndAdd(() -> {
                    run.report("MID");
                    context.assertTrue(run.uprightAfter, "F-25c6n5c MID: stopped away from the edge, it stood up as before");
                    context.assertTrue(!run.fell && run.onBridgeAtEnd, "F-25c6n5c MID: on the bridge after: " + run.f.player().getPos());
                    run.f.runtime.stop();
                })
                .completeIfSuccessful();
    }

    private static final class Run {
        final TestContext context;
        final NativePaidSkillsGameTests.Fixture f;
        final AtomicInteger prepared = new AtomicInteger();
        /** The record held back, by its number among the bridge's prepares (none when below one). */
        final int heldPrepare;
        final CompletableFuture<Void> hold = new CompletableFuture<>();
        BlockPos origin;
        int waited;
        long stoppedAt = -1;
        double alongAtStop;
        Vec3d velocityAtStop;
        boolean sneakingAtStop, fell, onBridgeAtEnd, uprightAfter;
        double lowest = Double.MAX_VALUE;
        net.minecraft.entity.mob.ZombieEntity target;
        long firstActAt = -1;
        final StringBuilder fightLog = new StringBuilder();
        Vec3d lastPos;

        Run(TestContext context, int heldPrepare) {
            this.context = context;
            this.heldPrepare = heldPrepare;
            this.f = new NativePaidSkillsGameTests.Fixture(context, writer -> new ActionAdmission.Writer() {
                @Override public CompletableFuture<ActionRecord> prepare(ActionRecord intent) {
                    if ("native_bridge".equals(intent.kind()) && prepared.incrementAndGet() == Run.this.heldPrepare) {
                        return hold.thenCompose(ignored -> writer.prepare(intent));
                    }
                    return writer.prepare(intent);
                }
                @Override public CompletableFuture<ActionRecord> transition(ActionRecord next, long expectedRevision) {
                    return writer.transition(next, expectedRevision);
                }
            }, true);
        }

        BlockPos cell(int i) { return origin.add(i, -1, 0); }

        int placed() {
            int n = 0;
            for (int i = 1; i <= GAP; i++) if (context.getWorld().getBlockState(cell(i)).isOf(Blocks.COBBLESTONE)) n++;
            return n;
        }

        /** Along the run from the middle of the pad's last block: the {@code i}th cell spans {@code i - 0.5} to {@code i + 0.5}. */
        double along() { return f.player().getX() - (origin.getX() + 0.5); }

        /** A pad high in the air, the gap east of it over a twenty-one-deep pit, the player on the pad's last block. */
        void build() {
            var world = context.getWorld();
            var player = f.player();
            origin = player.getBlockPos().up(30).toImmutable();
            BlockPos o = origin;
            FixtureGround.keep(context, o.add(-5, -DEPTH - 2, -5), o.add(GAP + 6, 5, 5));
            for (int x = -4; x <= GAP + 5; x++) for (int z = -4; z <= 4; z++) for (int y = -DEPTH - 1; y <= 4; y++) {
                world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
            }
            for (int x = -3; x <= 0; x++) for (int z = -1; z <= 1; z++) world.setBlockState(o.add(x, -1, z), Blocks.STONE.getDefaultState());
            for (int x = GAP + 1; x <= GAP + 4; x++) for (int z = -1; z <= 1; z++) world.setBlockState(o.add(x, -1, z), Blocks.STONE.getDefaultState());
            for (int x = 0; x <= GAP + 1; x++) for (int z = -2; z <= 2; z++) world.setBlockState(o.add(x, -DEPTH - 1, z), Blocks.STONE.getDefaultState());
            player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
            player.setVelocity(Vec3d.ZERO);
            player.setHealth(player.getMaxHealth());
            var inventory = player.getInventory();
            for (int s = 0; s < 36; s++) inventory.setStack(s, ItemStack.EMPTY);
            inventory.setStack(0, new ItemStack(Items.COBBLESTONE, 16));
            f.runtime.nativeLifecycle(f.source, "resume", f.id);
        }

        void start(String crouch) {
            BlockPos feet = f.player().getBlockPos();
            context.assertTrue(feet.equals(origin), "On the pad's last block: " + feet.toShortString());
            Map<String, String> args = new HashMap<>(Map.of("x", String.valueOf(feet.getX()), "y", String.valueOf(feet.getY()),
                    "z", String.valueOf(feet.getZ()), "dir", "east", "n", String.valueOf(GAP), "slot", "0"));
            args.put("crouch", crouch);
            context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_bridge", args) == 1, "The bridge taken up");
        }

        /** Stops it where it is: the bridge's lease cancelled at once, as a campaign's cancel does. */
        void stop(String which) {
            var player = f.player();
            stoppedAt = context.getTick();
            alongAtStop = along();
            velocityAtStop = player.getVelocity();
            sneakingAtStop = player.isSneaking();
            f.runtime.nativeLifecycle(f.source, "stop", f.id);
            hold.complete(null);
            KindredMod.LOGGER.info("F-25c6n5c bridge halt {}: stopped at tick {}, along {}, velocity ({}, {}, {}), {}, {} placed", which,
                    stoppedAt, String.format("%.3f", alongAtStop), String.format("%.3f", velocityAtStop.x),
                    String.format("%.3f", velocityAtStop.y), String.format("%.3f", velocityAtStop.z),
                    sneakingAtStop ? "crouched" : "upright", placed());
        }

        /** A zombie, AI off, on the far pad: out of reach across the gap, as Echo's target was 15.9 off. */
        void zombie() {
            var world = context.getWorld();
            target = new net.minecraft.entity.mob.ZombieEntity(world);
            target.refreshPositionAndAngles(origin.getX() + GAP + 3.5, origin.getY(), origin.getZ() + 0.5, 0, 0);
            target.setAiDisabled(true);
            target.setPersistent();
            target.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // Not burnt by day.
            world.spawnEntity(target);
        }

        /** The goal's interrupt for a fight back, and the fight taken up in the same tick. */
        void fightBack() {
            var player = f.player();
            stoppedAt = context.getTick();
            alongAtStop = along();
            velocityAtStop = player.getVelocity();
            sneakingAtStop = player.isSneaking();
            boolean interrupted = f.runtime.interruptForFixtures(f.id, "A mob to fight");
            hold.complete(null);
            lastPos = player.getPos();
            takeFight();
            KindredMod.LOGGER.info("F-25c6n5c bridge halt EDGE-FIGHT: interrupted {}, the fight taken up at once {}, at tick {}, along {}, velocity ({}, {}, {}), {}, {} placed, {} off its target",
                    interrupted, fightTakenAt == stoppedAt, stoppedAt, String.format("%.3f", alongAtStop), String.format("%.3f", velocityAtStop.x),
                    String.format("%.3f", velocityAtStop.y), String.format("%.3f", velocityAtStop.z), sneakingAtStop ? "crouched" : "upright", placed(),
                    String.format("%.1f", Math.sqrt(player.squaredDistanceTo(target))));
            fightLog.append("interrupted ").append(interrupted).append(" @").append(stoppedAt).append(';');
        }

        long fightTakenAt = -1;

        /** The fight asked for, as a goal asks each tick, until the runtime takes it. */
        void takeFight() {
            if (fightTakenAt >= 0 || target == null) return;
            if (f.runtime.nativeTaskForFixtures(f.source, f.id, "native_fight", Map.of("target", target.getUuid().toString(), "slot", "-1")) == 1) {
                fightTakenAt = context.getTick();
                fightLog.append(" fight taken up @").append(fightTakenAt).append(" (").append(fightTakenAt - stoppedAt).append(" ticks after the interrupt);");
            }
        }

        /** The fight's first act (its sword drawn) and the ten ticks after the interrupt, each moved or not. */
        void followFight() {
            var player = f.player();
            long t = context.getTick();
            if (firstActAt < 0 && player.getMainHandStack().isOf(Items.STONE_SWORD)) firstActAt = t;
            if (t <= stoppedAt + 10) {
                Vec3d now = player.getPos();
                double moved = now.subtract(lastPos).horizontalLength();
                String line = String.format(java.util.Locale.ROOT, " @%d along %.3f moved %.3f %s %s task %s%s;", t, along(), moved,
                        player.isSneaking() ? "crouched" : "upright", player.isOnGround() ? "on ground" : "in the air",
                        String.join("/", f.runtime.nativeTaskForTest(f.id)), t == firstActAt ? " FIRST ACT (sword drawn)" : "");
                if (fightLog.length() < 3000) fightLog.append(line);
                lastPos = now;
                if (t == stoppedAt + 10) KindredMod.LOGGER.info("F-25c6n5c bridge halt EDGE-FIGHT ticks: {}; fight taken up @{}, first act @{}", fightLog, fightTakenAt, firstActAt);
            }
        }

        /** Each tick for {@link #WATCH} ticks after the stop: the lowest it went, then where it stands. */
        void watch() {
            var player = f.player();
            lowest = Math.min(lowest, player.getY());
            if (player.getY() < origin.getY() - 0.5) fell = true;
            if (context.getTick() < stoppedAt + WATCH) context.assertTrue(false, "Watching after the stop");
            onBridgeAtEnd = player.isAlive() && player.isOnGround() && player.getY() >= origin.getY() - 0.01;
        }

        void report(String which) {
            var player = f.player();
            KindredMod.LOGGER.info("F-25c6n5c bridge halt {} result: {}; lowest {} (bridge top {}), at {} along {}, {} after {} ticks",
                    which, fell ? "FELL" : onBridgeAtEnd ? "HELD" : "OFF", String.format("%.2f", lowest), origin.getY(),
                    player.getBlockPos().toShortString(), String.format("%.3f", along()), player.isSneaking() ? "crouched" : "upright", WATCH);
        }
    }
}
