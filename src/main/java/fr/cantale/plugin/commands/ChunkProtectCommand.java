package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.factions.HeritageChunkDAO;
import org.bukkit.Chunk;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class ChunkProtectCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;

    public ChunkProtectCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        if (!player.hasPermission("cantale.admin") && !player.isOp()) {
            player.sendMessage("§cRéservé au staff.");
            return true;
        }
        if (args.length < 1) {
            player.sendMessage("§8[§6Patrimoine§8] §7Usage : /chunkprotect <add|remove|list>");
            return true;
        }
        HeritageChunkDAO dao = plugin.getHeritageChunkDAO();
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("list")) {
            List<HeritageChunkDAO.HeritageChunk> chunks = dao.list();
            if (chunks.isEmpty()) {
                player.sendMessage("§8[§6Patrimoine§8] §7Aucun chunk protégé.");
                return true;
            }
            player.sendMessage("§8[§6Patrimoine§8] §7Chunks :");
            for (HeritageChunkDAO.HeritageChunk chunk : chunks) {
                player.sendMessage("§e" + chunk.world() + " §7" + chunk.chunkX() + " " + chunk.chunkZ());
            }
            return true;
        }
        Chunk chunk = player.getLocation().getChunk();
        if (sub.equals("remove")) {
            if (!dao.remove(chunk.getWorld().getName(), chunk.getX(), chunk.getZ())) {
                player.sendMessage("§8[§6Patrimoine§8] §cCe chunk n'est pas un patrimoine.");
                return true;
            }
            player.sendMessage("§8[§6Patrimoine§8] §aPatrimoine retiré.");
            return true;
        }
        if (!sub.equals("add")) {
            player.sendMessage("§8[§6Patrimoine§8] §7Usage : /chunkprotect <add|remove|list>");
            return true;
        }
        Claim claim = plugin.getFactionManager().getClaimAt(chunk.getWorld().getName(), chunk.getX(), chunk.getZ());
        if (claim == null) {
            player.sendMessage("§8[§6Patrimoine§8] §cLe patrimoine se pose sur un claim.");
            return true;
        }
        if (chunkHasStorage(chunk)) {
            player.sendMessage("§8[§6Patrimoine§8] §cStockage interdit dans un chunk patrimoine.");
            return true;
        }
        if (!dao.add(chunk.getWorld().getName(), chunk.getX(), chunk.getZ())) {
            player.sendMessage("§8[§6Patrimoine§8] §cImpossible d'enregistrer ce chunk.");
            return true;
        }
        player.sendMessage("§8[§6Patrimoine§8] §aChunk marqué patrimoine. Indestructible, même en guerre.");
        return true;
    }

    private static boolean chunkHasStorage(Chunk chunk) {
        for (BlockState state : chunk.getTileEntities()) {
            if (state instanceof Container) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("add", "remove", "list").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
