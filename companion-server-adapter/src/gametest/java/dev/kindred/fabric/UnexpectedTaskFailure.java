package dev.kindred.fabric;

import net.minecraft.test.GameTestException;

/**
 * A test's step that threw something other than a test failure, turned into that test's failure (F-22c155).
 *
 * <p>Vanilla runs a test's timed steps catching only {@link GameTestException}. Anything else, such as a
 * {@code NoSuchElementException} from a fixture's own code, went up to the server's tick loop: "Game test server
 * crashed", and every later test in the shard was lost. {@code TimedTaskRunnerMixin} now fails just that test with this
 * message, and the server goes on.
 */
public final class UnexpectedTaskFailure {
    /** How many of the exception's top frames the message names. */
    static final int FRAMES = 6;

    private UnexpectedTaskFailure() {
    }

    /** The test failure for {@code thrown}: its message, with {@code thrown} kept as the cause. */
    public static GameTestException of(Throwable thrown) {
        var failure = new GameTestException(describe(thrown));
        failure.initCause(thrown);
        return failure;
    }

    /**
     * "Unexpected &lt;class&gt;: &lt;message&gt; at &lt;frame&gt; &lt; &lt;frame&gt; …": the exception's class and message, and its
     * top {@link #FRAMES} frames, innermost first, each as class.method:line.
     */
    public static String describe(Throwable thrown) {
        var text = new StringBuilder("Unexpected ").append(thrown.getClass().getName());
        if (thrown.getMessage() != null) text.append(": ").append(thrown.getMessage());
        StackTraceElement[] frames = thrown.getStackTrace();
        for (int i = 0; i < Math.min(FRAMES, frames.length); i++) {
            String name = frames[i].getClassName();
            text.append(i == 0 ? " at " : " < ").append(name.substring(name.lastIndexOf('.') + 1)).append('.')
                    .append(frames[i].getMethodName()).append(':').append(frames[i].getLineNumber());
        }
        if (frames.length > FRAMES) text.append(" < …");
        return text.toString();
    }
}
