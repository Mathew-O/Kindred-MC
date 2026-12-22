package dev.kindred.fabric;

import dev.kindred.core.Capabilities;
import dev.kindred.core.VanillaIds;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.TreeSet;

/**
 * In plain terms: which mobs the AI players count as bosses they never take on, and which they count as blowing
 * themselves up, is what this server's tags say; for vanilla's own mobs it is exactly what was written down before.
 *
 * Technical: F-38g. Not STAGED: nothing is placed; it reads the snapshot {@link KindredCapabilities} installed at the
 * server's start. Passes if (1) the snapshot is installed, (2) every entity type in the server's #c:bosses is a boss in
 * it and every one in #kindred:explodes blows itself up in it, and (3) for every vanilla entity type, the snapshot's boss
 * and exploder answers agree with {@link VanillaIds}' written ones: the differences are listed and logged, and there must
 * be none, so switching {@code SurvivalPolicy} and {@code MobThreatObservation} to the snapshot changes nothing for
 * vanilla.
 */
public final class NativeBossExploderFactsGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, batchId = "bossExploderFacts")
    public void theBossesAndExplodersAreTheTagsAndVanillasAreAsWritten(TestContext context) {
        var facts = Capabilities.current();
        context.assertTrue(facts != Capabilities.vanilla(), "The server's facts are installed");
        // (2) The snapshot holds the server's tags.
        var live = new ArrayList<String>();
        var bossTag = new TreeSet<String>();
        var explodesTag = new TreeSet<String>();
        Registries.ENTITY_TYPE.iterateEntries(TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of("c", "bosses")))
                .forEach(e -> bossTag.add(Registries.ENTITY_TYPE.getId(e.value()).toString()));
        Registries.ENTITY_TYPE.iterateEntries(TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of("kindred", "explodes")))
                .forEach(e -> explodesTag.add(Registries.ENTITY_TYPE.getId(e.value()).toString()));
        for (String id : bossTag) if (!facts.boss(id)) live.add(id + " in #c:bosses, not a boss in the snapshot");
        for (String id : explodesTag) if (!facts.explodes(id)) live.add(id + " in #kindred:explodes, not an exploder in the snapshot");
        if (explodesTag.isEmpty()) live.add("#kindred:explodes is not bound: the mod's own tag was not loaded");
        // (3) Vanilla's written answers against the snapshot, for every vanilla entity type.
        var differences = new ArrayList<String>();
        int vanillaTypes = 0;
        for (var type : Registries.ENTITY_TYPE) {
            String id = Registries.ENTITY_TYPE.getId(type).toString();
            if (!id.startsWith(VanillaIds.NAMESPACE)) continue;
            vanillaTypes++;
            boolean writtenBoss = VanillaIds.bosses().contains(id), writtenExplodes = VanillaIds.exploders().contains(id);
            if (writtenBoss != facts.boss(id)) differences.add(id + " boss written " + writtenBoss + ", installed " + facts.boss(id));
            if (writtenExplodes != facts.explodes(id)) differences.add(id + " explodes written " + writtenExplodes + ", installed " + facts.explodes(id));
        }
        KindredMod.LOGGER.info("F-38g vanilla check: {} vanilla entity types; bosses {} written, {} installed (#c:bosses {}); exploders {} written, {} installed (#kindred:explodes {}); {} differences{}; {} against the tags",
                vanillaTypes, VanillaIds.bosses().size(), facts.bosses().size(), bossTag, VanillaIds.exploders().size(), facts.exploders().size(),
                explodesTag, differences.size(), differences.isEmpty() ? "" : ": " + differences, live.size());
        context.assertTrue(live.isEmpty(), "The snapshot is the server's tags: " + live);
        context.assertTrue(differences.isEmpty(), "Vanilla's written bosses and exploders as installed: " + differences);
        context.complete();
    }
}
