package dev.kindred.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kindred.core.survival.StuckOptions;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/**
 * In plain terms: a player shut in where it can do nothing is stuck, and each time that is counted one line in the log says what it had on offer
 * and why each came to nothing. At no other time.
 *
 * Technical: F-22c281, log only. STAGED: a cell of bedrock one block wide, so that it stays where it is, its goal the Nether portal, its pack empty, the watchdog's clock
 * {@value #CLOCK} ticks ({@code stuckTicksForTest}). Asked, over {@value #SPELLS} spells: as many lines as spells counted, each in the tick its spell
 * was, in order; each one JSON object under the length it may have, with at least one step in it; and no end said, as it gains nothing.
 */
public final class NativeStuckOptionsGameTests implements FabricGameTest {
    static final int CLOCK = 300, SPELLS = 3, LIMIT = 3_000;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stuckOptions", tickLimit = LIMIT + 600)
    public void eachStuckSpellSaysOnceWhatWasOnOffer(TestContext context) {
        String name = "Shutin";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, LIMIT + 500);
        List<String> said = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("stuckOptions", null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(StuckOptions.PREFIX) && line.contains("\"player\":\"" + name + "\"")) said.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        List<Long> spells = new ArrayList<>();
        int[] before = {-1}, lines = {0}, ticks = {0};
        String[] wrong = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos low = context.getAbsolutePos(new BlockPos(1, 1, 1)), high = context.getAbsolutePos(new BlockPos(5, 6, 5));
                    FixtureGround.keep(context, low, high);
                    for (BlockPos at : BlockPos.iterate(low, high)) {
boolean in = at.getX() == low.getX() + 2 && at.getZ() == low.getZ() + 2 && at.getY() > low.getY() && at.getY() < high.getY();
                        world.setBlockState(at, (in ? Blocks.AIR : Blocks.BEDROCK).getDefaultState());
                    }
                    f.player().refreshPositionAndAngles(low.getX() + 2.5, low.getY() + 1, low.getZ() + 2.5, 0, 0);
                    f.player().getInventory().clear();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).stuckTicksForTest(CLOCK);
                    before[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                })
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    int now = campaign.stuckSpells() - before[0];
                    if (now > spells.size()) spells.add((long) context.getWorld().getServer().getTicks());
                    if (wrong[0] == null && said.size() != now) wrong[0] = "after " + ticks[0] + " ticks " + now + " spell(s) and " + said.size() + " line(s)";
                    context.assertTrue(wrong[0] != null || now >= SPELLS || ++ticks[0] >= LIMIT, "Watching: " + now + " spell(s) in " + ticks[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(wrong[0] == null, "A line for each spell and at no other time: " + wrong[0]);
                    context.assertTrue(spells.size() >= SPELLS, "Spells counted in " + LIMIT + " ticks: " + spells.size());
                    for (int i = 0; i < spells.size(); i++) {
                        String line = said.get(i);
                        KindredMod.LOGGER.info("Stuck options fixture {}: {}", i + 1, line);
                        context.assertTrue(line.length() <= StuckOptions.PREFIX.length() + StuckOptions.LONGEST, "Its length: " + line.length());
                        JsonObject told = JsonParser.parseString(line.substring(StuckOptions.PREFIX.length())).getAsJsonObject();
                        context.assertTrue(told.get("spell").getAsInt() == before[0] + i + 1 && !told.has("end"), "Its spell: " + line);
                        context.assertTrue(Math.abs(told.get("tick").getAsLong() - spells.get(i)) <= 1, "Its tick, " + spells.get(i) + ": " + line);
                        context.assertTrue(told.get("tick").getAsLong() - told.get("since").getAsLong() > CLOCK, "Its clock: " + line);
                        context.assertTrue(told.getAsJsonArray("options").size() + told.getAsJsonArray("tried").size() > 0, "What it had on offer: " + line);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
