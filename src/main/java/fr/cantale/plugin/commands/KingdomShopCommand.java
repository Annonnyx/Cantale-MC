package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.rshop.KingdomShop;
import fr.cantale.plugin.ui.inventory.KingdomShopBuyUI;
import fr.cantale.plugin.ui.inventory.KingdomShopConfigUI;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class KingdomShopCommand implements CommandExecutor, TabCompleter {

    private final CantalePlugin plugin;

    public KingdomShopCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        var manager = plugin.getKingdomShopManager();
        if (args.length == 0 || args[0].equalsIgnoreCase("list") || args[0].equalsIgnoreCase("liste")) {
            Faction faction = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
            if (faction == null) {
                player.sendMessage("§8[§6RShop§8] §cVous n'êtes dans aucun royaume.");
                return true;
            }
            List<KingdomShop> shops = manager.list(faction.getId());
            int max = faction.getMaxRshops();
            player.sendMessage("§8[§6RShop§8] §7Shops : §e" + shops.size() + "§7/§e" + max);
            for (KingdomShop shop : shops) {
                String item = shop.template() == null ? "non configuré" : shop.template().getType().name();
                player.sendMessage("§7- §e" + shop.world() + " " + shop.x() + " " + shop.y() + " " + shop.z()
                        + " §8· §f" + item + " §8· §6" + (long) shop.unitPrice() + " Cantox");
            }
            player.sendMessage("§7/rshop create · /rshop remove · /rshop item · /rshop price <montant> · /rshop stock");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "create", "creer", "créer" -> {
                String error = manager.create(player);
                player.sendMessage(error == null
                        ? "§8[§6RShop§8] §aShop créé. Tenez l'item puis §e/rshop item§a, puis §e/rshop price <montant>§a."
                        : "§8[§6RShop§8] §c" + error);
            }
            case "remove", "delete", "retirer" -> {
                String error = manager.removeLooking(player);
                player.sendMessage(error == null
                        ? "§8[§6RShop§8] §aShop retiré. Le contenu du coffre est conservé."
                        : "§8[§6RShop§8] §c" + error);
            }
            case "item" -> {
                KingdomShop shop = lookingShop(player);
                if (shop == null) {
                    player.sendMessage("§8[§6RShop§8] §cRegardez un coffre-shop de votre royaume.");
                    return true;
                }
                String error = manager.setItem(player, shop, player.getInventory().getItemInMainHand());
                player.sendMessage(error == null
                        ? "§8[§6RShop§8] §aItem du shop mis à jour."
                        : "§8[§6RShop§8] §c" + error);
            }
            case "price", "prix" -> {
                KingdomShop shop = lookingShop(player);
                if (shop == null) {
                    player.sendMessage("§8[§6RShop§8] §cRegardez un coffre-shop de votre royaume.");
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage("§8[§6RShop§8] §7Usage : /rshop price <montant>");
                    return true;
                }
                double price;
                try {
                    price = Double.parseDouble(args[1].replace(',', '.'));
                } catch (NumberFormatException e) {
                    player.sendMessage("§8[§6RShop§8] §cPrix invalide.");
                    return true;
                }
                String error = manager.setPrice(player, shop, price);
                player.sendMessage(error == null
                        ? "§8[§6RShop§8] §aPrix unitaire : §e" + (long) price + " Cantox§a."
                        : "§8[§6RShop§8] §c" + error);
            }
            case "stock", "coffre" -> {
                KingdomShop shop = lookingShop(player);
                if (shop == null) {
                    player.sendMessage("§8[§6RShop§8] §cRegardez un coffre-shop.");
                    return true;
                }
                if (!manager.canRestock(player, shop)) {
                    player.sendMessage("§8[§6RShop§8] §cVous ne pouvez pas ouvrir ce coffre.");
                    return true;
                }
                manager.openStock(player, shop);
            }
            case "config" -> {
                KingdomShop shop = lookingShop(player);
                if (shop == null) {
                    player.sendMessage("§8[§6RShop§8] §cRegardez un coffre-shop.");
                    return true;
                }
                new KingdomShopConfigUI(plugin, player, shop).open();
            }
            case "open", "buy" -> {
                KingdomShop shop = lookingShop(player);
                if (shop == null) {
                    player.sendMessage("§8[§6RShop§8] §cRegardez un coffre-shop.");
                    return true;
                }
                new KingdomShopBuyUI(plugin, player, shop).open();
            }
            default -> player.sendMessage("§8[§6RShop§8] §7/rshop create|remove|item|price|stock|list");
        }
        return true;
    }

    private KingdomShop lookingShop(Player player) {
        Block target = player.getTargetBlockExact(6);
        return plugin.getKingdomShopManager().getAt(target);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> out = new ArrayList<>();
            for (String option : List.of("create", "remove", "item", "price", "stock", "list", "config")) {
                if (option.startsWith(prefix)) {
                    out.add(option);
                }
            }
            return out;
        }
        return List.of();
    }
}
