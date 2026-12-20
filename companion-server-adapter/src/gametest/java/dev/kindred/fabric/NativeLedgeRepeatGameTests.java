package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * Fortbridge and Sidefall once more each run, so that F-25c6l3c's arms read them 20 times a side (STAGED, as
 * {@link NativeLedgeBackOffGameTests}, whose stands and checks these are).
 */
public final class NativeLedgeRepeatGameTests implements FabricGameTest {

    /** As {@link NativeLedgeBackOffGameTests#onAFiveWideNetherBrickBridgeItFightsWhereItStands}, a second time in a run. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeFortressBridgeAgain", tickLimit = 1200)
    public void onAFiveWideNetherBrickBridgeItFightsWhereItStandsAgain(TestContext context) {
        NativeLedgeBackOffGameTests.run(context, "Fortbridge", EntityType.ZOMBIE, NativeLedgeBackOffGameTests.Stand.BRIDGE5, 5);
    }

    /** As {@link NativeLedgeBackOffGameTests#badlyHurtOnALongLedgeOverLavaItIsNotKnockedOffItsSide}, a second time in a run. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeKnockFloorSideAgain", tickLimit = 1200)
    public void badlyHurtOnALongLedgeOverLavaItIsNotKnockedOffItsSideAgain(TestContext context) {
        NativeLedgeBackOffGameTests.run(context, "Sidefall", EntityType.ZOMBIE, NativeLedgeBackOffGameTests.Stand.FLOOR, 5);
    }
}
