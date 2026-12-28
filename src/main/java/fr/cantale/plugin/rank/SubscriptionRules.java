package fr.cantale.plugin.rank;

/**
 * Avantages d'abonnement S1. Confort uniquement, jamais de Cantox daily ni de PvP.
 * Le max prestige / abonnement s'applique côté services.
 */
public final class SubscriptionRules {

    public static final int CHEST_SLOTS = 45;
    public static final int GRACE_DAYS = 14;
    public static final int WEEKLY_SECONDS = 7 * 86_400;

    private SubscriptionRules() {
    }

    public static boolean isPaid(PlayerRank rank) {
        return rank == PlayerRank.AVENTURIER || rank == PlayerRank.VIP || rank == PlayerRank.CHEVRE;
    }

    public static int tier(PlayerRank rank) {
        if (rank == PlayerRank.CHEVRE) {
            return 3;
        }
        if (rank == PlayerRank.VIP) {
            return 2;
        }
        if (rank == PlayerRank.AVENTURIER) {
            return 1;
        }
        return 0;
    }

    public static PlayerRank higher(PlayerRank a, PlayerRank b) {
        return tier(a) >= tier(b) ? (a == null ? PlayerRank.NONE : a) : b;
    }

    /**
     * Grade utilisé pour le quota de homes : le plus haut entre un /rank payant
     * et l'abonnement / roulette. Modo et NONE restent à la base, sauf abonnement.
     */
    public static PlayerRank homeGrade(PlayerRank stored, PlayerRank perk) {
        PlayerRank fromStored = isPaid(stored) ? stored : PlayerRank.NONE;
        return higher(fromStored, perk == null ? PlayerRank.NONE : perk);
    }

    public static int ecSlots(PlayerRank rank) {
        return isPaid(rank) ? CHEST_SLOTS : 0;
    }

    public static int pcSlots(PlayerRank rank) {
        return isPaid(rank) ? CHEST_SLOTS : 0;
    }

    public static int pcCount(PlayerRank rank) {
        return switch (tier(rank)) {
            case 3 -> 3;
            case 2 -> 2;
            case 1 -> 1;
            default -> 0;
        };
    }

    public static int pc2Slots(PlayerRank rank) {
        return pcCount(rank) >= 2 ? CHEST_SLOTS : 0;
    }

    public static int pc3Slots(PlayerRank rank) {
        return pcCount(rank) >= 3 ? CHEST_SLOTS : 0;
    }

    public static int ahBonus(PlayerRank rank) {
        return switch (tier(rank)) {
            case 3 -> 10;
            case 2 -> 5;
            case 1 -> 2;
            default -> 0;
        };
    }

    /** Homes perso : 3 sans grade, 5 Aventurier, 8 VIP, 13 GOAT. */
    public static int personalHomes(PlayerRank rank) {
        return switch (tier(rank)) {
            case 3 -> 13;
            case 2 -> 8;
            case 1 -> 5;
            default -> 3;
        };
    }

    /** Conservé pour les appels historiques : le bonus est désormais dans {@link #personalHomes}. */
    public static int extraHomes(PlayerRank rank) {
        return Math.max(0, personalHomes(rank) - personalHomes(PlayerRank.NONE));
    }

    public static int homeCap(PlayerRank rank) {
        return personalHomes(rank);
    }

    public static boolean instantTeleport(PlayerRank rank) {
        return isPaid(rank);
    }

    public static boolean flyInOwnClaims(PlayerRank rank) {
        return rank == PlayerRank.CHEVRE;
    }

    public static int rouletteSpins(PlayerRank rank) {
        return switch (tier(rank)) {
            case 3 -> 6;
            case 2 -> 4;
            case 1 -> 2;
            default -> 1;
        };
    }

    public static int weeklyCouronnes(PlayerRank rank) {
        return switch (tier(rank)) {
            case 3 -> 50;
            case 2 -> 30;
            case 1 -> 10;
            default -> 0;
        };
    }

    public static int joinPriority(PlayerRank rank) {
        return tier(rank);
    }

    public static int reservedSlots() {
        return 6;
    }

    public static long feedCooldownMs(PlayerRank rank) {
        return switch (tier(rank)) {
            case 3 -> 3 * 60_000L;
            case 2 -> 5 * 60_000L;
            case 1 -> 8 * 60_000L;
            default -> 0L;
        };
    }

    public static boolean workbench(PlayerRank rank) {
        return tier(rank) >= 2;
    }

    public static boolean hat(PlayerRank rank) {
        return tier(rank) >= 2;
    }

    public static boolean goatAura(PlayerRank rank) {
        return rank == PlayerRank.CHEVRE;
    }

    public static String chatLabel(PlayerRank rank) {
        return switch (rank) {
            case AVENTURIER -> "Aventurier";
            case VIP -> "VIP";
            case CHEVRE -> "GOAT";
            default -> rank == null ? "" : rank.getDisplayName();
        };
    }
}
