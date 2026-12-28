package fr.cantale.plugin.siege;

import org.bukkit.Material;

public enum SiegeKitType {
    SEISMIC_TNT("tnt-sismique", "TNT sismique", Material.TNT, 250_000),
    THERMAL_TNT("tnt-thermique", "TNT thermique", Material.TNT, 300_000),
    BATTERING_RAM("belier", "Bélier de siège", Material.IRON_BLOCK, 750_000),
    KINGDOM_HEART("coeur", "Cœur de royaume", Material.LODESTONE, 200_000);

    private final String id;
    private final String display;
    private final Material material;
    private final int price;

    SiegeKitType(String id, String display, Material material, int price) {
        this.id = id;
        this.display = display;
        this.material = material;
        this.price = price;
    }

    public String id() {
        return id;
    }

    public String display() {
        return display;
    }

    public Material material() {
        return material;
    }

    public int price() {
        return price;
    }

    public static SiegeKitType fromId(String raw) {
        if (raw == null) {
            return null;
        }
        String key = raw.toLowerCase();
        for (SiegeKitType type : values()) {
            if (type.id.equals(key) || type.name().equalsIgnoreCase(key)) {
                return type;
            }
        }
        return switch (key) {
            case "sismique", "seismic" -> SEISMIC_TNT;
            case "thermique", "thermal" -> THERMAL_TNT;
            case "bélier", "ram" -> BATTERING_RAM;
            case "cœur", "heart", "coeur-royaume" -> KINGDOM_HEART;
            default -> null;
        };
    }
}
