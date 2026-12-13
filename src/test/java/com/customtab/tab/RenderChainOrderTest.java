package com.customtab.tab;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.customtab.render.PlaceholderResolver;

/**
 * Regression for the chain order: the animation resolver must be consulted before the PAPI hook,
 * otherwise an animation id is handed to an external expansion and renders as literal text.
 */
class RenderChainOrderTest {

    @Test
    void animationWinsOverAnExternalHook() {
        PlaceholderResolver animations = new PlaceholderResolver.AnimResolver(
                Set.of("moon")::contains, id -> "<gray>X</gray>");
        PlaceholderResolver external = new PlaceholderResolver.MapResolver(Map.of("anim_moon", "WRONG"));

        PlaceholderResolver chain = new PlaceholderResolver.Chain(List.of(animations, external));

        assertEquals("<gray>X</gray>", chain.resolve("anim_moon", "anim"));
    }

    @Test
    void animationsWithoutTheModuleLeaveAPlaceholder() {
        // The default supplier used before the animation module is wired: everything passes through.
        PlaceholderResolver none = (raw, plugin) -> "%" + raw + "%";
        PlaceholderResolver values = new PlaceholderResolver.MapResolver(Map.of("player_name", "Steve"));

        PlaceholderResolver chain = new PlaceholderResolver.Chain(
                List.of(none, values, (raw, plugin) -> "%" + raw + "%"));

        assertEquals("Steve", chain.resolve("player_name", null));
        assertEquals("%anim_moon%", chain.resolve("anim_moon", "anim"));
    }
}
