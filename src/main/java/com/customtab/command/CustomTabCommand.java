package com.customtab.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import com.customtab.CustomTabPlugin;
import com.customtab.config.ConfigService;
import com.customtab.core.ModuleHealth;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * {@code /customtab} root command with per-subcommand permissions.
 *
 * <p>Permission is checked per operation: holding {@code customtab.admin} is not enough to run
 * destructive operations such as image deletion, which require their own nodes (stage 2).
 */
public final class CustomTabCommand implements CommandExecutor, TabCompleter {

    private static final String PREFIX = "[CustomTAB] ";
    private static final List<String> SUBCOMMANDS =
            List.of("info", "modules", "reload", "validate", "diagnose", "performance", "preview",
                    "image", "pack", "anim", "preset");
    private static final List<String> IMAGE_SUBCOMMANDS = List.of("list", "build");
    private static final List<String> PACK_SUBCOMMANDS = List.of("build", "status", "list", "use", "send");

    private final CustomTabPlugin plugin;

    public CustomTabCommand(CustomTabPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "info" -> info(sender);
            case "modules" -> modules(sender);
            case "reload" -> reload(sender);
            case "validate" -> validate(sender);
            case "diagnose" -> diagnose(sender);
            case "performance" -> performance(sender);
            case "preview" -> preview(sender);
            case "image" -> image(sender, args);
            case "pack" -> pack(sender, args);
            case "anim" -> animations(sender, args);
            case "preset" -> presets(sender, args);
            default -> {
                sender.sendMessage(Component.text(PREFIX + "Unknown subcommand: " + args[0], NamedTextColor.RED));
                sendHelp(sender);
            }
        }
        return true;
    }

    private void info(CommandSender sender) {
        sender.sendMessage(Component.text(PREFIX + "CUSTOMTAB v" + plugin.getDescription().getVersion(),
                NamedTextColor.AQUA));
        sender.sendMessage(Component.text("Modules: " + String.join(", ", plugin.modules().ids()),
                NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Server: " + plugin.getServer().getName() + " "
                + plugin.getServer().getVersion(), NamedTextColor.GRAY));
    }

    private void modules(CommandSender sender) {
        sender.sendMessage(Component.text(PREFIX + "Modules", NamedTextColor.AQUA));
        for (Map.Entry<String, ModuleHealth> entry : plugin.modules().healthSnapshot().entrySet()) {
            ModuleHealth health = entry.getValue();
            sender.sendMessage(Component.text(" - " + entry.getKey() + ": ", NamedTextColor.GRAY)
                    .append(Component.text(health.state().name(), colorOf(health)))
                    .append(Component.text(" (" + health.detail() + ")", NamedTextColor.DARK_GRAY)));
        }
    }

    private void reload(CommandSender sender) {
        if (!has(sender, "customtab.reload")) {
            return;
        }
        ConfigService.Attempt attempt = plugin.configService().reloadAndApply();
        if (!attempt.ok()) {
            sender.sendMessage(Component.text(PREFIX + "Reload rejected, previous config stays active: "
                    + attempt.error(), NamedTextColor.RED));
            return;
        }
        var tabAttempt = plugin.tabConfigService().reloadAndApply();
        if (!tabAttempt.ok()) {
            sender.sendMessage(Component.text(PREFIX + "Root config reloaded, but tab/ files were rejected; "
                    + "previous TAB setup stays active: " + tabAttempt.error(), NamedTextColor.YELLOW));
            return;
        }
        // Animations live in their own file and have the same validated-swap contract.
        var animationAttempt = plugin.modules().find("animation")
                .filter(com.customtab.animation.AnimationModule.class::isInstance)
                .map(com.customtab.animation.AnimationModule.class::cast)
                .map(com.customtab.animation.AnimationModule::reload);
        plugin.applyConfig(attempt.config());
        String animations = animationAttempt
                .map(a -> a.ok() ? ", animations: " + a.count()
                        : ", animations rejected: " + a.error())
                .orElse(", animations: off");
        sender.sendMessage(Component.text(PREFIX + "Configuration reloaded (groups: "
                + plugin.tabConfigService().current().groups().size() + animations + ").",
                NamedTextColor.GREEN));
    }

    private void validate(CommandSender sender) {
        ConfigService.Attempt attempt = plugin.configService().validate();
        var tabAttempt = plugin.tabConfigService().validate();
        if (attempt.ok() && tabAttempt.ok()) {
            sender.sendMessage(Component.text(PREFIX + "Configuration is valid (config.yml + tab/).",
                    NamedTextColor.GREEN));
            return;
        }
        if (!attempt.ok()) {
            sender.sendMessage(Component.text(PREFIX + "config.yml: " + attempt.error(), NamedTextColor.RED));
        }
        if (!tabAttempt.ok()) {
            sender.sendMessage(Component.text(PREFIX + "tab/: " + tabAttempt.error(), NamedTextColor.RED));
        }
    }

    private void diagnose(CommandSender sender) {
        if (!has(sender, "customtab.diagnose")) {
            return;
        }
        boolean healthy = plugin.modules().allHealthy();
        sender.sendMessage(Component.text(PREFIX + "Diagnostics", NamedTextColor.AQUA));
        sender.sendMessage(Component.text(" - modules: ", NamedTextColor.GRAY)
                .append(healthy ? Component.text("healthy", NamedTextColor.GREEN)
                        : Component.text("problems found", NamedTextColor.RED)));
        for (Map.Entry<String, ModuleHealth> entry : plugin.modules().healthSnapshot().entrySet()) {
            ModuleHealth health = entry.getValue();
            if (!health.isHealthy()) {
                sender.sendMessage(Component.text(" - " + entry.getKey() + ": " + health.detail(),
                        NamedTextColor.RED));
            }
        }
        ConfigService.Attempt attempt = plugin.configService().validate();
        sender.sendMessage(Component.text(" - config.yml: ", NamedTextColor.GRAY)
                .append(attempt.ok() ? Component.text("valid", NamedTextColor.GREEN)
                        : Component.text(attempt.error(), NamedTextColor.RED)));
        var tabAttempt = plugin.tabConfigService().validate();
        sender.sendMessage(Component.text(" - tab/: ", NamedTextColor.GRAY)
                .append(tabAttempt.ok() ? Component.text("valid", NamedTextColor.GREEN)
                        : Component.text(tabAttempt.error(), NamedTextColor.RED)));
    }

    private void performance(CommandSender sender) {
        if (!has(sender, "customtab.performance")) {
            return;
        }
        int interval = plugin.configService().current().update().intervalTicks();
        int online = plugin.getServer().getOnlinePlayers().size();
        sender.sendMessage(Component.text(PREFIX + "Performance", NamedTextColor.AQUA));
        sender.sendMessage(Component.text(" - update interval: " + interval + " ticks ("
                + (interval == 0 ? "off" : String.format(java.util.Locale.ROOT, "%.1f", 20.0 / interval)
                + " updates/s") + ")", NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" - online players: " + online, NamedTextColor.GRAY));
        // One bus, one ticker: the number of periodic features must not multiply scheduler tasks.
        if (plugin.updateBus() != null) {
            sender.sendMessage(Component.text(" - update jobs: " + plugin.updateBus().size()
                    + " (single ticker)", NamedTextColor.GRAY));
        }
        plugin.modules().find("tab").filter(com.customtab.tab.TabModule.class::isInstance)
                .map(com.customtab.tab.TabModule.class::cast)
                .ifPresent(tab -> {
                    sender.sendMessage(Component.text(" - tab: " + tab.health().detail(), NamedTextColor.GRAY));
                    if (tab.engine() != null) {
                        var metrics = tab.engine().metrics();
                        sender.sendMessage(Component.text(" - renders: " + metrics.renders()
                                + ", sent: " + metrics.sent() + ", skipped: " + metrics.skipped(),
                                NamedTextColor.GRAY));
                        sender.sendMessage(Component.text(" - render time: "
                                + String.format(java.util.Locale.ROOT, "%.2f", metrics.averageMicros())
                                + " us/render, " + metrics.renderMillis() + " ms total",
                                NamedTextColor.GRAY));
                        if (metrics.parseErrors() > 0) {
                            sender.sendMessage(Component.text(" - parse errors: " + metrics.parseErrors(),
                                    NamedTextColor.YELLOW));
                        }
                    }
                });
    }

    private void preview(CommandSender sender) {
        if (!has(sender, "customtab.preview")) {
            return;
        }
        if (!(sender instanceof org.bukkit.entity.Player player)) {
            sender.sendMessage(Component.text(PREFIX + "Only players can preview.", NamedTextColor.RED));
            return;
        }
        var tab = plugin.modules().find("tab")
                .filter(com.customtab.tab.TabModule.class::isInstance)
                .map(com.customtab.tab.TabModule.class::cast);
        if (tab.isEmpty() || tab.get().engine() == null) {
            sender.sendMessage(Component.text(PREFIX + "TAB module is not running.", NamedTextColor.RED));
            return;
        }
        var preview = tab.get().engine().preview(player,
                plugin.getServer().getOnlinePlayers().size());
        // Rendered through MiniMessage, so the sender sees colours and the frame that is on screen
        // right now instead of the raw markup behind it.
        sender.sendMessage(Component.text(PREFIX + "Preview for world '" + preview.world()
                + "', group '" + preview.group() + "':", NamedTextColor.AQUA));
        sender.sendMessage(Component.text(PREFIX + "Header:", NamedTextColor.AQUA));
        sendPreviewLines(sender, preview.header());
        sender.sendMessage(Component.text(PREFIX + "Footer preview:", NamedTextColor.AQUA));
        sendPreviewLines(sender, preview.footer());
    }

    private void image(CommandSender sender, String[] args) {
        if (!has(sender, "customtab.images")) {
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "list";
        var packModule = packModule();
        if (packModule.isEmpty()) {
            sender.sendMessage(Component.text(PREFIX + "Pack module is not running.", NamedTextColor.RED));
            return;
        }
        switch (action) {
            case "list" -> {
                var manager = packModule.get().manager();
                if (manager == null) {
                    sender.sendMessage(Component.text(PREFIX + "Pack manager is not started.", NamedTextColor.RED));
                    return;
                }
                var result = manager.lastResult();
                if (result.isEmpty()) {
                    sender.sendMessage(Component.text(PREFIX + "No pack built yet. Put PNG files into "
                            + manager.imagesDirectory() + " and run /customtab pack build.",
                            NamedTextColor.YELLOW));
                    return;
                }
                sender.sendMessage(Component.text(PREFIX + "Images in the current pack:", NamedTextColor.AQUA));
                result.get().images().forEach((name, codes) ->
                        sender.sendMessage(Component.text(" - " + name + ": " + codes.size() + " glyphs",
                                NamedTextColor.GRAY)));
            }
            case "build" -> {
                // Building regenerates the pack: a separate node from read-only listing.
                if (has(sender, "customtab.pack")) {
                    pack(sender, new String[]{"pack", "build"});
                }
            }
            default -> sender.sendMessage(Component.text(PREFIX + "Usage: /customtab image <list|build>",
                    NamedTextColor.GRAY));
        }
    }

    private void pack(CommandSender sender, String[] args) {
        if (!has(sender, "customtab.pack")) {
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "status";
        var packModule = packModule();
        if (packModule.isEmpty()) {
            sender.sendMessage(Component.text(PREFIX + "Pack module is not running.", NamedTextColor.RED));
            return;
        }
        switch (action) {
            case "status" -> {
                var manager = packModule.get().manager();
                String hosting = plugin.configService().current().resourcePack().hosting();
                sender.sendMessage(Component.text(PREFIX + "Resource pack: " + hosting, NamedTextColor.AQUA));
                if (manager == null) {
                    sender.sendMessage(Component.text(" - manager: not started", NamedTextColor.RED));
                    return;
                }
                manager.lastResult().ifPresentOrElse(result -> {
                    sender.sendMessage(Component.text(" - version: " + result.version(), NamedTextColor.GRAY));
                    sender.sendMessage(Component.text(" - sha1: " + result.sha1(), NamedTextColor.GRAY));
                    sender.sendMessage(Component.text(" - file: " + result.file().getFileName(), NamedTextColor.GRAY));
                    sender.sendMessage(Component.text(" - images: " + result.images().size(), NamedTextColor.GRAY));
                }, () -> sender.sendMessage(Component.text(" - not built yet", NamedTextColor.YELLOW)));
                manager.lastError().ifPresent(error ->
                        sender.sendMessage(Component.text(" - last error: " + error, NamedTextColor.RED)));
                manager.versions().current().ifPresent(version ->
                        sender.sendMessage(Component.text(" - current: " + version.describe(), NamedTextColor.GRAY)));
                // External hosting: syntactic validation is offline, reachability runs on a worker.
                var rootConfig = plugin.configService().current().resourcePack();
                var host = packModule.get().externalHost();
                if (host != null) {
                    if (rootConfig.hosting().equals("external")) {
                        var check = host.last();
                        sender.sendMessage(Component.text(" - external host: " + check.state()
                                + " (" + check.detail() + ")", NamedTextColor.GRAY));
                        long localBytes = manager.versions().current()
                                .map(com.customtab.pack.PackVersion::bytes).orElse(-1L);
                        host.checkAsync(rootConfig.external()).thenAccept(result -> {
                            sender.sendMessage(Component.text(PREFIX + "External host check: "
                                    + result.state() + " (" + result.detail() + ")", result.ok()
                                    ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
                            // A host serving an older file is a silent, confusing failure: the client
                            // accepts a pack whose glyphs no longer match the server's placeholders.
                            host.staleHint(localBytes, result).ifPresent(hint -> sender.sendMessage(
                                    Component.text(PREFIX + "Stale pack: " + hint, NamedTextColor.RED)));
                        });
                    } else {
                        sender.sendMessage(Component.text(" - hosting: builtin (public URL is Q1)",
                                NamedTextColor.GRAY));
                    }
                }
            }
            case "list" -> {
                var manager = packModule.get().manager();
                if (manager == null) {
                    sender.sendMessage(Component.text(PREFIX + "Pack manager is not started.", NamedTextColor.RED));
                    return;
                }
                var history = manager.versions().list();
                if (history.isEmpty()) {
                    sender.sendMessage(Component.text(PREFIX + "No pack versions yet. Run /customtab pack build.",
                            NamedTextColor.YELLOW));
                    return;
                }
                long current = manager.versions().current().map(com.customtab.pack.PackVersion::version).orElse(-1L);
                sender.sendMessage(Component.text(PREFIX + "Pack versions (newest first):", NamedTextColor.AQUA));
                for (var version : history) {
                    sender.sendMessage(Component.text(" - " + version.describe()
                            + (version.version() == current ? "  <- current" : ""), NamedTextColor.GRAY));
                }
            }
            case "use" -> {
                var manager = packModule.get().manager();
                if (manager == null || args.length < 3) {
                    sender.sendMessage(Component.text(PREFIX + "Usage: /customtab pack use <version>",
                            NamedTextColor.GRAY));
                    return;
                }
                long version;
                try {
                    version = Long.parseLong(args[2]);
                } catch (NumberFormatException e) {
                    sender.sendMessage(Component.text(PREFIX + "Not a version number: " + args[2],
                            NamedTextColor.RED));
                    return;
                }
                if (manager.versions().select(version)) {
                    sender.sendMessage(Component.text(PREFIX + "Current pack is now v" + version
                            + "; players get it on their next join or /customtab pack send.", NamedTextColor.GREEN));
                } else {
                    sender.sendMessage(Component.text(PREFIX + "No published pack v" + version,
                            NamedTextColor.RED));
                }
            }
            case "send" -> sendPack(sender, args);
            case "build" -> {
                sender.sendMessage(Component.text(PREFIX + "Building resource pack...", NamedTextColor.GRAY));
                packModule.get().rebuild(result -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (result.ok()) {
                        sender.sendMessage(Component.text(PREFIX + "Pack v" + result.result().version()
                                + " built (" + result.result().sha1() + ")", NamedTextColor.GREEN));
                        result.result().warnings().forEach(warning ->
                                sender.sendMessage(Component.text(" - " + warning, NamedTextColor.YELLOW)));
                    } else {
                        sender.sendMessage(Component.text(PREFIX + "Pack build failed: " + result.error(),
                                NamedTextColor.RED));
                    }
                }));
            }
            default -> sender.sendMessage(Component.text(PREFIX + "Usage: /customtab pack <build|status>",
                    NamedTextColor.GRAY));
        }
    }

    /**
     * Delivers the current pack to one player or to everybody.
     *
     * <p>The URL comes from configuration: an external host is fully usable today, while the builtin
     * host needs a public address (Q1). Failing loudly with the reason is better than a silent
     * no-op, so the admin learns exactly what is missing.
     */
    private void sendPack(CommandSender sender, String[] args) {
        var module = packModule();
        if (module.isEmpty() || module.get().manager() == null) {
            sender.sendMessage(Component.text(PREFIX + "Pack module is not running.", NamedTextColor.RED));
            return;
        }
        if (!module.get().deliveryHooked() || module.get().delivery() == null) {
            sender.sendMessage(Component.text(PREFIX + "Delivery is unavailable: "
                    + module.get().deliveryNote(), NamedTextColor.RED));
            return;
        }
        var current = module.get().manager().versions().current();
        if (current.isEmpty()) {
            sender.sendMessage(Component.text(PREFIX + "No pack built yet: /customtab pack build",
                    NamedTextColor.YELLOW));
            return;
        }
        var resourcePack = plugin.configService().current().resourcePack();
        if (!resourcePack.enabled()) {
            sender.sendMessage(Component.text(PREFIX + "Resource pack is disabled in config.yml "
                    + "(resource-pack.enabled: false)", NamedTextColor.YELLOW));
            return;
        }
        var resolved = module.get().resolveUrl(resourcePack);
        if (resolved.isEmpty()) {
            String missing = resourcePack.hosting().equals("external")
                    ? "resource-pack.external.url is empty or not an http(s) URL"
                    : "the builtin host needs a public URL: set resource-pack.builtin.public-url "
                      + "or use hosting: external";
            sender.sendMessage(Component.text(PREFIX + missing, NamedTextColor.YELLOW));
            return;
        }
        com.customtab.hosting.PackUrl url = resolved.get();
        var delivery = module.get().delivery();
        boolean prompt = resourcePack.delivery().prompt();
        boolean required = resourcePack.delivery().required();
        if (args.length < 3 || args[2].equalsIgnoreCase("all")) {
            int sent = 0;
            for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
                if (module.get().sendTo(player, url, required, prompt)) {
                    sent++;
                }
            }
            sender.sendMessage(Component.text(PREFIX + "Pack v" + current.get().version()
                    + " sent to " + sent + " player(s)" + (required ? " (required)" : " (optional)")
                    + ", status: " + (module.get().deliveryHooked() ? "tracked" : "unknown"),
                    NamedTextColor.GREEN));
            return;
        }
        org.bukkit.entity.Player target = plugin.getServer().getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(Component.text(PREFIX + "Player not online: " + args[2], NamedTextColor.RED));
            return;
        }
        module.get().sendTo(target, url, required, prompt);
        sender.sendMessage(Component.text(PREFIX + "Pack v" + current.get().version() + " sent to "
                + target.getName() + ", status: " + delivery.statusOf(target.getUniqueId()),
                NamedTextColor.GREEN));
    }

    private void animations(CommandSender sender, String[] args) {
        if (!has(sender, "customtab.admin")) {
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "list";
        var module = plugin.modules().find("animation")
                .filter(com.customtab.animation.AnimationModule.class::isInstance)
                .map(com.customtab.animation.AnimationModule.class::cast);
        if (module.isEmpty()) {
            sender.sendMessage(Component.text(PREFIX + "Animation module is not running.", NamedTextColor.RED));
            return;
        }
        if (action.equals("reload")) {
            var attempt = module.get().reload();
            if (attempt.ok()) {
                sender.sendMessage(Component.text(PREFIX + "Animations reloaded: " + attempt.count(),
                        NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text(PREFIX + "Animations rejected, previous set stays: "
                        + attempt.error(), NamedTextColor.RED));
            }
            return;
        }
        var renderer = module.get().service() == null
                ? com.customtab.animation.AnimationRenderer.empty()
                : module.get().service().renderer();
        sender.sendMessage(Component.text(PREFIX + "Animations (" + renderer.ids().size() + "):",
                NamedTextColor.AQUA));
        for (String id : renderer.ids()) {
            sender.sendMessage(Component.text(" - %anim_" + id + "%  ->  " + renderer.frame(id, 0),
                    NamedTextColor.GRAY));
        }
        sender.sendMessage(Component.text(" /customtab anim reload", NamedTextColor.DARK_GRAY));
    }

    private void presets(CommandSender sender, String[] args) {
        if (!has(sender, "customtab.presets")) {
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "list";
        var module = plugin.modules().find("presets")
                .filter(com.customtab.preset.PresetModule.class::isInstance)
                .map(com.customtab.preset.PresetModule.class::cast);
        if (module.isEmpty() || module.get().service() == null) {
            sender.sendMessage(Component.text(PREFIX + "Preset module is not running.", NamedTextColor.RED));
            return;
        }
        if (action.equals("list")) {
            sender.sendMessage(Component.text(PREFIX + "Bundled presets:", NamedTextColor.AQUA));
            for (String name : module.get().service().bundled()) {
                sender.sendMessage(Component.text(" - " + name, NamedTextColor.GRAY));
            }
            sender.sendMessage(Component.text(" /customtab preset apply <name> | preset restore [backup]",
                    NamedTextColor.DARK_GRAY));
            return;
        }
        if (action.equals("restore")) {
            if (args.length < 3) {
                var backups = module.get().backups();
                sender.sendMessage(Component.text(PREFIX + "Backups (newest first):", NamedTextColor.AQUA));
                if (backups.isEmpty()) {
                    sender.sendMessage(Component.text(" (none)", NamedTextColor.GRAY));
                }
                for (String backup : backups.subList(0, Math.min(5, backups.size()))) {
                    sender.sendMessage(Component.text(" - " + backup, NamedTextColor.GRAY));
                }
                sender.sendMessage(Component.text(" /customtab preset restore <backup>", NamedTextColor.DARK_GRAY));
                return;
            }
            String backup = args[2];
            module.get().restoreAsync(backup, result -> plugin.getServer().getScheduler()
                    .runTask(plugin, () -> {
                        if (!result.ok()) {
                            sender.sendMessage(Component.text(PREFIX + "Restore failed: " + result.error(),
                                    NamedTextColor.RED));
                            return;
                        }
                        var reloaded = plugin.tabConfigService().reloadAndApply();
                        if (!reloaded.ok()) {
                            sender.sendMessage(Component.text(PREFIX + "Restored but config was rejected: "
                                    + reloaded.error(), NamedTextColor.RED));
                            return;
                        }
                        plugin.modules().find("tab").filter(com.customtab.tab.TabModule.class::isInstance)
                                .map(com.customtab.tab.TabModule.class::cast)
                                .ifPresent(com.customtab.tab.TabModule::applyConfig);
                        sender.sendMessage(Component.text(PREFIX + "Restored " + result.applied().size()
                                + " files from " + backup, NamedTextColor.GREEN));
                    }));
            return;
        }
        if (action.equals("apply")) {
            if (args.length < 3) {
                sender.sendMessage(Component.text(PREFIX + "Usage: /customtab preset apply <name>",
                        NamedTextColor.GRAY));
                return;
            }
            String name = args[2].toLowerCase(Locale.ROOT);
            sender.sendMessage(Component.text(PREFIX + "Applying preset '" + name + "'...", NamedTextColor.GRAY));
            module.get().applyAsync(name, result -> plugin.getServer().getScheduler()
                    .runTask(plugin, () -> {
                        if (!result.ok()) {
                            sender.sendMessage(Component.text(PREFIX + "Preset failed: " + result.error(),
                                    NamedTextColor.RED));
                            return;
                        }
                        // Re-read the files the preset just wrote; a rejected config must be
                        // reported instead of silently keeping the old one.
                        var reloaded = plugin.tabConfigService().reloadAndApply();
                        if (!reloaded.ok()) {
                            sender.sendMessage(Component.text(PREFIX + "Preset written but config was "
                                    + "rejected, previous TAB stays active: " + reloaded.error(),
                                    NamedTextColor.RED));
                            return;
                        }
                        plugin.modules().find("tab").filter(com.customtab.tab.TabModule.class::isInstance)
                                .map(com.customtab.tab.TabModule.class::cast)
                                .ifPresent(com.customtab.tab.TabModule::applyConfig);
                        sender.sendMessage(Component.text(PREFIX + "Preset applied (backup: "
                                + result.backupDir() + ")", NamedTextColor.GREEN));
                    }));
            return;
        }
        sender.sendMessage(Component.text(PREFIX + "Usage: /customtab preset <list|apply|restore>",
                NamedTextColor.GRAY));
    }

    private java.util.Optional<com.customtab.pack.PackModule> packModule() {
        return plugin.modules().find("pack")
                .filter(com.customtab.pack.PackModule.class::isInstance)
                .map(com.customtab.pack.PackModule.class::cast);
    }

    private boolean has(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        sender.sendMessage(Component.text(PREFIX + "No permission: " + permission, NamedTextColor.RED));
        return false;
    }

    private void sendPreviewLines(CommandSender sender, String markup) {
        for (String line : markup.split("\n", -1)) {
            sender.sendMessage(Component.text(" | ", NamedTextColor.DARK_GRAY)
                    .append(com.customtab.render.MiniMessages.parse(line)));
        }
    }

    private static NamedTextColor colorOf(ModuleHealth health) {
        return switch (health.state()) {
            case RUNNING -> NamedTextColor.GREEN;
            case DISABLED -> NamedTextColor.YELLOW;
            case FAILED -> NamedTextColor.RED;
        };
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text(PREFIX + "Commands:", NamedTextColor.AQUA));
        sender.sendMessage(Component.text(" /customtab info | modules | validate", NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" /customtab reload | diagnose | performance | preview", NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" /customtab image list|build <name> [width]", NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" /customtab pack build|status", NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" /customtab anim list|reload", NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" /customtab preset list|apply <name>|restore [backup]",
                NamedTextColor.GRAY));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            return matches(SUBCOMMANDS, args[0]);
        }
        if (args.length == 2) {
            return switch (args[0].toLowerCase(Locale.ROOT)) {
                case "image" -> matches(IMAGE_SUBCOMMANDS, args[1]);
                case "pack" -> matches(PACK_SUBCOMMANDS, args[1]);
                case "anim" -> matches(List.of("list", "reload"), args[1]);
                case "preset" -> matches(List.of("list", "apply", "restore"), args[1]);
                default -> List.of();
            };
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("pack") && args[1].equalsIgnoreCase("use")) {
            var module = packModule();
            if (module.isEmpty() || module.get().manager() == null) {
                return List.of();
            }
            return module.get().manager().versions().list().stream()
                    .map(version -> Long.toString(version.version()))
                    .filter(version -> version.startsWith(args[2]))
                    .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("preset")) {
            var module = plugin.modules().find("presets")
                    .filter(com.customtab.preset.PresetModule.class::isInstance)
                    .map(com.customtab.preset.PresetModule.class::cast);
            if (module.isEmpty() || module.get().service() == null) {
                return List.of();
            }
            if (args[1].equalsIgnoreCase("apply")) {
                return matches(module.get().service().bundled(), args[2]);
            }
            if (args[1].equalsIgnoreCase("restore")) {
                return matches(module.get().backups(), args[2]);
            }
        }
        return List.of();
    }

    private static List<String> matches(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String option : options) {
            if (option.startsWith(lower)) {
                result.add(option);
            }
        }
        return result;
    }
}
