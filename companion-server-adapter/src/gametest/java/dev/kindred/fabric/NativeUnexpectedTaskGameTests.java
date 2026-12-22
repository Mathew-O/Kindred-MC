package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * The failure a test gets when one of its steps throws something other than a test failure (F-22c155): it names the
 * exception, its message and where it was thrown, so the test's report says what a crash's log used to. That such a step
 * fails its test and the server goes on was shown with a scratch fixture (evidence/F-22c155.md); a test here cannot
 * show it without failing.
 */
public final class NativeUnexpectedTaskGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unexpectedTask", tickLimit = 20)
    public void anUnexpectedExceptionIsDescribedByItsClassMessageAndWhereItWasThrown(TestContext context) {
        RuntimeException thrown = null;
        try {
            java.util.List.<String>of().getFirst();
        } catch (RuntimeException e) {
            thrown = e;
        }
        context.assertTrue(thrown != null, "List.of().getFirst() threw");
        var failure = UnexpectedTaskFailure.of(thrown);
        String message = failure.getMessage();
        context.assertTrue(message.startsWith("Unexpected java.util.NoSuchElementException"), "Its class first: " + message);
        context.assertTrue(message.contains("NativeUnexpectedTaskGameTests.anUnexpectedExceptionIsDescribedByItsClassMessageAndWhereItWasThrown:"),
                "Where it was thrown, among its top frames: " + message);
        context.assertTrue(failure.getCause() == thrown, "The exception kept as the failure's cause");
        int frames = message.split(" < ").length;
        context.assertTrue(frames <= UnexpectedTaskFailure.FRAMES + 1, "At most " + UnexpectedTaskFailure.FRAMES + " frames named: " + frames);
        context.complete();
    }
}
