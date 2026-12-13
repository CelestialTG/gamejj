package com.customtab.core;

import java.util.Objects;

/**
 * Immutable health snapshot of a module, shown by {@code /customtab diagnose}.
 *
 * @param state  current lifecycle state
 * @param detail short human-readable note (detail line, never null)
 */
public record ModuleHealth(State state, String detail) {

    public enum State {
        /** Registered and running. */
        RUNNING,
        /** Registered but disabled by configuration or dependency. */
        DISABLED,
        /** Registered but failed to start; others keep running. */
        FAILED
    }

    public ModuleHealth {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(detail, "detail");
    }

    public static ModuleHealth running(String detail) {
        return new ModuleHealth(State.RUNNING, detail);
    }

    public static ModuleHealth disabled(String detail) {
        return new ModuleHealth(State.DISABLED, detail);
    }

    public static ModuleHealth failed(String detail) {
        return new ModuleHealth(State.FAILED, detail);
    }

    public boolean isHealthy() {
        return state != State.FAILED;
    }
}
