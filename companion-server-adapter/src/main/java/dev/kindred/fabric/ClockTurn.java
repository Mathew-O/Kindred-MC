package dev.kindred.fabric;

/**
 * The fortress search's turn back on its clock (F-25c6v, ruling (e)): one escalation after the watchdog's own moves, not a
 * rival to them. Before the watchdog's third spell in a row (its move along, F-25c6t1) it never turns; from that spell on, two
 * spells in a row with nothing newly seen between each and the one before turn it back. Fed on each pass with the
 * watchdog's spell count and how much the search has seen; no world access.
 */
final class ClockTurn {
    /** The watchdog's spell whose move is its last own try, along (F-25c6t1): the count runs from here. */
    static final int AFTER_SPELL = 3;
    /** Spells in a row with nothing newly seen, after {@link #AFTER_SPELL}, that turn it back. */
    static final int QUIET_SPELLS = 2;

    private int lastSpells = -1;
    private int seenAtSpell = -1;
    private int quiet;

    /** Starts over: a new crossing. */
    void reset() {
        lastSpells = -1;
        seenAtSpell = -1;
        quiet = 0;
    }

    /**
     * One pass: {@code spells} the watchdog's spells in a row with no progress (its attempt number, which starts over on
     * progress), {@code seen} the search's chunks seen. Returns why it turns
     * back, on the pass that brings the second quiet spell after the third; else null.
     */
    String pass(int spells, int seen) {
        if (lastSpells < 0) {
            // Its first pass: where the count stands is where it starts, not a spell of its own.
            lastSpells = spells;
            return null;
        }
        if (spells < lastSpells) {
            // The watchdog's count started over (progress): so does the run of quiet spells.
            lastSpells = spells;
            seenAtSpell = -1;
            quiet = 0;
            return null;
        }
        if (spells == lastSpells) return null;
        lastSpells = spells;
        if (spells < AFTER_SPELL) return null;
        if (seenAtSpell >= 0 && seen == seenAtSpell) quiet++;
        else quiet = 0;
        seenAtSpell = seen;
        if (spells > AFTER_SPELL && quiet >= QUIET_SPELLS) {
            return "clock: " + QUIET_SPELLS + " watchdog spells in a row with nothing newly seen after its " + AFTER_SPELL
                    + "rd, spell " + spells + " (" + seen + " chunks seen)";
        }
        return null;
    }
}
