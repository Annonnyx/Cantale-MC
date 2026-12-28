package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;

/**
 * Jury build S1 : même grille que {@code /top grade}.
 */
public final class JuryCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;

    public JuryCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cantale.admin") && !sender.hasPermission("cantale.moderator")) {
            sender.sendMessage("§cStaff uniquement.");
            return true;
        }
        if (args.length < 2 || !args[0].equalsIgnoreCase("build")) {
            sender.sendMessage("§7/jury build <royaume> [originalité] [technique] [taille] [finition]");
            sender.sendMessage("§7Notes /25. Sans notes : rappel de la grille.");
            return true;
        }
        var faction = plugin.getFactionManager().getFaction(args[1]);
        if (faction == null) {
            sender.sendMessage("§cRoyaume introuvable.");
            return true;
        }
        if (args.length < 6) {
            sender.sendMessage("§eJury Build — " + faction.getName());
            sender.sendMessage("§7Originalité / Technique / Taille / Finition, chacune sur 25.");
            sender.sendMessage("§7Usage : /jury build " + faction.getName() + " <o> <t> <s> <f>");
            return true;
        }
        try {
            plugin.getKingdomRankingManager().setBuildScore(faction.getId(),
                    Double.parseDouble(args[2]), Double.parseDouble(args[3]),
                    Double.parseDouble(args[4]), Double.parseDouble(args[5]));
            sender.sendMessage("§aNote Build enregistrée pour " + faction.getName() + ".");
            plugin.getLogger().info("[Jury] " + sender.getName() + " a noté " + faction.getName());
        } catch (NumberFormatException e) {
            sender.sendMessage("§cNotes numériques /25.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("build");
        }
        return List.of();
    }
}
