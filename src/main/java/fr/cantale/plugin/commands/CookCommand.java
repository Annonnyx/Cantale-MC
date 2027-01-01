package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.rank.PlayerRank;
import fr.cantale.plugin.rank.SubscriptionRules;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import java.util.EnumMap;
import java.util.Map;

/** Uniquement les recettes vanilla du four qui produisent un objet par unité. */
public final class CookCommand implements CommandExecutor {
    private final CantalePlugin plugin;
    private final Map<Material, Material> recipes = new EnumMap<>(Material.class);

    public CookCommand(CantalePlugin plugin) {
        this.plugin = plugin;
        Bukkit.recipeIterator().forEachRemaining(recipe -> {
            if (!(recipe instanceof FurnaceRecipe furnace) || !furnace.getKey().getNamespace().equals("minecraft")
                    || !(furnace.getInputChoice() instanceof RecipeChoice.MaterialChoice inputs)) return;
            ItemStack result = furnace.getResult();
            if (result.getAmount() != 1 || result.hasItemMeta()) return;
            for (Material in : inputs.getChoices()) recipes.putIfAbsent(in, result.getType());
        });
        plugin.getLogger().info("[Cook] " + recipes.size() + " ingrédients du four disponibles.");
    }

    public static boolean allowed(PlayerRank rank, PlayerRank subscription) {
        return WarpCommand.adminRank(rank)
                || SubscriptionRules.tier(SubscriptionRules.homeGrade(rank, subscription)) >= 2;
    }

    @Override public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return say(sender, "Commande en jeu uniquement.");
        var subscription = plugin.getSubscriptionManager() == null ? PlayerRank.NONE
                : plugin.getSubscriptionManager().perkRank(p.getUniqueId());
        if (!allowed(plugin.getRankManager().getRank(p), subscription) && !p.hasPermission("cantale.admin"))
            return say(p, "Cuisson réservée aux VIP et GOAT.");
        if (args.length > 0) return say(p, "Tiens une pile en main puis utilise /cook.");
        if (plugin.getCombattantManager().isCombattant(p.getUniqueId())
                || plugin.getMinigameManager().isInEvent(p.getUniqueId())
                || plugin.getTradeManager().hasActiveTrade(p.getUniqueId())
                || plugin.getCombatTagManager().isInCombat(p.getUniqueId()))
            return say(p, "Cuisson indisponible en combat, en événement ou pendant un échange.");
        var inventory = p.getInventory();
        var hand = inventory.getItemInMainHand();
        var output = recipes.get(hand.getType());
        if (output == null || hand.hasItemMeta() || !hand.isSimilar(new ItemStack(hand.getType()))
                || hand.getAmount() > output.getMaxStackSize())
            return say(p, "Tiens un objet ordinaire compatible avec le four, sans personnalisation.");
        int count = hand.getAmount();
        inventory.setItemInMainHand(new ItemStack(output, count));
        return say(p, "§aCuisson terminée · " + count + " objet(s).");
    }

    private boolean say(CommandSender sender, String line) {
        sender.sendMessage("§6[Cook] §e" + line);
        return true;
    }
}
