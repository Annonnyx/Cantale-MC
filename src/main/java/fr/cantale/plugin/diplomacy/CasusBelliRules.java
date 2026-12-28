package fr.cantale.plugin.diplomacy;

/**
 * Casus belli S1 (CDC §10.5). Nouveau = moins de 7 jours S1 ou prestige joueur P0.
 */
public final class CasusBelliRules {

    public static final long NEWCOMER_MS = 7L * 24L * 60L * 60L * 1000L;
    public static final int ESTABLISHED_KILL_THRESHOLD = 5;
    public static final long KILL_WINDOW_MS = 24L * 60L * 60L * 1000L;
    public static final long RESPONSE_MS = 24L * 60L * 60L * 1000L;

    private CasusBelliRules() {
    }

    public static boolean isNewcomer(long firstJoinMs, int playerPrestigeTier, long nowMs) {
        if (playerPrestigeTier <= 0) {
            return true;
        }
        if (firstJoinMs <= 0) {
            return false;
        }
        long age = firstJoinMs < 10_000_000_000L ? firstJoinMs * 1000L : firstJoinMs;
        return nowMs - age < NEWCOMER_MS;
    }

    public static boolean opensFromNewcomerKill(boolean killerEstablished, boolean victimNewcomer,
                                                boolean differentKingdoms, boolean warzone, boolean eventKeep) {
        return killerEstablished && victimNewcomer && differentKingdoms && warzone && !eventKeep;
    }

    public static boolean opensFromKillCount(int killsInWindow) {
        return killsInWindow >= ESTABLISHED_KILL_THRESHOLD;
    }
}
