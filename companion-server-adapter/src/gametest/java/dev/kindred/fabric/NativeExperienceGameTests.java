package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.Actor;
import dev.kindred.core.experience.ExperienceEpisode;
import dev.kindred.core.experience.ExperienceRecorder;
import dev.kindred.core.experience.ExperienceValidator;
import dev.kindred.core.experience.Pseudonyms;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * In plain terms: checks, in a real world, that a player's own choice to fight and to eat is written down with what it
 * knew and how it went, and that the record names nobody.
 *
 * Technical: F-26e's two staged fixtures, one combat and one recovery. The shard is read back with the same validator the
 * unit tests use. Everything given to the player here is the fixture's: this shows the recording, not earned play.
 */
public final class NativeExperienceGameTests implements FabricGameTest {
    /** A recording beside a fixture's own files. */
    private static ExperienceTap record(NativePaidSkillsGameTests.Fixture f, String staged) {
        var pseudonyms = new Pseudonyms();
        var episode = new ExperienceEpisode("fixture", null, null, null, null, "java_native", null, staged, ExperienceEpisode.Provenance.FIXTURE, true, List.of(staged));
        var tap = new ExperienceTap(ExperienceRecorder.open(f.directory, episode, pseudonyms, ExperienceRecorder.Limits.DEFAULT), pseudonyms);
        f.runtime.recordExperience(tap);
        return tap;
    }

    /** The recording ended and read back whole: its events, in order. */
    private static List<JsonObject> readBack(TestContext context, NativePaidSkillsGameTests.Fixture f, ExperienceTap tap, String name) {
        var summary = tap.close();
        context.assertTrue(summary.finished() && summary.failure() == null && summary.lost() == 0, "Written without loss: " + summary);
        Path shard = f.directory.resolve(ExperienceRecorder.FOLDER).resolve("fixture-00000.jsonl");
        try {
            var report = ExperienceValidator.episode(List.of(shard));
            context.assertTrue(report.valid(), "A valid shard: " + report.problems());
            String text = Files.readString(shard);
            context.assertTrue(!text.toLowerCase(java.util.Locale.ROOT).contains(name.toLowerCase(java.util.Locale.ROOT)) && !text.contains(f.id.toString())
                    && !text.contains(f.nativeId.toString()), "It names nobody");
            return text.lines().map(line -> JsonParser.parseString(line).getAsJsonObject()).filter(line -> line.get("type").getAsString().equals("event")).toList();
        } catch (IOException failure) {
            throw new RuntimeException(failure);
        }
    }

    /** The first completed end of the skill, and the decision it is the outcome of, checked as a pair. */
    private static JsonObject decisionOf(TestContext context, List<JsonObject> events, String skill, String tag) {
        var end = events.stream().filter(e -> e.get("kind").getAsString().equals("action_end") && e.get("executed").getAsString().equals(skill)
                && e.get("result").getAsString().equals("completed")).findFirst().orElse(null);
        context.assertTrue(end != null, "The end of " + skill + " recorded: " + events);
        context.assertTrue(!end.get("outcomeOf").isJsonNull(), "And what it is the outcome of: " + end);
        var decision = events.stream().filter(e -> e.get("sequence").getAsLong() == end.get("outcomeOf").getAsLong()).findFirst().orElseThrow();
        context.assertTrue(decision.get("kind").getAsString().equals("decision") && decision.get("intention").getAsString().equals(skill), "The choice itself: " + decision);
        context.assertTrue(decision.getAsJsonArray("candidates").asList().stream().anyMatch(c -> c.getAsJsonObject().get("action").getAsString().equals(skill)),
                "What it chose was open to it: " + decision);
        context.assertTrue(decision.getAsJsonArray("skills").get(0).getAsString().equals(tag), "Tagged " + tag + ": " + decision);
        long tick = decision.get("tick").getAsLong();
        context.assertTrue(decision.getAsJsonObject("observation").get("observed_at").getAsLong() == tick, "Seen on the tick it chose: " + decision);
        // Its slice is booked between the choice and the start, so the skill's own time is no longer than the two apart.
        context.assertTrue(end.get("durationTicks").getAsLong() >= 0 && end.get("durationTicks").getAsLong() <= end.get("tick").getAsLong() - tick, "How long it took: " + end);
        context.assertTrue(end.get("nextObservation").getAsLong() == end.get("sequence").getAsLong(), "What followed: " + end);
        return decision;
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "experienceEat", tickLimit = 420)
    public void aChoiceToEatIsRecordedWithHowItWent(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 410);
        ExperienceTap[] tap = new ExperienceTap[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Taster"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    f.player().getInventory().setStack(0, new ItemStack(Items.APPLE, 2));
                    f.player().getHungerManager().setFoodLevel(14);
                    f.player().getHungerManager().setSaturationLevel(0);
                    tap[0] = record(f, "staged_hunger");
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeActivityStatus(Actor.console(), f.id).work().startsWith("Completed native_eat"), "It eats"))
                .createAndAdd(() -> {
                    f.runtime.recordExperience(null);
                    var decision = decisionOf(context, readBack(context, f, tap[0], "Taster"), "native_eat", "recovery");
                    context.assertTrue(decision.getAsJsonObject("observation").get("food").getAsInt() == 14, "It knew it was hungry: " + decision);
                    context.assertTrue(decision.get("goal").isJsonNull() && decision.get("goalOrigin").getAsString().equals("unknown"), "No goal made up: " + decision);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "experienceFight", tickLimit = 900)
    public void aChoiceToStrikeIsRecordedWithWhatItSaw(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 890);
        ExperienceTap[] tap = new ExperienceTap[1];
        ZombieEntity[] zombie = new ZombieEntity[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Bruiser"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    f.player().getInventory().setStack(0, new ItemStack(Items.IRON_SWORD));
                    f.player().getInventory().selectedSlot = 0;
                    zombie[0] = FixtureGround.hostile(context, EntityType.ZOMBIE, new Vec3d(3.5, 2.0, 5.5));
                    zombie[0].equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    tap[0] = record(f, "staged_mob");
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(!zombie[0].isAlive(), "It fights the zombie and kills it"))
                .createAndAdd(() -> context.assertTrue(!f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("ACTIVE"), "The last blow settled"))
                .createAndAdd(() -> {
                    f.runtime.recordExperience(null);
                    var decision = decisionOf(context, readBack(context, f, tap[0], "Bruiser"), "native_attack", "combat");
                    var mobs = decision.getAsJsonObject("observation").getAsJsonArray("mobs");
                    context.assertTrue(mobs.size() == 1 && mobs.get(0).getAsJsonObject().get("type").getAsString().equals("minecraft:zombie"), "What it saw: " + decision);
                    context.assertTrue(!mobs.get(0).getAsJsonObject().has("armor")
                            && decision.getAsJsonObject("privileged").getAsJsonArray("mobs").get(0).getAsJsonObject().has("armor"), "What no player sees, kept apart: " + decision);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Two things on offer at once, a step of the goal it was given and armour to put on: the start says both, and whose it was (F-26e1). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "experienceChoice", tickLimit = 420)
    public void aStartIsRecordedWithWhatElseWasOnOffer(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 410);
        ExperienceTap[] tap = new ExperienceTap[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Chooser"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    f.player().getInventory().setStack(9, new ItemStack(Items.IRON_CHESTPLATE));
                    // Hurt and too hungry to heal, with nothing to eat or to fight with (F-26e3).
                    f.player().setHealth(10);
                    f.player().getHungerManager().setFoodLevel(12);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    tap[0] = record(f, "staged_choice");
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(!f.player().getInventory().getArmorStack(2).isEmpty()
                        && !f.runtime.nativeActivityStatus(Actor.console(), f.id).work().contains("native_equip"), "The chestplate put on, and the step over"))
                .createAndAdd(() -> {
                    var events = readBack(context, f, tap[0], "Chooser");
                    var starts = events.stream().filter(e -> e.get("kind").getAsString().equals("decision") && e.get("privileged").isJsonObject()
                            && e.getAsJsonObject("privileged").has("choice")).toList();
                    var both = starts.stream().filter(e -> actions(e).containsAll(List.of("goal:step", "chore:equip"))).findFirst().orElse(null);
                    context.assertTrue(both != null, "A start with both on offer: " + events);
                    var choice = both.getAsJsonObject("privileged").getAsJsonObject("choice");
                    String chosen = both.get("intention").getAsString(), source = choice.get("source").getAsString();
                    context.assertTrue(chosen.equals("chore:equip") && source.equals("ranked_first") && both.get("goalOrigin").getAsString().equals("unknown")
                            || chosen.equals("goal:step") && source.equals("assigned") && both.get("goalOrigin").getAsString().equals("assigned"),
                            "What was chosen and whose it was: " + both);
                    context.assertTrue(choice.get("goal_from").getAsString().equals("assigned") && choice.get("label_rule").getAsString().equals("v2") && choice.get("others").getAsString().equals("not_evaluated"), "By which rule: " + both);
                    context.assertTrue(starts.stream().noneMatch(e -> e.get("intention").getAsString().equals("project:other")), "Every start has a kind: " + starts);
                    var needs = choice.getAsJsonObject("needs");
                    context.assertTrue(needs != null && Math.abs(needs.get("food").getAsDouble() - 0.75) < 0.01 && needs.get("defence").getAsDouble() >= 0.29
                            && needs.get("past").isJsonNull() && needs.get("source").getAsString().equals("own_state") && needs.get("for").getAsString().equals("self"),
                            "Its needs from its state, beside the start: " + both);
                    context.assertTrue(events.stream().anyMatch(e -> e.get("kind").getAsString().equals("checkpoint") && e.get("privileged").isJsonObject()
                            && e.getAsJsonObject("privileged").has("needs")), "And apart from its starts: " + events);
                    context.assertTrue(!chosen.equals("chore:equip") || events.stream().anyMatch(e -> e.get("kind").getAsString().equals("outcome")
                            && !e.get("outcomeOf").isJsonNull() && e.get("outcomeOf").getAsLong() == both.get("sequence").getAsLong()
                            && e.get("result").getAsString().equals("completed")), "And how it ended: " + events);
                    // The whole shard in the log, for the readers outside the game (experience.py, choice_labels.py).
                    try {
                        Files.readAllLines(f.directory.resolve(ExperienceRecorder.FOLDER).resolve("fixture-00000.jsonl")).forEach(line -> KindredMod.LOGGER.info("F-26e1 shard: {}", line));
                    } catch (IOException failure) {
                        throw new RuntimeException(failure);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static List<String> actions(JsonObject decision) {
        return decision.getAsJsonArray("candidates").asList().stream().map(c -> c.getAsJsonObject().get("action").getAsString()).toList();
    }

    /** A goal's step for logs, then the logs given: the record says what the step was for and that the plan went on from it (F-26e2). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "experiencePurpose", tickLimit = 600)
    public void aGoalStepIsRecordedByItsPurposeAndHowItEnded(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 590);
        ExperienceTap[] tap = new ExperienceTap[1];
        String[] first = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Fetcher"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    tap[0] = record(f, "staged_purpose");
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> {
                    String work = f.runtime.nativeActivityStatus(Actor.console(), f.id).work();
                    context.assertTrue(work.contains("native_"), "A step under way or over: " + work);
                    first[0] = work;
                    f.player().getInventory().setStack(9, new ItemStack(Items.OAK_LOG, 32));
                })
                .createAndAdd(() -> context.assertTrue(f.player().getInventory().count(Items.OAK_LOG) < 32, "It goes on to use the logs: "
                        + f.runtime.nativeActivityStatus(Actor.console(), f.id).work()))
                .createAndAdd(() -> {
                    var events = readBack(context, f, tap[0], "Fetcher");
                    var starts = events.stream().filter(e -> e.get("kind").getAsString().equals("decision") && e.get("privileged").isJsonObject()
                            && e.getAsJsonObject("privileged").has("choice") && e.get("intention").getAsString().equals("goal:step")).toList();
                    context.assertTrue(starts.size() >= 2 && starts.stream().allMatch(e -> e.getAsJsonObject("privileged").getAsJsonObject("choice").has("purpose")),
                            "A start for each purpose: " + starts);
                    long one = starts.get(0).get("sequence").getAsLong();
                    context.assertTrue(events.stream().anyMatch(e -> e.get("kind").getAsString().equals("outcome") && !e.get("outcomeOf").isJsonNull()
                            && e.get("outcomeOf").getAsLong() == one && !e.get("result").isJsonNull() && e.get("result").getAsString().equals("completed")),
                            "The first purpose ended completed: " + events);
                    KindredMod.LOGGER.info("F-26e2 purposes: {}", starts.stream().map(e -> e.getAsJsonObject("privileged").getAsJsonObject("choice").get("purpose").getAsString()).toList());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The same shut-in player with and without a recording; the two step lines in the log are compared outside the game (F-26e1). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "experienceStepsOff", tickLimit = 900)
    public void shutInItsCellUnrecordedItsStepsAreThese(TestContext context) {
        steps(context, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "experienceStepsOn", tickLimit = 900)
    public void shutInItsCellRecordedItsStepsAreThese(TestContext context) {
        steps(context, true);
    }

    /**
     * A player in a cell of bedrock one block wide, with a goal and a chestplate to put on, so that it cannot wander: for
     * 600 ticks, each change of what it is at, with places and counts taken out, in order.
     */
    private static void steps(TestContext context, boolean recorded) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 880);
        ExperienceTap[] tap = new ExperienceTap[1];
        var steps = new java.util.ArrayList<String>();
        long[] from = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Shutin"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var at = f.player().getBlockPos();
                    for (var cell : net.minecraft.util.math.BlockPos.iterate(at.add(-1, -1, -1), at.add(1, 2, 1))) {
                        if (cell.getX() != at.getX() || cell.getZ() != at.getZ() || cell.getY() < at.getY() || cell.getY() > at.getY() + 1) {
                            world.setBlockState(cell, net.minecraft.block.Blocks.BEDROCK.getDefaultState());
                        }
                    }
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    f.player().getInventory().setStack(9, new ItemStack(Items.IRON_CHESTPLATE));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (recorded) tap[0] = record(f, "staged_cell");
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    from[0] = world.getTime();
                })
                .createAndAdd(() -> {
                    var status = f.runtime.nativeActivityStatus(Actor.console(), f.id).work().replaceAll("-?[0-9]+", "n");
                    if (steps.isEmpty() || !steps.get(steps.size() - 1).equals(status)) steps.add(status);
                    context.assertTrue(context.getWorld().getTime() - from[0] >= 600, "Still at it");
                })
                .createAndAdd(() -> {
                    context.assertTrue(!f.player().getInventory().getArmorStack(2).isEmpty(), "It chose and did something: " + steps);
                    KindredMod.LOGGER.info("F-26e1 steps {}: {}", recorded ? "on" : "off", String.join(" > ", steps));
                    if (tap[0] != null) tap[0].close();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** With no one asking for a recording there is none, nor a folder for one. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "experienceOff", tickLimit = 420)
    public void unaskedNothingIsRecorded(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 410);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Unwatched"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    f.player().getInventory().setStack(0, new ItemStack(Items.APPLE, 2));
                    f.player().getHungerManager().setFoodLevel(14);
                    f.player().getHungerManager().setSaturationLevel(0);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeActivityStatus(Actor.console(), f.id).work().startsWith("Completed native_eat"), "It eats all the same"))
                .createAndAdd(() -> {
                    context.assertTrue(!Files.exists(f.directory.resolve(ExperienceRecorder.FOLDER)), "No recording");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
