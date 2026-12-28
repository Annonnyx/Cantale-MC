package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * {@code /guide} (alias {@code /tuto}, {@code /aide}, {@code /tutoriel}) : relance le tutoriel S1.
 */
public class GuideCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;

    public GuideCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        if (plugin.getTutorialManager() == null) {
            player.sendMessage("§cLe guide n'est pas disponible.");
            return true;
        }
        if (args.length == 0) {
            plugin.getTutorialManager().startTutorial(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "next", "suite", "continuer" -> plugin.getTutorialManager().nextStep(player);
            case "skip", "passer" -> plugin.getTutorialManager().skipTutorial(player);
            default -> plugin.getTutorialManager().startTutorial(player);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("next", "skip").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
