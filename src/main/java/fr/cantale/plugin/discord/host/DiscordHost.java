package fr.cantale.plugin.discord.host;

import fr.cantale.plugin.discord.DiscordBot;
import fr.cantale.plugin.discord.DiscordLinkService;
import fr.cantale.plugin.rank.PlayerRank;
import java.util.*;

/** Contrat partagé avec le processus JDA autonome. Les durées sont en ticks. */
public interface DiscordHost {
    record KingdomTopEntry(String name, double score) {}
    enum Board { PVP, BUILD, ECO, EVENTS }

    java.util.logging.Logger getLogger();
    java.io.File getDataFolder();
    DiscordBot getDiscordBot();
    DiscordDatabase getDatabaseManager();
    DiscordFactionDirectory getFactionManager();
    DiscordLinkService getDiscordLinkService();
    void runAsync(Runnable task);
    void runSync(Runnable task);
    DiscordCancellable runTimerAsync(Runnable task, long delay, long period);
    boolean isPaperOnline();
    int getOnlinePlayerCount();
    int getMaxPlayers();
    double getTps();
    String getMinecraftVersion();
    boolean isOptimizerEnabled();
    void broadcastMinecraft(String line);
    boolean sendToOnlinePlayer(String name, String line);
    boolean notifyOnlinePlayer(UUID id, String line);
    void shutdownMinecraft();
    boolean isLivesGameplayEnabled();
    PlayerRank perkRank(UUID id);
    List<KingdomTopEntry> kingdomTop(String board, int limit);

    default void runTimerSync(Runnable task, long delay, long period) { runTimerAsync(task, delay, period); }
    default boolean embedded() { return false; }
    default boolean sharedRelay() { return true; }
    default void archiveChat(String name, String message) { /* relais assuré par le pont Redis */ }
    default String privateMessage(String name, UUID id, String sender, String message, String discordId) {
        String line = "[Discord] " + sender + " → Vous · " + message.replaceAll("[§\\p{Cntrl}]", " ");
        boolean sent = id == null ? sendToOnlinePlayer(name, line) : notifyOnlinePlayer(id, line);
        return sent ? "Message transmis au serveur de jeu." : "Envoi privé non confirmé. Vérifie la connexion du joueur.";
    }
}
