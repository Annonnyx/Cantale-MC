package fr.cantale.plugin.moderation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SanctionCommandParserTest {

    @Test
    void parsesVanillaAndNamespacedSanctions() {
        SanctionCommandParser.Parsed kick = SanctionCommandParser.parse("/kick Steve trop de ping");
        assertNotNull(kick);
        assertEquals(SanctionCommandParser.Action.KICK, kick.action());
        assertEquals("Steve", kick.target());
        assertEquals("trop de ping", kick.reason());

        SanctionCommandParser.Parsed ban = SanctionCommandParser.parse("minecraft:ban Alex grief spawn");
        assertNotNull(ban);
        assertEquals(SanctionCommandParser.Action.BAN, ban.action());
        assertEquals("Alex", ban.target());

        SanctionCommandParser.Parsed pardon = SanctionCommandParser.parse("/pardon Alex");
        assertNotNull(pardon);
        assertEquals(SanctionCommandParser.Action.PARDON, pardon.action());

        SanctionCommandParser.Parsed banIp = SanctionCommandParser.parse("/ban-ip 1.2.3.4 vpn");
        assertNotNull(banIp);
        assertEquals(SanctionCommandParser.Action.BAN_IP, banIp.action());
        assertEquals("vpn", banIp.reason());

        assertNull(SanctionCommandParser.parse("/r claim"));
        assertNull(SanctionCommandParser.parse("/ban"));
    }

    @Test
    void dedupBlocksTheSameSanctionInsideTheWindow() {
        SanctionDedup dedup = new SanctionDedup(5_000L);
        assertTrue(dedup.claim("Kick", "Steve"));
        assertTrue(!dedup.claim("kick", "steve"));
        assertTrue(dedup.claim("Ban", "Steve"));
    }
}
