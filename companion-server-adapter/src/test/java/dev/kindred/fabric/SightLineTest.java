package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static dev.kindred.fabric.SightLine.Met.AIR;
import static dev.kindred.fabric.SightLine.Met.BRICK;
import static dev.kindred.fabric.SightLine.Met.OTHER;
import static dev.kindred.fabric.SightLine.Met.PASSABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a sight line sees only the first solid block it meets. Netherrack in front of a fortress hides it;
 * the fortress's bricks as the first block met are a sighting; bricks farther off than the player can see are not.
 *
 * Technical: F-25c6v. {@link SightLine}, the rule the far fan's lines and the level coverage lines share.
 */
class SightLineTest {
    private static final double REACH = 128;

    @Test
    void netherrackBeforeBricksGivesNoSighting() {
        assertFalse(SightLine.seesFortress(new SightLine.Met[] {AIR, AIR, OTHER, BRICK}, 1, REACH));
    }

    @Test
    void bricksAsTheFirstBlockHitGiveASighting() {
        assertTrue(SightLine.seesFortress(new SightLine.Met[] {AIR, AIR, AIR, BRICK}, 1, REACH));
        assertTrue(SightLine.seesFortress(new SightLine.Met[] {AIR, PASSABLE, BRICK, OTHER}, 1, REACH), "seen past roots");
        assertEquals(2, SightLine.first(new SightLine.Met[] {AIR, PASSABLE, BRICK}));
    }

    @Test
    void aLineBeyondReachGivesNone() {
        var along = new SightLine.Met[130];
        java.util.Arrays.fill(along, AIR);
        along[129] = BRICK;
        assertFalse(SightLine.seesFortress(along, 1, REACH), "bricks 130 off");
        assertFalse(SightLine.seesFortress(BRICK, REACH + 0.5, REACH));
        assertTrue(SightLine.seesFortress(BRICK, REACH, REACH));
    }

    @Test
    void aLineThatMeetsNothingSeesNothing() {
        assertEquals(-1, SightLine.first(new SightLine.Met[] {AIR, AIR}));
        assertFalse(SightLine.seesFortress(new SightLine.Met[] {AIR, AIR}, 1, REACH));
    }
}
