package fr.cantale.plugin.chatbot.faq;

import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FaqFeedbackTest {
    @Test void ownerChannelPreviewAndExpiration() {
        class Manual extends Clock {
            long now;
            public Instant instant() { return Instant.ofEpochMilli(now); }
            public ZoneId getZone() { return ZoneOffset.UTC; }
            public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
        }
        var clock = new Manual();
        var flow = new FaqFeedback(clock);
        String id = flow.open("owner", "123", "ip");
        assertNull(flow.act(id, "other", "123", "utile"));
        assertNull(flow.act(id, "owner", "124", "staff"));
        assertNull(flow.act(id, "owner", "123", "confirmer"));
        assertEquals("ip", flow.act(id, "owner", "123", "non"));
        assertNull(flow.act(id, "owner", "123", "non"));
        assertEquals("ip", flow.act(id, "owner", "123", "staff"));
        assertEquals("ip", flow.act(id, "owner", "123", "confirmer"));
        assertNull(flow.act(id, "owner", "123", "confirmer"));
        assertFalse(flow.totals().toString().contains("owner"));
        String expired = flow.open("a", "mc", "support");
        clock.now = 120000;
        assertNull(flow.act(expired, "a", "mc", "utile"));
    }
}
