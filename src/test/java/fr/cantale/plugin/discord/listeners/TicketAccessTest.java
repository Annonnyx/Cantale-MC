package fr.cantale.plugin.discord.listeners;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TicketAccessTest {
    @Test
    void ownerCanCloseButOnlyStaffCanReopen() {
        assertTrue(TicketListener.authorized(false, "123", "123", false));
        assertFalse(TicketListener.authorized(false, "123", "1234", false));
        assertFalse(TicketListener.authorized(false, "123", "123", true));
        assertFalse(TicketListener.authorized(false, "123", null, false));
        assertTrue(TicketListener.authorized(true, "123", "1234", false));
        assertTrue(TicketListener.authorized(true, "123", null, true));
    }
}
