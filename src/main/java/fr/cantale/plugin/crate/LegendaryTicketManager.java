package fr.cantale.plugin.crate;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

/**
 * Gestion des tickets légendaires gagnés en jeu.
 * Chaque ticket est numéroté, enregistré en base, et un salon Discord est ouvert automatiquement.
 */
public class LegendaryTicketManager {

    private final CantalePlugin plugin;

    public LegendaryTicketManager(CantalePlugin plugin) {
        this.plugin = plugin;
        createTable();
    }

    private void createTable() {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS legendary_tickets (
                    id INTEGER PRIMARY KEY AUTO_INCREMENT,
                    ticket_number VARCHAR(32) NOT NULL UNIQUE,
                    player_uuid VARCHAR(36) NOT NULL,
                    player_name VARCHAR(255) NOT NULL,
                    discord_id VARCHAR(32),
                    status VARCHAR(16) DEFAULT 'OPEN',
                    created_at INTEGER DEFAULT 0,
                    used_at INTEGER DEFAULT 0
                )
                """.replace("AUTO_INCREMENT", plugin.getDatabaseManager().isSQLite() ? "AUTOINCREMENT" : "AUTO_INCREMENT"));
        } catch (Exception e) {
            plugin.getLogger().warning("[LegendaryTicket] Impossible de créer/vérifier la table : " + e.getMessage());
        }
    }

    /**
     * Appelé quand un joueur gagne un ticket légendaire.
     */
    public void onTicketWon(Player player) {
        UUID uuid = player.getUniqueId();
        String name = player.getName();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String discordId = getLinkedDiscordId(uuid);
            String ticketNumber = generateTicketNumber(uuid.toString(),name,discordId);
            if (ticketNumber == null) {
                Bukkit.getScheduler().runTask(plugin, () ->
                    player.sendMessage("§8[§6Cantale§8] §cErreur lors de la création du ticket légendaire. Contacte un administrateur."));
                return;
            }

            Bukkit.getScheduler().runTask(plugin, () -> {
                player.sendMessage("§8[§6Cantale§8] §6Tu as obtenu le §lTicket Légendaire §r§6#" + ticketNumber + "§6 !");
                player.sendMessage("§7Demande enregistrée. Vérification de l’accès Discord en cours.");
                var bot = plugin.getDiscordBot();
                if (bot != null) bot.legendary().openDiscordTicket(uuid, name, ticketNumber, discordId);
            });
        });
    }

    private String generateTicketNumber(String uuid, String name, String discordId) {
        long now = System.currentTimeMillis() / 1000;
        String insert = "INSERT INTO legendary_tickets (ticket_number, player_uuid, player_name, discord_id, status, created_at) VALUES (?, ?, ?, ?, 'PENDING', ?)";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement ps = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
            conn.setAutoCommit(false);
            ps.setString(1, "P-" + UUID.randomUUID().toString().substring(0,20));
            ps.setString(2, uuid);
            ps.setString(3, name);
            ps.setString(4, discordId);
            ps.setLong(5, now);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    String ticketNumber = String.format("LT-%05d", id);
                    try (PreparedStatement upd = conn.prepareStatement("UPDATE legendary_tickets SET ticket_number = ? WHERE id = ?")) {
                        upd.setString(1, ticketNumber);
                        upd.setInt(2, id);
                        upd.executeUpdate();
                    }
                    conn.commit();
                    return ticketNumber;
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("[LegendaryTicket] Erreur génération numéro : " + e.getMessage());
        }
        return null;
    }

    private String getLinkedDiscordId(UUID uuid) {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT discord_id FROM discord_links WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("discord_id");
            }
        } catch (Exception e) {
            plugin.getLogger().warning("[LegendaryTicket] Erreur récupération lien Discord : " + e.getMessage());
        }
        return null;
    }

}
