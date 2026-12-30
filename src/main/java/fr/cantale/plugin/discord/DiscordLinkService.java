package fr.cantale.plugin.discord;

import fr.cantale.plugin.discord.host.DiscordHost;
import fr.cantale.plugin.database.DiscordLinkRepository;
import java.time.Clock;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Service central des liaisons Discord ↔ Minecraft ({@code discord_links}).
 * Utilisé par {@code /link} (joueur), {@code /unlink}, {@code /linkforce} et {@code /forceunlink}.
 */
public class DiscordLinkService {

    private static final Pattern DISCORD_SNOWFLAKE = Pattern.compile("^[0-9]{17,20}$");
    static final long JOUEUR_ROLE_ID = 1504909677786300577L;

    private final DiscordHost plugin;

    public DiscordLinkService(DiscordHost plugin) {
        this.plugin = plugin;
    }

    public boolean isValidDiscordSnowflake(String discordId) {
        if (discordId == null || discordId.isBlank()) return false;
        String trimmed = discordId.trim();
        if (!DISCORD_SNOWFLAKE.matcher(trimmed).matches()) return false;
        try {
            long id = Long.parseUnsignedLong(trimmed);
            // Snowflake Discord : epoch 2015 ; refuse les IDs trop petits
            return id >= 1_000_000_000_000_000L;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Résout un joueur MC par pseudo : online → table {@code players} → OfflinePlayer connu.
     */
    public ResolvedPlayer resolveMinecraftPlayer(String username) {
        if (username == null || username.isBlank()) return null;
        String name = username.trim();

        if (plugin.embedded() && Bukkit.isPrimaryThread()) {
            Player online = Bukkit.getPlayerExact(name);
            if (online == null) {
                String stripped = fr.cantale.plugin.network.BedrockIdentity.stripPrefix(name);
                String prefix = fr.cantale.plugin.network.BedrockIdentity.usernamePrefix();
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (p.getName().equalsIgnoreCase(name)
                            || p.getName().equalsIgnoreCase(stripped)
                            || (!prefix.isEmpty() && p.getName().equalsIgnoreCase(prefix + stripped))
                            || fr.cantale.plugin.network.BedrockIdentity.stripPrefix(p.getName()).equalsIgnoreCase(stripped)) {
                        online = p;
                        break;
                    }
                }
            }
            if (online != null) {
                return new ResolvedPlayer(online.getUniqueId().toString(), online.getName());
            }

        }
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT uuid, username FROM players WHERE username = ? COLLATE utf8mb4_general_ci LIMIT 1")) {
            stmt.setString(1, name);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new ResolvedPlayer(rs.getString("uuid"), rs.getString("username"));
                }
            }
        } catch (Exception e) {
            // SQLite n'a pas COLLATE utf8mb4_general_ci — fallback case-insensitive
            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(
                     "SELECT uuid, username FROM players WHERE LOWER(username) = LOWER(?) LIMIT 1")) {
                stmt.setString(1, name);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return new ResolvedPlayer(rs.getString("uuid"), rs.getString("username"));
                    }
                }
            } catch (Exception e2) {
                plugin.getLogger().warning("[DiscordLink] Résolution joueur DB: " + e2.getMessage());
            }
        }

        String stripped = fr.cantale.plugin.network.BedrockIdentity.stripPrefix(name);
        if (!stripped.equals(name)) {
            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(
                     "SELECT uuid, username FROM players WHERE LOWER(username) = LOWER(?) LIMIT 1")) {
                stmt.setString(1, stripped);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return new ResolvedPlayer(rs.getString("uuid"), rs.getString("username"));
                    }
                }
            } catch (Exception ignored) {
            }
        }

        // Bedrock : ne jamais fabriquer un UUID Java hors-ligne (Floodgate a un UUID distinct).
        if (fr.cantale.plugin.network.BedrockIdentity.floodgatePresent()
                && (name.startsWith(".") || name.startsWith(fr.cantale.plugin.network.BedrockIdentity.usernamePrefix()))) {
            return null;
        }

        if (!plugin.embedded() || !Bukkit.isPrimaryThread()) return null;
        OfflinePlayer offline = Bukkit.getOfflinePlayer(name);
        if (offline.hasPlayedBefore() || offline.isOnline()) {
            String resolvedName = offline.getName() != null ? offline.getName() : name;
            return new ResolvedPlayer(offline.getUniqueId().toString(), resolvedName);
        }

        return null;
    }

    public DiscordLinkRepository.Result redeem(String code, String pseudo, String prefix,
                                                DiscordLinkRepository.Account account) throws java.sql.SQLException {
        DiscordLinkRepository.Result result;
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            result = DiscordLinkRepository.redeem(conn, plugin.getDatabaseManager().isSQLite(),
                    account, code, pseudo, prefix, Clock.systemUTC());
        }
        if (result.status() == DiscordLinkRepository.Status.LINKED) {
            applyPostLinkRoles(result.player().toString(), account.id());
        }
        return result;
    }

    /** Remplacement explicite réservé aux commandes administrateur. */
    public ForceLinkResult forceLink(String mcUsername, String discordIdRaw,
                                     String discordUsername, String discordDisplayName) {
        String discordId = discordIdRaw == null ? "" : discordIdRaw.trim();
        if (!isValidDiscordSnowflake(discordId)) {
            return ForceLinkResult.fail("ID Discord invalide. Attendu : snowflake numérique (17–20 chiffres).");
        }

        ResolvedPlayer player = resolveMinecraftPlayer(mcUsername);
        if (player == null) {
            return ForceLinkResult.fail("Joueur Minecraft introuvable : « " + mcUsername + " » "
                + "(ni en ligne, ni dans la table players, ni connu du serveur).");
        }

        String username = discordUsername;
        String displayName = discordDisplayName;
        if ((username == null || displayName == null) && plugin.getDiscordBot() != null
            && plugin.getDiscordBot().isConnected()) {
            try {
                var jda = plugin.getDiscordBot().getJda();
                var user = jda.retrieveUserById(discordId).complete();
                if (user != null) {
                    if (username == null) username = user.getName();
                    if (displayName == null) {
                        displayName = user.getGlobalName() != null ? user.getGlobalName() : user.getName();
                    }
                }
            } catch (Exception ignored) {
                // Membre hors cache / ID hors serveur : on lie quand même
            }
        }

        List<DiscordLinkRepository.Previous> previous;
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            previous = DiscordLinkRepository.replace(conn, plugin.getDatabaseManager().isSQLite(), player.uuid(),
                    new DiscordLinkRepository.Account(discordId, username, displayName), Clock.systemUTC());
        } catch (Exception error) {
            plugin.getLogger().warning("[DiscordLink] Remplacement non confirmé pour " + player.uuid());
            return ForceLinkResult.fail("Liaison non confirmée. Vérifie les comptes avant de réessayer.");
        }
        List<String> conflicts = new ArrayList<>();
        for (var link : previous) {
            conflicts.add("Discord " + link.discord() + " ↔ " + link.uuid());
            if (!link.discord().equals(discordId)) applyPostUnlinkRoles(link.uuid(), link.discord());
        }
        plugin.getLogger().info("[DiscordLink] Remplacement validé pour " + player.uuid()
                + " vers " + discordId + ", associations précédentes : " + conflicts);
        // Rôles Discord (Joueur + faction) — best effort
        applyPostLinkRoles(player.uuid(), discordId);

        StringBuilder msg = new StringBuilder();
        msg.append("Liaison forcée : **").append(player.username()).append("** (`")
            .append(player.uuid()).append("`) ↔ Discord `").append(discordId).append("`");
        if (!conflicts.isEmpty()) {
            msg.append("\nAnciennes associations remplacées : ").append(String.join(" ; ", conflicts));
        }
        return ForceLinkResult.ok(msg.toString(), player, discordId, conflicts);
    }

    /**
     * Infos de liaison pour un UUID Minecraft (affichage avant confirm {@code /unlink}).
     */
    public LinkInfo getLinkInfo(String uuid) {
        if (uuid == null || uuid.isBlank()) return LinkInfo.empty();
        String discordId = null;
        String discordUsername = null;
        boolean hadWebCodes = false;
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT discord_id, discord_username FROM discord_links WHERE uuid = ?")) {
                stmt.setString(1, uuid);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        discordId = rs.getString("discord_id");
                        discordUsername = rs.getString("discord_username");
                    }
                }
            }
            hadWebCodes = countWebLinkCodes(conn, uuid) > 0;
        } catch (Exception e) {
            plugin.getLogger().warning("[DiscordLink] getLinkInfo error: " + e.getMessage());
        }
        return new LinkInfo(discordId, discordUsername, hadWebCodes);
    }

    /**
     * Délie le compte Minecraft (UUID) : {@code discord_links}, codes {@code /link} en attente,
     * et éventuels restes {@code web_link_codes} (ancien {@code /web link}).
     */
    public UnlinkResult unlinkByUuid(String uuid, String displayName) {
        if (uuid == null || uuid.isBlank()) {
            return UnlinkResult.fail("UUID Minecraft invalide.");
        }
        String name = displayName == null || displayName.isBlank() ? uuid : displayName;

        String discordId = null;
        String discordUsername = null;
        boolean hadWebCodes = false;

        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT discord_id, discord_username FROM discord_links WHERE uuid = ?")) {
                stmt.setString(1, uuid);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        discordId = rs.getString("discord_id");
                        discordUsername = rs.getString("discord_username");
                    }
                }
            }

            hadWebCodes = countWebLinkCodes(conn, uuid) > 0;

            if (discordId == null && !hadWebCodes) {
                return UnlinkResult.fail("Aucun compte Discord (ni ancien lien site) lié pour « " + name + " ».");
            }

            try (PreparedStatement stmt = conn.prepareStatement(
                "UPDATE link_codes SET used = 1 WHERE uuid = ? AND used = 0")) {
                stmt.setString(1, uuid);
                stmt.executeUpdate();
            }

            if (discordId != null) {
                String unlinked = discordId;
                fr.cantale.plugin.database.SqlTransaction.execute(conn, () -> {
                    if (BotStore.update(conn,"DELETE FROM discord_links WHERE uuid=? AND discord_id=?",uuid,unlinked)!=1)
                        throw new java.sql.SQLException("Association modifiée");
                    RoleCleanup.enqueue(conn,unlinked);
                    return true;
                });
            }

            deleteWebLinkCodes(conn, uuid);
        } catch (Exception e) {
            plugin.getLogger().warning("[DiscordLink] unlink error: " + e.getMessage());
            return UnlinkResult.fail("Erreur base de données lors de la déliaison : " + e.getMessage());
        }

        if (discordId != null) {
            applyPostUnlinkRoles(uuid, discordId);
        }

        StringBuilder msg = new StringBuilder();
        msg.append("Liaison supprimée pour **").append(name).append("**");
        if (discordId != null) {
            msg.append(" (Discord `").append(discordId).append("`");
            if (discordUsername != null && !discordUsername.isBlank()) {
                msg.append(" / ").append(discordUsername);
            }
            msg.append(")");
        }
        if (hadWebCodes) {
            msg.append(". Ancien(s) code(s) site nettoyé(s).");
        }
        msg.append(". Reliaison possible avec /link.");
        return UnlinkResult.ok(msg.toString(), name, discordId, hadWebCodes);
    }

    public UnlinkResult unlinkByMinecraftName(String mcUsername) {
        ResolvedPlayer player = resolveMinecraftPlayer(mcUsername);
        if (player == null) {
            return UnlinkResult.fail("Joueur Minecraft introuvable : « " + mcUsername + " » "
                + "(ni en ligne, ni dans la table players, ni connu du serveur).");
        }
        return unlinkByUuid(player.uuid(), player.username());
    }

    public UnlinkResult unlinkByDiscordId(String discordIdRaw) {
        String discordId = discordIdRaw == null ? "" : discordIdRaw.trim();
        if (discordId.isBlank()) {
            return UnlinkResult.fail("ID Discord invalide.");
        }
        String uuid = null;
        String username = null;
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT uuid FROM discord_links WHERE discord_id = ?")) {
            stmt.setString(1, discordId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) uuid = rs.getString("uuid");
            }
        } catch (Exception e) {
            plugin.getLogger().warning("[DiscordLink] unlinkByDiscordId lookup: " + e.getMessage());
            return UnlinkResult.fail("Erreur base de données lors de la déliaison : " + e.getMessage());
        }
        if (uuid == null) {
            return UnlinkResult.fail("Aucun compte Minecraft lié à ce Discord.");
        }
        username = uuid;
        try (Connection db = plugin.getDatabaseManager().getConnection();
             var query = db.prepareStatement("SELECT username FROM players WHERE uuid=?")) {
            query.setString(1,uuid);
            try (var rs = query.executeQuery()) { if (rs.next()) username = rs.getString(1); }
        } catch (Exception ignored) {
            // Le nom est facultatif pour une déliaison par identifiant.
        }
        return unlinkByUuid(uuid, username);
    }

    private int countWebLinkCodes(Connection conn, String uuid) {
        try (PreparedStatement stmt = conn.prepareStatement(
            "SELECT COUNT(*) FROM web_link_codes WHERE player_uuid = ?")) {
            stmt.setString(1, uuid);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (Exception e) {
            String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (msg.contains("no such table") || msg.contains("doesn't exist") || msg.contains("unknown table")) {
                return 0;
            }
            plugin.getLogger().warning("[DiscordLink] countWebLinkCodes: " + e.getMessage());
        }
        return 0;
    }

    private void deleteWebLinkCodes(Connection conn, String uuid) {
        try (PreparedStatement stmt = conn.prepareStatement(
            "DELETE FROM web_link_codes WHERE player_uuid = ?")) {
            stmt.setString(1, uuid);
            stmt.executeUpdate();
        } catch (Exception e) {
            String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (msg.contains("no such table") || msg.contains("doesn't exist") || msg.contains("unknown table")) {
                return;
            }
            plugin.getLogger().warning("[DiscordLink] deleteWebLinkCodes: " + e.getMessage());
        }
    }

    private void applyPostUnlinkRoles(String uuidStr, String discordId) {
        if (plugin.getDiscordBot() != null) plugin.getDiscordBot().resumeUnlinks();
    }

    void applyPostLinkRoles(String uuidStr, String discordId) {
        if (plugin.getDiscordBot() == null || !plugin.getDiscordBot().isConnected()) return;
        try {
            UUID playerUuid = UUID.fromString(uuidStr);
            var jda = plugin.getDiscordBot().getJda();
            var guild = jda.getGuildById(plugin.getDiscordBot().getConfig().getGuildId());
            if (guild == null) return;

            guild.retrieveMemberById(discordId).queue(member -> {
                var joueurRole = guild.getRoleById(JOUEUR_ROLE_ID);
                if (joueurRole != null && !member.getRoles().contains(joueurRole)) {
                    guild.addRoleToMember(member, joueurRole).queue(
                        success -> {},
                        error -> plugin.getLogger().warning(
                            "[DiscordLink] Rôle Joueur: " + error.getMessage())
                    );
                }
                plugin.runSync(() -> {
                    boolean inFaction = plugin.getFactionManager() != null
                            && plugin.getFactionManager().getPlayerFaction(playerUuid) != null;
                    plugin.getDiscordBot().syncFactionRoleForPlayer(playerUuid, inFaction);
                    plugin.runAsync(() -> plugin.getDiscordBot().syncSubscriptionRoles(playerUuid,
                            plugin.perkRank(playerUuid)));
                });
            }, error -> plugin.getLogger().info(
                "[DiscordLink] Membre Discord " + discordId + " introuvable sur la guilde (lien DB OK)."));
        } catch (Exception e) {
            plugin.getLogger().warning("[DiscordLink] applyPostLinkRoles: " + e.getMessage());
        }
    }

    public record ResolvedPlayer(String uuid, String username) {}

    public record ForceLinkResult(
        boolean success,
        String message,
        ResolvedPlayer player,
        String discordId,
        List<String> conflicts
    ) {
        public static ForceLinkResult ok(String message, ResolvedPlayer player, String discordId, List<String> conflicts) {
            return new ForceLinkResult(true, message, player, discordId, conflicts);
        }

        public static ForceLinkResult fail(String message) {
            return new ForceLinkResult(false, message, null, null, List.of());
        }

        /** Message Minecraft (codes couleur §). */
        public String toMinecraftMessage() {
            String plain = message
                .replace("**", "")
                .replace("`", "");
            if (success) {
                return "§8[§6Cantale§8] §a" + plain.replace("\n", "\n§8[§6Cantale§8] §7");
            }
            return "§8[§6Cantale§8] §c" + plain;
        }
    }

    public record LinkInfo(String discordId, String discordUsername, boolean hadWebCodes) {
        public static LinkInfo empty() {
            return new LinkInfo(null, null, false);
        }

        public boolean isLinked() {
            return discordId != null || hadWebCodes;
        }
    }

    public record UnlinkResult(
        boolean success,
        String message,
        String playerName,
        String discordId,
        boolean cleanedWebCodes
    ) {
        public static UnlinkResult ok(String message, String playerName, String discordId, boolean cleanedWebCodes) {
            return new UnlinkResult(true, message, playerName, discordId, cleanedWebCodes);
        }

        public static UnlinkResult fail(String message) {
            return new UnlinkResult(false, message, null, null, false);
        }

        public String toMinecraftMessage() {
            String plain = message
                .replace("**", "")
                .replace("`", "");
            if (success) {
                return "§8[§6Cantale§8] §a" + plain.replace("\n", "\n§8[§6Cantale§8] §7");
            }
            return "§8[§6Cantale§8] §c" + plain;
        }
    }
}
