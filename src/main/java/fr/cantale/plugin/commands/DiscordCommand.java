package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.discord.DiscordBot;
import fr.cantale.plugin.discord.DiscordMessageRoute;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.awt.Color;
import java.sql.Connection;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/** Public et MP sont deux destinations explicites. */
public class DiscordCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;

    public DiscordCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCette commande ne peut être utilisée que par un joueur.");
            return true;
        }

        DiscordMessageRoute route = DiscordMessageRoute.parse(args);
        if (route.kind() == DiscordMessageRoute.Kind.HELP) {
            sendHelp(player);
            return true;
        }
        DiscordBot bot = plugin.getDiscordBot();
        if (bot == null || !bot.isConnected()) {
            player.sendMessage(formatMessage("&cLe bot Discord n'est pas connecté."));
            return true;
        }
        if (plugin.getModerationCommand().getMuteManager().isMuted(player.getUniqueId())) {
            player.sendMessage(formatMessage("&cEnvoi impossible pendant un mute."));
            return true;
        }
        switch (route.kind()) {
            case PUBLIC -> sendPublicMessage(player, route.message(), bot);
            case REPLY -> {
                String id = bot.replies().resolve(player.getUniqueId(), route.recipient());
                if (id == null) player.sendMessage(formatMessage("&cRéponse expirée. Aucun message envoyé."));
                else sendPrivateMessage(player, "ton interlocuteur", id, route.message(), bot);
            }
            case PRIVATE -> org.bukkit.Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                String id;
                try (Connection conn = plugin.getDatabaseManager().getConnection()) {
                    id = DiscordMessageRoute.uniqueRecipient(conn, route.recipient());
                } catch (Exception ex) {
                    plugin.getLogger().warning("[Discord] Échec de recherche du destinataire.");
                    org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                        player.sendMessage(formatMessage("&cService indisponible. Aucun message envoyé.")));
                    return;
                }
                org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) return;
                    if (id == null) player.sendMessage(formatMessage(
                            "&cDestinataire inconnu ou ambigu. Essaie @identifiant. Aucun message envoyé."));
                    else sendPrivateMessage(player, route.recipient(), id, route.message(), bot);
                });
            });
            default -> sendHelp(player);
        }
        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage("§8[§6Cantale§8] §7Rejoins notre serveur Discord pour lier ton compte et participer aux giveaways : §ehttps://discord.gg/eDTfYWtuYp");
        player.sendMessage(formatMessage("&e/discord public <message> &7— Envoie un message sur Discord"));
        player.sendMessage(formatMessage("&e/discord mp <joueur|discord> <message> &7— Envoie un MP Discord au joueur lié"));
        player.sendMessage(formatMessage("&7Vous pouvez utiliser le pseudo Minecraft ou le pseudo Discord (@username)."));
    }

    private void sendPublicMessage(Player player, String message, DiscordBot bot) {
        TextChannel channel = bot.getJda().getTextChannelById(bot.getConfig().getMcChatChannelId());
        if (!fr.cantale.plugin.discord.DiscordChannels.eligible(channel, bot.getConfig())) {
            player.sendMessage(formatMessage("&cSalon Discord introuvable."));
            return;
        }

        EmbedBuilder embed = new EmbedBuilder()
            .setColor(new Color(0x2ECC71))
            .setAuthor(player.getName(), null, "https://mc-heads.net/avatar/" + player.getUniqueId() + "/64")
            .setDescription(message)
            .setFooter("Message depuis Minecraft", null)
            .setTimestamp(Instant.now());

        channel.sendMessageEmbeds(embed.build()).queue(
            success -> org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                    player.sendMessage(formatMessage("&aMessage public envoyé sur Discord !"))),
            error -> org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                    player.sendMessage(formatMessage("&cErreur lors de l'envoi du message.")))
        );
    }

    private void sendPrivateMessage(Player player, String targetName, String discordId, String message, DiscordBot bot) {
        User user = bot.getJda().getUserById(discordId);
        if (user == null) {
            // L'utilisateur n'est pas en cache — le récupérer
            bot.getJda().retrieveUserById(discordId).queue(
                retrieved -> org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                        sendDm(player, targetName, retrieved, message)),
                error -> org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                    player.sendMessage(formatMessage("&cImpossible de trouver le membre Discord lié à &e" + targetName + "&c.")))
            );
        } else {
            sendDm(player, targetName, user, message);
        }
    }

    private void sendDm(Player player, String targetName, User user, String message) {
        String playerName = player.getName();
        UUID playerId = player.getUniqueId();
        UUID key = plugin.getDiscordBot().replies().issue(playerId, user.getId());
        user.openPrivateChannel().queue(
            dm -> {
                EmbedBuilder embed = new EmbedBuilder()
                    .setColor(new Color(0x3498DB))
                    .setTitle("📨 Message de " + playerName + " (Minecraft)")
                    .setDescription(message)
                    .setThumbnail("https://mc-heads.net/avatar/" + playerId + "/64")
                    .setFooter("Réponse privée disponible pendant 10 minutes", null)
                    .setTimestamp(Instant.now());

                // Ajouter un bouton "Répondre" 
                net.dv8tion.jda.api.interactions.components.buttons.Button replyBtn =
                    net.dv8tion.jda.api.interactions.components.buttons.Button.primary(
                        "mc_reply:" + key, "💬 Répondre"
                    );

                dm.sendMessageEmbeds(embed.build())
                    .setActionRow(replyBtn)
                    .queue(
                        success -> org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                            player.sendMessage(formatMessage("&aMessage privé envoyé à &e" + targetName + " &a(Discord) !"))),
                        error -> org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                            player.sendMessage(formatMessage("&cImpossible d'envoyer un MP à &e" + targetName + "&c. Les MP sont peut-être désactivés.")))
                    );
            },
            error -> org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                player.sendMessage(formatMessage("&cImpossible d'ouvrir un MP avec &e" + targetName + "&c.")))
        );
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> suggestions = List.of("mp", "public");
            return suggestions.stream()
                .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("mp") || args[0].equalsIgnoreCase("msg") || args[0].equalsIgnoreCase("pm"))) {
            return org.bukkit.Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    private String formatMessage(String msg) {
        String prefix = ChatColor.translateAlternateColorCodes('&', plugin.getConfigManager().getMessagePrefix());
        return prefix + ChatColor.translateAlternateColorCodes('&', msg);
    }
}
