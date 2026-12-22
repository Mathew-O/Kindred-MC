package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;

import java.util.List;

/**
 * {@link NativeFightForDropGameTests}' read of its player's goal progress with no panel line (its runtime stopped, or the
 * player not joined yet): the test fails saying so, where {@code getFirst} threw a bare
 * {@link java.util.NoSuchElementException} that crashed the game test server before F-22c155.
 */
public final class NativeFightForDropProgressGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fightForDropProgress", tickLimit = 20)
    public void withNoPanelLineItsProgressFailsSayingWhy(TestContext context) {
        RuntimeException thrown = null;
        try {
            NativeFightForDropGameTests.progressOf(List.of());
        } catch (RuntimeException e) {
            thrown = e;
        }
        context.assertTrue(thrown instanceof GameTestException, "A test failure, not " + thrown);
        context.assertTrue(thrown.getMessage().startsWith("No panel line to read its goal progress from"), "Saying why: " + thrown.getMessage());
        context.complete();
    }
}
