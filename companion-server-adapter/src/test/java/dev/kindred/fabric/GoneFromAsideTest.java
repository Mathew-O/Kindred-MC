package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/** A dig on its way aside is left when the player is taken off that way (F-25c6k20). */
class GoneFromAsideTest {
    private static final BlockPos FROM = new BlockPos(0, 28, 0);

    @Test
    void onItsWayItIsNotLeft() {
        for (int gone = 0; gone <= 22; gone++) assertFalse(StrongholdLeg.goneFromAside(FROM, FROM.west(gone), 22));
        assertFalse(StrongholdLeg.goneFromAside(FROM, FROM.west(22).down(), 22), "a step down at its end");
        assertFalse(StrongholdLeg.goneFromAside(FROM, FROM.east(3).up(3), 8), "knocked back a little");
    }

    @Test
    void takenElsewhereItIs() {
        assertTrue(StrongholdLeg.goneFromAside(FROM, FROM.west(40), 22), "back at the dig from 40 off");
        assertTrue(StrongholdLeg.goneFromAside(FROM, FROM.south(13), 8), "a roof's shorter way");
        assertTrue(StrongholdLeg.goneFromAside(FROM, FROM.up(20), 22), "up its own stairs");
    }
}
