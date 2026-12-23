package dev.kindred.fabric;

import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.function.Supplier;

/**
 * In plain terms (F-25c6p6): while a player backs off the way it came, it goes back along that way as it was when it began
 * backing off, not along a trail its own walk back has been added to.
 *
 * Technical: pure, one per campaign. The live trail takes a cell each time the feet move, on the walk back too, so four to
 * twelve back from the newest cell is soon the ground just left, toward the mobs; on e40c13 199 of 423 such spells went on
 * at the very next step to the plain back-off or a fight. A spell begins at its first step the way it came, keeps that
 * copy of the trail, and ends {@link #GAP} ticks after its last step, at a death, or in another world. Used by F-25c6p3's
 * turn back; F-25c6p6, which would have used it for every back-off the way it came, is parked.
 */
final class WayItCame {
    /** A spell's steps this far apart, in ticks, are one spell; a longer gap ends it. */
    static final long GAP = 100;

    private List<BlockPos> copy;
    private long lastAt;
    private String world;
    private int deaths;
    private boolean told;

    /**
     * The trail to go back along now: the spell's copy while one runs (not past {@link #GAP} since its last step, the same
     * world, no death since), else {@code live}'s, a spell then not begun until {@link #stepped}.
     */
    List<BlockPos> cells(long now, String world, int deaths, Supplier<List<BlockPos>> live) {
        if (copy != null && (now - lastAt > GAP || !world.equals(this.world) || deaths != this.deaths)) copy = null;
        return copy != null ? copy : live.get();
    }

    /** Whether a spell runs, its copy what {@link #cells} gives. */
    boolean running() { return copy != null; }

    /** A step the way it came is given now along {@code cells}: begins a spell with them as its copy, or carries one on. */
    void stepped(long now, List<BlockPos> cells, String world, int deaths) {
        if (copy == null) {
            copy = List.copyOf(cells);
            this.world = world;
            this.deaths = deaths;
            told = false;
        }
        lastAt = now;
    }

    /** Ends the spell running, if any: the next step begins a new one (F-25c6p3's turn back begins its own). */
    void reset() { copy = null; }

    /** True once a spell: its first step the copy gives where the live trail would have given none, said then. */
    boolean firstSave() {
        if (told) return false;
        told = true;
        return true;
    }
}
