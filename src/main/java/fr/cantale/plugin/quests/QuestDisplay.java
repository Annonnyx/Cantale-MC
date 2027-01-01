package fr.cantale.plugin.quests;

import fr.cantale.plugin.crate.CrateType;
import fr.cantale.plugin.prestige.PrestigeRules;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** Les horaires suivent la même horloge parisienne que les identifiants de rotation. */
public final class QuestDisplay {
    private QuestDisplay() {}

    public static Instant deadline(QuestPeriod period, Instant now, long seasonEnd) {
        LocalDate today = now.atZone(SeasonManager.PARIS).toLocalDate();
        if (period == QuestPeriod.SEASONAL) return Instant.ofEpochSecond(seasonEnd);
        LocalDate next = switch (period) {
            case DAILY -> today.plusDays(1);
            case WEEKLY -> today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
            case MONTHLY -> today.with(TemporalAdjusters.firstDayOfNextMonth());
            default -> throw new IllegalStateException();
        };
        return next.atStartOfDay(SeasonManager.PARIS).toInstant();
    }

    public static String time(QuestPeriod period, Instant now, long seasonEnd) {
        Duration left = Duration.between(now, deadline(period, now, seasonEnd));
        if (left.isNegative() || left.isZero()) return "§eRenouvellement en cours";
        return "§7Renouvellement dans §f" + (left.toDays() > 0 ? left.toDays() + " j " : "")
                + (left.toHours() > 0 ? left.toHoursPart() + " h " : "")
                + (left.toMinutes() == 0 ? "< 1 min" : left.toMinutesPart() + " min");
    }

    public static String soloAction(boolean done, boolean active, boolean busy) {
        if (done) return "§aTerminée";
        if (active) return "§eEn cours · gérer cette quête";
        if (busy) return "§cUne quête de cette période est active";
        return "§aCliquer pour accepter";
    }

    public static List<String> rewards(QuestConfig config, QuestPeriod period) {
        List<String> lines = new ArrayList<>();
        lines.add("§6Premier royaume à finir");
        lines.add("§f+" + PrestigeRules.FACTION_QUEST_KINGDOM_POINTS + " points de prestige du royaume");
        lines.add("§f+" + config.participantCantox() + " Cantox par contributeur");
        List<Integer> top = config.topCantox();
        List<CrateType> keys = config.topKeys();
        for (int i = 0; i < top.size(); i++) {
            lines.add("§eN°" + (i + 1) + " §f+" + top.get(i) + " Cantox"
                    + (i < keys.size() ? " et " + keys.get(i).getItemName() : ""));
        }
        if (period == QuestPeriod.WEEKLY && config.weeklySpawnerChance() > 0) {
            lines.add("§dN°1 · " + java.math.BigDecimal.valueOf(config.weeklySpawnerChance()).stripTrailingZeros()
                    .toPlainString() + " % de chance de générateur");
        }
        lines.add("§7Être en ligne pour les objets bonus.");
        return lines;
    }
}
