package fr.cantale.plugin.discord.host;

public interface DiscordDatabase {
    java.sql.Connection getConnection();
    boolean isSQLite();
}
