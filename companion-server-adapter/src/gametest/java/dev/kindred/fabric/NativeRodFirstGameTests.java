package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * In plain terms: hurt and hungry, a player goes to water to fish only when it has a rod or can make one, and makes it before it goes.
 *
 * Technical: F-25c4ey4, STAGED on {@link NativeFishingErrandGameTests}' field, after e40c17's 202 Echo: two string, three sticks and no wood, three ponds it has seen
 * 30 to 40 off, 6 health, food 10.
 * <ul>
 *   <li>NO_TABLE: nothing to make a table of, no tree. Pass: it never sets out for the water, and looks for animals within {@value NativeFishingErrandGameTests#FIRST} ticks.</li>
 *   <li>TREE: an oak trunk 20 off. Pass: its food reaches {@value NativeFishingErrandGameTests#FED} within {@value NativeFishingErrandGameTests#LONG} ticks, by a log, a table, a rod and its fish.</li>
 *   <li>Guards: ROD, a rod in its bag, and TABLE, a table in it: its line is out within {@value NativeFishingErrandGameTests#THERE} ticks. NIGHT: no walk to the water.</li>
 * </ul>
 */
public final class NativeRodFirstGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "rodFirstNoTable", tickLimit = NativeFishingErrandGameTests.SHORT + 900)
    public void withNoTableForItsRodItDoesNotWalkFromWaterToWater(TestContext context) { NativeFishingErrandGameTests.run(context, "Tableless", NativeFishingErrandGameTests.Kind.NO_TABLE); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "rodFirstTree", tickLimit = NativeFishingErrandGameTests.LONG + 900)
    public void withATreeNearItMakesATableAndItsRodAndIsFed(TestContext context) { NativeFishingErrandGameTests.run(context, "Treeside", NativeFishingErrandGameTests.Kind.TREE); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "rodFirstRod", tickLimit = NativeFishingErrandGameTests.SHORT + 900)
    public void withARodItGoesAsBefore(TestContext context) { NativeFishingErrandGameTests.run(context, "Rodded", NativeFishingErrandGameTests.Kind.ROD); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "rodFirstTable", tickLimit = NativeFishingErrandGameTests.SHORT + 900)
    public void withATableInItsBagItMakesItsRodAndFishes(TestContext context) { NativeFishingErrandGameTests.run(context, "Tabled", NativeFishingErrandGameTests.Kind.TABLE); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "rodFirstNight", tickLimit = NativeFishingErrandGameTests.SHORT + 900)
    public void byNightItDoesNotSetOutForWater(TestContext context) { NativeFishingErrandGameTests.run(context, "Nightly", NativeFishingErrandGameTests.Kind.NIGHT); }
}
