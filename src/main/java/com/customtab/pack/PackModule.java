package com.customtab.pack;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.core.AbstractModule;
import com.customtab.core.ModuleHealth;
import com.customtab.image.AssetBudget;
import com.customtab.hosting.ExternalPackHost;
import com.customtab.hosting.PackUrl;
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

    /**
     * How long one GIF frame is shown. Deliberately fixed: the client draws glyph runs, so the
     * server only decides which run to send, and a per-image frame rate would need a packet per
     * image. 100 ms = 10 FPS, smooth enough for a logo and cheap on bandwidth.
     */
    private static final long FRAME_MILLIS = 100;

    private final JavaPlugin plugin;
    private final AssetBudget budget;
    private final java.util.function.Supplier<com.customtab.config.RootConfig> rootConfig;
    private volatile PackManager manager;
    private volatile GlyphRenderer glyphs = GlyphRenderer.empty();
    private volatile ExternalPackHost externalHost;
    private volatile PackDelivery delivery;
    private volatile PackDeliveryListener deliveryListener;
    private volatile boolean deliveryHooked;
    private volatile String deliveryNote = "not initialised";

    public PackModule(JavaPlugin plugin, AssetBudget budget,
                      java.util.function.Supplier<com.customtab.config.RootConfig> rootConfig) {
        super(ID, "Image & Pack Engine", Objects.requireNonNull(plugin, "plugin").getLogger());
        this.plugin = plugin;
        this.budget = Objects.requireNonNull(budget, "budget");
        this.rootConfig = Objects.requireNonNull(rootConfig, "rootConfig");
    }

    @Override
    protected void onEnable() {
        Path dataFolder = plugin.getDataFolder().toPath();
        manager = new PackManager(dataFolder, budget, plugin.getLogger());
        externalHost = new ExternalPackHost(plugin.getLogger());
        delivery = new PackDelivery(plugin.getLogger());
        plugin.getServer().getPluginManager().registerEvents(
                new PackJoinListener(this::offerOnJoin, this::forgetOnQuit), plugin);
        // The status event is optional: absent on some builds, and its absence only means "we do not
        // know whether the client accepted", never that delivery is broken.
        PackDeliveryListener listener = new PackDeliveryListener(delivery);
        deliveryHooked = listener.register(plugin);
        deliveryListener = listener;
        deliveryNote = deliveryHooked ? "status events on" : "status events unavailable";
        if (!delivery.isSendAvailable()) {
            deliveryNote = "send API unavailable on this server";
        }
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
        if (externalHost != null) {
            externalHost.close();
            externalHost = null;
        }
        if (delivery != null) {
            for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
                delivery.forget(player.getUniqueId());
            }
        }
        delivery = null;
        deliveryListener = null;
        deliveryHooked = false;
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
        current.versions().current().ifPresent(version ->
                detail.append(", current=v").append(version.version()));
        current.lastError().ifPresent(error -> detail.append(", lastError=").append(error));
        ExternalPackHost host = externalHost;
        if (host != null) {
            detail.append(", host=").append(host.last().state());
        }
        detail.append(", delivery=").append(deliveryNote);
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
                glyphs = new GlyphRenderer(result.result().frames(), true, FRAME_MILLIS);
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

    /** External host checker (2.10); {@code null} when the module is stopped. */
    public ExternalPackHost externalHost() {
        return externalHost;
    }

    /** Delivery state (2.11); {@code null} when the module is stopped. */
    public PackDelivery delivery() {
        return delivery;
    }

    public boolean deliveryHooked() {
        return deliveryHooked;
    }

    public String deliveryNote() {
        return deliveryNote;
    }

    /**
     * Sends the current pack to one player. Main thread.
     *
     * @param url        public URL of the ZIP (external host: from config; builtin: needs Q1)
     * @param required   server policy: kicks the client on decline
     * @param prompt     show the confirmation screen
     */
    public boolean sendTo(org.bukkit.entity.Player player, PackUrl url, boolean required, boolean prompt) {
        PackDelivery current = delivery;
        if (current == null) {
            return false;
        }
        managerCurrentVersion().ifPresent(version ->
                current.send(player, url, version.sha1(), required, prompt));
        return managerCurrentVersion().isPresent();
    }

    /**
     * Offers the current pack to a joining player when the configuration asks for it.
     *
     * <p>Every reason not to send is reported in {@link #deliveryNote()} instead of failing the join:
     * disabled pack, no build yet, no URL (the builtin host needs a public address), or a server
     * without the send API.
     */
    void offerOnJoin(org.bukkit.entity.Player player) {
        PackDelivery current = delivery;
        if (current == null) {
            return;
        }
        com.customtab.config.RootConfig config = rootConfig.get();
        var pack = config.resourcePack();
        if (!pack.enabled() || !pack.delivery().sendOnJoin()) {
            return;
        }
        Optional<PackVersion> version = managerCurrentVersion();
        if (version.isEmpty()) {
            return;
        }
        Optional<PackUrl> url = resolveUrl(pack);
        if (url.isEmpty()) {
            return;
        }
        current.send(player, url.get(), version.get().sha1(),
                pack.delivery().required(), pack.delivery().prompt());
    }

    void forgetOnQuit(org.bukkit.entity.Player player) {
        PackDelivery current = delivery;
        if (current != null) {
            current.forget(player.getUniqueId());
        }
    }

    /** URL of the pack as configured, or empty when the configuration cannot deliver today. */
    public Optional<PackUrl> resolveUrl(com.customtab.config.RootConfig.ResourcePack pack) {
        String raw = pack.hosting().equals("external")
                ? pack.external().url()
                : pack.builtin().publicUrl();
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new PackUrl(raw));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Optional<PackVersion> managerCurrentVersion() {
        PackManager current = manager;
        return current == null ? java.util.Optional.empty() : current.versions().current();
    }
}
