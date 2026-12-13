package com.customtab.preset;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A named bundle of configuration files that can be applied in one command.
 *
 * <p>A preset never edits files in place: applying it validates every file first, backs up the
 * current ones, and only then replaces them. An invalid preset changes nothing.
 *
 * @param name        preset id, e.g. {@code smp}
 * @param description one-line human description
 * @param files       resource path inside the jar -> target path relative to the plugin folder
 */
public record Preset(String name, String description, Map<String, String> files) {

    public Preset {
        Objects.requireNonNull(name, "name");
        description = description == null ? "" : description;
        files = Map.copyOf(files);
        if (files.isEmpty()) {
            throw new IllegalArgumentException("preset '" + name + "' has no files");
        }
    }

    public List<String> targets() {
        return List.copyOf(files.values());
    }
}
