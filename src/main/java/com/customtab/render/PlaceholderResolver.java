package com.customtab.render;

import java.util.List;
import java.util.Map;

/**
 * Supplies values for placeholders while a template is rendered.
 *
 * <p>Implementations must be pure with respect to the render: rendering the same line twice with
 * the same context must produce the same output, otherwise diff-based sending degrades.
 * Unknown placeholders must resolve to the placeholder text itself so configs stay debuggable.
 */
public interface PlaceholderResolver {

    /**
     * @param raw    placeholder body, e.g. {@code player_name} or {@code vault_balance}
     * @param plugin plugin prefix for external placeholders ({@code vault}), otherwise {@code null}
     * @return replacement text, never null
     */
    String resolve(String raw, String plugin);

    /** Built-in values available to every template. */
    final class MapResolver implements PlaceholderResolver {

        private final Map<String, String> values;

        public MapResolver(Map<String, String> values) {
            this.values = Map.copyOf(values);
        }

        @Override
        public String resolve(String raw, String plugin) {
            return values.getOrDefault(raw, "%" + raw + "%");
        }

        public static MapResolver empty() {
            return new MapResolver(Map.of());
        }
    }

    /**
     * Built-in {@code %anim:id%} support.
     *
     * <p>Animations are computed once per tick and cached, so this resolver stays cheap even when
     * the same template is rendered for many players. An unknown animation renders as literal text
     * so a typo is visible to the admin instead of silently disappearing.
     */
    final class AnimResolver implements PlaceholderResolver {

        private final java.util.function.Function<String, String> frameFor;
        private final java.util.function.Predicate<String> known;

        public AnimResolver(java.util.function.Predicate<String> known,
                            java.util.function.Function<String, String> frameFor) {
            this.known = java.util.Objects.requireNonNull(known, "known");
            this.frameFor = java.util.Objects.requireNonNull(frameFor, "frameFor");
        }

        @Override
        public String resolve(String raw, String plugin) {
            String prefix = "anim_";
            if (!"anim".equals(plugin) || !raw.startsWith(prefix) || raw.length() == prefix.length()) {
                return "%" + raw + "%";
            }
            String id = raw.substring(prefix.length());
            return known.test(id) ? frameFor.apply(id) : "%" + raw + "%";
        }
    }

    /** Resolver that answers a fixed set of names and defers everything else to a fallback. */
    record Chain(List<PlaceholderResolver> resolvers) implements PlaceholderResolver {

        public Chain {
            resolvers = List.copyOf(resolvers);
        }

        @Override
        public String resolve(String raw, String plugin) {
            for (PlaceholderResolver resolver : resolvers) {
                String value = resolver.resolve(raw, plugin);
                if (!value.equals("%" + raw + "%")) {
                    return value;
                }
            }
            return "%" + raw + "%";
        }
    }
}
