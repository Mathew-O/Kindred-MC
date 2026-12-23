package dev.kindred.fabric;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The beds it set down for a night, in the player's memory file (F-25c6k8, part b): kept across a restart, absent in older files. */
class NightBedsFileTest {
    @TempDir Path folder;

    @Test void keptAndReadBackAndAnOlderFileHasNone() throws Exception {
        UUID id = UUID.randomUUID(), old = UUID.randomUUID();
        var memory = new PlayerMemoryStore.Memory();
        memory.player = "Leaver";
        memory.nightBeds.add(new PlayerMemoryStore.NightBed("minecraft:overworld", 124, 31, 2, "minecraft:white_bed"));
        try (var store = new PlayerMemoryStore(folder)) {
            store.save(id, memory);
            store.closeAsync().get();
        }
        Path file;
        try (var files = Files.walk(folder)) { file = files.filter(p -> p.getFileName().toString().equals(id + ".json")).findFirst().orElseThrow(); }
        Files.writeString(file.resolveSibling(old + ".json"), "{\"player\":\"Old\",\"flights\":[],\"pinned\":false}");
        try (var store = new PlayerMemoryStore(folder)) {
            assertEquals(List.of(new PlayerMemoryStore.NightBed("minecraft:overworld", 124, 31, 2, "minecraft:white_bed")), store.load(id, "Leaver").get().nightBeds);
            assertTrue(store.load(old, "Old").get().nightBeds.isEmpty());
        }
    }
}
