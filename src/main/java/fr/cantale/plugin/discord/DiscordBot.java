package fr.cantale.plugin.discord;

import fr.cantale.plugin.discord.host.DiscordHost;
import fr.cantale.plugin.chatbot.faq.FaqCore;
import fr.cantale.plugin.discord.listeners.*;
import fr.cantale.plugin.discord.commands.SlashCommandManager;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.requests.GatewayIntent;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Passerelle JDA commune au plugin Minecraft et au service autonome.
 * Gère : vérification, modération, logs, sync chat MC↔Discord, Supabase.
 */
public class DiscordBot {

    private static final long FACTION_MEMBER_ROLE_ID = 1504907203075903650L;

    private final DiscordHost plugin;
    private final DiscordConfig config;
    private volatile JDA jda;
    private final PrivateReplies replies = new PrivateReplies(java.time.Clock.systemUTC());
    public PrivateReplies replies() { return replies; }
    private SupabaseSync supabaseSync;
    private volatile ChatBridgeListener chatBridgeListener;
    private volatile FaqDiscordListener faqDiscordListener;
    private volatile CountingListener countingListener;
    private fr.cantale.plugin.discord.commands.SlashCommandManager slashCommandManager;
    private final FaqCore faqCore;

    // Messages live /stats /status à actualiser toutes les 10s (max 30min par message)
    private final List<LiveStatsMessage> liveStatsMessages = new CopyOnWriteArrayList<>();
    private final long liveStatsMaxAgeMs = TimeUnit.MINUTES.toMillis(30);
    private final long liveStatsIntervalMs = TimeUnit.SECONDS.toMillis(10);

    private final BotControls controls;
    public BotControls controls() { return controls; }
    private final BotStore store;
    private final DiscordActivity activity;
    public DiscordActivity activity() { return activity; }
    public BotStore store() { return store; }
    private final java.util.concurrent.atomic.AtomicBoolean started = new java.util.concurrent.atomic.AtomicBoolean();

    public DiscordBot(DiscordHost plugin, DiscordConfig config, FaqCore faqCore) {
        this.store = new BotStore(plugin);
        // En réseau, le service autonome est l'unique collecteur, pas les relais Paper.
        this.activity = plugin.embedded() && plugin.sharedRelay() ? null : new DiscordActivity(plugin, config);
        this.controls = BotControls.from(config);
        this.plugin = plugin;
        this.config = config;
        this.faqCore = faqCore;
    }

    public void staffRequest(String summary, java.util.function.Consumer<Boolean> result) {
        try {
            if (isConnected()) {
                long id = config.getModLogsChannelId();
                var logs = id == 0 ? null : jda.getTextChannelById(id);
                if (DiscordChannels.staffOnly(logs, config)) {
                    logs.sendMessage(summary)
                            .setAllowedMentions(java.util.Set.of()).queue(ok -> result.accept(true), err -> {
                                plugin.getLogger().warning("[Support] Envoi privé refusé.");
                                result.accept(false);
                            });
                    return;
                }
            }
        } catch (IllegalStateException | net.dv8tion.jda.api.exceptions.PermissionException ignored) {
            // Le salon a pu devenir indisponible après le contrôle.
        }
        plugin.getLogger().warning("[Support] Salon staff indisponible ou confidentialité non vérifiée.");
        result.accept(false);
    }

    public LegendaryTickets legendary() { return new LegendaryTickets(plugin); }

    /** Points d’entrée du pont Redis. La base fait autorité sur les événements retardés. */
    public void openLegendaryTicket(String player, String number, String discord) {
        if (number == null || !number.matches("LT-[0-9]+")) return;
        store.submit("ticket du pont", db -> {
            // Les anciens nœuds créent la ligne directement en OPEN.
            return BotStore.update(db, """
                    UPDATE legendary_tickets SET status='PENDING'
                    WHERE ticket_number=? AND player_name=? AND discord_id=? AND status='OPEN'
                    AND NOT EXISTS (SELECT 1 FROM bot_state WHERE state_key=?)
                    """, number, player, discord, "legendary/" + number);
        }, changed -> legendary().resumePending(), () -> {});
    }

    public void applyLinkRoles(UUID player, String discord) {
        store.submit("liaison du pont", db -> {
            try (var ps = db.prepareStatement("SELECT 1 FROM discord_links WHERE uuid=? AND discord_id=?")) {
                ps.setString(1,player.toString());
                ps.setString(2,discord);
                try (var rs = ps.executeQuery()) { return rs.next(); }
            }
        }, linked -> { if (linked) plugin.getDiscordLinkService().applyPostLinkRoles(player.toString(), discord); }, () -> {});
    }

    public void applyUnlinkRoles(UUID player, String discord) {
        store.submit("déliaison du pont", db -> BotStore.update(db, """
                INSERT INTO bot_unlink(job_id,discord_id,next_ms)
                SELECT ?,?,0 WHERE NOT EXISTS (SELECT 1 FROM discord_links WHERE discord_id=?)
                """, UUID.randomUUID().toString(), discord, discord), count -> {
            if (count > 0) resumeUnlinks();
        }, () -> {});
    }

    public void requestFaqReload() {
        plugin.runAsync(() -> plugin.getLogger().info("[FAQ] " + faqCore.administer("reload", "", "", "")));
    }

    public void sendPublicPlayerMessage(String name, UUID player, String message) {
        if (chatBridgeListener != null && controls.state().on("chat")) chatBridgeListener.sendToDiscord(name, message);
    }

    public void sendMinecraftDm(String discord, String name, UUID player, String message) {
        if (!isConnected() || player == null || discord == null || message == null || message.isBlank()) return;
        var key = replies.issue(player, discord);
        java.util.function.Consumer<Throwable> failed = e -> plugin.runSync(() ->
                plugin.notifyOnlinePlayer(player, "MP Discord non remis. Vérifie les paramètres de confidentialité."));
        jda.retrieveUserById(discord).queue(user -> user.openPrivateChannel().queue(dm ->
                dm.sendMessageEmbeds(new net.dv8tion.jda.api.EmbedBuilder().setTitle("Message de " + name + " (Minecraft)")
                        .setDescription(message).build())
                        .setActionRow(net.dv8tion.jda.api.interactions.components.buttons.Button.primary("mc_reply:" + key, "Répondre"))
                        .queue(ok -> {}, failed), failed), failed);
    }

    public void start() {
        if (!started.compareAndSet(false, true)) return;
        if (!config.isEnabled() || config.getToken().isEmpty()) {
            plugin.getLogger().info("[Discord] Bot désactivé (pas de token ou disabled).");
            return;
        }

        startStatusRotation();
        // Démarrage JDA en async pour ne pas bloquer le main thread de Bukkit
        plugin.runAsync(() -> {
            try {
                if (!plugin.embedded()) {
                    try (var db = plugin.getDatabaseManager().getConnection()) {
                        if (db == null) throw new java.sql.SQLException("Base du bot inaccessible");
                        BotStore.initialize(db);
                        DiscordDelivery.initialize(db);
                        fr.cantale.plugin.database.DiscordPaymentRepository.initialize(db);
                    }
                }
                try (var db = plugin.getDatabaseManager().getConnection()) {
                    controls.refresh(db);
                }
                plugin.runTimerAsync(() -> store.write("réglages", controls::refresh), 400, 400);
                WelcomeListener welcomeListener = new WelcomeListener();
                VerificationListener verificationListener = new VerificationListener(plugin, config, welcomeListener, new DiscordPanels(store));
                TicketListener ticketListener = new TicketListener(config, store);

                jda = JDABuilder.createDefault(config.getToken())
                    .setEnabledIntents(DiscordCapabilities.intents(config.getToken(), plugin.getLogger()))
                    .enableCache(net.dv8tion.jda.api.utils.cache.CacheFlag.VOICE_STATE)
                    .addEventListeners(
                        verificationListener,
                        new ModListener(plugin, config, this::routeApproved),
                        new AntiSpamListener(config,controls),
                        new RoleSelectionListener(config),
                        new GuildReadyListener(config, verificationListener),
                        ticketListener,
                        new MaintenanceRelayListener(config,store)
                    )
                    .build();

                jda.awaitReady();
                if (!jda.getGatewayIntents().contains(GatewayIntent.GUILD_MEMBERS))
                    plugin.getLogger().warning("[Discord] Arrivées et détection de raid inactives. Vérifier GUILD_MEMBERS dans le portail avant activation.");


                Guild guild = jda.getGuildById(config.getGuildId());
                if (guild != null) {
                    if (activity != null) {
                        jda.addEventListener(activity);
                        plugin.runTimerAsync(() -> activity.flush(jda, false), 1, 600);
                    }
                    audit(guild);
                    plugin.getLogger().info("[Discord] Guild trouvé: " + guild.getName() + " (ID: " + guild.getId() + ")");
                    slashCommandManager = new SlashCommandManager(plugin, config, faqCore);
                    slashCommandManager.setVerificationListener(verificationListener);
                    startLiveStatsUpdater();
                    plugin.runTimerAsync(legendary()::resumePending, 400, 6000);
                    if (!plugin.embedded()) plugin.runTimerAsync(new GitChangelog(plugin), 100, 1200);
                    var outbox = new DiscordOutbox(this, plugin.getLogger());
                    plugin.runTimerAsync(outbox::pump, 60, 100);

                    fr.cantale.plugin.discord.listeners.ModConfigPanelListener modConfigPanel =
                        new fr.cantale.plugin.discord.listeners.ModConfigPanelListener(this);
                    slashCommandManager.setModConfigPanel(modConfigPanel);
                    jda.addEventListener(modConfigPanel, slashCommandManager);
                    slashCommandManager.register(guild);
                } else {
                    plugin.getLogger().severe("[Discord] Guilde introuvable, services Discord suspendus.");
                    jda.shutdownNow();
                    return;
                }

                // Chat bridge
                this.chatBridgeListener = new ChatBridgeListener(plugin, config, jda);

                // FAQ bot
                this.faqDiscordListener = new FaqDiscordListener(plugin, faqCore, config);

                // Salon compteur
                countingListener = new CountingListener(plugin, config);
                if (jda.getGatewayIntents().contains(GatewayIntent.MESSAGE_CONTENT)) {
                    countingListener.hydrateFromHistory(jda);
                }

                // MySQL S1 est la seule source active.
                // Daily leaderboards
                new fr.cantale.plugin.discord.tasks.DailyLeaderboardTask(plugin, this).schedule();

                // Rappel de bump Disboard (toutes les 2h01)
                new fr.cantale.plugin.discord.tasks.BumpReminderTask(plugin, jda).start();

                // Re-synchronise le rôle faction au démarrage (utile après reboot/reload).
                syncAllFactionRoles();
                jda.addEventListener(new net.dv8tion.jda.api.hooks.ListenerAdapter() {
                    @Override public void onSessionResume(net.dv8tion.jda.api.events.session.SessionResumeEvent e) { recover(); }
                    @Override public void onSessionRecreate(net.dv8tion.jda.api.events.session.SessionRecreateEvent e) { recover(); }
                    private void recover() {
                        roleCursor = "";
                        nextRoleSweep = 0;
                        syncAllFactionRoles();
                        Guild current = jda.getGuildById(config.getGuildId());
                        if (current != null) audit(current);
                    }
                });
                plugin.runTimerAsync(this::syncLinkedBatch, 100, 200);

                plugin.getLogger().info("[Discord] Bot CANTALE connecté · FAQ " + faqCore.getEntries().size()
                        + " fiches · contenu " + jda.getGatewayIntents().contains(GatewayIntent.MESSAGE_CONTENT)
                        + " · membres " + jda.getGatewayIntents().contains(GatewayIntent.GUILD_MEMBERS));

                // Message de démarrage serveur
                if (plugin.embedded()) sendServerStatus("✅ **Le serveur Minecraft est en ligne !**", "#57F287",
                    "Le serveur Cantale vient de démarrer. Rejoignez-nous !");
            } catch (Exception e) {
                plugin.getLogger().log(Level.SEVERE, "[Discord] Échec du démarrage du bot", e);
            }
        });
    }

    private volatile String roleCursor = "";
    private volatile long nextRoleSweep;
    void resumeUnlinks() {
        if (!isConnected()) return;
        var guild = jda.getGuildById(config.getGuildId());
        if (guild == null) return;
        store.submit("déliaisons", db -> RoleCleanup.reserve(db,System.currentTimeMillis()), jobs -> {
            for (var job : jobs) guild.retrieveMemberById(job.discord()).queue(member -> {
                var ids = collectKnownFactionRoleIds();
                ids.addAll(List.of(FACTION_MEMBER_ROLE_ID,DiscordLinkService.JOUEUR_ROLE_ID,
                        config.getVipRoleId(),config.getGoatRoleId()));
                var remove = member.getRoles().stream().filter(role -> ids.contains(role.getIdLong())).toList();
                store.submit("contrôle déliaison", db -> RoleCleanup.pending(db,job), valid -> {
                    if (!valid) return;
                    Runnable done = () -> store.write("fin déliaison",db -> RoleCleanup.complete(db,job));
                    if (remove.isEmpty()) done.run();
                    else guild.modifyMemberRoles(member,List.of(),remove).queue(ok -> done.run(),
                            error -> plugin.getLogger().warning("[Discord] Retrait des rôles à reprendre."));
                }, () -> {});
            }, failure -> {
                if (failure instanceof net.dv8tion.jda.api.exceptions.ErrorResponseException e && e.getErrorCode()==10007)
                    store.write("membre absent",db -> RoleCleanup.complete(db,job));
            });
        }, () -> {});
    }

    private void syncLinkedBatch() {
        resumeUnlinks();
        if (!isConnected() || System.currentTimeMillis() < nextRoleSweep) return;
        String cursor = roleCursor;
        store.submit("rôles liés", db -> {
            var rows = new java.util.LinkedHashMap<String,String>();
            try (var stmt = db.prepareStatement("SELECT discord_id,uuid FROM discord_links WHERE discord_id>? ORDER BY discord_id LIMIT 10")) {
                stmt.setString(1, cursor);
                try (var rs = stmt.executeQuery()) { while (rs.next()) rows.put(rs.getString(1),rs.getString(2)); }
            }
            return rows;
        }, rows -> {
            rows.forEach((id, uuid) -> plugin.getDiscordLinkService().applyPostLinkRoles(uuid,id));
            if (rows.size() < 10) {
                roleCursor = "";
                nextRoleSweep = System.currentTimeMillis() + 900000;
            } else roleCursor = rows.lastEntry().getKey();
        }, () -> {});
    }

    private void audit(Guild guild) {
        var self = guild.getSelfMember();
        for (long id : new long[]{config.getMcChatChannelId(),config.getRulesChannelId(),config.getSupportChannelId(),
                config.getVerificationChannelId(),config.getRoleSelectionChannelId(),config.getModLogsChannelId(),
                config.getEventsChannelId(),config.getWelcomeChannelId()}) {
            var channel = id > 0 ? guild.getChannelById(net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel.class,id) : null;
            if (channel == null || !channel.canTalk() || !self.hasPermission(channel, net.dv8tion.jda.api.Permission.MESSAGE_EMBED_LINKS))
                plugin.getLogger().warning("[Discord] Salon absent ou envoi limité · " + id);
        }
        for (long id : new long[]{config.getVerifiedRoleId(),config.getUnverifiedRoleId(),config.getVipRoleId(),
                config.getGoatRoleId(),DiscordLinkService.JOUEUR_ROLE_ID,FACTION_MEMBER_ROLE_ID}) {
            var role = id > 0 ? guild.getRoleById(id) : null;
            if (role == null || !self.canInteract(role) || !self.hasPermission(net.dv8tion.jda.api.Permission.MANAGE_ROLES))
                plugin.getLogger().warning("[Discord] Rôle non gérable · " + id);
        }
        if (!jda.getGatewayIntents().contains(GatewayIntent.MESSAGE_CONTENT))
            plugin.getLogger().warning("[Discord] Contenu inaccessible. Commandes disponibles, relais et compteur suspendus.");
    }

    private final DiscordDelivery delivery = new DiscordDelivery(java.time.Clock.systemUTC());

    private void routeApproved(net.dv8tion.jda.api.events.message.MessageReceivedEvent event) {
        if (activity != null && event.getChannel() instanceof net.dv8tion.jda.api.entities.channel.concrete.TextChannel ch
                && DiscordChannels.eligible(ch, config) && !event.getMessage().getType().isSystem())
            activity.message(event.getMessageIdLong(), event.getAuthor().getId(), event.getMessage().getTimeCreated().toInstant().toEpochMilli());
        if (jda == null || !jda.getGatewayIntents().contains(GatewayIntent.MESSAGE_CONTENT)) return;
        if (event.getChannel().getIdLong()==config.getCountingChannelId()) {
            if (countingListener!=null) countingListener.onMessageReceived(event);
            return;
        }
        if (chatBridgeListener == null || faqDiscordListener == null
                || !(event.getChannel() instanceof net.dv8tion.jda.api.entities.channel.concrete.TextChannel channel)
                || !DiscordChannels.eligible(channel, config)) return;
        long channelId = channel.getIdLong();
        if (channelId != config.getMcChatChannelId() && !faqDiscordListener.accepts(channelId)) return;
        long id = event.getMessageIdLong();
        if (!delivery.accept(id) || event.getMessage().getContentRaw().isBlank()) return;
        plugin.runAsync(() -> {
            boolean owner = true;
            if (plugin.sharedRelay()) {
                try (var conn = plugin.getDatabaseManager().getConnection()) {
                    owner = DiscordDelivery.claim(conn, id, System.currentTimeMillis());
                } catch (java.sql.SQLException error) {
                    owner = false;
                    plugin.getLogger().warning("[Discord] Relais local seul, réservation SQL indisponible.");
                }
            }
            // Chaque nœud affiche localement. Un seul archive sur le site et répond sur Discord.
            if (controls.state().on("chat") && (owner || plugin.embedded())) chatBridgeListener.relayApproved(event, owner);
            if (owner && controls.state().on("faq")) faqDiscordListener.answerApproved(event);
        });
    }

    public void stop() {
        if (activity != null && jda != null) activity.flush(jda, true);
        store.close();
        if (supabaseSync != null) {
            supabaseSync.stop();
        }
        if (jda != null) {
            jda.shutdown();
        }
    }

    public JDA getJda() { return jda; }
    public DiscordConfig getConfig() { return config; }
    public SupabaseSync getSupabaseSync() { return supabaseSync; }
    public ChatBridgeListener getChatBridgeListener() { return chatBridgeListener; }
    public FaqDiscordListener getFaqDiscordListener() { return faqDiscordListener; }

    /**
     * Envoie un message Minecraft vers Discord (utilisé par ChatListener).
     */
    public void sendMcMessage(String playerName, String message) {
        if (chatBridgeListener != null) {
            chatBridgeListener.sendToDiscord(playerName, message);
        }
    }

    /**
     * Envoie un message système Minecraft vers Discord (join, quit, death...).
     */
    public void sendSystemMessage(String formattedMessage) {
        if (chatBridgeListener != null) {
            chatBridgeListener.sendSystemToDiscord(formattedMessage);
        }
    }

    /**
     * Envoie un message privé Discord à un utilisateur par son ID snowflake.
     */
    public void sendPrivateMessage(long discordId, String message) {
        if (jda == null || !isConnected()) return;
        jda.retrieveUserById(discordId).queue(user -> {
            if (user == null) return;
            user.openPrivateChannel().queue(channel -> {
                channel.sendMessage(message).queue();
            }, error -> {
                plugin.getLogger().fine("[Discord] MP impossible pour " + discordId + " : " + error.getMessage());
            });
        }, error -> {
            plugin.getLogger().fine("[Discord] Utilisateur " + discordId + " introuvable : " + error.getMessage());
        });
    }

    /**
     * Envoie un message privé Discord à un utilisateur par son ID snowflake (String).
     */
    public void sendPrivateMessage(String discordId, String message) {
        if (discordId == null || discordId.isBlank()) return;
        try {
            sendPrivateMessage(Long.parseUnsignedLong(discordId.trim()), message);
        } catch (NumberFormatException e) {
            plugin.getLogger().warning("[Discord] sendPrivateMessage ID invalide : " + discordId);
        }
    }

    /**
     * Envoie un embed vers un salon Discord spécifique (par ID).
     * Les codes couleur Minecraft (§) sont automatiquement supprimés.
     */
    public void sendEmbedToChannel(long channelId, java.awt.Color color, String title, String description) {
        sendEmbedToChannel(channelId, color, title, description, null);
    }

    /**
     * Variante avec un contenu texte envoyé hors embed (ex: mention de rôle).
     * Une mention placée dans un embed ne déclenche aucune notification : elle doit
     * impérativement passer par le contenu du message pour ping le rôle.
     */
    public void sendEmbedToChannel(long channelId, java.awt.Color color, String title, String description, String content) {
        if (jda == null) return;
        net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel channel = jda.getChannelById(
            net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel.class, channelId);
        if (channel == null || channel.getGuild().getIdLong()!=config.getGuildId() || !channel.canTalk()) return;
        if (channelId==config.getModLogsChannelId() && (!(channel instanceof net.dv8tion.jda.api.entities.channel.concrete.TextChannel staff)
                || !DiscordChannels.staffOnly(staff,config))) return;
        net.dv8tion.jda.api.EmbedBuilder embed = new net.dv8tion.jda.api.EmbedBuilder()
            .setColor(color)
            .setTitle(stripMinecraftColors(title))
            .setDescription(stripMinecraftColors(description))
            .setTimestamp(java.time.Instant.now());
        if (content == null || content.isBlank()) {
            channel.sendMessageEmbeds(embed.build()).queue();
        } else {
            channel.sendMessage(stripMinecraftColors(content)).setEmbeds(embed.build()).queue();
        }
    }

    private String stripMinecraftColors(String input) {
        if (input == null) return null;
        return input.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
    }

    public boolean isConnected() {
        return jda != null && jda.getStatus() == JDA.Status.CONNECTED;
    }

    /**
     * Synchronise les rôles Discord royaume d'un joueur lié :
     *  - rôle générique « a un royaume » ({@link #FACTION_MEMBER_ROLE_ID})
     *  - rôle dédié au nom de son royaume (créé à la création)
     */
    public void syncFactionRoleForPlayer(UUID playerUuid, boolean inFaction) {
        if (playerUuid == null || !isConnected()) return;

        fr.cantale.plugin.discord.host.DiscordFaction faction = null;
        if (inFaction && plugin.getFactionManager() != null) {
            faction = plugin.getFactionManager().getPlayerFaction(playerUuid);
        }
        syncFactionDiscordRoles(playerUuid, faction);
    }

    /**
     * Crée le rôle Discord au nom de la faction s'il n'existe pas encore,
     * le persiste, puis l'attribue à tous les membres Discord liés.
     */
    public void ensureFactionDiscordRole(fr.cantale.plugin.discord.host.DiscordFaction faction) {
        if (faction == null || !isConnected()) return;
        Guild guild = jda.getGuildById(config.getGuildId());
        if (guild == null) return;
        if (faction.getDiscordRoleId() > 0 && guild.getRoleById(faction.getDiscordRoleId()) != null) {
            for (UUID member : faction.getMembers()) syncFactionDiscordRoles(member,faction);
            return;
        }
        String key = "kingdom/" + guild.getId() + "/" + faction.getId();
        String token = UUID.randomUUID().toString();
        store.submit("rôle royaume", db -> {
            if (!BotStore.reserve(db,key,token,System.currentTimeMillis(),120000)) return null;
            try (var stmt = db.prepareStatement("SELECT discord_role_id FROM factions WHERE id=?")) {
                stmt.setInt(1,faction.getId());
                try (var rs=stmt.executeQuery()) { return rs.next() ? Long.valueOf(rs.getLong(1)) : null; }
            }
        }, id -> {
            if (id == null) return;
            if (id > 0 && guild.getRoleById(id) != null) {
                faction.setDiscordRoleId(id);
                store.write("rôle existant",db -> BotStore.finish(db,key,token,id.toString(),0));
                for (UUID member : faction.getMembers()) syncFactionDiscordRoles(member,faction);
                return;
            }
            guild.createRole().setName(truncateDiscordRoleName(faction.getName())).setMentionable(true)
                    .setHoisted(false).reason("Royaume Minecraft créé · " + faction.getName())
                    .queue(role -> store.submit("enregistrement rôle", db -> {
                        if (BotStore.update(db,"UPDATE factions SET discord_role_id=? WHERE id=? AND COALESCE(discord_role_id,0)=?",
                                role.getIdLong(),faction.getId(),id)!=1) return false;
                        return BotStore.finish(db,key,token,role.getId(),0);
                    }, saved -> {
                        if (!saved) { plugin.getLogger().warning("[Discord] Vérifier le rôle isolé " + role.getId()); return; }
                        faction.setDiscordRoleId(role.getIdLong());
                        for (UUID member : faction.getMembers()) syncFactionDiscordRoles(member,faction);
                    }, () -> plugin.getLogger().warning("[Discord] Vérifier le rôle " + role.getId())),
                    error -> plugin.getLogger().warning("[Discord] Création de rôle refusée pour " + faction.getName()));
        }, () -> {});
    }

    /** Supprime le rôle Discord dédié d'un royaume (appelé à la dissolution). */
    public void deleteFactionDiscordRole(fr.cantale.plugin.discord.host.DiscordFaction faction) {
        if (faction == null || !isConnected()) return;
        long roleId = faction.getDiscordRoleId();
        if (roleId <= 0) return;

        plugin.runAsync(() -> {
            Guild guild = jda.getGuildById(config.getGuildId());
            if (guild == null) return;
            Role role = guild.getRoleById(roleId);
            if (role == null) return;
            role.delete().reason("Royaume Minecraft dissous : " + faction.getName()).queue(
                success -> plugin.getLogger().info("[Discord] Rôle royaume supprimé : " + role.getName()),
                error -> plugin.getLogger().warning(
                    "[Discord] Impossible de supprimer le rôle " + roleId + ": " + error.getMessage()
                )
            );
        });
    }

    /** Renomme le rôle Discord dédié après un rename de royaume (ou le recrée s'il a disparu). */
    public void renameFactionDiscordRole(fr.cantale.plugin.discord.host.DiscordFaction faction) {
        if (faction == null || !isConnected()) return;

        long roleId = faction.getDiscordRoleId();
        if (roleId <= 0) {
            ensureFactionDiscordRole(faction);
            return;
        }

        String roleName = truncateDiscordRoleName(faction.getName());
        plugin.runAsync(() -> {
            Guild guild = jda.getGuildById(config.getGuildId());
            if (guild == null) return;
            Role role = guild.getRoleById(roleId);
            if (role == null) {
                faction.setDiscordRoleId(0L);
                ensureFactionDiscordRole(faction);
                return;
            }
            role.getManager().setName(roleName)
                .reason("Royaume Minecraft renommé : " + faction.getName())
                .queue(
                    success -> plugin.getLogger().info(
                        "[Discord] Rôle royaume renommé : " + roleName + " (" + roleId + ")"),
                    error -> plugin.getLogger().warning(
                        "[Discord] Impossible de renommer le rôle " + roleId + ": " + error.getMessage())
                );
        });
    }

    /**
     * Retire les rôles de faction après un unlink, avec un Discord ID déjà connu
     * (la ligne {@code discord_links} peut déjà avoir été supprimée).
     */
    public void syncSubscriptionRoles(UUID playerUuid, fr.cantale.plugin.rank.PlayerRank perk) {
        if (playerUuid == null || !isConnected()) {
            return;
        }
        plugin.runAsync(() -> {
            String discordId = lookupDiscordId(playerUuid);
            applySubscriptionRoles(discordId, perk);
        });
    }

    public void stripSubscriptionRolesForUnlink(String discordId) {
        if (discordId == null || discordId.isBlank() || !isConnected()) {
            return;
        }
        plugin.runAsync(() ->
                applySubscriptionRoles(discordId, fr.cantale.plugin.rank.PlayerRank.NONE));
    }

    private void applySubscriptionRoles(String discordId, fr.cantale.plugin.rank.PlayerRank perk) {
        if (discordId == null || discordId.isBlank() || !isConnected() || config == null) {
            return;
        }
        Guild guild = jda.getGuildById(config.getGuildId());
        if (guild == null) {
            return;
        }
        guild.retrieveMemberById(discordId).queue(member -> {
            toggleRole(guild, member, config.getVipRoleId(),
                    perk == fr.cantale.plugin.rank.PlayerRank.VIP);
            toggleRole(guild, member, config.getGoatRoleId(),
                    perk == fr.cantale.plugin.rank.PlayerRank.CHEVRE);
        }, error -> {
        });
    }

    private void toggleRole(Guild guild, Member member, long roleId, boolean wanted) {
        if (roleId <= 0L) {
            return;
        }
        Role role = guild.getRoleById(roleId);
        if (role == null) {
            return;
        }
        boolean has = member.getRoles().contains(role);
        if (wanted && !has) {
            guild.addRoleToMember(member, role).queue(null, error ->
                    plugin.getLogger().warning("[Discord] Rôle abo : " + error.getMessage()));
        } else if (!wanted && has) {
            guild.removeRoleFromMember(member, role).queue(null, error ->
                    plugin.getLogger().warning("[Discord] Retrait rôle abo : " + error.getMessage()));
        }
    }

    public void stripFactionRolesForUnlink(UUID playerUuid, String discordId) {
        if (playerUuid == null || discordId == null || discordId.isBlank() || !isConnected()) return;
        plugin.runAsync(() ->
            applyFactionDiscordRoles(null, discordId));
    }

    private void syncFactionDiscordRoles(UUID playerUuid, fr.cantale.plugin.discord.host.DiscordFaction factionOrNull) {
        if (playerUuid == null || !isConnected()) return;

        plugin.runAsync(() -> {
            String discordId = lookupDiscordId(playerUuid);
            applyFactionDiscordRoles(factionOrNull, discordId);
        });
    }

    private void applyFactionDiscordRoles(fr.cantale.plugin.discord.host.DiscordFaction factionOrNull, String discordId) {
        if (discordId == null || discordId.isBlank() || !isConnected()) return;

        Guild guild = jda.getGuildById(config.getGuildId());
        if (guild == null) return;

        java.util.Set<Long> knownFactionRoleIds = collectKnownFactionRoleIds();

        guild.retrieveMemberById(discordId).queue(member -> {
            Role genericRole = guild.getRoleById(FACTION_MEMBER_ROLE_ID);
            boolean shouldHaveGeneric = factionOrNull != null;
            if (genericRole != null) {
                applyRole(guild, member, genericRole, shouldHaveGeneric);
            }

            long wantedRoleId = factionOrNull != null ? factionOrNull.getDiscordRoleId() : 0L;
            for (Long roleId : knownFactionRoleIds) {
                if (roleId == null || roleId <= 0) continue;
                Role role = guild.getRoleById(roleId);
                if (role == null) continue;
                applyRole(guild, member, role, roleId == wantedRoleId);
            }

            // Faction fraîchement créée : le rôle peut ne pas encore être dans knownFactionRoleIds
            // (cache mémoire) — on force l'ajout du rôle voulu.
            if (wantedRoleId > 0 && !knownFactionRoleIds.contains(wantedRoleId)) {
                Role role = guild.getRoleById(wantedRoleId);
                if (role != null) applyRole(guild, member, role, true);
            }
        }, error -> {
            // Membres absents de la guilde ou ID invalide : ignorer.
        });
    }

    private String lookupDiscordId(UUID playerUuid) {
        try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(
                 "SELECT discord_id FROM discord_links WHERE uuid = ?")) {
            stmt.setString(1, playerUuid.toString());
            try (java.sql.ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getString("discord_id");
            }
        } catch (Exception e) {
            plugin.getLogger().warning("[Discord] Sync rôle royaume impossible pour " + playerUuid + ": " + e.getMessage());
        }
        return null;
    }

    private java.util.Set<Long> collectKnownFactionRoleIds() {
        java.util.Set<Long> ids = new java.util.HashSet<>();
        var factionManager = plugin.getFactionManager();
        if (factionManager == null) return ids;
        try {
            for (fr.cantale.plugin.discord.host.DiscordFaction faction : factionManager.getAllFactions()) {
                if (faction.getDiscordRoleId() > 0) ids.add(faction.getDiscordRoleId());
            }
        } catch (Exception ignored) {}
        return ids;
    }

    private void applyRole(Guild guild, Member member, Role role, boolean shouldHaveRole) {
        boolean hasRole = member.getRoles().stream().anyMatch(r -> r.getIdLong() == role.getIdLong());
        if (shouldHaveRole && !hasRole) {
            guild.addRoleToMember(member, role).queue(
                success -> {},
                error -> plugin.getLogger().warning(
                    "[Discord] Impossible d'ajouter le rôle " + role.getName() + " à " + member.getId() + ": " + error.getMessage()
                )
            );
        } else if (!shouldHaveRole && hasRole) {
            guild.removeRoleFromMember(member, role).queue(
                success -> {},
                error -> plugin.getLogger().warning(
                    "[Discord] Impossible de retirer le rôle " + role.getName() + " à " + member.getId() + ": " + error.getMessage()
                )
            );
        }
    }

    private static String truncateDiscordRoleName(String name) {
        if (name == null || name.isBlank()) return "Royaume";
        String trimmed = name.trim();
        return trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
    }

    private void syncAllFactionRoles() {
        if (!isConnected()) return;
        var factionManager = plugin.getFactionManager();
        if (factionManager == null) return;

        plugin.runAsync(() -> {
            try {
                for (fr.cantale.plugin.discord.host.DiscordFaction faction : factionManager.getAllFactions()) {
                    ensureFactionDiscordRole(faction);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("[Discord] Erreur pendant la sync globale des rôles royaume: " + e.getMessage());
            }
        });
    }

    public void sendFileToChannel(long channelId, java.io.File file, String description) {
        if (jda == null || !isConnected()) return;
        net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel channel = jda.getChannelById(
            net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel.class, channelId);
        if (channel == null) return;
        if (!file.exists()) return;
        channel.sendMessage(description)
            .addFiles(net.dv8tion.jda.api.utils.FileUpload.fromData(file))
            .queue();
    }

    public void sendServerStatus(String status, String colorHex, String description) {
        sendServerStatus(status, colorHex, description, false);
    }

    public void sendServerStatus(String status, String colorHex, String description, boolean blocking) {
        if (jda == null) {
            plugin.getLogger().warning("[Discord] sendServerStatus impossible : JDA non initialisé.");
            return;
        }
        long channelId = config.getMinecraftStatusChannelId();
        if (channelId <= 0) {
            plugin.getLogger().warning("[Discord] sendServerStatus impossible : salon minecraft-status non configuré.");
            return;
        }
        net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel channel = jda.getChannelById(
            net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel.class, channelId);
        if (channel == null) {
            plugin.getLogger().warning("[Discord] sendServerStatus impossible : salon " + channelId + " introuvable.");
            return;
        }

        long pingRoleId = config.getServerStatusPingRoleId();
        String ping = pingRoleId > 0 ? "<@&" + pingRoleId + "> " : "";

        net.dv8tion.jda.api.EmbedBuilder embed = new net.dv8tion.jda.api.EmbedBuilder()
            .setTitle("🖥️ État du serveur Minecraft")
            .setDescription(description)
            .setColor(java.awt.Color.decode(colorHex))
            .setTimestamp(java.time.Instant.now());

        var action = channel.sendMessage(ping + status)
            .setEmbeds(embed.build());

        try {
            if (blocking) {
                action.queue(null, error -> plugin.getLogger().warning("[Discord] Statut final non livré."));
            } else {
                action.queue(
                    success -> plugin.getLogger().fine("[Discord] Message status envoyé dans " + channelId),
                    error -> plugin.getLogger().warning("[Discord] Échec envoi status : " + error.getMessage())
                );
            }
        } catch (Exception e) {
            plugin.getLogger().warning("[Discord] Exception lors de l'envoi du status : " + e.getMessage());
        }
    }

    private void startStatusRotation() {
        String[] statuses = {
            "🎮 %players% joueurs en ligne",
            "🌐 cantale.world",
            "⛏ play.cantale.world",
            "💪 L'effort crée les forts",
            "🌍 Le monde appartient à ceux qui savent le conserver"
        };

        plugin.runTimerAsync(new Runnable() {
            int index = 0;
            @Override
            public void run() {
                if (jda == null || jda.getStatus() != JDA.Status.CONNECTED) return;
                String status = statuses[index]
                    .replace("%players%", String.valueOf(plugin.getOnlinePlayerCount()));
                jda.getPresence().setActivity(net.dv8tion.jda.api.entities.Activity.playing(status));
                index = (index + 1) % statuses.length;
            }
        }, 20L * 10, 20L * 30); // première fois après 10s, puis toutes les 30s
    }

    /**
     * Enregistre un message /stats ou /status pour actualisation live (10 s, max 30 min).
     */
    public synchronized void registerLiveStatsMessage(long channelId, long messageId) {
        liveStatsMessages.removeIf(m -> m.channelId() == channelId && m.messageId() == messageId);
        if (liveStatsMessages.size() >= 30) liveStatsMessages.stream().findFirst().ifPresent(liveStatsMessages::remove);
        liveStatsMessages.add(new LiveStatsMessage(channelId, messageId, System.currentTimeMillis()));
    }

    /**
     * Démarre le scheduler qui actualise les messages live toutes les 10 secondes.
     */
    private void startLiveStatsUpdater() {
        plugin.runTimerSync(() -> {
            if (jda == null || jda.getStatus() != JDA.Status.CONNECTED || liveStatsMessages.isEmpty()) return;
            long now = System.currentTimeMillis();
            liveStatsMessages.removeIf(msg -> now - msg.createdAt() > liveStatsMaxAgeMs);
            if (liveStatsMessages.isEmpty()) return;

            var embed = buildLiveStatsEmbed().build();
            for (LiveStatsMessage msg : liveStatsMessages) {
                try {
                    var channel = jda.getChannelById(
                            net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel.class, msg.channelId());
                    if (channel == null || !channel.canTalk()) { liveStatsMessages.remove(msg); continue; }
                    channel.editMessageEmbedsById(msg.messageId(), embed).queue(success -> {}, error -> {
                        if (error instanceof net.dv8tion.jda.api.exceptions.ErrorResponseException e
                                && (e.getErrorCode() == 10008 || e.getErrorCode() == 10003 || e.getErrorCode() == 50001 || e.getErrorCode() == 50013))
                            liveStatsMessages.remove(msg);
                        else plugin.getLogger().fine("[Discord] Actualisation du statut impossible.");
                    });
                } catch (RuntimeException error) {
                    plugin.getLogger().fine("[Discord] Canal de statut indisponible.");
                }
            }
        }, 20L * 10, 20L * (liveStatsIntervalMs / 1000));
    }

    private net.dv8tion.jda.api.entities.MessageEmbed lastStatus;
    private long statusAt;

    /** À appeler sur le thread Paper. Aucun parcours des chunks ou des blocs. */
    public net.dv8tion.jda.api.EmbedBuilder buildLiveStatsEmbed() {
        long now = System.currentTimeMillis();
        if (lastStatus != null && now - statusAt < 5000) return new net.dv8tion.jda.api.EmbedBuilder(lastStatus);
        if (!plugin.embedded() && !plugin.isPaperOnline()) {
            return new net.dv8tion.jda.api.EmbedBuilder().setTitle("Statut Cantale")
                    .setDescription("Serveur de jeu hors ligne ou statut indisponible.").setColor(java.awt.Color.GRAY);
        }
        double tps = plugin.getTps();
        int online = plugin.getOnlinePlayerCount();
        int max = plugin.getMaxPlayers();
        var runtime = Runtime.getRuntime();
        long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / 1_048_576;
        long maxMb = runtime.maxMemory() / 1_048_576;
        int chunks = 0, entities = 0;
        if (plugin.embedded()) for (var world : org.bukkit.Bukkit.getWorlds()) {
            chunks += world.getChunkCount();
            entities += world.getEntityCount();
        }

        long uptimeMs = System.currentTimeMillis() - java.lang.management.ManagementFactory.getRuntimeMXBean().getStartTime();
        long upDays = uptimeMs / 86_400_000L;
        long upHours = (uptimeMs % 86_400_000L) / 3_600_000L;
        long upMin = (uptimeMs % 3_600_000L) / 60_000L;
        String uptime = (upDays > 0 ? upDays + "j " : "") + upHours + "h " + upMin + "min";

        String version = plugin.getMinecraftVersion();

        java.awt.Color color;
        String tpsIcon;
        String tpsStatus;
        if (tps >= 19.0) { color = new java.awt.Color(0x2ECC71); tpsIcon = "🟢"; tpsStatus = "Excellent"; }
        else if (tps >= 17.0) { color = new java.awt.Color(0xF1C40F); tpsIcon = "🟡"; tpsStatus = "Stable"; }
        else if (tps >= 14.0) { color = new java.awt.Color(0xE67E22); tpsIcon = "🟠"; tpsStatus = "Lag léger"; }
        else { color = new java.awt.Color(0xE74C3C); tpsIcon = "🔴"; tpsStatus = "Surchargé"; }

        String onlineIcon = online > 0 ? "🟢" : "⚫";

        var result = new net.dv8tion.jda.api.EmbedBuilder()
            .setColor(color)
            .setTitle("📊 Statut Cantale — Live")
            .setDescription("**" + onlineIcon + " " + (online > 0 ? "En ligne" : "Personne connecté") + "**\n"
                + "Connecte-toi sur `play.cantale.world` pour jouer !")
            .addField("👥 Joueurs", "`" + online + " / " + max + "`", true)
            .addField(tpsIcon + " TPS", "`" + String.format("%.2f", Math.min(tps, 20.0)) + "` " + tpsStatus, true)
            .addField("🌐 IP publique", "`play.cantale.world`", true)
            .addField("🎮 Version", version, true)
            .setFooter("Cantale — Saison 1 · play.cantale.world", null)
            .setTimestamp(java.time.Instant.now());
        if (plugin.embedded()) result.addField("⏱ Uptime", uptime, true)
                .addField("💾 RAM", usedMb + " / " + maxMb + " MB", true)
                .addField("📦 Chunks chargés", String.valueOf(chunks), true)
                .addField("🐾 Entités", String.valueOf(entities), true)
                .addField("🛡 Optimisation", plugin.isOptimizerEnabled() ? "✅ Active" : "❌ Désactivée", true);
        statusAt = now;
        lastStatus = result.build();
        return result;
    }

    private record LiveStatsMessage(long channelId, long messageId, long createdAt) {}
}
