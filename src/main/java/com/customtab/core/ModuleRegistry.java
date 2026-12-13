package com.customtab.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Registers modules, enables them in registration order and disables them in reverse order.
 *
 * <p>Failure isolation: if a module throws in {@link Module#enable}, it is marked
 * {@link ModuleHealth.State#FAILED} and the remaining modules still start. The same applies to
 * {@link Module#disable}: one broken module must never prevent the plugin from shutting down.
 *
 * <p>This class has no Bukkit dependency: modules receive their dependencies through their
 * constructors, which keeps the registry directly unit-testable.
 */
public final class ModuleRegistry {

    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final Map<String, ModuleHealth> health = new LinkedHashMap<>();
    private final Logger logger;

    public ModuleRegistry(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Registers a module. Duplicate ids are rejected to catch copy-paste mistakes early.
     *
     * @throws IllegalArgumentException if a module with the same {@link Module#id()} exists
     */
    public void register(Module module) {
        Objects.requireNonNull(module, "module");
        String id = normalize(module.id());
        if (modules.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate module id: " + id);
        }
        modules.put(id, module);
        health.put(id, ModuleHealth.disabled("registered, not started"));
    }

    /**
     * Enables every module whose id passes {@code enabled}. Filtered-out modules stay
     * {@link ModuleHealth.State#DISABLED}; failing modules become {@link ModuleHealth.State#FAILED}.
     */
    public void enableAll(Predicate<String> enabled) {
        Objects.requireNonNull(enabled, "enabled");
        for (Map.Entry<String, Module> entry : modules.entrySet()) {
            String id = entry.getKey();
            Module module = entry.getValue();
            if (!enabled.test(id)) {
                health.put(id, ModuleHealth.disabled("disabled by configuration"));
                continue;
            }
            try {
                module.enable();
                health.put(id, ModuleHealth.running("ok"));
            } catch (RuntimeException e) {
                health.put(id, ModuleHealth.failed(e.getClass().getSimpleName() + ": " + e.getMessage()));
                logger.severe("Module '" + id + "' failed to enable: " + e);
            }
        }
    }

    /** Disables started modules in reverse order, isolating failures. */
    public void disableAll() {
        List<String> ids = new ArrayList<>(modules.keySet());
        Collections.reverse(ids);
        for (String id : ids) {
            ModuleHealth current = health.getOrDefault(id, ModuleHealth.disabled("unknown"));
            if (current.state() != ModuleHealth.State.RUNNING) {
                continue;
            }
            try {
                modules.get(id).disable();
            } catch (RuntimeException e) {
                logger.warning("Module '" + id + "' failed to disable: " + e);
            } finally {
                health.put(id, ModuleHealth.disabled("stopped"));
            }
        }
    }

    public Collection<Module> modules() {
        return Collections.unmodifiableCollection(modules.values());
    }

    public List<String> ids() {
        return List.copyOf(modules.keySet());
    }

    public Optional<Module> find(String id) {
        return Optional.ofNullable(modules.get(normalize(id)));
    }

    /**
     * Health of one module. Failed and stopped states are recorded by the registry and win over
     * the module's own view; running modules report their live details.
     */
    public ModuleHealth healthOf(String id) {
        String key = normalize(id);
        Module module = modules.get(key);
        if (module == null) {
            return ModuleHealth.disabled("not registered");
        }
        ModuleHealth recorded = health.getOrDefault(key, ModuleHealth.disabled("unknown"));
        if (recorded.state() == ModuleHealth.State.FAILED) {
            return recorded; // a failed module must never look healthy again
        }
        if (recorded.state() == ModuleHealth.State.DISABLED) {
            return recorded;
        }
        try {
            return module.health();
        } catch (RuntimeException e) {
            return ModuleHealth.failed(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    public Map<String, ModuleHealth> healthSnapshot() {
        Map<String, ModuleHealth> snapshot = new LinkedHashMap<>();
        for (String id : modules.keySet()) {
            snapshot.put(id, healthOf(id));
        }
        return Collections.unmodifiableMap(snapshot);
    }

    /** True when every module is healthy (running or intentionally disabled). */
    public boolean allHealthy() {
        return healthSnapshot().values().stream().allMatch(ModuleHealth::isHealthy);
    }

    private static String normalize(String id) {
        return id == null ? "" : id.trim().toLowerCase();
    }
}
