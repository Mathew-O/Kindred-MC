package dev.kindred.core.experience;

/**
 * In plain terms: how much a player's own state calls for food, for a safe night and for something to defend itself
 * with, from nought to one. Written down beside what it does, to see how often it walks past a need; nothing acts on it.
 *
 * Technical: F-26e3, the needs of the slice 2 design (docs/proposals/wants-first-slice.md) from state alone: no ways to
 * meet them and no distance. The fourth, what lies past what it has seen, cannot be told from state and is written unknown.
 */
public final class WantNeeds {
    private WantNeeds() { }

    /** Hurt and too hungry to heal: half, and up to half again by the health lost. Otherwise hunger below 14. */
    public static double food(double health, double maxHealth, int food) {
        if (health < maxHealth && food < 18) return 0.5 + 0.5 * (maxHealth - health) / maxHealth;
        return Math.max(0, (14 - food) / 14.0);
    }

    /** Nought with a bed held or its own near; else rising from 6,000 ticks before dusk to one from dusk to dawn. */
    public static double night(long timeOfDay, boolean bed) {
        long t = Math.floorMod(timeOfDay, 24000L);
        if (bed || t < 6000 || t >= 23000) return 0;
        return t >= 12000 ? 1 : (t - 6000) / 6000.0;
    }

    /** Nought with a sword or an axe; else 0.3, and 0.7 where a mob was after it within the last day. */
    public static double defence(boolean armed, boolean threatenedToday) {
        return armed ? 0 : threatenedToday ? 0.7 : 0.3;
    }
}
