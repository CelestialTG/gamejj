package com.customtab.preset;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.core.AbstractModule;
import com.customtab.core.ModuleHealth;

/**
 * Stage 3 module: bundled presets.
 *
 * <p>Applying a preset reads jar resources, validates them and writes files, so it runs on a worker
 * thread. The callback is invoked on that worker; the command layer hops back to the main thread
 * before messaging the sender.
 */
public final class PresetModule extends AbstractModule {

    private final JavaPlugin plugin;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "CustomTAB-preset");
        thread.setDaemon(true);
        return thread;
    });
    private volatile PresetService service;
    private volatile String lastApplied;

    public PresetModule(JavaPlugin plugin) {
        super("presets", "Preset Library", Objects.requireNonNull(plugin, "plugin").getLogger());
        this.plugin = plugin;
    }

    @Override
    protected void onEnable() {
        service = new PresetService(plugin);
    }

    @Override
    protected void onDisable() {
        worker.shutdown();
        try {
            if (!worker.awaitTermination(5, TimeUnit.SECONDS)) {
                worker.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            worker.shutdownNow();
        }
        service = null;
    }

    @Override
    protected ModuleHealth describeRunning() {
        PresetService current = service;
        if (current == null) {
            return ModuleHealth.disabled("not started");
        }
        return ModuleHealth.running("presets=" + current.bundled().size()
                + (lastApplied == null ? "" : ", last=" + lastApplied));
    }

    public PresetService service() {
        return service;
    }

    /** Lists backup folders, newest first. Blocking IO: call from a worker or accept the cost. */
    public java.util.List<String> backups() {
        PresetService current = service;
        return current == null ? java.util.List.of() : current.backups();
    }

    /** Restores a backup on the worker; the callback runs on the same worker thread. */
    public void restoreAsync(String backup, Consumer<PresetApplyResult> callback) {
        PresetService current = service;
        if (current == null) {
            callback.accept(PresetApplyResult.failure(backup, "module is not running"));
            return;
        }
        try {
            worker.execute(() -> callback.accept(current.restore(backup)));
        } catch (RejectedExecutionException e) {
            callback.accept(PresetApplyResult.failure(backup, "worker is shut down"));
        }
    }

    /** Applies a preset on the worker; the callback runs on the same worker thread. */
    public void applyAsync(String name, Consumer<PresetApplyResult> callback) {
        PresetService current = service;
        if (current == null) {
            callback.accept(PresetApplyResult.failure(name, "module is not running"));
            return;
        }
        try {
            worker.execute(() -> {
                PresetApplyResult result = current.apply(name);
                if (result.ok()) {
                    lastApplied = name;
                }
                callback.accept(result);
            });
        } catch (RejectedExecutionException e) {
            callback.accept(PresetApplyResult.failure(name, "worker is shut down"));
        }
    }
}
