package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.lang.ItemNames;
import fr.cantale.plugin.npc.HubLayout;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecetteMenuTest {
    @Test void categoryAndRewardsHaveIndependentTitles() {
        assertEquals("§6Blocs & Matériaux",MenuText.categoryTitle("&7Blocs & Matériaux"));
        assertEquals("§eBénédiction Rare",MenuText.rewardSubtitle("Bénédiction Rare"));
        assertTrue(MenuText.categoryTitle("&l" + "W".repeat(90)).length() <= 30);
        assertTrue(MenuText.rewardSubtitle("W".repeat(90)).endsWith("..."));
        assertFalse(MenuText.categoryTitle("A".repeat(40)).contains("&"));
    }

    @Test void collectionAndShopLabels() {
        assertEquals("Pierres", ItemNames.french("COBBLESTONE"));
        assertEquals("Blé", ItemNames.french("WHEAT"));
        assertEquals("Fleur-torche",ItemNames.french("TORCHFLOWER"));
        assertEquals("Vindicateur", ItemNames.french("VINDICATOR"));
        assertEquals("Bûche écorcée de chêne noir",ItemNames.french("STRIPPED_DARK_OAK_LOG"));
        assertEquals("Terre cuite émaillée (bleu clair)",ItemNames.french("LIGHT_BLUE_GLAZED_TERRACOTTA"));
        assertEquals("Objet inconnu",ItemNames.french("OBJET_INCONNU"));
    }

    @Test void ownsListingAndCanCancelOnlyFromManagement() {
        var mine = ListingAction.forViewer(true,true);
        assertTrue(mine.hint.contains("annuler la vente"));
        assertFalse(mine.hint.contains("acheter"));
        assertTrue(ListingAction.forViewer(false,true).hint.contains("Mes ventes"));
        assertTrue(ListingAction.forViewer(false,false).hint.contains("acheter"));
    }

    @Test void traceButtonWarnsBeforeChangingTheInventory() {
        var start = TraceAction.forState(false);
        var stop = TraceAction.forState(true);
        assertTrue(start.title.contains("Activer le mode trace"));
        assertTrue(start.warning.contains("inventaire vidé"));
        assertTrue(stop.title.contains("Arrêter le mode trace"));
        assertTrue(stop.warning.contains("Restaurer"));
        assertTrue(stop.detail.contains("rapport"));
    }

    @Test void eightDistinctNpcPositionsWithSpaceForNames() {
        for(int i=0;i<8;i++) {
            var a = HubLayout.position(i);
            assertTrue(a.dz()>1);
            for(int j=0;j<i;j++) {
                var b = HubLayout.position(j);
                assertTrue(Math.hypot(a.dx()-b.dx(),a.dz()-b.dz())>=5);
                assertTrue(Math.abs(a.yaw()-b.yaw())>17);
            }
        }
    }
}
