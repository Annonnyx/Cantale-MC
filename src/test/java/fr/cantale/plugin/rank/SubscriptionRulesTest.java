package fr.cantale.plugin.rank;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubscriptionRulesTest {

    @Test
    void paidTiersGrantComfortWithoutStealOrDailyBoost() {
        assertEquals(45, SubscriptionRules.ecSlots(PlayerRank.AVENTURIER));
        assertEquals(2, SubscriptionRules.pcCount(PlayerRank.VIP));
        assertEquals(3, SubscriptionRules.pcCount(PlayerRank.CHEVRE));
        assertEquals(10, SubscriptionRules.ahBonus(PlayerRank.CHEVRE));
        assertEquals(2, SubscriptionRules.rouletteSpins(PlayerRank.AVENTURIER));
        assertEquals(4, SubscriptionRules.rouletteSpins(PlayerRank.VIP));
        assertEquals(6, SubscriptionRules.rouletteSpins(PlayerRank.CHEVRE));
        assertEquals(50, SubscriptionRules.weeklyCouronnes(PlayerRank.CHEVRE));
        assertTrue(SubscriptionRules.flyInOwnClaims(PlayerRank.CHEVRE));
        assertFalse(SubscriptionRules.flyInOwnClaims(PlayerRank.VIP));
        assertTrue(SubscriptionRules.instantTeleport(PlayerRank.AVENTURIER));
        assertEquals("GOAT", SubscriptionRules.chatLabel(PlayerRank.CHEVRE));
        assertEquals(3, SubscriptionRules.personalHomes(PlayerRank.NONE));
        assertEquals(5, SubscriptionRules.personalHomes(PlayerRank.AVENTURIER));
        assertEquals(8, SubscriptionRules.personalHomes(PlayerRank.VIP));
        assertEquals(13, SubscriptionRules.personalHomes(PlayerRank.CHEVRE));
        assertEquals(PlayerRank.VIP, SubscriptionRules.homeGrade(PlayerRank.AVENTURIER, PlayerRank.VIP));
        assertEquals(PlayerRank.CHEVRE, SubscriptionRules.homeGrade(PlayerRank.CHEVRE, PlayerRank.NONE));
        assertEquals(PlayerRank.NONE, SubscriptionRules.homeGrade(PlayerRank.MODERATOR, PlayerRank.NONE));
        assertEquals(3, PlayerRank.NONE.getMaxHomes());
        assertEquals(5, PlayerRank.AVENTURIER.getMaxHomes());
        assertEquals(8, PlayerRank.VIP.getMaxHomes());
        assertEquals(13, PlayerRank.CHEVRE.getMaxHomes());
        assertFalse(PlayerRank.CHEVRE.canStealInClaims());
        assertFalse(PlayerRank.CHEVRE.hasUnlimitedFlight());
    }
}
