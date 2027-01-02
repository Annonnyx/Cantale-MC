package fr.cantale.plugin.boutique;

import fr.cantale.plugin.rank.PlayerRank;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouletteRulesTest {

    @Test void previousKeysAreDeliveredButCannotBeDrawn(){
        assertEquals(0,RouletteRules.byId("vote_key").weight());
        for(int i=0;i<RouletteRules.totalWeight();i++)assertFalse("vote_key".equals(RouletteRules.draw(i).id()));
    }

    @Test
    void tableHasNoForbiddenLootAndSameOddsForEveryone() {
        assertTrue(RouletteRules.totalWeight() > 0);
        for (RouletteRules.Prize prize : RouletteRules.TABLE) {
            assertFalse(RouletteRules.forbiddenKind(prize.kind()));
            assertFalse(prize.label().toLowerCase().contains("cantox"));
            assertFalse(prize.label().toLowerCase().contains("diamant"));
        }
        assertEquals(1, RouletteRules.spinsFor(PlayerRank.NONE));
        assertEquals(6, RouletteRules.spinsFor(PlayerRank.CHEVRE));
        assertNotNull(RouletteRules.draw(0));
        assertEquals("2026-12-28", RouletteRules.weekId(LocalDate.of(2026, 12, 28)));
        assertEquals("2026-12-28", RouletteRules.weekId(LocalDate.of(2027, 1, 3)));
    }
}
