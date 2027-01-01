package fr.cantale.plugin.collections;

import fr.cantale.plugin.crate.CrateType;
import org.bukkit.Material;

import java.util.List;

public record CollectionCategory(
        String id,
        String label,
        Material icon,
        boolean hidden,
        List<String> keys,
        List<Integer> tiers,
        List<CollectionReward> rewards,
        java.util.Map<String, List<Integer>> thresholds
) {
    public List<Integer> tiersFor(String key) { return thresholds.getOrDefault(key, tiers); }

    public boolean reached(String key, int tier, long amount) {
        var limits = tiersFor(key);
        return tier > 0 && tier <= limits.size() && amount >= limits.get(tier - 1);
    }

}
