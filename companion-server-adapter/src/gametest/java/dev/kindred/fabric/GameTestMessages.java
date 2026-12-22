package dev.kindred.fabric;

/**
 * Failure messages kept within what a failed test's lectern book can hold.
 *
 * <p>{@link #cap} is for readability only. It caps a message at about 900 characters, but vanilla then puts a header in
 * front of it ("&lt;class&gt;\n&lt;method&gt;\n(optional)\n-------------------\n") on the same book page. A page over
 * 1024 characters cannot be saved, and the failed save took the shard's server down with it (F-22c154). What keeps every
 * failure within the page is {@link #fit}, applied once to every test's text in {@code StructureTestListenerMixin}.
 */
public final class GameTestMessages {
    private GameTestMessages() {
    }

    /** The message's start kept, the rest cut and said so: for a readable message, not for the page's limit. */
    static String cap(String message) {
        return message.length() <= 900 ? message : message.substring(0, 880) + " ... (cut, " + message.length() + " chars)";
    }

    /**
     * {@code text} cut to at most {@code room} characters, the note of the cut included: the start kept, then
     * " ... (cut, N chars)" with N its full length. With too little room even for the note, the start alone; with none,
     * nothing.
     */
    public static String fit(String text, int room) {
        if (room <= 0) return "";
        if (text.length() <= room) return text;
        String note = " ... (cut, " + text.length() + " chars)";
        if (room <= note.length()) return text.substring(0, room);
        return text.substring(0, room - note.length()) + note;
    }
}
