package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a GameTest: an evaluation run told {@code cap=24} sets its starter's daily activity cap to 24 hours
 * through the operator's own command path, says so in the console, and its result file gives the cap asked for and the
 * cap the store then held, 24 hours.
 *
 * Technical: E-40c12a. e40c11's seed 202 ran out of the product's default two-hour allowance at 2 h 13 min of wall time
 * and its last forty game minutes were blocked; from e40c12 a run sets its cap openly, as the eval's operator policy. The
 * run is driven on the fixture's own runtime, as {@link NativeEvalGameTests} does; the cap is set by
 * {@link PlayerRuntime#nativeSetCap} (the store's ordered writer) and read back by {@link PlayerRuntime#nativeCaps}.
 * Eval-only: no game path reaches it.
 */
public final class NativeEvalCapGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "evalCap", tickLimit = 3000)
    public void anEvaluationRunSetsItsDailyActivityCapThroughTheOperatorsPath(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        Path out = f.directory.resolve("eval-result.json");
        boolean[] ended = {false};
        EvalBootstrap[] run = new EvalBootstrap[1];
        BlockPos origin = context.getAbsolutePos(new BlockPos(24, 1, 24));
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("evalCap", null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("Evaluation run: daily activity cap")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    run[0] = EvalBootstrap.forTest("starters=Kindred; goal=none; ticks=200; sprint=off; cap=24", out, () -> ended[0] = true, origin);
                    context.runAtEveryTick(() -> {
                        if (run[0] != null) run[0].tick(context.getWorld().getServer(), f.runtime);
                    });
                })
                .createAndAdd(() -> context.assertTrue(ended[0], "The run has not ended"))
                .createAndAdd(() -> {
                    JsonObject result;
                    try {
                        result = JsonParser.parseString(Files.readString(out)).getAsJsonObject();
                    } catch (Exception unreadable) {
                        throw new net.minecraft.test.GameTestException("No readable result at " + out + ": " + unreadable);
                    }
                    context.assertTrue(result.get("scenario").getAsString().endsWith("; cap=24"), "The scenario: " + result.get("scenario"));
                    context.assertTrue(result.get("activityCapHours").getAsInt() == 24, "The cap asked for: " + result);
                    context.assertTrue(result.get("activityCap").getAsString().equals("set by the scenario (the eval's operator policy)"), "Said openly: " + result);
                    var stored = result.getAsJsonObject("activityCapsStoredHours");
                    context.assertTrue(stored != null && stored.has("Kindred") && stored.get("Kindred").getAsDouble() == 24.0,
                            "The cap the store held, read back: " + result);
                    context.assertTrue(lines.contains("Evaluation run: daily activity cap 24 h for Kindred (the eval's operator policy)"), "Its line: " + lines);
                    context.assertTrue(lines.stream().anyMatch(l -> l.startsWith("Evaluation run: daily activity caps in the store, ms: ") && l.contains("Kindred=86400000")),
                            "The read-back line: " + lines);
                    context.assertTrue(result.get("kind").getAsString().equals("earned"), "Still earned: the cap hands nothing out: " + result.get("kind"));
                    run[0] = null;
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
