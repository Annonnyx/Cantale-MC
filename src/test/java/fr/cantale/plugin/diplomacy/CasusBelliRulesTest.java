package fr.cantale.plugin.diplomacy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CasusBelliRulesTest {

    @Test
    void newcomerAndKillThresholds() {
        long now = 1_800_000_000_000L;
        assertTrue(CasusBelliRules.isNewcomer(now - 2L * 24 * 60 * 60 * 1000, 2, now));
        assertTrue(CasusBelliRules.isNewcomer(now - 30L * 24 * 60 * 60 * 1000, 0, now));
        assertFalse(CasusBelliRules.isNewcomer(now - 30L * 24 * 60 * 60 * 1000, 2, now));
        assertTrue(CasusBelliRules.opensFromNewcomerKill(true, true, true, true, false));
        assertFalse(CasusBelliRules.opensFromNewcomerKill(false, true, true, true, false));
        assertFalse(CasusBelliRules.opensFromNewcomerKill(true, false, true, true, false));
        assertFalse(CasusBelliRules.opensFromNewcomerKill(true, true, true, true, true));
        assertTrue(CasusBelliRules.opensFromKillCount(5));
        assertFalse(CasusBelliRules.opensFromKillCount(4));
    }
}
