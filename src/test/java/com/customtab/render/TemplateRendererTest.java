package com.customtab.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class TemplateRendererTest {

    private static final PlaceholderResolver VALUES = new PlaceholderResolver.MapResolver(Map.of(
            "player_name", "Steve",
            "server_online", "12"));

    /** Test escaper: keeps values as-is, so assertions focus on the splicing logic. */
    private static String identity(String value) {
        return value;
    }

    @Test
    void replacesBuiltIns() {
        String output = TemplateRenderer.renderLine(
                LineTemplate.compile("Welcome, %player_name%!"), VALUES, TemplateRendererTest::identity,
                name -> "[image:" + name + "]");

        assertEquals("Welcome, Steve!", output);
    }

    @Test
    void unknownPlaceholderStaysVisible() {
        String output = TemplateRenderer.renderLine(
                LineTemplate.compile("Ping: %player_ping% ms"), VALUES, TemplateRendererTest::identity,
                name -> "");

        assertEquals("Ping: %player_ping% ms", output);
    }

    @Test
    void imageFallsBackToText() {
        String output = TemplateRenderer.renderLine(
                LineTemplate.compile("<image:logo>"), VALUES, TemplateRendererTest::identity,
                name -> "[image:" + name + "]");

        assertEquals("[image:logo]", output);
    }

    @Test
    void joinsLinesWithNewlines() {
        List<LineTemplate> lines = List.of(
                LineTemplate.compile("one"),
                LineTemplate.compile(""),
                LineTemplate.compile("two"));

        String output = TemplateRenderer.render(lines, VALUES, TemplateRendererTest::identity, name -> "");

        assertEquals("one\n\ntwo", output);
    }

    @Test
    void escapesValuesAgainstMarkupInjection() {
        PlaceholderResolver hostile = new PlaceholderResolver.MapResolver(
                Map.of("player_name", "<red>evil</red>"));
        String output = TemplateRenderer.renderLine(
                LineTemplate.compile("%player_name%"), hostile, Escapes::escapeMarkup, name -> "");

        // Backslash-escaped tags render as literal text instead of becoming markup.
        assertEquals("\\<red>evil\\</red>", output);
    }

    @Test
    void animationMarkupIsNotEscaped() {
        String frame = "<gray>" + new String(Character.toChars(0x25D0)) + "</gray>";
        PlaceholderResolver animations = new PlaceholderResolver.MapResolver(Map.of("anim_moon", frame));

        String output = TemplateRenderer.renderLine(
                LineTemplate.compile("%anim:moon%"), animations, Escapes::escapeMarkup, name -> "");

        assertEquals(frame, output, "markup placeholders must reach the parser intact");
    }

    @Test
    void animTagRendersTheFrame() {
        PlaceholderResolver animations = new PlaceholderResolver.MapResolver(
                Map.of("anim_moon", "<gray>X</gray>"));

        String output = TemplateRenderer.renderLine(
                LineTemplate.compile("<anim:moon>"), animations, Escapes::escapeMarkup, name -> "");

        assertEquals("<gray>X</gray>", output);
    }

    @Test
    void unknownAnimTagStaysVisible() {
        String output = TemplateRenderer.renderLine(
                LineTemplate.compile("<anim:missing>"), VALUES, Escapes::escapeMarkup, name -> "");

        assertEquals("\\<anim:missing>", output, "the typo must be visible, not silent");
    }

    @Test
    void keepsMarkersIntactAroundValues() {
        String output = TemplateRenderer.renderLine(
                LineTemplate.compile("A %server_online% B"), VALUES, TemplateRendererTest::identity, name -> "");

        assertEquals("A 12 B", output);
    }

    @Test
    void manyPlaceholdersInOneLineAllResolve() {
        // The marker used to be one char per slot: past 8191 placeholders it wrapped and produced
        // wrong values. Four hex digits remove that ceiling entirely.
        StringBuilder template = new StringBuilder();
        StringBuilder expected = new StringBuilder();
        for (int i = 0; i < 9000; i++) {
            template.append("%player_name%");
            expected.append("Steve");
        }

        String output = TemplateRenderer.renderLine(LineTemplate.compile(template.toString()),
                VALUES, TemplateRendererTest::identity, name -> "x");

        assertEquals(expected.toString(), output);
    }

    @Test
    void valueContainingMarkerCharactersStaysLiteral() {
        // A player name is user text: it must never be read back as a slot marker.
        String evil = new String(Character.toChars(0xF150)) + "zz12"
                + new String(Character.toChars(0xF151));
        PlaceholderResolver values = new PlaceholderResolver.MapResolver(Map.of("player_name", evil));

        String output = TemplateRenderer.renderLine(LineTemplate.compile("%player_name%"),
                values, TemplateRendererTest::identity, name -> "x");

        assertEquals(evil, output);
    }

    @Test
    void highSlotNumbersAreNotTruncated() {
        PlaceholderResolver values = (raw, plugin) -> "42";

        String output = TemplateRenderer.renderLine(LineTemplate.compile("%server_online%"),
                values, TemplateRendererTest::identity, name -> "x");

        assertEquals("42", output);
    }
}
