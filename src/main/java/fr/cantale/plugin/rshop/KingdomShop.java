package fr.cantale.plugin.rshop;

import org.bukkit.inventory.ItemStack;

/**
 * Coffre-shop mono-item d'un royaume. Le stock reste dans le coffre posé.
 */
public record KingdomShop(
        int id,
        int factionId,
        String world,
        int x,
        int y,
        int z,
        ItemStack template,
        double unitPrice,
        String createdBy
) {
    public String locationKey() {
        return world + ":" + x + ":" + y + ":" + z;
    }

    public boolean configured() {
        return template != null && !template.getType().isAir() && unitPrice > 0;
    }
}
