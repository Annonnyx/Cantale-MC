package fr.cantale.plugin.discord;

import fr.cantale.plugin.discord.BotControls.*;
import fr.cantale.plugin.discord.ModerationFilter.*;
import fr.cantale.plugin.discord.listeners.ModConfigPanelListener;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static fr.cantale.plugin.discord.ModerationFilter.*;

class ModerationFilterTest {
    private static State rules() {
        Map<String,String> values=new HashMap<>();
        for (var section:Section.values()) for(var f:section.fields)
            values.put(f.key(), f.max()==0 ? "" : Integer.toString(Math.max(1,f.min())));
        values.putAll(Map.of("domains","cantale.world","blocked","mot interdit","mentions","3",
                "percent","70","letters","8","repeat","15","copies","3","burst","6","seconds","10"));
        return new State(UUID.randomUUID().toString(),values);
    }

    @Test void everyPanelSerializesAndRoundTrips() {
        for (var section:Section.values()) {
            var state=rules();
            var fields=new HashMap<String,String>();
            section.fields.forEach(f -> fields.put(f.key(),state.display(f)));
            assertEquals(state.values(),state.edit(section,fields).values());
            assertDoesNotThrow(() -> ModConfigPanelListener.form(section,state,"12345678901234567890").toData());
        }
    }

    @Test void multipleLinksAndHosts() {
        assertNull(check("https://wiki.cantale.world/page",rules()));
        assertEquals(Violation.LINK,check("https://cantale.world https://autre.test",rules()));
        assertEquals(Violation.LINK,check("https://autre.test/cantale.world",rules()));
        assertEquals(Violation.LINK,check("https://cantale.world.autre.test",rules()));
        assertEquals(Violation.LINK,check("https://cantale.world@autre.test",rules()));
        assertEquals(Violation.INVITE,check("discord.gg/test",rules()));
        assertEquals(Violation.WORD,check("ce MOT INTERDIT",rules()));
    }

    @Test void noDoubleCountingOrFalseCapsFromPunctuation() {
        assertNull(check("<@123> <@!321>",rules()));
        assertEquals(Violation.PING,check("<@123> <@!321> <@&789>",rules()));
        assertNull(check("OK !!!!!!!!!!",rules()));
        assertEquals(Violation.CAPS,check("BONJOUR TOUT LE MONDE",rules()));
        assertNull(check("BONJOUR TOUT LE MONDE",rules().edit(Section.MODULES,Map.of("filters","non"))));
    }

    @Test void distinctChannelsWindowsAndRateLimit() {
        var spam=new Spam();
        var s=rules();
        assertFalse(spam.detect("one","allo",100,s));
        assertFalse(spam.detect("one","ALLO",101,s));
        assertFalse(spam.detect("two","allo",102,s));
        assertTrue(spam.detect("one","allo",103,s));
        assertFalse(spam.detect("one","allo",10103,s));
        for (int i=0;i<5;i++) assertFalse(spam.detect("three","hello"+i,200+i,s));
        assertTrue(spam.detect("three","hello",205,s));
        assertTrue(spam.detect("four","a".repeat(15),206,s));
        assertFalse(spam.detect("four","a".repeat(15),207,s.edit(Section.SPAM,Map.of("spam","0"))));
    }

    @Test void validationAndEscalation() {
        var s=rules();
        assertThrows(IllegalArgumentException.class, () -> s.edit(Section.SCALE,Map.of("kick","2")));
        assertThrows(IllegalArgumentException.class, () -> s.edit(Section.CAPS,Map.of("percent","101")));
        assertThrows(IllegalArgumentException.class, () -> s.edit(Section.PING,Map.of("mentions","0")));
        assertThrows(IllegalArgumentException.class, () -> s.edit(Section.LINKS,Map.of("domains","*.invalid")));
        assertEquals(Action.WARN,action(s,1,Violation.WORD));
        assertEquals(Action.MUTE,action(s,2,Violation.WORD));
        assertEquals(Action.KICK,action(s,3,Violation.WORD));
        assertEquals(Action.BAN,action(s,4,Violation.WORD));
        assertEquals(Action.MUTE,action(s.edit(Section.ACTIONS,Map.of("autoKick","non","autoBan","non")),8,Violation.WORD));
        assertEquals(Action.DELETE,action(s.edit(Section.PING,Map.of("pingMute","non")),8,Violation.PING));
    }
}
