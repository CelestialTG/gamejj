package com.customtab.pack;

import java.util.UUID;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import io.papermc.paper.event.player.PlayerResourcePackStatusEvent;

/**
 * Bridges Paper's resource pack status events into {@link PackDelivery}.
 *
 * <p>Kept in its own class: the event exists only on Paper, so the rest of the module stays
 * independent of it.
 */
public final class PackDeliveryListener implements Listener {

    private final PackDelivery delivery;

    public PackDeliveryListener(PackDelivery delivery) {
        this.delivery = delivery;
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        PackDelivery.Status status = switch (event.getStatus()) {
            case ACCEPTED -> PackDelivery.Status.ACCEPTED;
            case DECLINED -> PackDelivery.Status.DECLINED;
            case FAILED_DOWNLOAD, INVALID_URL -> PackDelivery.Status.FAILED;
            default -> PackDelivery.Status.SENT;
        };
        delivery.onStatus(event.getId(), playerId, status);
    }
}
