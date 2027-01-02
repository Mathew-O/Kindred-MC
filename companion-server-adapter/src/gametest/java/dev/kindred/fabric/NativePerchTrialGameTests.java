package dev.kindred.fabric;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * TRIAL ONLY (F-25c6p24, never merged): five perches from a hoglin with crossbow piglins on them, each death's kept moment
 * played from its start (1,200 ticks before the death). Passes alive at the end; fails with the run's own death. Played
 * on main, on F-25c6p11's head, and on main with KINDRED_P24_ARM=shield (its shield held toward the aiming piglin while
 * it waits up there).
 */
public final class NativePerchTrialGameTests implements FabricGameTest {
    static final int TICKS = 1200;

    private static void play(TestContext context, String name) {
        String path = "data/kindred_gametest/gametest/f25c6p24/" + name + ".json";
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath(path)).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("The perch's kept moment could not be read", unreadable);
        }
        KindredMod.LOGGER.info("F-25c6p24 trial: {}, arm {}", name, System.getenv().getOrDefault("KINDRED_P24_ARM", "none"));
        ReplayGameTests.play(context, replay, "f25c6p24-" + name, 1, TICKS);
    }

    @GameTest(templateName = "kindred_gametest:f25c6p24/e16b-202-echo-78342", batchId = "perchTrialE16b202Echo78342", tickLimit = TICKS + 900)
    public void playE16b202Echo78342(TestContext context) {
        play(context, "e16b-202-echo-78342");
    }

    @GameTest(templateName = "kindred_gametest:f25c6p24/e17-8675309-echo-66225", batchId = "perchTrialE178675309Echo66225", tickLimit = TICKS + 900)
    public void playE178675309Echo66225(TestContext context) {
        play(context, "e17-8675309-echo-66225");
    }

    @GameTest(templateName = "kindred_gametest:f25c6p24/e18-202-kindred-273796", batchId = "perchTrialE18202Kindred273796", tickLimit = TICKS + 900)
    public void playE18202Kindred273796(TestContext context) {
        play(context, "e18-202-kindred-273796");
    }

    @GameTest(templateName = "kindred_gametest:f25c6p24/e19-505-echo-70352", batchId = "perchTrialE19505Echo70352", tickLimit = TICKS + 900)
    public void playE19505Echo70352(TestContext context) {
        play(context, "e19-505-echo-70352");
    }

    @GameTest(templateName = "kindred_gametest:f25c6p24/e19-505-echo-135334", batchId = "perchTrialE19505Echo135334", tickLimit = TICKS + 900)
    public void playE19505Echo135334(TestContext context) {
        play(context, "e19-505-echo-135334");
    }
}
