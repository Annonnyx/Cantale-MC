package fr.cantale.plugin.crate;

import org.bukkit.inventory.ItemStack;

import java.util.List;

public record CrateReward(
        String name,
        double weight,
        int cantox,
        List<ItemStack> items,
        int lives,
        String message,
        int couronnes
) {
    public CrateReward(String name, double weight, int cantox, List<ItemStack> items, int lives, String message) {
        this(name, weight, cantox, items, lives, message, 0);
    }

    public boolean hasItems() {
        return items != null && !items.isEmpty();
    }
}
