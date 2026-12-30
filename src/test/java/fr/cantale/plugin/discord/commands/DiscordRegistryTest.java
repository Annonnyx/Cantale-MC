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
        assertTrue(names.containsAll(Set.of("faq", "faq-admin", "ticket", "help", "aide", "pay", "link", "daily", "rappel-bump", "modconfig", "bot-etat", "modstats", "quiz", "defis", "paris")));
    }

    @Test void rolesAndPlayerCommandScopes() {
        var commands = SlashCommandManager.commands().stream().collect(java.util.stream.Collectors.toMap(
                command -> command.getName(), command -> command));
        var stats = commands.get("modstats");
        assertEquals(net.dv8tion.jda.api.Permission.MODERATE_MEMBERS.getRawValue(),
                stats.getDefaultPermissions().getPermissionsRaw().longValue());
        for (String name : Set.of("rappel-bump", "bot-etat"))
            assertEquals(net.dv8tion.jda.api.Permission.ADMINISTRATOR.getRawValue(),
                    commands.get(name).getDefaultPermissions().getPermissionsRaw().longValue());
        for (String name : Set.of("quiz", "paris", "defis"))
            assertNull(commands.get(name).getDefaultPermissions().getPermissionsRaw());
        var bets = commands.get("paris");
        assertEquals(1, bets.getOptions().size());
        assertEquals("id", bets.getOptions().getFirst().getName());
        assertFalse(bets.getOptions().getFirst().isRequired());
        assertTrue(bets.getSubcommands().isEmpty());
        assertTrue(bets.getSubcommandGroups().isEmpty());
    }

    @Test void helpFitsDiscordLimits() {
        assertDoesNotThrow(() -> new net.dv8tion.jda.api.EmbedBuilder()
                .setTitle(fr.cantale.plugin.discord.DiscordHelp.title())
                .setDescription(fr.cantale.plugin.discord.DiscordHelp.playerBody())
                .addField("Staff", fr.cantale.plugin.discord.DiscordHelp.staffBody(), false).build());
    }
}
