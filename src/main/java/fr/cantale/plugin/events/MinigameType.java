package fr.cantale.plugin.events;

public enum MinigameType {
    ARENA,
    PARKOUR,
    DROPPER,
    KOTH,
    MANHUNT,
    UHC;

    public static MinigameType parse(String raw) {
        if (raw == null) {
            return null;
        }
        return switch (raw.toLowerCase()) {
            case "arena", "arene", "pvp" -> ARENA;
            case "parkour" -> PARKOUR;
            case "dropper" -> DROPPER;
            case "koth" -> KOTH;
            case "manhunt" -> MANHUNT;
            case "uhc", "lg", "lguhc" -> UHC;
            default -> null;
        };
    }

    public String french() {
        return switch (this) {
            case ARENA -> "Arène PvP";
            case PARKOUR -> "Parkour";
            case DROPPER -> "Dropper";
            case KOTH -> "KOTH d'event";
            case MANHUNT -> "Manhunt";
            case UHC -> "LG UHC";
        };
    }
}
