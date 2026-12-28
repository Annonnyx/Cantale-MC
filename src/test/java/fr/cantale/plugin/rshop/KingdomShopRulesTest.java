package fr.cantale.plugin.rshop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KingdomShopRulesTest {

    @Test
    void quotaFollowsKingdomPrestige() {
        assertEquals(1, KingdomShopRules.maxShops(0));
        assertEquals(2, KingdomShopRules.maxShops(200));
        assertEquals(3, KingdomShopRules.maxShops(600));
        assertEquals(4, KingdomShopRules.maxShops(1_400));
        assertEquals(6, KingdomShopRules.maxShops(2_800));
        assertEquals(8, KingdomShopRules.maxShops(5_000));
    }

    @Test
    void buyAmountsAndPricing() {
        assertTrue(KingdomShopRules.isBuyAmount(1));
        assertTrue(KingdomShopRules.isBuyAmount(16));
        assertTrue(KingdomShopRules.isBuyAmount(64));
        assertFalse(KingdomShopRules.isBuyAmount(32));
        assertEquals(1600.0, KingdomShopRules.totalPrice(100, 16), 0.001);
        assertEquals(0.0, KingdomShopRules.totalPrice(0, 16), 0.001);
    }
}
