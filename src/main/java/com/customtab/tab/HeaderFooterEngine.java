package com.customtab.tab;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import org.bukkit.entity.Player;

import com.customtab.config.TabConfigValidator;
import com.customtab.integrations.PlaceholderApiHook;
import com.customtab.render.Escapes;
import com.customtab.image.GlyphRenderer;
import com.customtab.render.LineTemplate;
import com.customtab.render.MiniMessages;
import com.customtab.render.PlaceholderResolver;
import com.customtab.render.TemplateRenderer;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;

/**
 * Renders and sends the TAB header/footer with change detection.
 *
 * <p>Policy:
 * <ul>
 *   <li>render on the main thread only, once per configured interval;</li>
 *   <li>remember the last sent header and footer per player and send only what changed, so idle
 *       servers produce zero packets;</li>
 *   <li>fall back gracefully: images render as their placeholder text until the pack engine
 *       exists (stage 2), unknown placeholders stay visible.</li>
 * </ul>
 */
public final class HeaderFooterEngine {

    private final Map<UUID, String> lastHeader = new HashMap<>();
    private final Map<UUID, String> lastFooter = new HashMap<>();
    private final PlaceholderApiHook placeholders;
    private final Logger logger;
    private final AtomicBoolean parseErrorLogged = new AtomicBoolean(false);

    private TabConfigValidator.TabConfig config = TabConfigValidator.TabConfig.empty();
    private java.util.function.Supplier<GlyphRenderer> glyphs = GlyphRenderer::empty;
    private java.util.function.Supplier<PlaceholderResolver> animations =
            () -> (raw, plugin) -> "%" + raw + "%";
    private long sent;
    private long skipped;

    public HeaderFooterEngine(PlaceholderApiHook placeholders, Logger logger) {
        this.placeholders = Objects.requireNonNull(placeholders, "placeholders");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /** Supplies the animation resolver; absent means animations render as literal text. */
    public void animationResolver(java.util.function.Supplier<PlaceholderResolver> source) {
        this.animations = java.util.Objects.requireNonNull(source, "source");
    }

    /** Supplies the current glyph set (from the pack module); falls back to text when absent. */
    public void glyphSource(java.util.function.Supplier<GlyphRenderer> source) {
        this.glyphs = java.util.Objects.requireNonNull(source, "source");
    }

    /** Swaps in a validated configuration set. Old diff state is dropped to force one refresh. */
    public void apply(TabConfigValidator.TabConfig newConfig) {
        this.config = Objects.requireNonNull(newConfig, "newConfig");
        lastHeader.clear();
        lastFooter.clear();
    }

    /** Updates all online players. Main thread. */
    public void tick(Iterable<? extends Player> players, int serverOnline) {
        for (Player player : players) {
            update(player, serverOnline);
        }
    }

    /** Cheap identity of the rendered output: JSON of the parsed component. */
    private String diffKey(String markup) {
        return GsonComponentSerializer.gson().serialize(MiniMessages.parse(markup));
    }

    /** Updates one player. Main thread. */
    public void update(Player player, int serverOnline) {
        UUID id = player.getUniqueId();
        // Animations come first: the PAPI hook answers any placeholder that carries a plugin prefix,
        // and %anim_*% must never be handed to an external expansion.
        PlaceholderResolver context = new PlaceholderResolver.Chain(java.util.List.of(
                animations.get(),
                TabContext.forPlayer(player, serverOnline),
                placeholders.resolverFor(player)));

        // Values are resolved once per player per tick and reused by both sections.
        if (config.header().enabled() && !config.header().lines().isEmpty()) {
            String markup = render(config.header().lines(), context);
            String key = diffKey(markup);
            if (!key.equals(lastHeader.get(id))) {
                lastHeader.put(id, key);
                send(player, markup, true);
            } else {
                skipped++;
            }
        }
        if (config.footer().enabled() && !config.footer().lines().isEmpty()) {
            String markup = render(config.footer().lines(), context);
            String key = diffKey(markup);
            if (!key.equals(lastFooter.get(id))) {
                lastFooter.put(id, key);
                send(player, markup, false);
            } else {
                skipped++;
            }
        }
    }

    private void send(Player player, String text, boolean header) {
        Component component = parse(text);
        if (header) {
            player.sendPlayerListHeader(component);
        } else {
            player.sendPlayerListFooter(component);
        }
        sent++;
    }

    /**
     * Parses final markup, degrading to literal text instead of throwing inside the scheduler.
     * The error is logged once, everything after that stays silent but keeps rendering.
     */
    private Component parse(String text) {
        try {
            return MiniMessages.parse(text);
        } catch (RuntimeException e) {
            if (parseErrorLogged.compareAndSet(false, true)) {
                logger.warning("Invalid MiniMessage in TAB template, showing literal text: " + e.getMessage());
            }
            return Component.text(text);
        }
    }

    /**
     * Renders the marked-up line through MiniMessage (the only Adventure step) and produces the
     * final string with values spliced in. Values are inserted after parsing, so player text can
     * never be interpreted as markup.
     */
    private String render(java.util.List<LineTemplate> lines, PlaceholderResolver context) {
        GlyphRenderer current = glyphs.get();
        return TemplateRenderer.render(lines, context,
                Escapes::escapeMarkup,
                imageName -> "[image:" + imageName + "]",
                imageName -> current.glyphsFor(imageName).orElse(""));
    }

    /**
     * Dry-run render for {@code /customtab preview}: same pipeline as {@link #update}, but nothing
     * is sent and diff state is untouched.
     *
     * @return header and footer text as the player would see them right now
     */
    public Preview preview(Player player, int serverOnline) {
        // Animations come first: the PAPI hook answers any placeholder that carries a plugin prefix,
        // and %anim_*% must never be handed to an external expansion.
        PlaceholderResolver context = new PlaceholderResolver.Chain(java.util.List.of(
                animations.get(),
                TabContext.forPlayer(player, serverOnline),
                placeholders.resolverFor(player)));
        String header = config.header().enabled()
                ? render(config.header().lines(), context) : "(header disabled)";
        String footer = config.footer().enabled()
                ? render(config.footer().lines(), context) : "(footer disabled)";
        return new Preview(header, footer);
    }

    /** Rendered preview of both sections. */
    public record Preview(String header, String footer) {
    }

    /** Forgets a player's diff state (quit, world change). Main thread. */
    public void forget(UUID id) {
        lastHeader.remove(id);
        lastFooter.remove(id);
    }

    /** What the change detection compares: serialized component JSON. */
    public String diffMode() {
        return "component-json";
    }

    public long sent() {
        return sent;
    }

    public long skipped() {
        return skipped;
    }

    public TabConfigValidator.TabConfig config() {
        return config;
    }
}
