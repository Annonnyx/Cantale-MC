package fr.cantale.plugin.siege;

import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Fenêtre S1 de vulnérabilité des claims en guerre : 18h00–22h00 Europe/Paris.
 * Le staff peut forcer l'ouverture ou la fermeture via {@code /waradmin window}.
 */
public final class WarWindow {

    public static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private static volatile Boolean forced;

    private WarWindow() {
    }

    public static boolean isOpen() {
        return isOpen(ZonedDateTime.now(PARIS));
    }

    public static boolean isOpen(ZonedDateTime parisTime) {
        if (forced != null) {
            return forced;
        }
        int minute = parisTime.getHour() * 60 + parisTime.getMinute();
        return VulnerabilityWindow.isOpen(
                VulnerabilityWindow.DEFAULT_START_MINUTE,
                VulnerabilityWindow.DEFAULT_END_MINUTE,
                minute);
    }

    public static void force(Boolean open) {
        forced = open;
    }

    public static String describe() {
        if (forced == null) {
            return isOpen() ? "auto (ouverte)" : "auto (fermée)";
        }
        return forced ? "forcée ouverte" : "forcée fermée";
    }
}
