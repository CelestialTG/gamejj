package com.customtab.preset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * PresetService depends on the plugin only for jar resources; the structural validation it performs
 * is exercised here through {@link PresetDefinitionTest}, while this test covers the result model.
 */
class PresetServiceTest {

    @TempDir
    Path data;

    @Test
    void failureResultIsNotOk() {
        PresetApplyResult result = PresetApplyResult.failure("smp", "boom");

        assertFalse(result.ok());
        assertEquals("smp", result.name());
        assertTrue(result.applied().isEmpty());
    }

    @Test
    void successResultCarriesBackup() {
        PresetApplyResult result = new PresetApplyResult("smp", List.of("tab/header.yml"),
                data.toString(), null);

        assertTrue(result.ok());
        assertEquals(1, result.applied().size());
        assertNotNull(result.backupDir());
    }

    @Test
    void presetRejectsEmptyFileMap() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Preset("x", "d", java.util.Map.of()));
    }

    @Test
    void bundledPresetsExistInResources() throws Exception {
        // The six presets promised by the roadmap must be shipped with the jar.
        for (String name : List.of("smp", "anarchy", "survival", "rpg", "skyblock", "minigames")) {
            Path file = Path.of("src/main/resources/presets", name, "tab", "header.yml");
            assertTrue(Files.exists(file), "missing preset header: " + file);
        }
    }
}
