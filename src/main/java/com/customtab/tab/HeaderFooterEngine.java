package com.customtab.tab;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import org.bukkit.entity.Player;

import com.customtab.config.TabConfigValidator;
import com.customtab.config.TabConfigValidator.Section;
import com.customtab.core.RenderMetrics;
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
    /** Last list order sent per player; {@code null} never stored, so a first sight always sends. */
    private final Map<UUID, Integer> lastOrder = new HashMap<>();
    private final java.util.concurrent.atomic.AtomicBoolean sortOrderUnavailable =
            new java.util.concurrent.atomic.AtomicBoolean(false);
    private volatile PlaceholderApiHook placeholders;
    private final Logger logger;
    private final AtomicBoolean parseErrorLogged = new AtomicBoolean(false);

    private TabConfigValidator.TabConfig config = TabConfigValidator.TabConfig.empty();
    private Layout layout = Layout.empty();
    private GroupRegistry groups = new GroupRegistry(java.util.List.of());
    private java.util.function.Supplier<GlyphRenderer> glyphs = GlyphRenderer::empty;
    private java.util.function.Supplier<PlaceholderResolver> animations =
            () -> (raw, plugin) -> "%" + raw + "%";
    private final RenderMetrics metrics = new RenderMetrics();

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
    public void apply(TabConfigValidator.TabConfig newConfig, Layout newLayout) {
        this.config = Objects.requireNonNull(newConfig, "newConfig");
        this.layout = Objects.requireNonNull(newLayout, "newLayout");
        this.groups = GroupRegistry.of(newConfig.groups());
        lastHeader.clear();
        lastFooter.clear();
        lastOrder.clear();
    }

    /** The active layout, for commands that show world rules. */
    /** Replaces the PAPI hook after a reload; renderers pick it up on the next pass. */
    public void placeholders(PlaceholderApiHook hook) {
        this.placeholders = Objects.requireNonNull(hook, "hook");
    }

    public Layout layout() {
        return layout;
    }

    /** Group registry built from the current snapshot; {@code groups.yml} is no longer dead weight. */
    public GroupRegistry groups() {
        return groups;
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
        String world = player.getWorld().getName();
        Group group = groups.resolve(player::hasPermission);
        // Animations come first: the PAPI hook answers any placeholder that carries a plugin prefix,
        // and %anim_*% must never be handed to an external expansion.
        PlaceholderResolver context = new PlaceholderResolver.Chain(java.util.List.of(
                animations.get(),
                TabContext.forPlayer(player, serverOnline, group),
                placeholders.resolverFor(player)));

        Section header = layout.headerFor(world, config.header());
        Section footer = layout.footerFor(world, config.footer());
        // Values are resolved once per player per tick and reused by both sections.
        if (header.enabled() && !header.lines().isEmpty()) {
            renderAndSend(player, id, context, header, lastHeader, true);
        }
        if (footer.enabled() && !footer.lines().isEmpty()) {
            renderAndSend(player, id, context, footer, lastFooter, false);
        }
        applySortOrder(player, id, group);
    }

    /**
     * Puts the player at their group's position in the list, when sorting is enabled.
     *
     * <p>Uses Paper's native {@code setPlayerListOrder} (1.21.2+): higher values sort first, and no
     * scoreboard team is involved, so nametag and team plugins keep working. The call is skipped
     * when the order did not change — a packet per player per tick would be pure waste.
     */
    private void applySortOrder(Player player, UUID id, Group group) {
        if (!layout.sorting()) {
            return;
        }
        Integer previous = lastOrder.put(id, group.priority());
        if (previous != null && previous == group.priority()) {
            return;
        }
        try {
            player.setPlayerListOrder(group.priority());
        } catch (NoSuchMethodError | UnsupportedOperationException e) {
            // Older server: one warning, then sorting stays off instead of failing every tick.
            if (sortOrderUnavailable.compareAndSet(false, true)) {
                logger.warning("Player list sorting is unavailable on this server version "
                        + "(needs Paper 1.21.2+); TAB continues without reordering.");
            }
            layout = new Layout(layout.worlds(), false);
        }
    }

    /**
     * Renders one section, compares it with what the player already has and sends only on change.
     *
     * <p>The timing wraps render + compare + send together on purpose: that is the cost the server
     * actually pays per player per interval, and it is the number {@code /customtab performance}
     * reports.
     */
    private void renderAndSend(Player player, UUID id, PlaceholderResolver context,
                               Section section, Map<UUID, String> cache,
                               boolean header) {
        long started = System.nanoTime();
        String markup = render(section.lines(), context);
        String key = diffKey(markup);
        boolean changed = !key.equals(cache.get(id));
        if (changed) {
            cache.put(id, key);
            send(player, markup, header);
        }
        metrics.recordRender(System.nanoTime() - started, changed);
    }

    private void send(Player player, String text, boolean header) {
        Component component = parse(text);
        if (header) {
            player.sendPlayerListHeader(component);
        } else {
            player.sendPlayerListFooter(component);
        }
    }

    /**
     * Parses final markup, degrading to literal text instead of throwing inside the scheduler.
     * The error is logged once, everything after that stays silent but keeps rendering.
     */
    private Component parse(String text) {
        try {
            return MiniMessages.parse(text);
        } catch (RuntimeException e) {
            metrics.recordParseError();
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
        String world = player.getWorld().getName();
        Group group = groups.resolve(player::hasPermission);
        // Animations come first: the PAPI hook answers any placeholder that carries a plugin prefix,
        // and %anim_*% must never be handed to an external expansion.
        PlaceholderResolver context = new PlaceholderResolver.Chain(java.util.List.of(
                animations.get(),
                TabContext.forPlayer(player, serverOnline, group),
                placeholders.resolverFor(player)));
        Section headerSection = layout.headerFor(world, config.header());
        Section footerSection = layout.footerFor(world, config.footer());
        String header = headerSection.enabled()
                ? render(headerSection.lines(), context) : "(header disabled)";
        String footer = footerSection.enabled()
                ? render(footerSection.lines(), context) : "(footer disabled)";
        return new Preview(header, footer, world, group.id());
    }

    /**
     * Rendered preview of both sections.
     *
     * @param world world the preview was rendered for
     * @param group resolved group id, so the admin sees which prefix applied
     */
    public record Preview(String header, String footer, String world, String group) {
    }

    /** Forgets a player's diff state (quit, world change). Main thread. */
    public void forget(UUID id) {
        lastOrder.remove(id);
        lastHeader.remove(id);
        lastFooter.remove(id);
    }

    /** What the change detection compares: serialized component JSON. */
    public String diffMode() {
        return "component-json";
    }

    public RenderMetrics metrics() {
        return metrics;
    }

    public TabConfigValidator.TabConfig config() {
        return config;
    }
}
