package com.customtab.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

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
            List.of("info", "modules", "reload", "validate", "diagnose", "performance");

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
            default -> {
                sender.sendMessage(Component.text(PREFIX + "Unknown subcommand: " + args[0], NamedTextColor.RED));
                sendHelp(sender);
            }
        }
        return true;
    }

    private void info(CommandSender sender) {
        JavaPlugin javaPlugin = plugin;
        sender.sendMessage(Component.text(PREFIX + "CUSTOMTAB v" + javaPlugin.getPluginMeta().getVersion(),
                NamedTextColor.AQUA));
        sender.sendMessage(Component.text("Modules: " + String.join(", ", plugin.modules().ids()),
                NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Server: " + javaPlugin.getServer().getName() + " "
                + javaPlugin.getServer().getVersion(), NamedTextColor.GRAY));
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
        if (attempt.ok()) {
            plugin.applyConfig(attempt.config());
            sender.sendMessage(Component.text(PREFIX + "Configuration reloaded.", NamedTextColor.GREEN));
        } else {
            sender.sendMessage(Component.text(PREFIX + "Reload rejected, previous config stays active: "
                    + attempt.error(), NamedTextColor.RED));
        }
    }

    private void validate(CommandSender sender) {
        ConfigService.Attempt attempt = plugin.configService().validate();
        if (attempt.ok()) {
            sender.sendMessage(Component.text(PREFIX + "Configuration is valid.", NamedTextColor.GREEN));
        } else {
            sender.sendMessage(Component.text(PREFIX + "Configuration problems: " + attempt.error(),
                    NamedTextColor.RED));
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
    }

    private void performance(CommandSender sender) {
        if (!has(sender, "customtab.performance")) {
            return;
        }
        int interval = plugin.configService().current().update().intervalTicks();
        sender.sendMessage(Component.text(PREFIX + "Performance", NamedTextColor.AQUA));
        sender.sendMessage(Component.text(" - update interval: " + interval + " ticks", NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" - online players: " + plugin.getServer().getOnlinePlayers().size(),
                NamedTextColor.GRAY));
    }

    private boolean has(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        sender.sendMessage(Component.text(PREFIX + "No permission: " + permission, NamedTextColor.RED));
        return false;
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
        sender.sendMessage(Component.text(" /customtab reload | diagnose | performance", NamedTextColor.GRAY));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String sub : SUBCOMMANDS) {
            if (sub.startsWith(prefix)) {
                result.add(sub);
            }
        }
        return result;
    }
}
