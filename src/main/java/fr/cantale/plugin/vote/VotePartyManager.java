package fr.cantale.plugin.vote;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Random;

/**
 * Gère la Vote Party : objectif de votes journalier pour récompenser un joueur en ligne.
 */
public class VotePartyManager {

    private final CantalePlugin plugin;
    private final Random random = new Random();

    public VotePartyManager(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    void triggerParty(int goal) {
        List<Player> online = List.copyOf(Bukkit.getOnlinePlayers());
        if (online.isEmpty()) return;

        Player winner = online.get(random.nextInt(online.size()));
        String rewardCmd = plugin.getConfig().getString("vote.vote-party.reward-command", "crate give %player% vote 1");
        String message = plugin.getConfig().getString("vote.vote-party.message",
                "&6&lVOTE PARTY ! &eLe serveur a atteint %goal% votes aujourd'hui ! Un Cadeau du Roi a été offert à %player% !");

        message = message.replace("%goal%", String.valueOf(goal)).replace("%player%", winner.getName());

        if (rewardCmd != null && !rewardCmd.isBlank()) {
            VoteRewardManager.runRewardCommand(rewardCmd, winner.getName());
        }

        Bukkit.broadcastMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', message));
        if (plugin.getDiscordRelay() != null) {
            plugin.getDiscordRelay().events("VoteParty",
                    "Le serveur a atteint **" + goal + "** votes. Cadeau offert à **" + winner.getName() + "**.");
        }
    }

}
