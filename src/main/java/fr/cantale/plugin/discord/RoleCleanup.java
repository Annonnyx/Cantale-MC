package fr.cantale.plugin.discord;

import java.sql.*;
import java.util.*;

import static fr.cantale.plugin.discord.BotStore.update;

/** Le retrait est inscrit dans la même transaction que la déliaison. */
public final class RoleCleanup {
    private RoleCleanup() {}
    public record Removal(String id, String discord) {}

    static void initialize(Connection db) throws SQLException {
        update(db,"""
                CREATE TABLE IF NOT EXISTS bot_unlink(
                    job_id VARCHAR(40) PRIMARY KEY, discord_id VARCHAR(32) NOT NULL, next_ms BIGINT NOT NULL)
                """);
    }

    public static void enqueue(Connection db, String discord) throws SQLException {
        update(db,"INSERT INTO bot_unlink(job_id,discord_id,next_ms) VALUES(?,?,0)",UUID.randomUUID().toString(),discord);
    }

    public static void cancel(Connection db,String discord) throws SQLException {
        update(db,"DELETE FROM bot_unlink WHERE discord_id=?",discord);
    }

    public static List<Removal> reserve(Connection db,long now) throws SQLException {
        List<Removal> jobs=new ArrayList<>();
        try (var stmt=db.prepareStatement("SELECT job_id,discord_id FROM bot_unlink WHERE next_ms<=? ORDER BY next_ms LIMIT 10")) {
            stmt.setLong(1,now);
            try (var rs=stmt.executeQuery()) { while(rs.next()) jobs.add(new Removal(rs.getString(1),rs.getString(2))); }
        }
        List<Removal> owned=new ArrayList<>();
        for (Removal job:jobs) {
            if (update(db,"""
                    UPDATE bot_unlink SET next_ms=? WHERE job_id=? AND next_ms<=?
                    AND NOT EXISTS (SELECT 1 FROM discord_links WHERE discord_id=?)
                    """,now+300000,job.id,now,job.discord)==1) owned.add(job);
        }
        return owned;
    }

    public static boolean pending(Connection db,Removal job) throws SQLException {
        try (var stmt=db.prepareStatement("""
                SELECT job_id FROM bot_unlink WHERE job_id=? AND NOT EXISTS
                (SELECT 1 FROM discord_links WHERE discord_id=?)
                """)) {
            stmt.setString(1,job.id); stmt.setString(2,job.discord);
            try (var rs=stmt.executeQuery()) { return rs.next(); }
        }
    }

    public static int complete(Connection db,Removal job) throws SQLException {
        return update(db,"DELETE FROM bot_unlink WHERE job_id=?",job.id);
    }
}
