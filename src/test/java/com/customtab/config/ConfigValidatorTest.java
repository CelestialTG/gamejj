package com.customtab.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ConfigValidatorTest {

    @Test
    void emptyConfigYieldsDefaults() {
        RootConfig config = ConfigValidator.parse(Map.of());

        assertEquals(RootConfig.CURRENT_VERSION, config.configVersion());
        assertEquals(20, config.update().intervalTicks());
        assertTrue(config.isModuleEnabled("tab"));
        assertTrue(config.isModuleEnabled("unknown-module"));
    }

    @Test
    void parsesModulesAndInterval() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("config-version", 1);
        raw.put("modules", Map.of("tab", false, "image", true));
        raw.put("update", Map.of("interval-ticks", 40));
        raw.put("diagnostics", Map.of("log-validation", false));

        RootConfig config = ConfigValidator.parse(raw);

        assertEquals(false, config.isModuleEnabled("tab"));
        assertEquals(true, config.isModuleEnabled("image"));
        assertEquals(40, config.update().intervalTicks());
        assertEquals(false, config.diagnostics().logValidation());
    }

    @Test
    void rejectsNonBooleanModuleToggleWithPath() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("modules", Map.of("tab", "yes"));

        ConfigException e = assertThrows(ConfigException.class, () -> ConfigValidator.parse(raw));
        assertTrue(e.getMessage().contains("modules.tab"));
    }

    @Test
    void rejectsInvalidInterval() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("update", Map.of("interval-ticks", 0));

        ConfigException e = assertThrows(ConfigException.class, () -> ConfigValidator.parse(raw));
        assertTrue(e.getMessage().contains("interval-ticks"));
    }

    @Test
    void rejectsNewerConfigVersion() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("config-version", RootConfig.CURRENT_VERSION + 1);

        ConfigException e = assertThrows(ConfigException.class, () -> ConfigValidator.parse(raw));
        assertTrue(e.getMessage().contains("newer than this build"));
    }

    @Test
    void rejectsSectionThatIsNotAMap() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("update", "fast");

        ConfigException e = assertThrows(ConfigException.class, () -> ConfigValidator.parse(raw));
        assertTrue(e.getMessage().contains("update"));
    }
}
