package fr.cantale.plugin.discord;

import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import static fr.cantale.plugin.discord.BotStore.update;

/** Exclusivement pour notifications métier, jamais pour le chat ou les MP. */
public final class DiscordOutbox {
    public record Notice(String id, long channel, String kind, int color, String title, String body,
                         long created, int attempts, boolean uncertain) {
        String marker() { return "Cantale · " + id; }
    }

    private final DiscordBot bot;
    private final java.util.logging.Logger log;
    public DiscordOutbox(DiscordBot bot, java.util.logging.Logger log) { this.bot=bot; this.log=log; }

    static void initialize(Connection c) throws SQLException {
        try (var s=c.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS bot_outbox(
                    notice_id VARCHAR(40) PRIMARY KEY, guild_id BIGINT NOT NULL, channel_id BIGINT NOT NULL,
                    kind VARCHAR(32) NOT NULL, color_value INT NOT NULL, title VARCHAR(256) NOT NULL, body TEXT NOT NULL,
                    created_ms BIGINT NOT NULL, expires_ms BIGINT NOT NULL, next_try BIGINT NOT NULL,
                    attempts INT NOT NULL DEFAULT 0, uncertain INT NOT NULL DEFAULT 0, delivered INT NOT NULL DEFAULT 0)
                """);
        }
    }

    public static boolean enqueue(Connection c,long guild,long channel,String kind,int color,String title,String body,long now)
            throws SQLException {
        long ttl = kind.equals("wanted") ? 300000 : 43200000;
        String signature = guild + "/" + channel + "/" + kind + "/" + title + "/" + body + "/" + now/60000;
        String id = UUID.nameUUIDFromBytes(signature.getBytes(StandardCharsets.UTF_8)).toString();
        return enqueueOnce(c,guild,channel,kind,color,title,body,now,id,ttl);
    }

    static boolean enqueueCommit(Connection c,long guild,long channel,String sha,String title,String body,long now)
            throws SQLException {
        String id = UUID.nameUUIDFromBytes((guild + "/github/" + sha).getBytes(StandardCharsets.UTF_8)).toString();
        return enqueueOnce(c,guild,channel,"github",0x238636,title,body,now,id,30L*86400000);
    }

    private static boolean enqueueOnce(Connection c,long guild,long channel,String kind,int color,String title,
                                       String body,long now,String id,long ttl) throws SQLException {
        try {
            return update(c,"""
                    INSERT INTO bot_outbox(notice_id,guild_id,channel_id,kind,color_value,title,body,created_ms,expires_ms,next_try)
                    VALUES(?,?,?,?,?,?,?,?,?,?)
                    """,id,guild,channel,kind,color,title.substring(0,Math.min(title.length(),256)),
                    body.substring(0,Math.min(body.length(),4096)),now,now+ttl,now)==1;
        } catch (SQLException e) { if (BotStore.duplicate(e)) return false; throw e; }
    }

    public static List<Notice> reserve(Connection c,long guild,long now) throws SQLException {
        List<Notice> ready = new ArrayList<>();
        try (var s=c.prepareStatement("""
                SELECT notice_id,channel_id,kind,color_value,title,body,created_ms,attempts,uncertain FROM bot_outbox
                WHERE guild_id=? AND delivered=0 AND expires_ms>? AND next_try<=? AND attempts<6 ORDER BY created_ms LIMIT 8
                """)) {
            s.setLong(1,guild); s.setLong(2,now); s.setLong(3,now);
            try (var rs=s.executeQuery()) {
                while(rs.next()) ready.add(new Notice(rs.getString(1),rs.getLong(2),rs.getString(3),rs.getInt(4),
                        rs.getString(5),rs.getString(6),rs.getLong(7),rs.getInt(8),rs.getInt(9)!=0));
            }
        }
        var owned = new ArrayList<Notice>();
        for (var n:ready) if (update(c,"""
                UPDATE bot_outbox SET attempts=attempts+1,next_try=?,uncertain=1
                WHERE notice_id=? AND delivered=0 AND attempts=? AND next_try<=?
                """,now+(60000L<<n.attempts),n.id,n.attempts,now)==1) owned.add(n);
        return owned;
    }

    public void pump() {
        if (!bot.isConnected() || !bot.controls().state().on("notices")) return;
        bot.store().submit("file Discord",c -> reserve(c,bot.getConfig().getGuildId(),System.currentTimeMillis()),
                batch -> batch.forEach(this::send), () -> {});
    }

    private void send(Notice n) {
        try {
            var channel=bot.getJda().getChannelById(GuildMessageChannel.class,n.channel);
            if (channel==null || !channel.canTalk() || channel.getGuild().getIdLong()!=bot.getConfig().getGuildId()
                    || n.kind.equals("sanction") && (!(channel instanceof TextChannel staff) || !DiscordChannels.staffOnly(staff,bot.getConfig()))) {
                retry(n,n.uncertain);
                return;
            }
            if (!n.uncertain) { publish(channel,n); return; }
            channel.getHistory().retrievePast(100).queue(messages -> {
                if (messages.stream().anyMatch(m -> m.getAuthor().equals(bot.getJda().getSelfUser())
                        && m.getEmbeds().stream().anyMatch(e -> e.getFooter()!=null && n.marker().equals(e.getFooter().getText())))) {
                    done(n);
                } else if (messages.size()<100 || messages.getLast().getTimeCreated().toInstant().toEpochMilli()<=n.created) {
                    publish(channel,n);
                } else retry(n,true);
            }, failure -> retry(n,true));
        } catch (RuntimeException error) { retry(n,n.uncertain); }
    }

    private void publish(GuildMessageChannel channel,Notice n) {
        var embed=new EmbedBuilder().setTitle(n.title).setDescription(n.body).setColor(n.color).setFooter(n.marker())
                .setTimestamp(java.time.Instant.ofEpochMilli(n.created)).build();
        channel.sendMessageEmbeds(embed).setAllowedMentions(Set.of()).queue(ok -> done(n),error -> retry(n,true));
    }

    private void retry(Notice n,boolean uncertain) {
        log.warning("[Discord] " + n.kind + " · salon " + n.channel + " · tentative " + (n.attempts+1) + "/6");
        if (!uncertain) bot.store().write(n.kind,db -> update(db,
                "UPDATE bot_outbox SET uncertain=0 WHERE notice_id=? AND attempts=?",n.id,n.attempts+1));
    }

    private void done(Notice n) {
        bot.store().write(n.kind,db -> update(db,"UPDATE bot_outbox SET delivered=1,body='',title='' WHERE notice_id=?",n.id));
        log.fine("[Discord] Notification livrée · " + n.kind);
    }
}
