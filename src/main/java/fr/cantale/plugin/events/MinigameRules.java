package fr.cantale.plugin.events;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;

/**
 * Planning et règles pures des mini-jeux / tournois S1 (CDC §12).
 */
public final class MinigameRules {

    public static final int EVENING_START_MINUTE = 20 * 60 + 30;
    public static final int EVENING_END_MINUTE = 22 * 60 + 30;
    public static final int KOTH_EVENT_SECONDS = 18 * 60;
    public static final int ARENA_SECONDS = 12 * 60;
    public static final int PARKOUR_SECONDS = 10 * 60;
    public static final int DROPPER_SECONDS = 8 * 60;
    public static final int AFK_SECONDS = 45;
    public static final double REWARD_CANTOX = 2_500;
    public static final double EVENTS_POINTS = 10;

    private MinigameRules() {
    }

    public static boolean eveningWindow(ZonedDateTime paris) {
        int minute = paris.getHour() * 60 + paris.getMinute();
        return minute >= EVENING_START_MINUTE && minute < EVENING_END_MINUTE;
    }

    /** Trois soirs minimum : mercredi, vendredi, dimanche. */
    public static boolean scheduledEveningDay(DayOfWeek day) {
        return day == DayOfWeek.WEDNESDAY || day == DayOfWeek.FRIDAY || day == DayOfWeek.SUNDAY;
    }

    public static boolean weekendTournamentDay(DayOfWeek day) {
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    public static int durationSeconds(MinigameType type) {
        return switch (type) {
            case KOTH -> KOTH_EVENT_SECONDS;
            case ARENA -> ARENA_SECONDS;
            case PARKOUR -> PARKOUR_SECONDS;
            case DROPPER -> DROPPER_SECONDS;
            case MANHUNT, UHC -> 25 * 60;
        };
    }

    public static boolean keepInventory() {
        return true;
    }

    public static boolean cantalameForbidden() {
        return true;
    }

    public static boolean afk(long lastMoveEpochSeconds, long nowEpochSeconds) {
        return nowEpochSeconds - lastMoveEpochSeconds >= AFK_SECONDS;
    }
}
