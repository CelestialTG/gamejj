package com.customtab.tab;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.customtab.config.TabConfigValidator;
import com.customtab.config.TabConfigValidator.Section;

/**
 * Per-world rules for the TAB list, from {@code tab/layout.yml}.
 *
 * <p>Why a separate file: the header/footer of a lobby and a survival world differ, and forcing an
 * operator to duplicate the whole configuration per world is how TAB setups become unmaintainable.
 * A world entry overrides only the section it declares.
 *
 * <p>Matching order: exact world name, then {@code "*"} (the fallback), then the global sections.
 * World names are case-sensitive, as they are in the server directory.
 *
 * @param worlds        world name -> overrides; {@code "*"} applies to every world without its own entry
 * @param enableSorting whether group priority is applied to the player-list order
 */
public record Layout(Map<String, WorldOverride> worlds, boolean enableSorting) {

    public Layout {
        worlds = Map.copyOf(worlds);
    }

    public static Layout empty() {
        return new Layout(Map.of(), true);
    }

    /** Overrides declared for one world; empty entry means "nothing overridden". */
    public record WorldOverride(Optional<Section> header,
                                Optional<Section> footer) {

        public WorldOverride {
            Objects.requireNonNull(header, "header");
            Objects.requireNonNull(footer, "footer");
        }

        public static WorldOverride none() {
            return new WorldOverride(Optional.empty(), Optional.empty());
        }

        public boolean isEmpty() {
            return header.isEmpty() && footer.isEmpty();
        }
    }

    /**
     * Resolves the header for a world: exact match first, then the {@code "*"} entry, then the
     * global section.
     */
    public Section headerFor(String worldName, Section global) {
        return sectionFor(worldName, true).orElse(global);
    }

    /** Same as {@link #headerFor(String, TabConfigValidator.Section)} for the footer. */
    public Section footerFor(String worldName, Section global) {
        return sectionFor(worldName, false).orElse(global);
    }

    private Optional<Section> sectionFor(String worldName, boolean header) {
        WorldOverride exact = worlds.get(worldName);
        if (exact != null) {
            Optional<Section> section = header ? exact.header() : exact.footer();
            if (section.isPresent()) {
                return section;
            }
        }
        WorldOverride fallback = worlds.get("*");
        if (fallback != null) {
            return header ? fallback.header() : fallback.footer();
        }
        return Optional.empty();
    }

    /** True when any world-specific rule exists, for diagnostics. */
    public boolean hasWorldRules() {
        return !worlds.isEmpty();
    }

    /** Short alias for {@link #enableSorting()}, used where the word order reads better. */
    public boolean sorting() {
        return enableSorting;
    }
}
