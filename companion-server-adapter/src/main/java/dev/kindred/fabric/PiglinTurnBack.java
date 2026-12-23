package dev.kindred.fabric;

/**
 * In plain terms (F-25c6p3): in the Nether, a player with no armour, or under 12 health, turns back the way it came at a
 * piglin fight's start instead of fighting, at most three times a visit. On e40c13's six piglin deaths the way back came
 * only after "Badly hurt", at about 5 health, and five of the six died on that very walk.
 *
 * Technical: pure, one per campaign. Which part of the rule holds ({@link #part}), whether a turn back may be given now
 * ({@link #allowed}), and the spell of one turn back: begun at its first step, carried on until the campaign finds it clear
 * of the piglins or ends it in a fight (saying why), or, failing either, {@link #SPELL_GAP} ticks after its last step; told
 * in one line saying which part fired, how it stood, and how it ended. The way back itself, along its trail as it was when
 * the turn back began, and whether it is open, are the campaign's ({@code trailAwayFrom}).
 */
final class PiglinTurnBack {
    /** Under this health a piglin fight's start is a turn back. */
    static final float HEALTH = 12;
    /** Turn backs a visit to the Nether, at most. */
    static final int PER_VISIT = 3;
    /** A turn back's steps this far apart, in ticks, are one turn back; a longer gap ends it. */
    static final long SPELL_GAP = 100;

    /** Which part of the rule holds. */
    enum Part {
        NO_ARMOUR("no armour"), UNDER_12("under 12 health"), BOTH("no armour and under 12 health");

        final String said;

        Part(String said) { this.said = said; }
    }

    /** The part of the rule that holds for armour {@code armour} and {@code health}, or null for none. */
    static Part part(int armour, float health) {
        boolean bare = armour <= 0, low = health < HEALTH;
        return bare && low ? Part.BOTH : bare ? Part.NO_ARMOUR : low ? Part.UNDER_12 : null;
    }

    private int turns;
    private boolean open;
    private long startedAt, lastAt;
    private Part part;
    private float startHealth;
    private int startArmour, startDeaths;
    private String startSeen = "", startFromEntry = "";

    /** Turn backs begun this visit. */
    int turns() { return turns; }

    /** Whether a turn back may be given now: one under way goes on; a new one only under {@link #PER_VISIT} this visit. */
    boolean allowed() { return open || turns < PER_VISIT; }

    /**
     * Whether one is under way: it goes on until it ends, whatever its health (the lead's review): asked again at 12.1 it
     * would turn round to fight, and the next blow would begin another.
     */
    boolean underWay() { return open; }

    /**
     * A turn back's step is given now: the first begins a turn back, counted against the visit, with the part that began
     * it ({@code part} is read only then), how it stood, and how far it was from its Nether entry.
     */
    void turned(long now, Part part, float health, int armour, int deaths, String seen, String fromEntry) {
        lastAt = now;
        if (open) return;
        open = true;
        turns++;
        startedAt = now;
        this.part = part;
        startHealth = health;
        startArmour = armour;
        startDeaths = deaths;
        startSeen = seen;
        startFromEntry = fromEntry;
    }

    /** The line for a turn back ended now, {@code how}, {@code fromEntry} from its Nether entry then; null with none under way. */
    String end(long now, String how, String fromEntry) {
        if (!open) return null;
        open = false;
        return String.format(java.util.Locale.ROOT,
                "turn back %d of %d this visit (%s): health %.1f, armour %d; %s; from its entry %s at the start, %s at the end; ended after %d ticks, %s",
                turns, PER_VISIT, part.said, startHealth, startArmour, startSeen, startFromEntry, fromEntry, now - startedAt, how);
    }

    /**
     * Each plan: ends a turn back under way that it died in, that is past {@link #SPELL_GAP} since its last step, or out of
     * the Nether; out of the Nether the visit's count starts again. Returns the line for one ended, else null. What it sees
     * and how far it is from its entry are asked only for a line.
     */
    String tick(long now, boolean nether, int deaths, float health, java.util.function.Supplier<String> seenNow,
                java.util.function.Supplier<String> fromEntry) {
        String line = null;
        if (open && deaths > startDeaths) line = end(now, "died", "-");
        else if (open && !nether) line = end(now, "out of the Nether, health " + String.format(java.util.Locale.ROOT, "%.1f", health), "-");
        // Let go: its length is to its last step, not the gap after it.
        else if (open && now - lastAt > SPELL_GAP)
            line = end(lastAt, String.format(java.util.Locale.ROOT, "alive at %.1f health; now %s", health, seenNow.get()), fromEntry.get());
        if (!nether) turns = 0;
        return line;
    }
}
