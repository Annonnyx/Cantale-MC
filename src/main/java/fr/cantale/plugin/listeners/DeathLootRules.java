package fr.cantale.plugin.listeners;

import fr.cantale.plugin.world.WorldRules;

/**
 * Règles de loot S1 selon le lieu (CDC §10.2).
 */
public final class DeathLootRules {

    public enum Mode {
        KEEP,
        TRANSFER_KILLER,
        DROP_PROTECTED
    }

    private DeathLootRules() {
    }

    public static Mode decide(String worldName, boolean eventKeep, boolean pvpKill,
                              boolean warInBelligerentClaim, boolean siegeWindowOpen) {
        if (eventKeep || WorldRules.isHub(worldName)) {
            return Mode.KEEP;
        }
        if (pvpKill && WorldRules.isWarzone(worldName)) {
            return Mode.TRANSFER_KILLER;
        }
        if (pvpKill && warInBelligerentClaim && siegeWindowOpen) {
            return Mode.TRANSFER_KILLER;
        }
        return Mode.DROP_PROTECTED;
    }
}
