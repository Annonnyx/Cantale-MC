package fr.cantale.plugin.world;

/**
 * Règles S1 par monde : claims, PvP, homes perso, coffres wilderness, portails, RTP.
 * Warzone, terres sauvages et sanctuaire refusent {@code /claim} et tout autre chemin.
 */
public final class WorldRules {

    private WorldRules() {
    }

    public static boolean claimsAllowed(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return false;
        }
        return WorldTopology.FACTIONS.equals(worldName);
    }

    /** Protections de claim (grief, PvP de base). Les autres mondes sont traités comme wilderness. */
    public static boolean claimRulesApply(String worldName) {
        return claimsAllowed(worldName);
    }

    public static boolean isHub(String worldName) {
        return WorldTopology.HUB.equals(worldName);
    }

    public static boolean isWarzone(String worldName) {
        return WorldTopology.WARZONE.equals(worldName);
    }

    public static boolean isResources(String worldName) {
        return WorldTopology.RESOURCES.equals(worldName);
    }

    public static boolean isBuild(String worldName) {
        return WorldTopology.FACTIONS.equals(worldName);
    }

    /** Nether / End vanilla liés à un monde S1, ou les mondes vanilla historiques. */
    public static boolean isNetherOrEnd(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return false;
        }
        String name = worldName.toLowerCase();
        return name.endsWith("_nether")
                || name.endsWith("_the_end")
                || name.equals("world_nether")
                || name.equals("world_the_end");
    }

    /**
     * Drapeau Bukkit {@code World#setPVP}.
     * Le monde Build reste à {@code true} : les exceptions CDC (siège, guerre, event)
     * doivent encore produire un coup. Les listeners annulent le PvP hors exception.
     */
    public static boolean worldPvpFlag(String worldName) {
        return isWarzone(worldName) || isBuild(worldName);
    }

    public static boolean pvpForced(String worldName) {
        return isWarzone(worldName);
    }

    /**
     * PvP wilderness. Warzone : toujours. Build : seulement event PvP global.
     * Hub, Ressources, Nether, End : jamais. Mini-jeux hors mondes S1 : inchangé.
     */
    public static boolean wildernessPvpAllowed(String worldName, boolean globalPvpEvent) {
        if (worldName == null || worldName.isBlank()) {
            return false;
        }
        if (isWarzone(worldName)) {
            return true;
        }
        if (isHub(worldName) || isResources(worldName) || isNetherOrEnd(worldName)) {
            return false;
        }
        if (isBuild(worldName)) {
            return globalPvpEvent;
        }
        return true;
    }

    public static boolean fallDamageCancelled(String worldName) {
        return isHub(worldName);
    }

    public static boolean portalsAllowed(String worldName) {
        return !isHub(worldName);
    }

    /** Homes perso : monde Build uniquement (wilderness ou claim du joueur). */
    public static boolean personalHomesAllowed(String worldName) {
        return isBuild(worldName);
    }

    /** Coffre / tonneau / shulker en wilderness : farm du monde Ressources. */
    public static boolean wildernessFarmChestsAllowed(String worldName) {
        return isResources(worldName);
    }

    public static boolean isFarmChestName(String materialName) {
        if (materialName == null || materialName.isBlank()) {
            return false;
        }
        String name = materialName.toUpperCase();
        return name.equals("CHEST")
                || name.equals("TRAPPED_CHEST")
                || name.equals("BARREL")
                || name.endsWith("SHULKER_BOX");
    }

    public static boolean harvestBorderApplies(String worldName) {
        return isResources(worldName) || isWarzone(worldName);
    }

    public static int harvestBorderDiameter() {
        return ResourceCyclePlanner.harvestDiameterBlocks();
    }

    public static boolean rtpInsideHarvestZone(String worldName) {
        return isResources(worldName);
    }

    public static boolean rtpAvoidsClaims(String worldName) {
        return isBuild(worldName);
    }

    /** Carré de farm : chunks −16..16, blocs −256..271. */
    public static boolean insideHarvestBlocks(int blockX, int blockZ) {
        int chunkX = blockX >> 4;
        int chunkZ = blockZ >> 4;
        return Math.abs(chunkX) <= ResourceCyclePlanner.HARVEST_RADIUS_CHUNKS
                && Math.abs(chunkZ) <= ResourceCyclePlanner.HARVEST_RADIUS_CHUNKS;
    }
}
