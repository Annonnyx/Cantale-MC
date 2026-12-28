package fr.cantale.plugin.prestige;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrestigeRulesTest {

    @Test
    void kingdomClaimsFollowPrestigeTiers() {
        assertEquals(0, PrestigeRules.kingdomTier(0));
        assertEquals(40, PrestigeRules.maxClaims(0));
        assertEquals(1, PrestigeRules.maxHomes(0));
        assertEquals(60, PrestigeRules.maxClaims(200));
        assertEquals(2, PrestigeRules.maxWarps(200));
        assertEquals(160, PrestigeRules.maxClaims(5_000));
        assertEquals(6, PrestigeRules.maxHomes(9_999));
    }

    @Test
    void playerTiersMatchCdcThresholds() {
        assertEquals(0, PrestigeRules.playerTier(0));
        assertEquals(1, PrestigeRules.playerTier(500));
        assertEquals(6, PrestigeRules.playerTier(20_000));
        assertEquals(500, PrestigeRules.nextPlayerThreshold(0));
        assertEquals(20_000, PrestigeRules.nextPlayerThreshold(20_000));
        assertEquals(1.0, PrestigeRules.sellCapMultiplier(0), 0.001);
        assertEquals(3.0, PrestigeRules.sellCapMultiplier(20_000), 0.001);
        assertEquals(125, PrestigeRules.scaledSellCap(100, 500));
        assertEquals(3, PrestigeRules.personalHomes(0));
        assertEquals(3, PrestigeRules.personalHomes(20_000));
        assertTrue(PrestigeRules.playerPrestigeMax(20_000));
        assertFalse(PrestigeRules.playerPrestigeMax(12_000));
        assertTrue(PrestigeRules.kingdomPrestigeMax(5_000));
        assertEquals(10, PrestigeRules.couronnesForPlayerTier(1));
        assertEquals(100, PrestigeRules.couronnesForPlayerTier(6));
        assertEquals(27, PrestigeRules.ecSlots(0));
        assertEquals(54, PrestigeRules.ecSlots(3_500));
        assertEquals(1, PrestigeRules.maxRshops(0));
        assertEquals(8, PrestigeRules.maxRshops(5_000));
        assertEquals(false, PrestigeRules.feedUnlocked(0));
        assertEquals(true, PrestigeRules.feedUnlocked(3_500));
        assertEquals(false, PrestigeRules.flyUnlocked(12_000));
        assertEquals(true, PrestigeRules.flyUnlocked(20_000));
        assertEquals(15_000, PrestigeRules.dailySellValueCap(0));
        assertEquals(300_000, PrestigeRules.dailySellValueCap(20_000));
        assertEquals(12, PrestigeRules.ahListings(12_000));
        assertEquals(22, PrestigeRules.ahListings(20_000));
        assertEquals(45, PrestigeRules.pc3Slots(20_000));
    }
}
