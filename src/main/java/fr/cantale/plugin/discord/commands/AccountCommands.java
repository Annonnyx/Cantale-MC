package fr.cantale.plugin.discord.commands;

import fr.cantale.plugin.discord.host.DiscordHost;
import fr.cantale.plugin.database.DailyClaimRepository;
import fr.cantale.plugin.database.DiscordLinkRepository;
import fr.cantale.plugin.database.DiscordPaymentRepository;
import fr.cantale.plugin.network.BedrockIdentity;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

import java.sql.SQLException;
import java.util.Locale;
import java.util.UUID;

/** Actions joueur. Une interaction sans accusé de réception ne déclenche aucune mutation. */
final class AccountCommands {
    private final DiscordHost plugin;

    AccountCommands(DiscordHost plugin) {
        this.plugin = plugin;
    }

    void handle(SlashCommandInteractionEvent event, Member member, boolean hasPlayerRole) {
        if (!event.getName().equals("link") && !hasPlayerRole) {
            event.reply("Compte lié et rôle Joueur requis. Si tu viens de faire /link, attends la synchronisation.")
                    .setEphemeral(true).queue();
            return;
        }
        event.deferReply(true).queue(hook -> {
            if (event.getName().equals("link")) {
                plugin.runSync(() -> {
                    String prefix = BedrockIdentity.usernamePrefix();
                    plugin.runAsync(() -> execute(event, member, prefix));
                });
            } else {
                plugin.runAsync(() -> execute(event, member, ""));
            }
        }, error -> plugin.getLogger().warning("[Discord] Interaction non acquittée, action ignorée."));
    }

    private void execute(SlashCommandInteractionEvent event, Member member, String prefix) {
        String response;
        try {
            response = switch (event.getName()) {
                case "link" -> link(event, member, prefix);
                case "pay" -> pay(event, member);
                case "daily", "journalier" -> daily(member);
                default -> throw new IllegalArgumentException("Commande inconnue");
            };
        } catch (SQLException | RuntimeException error) {
            plugin.getLogger().warning("[Discord] /" + event.getName() + " non confirmé, référence " + event.getId());
            response = "Opération non confirmée. Vérifie ton compte avant de réessayer. Référence " + event.getId();
        }
        event.getHook().editOriginal(response).setAllowedMentions(java.util.Set.of()).queue(null,
                error -> plugin.getLogger().warning("[Discord] Réponse non remise, référence " + event.getId()));
    }

    private String link(SlashCommandInteractionEvent event, Member member, String prefix) throws SQLException {
        var account = new DiscordLinkRepository.Account(member.getId(), member.getUser().getName(),
                member.getUser().getEffectiveName());
        var result = plugin.getDiscordLinkService().redeem(
                event.getOption("code").getAsString().strip().toUpperCase(Locale.ROOT),
                event.getOption("pseudo").getAsString().strip(), prefix, account);
        return switch (result.status()) {
            case LINKED -> "✅ Compte lié. Synchronisation du rôle Joueur en attente. Contacte le staff si le rôle manque.";
            case INVALID -> "Code expiré, déjà utilisé ou pseudo incorrect. Vérifie /link en jeu.";
            case CONFLICT -> "Un des comptes est déjà lié. Vérifie la liaison avant toute déliaison.";
        };
    }

    private String pay(SlashCommandInteractionEvent event, Member member) throws SQLException {
        double amount = event.getOption("montant").getAsDouble();
        String name = event.getOption("joueur").getAsString().strip();
        var db = plugin.getDatabaseManager();
        DiscordPaymentRepository.Payment payment;
        try (var conn = db.getConnection()) {
            payment = DiscordPaymentRepository.pay(conn, event.getId(), member.getId(), name, amount, db.isSQLite());
        } catch (SQLException failure) {
            // Si la connexion a lâché pendant le commit, lire le reçu sur une autre connexion.
            try (var check = db.getConnection()) {
                if (DiscordPaymentRepository.committed(check, event.getId())) return "Paiement déjà validé.";
            }
            throw failure;
        }
        return switch (payment.status()) {
            case INVALID -> "Montant invalide.";
            case UNLINKED -> "Compte non lié. Utilise /link.";
            case SELF -> "Tu ne peux pas te payer toi-même.";
            case UNKNOWN -> "Destinataire inconnu ou ambigu.";
            case INSUFFICIENT -> "Solde insuffisant.";
            case REPLAY -> "Paiement déjà validé.";
            case PAID -> {
                notifyPlayer(payment.recipient(), member.getEffectiveName() + " (Discord) t'a payé " + amount + " Cantox.");
                yield "✅ Paiement validé à " + name + " pour " + amount + " Cantox.";
            }
        };
    }

    private String daily(Member member) throws SQLException {
        UUID uuid;
        try (var conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) throw new SQLException("Connexion indisponible");
            try (var ps = conn.prepareStatement("SELECT uuid FROM discord_links WHERE discord_id=?")) {
                ps.setString(1, member.getId());
                try (var rs = ps.executeQuery()) {
                    if (!rs.next()) return "Compte non lié. Utilise /link.";
                    uuid = UUID.fromString(rs.getString(1));
                }
            }
        }
        int amount = DailyClaimRepository.BASE_CANTOX;
        DailyClaimRepository.Result result;
        var db = plugin.getDatabaseManager();
        try (var conn = db.getConnection()) {
            result = DailyClaimRepository.grant(conn, db.isSQLite(), uuid, amount, java.time.Clock.systemDefaultZone());
        }
        return switch (result) {
            case UNAVAILABLE -> "Récompense non confirmée. Réessaie plus tard.";
            case ALREADY_CLAIMED -> "Récompense déjà récupérée aujourd’hui.";
            case GRANTED -> {
                notifyPlayer(uuid, "Récompense quotidienne reçue depuis Discord, +" + amount + " Cantox.");
                yield "✅ Tu as reçu " + amount + " Cantox.";
            }
        };
    }

    private void notifyPlayer(UUID uuid, String text) {
        plugin.runSync(() -> plugin.notifyOnlinePlayer(uuid, "§8[§6Cantale§8] §e" + text));
    }
}
