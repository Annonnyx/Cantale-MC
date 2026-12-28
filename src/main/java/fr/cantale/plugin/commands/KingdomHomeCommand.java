package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /fhome} {@code /rhome} : alias de {@code /r home}.
 */
public final class KingdomHomeCommand implements CommandExecutor {

    private final FactionCommand factionCommand;

    public KingdomHomeCommand(CantalePlugin plugin, FactionCommand factionCommand) {
        this.factionCommand = factionCommand;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        String[] forwarded = new String[args.length + 1];
        forwarded[0] = "home";
        System.arraycopy(args, 0, forwarded, 1, args.length);
        return factionCommand.onCommand(sender, command, "r", forwarded);
    }
}
