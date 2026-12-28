package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.quests.SeasonManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

public class SaisonCommand implements CommandExecutor, TabCompleter {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final CantalePlugin plugin;

    public SaisonCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        SeasonManager seasons = plugin.getQuestEngine().seasons();
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sendStatus(sender, seasons);
            return true;
        }
        if (!sender.hasPermission("cantale.admin")) {
            sender.sendMessage("§cPermission refusée.");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "start" -> {
                if (seasons.startNew("admin:" + sender.getName())) {
                    plugin.getQuestEngine().refreshPools();
                    Bukkit.broadcastMessage("§8[§6Cantale§8] §dUne nouvelle saison commence !");
                    if (plugin.getDiscordRelay() != null) {
                        plugin.getDiscordRelay().season("Saison ouverte", "Une nouvelle saison Cantale commence.");
                    }
                }
            }
            case "snapshot" -> {
                String path = plugin.getSeasonSoftResetService() != null
                        ? plugin.getSeasonSoftResetService().snapshot("staff:" + sender.getName())
                        : null;
                sender.sendMessage(path != null ? "§aSnapshot : " + path : "§cSnapshot impossible.");
                if (path != null && plugin.getDiscordRelay() != null) {
                    plugin.getDiscordRelay().season("Snapshot saison", "Archive : `" + path + "`");
                }
            }
            case "close", "reset" -> {
                if (plugin.getSeasonSoftResetService() != null
                        && plugin.getSeasonSoftResetService().closeAndReset(sender.getName())) {
                    sender.sendMessage("§aSaison close et soft reset appliqué.");
                    if (plugin.getDiscordRelay() != null) {
                        plugin.getDiscordRelay().season("Soft reset",
                                "Saison close. Cantox / prestige / HDV reset. Couronnes et cosmétiques conservés.");
                    }
                } else {
                    sender.sendMessage("§cSoft reset impossible.");
                }
            }
            default -> sendStatus(sender, seasons);
        }
        return true;
    }

    private void sendStatus(CommandSender sender, SeasonManager seasons) {
        ZonedDateTime start = ZonedDateTime.ofInstant(Instant.ofEpochSecond(seasons.startedAt()), SeasonManager.PARIS);
        ZonedDateTime end = ZonedDateTime.ofInstant(Instant.ofEpochSecond(seasons.endsAt()), SeasonManager.PARIS);
        long day = Math.max(1, (System.currentTimeMillis() / 1000L - seasons.startedAt()) / 86_400L + 1);
        sender.sendMessage("§8[§6Cantale§8] §7Saison §e#" + seasons.currentId()
                + " §7jour §e" + day
                + " §7(depuis " + FMT.format(start) + ") jusqu'au §e" + FMT.format(end) + " §7(Paris).");
        sender.sendMessage("§7Staff : /saison status|snapshot|close|reset");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("status", "snapshot", "close", "reset", "start");
        }
        return List.of();
    }
}
