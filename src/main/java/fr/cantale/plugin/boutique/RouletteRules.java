package fr.cantale.plugin.boutique;

import fr.cantale.plugin.rank.PlayerRank;
import fr.cantale.plugin.rank.SubscriptionRules;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Table unique de la roulette hebdomadaire. Mêmes chances pour tous les grades.
 * Jamais de Cantox, diamants, spawners, Cantalame, siège, vies ou prestige.
 */
public final class RouletteRules {

    public static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    public record Prize(String id, String label, int weight, String kind, int amount) {
    }

    public static final List<Prize> TABLE = List.of(
            new Prize("crowns_8", "8 Couronnes", 32, "couronnes", 8),
            new Prize("crowns_15", "15 Couronnes", 22, "couronnes", 15),
            new Prize("cosmetic_common", "Cosmétique commun", 16, "tag", 0),
            new Prize("crowns_25", "25 Couronnes", 12, "couronnes", 25),
            new Prize("tag_braise", "Tag Braise", 8, "tag", 0),
            new Prize("crowns_45", "45 Couronnes", 6, "couronnes", 45),
            new Prize("aura_forge", "Aura de forge", 2, "cosmetic", 0),
            new Prize("aventurier_7", "Aventurier 7 jours", 1, "rank", 7),
            new Prize("vip_7", "VIP 7 jours", 1, "rank", 7),
            new Prize("mythic_cosmetic", "Cosmétique Mythique", 1, "cosmetic", 0)
    );

    private RouletteRules() {
    }

    public static int totalWeight() {
        int total = 0;
        for (Prize prize : TABLE) {
            total += prize.weight();
        }
        return total;
    }

    public static Prize draw() {
        return draw(ThreadLocalRandom.current().nextInt(totalWeight()));
    }

    public static Prize draw(int roll) {
        int cursor = Math.floorMod(roll, totalWeight());
        for (Prize prize : TABLE) {
            if (cursor < prize.weight()) {
                return prize;
            }
            cursor -= prize.weight();
        }
        return TABLE.get(0);
    }

    public static Prize byId(String id) {
        if (id == null) {
            return null;
        }
        // Compatibilité des lancers antérieurs au retrait des clés de la table.
        if ("vote_key".equalsIgnoreCase(id)) return new Prize("vote_key","Cadeau du Roi",0,"vote_key",1);
        for (Prize prize : TABLE) {
            if (prize.id().equalsIgnoreCase(id)) {
                return prize;
            }
        }
        return null;
    }

    public static String weekId() {
        return weekId(LocalDate.now(PARIS));
    }

    public static String weekId(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString();
    }

    public static int spinsFor(PlayerRank rank) {
        return SubscriptionRules.rouletteSpins(rank);
    }

    public static boolean forbiddenKind(String kind) {
        if (kind == null) {
            return true;
        }
        String value = kind.toLowerCase();
        return value.contains("cantox") || value.contains("diamond") || value.contains("spawner")
                || value.contains("cantalame") || value.contains("siege") || value.contains("life")
                || value.contains("prestige");
    }
}
