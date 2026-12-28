package fr.cantale.plugin.rshop;

import fr.cantale.plugin.prestige.PrestigeRules;
import org.bukkit.inventory.ItemStack;

/**
 * Règles pures du coffre-shop de royaume (CDC §8.6).
 */
public final class KingdomShopRules {

    public static final int[] BUY_AMOUNTS = {1, 16, 64};

    private KingdomShopRules() {
    }

    public static int maxShops(int kingdomPrestige) {
        return PrestigeRules.maxRshops(kingdomPrestige);
    }

    public static boolean isBuyAmount(int amount) {
        for (int allowed : BUY_AMOUNTS) {
            if (allowed == amount) {
                return true;
            }
        }
        return false;
    }

    public static double totalPrice(double unitPrice, int amount) {
        if (unitPrice <= 0 || amount <= 0) {
            return 0;
        }
        return unitPrice * amount;
    }

    public static boolean matchesTemplate(ItemStack template, ItemStack stack) {
        if (template == null || stack == null || template.getType().isAir() || stack.getType().isAir()) {
            return false;
        }
        ItemStack left = template.clone();
        left.setAmount(1);
        ItemStack right = stack.clone();
        right.setAmount(1);
        return left.isSimilar(right);
    }

    public static int countStock(ItemStack[] contents, ItemStack template) {
        if (contents == null || template == null) {
            return 0;
        }
        int total = 0;
        for (ItemStack stack : contents) {
            if (matchesTemplate(template, stack)) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    public static boolean isShopChest(org.bukkit.Material material) {
        return material == org.bukkit.Material.CHEST || material == org.bukkit.Material.TRAPPED_CHEST;
    }
}
