package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.crate.CrateManager;
import fr.cantale.plugin.crate.CrateType;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class CrateCommand implements CommandExecutor, TabCompleter {

    private static final List<String> TYPES = List.of("vote", "rare", "epic", "mythic", "legendary");

    private final CantalePlugin plugin;
    private final CrateManager crateManager;

    public CrateCommand(CantalePlugin plugin) {
        this.plugin = plugin;
        this.crateManager = plugin.getCrateManager();
    }

    private boolean adminStation(CommandSender sender) {
        return !(sender instanceof Player p) ? sender instanceof org.bukkit.command.ConsoleCommandSender
                : WarpCommand.adminRank(plugin.getRankManager().getRank(p));
    }

    private boolean station(CommandSender sender, String[] args) {
        if (!adminStation(sender)) {
            sender.sendMessage("§cStations réservées aux administrateurs et propriétaires.");
            return true;
        }
        var config = crateManager.getCrateConfig();
        if (args.length == 1 || args[1].equalsIgnoreCase("list")) {
            for (var type : CrateType.values()) sender.sendMessage(config.describeStation(type));
            sender.sendMessage("§e/crate station <vote|rare|epic|mythic> §7· vise un bloc du Hub. Ajoute reset pour revenir au fichier.");
            return true;
        }
        if (!(sender instanceof Player player) || args.length > 3 || (args.length == 3 && !args[2].equalsIgnoreCase("reset"))) {
            sender.sendMessage("§cEn jeu · /crate station <vote|rare|epic|mythic> [reset]");
            return true;
        }
        try {
            var type = CrateType.valueOf(args[1].toUpperCase(Locale.ROOT));
            var block = player.getTargetBlockExact(6, type == CrateType.MYTHIC ? org.bukkit.FluidCollisionMode.ALWAYS
                    : org.bukkit.FluidCollisionMode.NEVER);
            sender.sendMessage(config.selectStation(type, block, args.length == 3));
        } catch (IllegalArgumentException ex) {
            sender.sendMessage("§cUtilise vote, rare, epic ou mythic.");
        }
        return true;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("station")) return station(sender, args);
        if (args.length == 0 || args[0].equalsIgnoreCase("preview")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("§cCommande réservée aux joueurs.");
                return true;
            }
            CrateType type = CrateType.VOTE;
            if (args.length >= 2) {
                try {
                    type = CrateType.valueOf(args[1].toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    sender.sendMessage("§8[§6Cantale§8] §cType invalide. Utilise: vote, rare, epic, mythic, legendary.");
                    return true;
                }
            }
            player.sendMessage(crateManager.getCrateConfig().describeStation(type));
            if (type == CrateType.LEGENDARY) {
                player.sendMessage("§6Clic droit · enregistrement de ton ticket, puis suivi avec le staff sur Discord.");
                return true;
            }
            player.sendMessage("§8[§6Cantale§8] §7Aperçu §e" + type.getDisplayName() + "§7 : Cantox, items vanilla, outils Cantale, spawners, Couronnes.");
            player.sendMessage("§8[§6Cantale§8] §7Plus de vies, plus de runes. Statio-Lytras très rare dans le Cadeau du Roi. Les clés ne s'achètent pas contre de l'argent réel.");
            player.sendMessage("§8[§6Cantale§8] §7Couronnes : Rare 1 · Épique 2 · Mythique 3 · Légendaire 5. Clés obtenues en jeu. Accroupis-toi et fais clic droit pour ouvrir la pile en main.");
            return true;
        }

        if (!sender.hasPermission("cantale.admin")) {
            sender.sendMessage("§cTu n'as pas la permission.");
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            crateManager.reloadConfig();
            sender.sendMessage("§8[§6Cantale§8] §aConfiguration des caisses (§ecrate.yml§a) rechargée.");
            return true;
        }

        if (args.length < 3 || !args[0].equalsIgnoreCase("give")) {
            sendUsage(sender);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null || !target.isOnline()) {
            sender.sendMessage("§8[§6Cantale§8] §cJoueur introuvable.");
            return true;
        }

        CrateType type;
        try {
            type = CrateType.valueOf(args[2].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            sender.sendMessage("§8[§6Cantale§8] §cType invalide. Utilise: vote, rare, epic, mythic, legendary.");
            return true;
        }

        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Integer.parseInt(args[3]));
            } catch (NumberFormatException ignored) {
                sender.sendMessage("§8[§6Cantale§8] §cQuantité invalide.");
                return true;
            }
        }

        var crateItem = crateManager.createCrateItem(type);
        if (amount > 100 * crateItem.getMaxStackSize()) {
            sender.sendMessage("§cEnvoie au maximum 100 piles par commande.");
            return true;
        }
        var stacks = new java.util.ArrayList<org.bukkit.inventory.ItemStack>();
        for (int left = amount; left > 0; left -= crateItem.getMaxStackSize()) {
            stacks.add(crateItem.asQuantity(Math.min(left, crateItem.getMaxStackSize())));
        }
        fr.cantale.plugin.crate.RewardReserve.give(plugin, target, type.getDisplayName(), stacks);

        sender.sendMessage("§8[§6Cantale§8] §a" + amount + "x " + type.getDisplayName() + " donné(s) à §e" + target.getName() + "§a.");
        target.sendMessage("§8[§6Cantale§8] §aTu as reçu §e" + amount + "x " + type.getDisplayName() + "§a.");
        return true;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage("§8[§6Cantale§8] §cUsage:");
        sender.sendMessage("§7  /crate preview [vote|rare|epic|mythic|legendary]");
        sender.sendMessage("§7  /crate give <joueur> <vote|rare|epic|mythic|legendary> [quantité]");
        sender.sendMessage("§7  /crate station <list|vote|rare|epic|mythic> [reset]");
        sender.sendMessage("§7  /crate reload");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(List.of("preview"));
            if (adminStation(sender)) options.add("station");
            if (sender.hasPermission("cantale.admin")) {
                options.add("give");
                options.add("reload");
            }
            return filter(options, args[0]);
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("station") && adminStation(sender)) {
            return args.length == 2 ? filter(List.of("list", "vote", "rare", "epic", "mythic"), args[1])
                    : args.length == 3 ? filter(List.of("reset"), args[2]) : List.of();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("preview")) {
            return filter(TYPES, args[1]);
        }
        if (!sender.hasPermission("cantale.admin")) {
            return List.of();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()), args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return filter(TYPES, args[2]);
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("give")) {
            return filter(Arrays.asList("1", "5", "10", "64"), args[3]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String p = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String opt : options) {
            if (opt.toLowerCase(Locale.ROOT).startsWith(p)) {
                out.add(opt);
            }
        }
        return out;
    }
}
