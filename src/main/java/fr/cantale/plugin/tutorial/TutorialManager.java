package fr.cantale.plugin.tutorial;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.crate.CrateType;
import fr.cantale.plugin.database.PlayerDAO;
import fr.cantale.plugin.quests.QuestRewards;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tutoriel Saison 1. Relançable avec {@code /guide}.
 * Récompense de fin : Cantox + caisse Vote, une seule fois (progress 100).
 */
public class TutorialManager {

    private final CantalePlugin plugin;
    private final PlayerDAO playerDAO;
    private final Map<UUID, Integer> tutorialProgress;

    public TutorialManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.playerDAO = new PlayerDAO(plugin);
        this.tutorialProgress = new HashMap<>();
    }

    public boolean needsTutorial(UUID uuid) {
        return playerDAO.getTutorialProgress(uuid) < 100;
    }

    public void startTutorial(Player player) {
        UUID uuid = player.getUniqueId();
        int progress = playerDAO.getTutorialProgress(uuid);
        if (progress >= 100) {
            progress = 0;
        }
        tutorialProgress.put(uuid, progress);
        sendTutorialStep(player, progress);
    }

    public void nextStep(Player player) {
        UUID uuid = player.getUniqueId();
        int currentProgress = tutorialProgress.getOrDefault(uuid, playerDAO.getTutorialProgress(uuid));
        if (currentProgress >= 100) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    "&7Tutoriel déjà terminé. &e/guide &7pour le relire."));
            return;
        }
        int nextProgress = currentProgress + 10;
        if (nextProgress >= 100) {
            completeTutorial(player);
            return;
        }
        tutorialProgress.put(uuid, nextProgress);
        if (playerDAO.getTutorialProgress(uuid) < 100) playerDAO.setTutorialProgress(uuid, nextProgress);
        sendTutorialStep(player, nextProgress);
    }

    public void skipTutorial(Player player) {
        UUID uuid = player.getUniqueId();
        tutorialProgress.put(uuid, 100);
        playerDAO.setTutorialProgress(uuid, 100);
        player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&7Tutoriel passé. Relance-le avec &e/guide&7."));
    }

    public void completeTutorial(Player player) {
        UUID uuid = player.getUniqueId();
        boolean firstClear = playerDAO.getTutorialProgress(uuid) < 100;
        tutorialProgress.put(uuid, 100);
        playerDAO.setTutorialProgress(uuid, 100);

        player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&a&lTutoriel terminé !"));
        if (firstClear) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    "&eTu reçois &61000 Cantox &eet une &6caisse Vote&e."));
            plugin.getEconomyManager().deposit(player, 1000);
            if (plugin.getCrateManager() != null) {
                QuestRewards.giveCrate(plugin, player, CrateType.VOTE);
            }
        }
    }

    private void sendTutorialStep(Player player, int progress) {
        String message = getTutorialMessage(progress);
        player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&6=== GUIDE CANTALE ==="));
        player.sendMessage(ChatColor.translateAlternateColorCodes('&', message));
        String[] topics = {"welcome", "mondes", "royaume_create", "royaume_claim", "money",
                "mort_respawn", "prestige", "royaume_war", "events", "mc_mods"};
        String topic = topics[Math.clamp(progress / 10, 0, topics.length - 1)];
        player.sendMessage(net.kyori.adventure.text.Component.text("En savoir plus · /faq " + topic,
                net.kyori.adventure.text.format.NamedTextColor.AQUA)
                .clickEvent(net.kyori.adventure.text.event.ClickEvent.runCommand("/faq " + topic)));
        player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&e/guide next &7pour continuer · &e/guide skip &7pour passer"));
    }

    private String getTutorialMessage(int progress) {
        switch (progress) {
            case 0:
                return "&1&lBienvenue sur Cantale !\n&8Serveur survie / royaumes, chill-compétitif.\n&8Hub, PNJ, &3/cantale&8. Respawn libre.";
            case 10:
                return "&1&lLes quatre mondes\n&8Hub, Build, Ressources, Warzone.\n&8Ouvre &3/mondes&8. &3/rtp &8seulement Build ou Ressources.";
            case 20:
                return "&1&lLes Royaumes\n&8Crée avec &3/r create <nom> &8(2 joueurs) ou rejoins sur invitation.\n&8Chat : &3/rc&8. Menu : &3/r&8.";
            case 30:
                return "&1&lClaims\n&8Monde Build : &3/r claim&8, &3/r map&8.\n&8Claim renforcé : &3/r claimrenforce&8. Home de royaume : &3/r sethome&8.";
            case 40:
                return "&1&lÉconomie\n&8Cantox : &3/shop&8, &3/sell&8, &3/ah&8, &3/trade&8, &3/daily&8.\n&8Couronnes : boutique cosmétique, jamais des Cantox.";
            case 50:
                return "&1&lWarzone\n&8PvP forcé, loot au tueur. Un kill peut ouvrir un casus belli.\n&8Pas de claim en Warzone.";
            case 60:
                return "&1&lPrestige\n&8Prestige joueur et prestige royaume.\n&8Les quatre classements : PvP, Build, Économie, Events. &3/top&8.";
            case 70:
                return "&1&lGuerre et siège\n&8Guerre déclarée par les joueurs. Assaut 18h–22h.\n&8Kit de siège, Cœur de royaume. Staff arbitre.";
            case 80:
                return "&1&lEvents\n&8Mini-jeux du soir, tournois, &3/vote&8, caisses.\n&8Quêtes : &3/quetes&8. Collections : &3/collections&8.";
            case 90:
                return "&1&lRègles\n&8Pas de cheat. Minimaps tierces interdites.\n&8Bedrock supporté. Mod Fabric optionnel.\n&3Tu y es presque !";
            default:
                return "&3&lFélicitations !";
        }
    }
}
