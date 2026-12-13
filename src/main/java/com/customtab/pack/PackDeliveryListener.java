package com.customtab.pack;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Logger;

import org.bukkit.event.Event;
import org.bukkit.event.Listener;
import org.bukkit.plugin.EventExecutor;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Bridges Paper's resource pack status event into {@link PackDelivery}.
 *
 * <p>The event class and its accessors differ between Paper builds, so the listener registers
 * itself dynamically by class name and reads the status through reflection. A missing event class
 * simply means "status unknown": delivery stays best-effort and images fall back to text.
 */
public final class PackDeliveryListener implements Listener {

    private final PackDelivery delivery;
    private static final Logger LOGGER = Logger.getLogger("CustomTAB");

    public PackDeliveryListener(PackDelivery delivery) {
        this.delivery = delivery;
    }

    /** Registers the executor when the server has the event; returns true when hooked. */
    public boolean register(JavaPlugin plugin) {
        Class<? extends Event> eventClass;
        try {
            @SuppressWarnings("unchecked")
            Class<? extends Event> resolved = (Class<? extends Event>)
                    Class.forName("io.papermc.paper.event.player.PlayerResourcePackStatusEvent");
            eventClass = resolved;
        } catch (ClassNotFoundException e) {
            LOGGER.info("Resource pack status event is not available; pack status stays unknown.");
            return false;
        }
        EventExecutor executor = (listener, event) -> handle(event);
        plugin.getServer().getPluginManager()
                .registerEvent(eventClass, this, org.bukkit.event.EventPriority.MONITOR, executor, plugin, false);
        return true;
    }

    private void handle(Event event) {
        try {
            Method getId = event.getClass().getMethod("getId");
            Method getPlayer = event.getClass().getMethod("getPlayer");
            Method getStatus = event.getClass().getMethod("getStatus");
            UUID playerId = ((org.bukkit.entity.Player) getPlayer.invoke(event)).getUniqueId();
            Object status = getStatus.invoke(event);
            delivery.onStatus((UUID) getId.invoke(event), playerId, map(status.toString()));
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.fine("Could not read resource pack status: " + e);
        }
    }

    static PackDelivery.Status map(String statusName) {
        String name = statusName.toUpperCase(Locale.ROOT);
        if (name.contains("ACCEPTED")) {
            return PackDelivery.Status.ACCEPTED;
        }
        if (name.contains("DECLINED")) {
            return PackDelivery.Status.DECLINED;
        }
        if (name.contains("FAILED") || name.contains("INVALID")) {
            return PackDelivery.Status.FAILED;
        }
        return PackDelivery.Status.SENT;
    }
}
