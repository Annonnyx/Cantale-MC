package fr.cantale.plugin.factions;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TerritoryTaxNoticeTest {
    @Test void onlyReportsConfirmedChanges() {
        assertTrue(TerritoryTaxManager.removalNotice(-1).startsWith("Échec"));
        assertTrue(TerritoryTaxManager.removalNotice(0).startsWith("Aucun"));
        assertEquals("1 claim retiré.",TerritoryTaxManager.removalNotice(1));
        assertEquals("3 claims retirés.",TerritoryTaxManager.removalNotice(3));
    }
}
