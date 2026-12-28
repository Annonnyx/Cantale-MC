package fr.cantale.plugin.cosmetics;

import java.util.List;

public record CosmeticDefinition(String id, CosmeticKind kind, int tier) {

    public static final List<CosmeticDefinition> SEASON_ONE = List.of(
            new CosmeticDefinition("title_novice", CosmeticKind.TITLE, 1),
            new CosmeticDefinition("aura_ember", CosmeticKind.AURA, 2),
            new CosmeticDefinition("cape_linen", CosmeticKind.CAPE, 3),
            new CosmeticDefinition("title_voyageur", CosmeticKind.TITLE, 4),
            new CosmeticDefinition("aura_aurora", CosmeticKind.AURA, 5),
            new CosmeticDefinition("cape_banner", CosmeticKind.CAPE, 6)
    );

    /** Piste Couronnes : aucun avantage de jeu. */
    public static final List<CosmeticDefinition> SEASON_ONE_PREMIUM = List.of(
            new CosmeticDefinition("title_couronne", CosmeticKind.TITLE, 0),
            new CosmeticDefinition("aura_gilded", CosmeticKind.AURA, 0),
            new CosmeticDefinition("cape_royal", CosmeticKind.CAPE, 0)
    );

    public static CosmeticDefinition byId(String id) {
        if (id == null) {
            return null;
        }
        for (CosmeticDefinition definition : SEASON_ONE) {
            if (definition.id().equalsIgnoreCase(id)) {
                return definition;
            }
        }
        for (CosmeticDefinition definition : SEASON_ONE_PREMIUM) {
            if (definition.id().equalsIgnoreCase(id)) {
                return definition;
            }
        }
        return null;
    }

    public static boolean premium(String id) {
        CosmeticDefinition definition = byId(id);
        if (definition == null) {
            return false;
        }
        for (CosmeticDefinition premium : SEASON_ONE_PREMIUM) {
            if (premium.id().equals(definition.id())) {
                return true;
            }
        }
        return false;
    }

    public static boolean known(String id) {
        return byId(id) != null;
    }
}
