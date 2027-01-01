package fr.cantale.plugin.commands;

import fr.cantale.plugin.collections.CollectionCategory;
import fr.cantale.plugin.custom.StatioLytrasService;
import fr.cantale.plugin.npc.NPCManager;
import fr.cantale.plugin.rank.PlayerRank;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class HubServicesTest {
    @Test void cookingChecksPaidRankOrSubscription() {
        for (PlayerRank rank : PlayerRank.values()) {
            assertEquals(switch (rank) {
                case VIP, CHEVRE, ADMIN, OWNER -> true;
                default -> false;
            }, CookCommand.allowed(rank, PlayerRank.NONE));
        }
        assertTrue(CookCommand.allowed(PlayerRank.NONE,PlayerRank.VIP));
        assertTrue(CookCommand.allowed(PlayerRank.MODERATOR,PlayerRank.CHEVRE));
        assertFalse(CookCommand.allowed(PlayerRank.MODERATOR,PlayerRank.AVENTURIER));
    }

    @Test void displaysRemainingRealTimeIncludingStackedCredits() {
        assertEquals("00:00", StatioLytrasService.clock(-2));
        assertEquals("00:09", StatioLytrasService.clock(9));
        assertEquals("15:00", StatioLytrasService.clock(StatioLytrasService.DURATION_SECONDS));
        assertEquals("60:02", StatioLytrasService.clock(3602));
    }

    @Test void skinAcceptsOnlyJavaNames() {
        assertTrue(NPCManager.validProfile("Anox26"));
        assertTrue(NPCManager.validProfile("Guide_du_Hub"));
        assertFalse(NPCManager.validProfile("ab"));
        assertFalse(NPCManager.validProfile("not a name"));
        assertFalse(NPCManager.validProfile("https://example.com/skin.png"));
    }

    @Test void ticketMilestonesDoNotLowerOtherThresholds() {
        var keys = new CollectionCategory("keys","Clefs",null,false,List.of("TOTAL","VOTE","LEGENDARY"),
                List.of(15,40),List.of(), Map.of("VOTE",List.of(10,25),"LEGENDARY",List.of(1,2)));
        assertTrue(keys.reached("LEGENDARY",1,1));
        assertFalse(keys.reached("VOTE",1,1));
        assertTrue(keys.reached("VOTE",2,25));
        assertFalse(keys.reached("TOTAL",2,25));
        assertFalse(keys.reached("LEGENDARY",3,100));
        assertFalse(keys.reached("LEGENDARY",0,100));
    }
}
