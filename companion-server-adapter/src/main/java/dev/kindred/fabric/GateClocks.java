package dev.kindred.fabric;

/**
 * In plain terms: the Nether trip's gate's own bounds, kept side by side (F-25c6j6 with F-25c6k7): its weapon's and, after a
 * death, its kit's. Every pass at the gate goes to both, so with neither a weapon nor a shield the two clocks run together
 * and the wait is the longer of them, never their sum.
 *
 * Technical: {@link FollowUps} asks it once a pass, whatever step the pass comes to. No Minecraft types, for its JUnit.
 */
final class GateClocks {
    record Pass(WeaponHold.Verdict weapon, KitHold.Verdict kit) {}

    final WeaponHold weapon;
    final KitHold kit;

    GateClocks(long idleTicks, long stallTicks) {
        weapon = new WeaponHold(idleTicks);
        kit = new KitHold(stallTicks);
    }

    Pass pass(long now, int deaths, boolean armed, boolean shieldMissing, boolean chestMissing, int ingots, int raw) {
        return new Pass(weapon.pass(now, deaths, armed), kit.pass(now, deaths, shieldMissing, chestMissing, ingots, raw));
    }

    /** The trip begun: both end. */
    void reset() {
        weapon.reset();
        kit.reset();
    }
}
