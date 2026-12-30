package fr.cantale.plugin.discord.listeners;

import fr.cantale.plugin.discord.DiscordConfig;
import fr.cantale.plugin.discord.BotControls;
import fr.cantale.plugin.discord.ModerationFilter;
import fr.cantale.plugin.discord.ModerationFilter.Violation;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleAddEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleRemoveEvent;
import net.dv8tion.jda.api.events.message.MessageDeleteEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.message.MessageUpdateEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import fr.cantale.plugin.discord.host.DiscordHost;
import fr.cantale.plugin.discord.DiscordChannels;
import fr.cantale.plugin.discord.DiscordDelivery;
import fr.cantale.plugin.discord.SupportHistory;
import java.util.function.Consumer;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Filtrage avant relais, sans copie des conversations dans les journaux. */
public class ModListener extends ListenerAdapter {

    private final DiscordHost plugin;
    private final DiscordConfig config;

    // ── Anti-raid ──
    private final List<Long> recentJoins = Collections.synchronizedList(new ArrayList<>());
    private final Consumer<MessageReceivedEvent> approved;
    private volatile long lockdownUntil = 0;

    // ── Message cache (delete/edit logs) ──
    private final Map<Long, CachedMessage> messageCache;

    // ── Escalade sanctions ──
    private final ModerationFilter.Spam repetitions = new ModerationFilter.Spam();
    private final java.util.concurrent.atomic.LongAdder observed = new java.util.concurrent.atomic.LongAdder();
    private final BotControls controls;
    private BotControls.State rules() { return controls.state(); }

    // Les journaux de modification ne conservent ni MP, ni texte de ticket, ni code de liaison.
    private record CachedMessage(long authorId, long channelId, int contentHash) {}

    public ModListener(DiscordHost plugin, DiscordConfig config, Consumer<MessageReceivedEvent> approved) {
        this.approved = approved;
        this.controls = plugin.getDiscordBot().controls();
        try (var conn = plugin.getDatabaseManager().getConnection()) {
            if (conn != null && rules().on("raid") && rules().on("lock"))
                lockdownUntil = DiscordDelivery.raidUntil(conn, config.getGuildId());
        } catch (java.sql.SQLException error) {
            plugin.getLogger().warning("[Discord] État anti-raid indisponible.");
        }
        this.plugin = plugin;
        this.config = config;

        this.messageCache = Collections.synchronizedMap(new LinkedHashMap<>());

        // Tâche périodique : cleanup
        plugin.runTimerAsync(
            this::cleanup, 6000L, 6000L); // toutes les 5 min
    }

    // ═════════════════════════════════════════════════════════════
    //  MESSAGE RECEIVED — toutes les protections auto
    // ═════════════════════════════════════════════════════════════

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        if (!event.isFromGuild() || event.getGuild().getIdLong() != config.getGuildId()
                || event.getAuthor().isBot() || event.getMember() == null || event.getMessage().isWebhookMessage()) return;
        Member member = event.getMember();

        Message msg = event.getMessage();
        String content = msg.getContentRaw();
        long userId = member.getIdLong();
        long now = System.currentTimeMillis();

        if (event.getChannel() instanceof TextChannel ch && DiscordChannels.eligible(ch, config))
            remember(msg.getIdLong(), new CachedMessage(userId, ch.getIdLong(), content.hashCode()));

        if (event.getChannel().getIdLong()==config.getAntiBotChannelId()) return;
        if (isStaff(member) || !rules().on("filters")) {
            approved.accept(event);
            return;
        }
        if (rules().on("raid") && rules().on("lock") && now < lockdownUntil && event.getChannel() instanceof TextChannel channel
                && DiscordChannels.eligible(channel, config)) {
            msg.delete().reason("Protection anti-raid").queue(null,
                    err -> plugin.getLogger().warning("[Discord] Modération anti-raid refusée."));
            return;
        }

        var state=rules();
        Violation failed=ModerationFilter.check(content,state);
        if (failed==null && repetitions.detect(userId+"/"+msg.getChannel().getId(),content,now,state)) {
            if (state.number("spam")==2) failed=Violation.SPAM;
            else observed.increment();
        }
        if (failed!=null) {
            sanction(msg, member, failed, state);
            return;
        }
        approved.accept(event);
    }

    // ═════════════════════════════════════════════════════════════
    //  ANTI-RAID — détection burst d'arrivées
    // ═════════════════════════════════════════════════════════════

    @Override
    public void onGuildMemberJoin(@NotNull GuildMemberJoinEvent event) {
        long now = System.currentTimeMillis();

        if (event.getGuild().getIdLong() != config.getGuildId()) return;
        // VerificationListener consigne déjà cette arrivée.
        // Anti-raid
        if (!rules().on("filters") || !rules().on("raid")) return;

        synchronized (recentJoins) {
            recentJoins.add(now);
            recentJoins.removeIf(t -> now - t > rules().number("window") * 1000L);

            if (recentJoins.size() < rules().number("joins") || now < lockdownUntil) return;
            log(event.getGuild(), "🚨 Raid détecté", Color.RED,
                    recentJoins.size() + " arrivées. Protection des salons publics : " + rules().on("lock"), null);
            recentJoins.clear();
            if (!rules().on("lock")) return;
            // Le filtrage expire sans modifier les permissions (y compris les changements du staff).
            long until = now + rules().number("duration") * 1000L;
            lockdownUntil = until;
            plugin.runAsync(() -> {
                try (var conn = plugin.getDatabaseManager().getConnection()) {
                    if (conn == null) throw new java.sql.SQLException();
                    DiscordDelivery.saveRaid(conn, plugin.getDatabaseManager().isSQLite(), config.getGuildId(), until);
                } catch (java.sql.SQLException error) {
                    plugin.getLogger().warning("[Discord] Protection active localement, échéance non persistée.");
                }
            });
        }
    }

    @Override
    public void onGuildMemberRemove(@NotNull GuildMemberRemoveEvent event) {
        log(event.getGuild(), "📤 Départ", Color.RED,
            event.getUser().getAsMention() + " a quitté le serveur.", event.getUser());
    }

    @Override
    public void onGuildMemberRoleAdd(@NotNull GuildMemberRoleAddEvent event) {
        if (!rules().on("roles")) return;
        List<Role> roles = event.getRoles();
        if (roles.isEmpty()) return;
        log(event.getGuild(), "🏷️ Rôle ajouté", Color.CYAN,
            event.getUser().getAsMention() + " → " + roles.get(0).getAsMention(), event.getUser());
    }

    @Override
    public void onGuildMemberRoleRemove(@NotNull GuildMemberRoleRemoveEvent event) {
        if (!rules().on("roles")) return;
        List<Role> roles = event.getRoles();
        if (roles.isEmpty()) return;
        log(event.getGuild(), "🏷️ Rôle retiré", Color.ORANGE,
            event.getUser().getAsMention() + " ← " + roles.get(0).getAsMention(), event.getUser());
    }

    @Override
    public void onMessageDelete(@NotNull MessageDeleteEvent event) {
        if (!event.isFromGuild() || event.getGuild().getIdLong() != config.getGuildId()) return;
        var cached = messageCache.remove(event.getMessageIdLong());
        if (cached == null || !rules().on("edits")) return;
        log(event.getGuild(), "Message supprimé", Color.GRAY,
                "<@" + cached.authorId() + "> · <#" + cached.channelId() + "> · " + event.getMessageId(),
                event.getJDA().getUserById(cached.authorId()));
    }

    @Override
    public void onMessageUpdate(@NotNull MessageUpdateEvent event) {
        if (!event.isFromGuild() || event.getAuthor().isBot() || !(event.getChannel() instanceof TextChannel ch)
                || !DiscordChannels.eligible(ch, config)) return;
        var next = new CachedMessage(event.getAuthor().getIdLong(), ch.getIdLong(),
                event.getMessage().getContentRaw().hashCode());
        var previous = remember(event.getMessageIdLong(), next);
        if (next.equals(previous)) return; // Mise à jour du seul aperçu de lien.
        var member = event.getMember();
        if (member != null && !isStaff(member)) {
            var state=rules();
            var failed=ModerationFilter.check(event.getMessage().getContentRaw(),state);
            if (failed!=null) sanction(event.getMessage(),member,failed,state);
        }
        if (!rules().on("edits")) return;
        log(event.getGuild(), "Message modifié", Color.YELLOW,
                event.getAuthor().getAsMention() + " · " + ch.getAsMention() + " · " + event.getMessageId(),
                event.getAuthor());
    }

    // ═════════════════════════════════════════════════════════════
    //  SANCTIONS & ESCALADE
    // ═════════════════════════════════════════════════════════════

    private void sanction(Message message, Member member, Violation kind, BotControls.State state) {
        String reason = switch (kind) {
            case WORD -> "Mot interdit";
            case LINK -> "Lien externe non autorisé";
            case INVITE -> "Invitation Discord interdite";
            case PING -> "Trop de mentions";
            case CAPS -> "Trop de majuscules";
            case SPAM -> "Messages répétitifs";
        };
        var store = plugin.getDiscordBot().store();
        String id = "auto/" + message.getId();
        var entry = new SupportHistory.Entry(id,member.getGuild().getId(),member.getId(),"AUTO","bot",
                "Filtrage",reason,"En attente",System.currentTimeMillis());
        store.submit("modération", db -> {
            if (!entry.append(db)) return 0;
            return SupportHistory.autoCount(db,entry.guild(),entry.subject(),entry.timestamp());
        }, count -> {
            if (count == 0) return;
            if (!rules().on("filters") || !message.getGuild().getSelfMember().hasPermission(
                    message.getGuildChannel(), Permission.MESSAGE_MANAGE)) {
                record(id,"Filtrage",false);
                plugin.getLogger().warning("[Discord] Filtrage suspendu ou permission de suppression absente.");
                return;
            }
            message.delete().reason("Auto-mod · " + reason).queue(ok -> {
                var action = ModerationFilter.action(state,count,kind);
                int duration = state.number(kind==Violation.PING ? "pingTime" : "timeout");
                String label = switch (action) {
                    case BAN -> "Ban";
                    case KICK -> "Expulsion";
                    case MUTE -> "Timeout " + duration + " s";
                    case WARN -> "Avertissement";
                    case DELETE -> "Suppression";
                };
                Consumer<Boolean> result = success -> {
                    record(id,label,success);
                    log(message.getGuild(),"Auto-mod · " + label,Color.ORANGE,
                            member.getAsMention() + " · " + reason + (success ? " · confirmé" : " · échec"),member.getUser());
                };
                try {
                    if (action == ModerationFilter.Action.DELETE) { result.accept(true); return; }
                    var request = switch (action) {
                        case BAN -> member.ban(state.number("purge"),TimeUnit.DAYS).reason(reason);
                        case KICK -> member.kick().reason(reason);
                        case MUTE -> member.timeoutFor(duration,TimeUnit.SECONDS).reason(reason);
                        default -> null;
                    };
                    if (request != null) request.queue(done -> result.accept(true), error -> result.accept(false));
                    else message.getChannel().sendMessage(member.getAsMention() + " · Message supprimé · " + reason)
                            .queue(sent -> {
                                result.accept(true);
                                sent.delete().queueAfter(15,TimeUnit.SECONDS);
                            }, error -> result.accept(false));
                } catch (RuntimeException error) { result.accept(false); }
            }, error -> record(id,"Filtrage",false));
        }, () -> plugin.getLogger().warning("[Discord] Modération non confirmée. Relais bloqué."));
    }

    private void record(String id, String action, boolean success) {
        plugin.getDiscordBot().store().write("résultat de modération",db -> {
            SupportHistory.result(db,id,action,success ? "Confirmé" : "Échec");
            return true;
        });
    }

    private boolean isStaff(Member member) {
        if (member.isOwner() || member.hasPermission(Permission.ADMINISTRATOR)) return true;
        for (Role role : member.getRoles()) {
            if (config.getStaffRoleIds().contains(role.getIdLong())) return true;
        }
        return false;
    }

    private void log(Guild guild, String title, Color color, String description, User user) {
        if (!rules().on("logs") || guild.getIdLong()!=config.getGuildId()) return;
        TextChannel logs = guild.getTextChannelById(config.getModLogsChannelId());
        if (!DiscordChannels.staffOnly(logs, config)) return;
        EmbedBuilder eb = new EmbedBuilder().setColor(color).setTitle(title)
            .setDescription(description).setTimestamp(Instant.now());
        if (user != null) eb.setFooter("ID: " + user.getId(), user.getEffectiveAvatarUrl());
        logs.sendMessageEmbeds(eb.build()).queue();
    }

    private CachedMessage remember(long id, CachedMessage message) {
        synchronized (messageCache) {
            var previous = messageCache.put(id,message);
            while (messageCache.size()>rules().number("cache")) messageCache.remove(messageCache.keySet().iterator().next());
            return previous;
        }
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        repetitions.expire(now);
        long total = observed.sumThenReset();
        if (total > 0) plugin.getLogger().info("[Discord] Répétitions observées sur cinq minutes · " + total);
        try (var conn = plugin.getDatabaseManager().getConnection()) {
            if (conn != null) {
                DiscordDelivery.purgeExpired(conn, now);
                fr.cantale.plugin.discord.BotStore.update(conn,"DELETE FROM bot_outbox WHERE expires_ms<=?",now);
            }
        } catch (java.sql.SQLException error) {
            plugin.getLogger().warning("[Discord] Purge des réservations expirées indisponible.");
        }
        synchronized (recentJoins) {
            recentJoins.removeIf(t -> now - t > rules().number("window") * 1000L);
        }
    }
}
