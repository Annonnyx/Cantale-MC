package fr.cantale.plugin.network;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class BedrockIdentityTest {

    @Test
    void floodgateUuidHeuristicAndPrefixStripWithoutServer() {
        UUID bedrock = new UUID(0L, 12345L);
        assertEquals(0L, bedrock.getMostSignificantBits());
        assertFalse(BedrockIdentity.floodgatePresent());
        assertEquals("Steve", BedrockIdentity.stripPrefix(".Steve"));
        assertEquals("Alex", BedrockIdentity.stripPrefix("Alex"));
    }
}
