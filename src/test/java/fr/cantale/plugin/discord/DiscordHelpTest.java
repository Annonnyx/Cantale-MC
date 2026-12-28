package fr.cantale.plugin.discord;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscordHelpTest {

    @Test
    void playerHelpListsSeasonOneCommandsWithoutRetiredIdentity() {
        String body = DiscordHelp.playerBody();
        assertTrue(body.contains("`/r`"));
        assertTrue(body.contains("`/rc`"));
        assertTrue(body.contains("`/rw`"));
        assertTrue(body.contains("`/mondes`"));
        assertTrue(body.contains("`/guide`"));
        assertTrue(body.contains("`/faq`"));
        assertTrue(body.contains("`/prestige`"));
        assertTrue(body.contains("`/sell`"));
        assertTrue(body.contains("`/boutique`"));
        assertTrue(body.contains("`/rshop`"));
        assertTrue(body.contains("`/link`"));
        assertTrue(body.contains("`/help`"));
        assertTrue(body.contains("`/aide`"));
        assertFalse(DiscordHelp.mentionsForbiddenIdentity(body));
        assertFalse(DiscordHelp.mentionsForbiddenIdentity(DiscordHelp.staffBody()));
        assertTrue(DiscordHelp.staffBody().contains("Discord uniquement"));
    }
}
