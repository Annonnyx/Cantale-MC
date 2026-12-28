package fr.cantale.plugin.wanted;

/**
 * Règles S1 des primes (CDC §10.11). Formules pures, sans Bukkit.
 */
public final class WantedRules {

    public static final double MIN_BOUNTY = 100.0;

    private WantedRules() {
    }

    /** Intervalle de ping en secondes selon le total de prime. */
    public static int pingIntervalSeconds(double totalBounty) {
        if (totalBounty >= 200_000) {
            return 60;
        }
        if (totalBounty >= 50_000) {
            return 120;
        }
        if (totalBounty >= 10_000) {
            return 300;
        }
        return 600;
    }

    /**
     * Ping autorisé hors hub et hors claim du royaume de la cible.
     */
    public static boolean pingAllowed(boolean inHub, boolean inOwnKingdomClaim) {
        return !inHub && !inOwnKingdomClaim;
    }

    /** Prime versée seulement hors event keep-inventory. */
    public static boolean payoutAllowed(boolean eventKeepInventory) {
        return !eventKeepInventory;
    }

    public static boolean validReward(double reward) {
        return reward >= MIN_BOUNTY && Double.isFinite(reward);
    }
}
