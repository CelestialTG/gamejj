package com.customtab.animation;

import java.util.Objects;

import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.core.AbstractModule;
import com.customtab.core.ModuleHealth;
import com.customtab.render.PlaceholderResolver;

/**
 * Stage 3 module: animations.
 *
 * <p>Owns the {@link AnimationService} (definitions with rollback) and exposes a resolver for
 * {@code %anim:id%}. There is no scheduler here on purpose: the TAB ticker already runs on the
 * configured interval, and animations advance with the server tick, so a second timer would only
 * add work without adding frames.
 */
public final class AnimationModule extends AbstractModule {

    public static final String ID = "animation";

    private final JavaPlugin plugin;
    private volatile AnimationService service;

    public AnimationModule(JavaPlugin plugin) {
        super(ID, "Animation Engine", Objects.requireNonNull(plugin, "plugin").getLogger());
        this.plugin = plugin;
    }

    @Override
    protected void onEnable() {
        service = new AnimationService(plugin);
        service.loadInitial();
    }

    @Override
    protected void onDisable() {
        service = null;
    }

    @Override
    protected ModuleHealth describeRunning() {
        AnimationService current = service;
        if (current == null) {
            return ModuleHealth.disabled("not started");
        }
        AnimationRenderer renderer = current.renderer();
        String error = current.lastError();
        String detail = "animations=" + renderer.ids().size() + ", cached=" + renderer.cache().size();
        return error == null ? ModuleHealth.running(detail)
                : ModuleHealth.running(detail + ", lastError=" + error);
    }

    /** Resolver for {@code %anim:id%}, bound to the current server tick. */
    public PlaceholderResolver resolver() {
        AnimationService current = service;
        if (current == null) {
            return (raw, plugin_) -> "%" + raw + "%";
        }
        AnimationRenderer renderer = current.renderer();
        return new PlaceholderResolver.AnimResolver(
                renderer::has,
                id -> {
                    String frame = renderer.frame(id, currentTick());
                    return frame == null ? "%anim_" + id + "%" : frame;
                });
    }

    /**
     * Current server tick. {@code Server#getCurrentTick()} exists on modern Paper; when it does not,
     * a millisecond clock still advances animations, just not perfectly aligned to ticks.
     */
    private long currentTick() {
        try {
            java.lang.reflect.Method method = org.bukkit.Server.class.getMethod("getCurrentTick");
            Object value = method.invoke(plugin.getServer());
            if (value instanceof Number number) {
                return number.longValue();
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // fall through to the wall clock
        }
        return System.currentTimeMillis() / 50L;
    }

    public AnimationService service() {
        return service;
    }

    /** Reload requested by the command layer; keeps the previous set on failure. */
    public AnimationService.Attempt reload() {
        AnimationService current = service;
        return current == null ? new AnimationService.Attempt(0, "module is not running")
                : current.reloadAndApply();
    }
}
