package fr.cantale.plugin.discord;

import fr.cantale.plugin.discord.host.DiscordHost;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import java.util.EnumSet;
import java.util.UUID;

/** Une demande SQL est confirmée après vérification de l’accès du gagnant. */
public record LegendaryTickets(DiscordHost plugin) {
    private static final EnumSet<Permission> OPEN_PERMS =
            EnumSet.of(Permission.VIEW_CHANNEL, Permission.MESSAGE_SEND, Permission.MESSAGE_ATTACH_FILES);

    record Request(UUID player, String name, String ticket, String discord) {}

    public void resumePending() {
        var bot = plugin.getDiscordBot();
        if (bot == null || !bot.isConnected()) return;
        bot.store().submit("reprise tickets légendaires", LegendaryTickets::pending,
                requests -> requests.forEach(r -> openDiscordTicket(r.player,r.name,r.ticket,r.discord)), () -> {});
    }

    static java.util.List<Request> pending(java.sql.Connection db) throws java.sql.SQLException {
        var requests=new java.util.ArrayList<Request>();
        try (var stmt=db.prepareStatement("""
                SELECT t.player_uuid,t.player_name,t.ticket_number,l.discord_id FROM legendary_tickets t
                JOIN discord_links l ON l.uuid=t.player_uuid
                WHERE t.status='PENDING' AND (t.discord_id IS NULL OR t.discord_id=l.discord_id)
                ORDER BY t.id LIMIT 30
                """); var rs=stmt.executeQuery()) {
            while(rs.next()) requests.add(new Request(UUID.fromString(rs.getString(1)),rs.getString(2),
                    rs.getString(3),rs.getString(4)));
        }
        return requests;
    }

    static boolean privateAccess(boolean hiddenFromEveryone, boolean memberCanReadAndWrite) {
        return hiddenFromEveryone && memberCanReadAndWrite;
    }

    // Recontrôler le lien au retour de JDA, y compris si le compte a été délié entre-temps.
    static int confirm(java.sql.Connection db, String ticket, UUID player, String discord) throws java.sql.SQLException {
        return BotStore.update(db, """
                UPDATE legendary_tickets SET status='OPEN', discord_id=?
                WHERE ticket_number=? AND player_uuid=? AND status='PENDING'
                    AND (discord_id IS NULL OR discord_id=?)
                    AND EXISTS (SELECT 1 FROM discord_links WHERE uuid=? AND discord_id=?)
                """, discord, ticket, player.toString(), discord, player.toString(), discord);
    }

    public void openDiscordTicket(UUID player, String name, String ticketNumber, String discordId) {
        DiscordBot bot = plugin.getDiscordBot();
        String fallback = "§eDemande conservée. Communique le numéro " + ticketNumber + " au staff via /discord.";
        java.util.function.Consumer<String> notify = text ->
                plugin.runSync(() -> plugin.notifyOnlinePlayer(player, text));
        if (bot == null || !bot.isConnected() || discordId == null) {
            notify.accept(fallback);
            return;
        }
        var config = bot.getConfig();
        Guild guild = bot.getJda().getGuildById(config.getGuildId());
        if (guild == null) { notify.accept(fallback); return; }
        var staff = config.getStaffRoleIds().stream().map(guild::getRoleById)
                .filter(r -> r != null && !r.isPublicRole()).toList();
        if (staff.isEmpty()) { notify.accept(fallback); return; }
        String key = "legendary/" + ticketNumber;
        bot.store().submit("réservation ticket légendaire",db ->
                BotStore.reserve(db,key,UUID.randomUUID().toString(),System.currentTimeMillis(),900000),owner -> {
            if (!owner) return;
            String channelName = "legendary-" + ticketNumber.toLowerCase(java.util.Locale.ROOT);
            guild.retrieveMemberById(discordId).queue(member -> {
                try {
                    var existing = guild.getTextChannels().stream()
                            .filter(ch -> ("legendary:" + ticketNumber).equals(ch.getTopic())).findFirst().orElse(null);
                    java.util.function.Consumer<net.dv8tion.jda.api.entities.channel.concrete.TextChannel> confirm = ch -> {
                        var everyone = ch.getPermissionOverride(guild.getPublicRole());
                        if (!privateAccess(everyone != null && everyone.getDenied().contains(Permission.VIEW_CHANNEL),
                                member.hasPermission(ch,Permission.VIEW_CHANNEL,Permission.MESSAGE_SEND))) {
                            notify.accept(fallback);
                            return;
                        }
                        bot.store().submit("ticket légendaire",db -> confirm(db, ticketNumber, player, discordId), changed -> {
                            if (changed!=1) return;
                            notify.accept("§aSalon Discord ouvert · #" + ch.getName());
                            ch.sendMessage(member.getAsMention() + " · Ticket légendaire " + ticketNumber + " · " + name).queue();
                        }, () -> notify.accept(fallback));
                    };
                    if (existing != null) { confirm.accept(existing); return; }
                    var create = guild.createTextChannel(channelName).setTopic("legendary:" + ticketNumber)
                            .addPermissionOverride(guild.getPublicRole(), java.util.Set.of(),java.util.Set.of(Permission.VIEW_CHANNEL))
                            .addPermissionOverride(member,OPEN_PERMS,java.util.Set.of());
                    for (Role role : staff) create.addPermissionOverride(role,OPEN_PERMS,java.util.Set.of());
                    create.queue(confirm,error -> notify.accept(fallback));
                } catch (RuntimeException e) { notify.accept(fallback); }
            }, error -> notify.accept(fallback));
        }, () -> notify.accept(fallback));
    }
}
