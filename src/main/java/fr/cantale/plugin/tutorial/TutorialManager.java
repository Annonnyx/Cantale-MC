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
                "&6&lGuide Cantale &f" + (progress / 10 + 1) + "/10"));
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

    static String getTutorialMessage(int progress) {
        switch (progress) {
            case 0:
                return "&e&lBienvenue sur Cantale !\n&fServeur survie / royaumes, chill-compétitif.\n&fHub, PNJ, &b/cantale&f. Respawn libre.";
            case 10:
                return "&e&lLes quatre mondes\n&fHub, Build, Ressources, Warzone.\n&fOuvre &b/mondes&f. &b/rtp &fseulement Build ou Ressources.";
            case 20:
                return "&e&lLes Royaumes\n&fCrée avec &b/r create <nom> &fou rejoins sur invitation.\n&fChat : &b/rc&f. Menu : &b/r&f.";
            case 30:
                return "&e&lClaims\n&fMonde Build : &b/r claim&f, &b/r map&f.\n&fClaim renforcé : &b/r claimrenforce&f. Home de royaume : &b/r sethome&f.";
            case 40:
                return "&e&lÉconomie\n&fCantox : &b/shop&f, &b/sell&f, &b/ah&f, &b/trade <joueur>&f, &b/daily&f.\n&fCouronnes : boutique cosmétique, jamais des Cantox.";
            case 50:
                return "&e&lWarzone\n&fPvP actif. Le vainqueur peut récupérer ton équipement.\n&fPas de claim en Warzone.";
            case 60:
                return "&e&lPrestige\n&f&b/prestige&f : points, quêtes rares, collections et Cantox.\n&fLes quatre classements : PvP, Build, Économie, Événements. &b/top&f.";
            case 70:
                return "&e&lGuerre et siège\n&fGuerre déclarée par les joueurs. Assaut 18h–22h.\n&f&b/shop siege&f pour le bélier, les TNT et le cœur.";
            case 80:
                return "&e&lÉvénements\n&fMini-jeux du soir, tournois, &b/vote&f, caisses.\n&fQuêtes : &b/quetes&f. Collections : &b/collections&f.";
            case 90:
                return "&e&lRègles\n&fPas de cheat. Minimaps tierces interdites.\n&fBedrock supporté. Mod Fabric optionnel.\n&bTu y es presque !";
            default:
                return "&b&lFélicitations !";
        }
    }
}
