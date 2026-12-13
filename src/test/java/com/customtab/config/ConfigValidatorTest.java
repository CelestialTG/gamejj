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
    void placeholderCacheDefaultsToOff() {
        // Off by default: caching is a behaviour change for admins who expect fresh values.
        assertEquals(0, ConfigValidator.parse(Map.of()).update().placeholderCacheMillis());
    }

    @Test
    void placeholderCacheIsReadAndValidated() {
        assertEquals(500, ConfigValidator.parse(
                Map.of("update", Map.of("placeholder-cache-millis", 500)))
                .update().placeholderCacheMillis());
        ConfigException negative = assertThrows(ConfigException.class, () -> ConfigValidator.parse(
                Map.of("update", Map.of("placeholder-cache-millis", -1))));
        assertTrue(negative.getMessage().contains("placeholder-cache-millis"));
        ConfigException wrongType = assertThrows(ConfigException.class, () -> ConfigValidator.parse(
                Map.of("update", Map.of("placeholder-cache-millis", "500"))));
        assertTrue(wrongType.getMessage().contains("placeholder-cache-millis"));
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
    void parsesResourcePackSection() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("config-version", RootConfig.CURRENT_VERSION);
        raw.put("resource-pack", Map.of(
                "enabled", true,
                "hosting", "external",
                "external", Map.of("url", "https://pack.example.com/ct.zip", "sha1", "auto"),
                "delivery", Map.of("required", true, "prompt", false),
                "assets", Map.of("max-glyph-height", 32, "target-scale", 1)));

        RootConfig config = ConfigValidator.parse(raw);

        assertTrue(config.resourcePack().enabled());
        assertEquals("external", config.resourcePack().hosting());
        assertTrue(config.resourcePack().delivery().required());
        assertEquals(32, config.resourcePack().assets().maxGlyphHeight());
        assertEquals(1, config.resourcePack().assets().targetScale());
    }

    @Test
    void rejectsBadHostingAndSha1() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("resource-pack", Map.of(
                "hosting", "carrier-pigeon",
                "external", Map.of("sha1", "not-a-hash")));

        ConfigException e = assertThrows(ConfigException.class, () -> ConfigValidator.parse(raw));
        assertTrue(e.getMessage().contains("hosting"), e.getMessage());
        assertTrue(e.getMessage().contains("sha1"), e.getMessage());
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
