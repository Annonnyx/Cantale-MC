package fr.cantale.plugin.crate;

import fr.cantale.plugin.custom.CustomItemType;

/**
 * Tables S1 : plus de vies, plus de runes. Statio-Lytras très rare en Cadeau du Roi.
 */
public final class CrateLootRules {

    private CrateLootRules() {
    }

    public static boolean isRetiredGameplayItem(CustomItemType type) {
        return type == CustomItemType.VIE || type == CustomItemType.RUNE_FORTIFICATION;
    }

    public static int defaultCouronnes(CrateType type) {
        if (type == null) {
            return 0;
        }
        return switch (type) {
            case VOTE -> 0;
            case RARE -> 1;
            case EPIC -> 2;
            case MYTHIC -> 3;
            case LEGENDARY -> 5;
        };
    }
}
