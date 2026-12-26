package dev.kindred.fabric;

import net.minecraft.test.TestContext;

/**
 * A limit asserted in a timed runner's step, its first failure kept (F-22c181).
 *
 * <p>The runner tries a step again each tick while it fails, until it passes or the test's own time is up. So "done within
 * 600 ticks", asserted plainly, passes for a player done at tick 2,000: the step fails from 601 on, and passes once it is
 * done. Here the first failure is said again at every try after it, and the test ends failed.
 */
final class KeptLimit {
    private String failure;

    /** Fails with {@code message} once {@code held} is false, and from then on whatever comes after. */
    void holds(TestContext context, boolean held, String message) {
        if (failure == null && !held) failure = message;
        still(context);
    }

    /**
     * Says how long it took against a limit that a later try can still pass (F-22c181): the test is not yet strict. Its line is
     * read over some fifty CI plays first, and then the limit is kept.
     */
    static void took(String what, long ticks, long limit) {
        KindredMod.LOGGER.info("Limit not kept yet (F-22c181): {}: {} of {} ticks", what, ticks, limit);
    }

    /** Fails if it did not hold at an earlier try: for a step that asks the limit only while it is not done. */
    void still(TestContext context) {
        context.assertTrue(failure == null, String.valueOf(failure));
    }
}
