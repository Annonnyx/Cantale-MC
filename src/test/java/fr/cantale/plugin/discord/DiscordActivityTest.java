package fr.cantale.plugin.discord;

import java.sql.DriverManager;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static fr.cantale.plugin.discord.ActivityStore.*;

class DiscordActivityTest {
    @Test void splitAtParisMidnightAndHandleSummerTime() {
        var counters = new HashMap<Key,Counts>();
        long start = Instant.parse("2026-03-28T22:59:58Z").toEpochMilli();
        DiscordActivity.accrue(counters, "1", start, Instant.parse("2026-03-29T22:00:01Z").toEpochMilli());
        assertEquals(2_000, counters.get(new Key("1", LocalDate.of(2026,3,28))).voiceMs());
        assertEquals(23 * 3_600_000, counters.get(new Key("1", LocalDate.of(2026,3,29))).voiceMs());
        assertEquals(1_000, counters.get(new Key("1", LocalDate.of(2026,3,30))).voiceMs());
    }

    @Test void duplicateDeliveriesRetriesAndGuildIsolation() throws Exception {
        var activity = new DiscordActivity(null, null);
        long now = Instant.parse("2026-05-01T10:00:00Z").toEpochMilli();
        String id = "1555555555555555555";
        activity.message(11,id,now);
        activity.message(11,id,now);
        activity.quiz(22,id,true,now);
        activity.quiz(22,id,false,now);
        activity.quiz(33,id,false,now);
        var batch = activity.snapshot(null, now);
        assertEquals(new Counts(1,0,2,1),batch.get(new Key(id,day(now))));
        assertTrue(activity.snapshot(null,now).isEmpty());
        try (var db = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            initialize(db);
            initialize(db);
            write(db,"one",batch,now,0);
            write(db,"one",batch,now+1,2);
            write(db,"two",batch,now,1);
            try (var q = db.createStatement(); var rs = q.executeQuery("""
                    SELECT * FROM discord_activity_daily JOIN discord_activity_status USING(guild_id)
                    WHERE guild_id='one'""")) {
                assertTrue(rs.next());
                assertEquals(2,rs.getInt("messages"));
                assertEquals(4,rs.getInt("attempts"));
                assertEquals(2,rs.getInt("correct"));
                assertEquals(now,rs.getLong("since_ms"));
                assertEquals(now+1,rs.getLong("updated_ms"));
                assertEquals(2,rs.getInt("in_voice"));
                assertEquals(id,rs.getString("member_id"));
                assertFalse(rs.next());
            }
            write(db,"one",java.util.Map.of(),now+91L*86400000,0);
            try (var q = db.createStatement(); var rs = q.executeQuery("SELECT * FROM discord_activity_daily")) {
                assertTrue(rs.next());
                assertEquals("two",rs.getString("guild_id"));
                assertFalse(rs.next());
            }
        }
    }
}
