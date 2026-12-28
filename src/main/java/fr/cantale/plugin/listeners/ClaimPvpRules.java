package fr.cantale.plugin.listeners;

/**
 * Règle de coup sur un défenseur dans son claim.
 * Hors raid le coup est annulé. Pendant un raid actif de l'attaquant, il passe.
 */
public final class ClaimPvpRules {

    private ClaimPvpRules() {
    }

    public static boolean shouldCancelDefenderHit(boolean victimBelongsToClaim, boolean attackerIsRaidingClaim) {
        return victimBelongsToClaim && !attackerIsRaidingClaim;
    }

    /**
     * Fenêtre qui autorise le coup sur un défenseur dans son claim.
     * Un raid actif suffit. Une guerre déclarée hors de cette fenêtre ne le fait pas.
     */
    public static boolean raidWindow(boolean activeRaid, boolean atWar) {
        return activeRaid || (atWar && activeRaid);
    }

    /**
     * Coup sur un défenseur dans son claim : fenêtre 18h–22h et (guerre, raid ou siège).
     * Hors fenêtre, les claims redeviennent protégés. La warzone reste PvP 24h/24.
     */
    public static boolean assaultWindow(boolean activeRaid, boolean activeSiege,
                                         boolean vulnerabilityOpen, boolean atWar) {
        return vulnerabilityOpen && (activeRaid || activeSiege || atWar);
    }
}
