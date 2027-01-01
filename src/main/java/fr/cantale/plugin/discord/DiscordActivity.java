package fr.cantale.plugin.discord;

import fr.cantale.plugin.discord.host.DiscordHost;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceUpdateEvent;
import net.dv8tion.jda.api.events.session.SessionDisconnectEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

import static fr.cantale.plugin.discord.ActivityStore.*;

/** Une passerelle par guilde. Échantillonnage de secours après redémarrage ou reconnexion. */
public final class DiscordActivity extends ListenerAdapter {
    private final DiscordHost host;
    private final DiscordConfig config;
    private final DiscordDelivery seen = new DiscordDelivery(Clock.systemUTC());
    private final Map<Key, Counts> pending = new HashMap<>();
    private final Map<String, Long> connected = new HashMap<>();
    private boolean closed;

    DiscordActivity(DiscordHost host, DiscordConfig config) {
        this.host = host;
        this.config = config;
    }

    synchronized void message(long id, String member, long time) {
        if (!closed && seen.accept(id))
            pending.merge(new Key(member, day(time)), new Counts(1, 0, 0, 0), Counts::plus);
    }

    public synchronized void quiz(long message, String member, boolean correct, long time) {
        if (!closed && seen.accept(message))
            pending.merge(new Key(member, day(time)), new Counts(0, 0, 1, correct ? 1 : 0), Counts::plus);
    }

    private boolean eligible(Member member, AudioChannel channel) {
        if (channel == null || member.getUser().isBot()) return false;
        Guild guild = channel.getGuild();
        if (guild.getIdLong() != config.getGuildId() || channel.equals(guild.getAfkChannel())) return false;
        var verified = guild.getRoleById(config.getVerifiedRoleId());
        return guild.getPublicRole().hasPermission(channel, Permission.VIEW_CHANNEL, Permission.VOICE_CONNECT)
                || (verified != null && verified.hasPermission(channel, Permission.VIEW_CHANNEL, Permission.VOICE_CONNECT));
    }

    @Override public synchronized void onGuildVoiceUpdate(GuildVoiceUpdateEvent event) {
        if (closed || event.getGuild().getIdLong() != config.getGuildId()) return;
        long now = System.currentTimeMillis();
        String id = event.getMember().getId();
        Long start = connected.remove(id);
        if (start != null) accrue(pending, id, start, now);
        if (eligible(event.getMember(), event.getChannelJoined())) connected.put(id, now);
    }

    @Override public synchronized void onSessionDisconnect(SessionDisconnectEvent event) {
        checkpoint(System.currentTimeMillis());
        connected.clear();
    }

    static void accrue(Map<Key, Counts> totals, String id, long start, long end) {
        while (start < end) {
            var date = day(start);
            long until = Math.min(end, date.plusDays(1).atStartOfDay(PARIS).toInstant().toEpochMilli());
            totals.merge(new Key(id, date), new Counts(0, until - start, 0, 0), Counts::plus);
            start = until;
        }
    }

    private void checkpoint(long now) {
        connected.forEach((id, start) -> accrue(pending, id, start, now));
        connected.clear();
    }

    // Appelé sur le planificateur asynchrone, jamais sur le thread JDA.
    synchronized Map<Key, Counts> snapshot(Guild guild, long now) {
        checkpoint(now);
        if (guild != null) {
            for (var state : guild.getVoiceStates()) {
                if (state.inAudioChannel() && eligible(state.getMember(), state.getChannel()))
                    connected.put(state.getMember().getId(), now);
            }
        }
        var batch = Map.copyOf(pending);
        pending.clear();
        return batch;
    }

    private final Object writer = new Object();

    void flush(JDA jda, boolean stop) {
        synchronized (writer) {
            long now = System.currentTimeMillis();
            Map<Key, Counts> batch;
            int voice;
            synchronized (this) {
                if (closed) return;
                Guild guild = jda != null && jda.getStatus() == JDA.Status.CONNECTED
                        ? jda.getGuildById(config.getGuildId()) : null;
                if (guild == null && !stop) return;
                closed = stop;
                batch = snapshot(stop ? null : guild, now);
                voice = connected.size();
            }
            try (var db = host.getDatabaseManager().getConnection()) {
                if (db == null) throw new java.sql.SQLException();
                ActivityStore.write(db, Long.toString(config.getGuildId()), batch, now, voice);
            } catch (Exception error) {
                synchronized (this) {
                    batch.forEach((key, delta) -> pending.merge(key, delta, Counts::plus));
                }
                host.getLogger().warning("[Discord] Compteurs non synchronisés · " + error.getClass().getSimpleName());
            }
        }
    }
}
