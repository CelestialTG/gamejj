package com.customtab.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class TabConfigValidatorTest {

    private static Map<String, Object> section(boolean enabled, List<String> lines) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("enabled", enabled);
        map.put("lines", lines);
        return map;
    }

    private static Map<String, Object> group(int priority, String permission) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("priority", priority);
        if (permission != null) {
            map.put("permission", permission);
        }
        map.put("prefix", "[P] ");
        return map;
    }

    @Test
    void parsesHeaderFooterAndGroups() {
        Map<String, Object> groups = new LinkedHashMap<>();
        groups.put("owner", group(100, "rank.owner"));
        groups.put("player", group(10, null));

        TabConfigValidator.TabConfig config = TabConfigValidator.parse(
                section(true, List.of("<gradient:#55AAFF:#AA55FF>MOON</gradient>", "Hi, %player_name%")),
                section(false, List.of("bye")),
                groups);

        assertTrue(config.header().enabled());
        assertEquals(2, config.header().lines().size());
        assertEquals(false, config.footer().enabled());
        assertEquals(2, config.groups().size());
        assertEquals("rank.owner", config.groups().get("owner").permission());
    }

    @Test
    void reportsInvalidLineIndexes() {
        Map<String, Object> header = section(true, List.of("ok", "%bad-name%", 42));

        ConfigException e = assertThrows(ConfigException.class, () -> TabConfigValidator.parse(
                header, section(true, List.of()), Map.of()));

        assertTrue(e.getMessage().contains("header.lines[1]"), e.getMessage());
        assertTrue(e.getMessage().contains("header.lines[2]"), e.getMessage());
    }

    @Test
    void rejectsSecondDefaultGroup() {
        Map<String, Object> groups = new LinkedHashMap<>();
        groups.put("player", group(10, null));
        groups.put("guest", group(5, null));

        ConfigException e = assertThrows(ConfigException.class, () -> TabConfigValidator.parse(
                section(true, List.of()), section(true, List.of()), groups));

        assertTrue(e.getMessage().contains("only one default group"), e.getMessage());
    }

    @Test
    void rejectsGroupWithoutPriority() {
        Map<String, Object> group = new LinkedHashMap<>();
        group.put("prefix", "[P] ");
        Map<String, Object> groups = new LinkedHashMap<>();
        groups.put("broken", group);

        ConfigException e = assertThrows(ConfigException.class, () -> TabConfigValidator.parse(
                section(true, List.of()), section(true, List.of()), groups));

        assertTrue(e.getMessage().contains("groups.broken.priority"), e.getMessage());
    }

    @Test
    void collectsEveryProblemAtOnce() {
        Map<String, Object> groups = new LinkedHashMap<>();
        groups.put("a", group(1, null));
        groups.put("b", group(2, null));
        groups.put("c", Map.of("prefix", "[X] "));

        ConfigException e = assertThrows(ConfigException.class, () -> TabConfigValidator.parse(
                section("yes", List.of()), section(true, "not-a-list"), groups));

        String message = e.getMessage();
        assertTrue(message.contains("header.enabled"), message);
        assertTrue(message.contains("footer.lines"), message);
        assertTrue(message.contains("only one default group"), message);
        assertTrue(message.contains("groups.c.priority"), message);
    }
}
