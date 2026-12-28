package fr.cantale.plugin.world;

/**
 * Téléportations : on n'entre en terres de guerre que si la destination a été choisie
 * (warp, home, tpa, spawn de faction) ou si le joueur y est déjà.
 * {@code /spawn} et {@code /rtp} ne déposent personne en warzone depuis un autre monde.
 */
public final class WorldTransit {

    private WorldTransit() {
    }

    public static boolean allows(String fromWorld, String toWorld, boolean explicitDestination) {
        if (toWorld == null || toWorld.isBlank()) {
            return false;
        }
        if (!WorldTopology.WARZONE.equals(toWorld)) {
            return true;
        }
        if (WorldTopology.WARZONE.equals(fromWorld)) {
            return true;
        }
        return explicitDestination;
    }

    /**
     * Monde du {@code /rtp}. Uniquement Build ou Ressources.
     * Hub, warzone et legacy partent vers Ressources.
     */
    public static String rtpWorld(String currentWorld) {
        if (WorldTopology.FACTIONS.equals(currentWorld)) {
            return WorldTopology.FACTIONS;
        }
        if (WorldTopology.RESOURCES.equals(currentWorld)) {
            return WorldTopology.RESOURCES;
        }
        return WorldTopology.RESOURCES;
    }

    /** Spawn public : toujours le hub S1. Jamais le legacy ni la warzone. */
    public static String spawnWorld(boolean hubLoaded, boolean legacyLoaded) {
        return WorldTopology.HUB;
    }
}
