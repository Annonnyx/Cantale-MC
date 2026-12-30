package fr.cantale.plugin.commands;

import fr.cantale.plugin.rank.PlayerRank;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarpCommandTest {
    @Test void onlyAdminAndOwner() {
        for (var rank : PlayerRank.values())
            assertEquals(rank == PlayerRank.ADMIN || rank == PlayerRank.OWNER, WarpCommand.adminRank(rank));
        assertFalse(WarpCommand.adminRank(null));
    }

    @Test void namesCannotShadowTools() {
        for (String invalid : new String[]{"", "Pvp", "TP", "a b", "toggle", "DeLeTe", "a".repeat(33)})
            assertFalse(WarpCommand.validName(invalid));
        assertTrue(WarpCommand.validName("Ete_26-2"));
    }
}
