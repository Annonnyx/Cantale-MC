package fr.cantale.plugin.wanted;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WantedRulesTest {

    @Test
    void pingIntervalFollowsBountyTiers() {
        assertEquals(600, WantedRules.pingIntervalSeconds(9_999));
        assertEquals(300, WantedRules.pingIntervalSeconds(10_000));
        assertEquals(120, WantedRules.pingIntervalSeconds(50_000));
        assertEquals(60, WantedRules.pingIntervalSeconds(200_000));
    }

    @Test
    void noPingInHubOrOwnClaimAndNoPayoutInEvent() {
        assertFalse(WantedRules.pingAllowed(true, false));
        assertFalse(WantedRules.pingAllowed(false, true));
        assertTrue(WantedRules.pingAllowed(false, false));
        assertFalse(WantedRules.payoutAllowed(true));
        assertTrue(WantedRules.payoutAllowed(false));
        assertTrue(WantedRules.validReward(100));
        assertFalse(WantedRules.validReward(99));
    }
}
