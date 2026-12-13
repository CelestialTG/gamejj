package com.customtab.core;

import java.util.Objects;
import java.util.logging.Logger;

/**
 * Convenience base for modules: tracks lifecycle state without repeating the same bookkeeping
 * in every module. Concrete modules inject their own dependencies (plugin, config, hooks)
 * through their constructors.
 */
public abstract class AbstractModule implements Module {

    private final String id;
    private final String displayName;
    private final Logger logger;

    private volatile ModuleHealth health = ModuleHealth.disabled("not started");

    protected AbstractModule(String id, String displayName, Logger logger) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final String displayName() {
        return displayName;
    }

    @Override
    public final void enable() {
        onEnable();
        health = ModuleHealth.running("ok");
        logger.fine("Module '" + id + "' enabled");
    }

    @Override
    public final void disable() {
        try {
            onDisable();
        } finally {
            health = ModuleHealth.disabled("stopped");
            logger.fine("Module '" + id + "' disabled");
        }
    }

    @Override
    public final ModuleHealth health() {
        ModuleHealth snapshot = health;
        if (snapshot.state() == ModuleHealth.State.RUNNING) {
            return describeRunning();
        }
        return snapshot;
    }

    /** Details shown while the module is running; override to expose counters or settings. */
    protected ModuleHealth describeRunning() {
        return ModuleHealth.running("ok");
    }

    protected final void setHealth(ModuleHealth newHealth) {
        this.health = Objects.requireNonNull(newHealth, "newHealth");
    }

    protected final Logger logger() {
        return logger;
    }

    /** Registers listeners, tasks and state. Runs on the main thread. */
    protected abstract void onEnable();

    /** Cancels tasks and releases resources. Runs on the main thread. */
    protected abstract void onDisable();
}
