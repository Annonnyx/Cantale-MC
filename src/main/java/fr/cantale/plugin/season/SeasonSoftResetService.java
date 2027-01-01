package fr.cantale.plugin.season;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.world.WorldTopology;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Soft reset S1 : archive mondes + base, reset Cantox / prestige / HDV / quêtes.
 * Cosmétiques et Couronnes conservés. Aucun dossier n'est supprimé.
 */
public final class SeasonSoftResetService {

    private final CantalePlugin plugin;

    public SeasonSoftResetService(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public String snapshot(String reason) {
        int seasonId = plugin.getQuestEngine() != null ? plugin.getQuestEngine().seasons().currentId() : 0;
        Path archive = plugin.getDataFolder().toPath().resolve("season-archives").resolve("s" + seasonId);
        try {
            Files.createDirectories(archive);
            archiveWorlds(archive.resolve("worlds"));
            snapshotSql(archive);
            plugin.getLogger().info("[Saison] snapshot #" + seasonId + " (" + reason + ") → " + archive);
            return archive.toString();
        } catch (IOException e) {
            plugin.getLogger().severe("[Saison] snapshot : " + e.getMessage());
            return null;
        }
    }

    public boolean closeAndReset(String staff) {
        String path = snapshot("close:" + staff);
        if (path == null) {
            return false;
        }
        resetEconomy();
        resetPrestige();
        resetRankings();
        resetCollectionsAndQuests();
        if (plugin.getQuestEngine() != null) {
            plugin.getQuestEngine().seasons().startNew("reset:" + staff);
            plugin.getQuestEngine().refreshPools();
        }
        Bukkit.broadcastMessage("§8[§6Cantale§8] §dSaison close. Soft reset appliqué. Cosmétiques et Couronnes conservés.");
        if (plugin.getDiscordBot() != null && plugin.getDiscordBot().isConnected()) {
            long ch = plugin.getDiscordBot().getConfig().getMcFactionsChannelId();
            if (ch != 0L) {
                plugin.getDiscordBot().sendEmbedToChannel(ch, java.awt.Color.MAGENTA,
                        "Soft reset saison", "Staff : " + staff + "\nArchive : " + path);
            }
        }
        return true;
    }

    private void archiveWorlds(Path dest) throws IOException {
        Files.createDirectories(dest);
        for (String name : new String[]{
                WorldTopology.HUB, WorldTopology.FACTIONS, WorldTopology.RESOURCES, WorldTopology.WARZONE}) {
            World world = Bukkit.getWorld(name);
            if (world == null) {
                continue;
            }
            world.save();
            Path source = world.getWorldFolder().toPath();
            if (Files.isDirectory(source)) {
                copyTree(source, dest.resolve(name));
            }
        }
    }

    private void snapshotSql(Path archive) throws IOException {
        Path sql = archive.resolve("snapshot.txt");
        StringBuilder sb = new StringBuilder();
        sb.append("season snapshot\n");
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             Statement stmt = conn.createStatement()) {
            dump(stmt, sb, "SELECT uuid, balance, couronnes FROM players");
            dump(stmt, sb, "SELECT id, name, balance, prestige FROM factions");
        } catch (SQLException e) {
            sb.append("sql error: ").append(e.getMessage()).append('\n');
        }
        Files.writeString(sql, sb.toString());
    }

    private void dump(Statement stmt, StringBuilder sb, String query) {
        sb.append(query).append('\n');
        try (var rs = stmt.executeQuery(query)) {
            int cols = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                for (int i = 1; i <= cols; i++) {
                    if (i > 1) {
                        sb.append('\t');
                    }
                    sb.append(rs.getString(i));
                }
                sb.append('\n');
            }
        } catch (SQLException e) {
            sb.append("query error: ").append(e.getMessage()).append('\n');
        }
    }

    private void resetEconomy() {
        double start = plugin.getConfigManager().getStartBalance();
        exec("UPDATE players SET balance = " + start);
        exec("UPDATE factions SET balance = 0");
        exec("DELETE FROM auction_listings");
        exec("DELETE FROM auctions");
    }

    private void resetPrestige() {
        exec("UPDATE player_prestige SET points = 0, pending_points = 0");
        exec("UPDATE players SET prestige_crown_tier = 0");
        exec("UPDATE factions SET prestige = 0, prestige_pending = 0");
    }

    private void resetRankings() {
        exec("DELETE FROM kingdom_rankings");
        exec("UPDATE players SET kills = 0, deaths = 0, kill_streak = 0");
    }

    private void resetCollectionsAndQuests() {
        exec("DELETE FROM collection_progress");
        exec("DELETE FROM collection_claimed");
        exec("DELETE FROM quest_progress");
        exec("DELETE FROM quest_contributions");
        exec("DELETE FROM quest_winners");
    }

    private void exec(String sql) {
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("[Saison] reset SQL ignoré (" + sql + ") : " + e.getMessage());
        }
    }

    private static void copyTree(Path source, Path dest) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(dest.resolve(source.relativize(dir)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, dest.resolve(source.relativize(file)), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
