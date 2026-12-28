package fr.cantale.plugin.siege;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WarWindowTest {

    @Test
    void parisWindowIsEighteenToTwentyTwo() {
        ZonedDateTime open = LocalDateTime.of(2026, 12, 27, 18, 0).atZone(WarWindow.PARIS);
        ZonedDateTime closed = LocalDateTime.of(2026, 12, 27, 22, 0).atZone(WarWindow.PARIS);
        ZonedDateTime morning = LocalDateTime.of(2026, 12, 27, 10, 0).atZone(WarWindow.PARIS);
        assertTrue(WarWindow.isOpen(open));
        assertFalse(WarWindow.isOpen(closed));
        assertFalse(WarWindow.isOpen(morning));
    }
}
