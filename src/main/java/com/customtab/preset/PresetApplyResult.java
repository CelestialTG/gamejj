package com.customtab.preset;

import java.util.List;

/**
 * Outcome of applying a preset.
 *
 * @param name       preset name
 * @param applied    target files that were replaced
 * @param backupDir  folder holding the previous versions, or {@code null} when nothing was backed up
 * @param error      problem description, or {@code null} on success
 */
public record PresetApplyResult(String name, List<String> applied, String backupDir, String error) {

    public PresetApplyResult {
        applied = List.copyOf(applied);
    }

    public static PresetApplyResult failure(String name, String error) {
        return new PresetApplyResult(name, List.of(), null, error);
    }

    public boolean ok() {
        return error == null;
    }
}
