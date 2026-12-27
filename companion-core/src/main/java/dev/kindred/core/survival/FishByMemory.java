package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: a hungry player goes back to water it remembers to fish there, but not again and again to a pond it can't get a look at.
 *
 * Technical: F-25c4gn. Its walks to water it has seen and does not see now, each ended with none in sight, arrived or refused. A pond
 * behind a wall has many cells, and the walk to each is another walk, so all water within {@value #ABOUT} blocks of the cell first walked to
 * is one pond: {@value #WALKS} walks to it, and it is not gone to for {@value #RESTS} ticks, wherever its feet are. By the feet, a player
 * going to and fro beside the pond was each time at a new place. Water in sight ends every row and every rest.
 */
public final class FishByMemory {
    public static final int WALKS = 2, ABOUT = 16, RESTS = 1200;

    private static final class Pond {
        final Cell at;
        int walks;
        long last;

        Pond(Cell at) { this.at = at; }
    }

    private final List<Pond> ponds = new ArrayList<>();

    /** A walk to {@code water} ended with none in sight; whether it is the one that ends them to that pond for a while. */
    public boolean ended(Cell water, long tick) {
        ponds.removeIf(pond -> tick - pond.last >= RESTS);
        Pond pond = of(water);
        if (pond == null) ponds.add(pond = new Pond(water));
        pond.last = tick;
        return ++pond.walks == WALKS;
    }

    /** Whether it leaves this water it remembers alone. */
    public boolean rests(Cell water, long tick) {
        Pond pond = of(water);
        return pond != null && pond.walks >= WALKS && tick - pond.last < RESTS;
    }

    /** It sees water to fish in. */
    public void saw() { ponds.clear(); }

    private Pond of(Cell water) {
        for (Pond pond : ponds) {
            long x = water.x() - pond.at.x(), y = water.y() - pond.at.y(), z = water.z() - pond.at.z();
            if (x * x + y * y + z * z <= (long) ABOUT * ABOUT) return pond;
        }
        return null;
    }
}
