package fr.cantale.plugin.discord;

import com.google.gson.Gson;
import fr.cantale.plugin.database.SqlTransaction;
import java.sql.*;
import java.util.*;

import static fr.cantale.plugin.discord.BotStore.update;

/** Le tirage figé, les reçus de lots et l'édition du message ont des reprises indépendantes. */
public final class GiveawayStore {
    private static final Gson JSON = new Gson();
    public record Reward(String type, String value, int quantity) {}
    public record Draw(String id, String channel, int participants, List<String> winners, List<Reward> rewards) {}
    private GiveawayStore() {}

    static void initialize(Connection c) throws SQLException {
        try (var s=c.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS bot_draw(
                    message_id VARCHAR(24) PRIMARY KEY, channel_id VARCHAR(24) NOT NULL, guild_id VARCHAR(24) NOT NULL,
                    ends_ms BIGINT NOT NULL, slots INTEGER NOT NULL, rewards TEXT NOT NULL, result_json TEXT,
                    next_try BIGINT NOT NULL DEFAULT 0, attempts INTEGER NOT NULL DEFAULT 0, published INTEGER NOT NULL DEFAULT 0)
                """);
            s.execute("""
                CREATE TABLE IF NOT EXISTS bot_participant(
                    message_id VARCHAR(24) NOT NULL, discord_id VARCHAR(24) NOT NULL, PRIMARY KEY(message_id,discord_id))
                """);
            s.execute("""
                CREATE TABLE IF NOT EXISTS bot_prize(
                    message_id VARCHAR(24) NOT NULL, discord_id VARCHAR(24) NOT NULL, slot_no INTEGER NOT NULL,
                    recipient VARCHAR(36), PRIMARY KEY(message_id,discord_id,slot_no))
                """);
        }
    }

    public static boolean open(Connection c, String guild, String channel, String id, long ends, int slots,
                               List<Reward> rewards) throws SQLException {
        if (rewards.isEmpty() || slots < 1) throw new IllegalArgumentException();
        return update(c,"INSERT INTO bot_draw(guild_id,channel_id,message_id,ends_ms,slots,rewards) VALUES(?,?,?,?,?,?)",
                guild,channel,id,ends,slots,JSON.toJson(rewards))==1;
    }

    public static int join(Connection c, String id, String user, long now) throws SQLException {
        return SqlTransaction.execute(c, () -> {
            // Le premier UPDATE verrouille le même concours que la clôture, y compris sur SQLite.
            if (update(c,"UPDATE bot_draw SET ends_ms=ends_ms WHERE message_id=? AND ends_ms>? AND result_json IS NULL",
                    id,now)!=1) return -1;
            try { update(c,"INSERT INTO bot_participant(message_id,discord_id) VALUES(?,?)",id,user); }
            catch (SQLException e) { if (BotStore.duplicate(e)) return 0; throw e; }
            try (var stmt=c.prepareStatement("SELECT COUNT(*) FROM bot_participant WHERE message_id=?")) {
                stmt.setString(1,id);
                try (var rs=stmt.executeQuery()) { rs.next(); return rs.getInt(1); }
            }
        });
    }

    public static List<String> due(Connection c, String guild, long now) throws SQLException {
        var ids = new ArrayList<String>();
        try (var stmt=c.prepareStatement("""
                SELECT message_id FROM bot_draw WHERE guild_id=? AND ends_ms<=? AND next_try<=?
                AND published=0 AND attempts<8 ORDER BY ends_ms LIMIT 8
                """)) {
            stmt.setString(1,guild); stmt.setLong(2,now); stmt.setLong(3,now);
            try (var rs=stmt.executeQuery()) { while(rs.next()) ids.add(rs.getString(1)); }
        }
        return ids;
    }

    public static Draw close(Connection c, String id, long now) throws SQLException {
        return SqlTransaction.execute(c, () -> {
            if (update(c,"""
                    UPDATE bot_draw SET next_try=?,attempts=attempts+1 WHERE message_id=? AND ends_ms<=?
                    AND next_try<=? AND published=0 AND attempts<8
                    """,now+120000,id,now,now)!=1) return null;
            int slots;
            String channel;
            List<Reward> rewards;
            try (var stmt=c.prepareStatement("SELECT result_json,slots,channel_id,rewards FROM bot_draw WHERE message_id=?")) {
                stmt.setString(1,id);
                try (var rs=stmt.executeQuery()) {
                    rs.next();
                    String frozen=rs.getString(1);
                    if (frozen!=null) return JSON.fromJson(frozen,Draw.class);
                    slots=rs.getInt(2); channel=rs.getString(3);
                    rewards=List.of(JSON.fromJson(rs.getString(4),Reward[].class));
                }
            }
            List<String> users=new ArrayList<>();
            try (var stmt=c.prepareStatement("SELECT discord_id FROM bot_participant WHERE message_id=?")) {
                stmt.setString(1,id);
                try (var rs=stmt.executeQuery()) { while(rs.next()) users.add(rs.getString(1)); }
            }
            Collections.shuffle(users,new java.security.SecureRandom());
            Draw draw=new Draw(id,channel,users.size(),List.copyOf(users.subList(0,Math.min(slots,users.size()))),rewards);
            update(c,"UPDATE bot_draw SET result_json=? WHERE message_id=?",JSON.toJson(draw),id);
            for (var winner:draw.winners()) for (int i=0;i<rewards.size();i++)
                update(c,"INSERT INTO bot_prize(message_id,discord_id,slot_no) VALUES(?,?,?)",id,winner,i);
            return draw;
        });
    }

    public static int deliver(Connection c, String guild, long now) throws SQLException {
        record Prize(String message,String discord,int slot,String uuid,Reward reward) {}
        var prizes=new ArrayList<Prize>();
        try (var stmt=c.prepareStatement("""
                SELECT p.message_id,p.discord_id,p.slot_no,l.uuid,d.rewards FROM bot_prize p
                JOIN bot_draw d ON p.message_id=d.message_id JOIN discord_links l ON l.discord_id=p.discord_id
                WHERE d.guild_id=? AND p.recipient IS NULL ORDER BY d.ends_ms LIMIT 64
                """)) {
            stmt.setString(1,guild);
            try (var rs=stmt.executeQuery()) {
                while(rs.next()) prizes.add(new Prize(rs.getString(1),rs.getString(2),rs.getInt(3),rs.getString(4),
                        JSON.fromJson(rs.getString(5),Reward[].class)[rs.getInt(3)]));
            }
        }
        int count=0;
        for (var p:prizes) count+=SqlTransaction.execute(c, () -> {
            if (update(c,"""
                    UPDATE bot_prize SET recipient=? WHERE message_id=? AND discord_id=? AND slot_no=? AND recipient IS NULL
                    AND EXISTS (SELECT 1 FROM discord_links WHERE discord_id=? AND uuid=?)
                    """,p.uuid,p.message,p.discord,p.slot,p.discord,p.uuid)!=1) return 0;
            return update(c,"INSERT INTO pending_rewards(player_uuid,reward_type,reward_value,quantity,claimed,created_at) VALUES(?,?,?,?,0,?)",
                    p.uuid,p.reward.type(),p.reward.value(),p.reward.quantity(),now/1000);
        });
        return count;
    }
}
