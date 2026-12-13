package com.customtab.pack;

import java.nio.file.Path;
import java.util.Objects;

import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.core.AbstractModule;
import com.customtab.core.ModuleHealth;
import com.customtab.image.AssetBudget;
import com.customtab.image.GlyphRenderer;

/**
 * Stage 2 module: image import and resource pack generation.
 *
 * <p>Owns the pack worker, the last built pack and the glyph mapping used by the renderer.
 * Serving the pack to players (delivery + hosting) is wired in the same stage once a public URL is
 * configured; until then the module builds packs and reports them in diagnostics.
 */
public final class PackModule extends AbstractModule {

    public static final String ID = "pack";

    private final JavaPlugin plugin;
    private final AssetBudget budget;
    private volatile PackManager manager;
    private volatile GlyphRenderer glyphs = GlyphRenderer.empty();

    public PackModule(JavaPlugin plugin, AssetBudget budget) {
        super(ID, "Image & Pack Engine", Objects.requireNonNull(plugin, "plugin").getLogger());
        this.plugin = plugin;
        this.budget = Objects.requireNonNull(budget, "budget");
    }

    @Override
    protected void onEnable() {
        Path dataFolder = plugin.getDataFolder().toPath();
        manager = new PackManager(dataFolder, budget, plugin.getLogger());
    }

    @Override
    protected void onDisable() {
        PackManager current = manager;
        if (current != null) {
            // The worker may be writing a ZIP; finish or abandon before the JVM moves on.
            current.close(5);
        }
        manager = null;
        glyphs = GlyphRenderer.empty();
    }

    @Override
    protected ModuleHealth describeRunning() {
        PackManager current = manager;
        if (current == null) {
            return ModuleHealth.disabled("not started");
        }
        StringBuilder detail = new StringBuilder();
        detail.append("glyphs=").append(glyphs.images().size());
        current.lastResult().ifPresent(result -> {
            String sha1 = result.sha1();
            detail.append(", pack=v").append(result.version())
                    .append(", sha1=").append(sha1, 0, Math.min(8, sha1.length()));
        });
        current.lastError().ifPresent(error -> detail.append(", lastError=").append(error));
        return ModuleHealth.running(detail.toString());
    }

    /** Rebuilds the pack on the worker thread. */
    public void rebuild(java.util.function.Consumer<PackManager.Result> callback) {
        PackManager current = manager;
        if (current == null) {
            callback.accept(PackManager.Result.failure("pack module is not running"));
            return;
        }
        current.buildAsync(result -> {
            if (result.ok()) {
                glyphs = new GlyphRenderer(result.result().images(), true);
            }
            callback.accept(result);
        });
    }

    /** Glyphs available to the renderer. */
    public GlyphRenderer glyphs() {
        return glyphs;
    }

    public PackManager manager() {
        return manager;
    }
}
