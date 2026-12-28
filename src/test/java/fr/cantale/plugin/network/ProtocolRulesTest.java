package fr.cantale.plugin.network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProtocolRulesTest {

    @Test
    void javaBelow121IsRejected() {
        assertFalse(ProtocolRules.isSupportedJavaProtocol(766));
        assertFalse(ProtocolRules.isSupportedJavaProtocol(0));
        assertTrue(ProtocolRules.isSupportedJavaProtocol(767));
        assertTrue(ProtocolRules.isSupportedJavaProtocol(774));
    }
}
