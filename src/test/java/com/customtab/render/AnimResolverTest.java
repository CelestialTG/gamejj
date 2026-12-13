package com.customtab.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;

import org.junit.jupiter.api.Test;

class AnimResolverTest {

    private static PlaceholderResolver.AnimResolver resolver(String frame) {
        Set<String> known = Set.of("moon");
        return new PlaceholderResolver.AnimResolver(known::contains, id -> frame);
    }

    @Test
    void knownAnimationResolvesToTheFrame() {
        assertEquals("<gray>X</gray>", resolver("<gray>X</gray>").resolve("anim_moon", "anim"));
    }

    @Test
    void unknownAnimationStaysAVisiblePlaceholder() {
        assertEquals("%anim_sun%", resolver("x").resolve("anim_sun", "anim"));
    }

    @Test
    void otherPluginsAreNotIntercepted() {
        assertEquals("%anim_moon%", resolver("x").resolve("anim_moon", "papi"));
        assertEquals("%anim_moon%", resolver("x").resolve("anim_moon", null));
    }

    @Test
    void barePrefixIsNotAnAnimation() {
        // Regression: v1 sliced "anim_" before checking the prefix and returned an empty id.
        assertEquals("%anim_%", resolver("x").resolve("anim_", "anim"));
    }

    @Test
    void nonAnimationNamesPassThrough() {
        assertEquals("%player_name%", resolver("x").resolve("player_name", null));
    }
}
