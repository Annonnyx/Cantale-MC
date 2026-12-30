package fr.cantale.plugin.discord.tasks;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BumpReminderTaskTest {
    @Test void onlySuccessReschedules() {
        assertTrue(BumpReminderTask.confirmed("Bump done!"));
        assertTrue(BumpReminderTask.confirmed("Bump effectué !"));
        assertFalse(BumpReminderTask.confirmed(null));
        assertFalse(BumpReminderTask.confirmed("You must wait before you can bump"));
        assertFalse(BumpReminderTask.confirmed("/bump"));
        assertEquals(7260L, BumpReminderTask.PERIOD_TICKS/20);
    }
}
