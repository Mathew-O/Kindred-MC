package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c6j6 with F-25c6k7: the weapon's clock and the kit's run side by side at the Nether trip's gate. */
class GateClocksTest {
    private static final long OPENED = 1_000;

    /** After a death with neither a weapon nor a shield: the tick each is given up at, passed every tick. */
    @Test
    void withNeitherAWeaponNorAShieldTheWaitIsTheLongerNotTheSum() {
        var clocks = new GateClocks(600, 12_000);
        long weaponGone = -1, shieldGone = -1;
        for (long t = OPENED; t < OPENED + WeaponHold.BOUND_TICKS + KitHold.FIRM_TICKS + 10; t++) {
            var pass = clocks.pass(t, 1, false, true, false, 0, 0);
            if (t == OPENED) {
                assertEquals(WeaponHold.Verdict.START, pass.weapon(), "both from the same pass");
                assertEquals(List.of(KitHold.SHIELD), pass.kit().wanted());
            }
            if (pass.weapon() == WeaponHold.Verdict.THROUGH) {
                weaponGone = t;
                assertEquals(List.of(KitHold.SHIELD), pass.kit().wanted(), "the shield still wanted, its own clock running on");
            }
            if (pass.kit().deadline()) {
                shieldGone = t;
                assertEquals(List.of(KitHold.SHIELD), pass.kit().wanted(), "F-25c4gt: the food's deadline, the shield still wanted");
                break;
            }
        }
        assertEquals(OPENED + WeaponHold.BOUND_TICKS, weaponGone);
        assertEquals(OPENED + KitHold.FIRM_TICKS + 1, shieldGone, "the food's deadline 36,000 from the gate's opening, not from the weapon's give-up");
    }

    @Test
    void oneMadeLeavesTheOthersClockAlone() {
        var shielded = new GateClocks(600, 12_000);
        shielded.pass(0, 1, false, true, false, 0, 0);
        assertEquals(WeaponHold.Verdict.THROUGH, shielded.pass(WeaponHold.BOUND_TICKS, 1, false, false, false, 0, 0).weapon(), "a shield made on the way");
        var armed = new GateClocks(600, 12_000);
        armed.pass(0, 1, false, true, false, 0, 0);
        assertTrue(armed.pass(KitHold.FIRM_TICKS + 1, 1, true, true, false, 0, 0).kit().deadline(), "a weapon made on the way");
        assertFalse(armed.weapon.over());
    }

    @Test
    void theCrossingEndsBothAndANewDeathStartsBoth() {
        var clocks = new GateClocks(600, 12_000);
        clocks.pass(0, 1, false, true, false, 0, 0);
        clocks.reset();
        assertFalse(clocks.kit.firm());
        var again = clocks.pass(50_000, 2, false, true, false, 0, 0);
        assertEquals(WeaponHold.Verdict.START, again.weapon());
        assertEquals(List.of(KitHold.SHIELD), again.kit().wanted());
    }

    @Test
    void withNoDeathOnlyTheWeaponWaits() {
        var clocks = new GateClocks(600, 12_000);
        var pass = clocks.pass(0, 0, false, true, true, 0, 0);
        assertEquals(WeaponHold.Verdict.START, pass.weapon());
        assertEquals(List.of(), pass.kit().wanted());
    }
}
