package fr.cantale.plugin.discord.commands;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class DiscordRegistryTest {
    @Test
    void uniqueAndSerializable() {
        Set<String> names = new HashSet<>();
        for (var command : SlashCommandManager.commands()) {
            assertTrue(names.add(command.getName()), command.getName());
            assertDoesNotThrow(() -> { command.toData(); });
        }
        assertTrue(names.containsAll(Set.of("faq", "faq-admin", "ticket", "help", "aide", "pay", "link", "daily", "rappel-bump", "modconfig", "bot-etat")));
    }
}
