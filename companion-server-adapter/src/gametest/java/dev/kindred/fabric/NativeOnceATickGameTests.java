package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.util.Map;

/**
 * In plain terms: each event that makes a new decision due moves the plan's kept answer on (F-25c6j8), so a task that
 * starts, finishes in any way, is refused, interrupted, or set aside for one of its own, or a changed goal, gets a fresh
 * plan in the same tick; and a new campaign keeps no answer. Not a fixture: the campaign's own hooks, called as the
 * runtime calls them, on a real player.
 */
public final class NativeOnceATickGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "onceATick", tickLimit = 400)
    public void eachEventThatMakesADecisionDueMovesTheKeptAnswerOn(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Ticker"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var campaign = new PortalRunCampaign();
                    context.assertTrue(campaign.peek().isEmpty(), "A new campaign keeps no answer");
                    var task = new PortalRunCampaign.Task("native_goto", Map.of("x", "0", "y", "64", "z", "0"), "Walk somewhere");
                    var player = f.player();
                    StringBuilder missed = new StringBuilder();
                    Map<String, Runnable> events = new java.util.LinkedHashMap<>();
                    events.put("task started", () -> campaign.taskStarted(task, player));
                    events.put("task completed", () -> campaign.taskFinished(task, true, 10));
                    events.put("task failed", () -> campaign.taskFinished(task, false, 11));
                    events.put("task BLOCKED (the runner's reason)", () -> campaign.taskFinished(task, false, 12, "BLOCKED: No walkable route"));
                    events.put("task refused at dispatch", () -> campaign.taskFinished(task, false, 13, "Refused: policy"));
                    events.put("task refused for now", () -> campaign.taskRefusedForNow(task, 14));
                    events.put("task interrupted", () -> campaign.taskInterrupted(task));
                    events.put("a task of its own in the plan's place", campaign::elsewhere);
                    events.put("a changed goal", () -> campaign.pursue(SurvivalGoal.STRONGHOLD));
                    events.forEach((name, event) -> {
                        long before = campaign.answerRevision();
                        event.run();
                        if (campaign.answerRevision() == before) missed.append(name).append("; ");
                    });
                    long before = campaign.answerRevision();
                    campaign.pursue(SurvivalGoal.STRONGHOLD);
                    if (campaign.answerRevision() != before) missed.append("the same goal again moved it; ");
                    context.assertTrue(missed.isEmpty(), "Each event moves the kept answer on (and the same goal does not): " + missed);
                })
                .createAndAdd(() -> {
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
