package fr.cantale.plugin.prestige;

/**
 * Paliers S1. Seuils de points royaume indicatifs, recalibrables en bêta.
 * Les déblocages claims / homes / warps suivent le CDC §7.
 */
public final class PrestigeRules {

    public static final int[] PLAYER_THRESHOLDS = {0, 500, 1_500, 3_500, 7_000, 12_000, 20_000};
    public static final int[] KINGDOM_THRESHOLDS = {0, 200, 600, 1_400, 2_800, 5_000};

    public static final int DAILY_PLAYER_POINTS = 25;
    public static final int QUEST_PLAYER_POINTS = 40;
    public static final int FACTION_QUEST_KINGDOM_POINTS = 50;

    private PrestigeRules() {
    }

    public static int playerTier(int points) {
        return tierFor(points, PLAYER_THRESHOLDS);
    }

    public static int kingdomTier(int points) {
        return tierFor(points, KINGDOM_THRESHOLDS);
    }

    public static int maxClaims(int kingdomPoints) {
        return switch (kingdomTier(kingdomPoints)) {
            case 1 -> 60;
            case 2 -> 80;
            case 3 -> 100;
            case 4 -> 130;
            case 5 -> 160;
            default -> 40;
        };
    }

    public static int maxHomes(int kingdomPoints) {
        return kingdomTier(kingdomPoints) + 1;
    }

    public static int maxWarps(int kingdomPoints) {
        return kingdomTier(kingdomPoints) + 1;
    }

    /** Quota `/rshop` : R0 = 1, R1 = 2, R2 = 3, R3 = 4, R4 = 6, R5 = 8. */
    public static int maxRshops(int kingdomPoints) {
        return switch (kingdomTier(kingdomPoints)) {
            case 1 -> 2;
            case 2 -> 3;
            case 3 -> 4;
            case 4 -> 6;
            case 5 -> 8;
            default -> 1;
        };
    }

    public static boolean feedUnlocked(int playerPoints) {
        return playerTier(playerPoints) >= 3;
    }

    public static boolean flyUnlocked(int playerPoints) {
        return playerTier(playerPoints) >= 6;
    }

    /** Plafond quotidien de Cantox gagnés au shop, indexé sur le prestige joueur. */
    public static int dailySellValueCap(int playerPoints) {
        return switch (playerTier(playerPoints)) {
            case 1 -> 30_000;
            case 2 -> 50_000;
            case 3 -> 75_000;
            case 4 -> 100_000;
            case 5 -> 175_000;
            case 6 -> 300_000;
            default -> 15_000;
        };
    }

    public static double sellCapMultiplier(int playerPoints) {
        return switch (playerTier(playerPoints)) {
            case 1 -> 1.25;
            case 2 -> 1.50;
            case 3 -> 1.75;
            case 4 -> 2.00;
            case 5 -> 2.50;
            case 6 -> 3.00;
            default -> 1.00;
        };
    }

    /**
     * Base F2P sans grade. Les homes perso suivent désormais le grade
     * ({@code SubscriptionRules.personalHomes}) ; le prestige max ouvre l'achat de slots.
     */
    public static int personalHomes(int playerPoints) {
        return 3;
    }

    public static boolean playerPrestigeMax(int playerPoints) {
        return playerTier(playerPoints) >= PLAYER_THRESHOLDS.length - 1;
    }

    public static boolean kingdomPrestigeMax(int kingdomPoints) {
        return kingdomTier(kingdomPoints) >= KINGDOM_THRESHOLDS.length - 1;
    }

    /** Couronnes versées au passage de palier joueur. */
    public static int couronnesForPlayerTier(int tier) {
        return switch (tier) {
            case 1 -> 10;
            case 2 -> 20;
            case 3 -> 30;
            case 4 -> 45;
            case 5 -> 60;
            case 6 -> 100;
            default -> 0;
        };
    }

    public static int pcSlots(int playerPoints) {
        int tier = playerTier(playerPoints);
        if (tier >= 4) return 54;
        if (tier >= 2) return 36;
        return 27;
    }

    public static int pcCount(int playerPoints) {
        int tier = playerTier(playerPoints);
        if (tier >= 6) return 3;
        if (tier >= 4) return 2;
        return 1;
    }

    public static int pc3Slots(int playerPoints) {
        return playerTier(playerPoints) >= 6 ? 45 : 0;
    }

    public static int pc2Slots(int playerPoints) {
        int tier = playerTier(playerPoints);
        if (tier >= 5) return 54;
        if (tier >= 4) return 27;
        return 0;
    }

    public static int ecSlots(int playerPoints) {
        return playerTier(playerPoints) >= 3 ? 54 : 27;
    }

    public static int ahListings(int playerPoints) {
        return switch (playerTier(playerPoints)) {
            case 1 -> 5;
            case 2, 3, 4 -> 8;
            case 5 -> 12;
            case 6 -> 22;
            default -> 3;
        };
    }

    public static int scaledSellCap(int baseCap, int playerPoints) {
        if (baseCap <= 0) {
            return baseCap;
        }
        return Math.max(1, (int) Math.round(baseCap * sellCapMultiplier(playerPoints)));
    }

    public static int nextPlayerThreshold(int points) {
        int tier = playerTier(points);
        if (tier >= PLAYER_THRESHOLDS.length - 1) {
            return PLAYER_THRESHOLDS[PLAYER_THRESHOLDS.length - 1];
        }
        return PLAYER_THRESHOLDS[tier + 1];
    }

    public static int nextKingdomThreshold(int points) {
        int tier = kingdomTier(points);
        if (tier >= KINGDOM_THRESHOLDS.length - 1) {
            return KINGDOM_THRESHOLDS[KINGDOM_THRESHOLDS.length - 1];
        }
        return KINGDOM_THRESHOLDS[tier + 1];
    }

    private static int tierFor(int points, int[] thresholds) {
        int value = Math.max(0, points);
        int tier = 0;
        for (int i = 1; i < thresholds.length; i++) {
            if (value >= thresholds[i]) {
                tier = i;
            }
        }
        return tier;
    }
}
