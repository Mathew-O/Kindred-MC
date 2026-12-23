package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/** The staircase down to a portal can be climbed again (F-25c6k24a). */
class WindingDownTest {
    /** From every column within a dig's reach: no step has its floor dug from under it, and it stays by the column it winds round. */
    @Test
    void noStepIsDugFromUnderAnother() {
        BlockPos round = new BlockPos(0, 0, 0);
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            if (Math.hypot(x, z) > StrongholdLeg.PORTAL_BELOW_ACROSS) continue;
            BlockPos feet = new BlockPos(x, 0, z), from = null;
            Map<Long, Integer> last = new HashMap<>();
            for (int level = 0; level < 100; level++) {
                Integer above = last.put(new BlockPos(feet.getX(), 0, feet.getZ()).asLong(), level);
                assertTrue(above == null || level - above >= 4, "from " + x + ", " + z + " the column at " + feet.toShortString() + " again after " + (above == null ? 0 : level - above));
                if (level > 16) assertTrue(Math.hypot(feet.getX(), feet.getZ()) < 8, "from " + x + ", " + z + " by the column still: " + feet.toShortString());
                BlockPos next = feet.offset(StrongholdLeg.winding(feet, from, round)).down();
                from = feet;
                feet = next;
            }
        }
    }
}
