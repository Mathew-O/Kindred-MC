package dev.kindred.fabric;

import dev.kindred.core.ActionRecord;
import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static dev.kindred.fabric.NativeOwnChestGameTests.AT;
import static dev.kindred.fabric.NativeOwnChestGameTests.ATTACHMENTS;
import static dev.kindred.fabric.NativeOwnChestGameTests.CHEST;
import static dev.kindred.fabric.NativeOwnChestGameTests.chest;
import static dev.kindred.fabric.NativeOwnChestGameTests.count;
import static dev.kindred.fabric.NativeOwnChestGameTests.ground;
import static dev.kindred.fabric.NativeOwnChestGameTests.idle;
import static dev.kindred.fabric.NativeOwnChestGameTests.kit;
import static dev.kindred.fabric.NativeOwnChestGameTests.where;

/**
 * In plain terms (F-25c6i10a, the lead's second read): four more ways a chest it placed could be used wrongly.
 * <ul>
 * <li>BUILD_SET: a chest set by a build it was building (a base, a hall, an ordered house) is not marked as one it placed
 * itself; its put-in there refused. A base's chests become its stores by the base rule, once the base is built.</li>
 * <li>BUILD_LATE (F-22c230): the same build of one chest, its placement's last record held back until the build has
 * seen its chest standing and been let go (the end order of #1121's CI, job 161142377999, forced): still no mark, its put-in
 * refused. The order is told ("the build let go first: true") and part of the verdict; a run where the build was not let
 * go within {@value #HOLD} ticks of the hold is no proof either way and fails as such.</li>
 * <li>LATE_SINGLE: its own chest, someone's 5 bread in it, joined to another half when its take of everything is asked and
 * single again when it opens: it takes its 16 dirt, and the bread stays.</li>
 * <li>THEIRS_BACK: its 16 dirt in its own chest; a person, in its sight, puts 5 bread in; it looks; the person takes the
 * bread back, in its sight; it looks again: nothing said of anything gone, no wariness of the person, the chest still trusted.</li>
 * <li>OURS_TAKEN: its 16 dirt in its own chest; a person, in its sight, takes the dirt; it looks: it finds 16 dirt gone,
 * having seen the person at it, as at any store of its own.</li>
 * </ul>
 *
 * Technical: STAGED as {@link NativeOwnChestGameTests}: its stone floor, the player "Chester" at its spot with a chest, 16
 * dirt, a saddle and 8 bread; its chest placed with {@code native_place} (BUILD_SET: by a build of one chest); the person a
 * survival {@link MockPlayers#survival} player with no runtime entry, so to Kindred a human. LATE_SINGLE: the store it
 * keeps of its own stores is reckoned again every ten seconds; the fixture has it reckoned again (its cached list cleared by
 * reflection) once while the chest is double, just before the take is asked, and once after it is single again, before the
 * take opens: what one of those reckonings falling in that gap would do in play. Lines it logs are read from the log:
 * "Chester found ... gone" and "Chester notes that ...". Each case logs "OwnChestUse &lt;CASE&gt;: PASS/FAIL; ..." once, at
 * the judging, and asserts it.
 */
public final class NativeOwnChestUseGameTests implements FabricGameTest {
    /** Where the person stands: within reach of the chest, in the player's sight. */
    static final BlockPos BY = new BlockPos(6, 2, 5);

    enum Case {
        BUILD_SET, BUILD_LATE, LATE_SINGLE, THEIRS_BACK, OURS_TAKEN;

        boolean build() { return this == BUILD_SET || this == BUILD_LATE; }
    }

    /** BUILD_LATE: the most ticks its placement's last record is held back, waiting for the build to be let go. */
    static final int HOLD = 600;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestBuildSet", tickLimit = 4000)
    public void aChestSetByABuildItIsBuildingIsNotOneItPlacedItself(TestContext context) { run(context, Case.BUILD_SET); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestBuildLate", tickLimit = 4000 + HOLD)
    public void aBuildsChestIsStillTheBuildsWhenTheBuildIsLetGoBeforeItsPlacementEnds(TestContext context) { run(context, Case.BUILD_LATE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestLateSingle", tickLimit = 3600)
    public void joinedWhenItsTakeIsAskedAndSingleWhenItOpensItTakesOnlyItsOwn(TestContext context) { run(context, Case.LATE_SINGLE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestTheirsBack", tickLimit = 4000)
    public void whatAPersonPutInAndTookBackIsNotMissedNorHeldAgainstThem(TestContext context) { run(context, Case.THEIRS_BACK); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "ownChestOursTaken", tickLimit = 4000)
    public void itsOwnThingsTakenFromItsChestItMissesAsAtAnyStore(TestContext context) { run(context, Case.OURS_TAKEN); }

    private static void run(TestContext context, Case kase) {
        // BUILD_LATE: the placement's last record (VERIFIED) held back until the build is let go, or HOLD ticks.
        var release = new java.util.concurrent.CompletableFuture<Void>();
        boolean[] holding = {false}, letGoFirst = {false};
        long[] heldAt = {-1};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> kase != Case.BUILD_LATE ? writer : new dev.kindred.core.ActionAdmission.Writer() {
            @Override public java.util.concurrent.CompletableFuture<ActionRecord> prepare(ActionRecord intent) { return writer.prepare(intent); }
            @Override public java.util.concurrent.CompletableFuture<ActionRecord> transition(ActionRecord next, long expectedRevision) {
                var written = writer.transition(next, expectedRevision);
                if (!"native_place".equals(next.kind()) || next.state() != ActionRecord.State.VERIFIED || release.isDone()) return written;
                holding[0] = true;
                return written.thenCombine(release, (record, ignored) -> record);
            }
        }, true);
        String name = "Chester";
        long[] at = {-1};
        int[] waited = {0};
        String[] task = {""}, outcome = {""};
        boolean[] said = {false}, verdict = {false};
        net.minecraft.server.network.ServerPlayerEntity[] person = new net.minecraft.server.network.ServerPlayerEntity[1];
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("ownChestUse" + kase, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if ((line.startsWith(name + " found ") || line.startsWith(name + " notes that ")) && lines.size() < 12) lines.add(line);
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
        });
        var runner = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    ground(context);
                    kit(f.player(), context.getAbsolutePos(AT));
                    task[0] = f.runtime.nativeTaskForTest(f.id)[0];
                    if (kase.build()) {
                        // A build of one chest where its own would stand.
                        var blocks = List.of(new dev.kindred.core.construction.Blueprint.Block(new dev.kindred.core.construction.Pos(0, 0, 0),
                                dev.kindred.core.construction.BlockSpec.parse("minecraft:chest[facing=west,type=single,waterlogged=false]")));
                        var one = new dev.kindred.core.construction.Blueprint("one chest", "fixture", "Kindred", "fixture", blocks);
                        context.assertTrue(f.runtime.startBuild(f.source, f.id, one, context.getAbsolutePos(CHEST), 0) == 1, "Build started");
                    } else {
                        context.assertTrue(f.runtime.nativePlace(f.source, f.id, context.getAbsolutePos(CHEST), "up", 0) == 1, "It places its chest");
                    }
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (kase == Case.BUILD_LATE && !release.isDone()) {
                        // Its placement held: let go once the build is, or after HOLD ticks; the order told.
                        if (holding[0] && heldAt[0] < 0) heldAt[0] = context.getTick();
                        boolean buildGone = f.runtime.buildStatus(f.id).isEmpty();
                        if (holding[0] && (buildGone || context.getTick() - heldAt[0] >= HOLD)) {
                            letGoFirst[0] = buildGone;
                            outcome[0] = "the build let go first: " + buildGone + "; ";
                            KindredMod.LOGGER.info("OwnChestUse BUILD_LATE: its placement held {} ticks; the build let go first: {}",
                                    context.getTick() - heldAt[0], buildGone);
                            release.complete(null);
                        }
                        context.assertTrue(false, "Its placement held: " + holding[0]);
                    }
                    if (kase.build()) context.assertTrue(f.runtime.buildStatus(f.id).isEmpty(), "Built: " + f.runtime.buildStatus(f.id).orElse(""));
                    else idle(context, f, f.id, at[0], task[0]);
                    context.assertTrue(context.getWorld().getBlockState(context.getAbsolutePos(CHEST)).isOf(Blocks.CHEST), "A chest stands there");
                    if (kase.build()) {
                        var nbt = chest(context).createNbt(context.getWorld().getRegistryManager());
                        outcome[0] += "built: " + (nbt.contains(ATTACHMENTS) ? "a mark " + nbt.getCompound(ATTACHMENTS).getKeys() : "no mark") + "; ";
                    }
                    // Its 16 dirt put in (BUILD_SET: asked, to be refused).
                    task[0] = f.runtime.nativeTaskForTest(f.id)[0];
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_store",
                            where(context.getAbsolutePos(CHEST), Map.of("items", "minecraft:dirt"))) == 1, "Its put-in asked");
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    idle(context, f, f.id, at[0], task[0]);
                    outcome[0] += "put in: chest dirt " + count(chest(context), Items.DIRT) + ", held dirt " + count(f.player().getInventory(), Items.DIRT);
                });
        if (kase == Case.LATE_SINGLE) {
            runner = runner.createAndAdd(() -> {
                        var world = context.getWorld();
                        BlockPos at0 = context.getAbsolutePos(CHEST);
                        // STAGED: someone's 5 bread in its chest; someone else's half joined to it.
                        chest(context).setStack(5, new ItemStack(Items.BREAD, 5));
                        chest(context).markDirty();
                        var state = world.getBlockState(at0);
                        var left = state.with(ChestBlock.CHEST_TYPE, ChestType.LEFT);
                        Direction toOther = ChestBlock.getFacing(left);
                        world.setBlockState(at0, left);
                        world.setBlockState(at0.offset(toOther), state.with(ChestBlock.CHEST_TYPE, ChestType.RIGHT));
                        reckonAgain(f);
                        // Its take asked while joined ...
                        task[0] = f.runtime.nativeTaskForTest(f.id)[0];
                        context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_store", where(at0, Map.of("take", "all"))) == 1,
                                "Its take asked");
                        at[0] = context.getTick();
                        // ... and the other half gone again before it opens.
                        world.setBlockState(at0.offset(toOther), Blocks.AIR.getDefaultState());
                        world.setBlockState(at0, world.getBlockState(at0).with(ChestBlock.CHEST_TYPE, ChestType.SINGLE));
                        reckonAgain(f);
                    })
                    .createAndAdd(() -> {
                        idle(context, f, f.id, at[0], task[0]);
                        var chest = chest(context);
                        outcome[0] += "; take: chest dirt " + count(chest, Items.DIRT) + ", chest bread " + count(chest, Items.BREAD)
                                + ", held dirt " + count(f.player().getInventory(), Items.DIRT) + ", held bread " + count(f.player().getInventory(), Items.BREAD)
                                + ", single " + (context.getWorld().getBlockState(context.getAbsolutePos(CHEST)).get(ChestBlock.CHEST_TYPE) == ChestType.SINGLE)
                                + ", last " + f.runtime.nativeLastResult(f.id);
                    });
        }
        if (kase == Case.THEIRS_BACK || kase == Case.OURS_TAKEN) {
            runner = runner.createAndAdd(() -> {
                        person[0] = MockPlayers.survival(context, "Pat", BY);
                        person[0].lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES, net.minecraft.util.math.Vec3d.ofCenter(context.getAbsolutePos(CHEST)));
                        waited[0] = 0;
                    })
                    .createAndAdd(() -> {
                        // STAGED: the person at its chest, in its sight: puts 5 bread in (THEIRS_BACK), or takes its dirt (OURS_TAKEN).
                        context.assertTrue(f.player().canSee(person[0]), "It sees the person");
                        person[0].openHandledScreen(chest(context));
                        var chest = chest(context);
                        if (kase == Case.THEIRS_BACK) chest.setStack(5, new ItemStack(Items.BREAD, 5));
                        else for (int slot = 0; slot < chest.size(); slot++) if (chest.getStack(slot).isOf(Items.DIRT)) chest.setStack(slot, ItemStack.EMPTY);
                        chest.markDirty();
                    })
                    .createAndAdd(() -> context.assertTrue(++waited[0] >= 40, "The person at the chest for two seconds"))
                    .createAndAdd(() -> {
                        person[0].closeHandledScreen();
                        outcome[0] += "; seen at it: " + f.runtime.seenAtStoresForTest(f.id);
                        task[0] = f.runtime.nativeTaskForTest(f.id)[0];
                        context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_store",
                                where(context.getAbsolutePos(CHEST), Map.of("look", "yes"))) == 1, "Its look asked");
                        at[0] = context.getTick();
                    })
                    .createAndAdd(() -> {
                        idle(context, f, f.id, at[0], task[0]);
                        outcome[0] += "; looked: chest dirt " + count(chest(context), Items.DIRT) + ", bread " + count(chest(context), Items.BREAD);
                        waited[0] = 0;
                    });
            if (kase == Case.THEIRS_BACK) {
                runner = runner.createAndAdd(() -> {
                            // STAGED: the person takes their bread back, in its sight.
                            person[0].openHandledScreen(chest(context));
                            var chest = chest(context);
                            for (int slot = 0; slot < chest.size(); slot++) if (chest.getStack(slot).isOf(Items.BREAD)) chest.setStack(slot, ItemStack.EMPTY);
                            chest.markDirty();
                        })
                        .createAndAdd(() -> context.assertTrue(++waited[0] >= 40, "The person at the chest for two seconds again"))
                        .createAndAdd(() -> {
                            person[0].closeHandledScreen();
                            outcome[0] += "; seen at it again: " + f.runtime.seenAtStoresForTest(f.id);
                            task[0] = f.runtime.nativeTaskForTest(f.id)[0];
                            context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_store",
                                    where(context.getAbsolutePos(CHEST), Map.of("look", "yes"))) == 1, "Its second look asked");
                            at[0] = context.getTick();
                        })
                        .createAndAdd(() -> {
                            idle(context, f, f.id, at[0], task[0]);
                            outcome[0] += "; looked again: chest dirt " + count(chest(context), Items.DIRT) + ", bread " + count(chest(context), Items.BREAD);
                        });
            }
        }
        runner.createAndAdd(() -> {
                    var chest = chest(context);
                    var held = f.player().getInventory();
                    String heard = String.join(" | ", lines);
                    boolean pass = switch (kase) {
                        // No mark on a chest the build set, and its put-in there refused.
                        case BUILD_SET -> outcome[0].contains("built: no mark") && count(chest, Items.DIRT) == 0 && count(held, Items.DIRT) == 16;
                        // The same, with the build let go before its placement ended (F-22c230).
                        case BUILD_LATE -> letGoFirst[0] && outcome[0].contains("built: no mark") && count(chest, Items.DIRT) == 0
                                && count(held, Items.DIRT) == 16;
                        // Its own 16 dirt back; the bread stays.
                        case LATE_SINGLE -> outcome[0].contains("put in: chest dirt 16") && outcome[0].contains("single true")
                                && count(chest, Items.BREAD) == 5 && count(held, Items.BREAD) == 8 && count(held, Items.DIRT) == 16;
                        // Seen at it both times, and nothing found gone, no wariness noted.
                        case THEIRS_BACK -> outcome[0].contains("put in: chest dirt 16") && outcome[0].contains("seen at it: [Pat at")
                                && outcome[0].contains("looked again: chest dirt 16, bread 0") && lines.isEmpty();
                        // The 16 dirt found gone, the person seen at it.
                        case OURS_TAKEN -> outcome[0].contains("put in: chest dirt 16") && outcome[0].contains("seen at it: [Pat at")
                                && lines.stream().anyMatch(line -> line.startsWith(name + " found 16 dirt gone") && line.contains("saw Pat at it"));
                    };
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    boolean certain = record == null || record.state() != ActionRecord.State.UNCERTAIN;
                    // The verdict fixed once, at the judging: the runner retries a step that throws.
                    if (!said[0]) {
                        verdict[0] = pass && certain;
                        said[0] = true;
                        KindredMod.LOGGER.info("OwnChestUse {}: {}; {}; lines [{}]{}", kase, verdict[0] ? "PASS" : "FAIL", outcome[0], heard,
                                certain ? "" : "; an uncertain action");
                    }
                    context.assertTrue(verdict[0], kase + ": " + outcome[0] + "; lines [" + heard + "]");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * Has its stores reckoned again at once, as they are every ten seconds in play: the runtime's cached list of them
     * cleared, by reflection, so that this fixture runs on code with no hook for it.
     */
    private static void reckonAgain(NativePaidSkillsGameTests.Fixture f) {
        try {
            var entries = PlayerRuntime.class.getDeclaredField("entries");
            entries.setAccessible(true);
            Object entry = ((Map<?, ?>) entries.get(f.runtime)).get(f.id);
            var own = entry.getClass().getDeclaredField("ownStores");
            own.setAccessible(true);
            own.set(entry, null);
        } catch (ReflectiveOperationException failed) {
            throw new IllegalStateException("Its stores could not be reckoned again", failed);
        }
    }
}
