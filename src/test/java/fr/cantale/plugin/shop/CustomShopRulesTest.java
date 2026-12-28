package fr.cantale.plugin.shop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomShopRulesTest {

    @Test
    void extraSlotsNeedMaxPrestigeAndKingdomBuysNeedOfficer() {
        assertFalse(CustomShopRules.canBuyPersonalHomeSlot(false));
        assertTrue(CustomShopRules.canBuyPersonalHomeSlot(true));
        assertFalse(CustomShopRules.canBuyKingdomSlot(false, true));
        assertFalse(CustomShopRules.canBuyKingdomSlot(true, false));
        assertTrue(CustomShopRules.canBuyKingdomSlot(true, true));
        assertEquals(1_000_000, CustomShopCatalog.EXTRA_HOME_CANTOX);
        assertEquals(1_000_000, CustomShopCatalog.KINGDOM_SLOT_CANTOX);
        assertTrue(CustomShopCatalog.entries().stream().anyMatch(e -> e.id().equals("statio")));
        assertTrue(CustomShopCatalog.entries().stream().anyMatch(e -> e.id().equals("kingdom-home")));
        assertTrue(CustomShopCatalog.find("cantalame").pay() == CustomShopCatalog.Pay.COURONNES);
    }
}
