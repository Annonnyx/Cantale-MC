package fr.cantale.plugin.events;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinigameRulesTest {

    @Test
    void eveningWindowAndScheduleAreParisBased() {
        ZoneId paris = ZoneId.of("Europe/Paris");
        ZonedDateTime open = ZonedDateTime.of(2026, 12, 30, 20, 30, 0, 0, paris);
        ZonedDateTime closed = ZonedDateTime.of(2026, 12, 30, 22, 30, 0, 0, paris);
        assertTrue(MinigameRules.eveningWindow(open));
        assertFalse(MinigameRules.eveningWindow(closed));
        assertTrue(MinigameRules.scheduledEveningDay(DayOfWeek.WEDNESDAY));
        assertTrue(MinigameRules.weekendTournamentDay(DayOfWeek.SATURDAY));
        assertTrue(MinigameRules.keepInventory());
        assertTrue(MinigameRules.cantalameForbidden());
        assertEquals(18 * 60, MinigameRules.durationSeconds(MinigameType.KOTH));
        assertTrue(MinigameRules.afk(0, 45));
        assertFalse(MinigameRules.afk(10, 20));
    }
}
