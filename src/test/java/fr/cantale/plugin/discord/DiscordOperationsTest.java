package fr.cantale.plugin.discord;

import fr.cantale.plugin.discord.tasks.DailyLeaderboardTask;
import java.time.Instant;
import java.util.Set;
import net.dv8tion.jda.api.entities.ApplicationInfo;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DiscordOperationsTest {
    @Test void privilegedIntentsRequireActualFlags() {
        var limited = DiscordCapabilities.allowed(Set.of());
        assertFalse(limited.contains(GatewayIntent.GUILD_MEMBERS));
        assertFalse(limited.contains(GatewayIntent.MESSAGE_CONTENT));
        var verified = DiscordCapabilities.allowed(Set.of(ApplicationInfo.Flag.GATEWAY_GUILD_MEMBERS,
                ApplicationInfo.Flag.GATEWAY_MESSAGE_CONTENT_LIMITED));
        assertTrue(verified.contains(GatewayIntent.GUILD_MEMBERS));
        assertTrue(verified.contains(GatewayIntent.MESSAGE_CONTENT));
        var members = DiscordCapabilities.allowed(Set.of(ApplicationInfo.Flag.GATEWAY_GUILD_MEMBERS_LIMITED));
        assertTrue(members.contains(GatewayIntent.GUILD_MEMBERS));
        assertFalse(members.contains(GatewayIntent.MESSAGE_CONTENT));
    }

    @Test void publicationFollowsParisClockOnBothTimeChanges() {
        assertNull(DailyLeaderboardTask.publicationDay(Instant.parse("2026-03-29T15:59:59Z")));
        assertEquals("2026-03-29",DailyLeaderboardTask.publicationDay(Instant.parse("2026-03-29T16:00:00Z")));
        assertNull(DailyLeaderboardTask.publicationDay(Instant.parse("2026-10-25T16:59:59Z")));
        assertEquals("2026-10-25",DailyLeaderboardTask.publicationDay(Instant.parse("2026-10-25T17:00:00Z")));
        assertNull(DailyLeaderboardTask.publicationDay(Instant.parse("2026-10-25T18:00:00Z")));
    }
}
