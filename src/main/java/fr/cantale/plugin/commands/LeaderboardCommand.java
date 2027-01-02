package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.leaderboard.LeaderboardManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class LeaderboardCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;
    private final LeaderboardManager leaderboardManager;

    public LeaderboardCommand(CantalePlugin plugin) {
        this.plugin = plugin;
        this.leaderboardManager = new LeaderboardManager(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 && sender instanceof org.bukkit.entity.Player viewer) {
            plugin.getUIManager().getNavigationManager().openUI(viewer,
                    new fr.cantale.plugin.ui.inventory.LeaderboardUI(plugin,viewer));
            return true;
        }
        if (args.length == 0) {
            showKingdomBoard(sender, "pvp", 10);
            showKingdomBoard(sender, "build", 10);
            showKingdomBoard(sender, "eco", 10);
            showKingdomBoard(sender, "events", 10);
            return true;
        }

        String type = args[0].toLowerCase();
        int limit = 10;
        
        if (args.length >= 2 && !type.equals("grade") && !type.equals("note") && !type.equals("vote")) {
            try {
                limit = Math.min(Math.max(Integer.parseInt(args[1]), 1), 50);
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cLe nombre doit être entre 1 et 50."));
                return true;
            }
        }

        switch (type) {
            case "pvp":
            case "build":
            case "eco":
            case "economie":
            case "events":
            case "event":
                showKingdomBoard(sender, type, limit);
                break;
            case "grade":
            case "note":
                gradeBuild(sender, args);
                break;
            case "vote":
                voteBoard(sender, args);
                break;
            case "kills":
            case "kill":
                showTopKills(sender, limit);
                break;
            case "deaths":
            case "death":
                showTopDeaths(sender, limit);
                break;
            case "richest":
            case "money":
            case "balance":
                showTopRichest(sender, limit);
                break;
            case "factions":
            case "faction":
                showTopFactions(sender, limit);
                break;
            case "chat_reactions":
            case "reactions":
            case "reaction":
            case "chat":
                showTopChatReactions(sender, limit);
                break;
            default:
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cType inconnu : &e" + type));
                sendHelp(sender);
                break;
        }

        return true;
    }

    private void showTopKills(CommandSender sender, int limit) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&6=== Top " + limit + " Kills ==="));
        
        for (LeaderboardManager.LeaderboardEntry entry : leaderboardManager.getTopKills(limit)) {
            String medal = getMedal(entry.getRank());
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', 
                medal + " &e#" + entry.getRank() + " &7- &f" + entry.getName() + " &7: &a" + entry.getValue() + " kills"
            ));
        }
    }

    private void showTopDeaths(CommandSender sender, int limit) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&6=== Top " + limit + " Morts ==="));
        
        for (LeaderboardManager.LeaderboardEntry entry : leaderboardManager.getTopDeaths(limit)) {
            String medal = getMedal(entry.getRank());
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', 
                medal + " &e#" + entry.getRank() + " &7- &f" + entry.getName() + " &7: &c" + entry.getValue() + " morts"
            ));
        }
    }

    private void showTopRichest(CommandSender sender, int limit) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&6=== Top " + limit + " Plus Riches ==="));
        
        for (LeaderboardManager.LeaderboardEntry entry : leaderboardManager.getTopRichest(limit)) {
            String medal = getMedal(entry.getRank());
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', 
                medal + " &e#" + entry.getRank() + " &7- &f" + entry.getName() + " &7: &6" + entry.getValue() + " Cantox"
            ));
        }
    }

    private void showTopFactions(CommandSender sender, int limit) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&6=== Top " + limit + " Royaumes ==="));
        
        for (LeaderboardManager.FactionLeaderboardEntry entry : leaderboardManager.getTopFactions(limit)) {
            String medal = getMedal(entry.getRank());
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', 
                medal + " &e#" + entry.getRank() + " &7- &f" + entry.getName() + " &7: &6" + entry.getBalance() + " Cantox &7(Prestige: &b" + entry.getPrestige() + "&7)"
            ));
        }
    }

    private void showTopChatReactions(CommandSender sender, int limit) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&6=== Top " + limit + " Réactions Chat ==="));

        for (LeaderboardManager.LeaderboardEntry entry : leaderboardManager.getTopChatReactions(limit)) {
            String medal = getMedal(entry.getRank());
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
                medal + " &e#" + entry.getRank() + " &7- &f" + entry.getName() + " &7: &a" + entry.getValue() + " victoires"
            ));
        }
    }

    private void showKingdomBoard(CommandSender sender, String type, int limit) {
        if (plugin.getKingdomRankingManager() == null) {
            sender.sendMessage("§cClassements indisponibles.");
            return;
        }
        var board = switch (type) {
            case "build" -> fr.cantale.plugin.leaderboard.KingdomRankingManager.Board.BUILD;
            case "eco", "economie" -> fr.cantale.plugin.leaderboard.KingdomRankingManager.Board.ECO;
            case "events", "event" -> fr.cantale.plugin.leaderboard.KingdomRankingManager.Board.EVENTS;
            default -> fr.cantale.plugin.leaderboard.KingdomRankingManager.Board.PVP;
        };
        sender.sendMessage("§6=== Top " + limit + " " + board.name() + " ===");
        for (var entry : plugin.getKingdomRankingManager().top(board, limit)) {
            sender.sendMessage("§e#" + entry.rank() + " §f" + entry.name() + " §7: §a" + String.format("%.0f", entry.score()));
        }
    }

    private void gradeBuild(CommandSender sender, String[] args) {
        if (!sender.hasPermission("cantale.admin") && !sender.hasPermission("cantale.moderator")) {
            sender.sendMessage("§cStaff uniquement.");
            return;
        }
        if (args.length < 6) {
            sender.sendMessage("§cUsage : /top grade <royaume> <originalité> <technique> <taille> <finition>");
            return;
        }
        var faction = plugin.getFactionManager().getFaction(args[1]);
        if (faction == null) {
            sender.sendMessage("§cRoyaume introuvable.");
            return;
        }
        try {
            plugin.getKingdomRankingManager().setBuildScore(faction.getId(),
                    Double.parseDouble(args[2]), Double.parseDouble(args[3]),
                    Double.parseDouble(args[4]), Double.parseDouble(args[5]));
            sender.sendMessage("§aNote Build enregistrée pour " + faction.getName() + ".");
        } catch (NumberFormatException e) {
            sender.sendMessage("§cNotes numériques /25.");
        }
    }

    private void voteBoard(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cJoueur uniquement.");
            return;
        }
        if (args.length < 3) {
            player.sendMessage("§cUsage : /top vote <pvp|build|eco|events> <royaume>");
            return;
        }
        var faction = plugin.getFactionManager().getFaction(args[2]);
        if (faction == null) {
            player.sendMessage("§cRoyaume introuvable.");
            return;
        }
        var board = switch (args[1].toLowerCase()) {
            case "build" -> fr.cantale.plugin.leaderboard.KingdomRankingManager.Board.BUILD;
            case "eco", "economie" -> fr.cantale.plugin.leaderboard.KingdomRankingManager.Board.ECO;
            case "events" -> fr.cantale.plugin.leaderboard.KingdomRankingManager.Board.EVENTS;
            default -> fr.cantale.plugin.leaderboard.KingdomRankingManager.Board.PVP;
        };
        plugin.getKingdomRankingManager().addVote(faction.getId(), board, 1);
        player.sendMessage("§aVote d'ambiance enregistré (plafond 5 %).");
    }

    private String getMedal(int rank) {
        return switch (rank) {
            case 1 -> "🥇";
            case 2 -> "🥈";
            case 3 -> "🥉";
            default -> "";
        };
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&8[§6Cantale§8] §7=== Classements S1 ==="));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7Usage : /top <pvp|build|eco|events> [limite]"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7  - &epvp build eco events &7: 4 tableaux de royaume"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7  - &ekills &7: Top kills"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7  - &edeaths &7: Top morts"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7  - &erichest &7: Plus riches"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7  - &eroyaumes &7: Top royaumes"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7  - &echat_reactions &7: Victoires réactions chat"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7Limite : 1-50 (défaut: 10)"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("pvp", "build", "eco", "events", "kills", "deaths", "richest", "factions", "chat_reactions");
        }
        if (args.length == 2) {
            return Arrays.asList("5", "10", "15", "20", "25", "50");
        }
        return Collections.emptyList();
    }
}
