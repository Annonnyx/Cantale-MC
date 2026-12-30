package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.EventBets;
import fr.cantale.plugin.discord.BotStore;
import org.bukkit.entity.Player;
import java.util.Locale;

final class BetCommand {
    private BetCommand() {}

    static boolean execute(CantalePlugin plugin, Player player, String[] args, boolean admin) {
        String sub = args.length == 1 ? "liste" : args[1].toLowerCase(Locale.ROOT);
        var id = player.getUniqueId();
        if (sub.equals("liste")) {
            player.sendMessage("§e/events pari info <id> · /events pari miser <id> <camp> <1-1000>");
            player.sendMessage("§7Une mise définitive. Pot partagé au prorata entre gagnants, remboursement si aucun gagnant.");
            if (admin) {
                player.sendMessage("§b/events pari creer <id> <guerre|pvp|tournoi|team> <camp1> <camp2> <minutes>");
                player.sendMessage("§b/events pari fermer <id> · resultat <id> <camp> · annuler <id>");
            }
        }
        BotStore.Query<String> action = switch (sub) {
            case "liste" -> db -> EventBets.list(db, null, id);
            case "info" -> args.length != 3 ? null : db -> EventBets.list(db, args[2], id);
            case "miser" -> args.length != 5 ? null : db -> EventBets.stake(db, id, args[2], args[3], number(args[4]));
            case "creer" -> !admin || args.length != 7 ? null :
                    db -> EventBets.create(db, id, args[2], args[3], args[4], args[5], number(args[6]));
            case "fermer" -> !admin || args.length != 3 ? null : db -> EventBets.close(db, args[2]);
            case "resultat" -> !admin || args.length != 4 ? null : db -> EventBets.settle(db, id, args[2], args[3]);
            case "annuler" -> !admin || args.length != 3 ? null : db -> EventBets.settle(db, id, args[2], null);
            default -> null;
        };
        if (action == null) {
            player.sendMessage("§cCommande invalide ou non autorisée. Consulte /events pari.");
            return true;
        }
        plugin.getDiscordBot().store().submit("paris", action, message -> {
            if (admin && !sub.equals("liste") && !sub.equals("info"))
                plugin.getLogger().info("[Paris] " + id + " · " + sub + " · " + message);
            send(plugin, player, "§e" + message);
        }, () -> send(plugin, player, "§cOpération non confirmée. Consulte /events pari info <id>."));
        return true;
    }

    private static void send(CantalePlugin plugin, Player player, String text) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) player.sendMessage(text);
        });
    }

    private static int number(String value) {
        try { return Integer.parseInt(value); }
        catch (NumberFormatException e) { return -1; }
    }
}
