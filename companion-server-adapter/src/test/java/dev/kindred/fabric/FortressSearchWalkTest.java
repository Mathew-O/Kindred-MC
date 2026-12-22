package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: when the player turns back on the fortress search, only the search's own walk out is stopped; its
 * walk back to the portal, and its step out of the portal to cross back, are never stopped.
 *
 * Technical: F-25c6v. {@link StrongholdLeg#fortressSearchWalk} pins the labels the turn back's interrupt matches.
 */
class FortressSearchWalkTest {
    private static PortalRunCampaign.Task walk(String label) {
        return new PortalRunCampaign.Task("native_goto", Map.of(), label);
    }

    @Test
    void theSearchsOwnWalksOut() {
        for (String label : new String[] {"Explore east for a fortress", "Make a way north for a fortress",
                "Cut through west for a fortress", "Cut through west for a fortress: advance", "Make a way south for a fortress: walk on",
                "Cut through east for a fortress: step down"}) {
            assertTrue(StrongholdLeg.fortressSearchWalk(walk(label)), label);
        }
    }

    @Test
    void neverTheWalkBackNorItsStepOutOfThePortal() {
        for (String label : new String[] {StrongholdLeg.TO_PORTAL, "Make a way to the portal", "Make a way to the portal: walk on",
                "Step out of the portal to cross back", "Walk into the portal", "Look round for a way back to the portal",
                "Make a way to the fortress: walk on", "Explore east for water", "Cut through east for water"}) {
            assertFalse(StrongholdLeg.fortressSearchWalk(walk(label)), label);
        }
        assertFalse(StrongholdLeg.fortressSearchWalk(null));
    }
}
