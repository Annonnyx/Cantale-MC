package fr.cantale.plugin.discord.host;

public interface DiscordFactionDirectory {
    DiscordFaction getPlayerFaction(java.util.UUID player);
    java.util.Collection<DiscordFaction> getAllFactions();
}
