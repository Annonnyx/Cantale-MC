package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.world.BuildBorder;
import fr.cantale.plugin.world.WorldTopology;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;

import java.sql.SQLException;
import java.util.Locale;

final class BuildBorderControl implements Listener {
    private static final String HELP = "/mondes bordure [auto | fixe <taille> | regle <départ> <pas> <joueurs> <max>]";
    private final CantalePlugin plugin;
    private final NamespacedKey key;
    private BuildBorder rule = BuildBorder.DEFAULT;
    private int width;

    BuildBorderControl(CantalePlugin plugin) {
        this.plugin = plugin;
        key = new NamespacedKey(plugin, "build_border");
        var world = Bukkit.getWorld(WorldTopology.FACTIONS);
        if (world == null) return;
        int[] data = world.getPersistentDataContainer().get(key, PersistentDataType.INTEGER_ARRAY);
        if (data != null && data.length == 5) {
            rule = new BuildBorder(data[0], data[1], data[2], data[3]);
            width = data[4];
        }
        // Une ancienne carte peut contenir des bases éloignées. Ne jamais les enfermer dehors.
        int next = rule.growth(width, Bukkit.getOnlinePlayers().size());
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        if (!resize(world, rule, next, null)) {
            width = (int) world.getWorldBorder().getSize();
            plugin.getLogger().warning("[Build] Bordure conservée. Contrôler les positions puis /mondes bordure.");
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        World world = Bukkit.getWorld(WorldTopology.FACTIONS);
        int next = rule.growth(width, Bukkit.getOnlinePlayers().size());
        if (world != null && next > width) resize(world, rule, next, null);
    }

    static boolean admin(CantalePlugin plugin, CommandSender sender) {
        return sender instanceof ConsoleCommandSender || sender instanceof Player p
                && WarpCommand.adminRank(plugin.getRankManager().getRank(p));
    }

    boolean execute(CommandSender sender, String[] args) {
        var world = Bukkit.getWorld(WorldTopology.FACTIONS);
        if (world == null) return say(sender, "Monde Build indisponible.");
        int current = (int) world.getWorldBorder().getSize();
        if (args.length == 1) {
            say(sender, "Build · " + current + " × " + current + " blocs · " + (rule.step() == 0 ? "fixe"
                    : "départ " + rule.initial() + ", +" + rule.step() + " par groupe de " + rule.group()
                    + " joueurs en ligne, plafond " + rule.maximum() + "."));
            if (admin(plugin, sender)) say(sender, HELP);
            return true;
        }
        if (!admin(plugin, sender)) return say(sender, "Modification réservée aux administrateurs et propriétaires.");
        try {
            boolean confirm = args[args.length - 1].equalsIgnoreCase("confirmer");
            int len = args.length - (confirm ? 1 : 0);
            BuildBorder next = switch (args[1].toLowerCase(Locale.ROOT)) {
                case "auto" -> len == 2 ? BuildBorder.DEFAULT : null;
                case "fixe" -> len == 3 ? BuildBorder.fixed(Integer.parseInt(args[2])) : null;
                case "regle" -> len == 6 ? new BuildBorder(Integer.parseInt(args[2]), Integer.parseInt(args[3]),
                        Integer.parseInt(args[4]), Integer.parseInt(args[5])) : null;
                default -> null;
            };
            if (next == null) return say(sender, HELP);
            int size = next.target(Bukkit.getOnlinePlayers().size());
            if (next.step() > 0) size = Math.max(size, Math.min(current, next.maximum()));
            if (size < current && !confirm) {
                return say(sender, "Réduction à " + size + " blocs. Vérifie les constructions puis répète avec confirmer.");
            }
            if (resize(world, next, size, sender)) say(sender, "Bordure du Build enregistrée · " + size + " blocs de côté.");
        } catch (NumberFormatException e) {
            say(sender, HELP);
        } catch (IllegalArgumentException e) {
            say(sender, e.getMessage());
        }
        return true;
    }

    private boolean resize(World world, BuildBorder next, int size, CommandSender sender) {
        var border = world.getWorldBorder();
        if (size < border.getSize() || border.getCenter().getX() != 0 || border.getCenter().getZ() != 0) {
            int radius = size / 2;
            try {
                if (outside(world.getSpawnLocation(), radius)
                        || world.getPlayers().stream().anyMatch(p -> outside(p.getLocation(), radius))
                        || hasLocationsOutside(world.getName(), radius)) {
                    say(sender, "Réduction refusée. Un joueur, le spawn, un claim, un home ou un warp serait hors zone.");
                    return false;
                }
            } catch (SQLException e) {
                plugin.getLogger().warning("[Build] " + e.getMessage());
                say(sender, "Impossible de vérifier les emplacements. Taille conservée.");
                return false;
            }
        }
        border.setCenter(0, 0);
        border.setSize(size);
        border.setWarningDistance(16);
        rule = next;
        width = size;
        world.getPersistentDataContainer().set(key, PersistentDataType.INTEGER_ARRAY,
                new int[]{next.initial(), next.step(), next.group(), next.maximum(), size});
        return true;
    }

    private static boolean outside(org.bukkit.Location pos, int radius) {
        return Math.abs(pos.getX()) >= radius - 1 || Math.abs(pos.getZ()) >= radius - 1;
    }

    private boolean hasLocationsOutside(String world, int radius) throws SQLException {
        try (var conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) return true;
            for (String table : new String[]{"claims", "homes", "warps", "faction_homes", "faction_warps", "player_warps", "fwarps"}) {
                String check = table.equals("claims")
                        ? "ABS(chunk_x * 16 + 8) + 8 > ? OR ABS(chunk_z * 16 + 8) + 8 > ?"
                        : "ABS(x) >= ? OR ABS(z) >= ?";
                try (var query = conn.prepareStatement("SELECT 1 FROM " + table + " WHERE world=? AND (" + check + ") LIMIT 1")) {
                    query.setString(1, world);
                    query.setInt(2, radius);
                    query.setInt(3, radius);
                    try (var rows = query.executeQuery()) { if (rows.next()) return true; }
                }
            }
        }
        return false;
    }

    private static boolean say(CommandSender sender, String message) {
        if (sender != null) sender.sendMessage("§6[Build] §e" + message);
        return true;
    }
}
