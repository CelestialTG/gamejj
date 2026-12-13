package com.customtab.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

class LineTemplateTest {

    @Test
    void plainTextIsOnePart() {
        LineTemplate line = LineTemplate.compile("<gradient:#55AAFF:#AA55FF>MOON</gradient>");

        assertEquals(1, line.parts().size());
        assertEquals("<gradient:#55AAFF:#AA55FF>MOON</gradient>", line.source());
    }

    @Test
    void splitsPlaceholdersAndText() {
        LineTemplate line = LineTemplate.compile("Welcome, %player_name%!");

        assertEquals(List.of("player_name"), line.placeholders());
        assertEquals(3, line.parts().size());
        assertEquals(new Part.Text("Welcome, "), line.parts().get(0));
        assertEquals(new Part.Placeholder("player_name", null), line.parts().get(1));
        assertEquals(new Part.Text("!"), line.parts().get(2));
    }

    @Test
    void detectsImageTags() {
        LineTemplate line = LineTemplate.compile("<image:logo>");

        assertEquals(List.of("logo"), line.images());
        assertEquals(new Part.Image("logo"), line.parts().get(0));
    }

    @Test
    void builtInNamesHaveNoPluginPrefix() {
        LineTemplate line = LineTemplate.compile("%server_online% %player_world% %player_name%");

        org.junit.jupiter.api.Assertions.assertTrue(line.parts().stream()
                .filter(Part.Placeholder.class::isInstance)
                .map(Part.Placeholder.class::cast)
                .allMatch(p -> p.plugin() == null), "built-ins must stay built-in");
    }

    @Test
    void knownPluginPrefixIsExternal() {
        LineTemplate line = LineTemplate.compile("%papi_balance% %vault_money%");

        java.util.List<Part.Placeholder> placeholders = line.parts().stream()
                .filter(Part.Placeholder.class::isInstance)
                .map(Part.Placeholder.class::cast)
                .toList();
        assertEquals("papi", placeholders.get(0).plugin());
        assertEquals("vault", placeholders.get(1).plugin());
    }

    @Test
    void blankLineIsBlank() {
        assertTrueBlank(LineTemplate.compile(""));
        assertTrueBlank(LineTemplate.compile("   "));
        assertFalse(LineTemplate.compile("%player_name%").isBlank());
    }

    private static void assertTrueBlank(LineTemplate line) {
        org.junit.jupiter.api.Assertions.assertTrue(line.isBlank(), "expected blank: " + line);
    }

    @Test
    void animationColonFormIsNormalised() {
        LineTemplate colon = LineTemplate.compile("%anim:moon%");
        LineTemplate underscore = LineTemplate.compile("%anim_moon%");

        assertEquals(List.of("anim_moon"), colon.placeholders());
        assertEquals(List.of("anim_moon"), underscore.placeholders());
        assertEquals(new Part.Placeholder("anim_moon", "anim", true), colon.parts().get(0));
    }

    @Test
    void dashesAreAllowedInIds() {
        // The shipped example is `server-name`: an id must be addressable in both forms.
        assertEquals(List.of("anim_server-name"), LineTemplate.compile("%anim:server-name%").placeholders());
        assertEquals(List.of("anim_server-name"), LineTemplate.compile("%anim_server-name%").placeholders());
        assertEquals(List.of("server-name"), LineTemplate.compile("<anim:server-name>").animations());
    }

    @Test
    void aPlaceholderCannotEndWithADash() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> LineTemplate.compile("%anim_server-%"));
    }

    @Test
    void animationTagFormIsParsed() {
        LineTemplate line = LineTemplate.compile("<anim:moon>");

        assertEquals(List.of("moon"), line.animations());
        assertEquals(new Part.Anim("moon"), line.parts().get(0));
    }

    @Test
    void animationPlaceholdersAreMarkupButOthersAreNot() {
        LineTemplate line = LineTemplate.compile("%anim_moon% %player_name%");

        java.util.List<Part.Placeholder> placeholders = line.parts().stream()
                .filter(Part.Placeholder.class::isInstance)
                .map(Part.Placeholder.class::cast)
                .toList();
        org.junit.jupiter.api.Assertions.assertTrue(placeholders.get(0).markup(), "animations are markup");
        org.junit.jupiter.api.Assertions.assertFalse(placeholders.get(1).markup(), "player text is escaped");
    }

    @Test
    void invalidPlaceholderFails() {
        // A dash between alphanumerics is a legal id, so the failing example is a space.
        assertThrows(IllegalArgumentException.class, () -> LineTemplate.compile("%bad name%"));
        assertThrows(IllegalArgumentException.class, () -> LineTemplate.compile("%bad!%"));
    }

    @Test
    void dashedPlaceholderIsALegalId() {
        LineTemplate line = LineTemplate.compile("%player-nick%");

        assertEquals(List.of("player-nick"), line.placeholders());
        Part.Placeholder placeholder = (Part.Placeholder) line.parts().get(0);
        assertNull(placeholder.plugin(), "a dash does not make a placeholder external");
        assertFalse(placeholder.markup(), "an unknown dashed id is escaped like any other value");
    }
}
