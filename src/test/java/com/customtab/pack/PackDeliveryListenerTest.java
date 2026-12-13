package com.customtab.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PackDeliveryListenerTest {

    @Test
    void mapsPaperStatusNames() {
        assertEquals(PackDelivery.Status.ACCEPTED, PackDeliveryListener.map("ACCEPTED"));
        assertEquals(PackDelivery.Status.DECLINED, PackDeliveryListener.map("DECLINED"));
        assertEquals(PackDelivery.Status.FAILED, PackDeliveryListener.map("FAILED_DOWNLOAD"));
        assertEquals(PackDelivery.Status.FAILED, PackDeliveryListener.map("INVALID_URL"));
        assertEquals(PackDelivery.Status.SENT, PackDeliveryListener.map("SUCCESSFULLY_LOADED"));
    }
}
