package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.quests.QuestPeriod;
import fr.cantale.plugin.quests.QuestScope;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class QuestCategorySelectUI extends BaseUI {

    private final QuestScope scope;

    public QuestCategorySelectUI(CantalePlugin plugin, Player player, QuestScope scope) {
        super(plugin, player, "§8[§6Cantale§8] §7Quêtes " + (scope == QuestScope.SOLO ? "Solo" : "Royaume"), 4);
        this.scope = scope;
    }

    @Override
    protected void init() {
        fillEmpty();
        if (scope == QuestScope.SOLO) {
            setItem(10, Material.SUNFLOWER, "§eJournalières",
                    "§7Récompense : §fclé rare",
                    "§7Set complet : §eclé épique",
                    "§eClic pour afficher");
            setItem(12, Material.CLOCK, "§6Hebdomadaires",
                    "§7Récompense : §eclé épique",
                    "§7Set complet : §dclé mythique",
                    "§eClic pour afficher");
            setItem(14, Material.MAP, "§bMensuelles",
                    "§7Récompense : §eclé épique",
                    "§7Set complet : §dclé mythique",
                    "§eClic pour afficher");
            setItem(16, Material.NETHER_STAR, "§dSaisonnières",
                    "§7Récompense : §dclé mythique",
                    "§7Set complet : §6ticket légendaire",
                    "§eClic pour afficher");
        } else {
            setItem(10, Material.SUNFLOWER, "§eJournalières Royaume",
                    "§7Prestige / Cantox collectifs",
                    "§eClic pour afficher");
            setItem(12, Material.CLOCK, "§6Hebdomadaires Royaume",
                    "§7Récompenses collectives & Spawner chance",
                    "§eClic pour afficher");
            setItem(14, Material.MAP, "§bMensuelles Royaume",
                    "§7Objectifs du mois",
                    "§eClic pour afficher");
            setItem(16, Material.NETHER_STAR, "§dSaisonnières Royaume",
                    "§7Grands trophées de saison",
                    "§eClic pour afficher");
        }
        addNavigationBar(true, true);
    }

    @Override
    protected void handleClick(int slot) {
        NavigationManager nav = plugin.getUIManager().getNavigationManager();
        if (slot == size - 9) {
            plugin.getUIManager().goBack(player);
            return;
        }
        if (slot == size - 5) {
            close();
            return;
        }
        if (slot == size - 1) {
            open();
            return;
        }

        QuestPeriod p = switch (slot) {
            case 10 -> QuestPeriod.DAILY;
            case 12 -> QuestPeriod.WEEKLY;
            case 14 -> QuestPeriod.MONTHLY;
            case 16 -> QuestPeriod.SEASONAL;
            default -> null;
        };

        if (p != null) {
            if (scope == QuestScope.SOLO) {
                nav.openUI(player, new QuestSoloUI(plugin, player, p));
            } else {
                nav.openUI(player, new QuestFactionUI(plugin, player, p));
            }
        }
    }
}
