package fr.cantale.plugin.shop;

/**
 * Règles pures du shop Items custom, testables sans Bukkit.
 */
public final class CustomShopRules {

    private CustomShopRules() {
    }

    public static boolean canBuyPersonalHomeSlot(boolean prestigeMax) {
        return prestigeMax;
    }

    public static boolean canBuyKingdomSlot(boolean officerOrHigher, boolean kingdomPrestigeMax) {
        return officerOrHigher && kingdomPrestigeMax;
    }
}
