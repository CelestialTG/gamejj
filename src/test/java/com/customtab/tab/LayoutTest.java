package com.customtab.tab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.customtab.config.ConfigException;
import com.customtab.config.TabConfigValidator.Section;

class LayoutTest {

    private static final Section GLOBAL = new Section(true, List.of());

    private static Section section(String line) {
        return new Section(true, List.of(com.customtab.render.LineTemplate.compile(line)));
    }

    @Test
    void exactWorldWins() {
        Layout layout = new Layout(Map.of("lobby", new Layout.WorldOverride(
                java.util.Optional.of(section("LOB")), java.util.Optional.empty())), true);

        assertEquals("LOB", layout.headerFor("lobby", GLOBAL).lines().get(0).source());
    }

    @Test
    void fallbackAppliesToOtherWorlds() {
        Layout layout = new Layout(Map.of("*", new Layout.WorldOverride(
                java.util.Optional.empty(), java.util.Optional.of(section("ALL")))), true);

        assertEquals("ALL", layout.footerFor("nether", GLOBAL).lines().get(0).source());
        assertEquals("ALL", layout.footerFor("any-world-at-all", GLOBAL).lines().get(0).source());
    }

    @Test
    void globalSectionIsUsedWhenNothingMatches() {
        Layout layout = Layout.empty();

        assertEquals(GLOBAL, layout.headerFor("world", GLOBAL));
        assertEquals(GLOBAL, layout.footerFor("world", GLOBAL));
        assertFalse(layout.hasWorldRules());
    }

    @Test
    void exactWorldWithoutHeaderFallsThroughToTheWildcard() {
        Layout layout = new Layout(Map.of(
                "lobby", new Layout.WorldOverride(java.util.Optional.empty(),
                        java.util.Optional.of(section("LOBBY-FOOTER"))),
                "*", new Layout.WorldOverride(java.util.Optional.of(section("WILD")),
                        java.util.Optional.empty())), true);

        assertEquals("WILD", layout.headerFor("lobby", GLOBAL).lines().get(0).source(),
                "a world that overrides only the footer still gets the wildcard header");
        assertEquals("LOBBY-FOOTER", layout.footerFor("lobby", GLOBAL).lines().get(0).source());
    }

    @Test
    void worldNamesAreCaseSensitive() {
        Layout layout = new Layout(Map.of("Lobby", new Layout.WorldOverride(
                java.util.Optional.of(section("UPPER")), java.util.Optional.empty())), true);

        assertEquals(GLOBAL, layout.headerFor("lobby", GLOBAL));
    }

    @Test
    void parserReadsSortingAndWorlds() {
        Layout layout = LayoutParser.parse(Map.of(
                "sorting", false,
                "worlds", Map.of("lobby", Map.of("header", Map.of(
                        "enabled", true,
                        "lines", List.of("hi"))))));

        assertFalse(layout.sorting());
        assertTrue(layout.hasWorldRules());
        assertEquals(1, layout.headerFor("lobby", GLOBAL).lines().size());
    }

    @Test
    void parserRejectsWorldWithoutSections() {
        ConfigException e = assertThrows(ConfigException.class,
                () -> LayoutParser.parse(Map.of("worlds", Map.of("lobbu", Map.of()))));

        assertTrue(e.getMessage().contains("neither header nor footer"), e.getMessage());
        assertTrue(e.getMessage().contains("lobbu"), e.getMessage());
    }

    @Test
    void parserReportsBadLinesWithTheirWorld() {
        ConfigException e = assertThrows(ConfigException.class,
                () -> LayoutParser.parse(Map.of("worlds", Map.of("lobby", Map.of("header",
                        Map.of("lines", List.of("%bad name%")))))));

        assertTrue(e.getMessage().contains("layout.worlds.lobby.header"), e.getMessage());
    }

    @Test
    void parserRejectsWrongSortingType() {
        ConfigException e = assertThrows(ConfigException.class,
                () -> LayoutParser.parse(Map.of("sorting", "yes")));

        assertTrue(e.getMessage().contains("layout.sorting"), e.getMessage());
    }
}
