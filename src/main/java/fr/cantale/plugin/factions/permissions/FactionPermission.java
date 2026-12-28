package fr.cantale.plugin.factions.permissions;

public enum FactionPermission {
    ADD_CLAIMS("addclaims", true),
    REMOVE_CLAIMS("removeclaims", true),
    SET_PERMS("setperms", false),
    FACCEPT("faccept", false),
    FKICK("fkick", false),
    BAN("ban", false),
    UNBAN("unban", false),
    BANK_ADD("bankadd", false),
    BANK_TAKE("banktake", false),
    CULTURES("cultures", true),
    FWARP("fwarp", false),
    INFO_BANK("infobank", false),
    SECRET("secret", false),
    RAID("raid", false),
    PASDIC("pasdic", false),
    WAR("war", false),
    BUILD("build", false),
    CONTAINERS("containers", false),
    SPAWNERS("spawners", false),
    HOME_TP("hometp", false),
    HOME_SET("homeset", false),
    SHOP("shop", false);

    private final String name;
    private final Object defaultValue;

    FactionPermission(String name, Object defaultValue) {
        this.name = name;
        this.defaultValue = defaultValue;
    }

    public String getName() {
        return "Cantale." + name;
    }

    public String storageKey() {
        return name;
    }

    public Object getDefaultValue() {
        return defaultValue;
    }

    /** Permissions visibles dans la matrice S1. RAID / SECRET restent dans le code, hors GUI. */
    public boolean visibleInMatrix() {
        return this != SECRET && this != RAID;
    }

    public static FactionPermission fromString(String name) {
        String cleanName = name.startsWith("Cantale.") ? name.substring(8) : name;
        for (FactionPermission perm : values()) {
            if (perm.name.equalsIgnoreCase(cleanName) || perm.name().equalsIgnoreCase(cleanName)) {
                return perm;
            }
        }
        return null;
    }
}
