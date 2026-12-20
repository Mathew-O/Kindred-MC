package dev.kindred.fabric;

/** A failure message kept within GameTest's 1024 characters, its own prefix of about a hundred included. */
final class GameTestMessages {
    private GameTestMessages() {
    }

    /** The message's start kept, the rest cut and said so. */
    static String cap(String message) {
        return message.length() <= 900 ? message : message.substring(0, 880) + " ... (cut, " + message.length() + " chars)";
    }
}
